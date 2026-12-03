import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { mensagemDeErro } from '@/api/erros';
import { listarAgendamentosOptions } from '@/api/gerado/@tanstack/react-query.gen';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Card } from '@/components/ui/card';
import { TIPOS } from '@/features/agenda/agenda';
import { StatusPilula } from '@/features/agenda/StatusPilula';

const iniciais = (nome?: string) =>
  (nome ?? '')
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase())
    .join('');

const hora = (iso?: string) =>
  iso ? new Date(iso).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }) : '';

/** Lista os agendamentos do dia (do fuso do navegador), sem os cancelados. Quem não lê a agenda não monta isto. */
export function AgendaDeHoje() {
  const [inicio, fim] = (() => {
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    const f = new Date(d);
    f.setDate(f.getDate() + 1);
    return [d.toISOString(), f.toISOString()];
  })();
  const consulta = useQuery(listarAgendamentosOptions({ query: { inicio, fim } }));
  const itens = (consulta.data ?? [])
    .filter((a) => a.status !== 'CANCELADO')
    .sort((a, b) => (a.inicio ?? '').localeCompare(b.inicio ?? ''));

  return (
    <Card className="gap-0 py-0">
      <div className="border-border flex flex-wrap items-center justify-between gap-3 border-b px-5 py-4">
        <h2 id="titulo-agenda-hoje">Agenda de hoje</h2>
        <Link to="/agenda" className="text-primary text-sm font-semibold underline-offset-4 hover:underline">
          Abrir agenda completa
        </Link>
      </div>
      {consulta.isPending && (
        <div className="p-5">
          <Carregando rotulo="Carregando agenda de hoje" />
        </div>
      )}
      {consulta.isError && (
        <div className="p-5">
          <ErroAoCarregar
            mensagem={mensagemDeErro(consulta.error)}
            aoTentarDeNovo={() => void consulta.refetch()}
          />
        </div>
      )}
      {consulta.data && itens.length === 0 && (
        <div className="p-5">
          <Vazio titulo="Nenhum atendimento marcado para hoje" />
        </div>
      )}
      {itens.length > 0 && (
        <ul>
          {itens.map((a) => (
            <li
              key={a.id}
              className="border-accent flex flex-wrap items-center gap-4 border-b px-5 py-3.5 last:border-b-0"
            >
              <p className="text-primary w-14 text-[15px] font-bold tabular-nums">{hora(a.inicio)}</p>
              <div
                aria-hidden="true"
                className="bg-accent text-primary grid size-10 shrink-0 place-items-center rounded-full text-sm font-extrabold"
              >
                {iniciais(a.pacienteNome)}
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate text-[15px] font-bold">{a.pacienteNome}</p>
                <p className="text-muted-foreground text-[13px]">{TIPOS[a.tipo ?? 'CONSULTA']}</p>
              </div>
              <StatusPilula status={a.status ?? 'AGENDADO'} />
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}
