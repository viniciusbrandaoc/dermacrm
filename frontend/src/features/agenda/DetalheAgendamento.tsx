import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import { mudarStatusAgendamentoMutation } from '@/api/gerado/@tanstack/react-query.gen';
import type { AgendamentoDto, EntradaListaEsperaDto } from '@/api/gerado/types.gen';
import { Campo } from '@/components/Campo';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { useSessao } from '@/stores/sessao';
import { CandidatosDoHorario } from './CandidatosDoHorario';
import { descreverHorario, ehListaDaAgenda, remarcavel, STATUS, TIPOS, type Status } from './agenda';

/** Detalhes de um agendamento com as próximas ações que a API permite (campo `proximos`). */
export function DetalheAgendamento({
  agendamento: a,
  aoEditar,
  aoMudar,
  aoOcupar,
}: {
  agendamento: AgendamentoDto;
  aoEditar: () => void;
  aoMudar: (novo: AgendamentoDto) => void;
  /** Agendar alguém da lista de espera neste horário; sem ele, a seção de candidatos não aparece. */
  aoOcupar?: (entrada: EntradaListaEsperaDto) => void;
}) {
  const queryClient = useQueryClient();
  const podeEditar = useSessao((s) => s.pode('AGENDA_EDITAR'));
  const podeVerPaciente = useSessao((s) => s.pode('PACIENTE_LER'));
  const podeVerProntuario = useSessao((s) => s.pode('PRONTUARIO_LER') || s.pode('PRONTUARIO_LER_LIMITADO'));
  const [cancelando, setCancelando] = useState(false);
  const [motivo, setMotivo] = useState('');
  const mudar = useMutation({
    ...mudarStatusAgendamentoMutation(),
    onSuccess: (novo) => {
      void queryClient.invalidateQueries({ predicate: ehListaDaAgenda });
      toast.success(`Agendamento ${STATUS[novo.status ?? 'AGENDADO'].rotulo.toLowerCase()}`);
      setCancelando(false);
      aoMudar(novo);
    },
  });
  const status = a.status ?? 'AGENDADO';
  const acoes = (a.proximos ?? []).filter((s) => s !== 'CANCELADO');
  const enviar = (novo: Status, motivoDoCancelamento?: string) =>
    mudar.mutate({ path: { id: a.id ?? '' }, body: { status: novo, motivo: motivoDoCancelamento } });

  return (
    <div className="space-y-4">
      {mudar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(mudar.error)}
        </p>
      )}
      <div className="flex flex-wrap items-center gap-2">
        <Badge style={{ backgroundColor: STATUS[status].cor, color: 'var(--status-foreground)' }}>
          {STATUS[status].rotulo}
        </Badge>
        <Badge variant="outline">{TIPOS[a.tipo ?? 'CONSULTA']}</Badge>
      </div>
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
        <dt className="text-muted-foreground">Paciente</dt>
        <dd>
          {podeVerPaciente && a.pacienteId ? (
            <Link className="font-medium underline underline-offset-2" to={`/pacientes/${a.pacienteId}`}>
              {a.pacienteNome}
            </Link>
          ) : (
            a.pacienteNome
          )}
          {a.pacienteTelefone && <span className="text-muted-foreground"> · {a.pacienteTelefone}</span>}
        </dd>
        <dt className="text-muted-foreground">Quando</dt>
        <dd>{descreverHorario(a.inicio, a.fim)}</dd>
        <dt className="text-muted-foreground">Profissional</dt>
        <dd>{a.profissionalNome}</dd>
        <dt className="text-muted-foreground">Sala</dt>
        <dd>{a.salaNome}</dd>
        {a.equipamentoNome && (
          <>
            <dt className="text-muted-foreground">Equipamento</dt>
            <dd>{a.equipamentoNome}</dd>
          </>
        )}
        {a.observacoes && (
          <>
            <dt className="text-muted-foreground">Observações</dt>
            <dd className="whitespace-pre-line">{a.observacoes}</dd>
          </>
        )}
        {a.motivoCancelamento && (
          <>
            <dt className="text-muted-foreground">Motivo</dt>
            <dd>{a.motivoCancelamento}</dd>
          </>
        )}
      </dl>
      {status === 'CANCELADO' && a.id && aoOcupar && (
        <CandidatosDoHorario agendamentoId={a.id} aoOcupar={aoOcupar} />
      )}
      {podeVerProntuario && a.pacienteId && (
        <Button size="sm" variant="outline" asChild>
          <Link to={`/pacientes/${a.pacienteId}/prontuario`}>Abrir prontuário</Link>
        </Button>
      )}
      {podeEditar && (
        <div className="flex flex-wrap gap-2">
          {acoes.map((s) => (
            <Button key={s} size="sm" disabled={mudar.isPending} onClick={() => enviar(s)}>
              {STATUS[s].acao}
            </Button>
          ))}
          {remarcavel(a) && (
            <Button size="sm" variant="outline" onClick={aoEditar}>
              Remarcar ou editar
            </Button>
          )}
          {a.proximos?.includes('CANCELADO') && !cancelando && (
            <Button size="sm" variant="destructive" onClick={() => setCancelando(true)}>
              Cancelar agendamento
            </Button>
          )}
        </div>
      )}
      {cancelando && (
        <form
          className="space-y-2"
          onSubmit={(e) => {
            e.preventDefault();
            enviar('CANCELADO', motivo.trim() || undefined);
          }}
        >
          <Campo id="motivo" rotulo="Motivo do cancelamento">
            <textarea
              id="motivo"
              rows={2}
              value={motivo}
              onChange={(e) => setMotivo(e.target.value)}
              className="border-input bg-background focus-visible:ring-ring/50 w-full rounded-md border px-3 py-2 text-sm shadow-xs outline-none focus-visible:ring-[3px]"
            />
          </Campo>
          <div className="flex gap-2">
            <Button type="submit" size="sm" variant="destructive" disabled={mudar.isPending}>
              Confirmar cancelamento
            </Button>
            <Button type="button" size="sm" variant="ghost" onClick={() => setCancelando(false)}>
              Voltar
            </Button>
          </div>
        </form>
      )}
    </div>
  );
}
