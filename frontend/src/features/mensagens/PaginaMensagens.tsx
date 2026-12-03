import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  listarMensagensOptions,
  simularRespostaDoPacienteMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { MensagemDto } from '@/api/gerado/types.gen';
import { Campo, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { useSessao } from '@/stores/sessao';

type Tipo = NonNullable<MensagemDto['tipo']>;
type Canal = NonNullable<MensagemDto['canal']>;

const TIPOS: Record<Tipo, string> = {
  CONFIRMACAO: 'Confirmação',
  LEMBRETE: 'Lembrete',
  CANCELAMENTO: 'Cancelamento',
  AVISO_LEAD: 'Aviso de lead',
  RETORNO: 'Retorno',
};
const CANAIS: Record<Canal, string> = { WHATSAPP: 'WhatsApp', EMAIL: 'Email', SISTEMA: 'Aviso interno' };
const RESPOSTAS = { CONFIRMOU: 'Paciente confirmou', CANCELOU: 'Paciente cancelou' } as const;

const horario = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

/** Mensagens enviadas (ou que falharam) e a simulação da resposta do paciente pelo "webhook" de demonstração. */
export function PaginaMensagens() {
  const podeEditar = useSessao((s) => s.pode('LEAD_EDITAR') && s.pode('AGENDA_EDITAR'));
  const [filtro, setFiltro] = useState<'' | 'ENVIADA' | 'FALHA'>('');
  const consulta = useQuery(listarMensagensOptions({ query: { status: filtro || undefined } }));
  const queryClient = useQueryClient();
  const simular = useMutation({
    ...simularRespostaDoPacienteMutation(),
    onSuccess: (_, v) => {
      void queryClient.invalidateQueries({
        predicate: (q) => {
          const id = (q.queryKey[0] as { _id?: string } | undefined)?._id;
          return id === 'listarMensagens' || id === 'listarAgendamentos';
        },
      });
      toast.success(v.body?.resposta === 'CONFIRMOU' ? 'Agendamento confirmado' : 'Agendamento cancelado');
    },
  });

  return (
    <section>
      <Cabecalho
        titulo="Mensagens"
        descricao="Confirmações, lembretes e avisos preparados pelo sistema. O WhatsApp é simulado: nada sai da clínica."
      />
      <Campo id="filtro-mensagens" rotulo="Situação" className="mb-4 max-w-xs">
        <select
          id="filtro-mensagens"
          className={classeSelect}
          value={filtro}
          onChange={(e) => setFiltro(e.target.value as '' | 'ENVIADA' | 'FALHA')}
        >
          <option value="">Todas</option>
          <option value="ENVIADA">Enviadas</option>
          <option value="FALHA">Com falha</option>
        </select>
      </Campo>
      {simular.error && (
        <p role="alert" className="text-destructive mb-3 text-sm">
          {mensagemDeErro(simular.error)}
        </p>
      )}
      <ListaComEstados consulta={consulta} vazio="Nenhuma mensagem por aqui">
        {(mensagens) => (
          <ul aria-label="Mensagens" className="divide-y rounded-md border">
            {mensagens.map((m) => (
              <li key={m.id} className="space-y-2 p-3 text-sm">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-medium">{m.tipo ? TIPOS[m.tipo] : ''}</span>
                  <Badge variant="secondary">{m.canal ? CANAIS[m.canal] : ''}</Badge>
                  {m.status === 'FALHA' ? (
                    <Badge variant="destructive">Falhou após {m.tentativas} tentativas</Badge>
                  ) : (
                    <Badge variant="outline">Enviada</Badge>
                  )}
                  {m.resposta && <Badge>{RESPOSTAS[m.resposta]}</Badge>}
                  <span className="text-muted-foreground ml-auto">
                    {m.criadoEm ? horario.format(new Date(m.criadoEm)) : ''}
                  </span>
                </div>
                <p className="text-muted-foreground">
                  Para: {m.pacienteNome ? `${m.pacienteNome} · ` : ''}
                  {m.destino}
                </p>
                <p>{m.conteudo}</p>
                {m.erro && <p className="text-destructive">Erro: {m.erro}</p>}
                {podeEditar && m.aceitaResposta && (
                  <div className="flex flex-wrap gap-2">
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={simular.isPending}
                      onClick={() =>
                        simular.mutate({ path: { id: m.id ?? '' }, body: { resposta: 'CONFIRMOU' } })
                      }
                    >
                      Simular: paciente confirmou
                    </Button>
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={simular.isPending}
                      onClick={() =>
                        simular.mutate({ path: { id: m.id ?? '' }, body: { resposta: 'CANCELOU' } })
                      }
                    >
                      Simular: paciente cancelou
                    </Button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        )}
      </ListaComEstados>
    </section>
  );
}
