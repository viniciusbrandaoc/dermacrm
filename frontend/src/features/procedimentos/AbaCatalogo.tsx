import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarProcedimentoMutation,
  criarProcedimentoMutation,
  listarProcedimentosOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { ProcedimentoDto, ProcedimentoRequest } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';
import { CATEGORIAS, daOperacao, formatarMoeda, lerNumero } from './formato';

const doCatalogo = daOperacao('listarProcedimentos');

const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome').max(120),
  categoria: z.enum(['CLINICO', 'CIRURGICO', 'ESTETICO']),
  duracaoMinutos: z
    .string()
    .refine(
      (v) => Number.isInteger(lerNumero(v)) && lerNumero(v) >= 1 && lerNumero(v) <= 480,
      'De 1 a 480 minutos',
    ),
  preco: z.string().refine((v) => v.trim() !== '' && lerNumero(v) >= 0, 'Informe o preço'),
  intervaloRetornoDias: z
    .string()
    .refine(
      (v) => v.trim() === '' || (Number.isInteger(lerNumero(v)) && lerNumero(v) >= 1 && lerNumero(v) <= 3650),
      'De 1 a 3650 dias',
    ),
});
type Dados = z.infer<typeof esquema>;

function corpoDe(d: Dados, ativo: boolean): ProcedimentoRequest {
  return {
    nome: d.nome,
    categoria: d.categoria,
    duracaoMinutos: lerNumero(d.duracaoMinutos),
    preco: lerNumero(d.preco),
    intervaloRetornoDias:
      d.intervaloRetornoDias.trim() === '' ? undefined : lerNumero(d.intervaloRetornoDias),
    ativo,
  };
}

export function AbaCatalogo() {
  const podeEditar = useSessao((s) => s.pode('CATALOGO_EDITAR'));
  const queryClient = useQueryClient();
  const consulta = useQuery(listarProcedimentosOptions({ query: { inativos: true } }));
  const [editando, setEditando] = useState<ProcedimentoDto | 'novo' | null>(null);
  const alternar = useMutation({
    ...alterarProcedimentoMutation(),
    onSuccess: (p) => {
      void queryClient.invalidateQueries({ predicate: doCatalogo });
      toast.success(p.ativo ? 'Procedimento reativado' : 'Procedimento desativado');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <div>
      <Cabecalho
        titulo="Catálogo de procedimentos"
        descricao="Procedimentos oferecidos, com duração, preço e prazo de retorno."
        acao={podeEditar && <Button onClick={() => setEditando('novo')}>Novo procedimento</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum procedimento cadastrado">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Categoria</TableHead>
                <TableHead>Duração</TableHead>
                <TableHead>Preço</TableHead>
                <TableHead>Retorno</TableHead>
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
                  <TableCell>{p.categoria ? CATEGORIAS[p.categoria] : ''}</TableCell>
                  <TableCell>{p.duracaoMinutos} min</TableCell>
                  <TableCell>{formatarMoeda(p.preco)}</TableCell>
                  <TableCell>
                    {p.intervaloRetornoDias ? `${p.intervaloRetornoDias} dias` : 'Sem retorno'}
                  </TableCell>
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
                                categoria: p.categoria ?? 'CLINICO',
                                duracaoMinutos: p.duracaoMinutos ?? 30,
                                preco: p.preco ?? 0,
                                intervaloRetornoDias: p.intervaloRetornoDias,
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
            <DialogTitle>{editando === 'novo' ? 'Novo procedimento' : 'Editar procedimento'}</DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioProcedimento
              procedimento={editando === 'novo' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioProcedimento({
  procedimento,
  aoSalvar,
}: {
  procedimento?: ProcedimentoDto;
  aoSalvar: () => void;
}) {
  const queryClient = useQueryClient();
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: procedimento?.nome ?? '',
      categoria: procedimento?.categoria ?? 'ESTETICO',
      duracaoMinutos: String(procedimento?.duracaoMinutos ?? 30),
      preco: procedimento?.preco === undefined ? '' : String(procedimento.preco),
      intervaloRetornoDias: procedimento?.intervaloRetornoDias
        ? String(procedimento.intervaloRetornoDias)
        : '',
    },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: doCatalogo });
      toast.success('Procedimento salvo');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarProcedimentoMutation(), ...opcoes });
  const atualizar = useMutation({ ...alterarProcedimentoMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => {
        const body = corpoDe(d, procedimento?.ativo ?? true);
        if (procedimento?.id) atualizar.mutate({ path: { id: procedimento.id }, body });
        else criar.mutate({ body });
      })}
    >
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      <CampoTexto id="nome" rotulo="Nome" erro={er.nome?.message} {...form.register('nome')} />
      <Campo id="categoria" rotulo="Categoria">
        <select id="categoria" className={classeSelect} {...form.register('categoria')}>
          {Object.entries(CATEGORIAS).map(([valor, rotulo]) => (
            <option key={valor} value={valor}>
              {rotulo}
            </option>
          ))}
        </select>
      </Campo>
      <div className="grid gap-3 sm:grid-cols-3">
        <CampoTexto
          id="duracaoMinutos"
          rotulo="Duração (min)"
          inputMode="numeric"
          erro={er.duracaoMinutos?.message}
          {...form.register('duracaoMinutos')}
        />
        <CampoTexto
          id="preco"
          rotulo="Preço (R$)"
          inputMode="decimal"
          erro={er.preco?.message}
          {...form.register('preco')}
        />
        <CampoTexto
          id="intervaloRetornoDias"
          rotulo="Retorno em (dias)"
          inputMode="numeric"
          placeholder="Opcional"
          erro={er.intervaloRetornoDias?.message}
          {...form.register('intervaloRetornoDias')}
        />
      </div>
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
