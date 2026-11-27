import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atualizarUnidadeMutation,
  criarUnidadeMutation,
  listarUnidadesOptions,
  listarUnidadesQueryKey,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { UnidadeDto } from '@/api/gerado/types.gen';
import { CampoTexto } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';

const vazioParaNulo = (v: string) => (v.trim() === '' ? undefined : v.trim());
const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome').max(120),
  telefone: z.string().max(20),
  cep: z.string().regex(/^(\d{8})?$/, 'CEP com 8 dígitos, só números'),
  logradouro: z.string().max(160),
  numero: z.string().max(20),
  bairro: z.string().max(80),
  cidade: z.string().max(80),
  uf: z.string().regex(/^([A-Z]{2})?$/, 'UF com 2 letras maiúsculas'),
  ativa: z.boolean(),
});
type Dados = z.infer<typeof esquema>;

export function PaginaUnidades() {
  const consulta = useQuery(listarUnidadesOptions());
  const [editando, setEditando] = useState<UnidadeDto | 'nova' | null>(null);
  const podeEditar = useSessao((s) => s.pode('ESTRUTURA_EDITAR'));
  return (
    <section>
      <Cabecalho
        titulo="Unidades"
        descricao="Endereços onde a clínica atende."
        acao={podeEditar && <Button onClick={() => setEditando('nova')}>Nova unidade</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhuma unidade cadastrada">
        {(unidades) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Cidade</TableHead>
                <TableHead>Telefone</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {unidades.map((u) => (
                <TableRow key={u.id}>
                  <TableCell className="font-medium">{u.nome}</TableCell>
                  <TableCell>{u.endereco?.cidade}</TableCell>
                  <TableCell>{u.telefone}</TableCell>
                  <TableCell>
                    {u.ativa ? <Badge>Ativa</Badge> : <Badge variant="secondary">Inativa</Badge>}
                  </TableCell>
                  <TableCell className="text-right">
                    {podeEditar && (
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => setEditando(u)}
                        aria-label={`Editar ${u.nome}`}
                      >
                        Editar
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
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{editando === 'nova' ? 'Nova unidade' : 'Editar unidade'}</DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioUnidade
              unidade={editando === 'nova' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}

function FormularioUnidade({ unidade, aoSalvar }: { unidade?: UnidadeDto; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const e = unidade?.endereco;
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: unidade?.nome ?? '',
      telefone: unidade?.telefone ?? '',
      cep: e?.cep ?? '',
      logradouro: e?.logradouro ?? '',
      numero: e?.numero ?? '',
      bairro: e?.bairro ?? '',
      cidade: e?.cidade ?? '',
      uf: e?.uf ?? '',
      ativa: unidade?.ativa ?? true,
    },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: listarUnidadesQueryKey() });
      toast.success('Unidade salva');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarUnidadeMutation(), ...opcoes });
  const atualizar = useMutation({ ...atualizarUnidadeMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;

  function enviar(d: Dados) {
    const body = {
      nome: d.nome,
      telefone: vazioParaNulo(d.telefone),
      ativa: d.ativa,
      endereco: {
        cep: vazioParaNulo(d.cep),
        logradouro: vazioParaNulo(d.logradouro),
        numero: vazioParaNulo(d.numero),
        bairro: vazioParaNulo(d.bairro),
        cidade: vazioParaNulo(d.cidade),
        uf: vazioParaNulo(d.uf),
      },
    };
    if (unidade?.id) atualizar.mutate({ path: { id: unidade.id }, body });
    else criar.mutate({ body });
  }

  const er = form.formState.errors;
  return (
    <form noValidate onSubmit={form.handleSubmit(enviar)} className="grid gap-3 sm:grid-cols-2">
      {erro && (
        <p role="alert" className="text-destructive sm:col-span-2">
          {mensagemDeErro(erro)}
        </p>
      )}
      <CampoTexto
        id="nome"
        rotulo="Nome"
        erro={er.nome?.message}
        className="sm:col-span-2"
        {...form.register('nome')}
      />
      <CampoTexto
        id="telefone"
        rotulo="Telefone"
        erro={er.telefone?.message}
        {...form.register('telefone')}
      />
      <CampoTexto
        id="cep"
        rotulo="CEP"
        inputMode="numeric"
        erro={er.cep?.message}
        {...form.register('cep')}
      />
      <CampoTexto
        id="logradouro"
        rotulo="Logradouro"
        className="sm:col-span-2"
        {...form.register('logradouro')}
      />
      <CampoTexto id="numero" rotulo="Número" {...form.register('numero')} />
      <CampoTexto id="bairro" rotulo="Bairro" {...form.register('bairro')} />
      <CampoTexto id="cidade" rotulo="Cidade" {...form.register('cidade')} />
      <CampoTexto id="uf" rotulo="UF" maxLength={2} erro={er.uf?.message} {...form.register('uf')} />
      {unidade && (
        <label className="flex items-center gap-2 text-sm sm:col-span-2">
          <input type="checkbox" className="size-4" {...form.register('ativa')} /> Unidade ativa
        </label>
      )}
      <Button type="submit" className="sm:col-span-2" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
