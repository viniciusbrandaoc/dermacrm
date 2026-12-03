import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  cancelarPacoteMutation,
  listarPacotesOptions,
  listarProcedimentosOptions,
  listarProdutosAplicadosOptions,
  listarProdutosOptions,
  registrarProdutoAplicadoMutation,
  venderPacoteMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';
import { daOperacao, formatarData, formatarMoeda, lerNumero, STATUS_DO_PACOTE } from './formato';

const dosPacotes = daOperacao('listarPacotes');
const dasAplicacoes = daOperacao('listarProdutosAplicados');
const hoje = () => new Date().toISOString().slice(0, 10);

const esquemaVenda = z.object({
  procedimentoId: z.string().min(1, 'Escolha o procedimento'),
  quantidade: z
    .string()
    .refine(
      (v) => Number.isInteger(lerNumero(v)) && lerNumero(v) >= 1 && lerNumero(v) <= 100,
      'De 1 a 100 sessões',
    ),
  valorTotal: z.string().refine((v) => v.trim() !== '' && lerNumero(v) >= 0, 'Informe o valor'),
  validade: z
    .string()
    .min(1, 'Informe a validade')
    .refine((v) => v >= hoje(), 'A validade não pode estar no passado'),
});
type DadosVenda = z.infer<typeof esquemaVenda>;

const esquemaAplicacao = z.object({
  produtoId: z.string().min(1, 'Escolha o produto'),
  lote: z.string().trim().min(1, 'Informe o lote').max(60),
  validade: z
    .string()
    .min(1, 'Informe a validade do lote')
    .refine((v) => v >= hoje(), 'Lote vencido'),
  quantidade: z.string().refine((v) => v.trim() !== '' && lerNumero(v) >= 0.01, 'Informe a quantidade'),
});
type DadosAplicacao = z.infer<typeof esquemaAplicacao>;

/** Aba "Pacotes" do paciente: venda, saldo, cancelamento e produtos aplicados. */
export function PacotesDoPaciente({ pacienteId }: { pacienteId: string }) {
  const podeVender = useSessao((s) => s.pode('PACOTE_VENDER'));
  const podeRegistrar = useSessao((s) => s.pode('PROCEDIMENTO_REGISTRAR'));
  const consulta = useQuery(listarPacotesOptions({ path: { pacienteId } }));
  const [vendendo, setVendendo] = useState(false);
  const [cancelando, setCancelando] = useState<{ id: string; nome: string } | null>(null);
  return (
    <div className="space-y-8">
      <div>
        <Cabecalho
          titulo="Pacotes"
          descricao="Sessões compradas, saldo e validade."
          acao={podeVender && <Button onClick={() => setVendendo(true)}>Vender pacote</Button>}
        />
        <ListaComEstados consulta={consulta} vazio="Este paciente não tem pacotes">
          {(lista) => (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Procedimento</TableHead>
                  <TableHead>Saldo</TableHead>
                  <TableHead>Valor</TableHead>
                  <TableHead>Validade</TableHead>
                  <TableHead>Situação</TableHead>
                  <TableHead>
                    <span className="sr-only">Ações</span>
                  </TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {lista.map((p) => (
                  <TableRow key={p.id}>
                    <TableCell className="font-medium">{p.procedimentoNome}</TableCell>
                    <TableCell>
                      {p.saldo} de {p.quantidade} sessões
                    </TableCell>
                    <TableCell>{formatarMoeda(p.valorTotal)}</TableCell>
                    <TableCell>{formatarData(p.validade)}</TableCell>
                    <TableCell>
                      <Badge variant={p.status === 'ATIVO' ? 'default' : 'secondary'}>
                        {p.status ? STATUS_DO_PACOTE[p.status] : ''}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-right">
                      {podeVender && p.status !== 'CANCELADO' && (
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Cancelar pacote de ${p.procedimentoNome}`}
                          onClick={() => setCancelando({ id: p.id ?? '', nome: p.procedimentoNome ?? '' })}
                        >
                          Cancelar
                        </Button>
                      )}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </ListaComEstados>
      </div>
      {podeRegistrar && <ProdutosAplicados pacienteId={pacienteId} />}
      <Dialog open={cancelando !== null} onOpenChange={(aberto) => !aberto && setCancelando(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Cancelar pacote de {cancelando?.nome}</DialogTitle>
          </DialogHeader>
          {cancelando && <FormularioCancelamento id={cancelando.id} aoSalvar={() => setCancelando(null)} />}
        </DialogContent>
      </Dialog>
      <Dialog open={vendendo} onOpenChange={setVendendo}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Vender pacote</DialogTitle>
          </DialogHeader>
          {vendendo && <FormularioVenda pacienteId={pacienteId} aoSalvar={() => setVendendo(false)} />}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioCancelamento({ id, aoSalvar }: { id: string; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const form = useForm<{ motivo: string }>({
    resolver: zodResolver(z.object({ motivo: z.string().trim().min(3, 'Informe o motivo').max(500) })),
    defaultValues: { motivo: '' },
  });
  const cancelar = useMutation({
    ...cancelarPacoteMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosPacotes });
      toast.success('Pacote cancelado');
      aoSalvar();
    },
  });
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => cancelar.mutate({ path: { id }, body: d }))}
    >
      <p className="text-muted-foreground text-sm">O registro permanece no histórico, com o motivo.</p>
      {cancelar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(cancelar.error)}
        </p>
      )}
      <CampoTexto
        id="motivoCancelamento"
        rotulo="Motivo do cancelamento"
        erro={form.formState.errors.motivo?.message}
        {...form.register('motivo')}
      />
      <Button type="submit" className="w-full" disabled={cancelar.isPending}>
        Confirmar cancelamento
      </Button>
    </form>
  );
}

function FormularioVenda({ pacienteId, aoSalvar }: { pacienteId: string; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const procedimentos = useQuery(listarProcedimentosOptions());
  const form = useForm<DadosVenda>({
    resolver: zodResolver(esquemaVenda),
    defaultValues: { procedimentoId: '', quantidade: '6', valorTotal: '', validade: '' },
  });
  const vender = useMutation({
    ...venderPacoteMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosPacotes });
      toast.success('Pacote vendido');
      aoSalvar();
    },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) =>
        vender.mutate({
          path: { pacienteId },
          body: {
            procedimentoId: d.procedimentoId,
            quantidade: lerNumero(d.quantidade),
            valorTotal: lerNumero(d.valorTotal),
            validade: d.validade,
          },
        }),
      )}
    >
      {vender.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(vender.error)}
        </p>
      )}
      <Campo id="procedimentoId" rotulo="Procedimento" erro={er.procedimentoId?.message}>
        <select
          id="procedimentoId"
          className={classeSelect}
          aria-invalid={!!er.procedimentoId}
          {...form.register('procedimentoId')}
        >
          <option value="">Escolha</option>
          {procedimentos.data?.map((p) => (
            <option key={p.id} value={p.id}>
              {p.nome}
            </option>
          ))}
        </select>
      </Campo>
      <div className="grid gap-3 sm:grid-cols-3">
        <CampoTexto
          id="quantidade"
          rotulo="Sessões"
          inputMode="numeric"
          erro={er.quantidade?.message}
          {...form.register('quantidade')}
        />
        <CampoTexto
          id="valorTotal"
          rotulo="Valor total (R$)"
          inputMode="decimal"
          erro={er.valorTotal?.message}
          {...form.register('valorTotal')}
        />
        <CampoTexto
          id="validade"
          rotulo="Validade"
          type="date"
          erro={er.validade?.message}
          {...form.register('validade')}
        />
      </div>
      <Button type="submit" className="w-full" disabled={vender.isPending}>
        Vender
      </Button>
    </form>
  );
}

function ProdutosAplicados({ pacienteId }: { pacienteId: string }) {
  const consulta = useQuery(listarProdutosAplicadosOptions({ path: { pacienteId } }));
  const [registrando, setRegistrando] = useState(false);
  return (
    <div>
      <Cabecalho
        titulo="Produtos aplicados"
        descricao="Produto, lote e validade de cada aplicação."
        acao={<Button onClick={() => setRegistrando(true)}>Registrar aplicação</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum produto aplicado neste paciente">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Produto</TableHead>
                <TableHead>Quantidade</TableHead>
                <TableHead>Lote</TableHead>
                <TableHead>Validade do lote</TableHead>
                <TableHead>Aplicado em</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((a) => (
                <TableRow key={a.id}>
                  <TableCell className="font-medium">{a.produtoNome}</TableCell>
                  <TableCell>
                    {a.quantidade} {a.unidadeMedida}
                  </TableCell>
                  <TableCell>{a.lote}</TableCell>
                  <TableCell>{formatarData(a.validade)}</TableCell>
                  <TableCell>{a.aplicadoEm ? new Date(a.aplicadoEm).toLocaleString('pt-BR') : ''}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ListaComEstados>
      <Dialog open={registrando} onOpenChange={setRegistrando}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Registrar aplicação</DialogTitle>
          </DialogHeader>
          {registrando && (
            <FormularioAplicacao pacienteId={pacienteId} aoSalvar={() => setRegistrando(false)} />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioAplicacao({ pacienteId, aoSalvar }: { pacienteId: string; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const produtos = useQuery(listarProdutosOptions());
  const form = useForm<DadosAplicacao>({
    resolver: zodResolver(esquemaAplicacao),
    defaultValues: { produtoId: '', lote: '', validade: '', quantidade: '' },
  });
  const registrar = useMutation({
    ...registrarProdutoAplicadoMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dasAplicacoes });
      toast.success('Aplicação registrada');
      aoSalvar();
    },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) =>
        registrar.mutate({
          path: { pacienteId },
          body: {
            produtoId: d.produtoId,
            lote: d.lote,
            validade: d.validade,
            quantidade: lerNumero(d.quantidade),
          },
        }),
      )}
    >
      {registrar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(registrar.error)}
        </p>
      )}
      <Campo id="produtoId" rotulo="Produto" erro={er.produtoId?.message}>
        <select
          id="produtoId"
          className={classeSelect}
          aria-invalid={!!er.produtoId}
          {...form.register('produtoId')}
        >
          <option value="">Escolha</option>
          {produtos.data?.map((p) => (
            <option key={p.id} value={p.id}>
              {p.nome} ({p.unidadeMedida})
            </option>
          ))}
        </select>
      </Campo>
      <div className="grid gap-3 sm:grid-cols-3">
        <CampoTexto id="lote" rotulo="Lote" erro={er.lote?.message} {...form.register('lote')} />
        <CampoTexto
          id="validadeLote"
          rotulo="Validade do lote"
          type="date"
          erro={er.validade?.message}
          {...form.register('validade')}
        />
        <CampoTexto
          id="quantidadeAplicada"
          rotulo="Quantidade"
          inputMode="decimal"
          erro={er.quantidade?.message}
          {...form.register('quantidade')}
        />
      </div>
      <Button type="submit" className="w-full" disabled={registrar.isPending}>
        Registrar
      </Button>
    </form>
  );
}
