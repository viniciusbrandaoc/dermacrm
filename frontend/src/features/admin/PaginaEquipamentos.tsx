import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atualizarEquipamentoMutation,
  criarEquipamentoMutation,
  listarEquipamentosOptions,
  listarEquipamentosQueryKey,
  listarUnidadesOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { EquipamentoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { TIPOS_DE_EQUIPAMENTO } from '@/lib/rotulos';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';

const esquema = z.object({
  unidadeId: z.string().min(1, 'Escolha a unidade'),
  nome: z.string().trim().min(1, 'Informe o nome').max(80),
  tipo: z.enum(['LASER', 'LUZ_PULSADA', 'DERMATOSCOPIO', 'CRIOCIRURGIA', 'RADIOFREQUENCIA', 'OUTRO']),
  numeroSerie: z.string().max(60),
  ativo: z.boolean(),
});
type Dados = z.infer<typeof esquema>;

export function PaginaEquipamentos() {
  const consulta = useQuery(listarEquipamentosOptions());
  const unidades = useQuery(listarUnidadesOptions());
  const nomeDaUnidade = (id?: string) => unidades.data?.find((u) => u.id === id)?.nome ?? '';
  const [editando, setEditando] = useState<EquipamentoDto | 'nova' | null>(null);
  return (
    <section>
      <Cabecalho
        titulo="Equipamentos"
        descricao="Lasers e outros aparelhos reservados na agenda."
        acao={<Button onClick={() => setEditando('nova')}>Novo equipamento</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum equipamento cadastrado">
        {(salas) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Unidade</TableHead>
                <TableHead>Tipo</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {salas.map((s) => (
                <TableRow key={s.id}>
                  <TableCell className="font-medium">{s.nome}</TableCell>
                  <TableCell>{nomeDaUnidade(s.unidadeId)}</TableCell>
                  <TableCell>{s.tipo ? TIPOS_DE_EQUIPAMENTO[s.tipo] : ''}</TableCell>
                  <TableCell>
                    {s.ativo ? <Badge>Ativo</Badge> : <Badge variant="secondary">Inativo</Badge>}
                  </TableCell>
                  <TableCell className="text-right">
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setEditando(s)}
                      aria-label={`Editar ${s.nome}`}
                    >
                      Editar
                    </Button>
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
            <DialogTitle>{editando === 'nova' ? 'Novo equipamento' : 'Editar equipamento'}</DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioEquipamento
              equipamento={editando === 'nova' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}

function FormularioEquipamento({
  equipamento: sala,
  aoSalvar,
}: {
  equipamento?: EquipamentoDto;
  aoSalvar: () => void;
}) {
  const queryClient = useQueryClient();
  const unidades = useQuery(listarUnidadesOptions());
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      unidadeId: sala?.unidadeId ?? '',
      nome: sala?.nome ?? '',
      tipo: sala?.tipo ?? 'LASER',
      numeroSerie: sala?.numeroSerie ?? '',
      ativo: sala?.ativo ?? true,
    },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: listarEquipamentosQueryKey() });
      toast.success('Equipamento salvo');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarEquipamentoMutation(), ...opcoes });
  const atualizar = useMutation({ ...atualizarEquipamentoMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit(({ numeroSerie, ...resto }) => {
        const body = { ...resto, numeroSerie: numeroSerie.trim() || undefined };
        if (sala?.id) atualizar.mutate({ path: { id: sala.id }, body });
        else criar.mutate({ body });
      })}
    >
      {erro && (
        <p role="alert" className="text-destructive">
          {mensagemDeErro(erro)}
        </p>
      )}
      <Campo id="unidadeId" rotulo="Unidade" erro={er.unidadeId?.message}>
        <select
          id="unidadeId"
          className={classeSelect}
          aria-invalid={!!er.unidadeId}
          {...form.register('unidadeId')}
        >
          <option value="">Escolha</option>
          {unidades.data?.map((u) => (
            <option key={u.id} value={u.id}>
              {u.nome}
            </option>
          ))}
        </select>
      </Campo>
      <CampoTexto id="nome" rotulo="Nome" erro={er.nome?.message} {...form.register('nome')} />
      <CampoTexto id="numeroSerie" rotulo="Número de série" {...form.register('numeroSerie')} />
      <Campo id="tipo" rotulo="Tipo">
        <select id="tipo" className={classeSelect} {...form.register('tipo')}>
          {Object.entries(TIPOS_DE_EQUIPAMENTO).map(([valor, rotulo]) => (
            <option key={valor} value={valor}>
              {rotulo}
            </option>
          ))}
        </select>
      </Campo>
      {sala && (
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" className="size-4" {...form.register('ativo')} /> Equipamento ativo
        </label>
      )}
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
