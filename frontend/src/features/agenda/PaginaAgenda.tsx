import FullCalendar, { type EventChangeInfo, type EventInput } from '@fullcalendar/react';
import interactionPlugin from '@fullcalendar/react/interaction';
import ptBr from '@fullcalendar/react/locales/pt-br';
import classicThemePlugin from '@fullcalendar/react/themes/classic';
import timeGridPlugin from '@fullcalendar/react/timegrid';
import '@fullcalendar/react/skeleton.css';
import '@fullcalendar/react/themes/classic/theme.css';
import '@fullcalendar/react/themes/classic/palette.css';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useMemo, useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarAgendamentoMutation,
  listarAgendamentosOptions,
  recursosDaAgendaOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { AgendamentoDto, EntradaListaEsperaDto } from '@/api/gerado/types.gen';
import { Campo, classeSelect } from '@/components/Campo';
import { ErroAoCarregar } from '@/components/EstadoDaTela';
import { Cabecalho } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useSessao } from '@/stores/sessao';
import { DetalheAgendamento } from './DetalheAgendamento';
import { FormularioAgendamento } from './FormularioAgendamento';
import { ListaDeEspera } from './ListaDeEspera';
import { ehListaDaAgenda, remarcavel, STATUS, TIPOS, type Status } from './agenda';

type Janela =
  | {
      modo: 'novo';
      inicio?: Date;
      fim?: Date;
      profissionalId?: string;
      paciente?: { id: string; nome: string };
    }
  | { modo: 'espera' }
  | { modo: 'ver'; agendamento: AgendamentoDto }
  | { modo: 'editar'; agendamento: AgendamentoDto }
  | null;

/** Próxima meia hora cheia, para o botão "Novo agendamento". */
function proximaMeiaHora() {
  const d = new Date();
  d.setSeconds(0, 0);
  d.setMinutes(d.getMinutes() < 30 ? 30 : 60);
  return d;
}

export function PaginaAgenda() {
  const queryClient = useQueryClient();
  const podeEditar = useSessao((s) => s.pode('AGENDA_EDITAR'));
  const [periodo, setPeriodo] = useState<{ inicio: string; fim: string } | null>(null);
  const [filtro, setFiltro] = useState({ profissionalId: '', salaId: '', equipamentoId: '' });
  const [mostrarCancelados, setMostrarCancelados] = useState(false);
  const [janela, setJanela] = useState<Janela>(null);
  const recursos = useQuery(recursosDaAgendaOptions());
  const consulta = useQuery({
    ...listarAgendamentosOptions({
      query: {
        inicio: periodo?.inicio ?? '',
        fim: periodo?.fim ?? '',
        profissionalId: filtro.profissionalId || undefined,
        salaId: filtro.salaId || undefined,
        equipamentoId: filtro.equipamentoId || undefined,
      },
    }),
    enabled: periodo !== null,
    placeholderData: keepPreviousData,
  });

  const eventos = useMemo<EventInput[]>(
    () =>
      (consulta.data ?? [])
        .filter((a) => mostrarCancelados || a.status !== 'CANCELADO')
        .map((a) => {
          const status: Status = a.status ?? 'AGENDADO';
          return {
            id: a.id,
            title: `${a.pacienteNome ?? ''} · ${TIPOS[a.tipo ?? 'CONSULTA']}`,
            start: a.inicio,
            end: a.fim,
            color: STATUS[status].cor,
            contrastColor: 'var(--status-foreground)',
            editable: podeEditar && remarcavel(a),
            extendedProps: { agendamento: a },
          };
        }),
    [consulta.data, mostrarCancelados, podeEditar],
  );

  const remarcar = useMutation({ ...alterarAgendamentoMutation() });
  const aoMover = (info: EventChangeInfo) => {
    const a = info.event.extendedProps.agendamento as AgendamentoDto;
    if (!info.event.start || !info.event.end || !a.id) {
      info.revert();
      return;
    }
    remarcar.mutate(
      {
        path: { id: a.id },
        body: {
          versao: a.versao ?? 0,
          profissionalId: a.profissionalId ?? '',
          salaId: a.salaId ?? '',
          equipamentoId: a.equipamentoId,
          tipo: a.tipo ?? 'CONSULTA',
          observacoes: a.observacoes,
          inicio: info.event.start.toISOString(),
          fim: info.event.end.toISOString(),
        },
      },
      {
        onSuccess: () => toast.success(`Remarcado: ${a.pacienteNome}`),
        onError: (e) => {
          info.revert();
          toast.error(mensagemDeErro(e, 'Não foi possível remarcar.'));
        },
        onSettled: () => void queryClient.invalidateQueries({ predicate: ehListaDaAgenda }),
      },
    );
  };

  /** Abre o novo agendamento no horário do cancelado, já com a pessoa da lista de espera. */
  const ocupar = (vago: AgendamentoDto, e: EntradaListaEsperaDto) =>
    setJanela({
      modo: 'novo',
      inicio: vago.inicio ? new Date(vago.inicio) : undefined,
      fim: vago.fim ? new Date(vago.fim) : undefined,
      profissionalId: vago.profissionalId,
      paciente: e.pacienteId ? { id: e.pacienteId, nome: e.pacienteNome ?? '' } : undefined,
    });

  const r = recursos.data;
  const filtroSelect = (
    campo: keyof typeof filtro,
    rotulo: string,
    itens?: { id?: string; nome?: string }[],
  ) => (
    <Campo id={`filtro-${campo}`} rotulo={rotulo} className="min-w-44 flex-1">
      <select
        id={`filtro-${campo}`}
        className={classeSelect}
        value={filtro[campo]}
        onChange={(e) => setFiltro((f) => ({ ...f, [campo]: e.target.value }))}
      >
        <option value="">Todos</option>
        {itens?.map((i) => (
          <option key={i.id} value={i.id}>
            {i.nome}
          </option>
        ))}
      </select>
    </Campo>
  );

  return (
    <section>
      <Cabecalho
        titulo="Agenda"
        descricao="Clique num horário livre para agendar; arraste para remarcar."
        acao={
          <div className="flex gap-2">
            <Button variant="outline" onClick={() => setJanela({ modo: 'espera' })}>
              Lista de espera
            </Button>
            {podeEditar && (
              <Button onClick={() => setJanela({ modo: 'novo', inicio: proximaMeiaHora() })}>
                Novo agendamento
              </Button>
            )}
          </div>
        }
      />
      <div className="mb-3 flex flex-wrap items-end gap-3">
        {filtroSelect('profissionalId', 'Profissional', r?.profissionais)}
        {filtroSelect('salaId', 'Sala', r?.salas)}
        {filtroSelect('equipamentoId', 'Equipamento', r?.equipamentos)}
        <label className="flex h-8 items-center gap-2 text-sm">
          <input
            type="checkbox"
            className="size-4"
            checked={mostrarCancelados}
            onChange={(e) => setMostrarCancelados(e.target.checked)}
          />
          Mostrar cancelados
        </label>
      </div>
      <ul aria-label="Legenda dos status" className="mb-3 flex flex-wrap gap-3 text-xs">
        {Object.entries(STATUS).map(([chave, s]) => (
          <li key={chave} className="flex items-center gap-1">
            <span
              aria-hidden="true"
              className="inline-block size-3 rounded-sm"
              style={{ backgroundColor: s.cor }}
            />
            {s.rotulo}
          </li>
        ))}
      </ul>
      {consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : (
        <div
          className="bg-card rounded-lg border p-2"
          aria-busy={consulta.isFetching}
          data-testid="calendario"
        >
          <FullCalendar
            plugins={[timeGridPlugin, interactionPlugin, classicThemePlugin]}
            locale={ptBr}
            timeZone="local"
            initialView="timeGridWeek"
            headerToolbar={{ start: 'prev,next today', center: 'title', end: 'timeGridWeek,timeGridDay' }}
            allDaySlot={false}
            slotMinTime="07:00:00"
            slotMaxTime="20:00:00"
            slotDuration="00:15:00"
            slotHeaderInterval="01:00"
            scrollTime="08:00:00"
            nowIndicator
            todayHint="Hoje"
            height="auto"
            hiddenDays={[0]}
            selectable={podeEditar}
            selectMirror
            events={eventos}
            datesSet={(info) => setPeriodo({ inicio: info.start.toISOString(), fim: info.end.toISOString() })}
            select={(info) => {
              setJanela({ modo: 'novo', inicio: info.start, fim: info.end });
              info.view.calendar.unselect();
            }}
            eventClick={(info) => {
              info.jsEvent.preventDefault();
              setJanela({ modo: 'ver', agendamento: info.event.extendedProps.agendamento as AgendamentoDto });
            }}
            eventDrop={aoMover}
            eventResize={aoMover}
          />
        </div>
      )}
      <Dialog open={janela !== null} onOpenChange={(aberto) => !aberto && setJanela(null)}>
        <DialogContent className="sm:max-w-xl">
          <DialogHeader>
            <DialogTitle>
              {janela?.modo === 'novo'
                ? 'Novo agendamento'
                : janela?.modo === 'editar'
                  ? 'Remarcar ou editar'
                  : janela?.modo === 'espera'
                    ? 'Lista de espera'
                    : 'Agendamento'}
            </DialogTitle>
            <DialogDescription>
              {janela?.modo === 'espera'
                ? 'Quem aguarda um horário. Ao cancelar um agendamento, os compatíveis aparecem no detalhe dele.'
                : janela?.modo === 'ver'
                  ? 'Confirme, inicie o atendimento, marque falta ou cancele.'
                  : 'A agenda não aceita dois agendamentos para o mesmo profissional, sala ou equipamento no mesmo horário.'}
            </DialogDescription>
          </DialogHeader>
          {janela?.modo === 'novo' && (
            <FormularioAgendamento
              inicio={janela.inicio}
              fim={janela.fim ?? (janela.inicio && new Date(janela.inicio.getTime() + 30 * 60_000))}
              paciente={janela.paciente}
              profissionalId={janela.profissionalId ?? (filtro.profissionalId || undefined)}
              aoSalvar={() => setJanela(null)}
            />
          )}
          {janela?.modo === 'espera' && <ListaDeEspera />}
          {janela?.modo === 'editar' && (
            <FormularioAgendamento agendamento={janela.agendamento} aoSalvar={() => setJanela(null)} />
          )}
          {janela?.modo === 'ver' && (
            <DetalheAgendamento
              agendamento={janela.agendamento}
              aoEditar={() => setJanela({ modo: 'editar', agendamento: janela.agendamento })}
              aoMudar={(novo) => setJanela({ modo: 'ver', agendamento: novo })}
              aoOcupar={(e) => ocupar(janela.agendamento, e)}
            />
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}
