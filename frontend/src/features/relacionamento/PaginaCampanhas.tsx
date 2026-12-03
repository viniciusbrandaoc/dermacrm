import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atualizarRegraMutation,
  criarRegraMutation,
  excluirRegraMutation,
  listarProcedimentosOptions,
  listarRegrasOptions,
  listarRetornosOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { RegraDeRetornoDto, RetornoProgramadoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { classeTextarea } from '@/features/procedimentos/AbaModelos';
import { daOperacao, formatarData } from '@/features/procedimentos/formato';
import { useSessao } from '@/stores/sessao';

const dasCampanhas = daOperacao('listarRegras', 'listarRetornos');

const SITUACAO_DO_RETORNO: Record<NonNullable<RetornoProgramadoDto['status']>, string> = {
  PROGRAMADO: 'Programado',
  ENVIADO: 'Enviado',
  CANCELADO: 'Cancelado',
};

const esquema = z.object({
  procedimentoId: z.string().min(1, 'Escolha o procedimento'),
  mesesDepois: z
    .string()
    .refine(
      (v) => Number.isInteger(Number(v)) && Number(v) >= 1 && Number(v) <= 60,
      'Informe de 1 a 60 meses',
    ),
  mensagem: z.string().trim().min(1, 'Escreva a mensagem').max(300, 'No máximo 300 caracteres'),
  ativa: z.boolean(),
});
type Dados = z.infer<typeof esquema>;

/** Campanhas de retorno: regras por procedimento e os contatos de retorno já programados. */
export function PaginaCampanhas() {
  return (
    <section className="space-y-8">
      <Regras />
      <Retornos />
    </section>
  );
}

function Regras() {
  const podeEditar = useSessao((s) => s.pode('CAMPANHA_EDITAR'));
  const queryClient = useQueryClient();
  const consulta = useQuery(listarRegrasOptions());
  const [editando, setEditando] = useState<RegraDeRetornoDto | 'nova' | null>(null);
  const invalidar = () => void queryClient.invalidateQueries({ predicate: dasCampanhas });
  const excluir = useMutation({
    ...excluirRegraMutation(),
    onSuccess: () => {
      invalidar();
      toast.success('Regra excluída');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <div>
      <Cabecalho
        titulo="Campanhas"
        descricao="Depois de cada procedimento realizado, o paciente recebe um aviso de retorno na data da regra. A mensagem não deve ter dado clínico."
        acao={podeEditar && <Button onClick={() => setEditando('nova')}>Nova regra</Button>}
      />
      <h2 className="mb-2 text-lg font-semibold">Regras de retorno</h2>
      <ListaComEstados consulta={consulta} vazio="Nenhuma regra de retorno cadastrada">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Procedimento</TableHead>
                <TableHead>Meses depois</TableHead>
                <TableHead>Mensagem</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((r) => (
                <TableRow key={r.id}>
                  <TableCell className="font-medium">{r.procedimentoNome}</TableCell>
                  <TableCell>{r.mesesDepois}</TableCell>
                  <TableCell className="max-w-md">{r.mensagem}</TableCell>
                  <TableCell>
                    {r.ativa ? <Badge>Ativa</Badge> : <Badge variant="secondary">Inativa</Badge>}
                  </TableCell>
                  <TableCell className="space-x-1 text-right">
                    {podeEditar && (
                      <>
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Editar regra de ${r.procedimentoNome}`}
                          onClick={() => setEditando(r)}
                        >
                          Editar
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          disabled={excluir.isPending}
                          aria-label={`Excluir regra de ${r.procedimentoNome}`}
                          onClick={() => excluir.mutate({ path: { id: r.id ?? '' } })}
                        >
                          Excluir
                        </Button>
                      </>
                    )}
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ListaComEstados>
      <Dialog open={editando !== null} onOpenChange={(aberto) => !aberto && setEditando(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>
              {editando === 'nova' ? 'Nova regra de retorno' : 'Editar regra de retorno'}
            </DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioRegra
              regra={editando === 'nova' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function Retornos() {
  const consulta = useQuery(listarRetornosOptions());
  return (
    <section aria-labelledby="titulo-retornos" className="space-y-2">
      <h2 id="titulo-retornos" className="text-lg font-semibold">
        Retornos programados
      </h2>
      <ListaComEstados consulta={consulta} vazio="Nenhum retorno programado ainda">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Procedimento</TableHead>
                <TableHead>Data prevista</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>Mensagem</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((r) => (
                <TableRow key={r.id}>
                  <TableCell className="font-medium">{r.procedimentoNome}</TableCell>
                  <TableCell>{formatarData(r.dataPrevista)}</TableCell>
                  <TableCell>
                    <Badge variant={r.status === 'PROGRAMADO' ? 'outline' : 'secondary'}>
                      {SITUACAO_DO_RETORNO[r.status ?? 'PROGRAMADO']}
                    </Badge>
                  </TableCell>
                  <TableCell className="max-w-md">{r.mensagem}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ListaComEstados>
    </section>
  );
}

function FormularioRegra({ regra, aoSalvar }: { regra?: RegraDeRetornoDto; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const catalogo = useQuery(listarProcedimentosOptions());
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      procedimentoId: regra?.procedimentoId ?? '',
      mesesDepois: String(regra?.mesesDepois ?? 3),
      mensagem: regra?.mensagem ?? '',
      ativa: regra?.ativa ?? true,
    },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dasCampanhas });
      toast.success('Regra salva');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarRegraMutation(), ...opcoes });
  const atualizar = useMutation({ ...atualizarRegraMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => {
        const body = { ...d, mesesDepois: Number(d.mesesDepois) };
        if (regra?.id) atualizar.mutate({ path: { id: regra.id }, body });
        else criar.mutate({ body });
      })}
    >
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      <Campo id="procedimentoId" rotulo="Procedimento" erro={er.procedimentoId?.message}>
        <select
          id="procedimentoId"
          className={classeSelect}
          disabled={!!regra}
          {...form.register('procedimentoId')}
        >
          <option value="">Selecione</option>
          {(catalogo.data ?? []).map((p) => (
            <option key={p.id} value={p.id}>
              {p.nome}
            </option>
          ))}
        </select>
      </Campo>
      <CampoTexto
        id="mesesDepois"
        rotulo="Meses depois do procedimento"
        type="number"
        min={1}
        max={60}
        erro={er.mesesDepois?.message}
        {...form.register('mesesDepois')}
      />
      <Campo id="mensagem" rotulo="Mensagem curta (sem dado clínico)" erro={er.mensagem?.message}>
        <textarea
          id="mensagem"
          rows={3}
          className={classeTextarea}
          aria-invalid={!!er.mensagem}
          aria-describedby={er.mensagem ? 'mensagem-erro mensagem-ajuda' : 'mensagem-ajuda'}
          {...form.register('mensagem')}
        />
        <p id="mensagem-ajuda" className="text-muted-foreground text-xs">
          Não escreva informação clínica.
        </p>
      </Campo>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" {...form.register('ativa')} />
        Regra ativa
      </label>
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
