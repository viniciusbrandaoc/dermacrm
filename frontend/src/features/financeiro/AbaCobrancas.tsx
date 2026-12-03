import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import { client } from '@/api/gerado/client.gen';
import {
  cancelarCobrancaMutation,
  criarCobrancaMutation,
  listarCobrancasOptions,
  listarPacientesParaFinanceiroOptions,
  listarProcedimentosOptions,
  infoOptions,
  listarProfissionaisParaFinanceiroOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { CobrancaDto, OrcamentoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { daOperacao, formatarData, formatarMoeda, lerNumero } from '@/features/procedimentos/formato';
import { useSessao } from '@/stores/sessao';
import { FORMAS_DE_PAGAMENTO, STATUS_DA_COBRANCA, VARIANTE_DA_COBRANCA } from './rotulos';

const dasCobrancas = daOperacao('listarCobrancas');
const hoje = () => new Date().toISOString().slice(0, 10);

const esquema = z.object({
  pacienteId: z.string().min(1, 'Escolha o paciente'),
  descricao: z.string().trim().min(1, 'Informe a descrição').max(200),
  valor: z.string().refine((v) => v.trim() !== '' && lerNumero(v) > 0, 'Informe um valor maior que zero'),
  forma: z.enum(['PIX', 'BOLETO', 'CARTAO']),
  vencimento: z
    .string()
    .min(1, 'Informe o vencimento')
    .refine((v) => v >= hoje(), 'O vencimento não pode estar no passado'),
  procedimentoId: z.string(),
  profissionalId: z.string(),
});
type Dados = z.infer<typeof esquema>;

/** Aba "Cobranças": cria cobrança no gateway, cancela e, na demonstração, simula o pagamento. */
export function AbaCobrancas() {
  const podeCriar = useSessao((s) => s.pode('COBRANCA_CRIAR'));
  const podeDecidir = useSessao((s) => s.pode('FINANCEIRO_EDITAR'));
  const queryClient = useQueryClient();
  const consulta = useQuery(listarCobrancasOptions());
  // A simulação só existe nos perfis demo e local: a API diz em qual ambiente está.
  const demonstracao = useQuery(infoOptions()).data?.demonstracao === true;
  const [criando, setCriando] = useState(false);
  const cancelar = useMutation({
    ...cancelarCobrancaMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dasCobrancas });
      toast.success('Cobrança cancelada');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  // A rota de simulação só existe nos perfis local e demo: por isso fica fora do cliente gerado.
  const simular = useMutation({
    mutationFn: (id: string) => client.post({ url: `/api/v1/cobrancas/${id}/simulacao-pagamento` }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dasCobrancas });
      toast.success('Pagamento simulado: o webhook confirmou a cobrança');
    },
    onError: () => toast.error('A simulação só existe na demonstração'),
  });
  return (
    <div>
      <Cabecalho
        titulo="Cobranças"
        descricao="Pix, boleto e cartão. A cobrança só vira paga quando o gateway avisa pelo webhook."
        acao={podeCriar && <Button onClick={() => setCriando(true)}>Nova cobrança</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhuma cobrança cadastrada">
        {(lista) => (
          <TabelaDeCobrancas
            lista={lista}
            acoes={{ podeDecidir, podeSimular: podeDecidir && demonstracao, cancelar, simular }}
          />
        )}
      </ListaComEstados>
      <Dialog open={criando} onOpenChange={setCriando}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Nova cobrança</DialogTitle>
          </DialogHeader>
          {criando && <FormularioCobranca aoSalvar={() => setCriando(false)} />}
        </DialogContent>
      </Dialog>
    </div>
  );
}

type Acoes = {
  podeDecidir: boolean;
  podeSimular: boolean;
  cancelar: { isPending: boolean; mutate: (v: { path: { id: string } }) => void };
  simular: { isPending: boolean; mutate: (id: string) => void };
};

function TabelaDeCobrancas({ lista, acoes }: { lista: CobrancaDto[]; acoes?: Acoes }) {
  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead>Paciente</TableHead>
          <TableHead>Descrição</TableHead>
          <TableHead>Forma</TableHead>
          <TableHead>Valor</TableHead>
          <TableHead>Vencimento</TableHead>
          <TableHead>Situação</TableHead>
          {acoes && (
            <TableHead>
              <span className="sr-only">Ações</span>
            </TableHead>
          )}
        </TableRow>
      </TableHeader>
      <TableBody>
        {lista.map((c) => (
          <TableRow key={c.id}>
            <TableCell className="font-medium">{c.pacienteNome}</TableCell>
            <TableCell>
              {c.descricao}
              {c.status === 'PENDENTE' && c.linkPagamento && (
                <span className="text-muted-foreground block text-xs">Link: {c.linkPagamento}</span>
              )}
            </TableCell>
            <TableCell>{c.forma ? FORMAS_DE_PAGAMENTO[c.forma] : ''}</TableCell>
            <TableCell>{formatarMoeda(c.valor)}</TableCell>
            <TableCell>{formatarData(c.vencimento)}</TableCell>
            <TableCell>
              <Badge variant={VARIANTE_DA_COBRANCA[c.status ?? 'PENDENTE']}>
                {STATUS_DA_COBRANCA[c.status ?? 'PENDENTE']}
              </Badge>
            </TableCell>
            {acoes && (
              <TableCell className="space-x-1 text-right">
                {c.status === 'PENDENTE' && acoes.podeDecidir && (
                  <>
                    {acoes.podeSimular && (
                      <Button
                        variant="ghost"
                        size="sm"
                        disabled={acoes.simular.isPending}
                        aria-label={`Simular pagamento de ${c.descricao}`}
                        onClick={() => acoes.simular.mutate(c.id ?? '')}
                      >
                        Simular pagamento
                      </Button>
                    )}
                    <Button
                      variant="ghost"
                      size="sm"
                      disabled={acoes.cancelar.isPending}
                      aria-label={`Cancelar cobrança ${c.descricao}`}
                      onClick={() => acoes.cancelar.mutate({ path: { id: c.id ?? '' } })}
                    >
                      Cancelar
                    </Button>
                  </>
                )}
              </TableCell>
            )}
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}

/** Cobranças de um paciente, só leitura (aba "Financeiro" do paciente). */
export function CobrancasDoPaciente({ pacienteId }: { pacienteId: string }) {
  const consulta = useQuery(listarCobrancasOptions({ query: { pacienteId } }));
  return (
    <ListaComEstados consulta={consulta} vazio="Nenhuma cobrança deste paciente">
      {(lista) => <TabelaDeCobrancas lista={lista} />}
    </ListaComEstados>
  );
}

/** Formulário de cobrança. Com `orcamento` (aprovado), já vem com paciente e valor do orçamento. */
export function FormularioCobranca({
  orcamento,
  aoSalvar,
}: {
  orcamento?: OrcamentoDto;
  aoSalvar: () => void;
}) {
  const queryClient = useQueryClient();
  const pacientes = useQuery(listarPacientesParaFinanceiroOptions());
  const catalogo = useQuery(listarProcedimentosOptions());
  const profissionais = useQuery(listarProfissionaisParaFinanceiroOptions());
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      pacienteId: orcamento?.pacienteId ?? '',
      descricao: orcamento ? `Orçamento de ${orcamento.pacienteNome}` : '',
      valor: orcamento?.total === undefined ? '' : String(orcamento.total),
      forma: 'PIX',
      vencimento: '',
      procedimentoId: '',
      profissionalId: '',
    },
  });
  const criar = useMutation({
    ...criarCobrancaMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dasCobrancas });
      toast.success('Cobrança criada');
      aoSalvar();
    },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) =>
        criar.mutate({
          body: {
            pacienteId: d.pacienteId,
            orcamentoId: orcamento?.id,
            descricao: d.descricao,
            valor: lerNumero(d.valor),
            forma: d.forma,
            vencimento: d.vencimento,
            procedimentoId: d.procedimentoId || undefined,
            profissionalId: d.profissionalId || undefined,
          },
        }),
      )}
    >
      {criar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(criar.error)}
        </p>
      )}
      <Campo id="cobranca-paciente" rotulo="Paciente" erro={er.pacienteId?.message}>
        <select
          id="cobranca-paciente"
          className={classeSelect}
          disabled={!!orcamento}
          {...form.register('pacienteId')}
        >
          <option value="">Selecione</option>
          {(pacientes.data ?? []).map((p) => (
            <option key={p.id} value={p.id}>
              {p.nome}
            </option>
          ))}
        </select>
      </Campo>
      <CampoTexto
        id="cobranca-descricao"
        rotulo="Descrição"
        erro={er.descricao?.message}
        {...form.register('descricao')}
      />
      <div className="grid gap-3 sm:grid-cols-3">
        <CampoTexto
          id="cobranca-valor"
          rotulo="Valor (R$)"
          inputMode="decimal"
          erro={er.valor?.message}
          {...form.register('valor')}
        />
        <Campo id="cobranca-forma" rotulo="Forma de pagamento">
          <select id="cobranca-forma" className={classeSelect} {...form.register('forma')}>
            {Object.entries(FORMAS_DE_PAGAMENTO).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>
                {rotulo}
              </option>
            ))}
          </select>
        </Campo>
        <CampoTexto
          id="cobranca-vencimento"
          rotulo="Vencimento"
          type="date"
          erro={er.vencimento?.message}
          {...form.register('vencimento')}
        />
      </div>
      <div className="grid gap-3 sm:grid-cols-2">
        <Campo id="cobranca-procedimento" rotulo="Procedimento (opcional)">
          <select id="cobranca-procedimento" className={classeSelect} {...form.register('procedimentoId')}>
            <option value="">Nenhum</option>
            {(catalogo.data ?? []).map((p) => (
              <option key={p.id} value={p.id}>
                {p.nome}
              </option>
            ))}
          </select>
        </Campo>
        <Campo id="cobranca-profissional" rotulo="Profissional do repasse (opcional)">
          <select id="cobranca-profissional" className={classeSelect} {...form.register('profissionalId')}>
            <option value="">Nenhum</option>
            {(profissionais.data ?? []).map((p) => (
              <option key={p.id} value={p.id}>
                {p.nome}
              </option>
            ))}
          </select>
        </Campo>
      </div>
      <Button type="submit" className="w-full" disabled={criar.isPending}>
        Criar cobrança
      </Button>
    </form>
  );
}
