import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useFieldArray, useForm, useWatch } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  aprovarOrcamentoMutation,
  atualizarOrcamentoMutation,
  baixarOrcamentoOptions,
  criarOrcamentoMutation,
  enviarOrcamentoMutation,
  excluirOrcamentoMutation,
  listarOrcamentosOptions,
  listarPacientesParaFinanceiroOptions,
  listarProcedimentosOptions,
  recusarOrcamentoMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { OrcamentoDto, OrcamentoRequest } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { daOperacao, formatarData, formatarMoeda, lerNumero } from '@/features/procedimentos/formato';
import { useBaixarPdf } from '@/lib/baixarPdf';
import { useSessao } from '@/stores/sessao';
import { FormularioCobranca } from './AbaCobrancas';
import { STATUS_DO_ORCAMENTO, VARIANTE_DO_ORCAMENTO } from './rotulos';

const dosOrcamentos = daOperacao('listarOrcamentos');
const hoje = () => new Date().toISOString().slice(0, 10);

const esquema = z.object({
  pacienteId: z.string().min(1, 'Escolha o paciente'),
  validade: z
    .string()
    .min(1, 'Informe a validade')
    .refine((v) => v >= hoje(), 'A validade não pode estar no passado'),
  desconto: z.string().refine((v) => v.trim() === '' || lerNumero(v) >= 0, 'Desconto inválido'),
  observacao: z.string().max(500, 'No máximo 500 caracteres'),
  itens: z
    .array(
      z.object({
        procedimentoId: z.string().min(1, 'Escolha o procedimento'),
        quantidade: z
          .string()
          .refine(
            (v) => Number.isInteger(lerNumero(v)) && lerNumero(v) >= 1 && lerNumero(v) <= 100,
            'De 1 a 100',
          ),
        precoUnitario: z.string().refine((v) => v.trim() === '' || lerNumero(v) >= 0, 'Preço inválido'),
      }),
    )
    .min(1, 'Inclua ao menos um item'),
});
type Dados = z.infer<typeof esquema>;

function corpoDe(d: Dados): OrcamentoRequest {
  return {
    pacienteId: d.pacienteId,
    validade: d.validade,
    desconto: d.desconto.trim() === '' ? 0 : lerNumero(d.desconto),
    observacao: d.observacao.trim() || undefined,
    itens: d.itens.map((i) => ({
      procedimentoId: i.procedimentoId,
      quantidade: lerNumero(i.quantidade),
      precoUnitario: i.precoUnitario.trim() === '' ? undefined : lerNumero(i.precoUnitario),
    })),
  };
}

type Acao = { tipo: 'detalhe' | 'aprovar' | 'excluir' | 'cobrar'; orcamento: OrcamentoDto };

/** Aba "Orçamentos": CRUD do rascunho e o ciclo enviar, aprovar ou recusar. */
export function AbaOrcamentos() {
  const { baixando, baixar } = useBaixarPdf();
  const podeEditar = useSessao((s) => s.pode('ORCAMENTO_EDITAR'));
  const podeDecidir = useSessao((s) => s.pode('FINANCEIRO_EDITAR'));
  const podeCobrar = useSessao((s) => s.pode('COBRANCA_CRIAR'));
  const queryClient = useQueryClient();
  const consulta = useQuery(listarOrcamentosOptions());
  const [editando, setEditando] = useState<OrcamentoDto | 'novo' | null>(null);
  const [acao, setAcao] = useState<Acao | null>(null);
  const atualizarLista = () => void queryClient.invalidateQueries({ predicate: dosOrcamentos });
  const enviar = useMutation({
    ...enviarOrcamentoMutation(),
    onSuccess: () => {
      atualizarLista();
      toast.success('Orçamento enviado');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  const recusar = useMutation({
    ...recusarOrcamentoMutation(),
    onSuccess: () => {
      atualizarLista();
      toast.success('Orçamento recusado');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <div>
      <Cabecalho
        titulo="Orçamentos"
        descricao="Propostas de procedimentos: rascunho, envio ao paciente e decisão."
        acao={podeEditar && <Button onClick={() => setEditando('novo')}>Novo orçamento</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum orçamento cadastrado">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Paciente</TableHead>
                <TableHead>Itens</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>Validade</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((o) => (
                <TableRow key={o.id}>
                  <TableCell className="font-medium">{o.pacienteNome}</TableCell>
                  <TableCell>{o.itens?.length ?? 0}</TableCell>
                  <TableCell>{formatarMoeda(o.total)}</TableCell>
                  <TableCell>{formatarData(o.validade)}</TableCell>
                  <TableCell>
                    <Badge variant={VARIANTE_DO_ORCAMENTO[o.status ?? 'RASCUNHO']}>
                      {STATUS_DO_ORCAMENTO[o.status ?? 'RASCUNHO']}
                    </Badge>
                  </TableCell>
                  <TableCell className="space-x-1 text-right">
                    <Button
                      variant="ghost"
                      size="sm"
                      aria-label={`Detalhes do orçamento de ${o.pacienteNome}`}
                      onClick={() => setAcao({ tipo: 'detalhe', orcamento: o })}
                    >
                      Detalhes
                    </Button>
                    <Button
                      variant="ghost"
                      size="sm"
                      disabled={baixando === o.id}
                      aria-label={`Baixar PDF do orçamento de ${o.pacienteNome}`}
                      onClick={() =>
                        void baixar(
                          o.id ?? '',
                          `orcamento-${(o.id ?? '').slice(0, 8)}.pdf`,
                          baixarOrcamentoOptions({ path: { id: o.id ?? '' } }),
                        )
                      }
                    >
                      Baixar PDF
                    </Button>
                    {podeEditar && o.status === 'RASCUNHO' && (
                      <>
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Editar orçamento de ${o.pacienteNome}`}
                          onClick={() => setEditando(o)}
                        >
                          Editar
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          disabled={enviar.isPending}
                          aria-label={`Enviar orçamento de ${o.pacienteNome}`}
                          onClick={() => enviar.mutate({ path: { id: o.id ?? '' } })}
                        >
                          Enviar
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Excluir orçamento de ${o.pacienteNome}`}
                          onClick={() => setAcao({ tipo: 'excluir', orcamento: o })}
                        >
                          Excluir
                        </Button>
                      </>
                    )}
                    {podeDecidir && o.status === 'ENVIADO' && (
                      <>
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Aprovar orçamento de ${o.pacienteNome}`}
                          onClick={() => setAcao({ tipo: 'aprovar', orcamento: o })}
                        >
                          Aprovar
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          disabled={recusar.isPending}
                          aria-label={`Recusar orçamento de ${o.pacienteNome}`}
                          onClick={() => recusar.mutate({ path: { id: o.id ?? '' } })}
                        >
                          Recusar
                        </Button>
                      </>
                    )}
                    {podeCobrar && o.status === 'APROVADO' && (
                      <Button
                        variant="ghost"
                        size="sm"
                        aria-label={`Gerar cobrança do orçamento de ${o.pacienteNome}`}
                        onClick={() => setAcao({ tipo: 'cobrar', orcamento: o })}
                      >
                        Gerar cobrança
                      </Button>
                    )}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ListaComEstados>

      <Dialog open={editando !== null} onOpenChange={(aberto) => !aberto && setEditando(null)}>
        <DialogContent className="sm:max-w-2xl">
          <DialogHeader>
            <DialogTitle>{editando === 'novo' ? 'Novo orçamento' : 'Editar orçamento'}</DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioOrcamento
              orcamento={editando === 'novo' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>

      <Dialog open={acao !== null} onOpenChange={(aberto) => !aberto && setAcao(null)}>
        <DialogContent className="sm:max-w-xl">
          {acao?.tipo === 'detalhe' && <DetalheDoOrcamento orcamento={acao.orcamento} />}
          {acao?.tipo === 'aprovar' && (
            <AprovarOrcamento orcamento={acao.orcamento} aoConcluir={() => setAcao(null)} />
          )}
          {acao?.tipo === 'excluir' && (
            <ExcluirOrcamento orcamento={acao.orcamento} aoConcluir={() => setAcao(null)} />
          )}
          {acao?.tipo === 'cobrar' && (
            <>
              <DialogHeader>
                <DialogTitle>Gerar cobrança</DialogTitle>
              </DialogHeader>
              <FormularioCobranca orcamento={acao.orcamento} aoSalvar={() => setAcao(null)} />
            </>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

export function DetalheDoOrcamento({ orcamento }: { orcamento: OrcamentoDto }) {
  return (
    <div className="space-y-3">
      <DialogHeader>
        <DialogTitle>Orçamento de {orcamento.pacienteNome}</DialogTitle>
      </DialogHeader>
      <p className="text-sm">
        Situação: <strong>{STATUS_DO_ORCAMENTO[orcamento.status ?? 'RASCUNHO']}</strong>. Válido até{' '}
        {formatarData(orcamento.validade)}.
      </p>
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Procedimento</TableHead>
            <TableHead>Qtd.</TableHead>
            <TableHead>Preço</TableHead>
            <TableHead>Subtotal</TableHead>
            <TableHead>Pacote</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {(orcamento.itens ?? []).map((i) => (
            <TableRow key={i.id}>
              <TableCell>{i.procedimentoNome}</TableCell>
              <TableCell>{i.quantidade}</TableCell>
              <TableCell>{formatarMoeda(i.precoUnitario)}</TableCell>
              <TableCell>{formatarMoeda(i.subtotal)}</TableCell>
              <TableCell>{i.pacoteId ? 'Gerado' : 'Não gerado'}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <dl className="grid grid-cols-2 gap-1 text-sm">
        <dt className="text-muted-foreground">Subtotal</dt>
        <dd className="text-right">{formatarMoeda(orcamento.subtotal)}</dd>
        <dt className="text-muted-foreground">Desconto</dt>
        <dd className="text-right">{formatarMoeda(orcamento.desconto)}</dd>
        <dt className="font-medium">Total</dt>
        <dd className="text-right font-medium">{formatarMoeda(orcamento.total)}</dd>
      </dl>
      {orcamento.observacao && <p className="text-muted-foreground text-sm">{orcamento.observacao}</p>}
    </div>
  );
}

function AprovarOrcamento({ orcamento, aoConcluir }: { orcamento: OrcamentoDto; aoConcluir: () => void }) {
  const queryClient = useQueryClient();
  const [gerarPacotes, setGerarPacotes] = useState(false);
  const aprovar = useMutation({
    ...aprovarOrcamentoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosOrcamentos });
      void queryClient.invalidateQueries({ predicate: daOperacao('listarPacotes') });
      toast.success('Orçamento aprovado');
      aoConcluir();
    },
  });
  return (
    <div className="space-y-3">
      <DialogHeader>
        <DialogTitle>Aprovar orçamento</DialogTitle>
      </DialogHeader>
      <p className="text-sm">
        Aprovar o orçamento de {orcamento.pacienteNome}, no total de {formatarMoeda(orcamento.total)}.
      </p>
      {aprovar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(aprovar.error)}
        </p>
      )}
      <label className="flex items-center gap-2 text-sm">
        <input
          type="checkbox"
          checked={gerarPacotes}
          onChange={(e) => setGerarPacotes(e.target.checked)}
          className="size-4"
        />
        Gerar um pacote de sessões para cada item
      </label>
      <Button
        className="w-full"
        disabled={aprovar.isPending}
        onClick={() => aprovar.mutate({ path: { id: orcamento.id ?? '' }, body: { gerarPacotes } })}
      >
        Confirmar aprovação
      </Button>
    </div>
  );
}

function ExcluirOrcamento({ orcamento, aoConcluir }: { orcamento: OrcamentoDto; aoConcluir: () => void }) {
  const queryClient = useQueryClient();
  const excluir = useMutation({
    ...excluirOrcamentoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosOrcamentos });
      toast.success('Orçamento excluído');
      aoConcluir();
    },
  });
  return (
    <div className="space-y-3">
      <DialogHeader>
        <DialogTitle>Excluir orçamento</DialogTitle>
      </DialogHeader>
      <p className="text-sm">
        Excluir o rascunho de {orcamento.pacienteNome}? Ele deixa de aparecer nas listas.
      </p>
      {excluir.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(excluir.error)}
        </p>
      )}
      <Button
        variant="destructive"
        className="w-full"
        disabled={excluir.isPending}
        onClick={() => excluir.mutate({ path: { id: orcamento.id ?? '' } })}
      >
        Excluir rascunho
      </Button>
    </div>
  );
}

function FormularioOrcamento({ orcamento, aoSalvar }: { orcamento?: OrcamentoDto; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const pacientes = useQuery(listarPacientesParaFinanceiroOptions());
  const catalogo = useQuery(listarProcedimentosOptions());
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      pacienteId: orcamento?.pacienteId ?? '',
      validade: orcamento?.validade ?? '',
      desconto: orcamento?.desconto ? String(orcamento.desconto) : '',
      observacao: orcamento?.observacao ?? '',
      itens: orcamento?.itens?.length
        ? orcamento.itens.map((i) => ({
            procedimentoId: i.procedimentoId ?? '',
            quantidade: String(i.quantidade ?? 1),
            precoUnitario: String(i.precoUnitario ?? ''),
          }))
        : [{ procedimentoId: '', quantidade: '1', precoUnitario: '' }],
    },
  });
  const { fields, append, remove } = useFieldArray({ control: form.control, name: 'itens' });
  const itens = useWatch({ control: form.control, name: 'itens' });
  const desconto = useWatch({ control: form.control, name: 'desconto' });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosOrcamentos });
      toast.success('Orçamento salvo');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarOrcamentoMutation(), ...opcoes });
  const atualizar = useMutation({ ...atualizarOrcamentoMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;

  const precoDeTabela = (id: string) => catalogo.data?.find((p) => p.id === id)?.preco ?? 0;
  const subtotal = (itens ?? []).reduce((soma, i) => {
    const qtd = lerNumero(i.quantidade);
    const preco =
      i.precoUnitario.trim() === '' ? precoDeTabela(i.procedimentoId) : lerNumero(i.precoUnitario);
    return soma + (Number.isFinite(qtd) && Number.isFinite(preco) ? qtd * preco : 0);
  }, 0);
  const descontoNumero = desconto?.trim() ? lerNumero(desconto) : 0;

  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => {
        const body = corpoDe(d);
        if (orcamento?.id) atualizar.mutate({ path: { id: orcamento.id }, body });
        else criar.mutate({ body });
      })}
    >
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      <div className="grid gap-3 sm:grid-cols-2">
        <Campo id="pacienteId" rotulo="Paciente" erro={er.pacienteId?.message}>
          <select
            id="pacienteId"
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
          id="validade"
          rotulo="Validade"
          type="date"
          erro={er.validade?.message}
          {...form.register('validade')}
        />
      </div>

      <fieldset className="space-y-2">
        <legend className="text-sm font-medium">Itens</legend>
        {er.itens?.root?.message && <p className="text-destructive text-sm">{er.itens.root.message}</p>}
        {fields.map((campo, indice) => (
          <div key={campo.id} className="grid items-end gap-2 sm:grid-cols-[1fr_5rem_8rem_auto]">
            <Campo
              id={`itens-${indice}-procedimento`}
              rotulo="Procedimento"
              erro={er.itens?.[indice]?.procedimentoId?.message}
            >
              <select
                id={`itens-${indice}-procedimento`}
                className={classeSelect}
                {...form.register(`itens.${indice}.procedimentoId`)}
              >
                <option value="">Selecione</option>
                {(catalogo.data ?? []).map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nome} ({formatarMoeda(p.preco)})
                  </option>
                ))}
              </select>
            </Campo>
            <CampoTexto
              id={`itens-${indice}-quantidade`}
              rotulo="Qtd."
              inputMode="numeric"
              erro={er.itens?.[indice]?.quantidade?.message}
              {...form.register(`itens.${indice}.quantidade`)}
            />
            <CampoTexto
              id={`itens-${indice}-preco`}
              rotulo="Preço (R$)"
              inputMode="decimal"
              placeholder="De tabela"
              erro={er.itens?.[indice]?.precoUnitario?.message}
              {...form.register(`itens.${indice}.precoUnitario`)}
            />
            <Button
              type="button"
              variant="ghost"
              size="sm"
              disabled={fields.length === 1}
              aria-label={`Remover item ${indice + 1}`}
              onClick={() => remove(indice)}
            >
              Remover
            </Button>
          </div>
        ))}
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={() => append({ procedimentoId: '', quantidade: '1', precoUnitario: '' })}
        >
          Adicionar item
        </Button>
      </fieldset>

      <div className="grid gap-3 sm:grid-cols-2">
        <CampoTexto
          id="desconto"
          rotulo="Desconto (R$)"
          inputMode="decimal"
          placeholder="Opcional"
          erro={er.desconto?.message}
          {...form.register('desconto')}
        />
        <CampoTexto
          id="observacao"
          rotulo="Observação"
          placeholder="Opcional"
          erro={er.observacao?.message}
          {...form.register('observacao')}
        />
      </div>
      <p className="text-sm">
        Total estimado: <strong>{formatarMoeda(Math.max(subtotal - descontoNumero, 0))}</strong>
      </p>
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
