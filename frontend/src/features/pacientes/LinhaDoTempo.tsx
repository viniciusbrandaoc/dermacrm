import { useQuery } from '@tanstack/react-query';
import { mensagemDeErro } from '@/api/erros';
import {
  abrirProntuarioOptions,
  historicoDeAgendaDoPacienteOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import { STATUS, TIPOS } from '@/features/agenda/agenda';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Badge } from '@/components/ui/badge';
import { useSessao } from '@/stores/sessao';

type Item = {
  chave: string;
  quando: string;
  titulo: string;
  detalhe?: string;
  cor?: string;
};

const formatoDataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

/**
 * Atendimentos, faltas e cancelamentos do paciente, do mais recente ao mais antigo. Quem pode ler
 * prontuário vê também as evoluções assinadas; o servidor decide e registra o acesso, o front só não
 * pede o prontuário a quem não pode.
 */
export function LinhaDoTempo({ pacienteId }: { pacienteId: string }) {
  const leProntuario = useSessao((s) => s.pode('PRONTUARIO_LER'));
  const agenda = useQuery(historicoDeAgendaDoPacienteOptions({ path: { pacienteId } }));
  const prontuario = useQuery({
    ...abrirProntuarioOptions({ path: { pacienteId } }),
    enabled: leProntuario,
  });

  if (agenda.isPending || (leProntuario && prontuario.isPending)) {
    return <Carregando rotulo="Carregando linha do tempo" />;
  }
  const erro = agenda.error ?? prontuario.error;
  if (erro) {
    return (
      <ErroAoCarregar
        mensagem={mensagemDeErro(erro)}
        aoTentarDeNovo={() => {
          void agenda.refetch();
          if (leProntuario) void prontuario.refetch();
        }}
      />
    );
  }

  const itens: Item[] = [
    ...(agenda.data ?? []).map((a) => {
      const status = a.status ?? 'AGENDADO';
      return {
        chave: `agenda-${a.agendamentoId}`,
        quando: a.inicio ?? '',
        titulo: `${TIPOS[a.tipo ?? 'CONSULTA']} · ${STATUS[status].rotulo}`,
        detalhe: [a.profissionalNome, a.motivoCancelamento && `Motivo: ${a.motivoCancelamento}`]
          .filter(Boolean)
          .join(' · '),
        cor: STATUS[status].cor,
      };
    }),
    ...(prontuario.data?.evolucoes ?? [])
      .filter((e) => e.status === 'ASSINADA')
      .map((e) => ({
        chave: `evolucao-${e.id}`,
        quando: e.assinadaEm ?? e.criadoEm ?? '',
        titulo: 'Evolução assinada',
        detalhe: [e.profissionalNome, e.hipoteseDescricao].filter(Boolean).join(' · '),
      })),
  ].sort((a, b) => b.quando.localeCompare(a.quando));

  if (itens.length === 0) return <Vazio titulo="Nenhum atendimento registrado ainda." />;
  return (
    <ol aria-label="Linha do tempo" className="space-y-3">
      {itens.map((i) => (
        <li key={i.chave} className="bg-card rounded-md border p-3 text-sm">
          <div className="flex flex-wrap items-center gap-2">
            <Badge
              variant="outline"
              style={i.cor ? { borderColor: i.cor, color: i.cor } : undefined}
              className="font-medium"
            >
              {i.titulo}
            </Badge>
            <time dateTime={i.quando} className="text-muted-foreground">
              {formatoDataHora.format(new Date(i.quando))}
            </time>
          </div>
          {i.detalhe && <p className="text-muted-foreground mt-1">{i.detalhe}</p>}
        </li>
      ))}
    </ol>
  );
}
