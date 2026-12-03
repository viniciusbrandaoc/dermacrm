import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarProdutoMutation,
  criarProdutoMutation,
  listarProdutosOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { ProdutoDto } from '@/api/gerado/types.gen';
import { CampoTexto } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';
import { daOperacao } from './formato';

const dosProdutos = daOperacao('listarProdutos');

const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome').max(120),
  fabricante: z.string().max(120),
  unidadeMedida: z.string().trim().min(1, 'Informe a unidade').max(20),
});
type Dados = z.infer<typeof esquema>;

export function AbaProdutos() {
  const podeEditar = useSessao((s) => s.pode('CATALOGO_EDITAR'));
  const queryClient = useQueryClient();
  const consulta = useQuery(listarProdutosOptions({ query: { inativos: true } }));
  const [editando, setEditando] = useState<ProdutoDto | 'novo' | null>(null);
  const alternar = useMutation({
    ...alterarProdutoMutation(),
    onSuccess: (p) => {
      void queryClient.invalidateQueries({ predicate: dosProdutos });
      toast.success(p.ativo ? 'Produto reativado' : 'Produto desativado');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <div>
      <Cabecalho
        titulo="Produtos"
        descricao="Produtos aplicados nos procedimentos, com a unidade de medida."
        acao={podeEditar && <Button onClick={() => setEditando('novo')}>Novo produto</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum produto cadastrado">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Fabricante</TableHead>
                <TableHead>Unidade</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((p) => (
                <TableRow key={p.id}>
                  <TableCell className="font-medium">{p.nome}</TableCell>
                  <TableCell>{p.fabricante}</TableCell>
                  <TableCell>{p.unidadeMedida}</TableCell>
                  <TableCell>
                    {p.ativo ? <Badge>Ativo</Badge> : <Badge variant="secondary">Inativo</Badge>}
                  </TableCell>
                  <TableCell className="space-x-1 text-right">
                    {podeEditar && (
                      <>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => setEditando(p)}
                          aria-label={`Editar ${p.nome}`}
                        >
                          Editar
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          disabled={alternar.isPending}
                          aria-label={`${p.ativo ? 'Desativar' : 'Reativar'} ${p.nome}`}
                          onClick={() =>
                            alternar.mutate({
                              path: { id: p.id ?? '' },
                              body: {
                                nome: p.nome ?? '',
                                fabricante: p.fabricante,
                                unidadeMedida: p.unidadeMedida ?? '',
                                ativo: !p.ativo,
                              },
                            })
                          }
                        >
                          {p.ativo ? 'Desativar' : 'Reativar'}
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
            <DialogTitle>{editando === 'novo' ? 'Novo produto' : 'Editar produto'}</DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioProduto
              produto={editando === 'novo' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioProduto({ produto, aoSalvar }: { produto?: ProdutoDto; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: produto?.nome ?? '',
      fabricante: produto?.fabricante ?? '',
      unidadeMedida: produto?.unidadeMedida ?? '',
    },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosProdutos });
      toast.success('Produto salvo');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarProdutoMutation(), ...opcoes });
  const atualizar = useMutation({ ...alterarProdutoMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => {
        const body = { ...d, fabricante: d.fabricante.trim() || undefined, ativo: produto?.ativo ?? true };
        if (produto?.id) atualizar.mutate({ path: { id: produto.id }, body });
        else criar.mutate({ body });
      })}
    >
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      <CampoTexto id="nome" rotulo="Nome" erro={er.nome?.message} {...form.register('nome')} />
      <CampoTexto
        id="fabricante"
        rotulo="Fabricante (opcional)"
        erro={er.fabricante?.message}
        {...form.register('fabricante')}
      />
      <CampoTexto
        id="unidadeMedida"
        rotulo="Unidade de medida (U, mL, mg...)"
        erro={er.unidadeMedida?.message}
        {...form.register('unidadeMedida')}
      />
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
