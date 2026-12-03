import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarModeloMutation,
  criarModeloMutation,
  listarModelosOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { ModeloTermoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';
import { daOperacao } from './formato';

const dosModelos = daOperacao('listarModelos');

const esquema = z.object({
  titulo: z.string().trim().min(1, 'Informe o título').max(160),
  conteudo: z.string().trim().min(1, 'Informe o texto do termo').max(20000),
});
type Dados = z.infer<typeof esquema>;

export const classeTextarea =
  'border-input bg-background focus-visible:ring-ring/50 w-full rounded-md border px-3 py-2 text-sm shadow-xs outline-none focus-visible:ring-[3px]';

export function AbaModelos() {
  const podeEditar = useSessao((s) => s.pode('TERMO_MODELO_EDITAR'));
  const queryClient = useQueryClient();
  const consulta = useQuery(listarModelosOptions({ query: { inativos: true } }));
  const [editando, setEditando] = useState<ModeloTermoDto | 'novo' | null>(null);
  const alternar = useMutation({
    ...alterarModeloMutation(),
    onSuccess: (m) => {
      void queryClient.invalidateQueries({ predicate: dosModelos });
      toast.success(m.ativo ? 'Modelo reativado' : 'Modelo desativado');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <div>
      <Cabecalho
        titulo="Modelos de termo"
        descricao="Termos de consentimento. Mudar o texto cria uma nova versão; o que já foi assinado não muda."
        acao={podeEditar && <Button onClick={() => setEditando('novo')}>Novo modelo</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum modelo de termo cadastrado">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Título</TableHead>
                <TableHead>Versão</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((m) => (
                <TableRow key={m.id}>
                  <TableCell className="font-medium">{m.titulo}</TableCell>
                  <TableCell>v{m.versaoTexto}</TableCell>
                  <TableCell>
                    {m.ativo ? <Badge>Ativo</Badge> : <Badge variant="secondary">Inativo</Badge>}
                  </TableCell>
                  <TableCell className="space-x-1 text-right">
                    {podeEditar && (
                      <>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => setEditando(m)}
                          aria-label={`Editar ${m.titulo}`}
                        >
                          Editar
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          disabled={alternar.isPending}
                          aria-label={`${m.ativo ? 'Desativar' : 'Reativar'} ${m.titulo}`}
                          onClick={() =>
                            alternar.mutate({
                              path: { id: m.id ?? '' },
                              body: { titulo: m.titulo ?? '', conteudo: m.conteudo ?? '', ativo: !m.ativo },
                            })
                          }
                        >
                          {m.ativo ? 'Desativar' : 'Reativar'}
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
              {editando === 'novo' ? 'Novo modelo de termo' : 'Editar modelo de termo'}
            </DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioModelo
              modelo={editando === 'novo' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioModelo({ modelo, aoSalvar }: { modelo?: ModeloTermoDto; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: { titulo: modelo?.titulo ?? '', conteudo: modelo?.conteudo ?? '' },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosModelos });
      toast.success('Modelo salvo');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarModeloMutation(), ...opcoes });
  const atualizar = useMutation({ ...alterarModeloMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => {
        const body = { ...d, ativo: modelo?.ativo ?? true };
        if (modelo?.id) atualizar.mutate({ path: { id: modelo.id }, body });
        else criar.mutate({ body });
      })}
    >
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      <CampoTexto id="titulo" rotulo="Título" erro={er.titulo?.message} {...form.register('titulo')} />
      <Campo id="conteudo" rotulo="Texto do termo" erro={er.conteudo?.message}>
        <textarea
          id="conteudo"
          rows={8}
          className={classeTextarea}
          aria-invalid={!!er.conteudo}
          aria-describedby={er.conteudo ? 'conteudo-erro' : undefined}
          {...form.register('conteudo')}
        />
      </Campo>
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
