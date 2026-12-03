import { useQuery } from '@tanstack/react-query';
import { candidatosDoHorarioOptions } from '@/api/gerado/@tanstack/react-query.gen';
import type { EntradaListaEsperaDto } from '@/api/gerado/types.gen';
import { ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { useSessao } from '@/stores/sessao';
import { dataDoDia, PERIODOS } from './agenda';

/** Quem da lista de espera pode ocupar o horário de um agendamento cancelado. */
export function CandidatosDoHorario({
  agendamentoId,
  aoOcupar,
}: {
  agendamentoId: string;
  aoOcupar: (entrada: EntradaListaEsperaDto) => void;
}) {
  const podeEditar = useSessao((s) => s.pode('AGENDA_EDITAR'));
  const consulta = useQuery(candidatosDoHorarioOptions({ path: { id: agendamentoId } }));
  return (
    <section aria-labelledby="titulo-candidatos" className="space-y-2">
      <h3 id="titulo-candidatos" className="text-sm font-semibold">
        Quem pode ocupar este horário
      </h3>
      <ListaComEstados consulta={consulta} vazio="Ninguém na lista de espera para este horário.">
        {(itens: EntradaListaEsperaDto[]) => (
          <ul className="divide-y rounded-md border">
            {itens.map((e) => (
              <li key={e.id} className="flex flex-wrap items-center justify-between gap-2 p-2 text-sm">
                <span>
                  <span className="font-medium">{e.pacienteNome}</span>
                  <span className="text-muted-foreground">
                    {' '}
                    · {PERIODOS[e.periodo ?? 'QUALQUER']} · desde {dataDoDia(e.aPartirDe)}
                    {e.pacienteTelefone ? ` · ${e.pacienteTelefone}` : ''}
                  </span>
                </span>
                {podeEditar && (
                  <Button
                    size="sm"
                    aria-label={`Agendar ${e.pacienteNome} neste horário`}
                    onClick={() => aoOcupar(e)}
                  >
                    Agendar neste horário
                  </Button>
                )}
              </li>
            ))}
          </ul>
        )}
      </ListaComEstados>
    </section>
  );
}
