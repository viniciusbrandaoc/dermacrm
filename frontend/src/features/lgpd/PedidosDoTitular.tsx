import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atenderPedidoDoTitularMutation,
  listarPedidosDoTitularOptions,
  listarPedidosDoTitularQueryKey,
  recusarPedidoDoTitularMutation,
  registrarPedidoDoTitularMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { PedidoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatarDataHora } from '@/features/procedimentos/formato';
import { useSessao } from '@/stores/sessao';

type CampoDoPedido = NonNullable<PedidoDto['campo']>;

export const CAMPOS: Record<CampoDoPedido, string> = {
  NOME: 'Nome',
  NOME_SOCIAL: 'Nome social',
  DATA_NASCIMENTO: 'Data de nascimento',
  SEXO: 'Sexo',
  CPF: 'CPF',
  TELEFONE: 'Telefone',
  EMAIL: 'Email',
  ENDERECO: 'Endereço',
  ALERGIAS: 'Alergias',
  CONVENIO: 'Convênio',
  OUTRO: 'Outro dado',
};

const STATUS: Record<NonNullable<PedidoDto['status']>, string> = {
  ABERTO: 'Aberto',
  ATENDIDO: 'Atendido',
  RECUSADO: 'Recusado',
};

const esquemaPedido = z.object({
  campo: z.enum(Object.keys(CAMPOS) as [CampoDoPedido, ...CampoDoPedido[]], 'Escolha o campo'),
  valorPedido: z.string().trim().min(1, 'Informe o valor pedido').max(500),
});
type DadosDoPedido = z.infer<typeof esquemaPedido>;

const esquemaRecusa = z.object({ motivo: z.string().trim().min(3, 'Informe o motivo').max(500) });
type DadosDaRecusa = z.infer<typeof esquemaRecusa>;

/**
 * Aba "Pedidos do titular": correções cadastrais pedidas pelo paciente (LGPD art. 18, III). A recepção altera o
 * cadastro pela aba Cadastro e só então marca o pedido como atendido; este painel não muda o cadastro sozinho.
 */
export function PedidosDoTitular({ pacienteId }: { pacienteId: string }) {
  const podeEditar = useSessao((s) => s.pode('PACIENTE_EDITAR'));
  const consulta = useQuery(listarPedidosDoTitularOptions({ path: { pacienteId } }));
  const queryClient = useQueryClient();
  const [registrando, setRegistrando] = useState(false);
  const [recusando, setRecusando] = useState<PedidoDto | null>(null);
  const atualizar = () =>
    queryClient.invalidateQueries({ queryKey: listarPedidosDoTitularQueryKey({ path: { pacienteId } }) });
  const atender = useMutation({
    ...atenderPedidoDoTitularMutation(),
    onSuccess: () => {
      void atualizar();
      toast.success('Pedido marcado como atendido');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <div>
      <Cabecalho
        titulo="Pedidos do titular"
        descricao="Correções de cadastro pedidas pelo próprio paciente. Altere o dado na aba Cadastro e depois marque o pedido como atendido."
        acao={podeEditar ? <Button onClick={() => setRegistrando(true)}>Registrar pedido</Button> : undefined}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum pedido registrado">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Campo</TableHead>
                <TableHead>Valor pedido</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>Registrado em</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((p) => (
                <TableRow key={p.id}>
                  <TableCell className="font-medium">{p.campo ? CAMPOS[p.campo] : ''}</TableCell>
                  <TableCell>{p.valorPedido}</TableCell>
                  <TableCell>
                    <Badge variant={p.status === 'ABERTO' ? 'default' : 'secondary'}>
                      {p.status ? STATUS[p.status] : ''}
                    </Badge>
                    {p.motivoRecusa && (
                      <p className="text-muted-foreground mt-1 text-xs">Motivo: {p.motivoRecusa}</p>
                    )}
                  </TableCell>
                  <TableCell>{formatarDataHora(p.criadoEm)}</TableCell>
                  <TableCell className="space-x-1 text-right">
                    {podeEditar && p.status === 'ABERTO' && (
                      <>
                        <Button
                          variant="outline"
                          size="sm"
                          disabled={atender.isPending}
                          onClick={() => atender.mutate({ path: { pacienteId, pedidoId: p.id ?? '' } })}
                        >
                          Marcar como atendido
                        </Button>
                        <Button variant="ghost" size="sm" onClick={() => setRecusando(p)}>
                          Recusar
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
      <Dialog open={registrando} onOpenChange={setRegistrando}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Registrar pedido de correção</DialogTitle>
          </DialogHeader>
          {registrando && (
            <FormularioDePedido
              pacienteId={pacienteId}
              aoSalvar={() => {
                void atualizar();
                setRegistrando(false);
              }}
            />
          )}
        </DialogContent>
      </Dialog>
      <Dialog open={recusando !== null} onOpenChange={(aberto) => !aberto && setRecusando(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Recusar pedido</DialogTitle>
          </DialogHeader>
          {recusando && (
            <FormularioDeRecusa
              pacienteId={pacienteId}
              pedidoId={recusando.id ?? ''}
              aoSalvar={() => {
                void atualizar();
                setRecusando(null);
              }}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function FormularioDePedido({ pacienteId, aoSalvar }: { pacienteId: string; aoSalvar: () => void }) {
  const form = useForm<DadosDoPedido>({
    resolver: zodResolver(esquemaPedido),
    defaultValues: { campo: undefined, valorPedido: '' },
  });
  const registrar = useMutation({
    ...registrarPedidoDoTitularMutation(),
    onSuccess: () => {
      toast.success('Pedido registrado');
      aoSalvar();
    },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => registrar.mutate({ path: { pacienteId }, body: d }))}
    >
      {registrar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(registrar.error)}
        </p>
      )}
      <Campo id="campo" rotulo="Campo a corrigir" erro={er.campo?.message}>
        <select id="campo" className={classeSelect} aria-invalid={!!er.campo} {...form.register('campo')}>
          <option value="">Escolha</option>
          {Object.entries(CAMPOS).map(([valor, rotulo]) => (
            <option key={valor} value={valor}>
              {rotulo}
            </option>
          ))}
        </select>
      </Campo>
      <CampoTexto
        id="valorPedido"
        rotulo="Valor correto pedido pelo titular"
        erro={er.valorPedido?.message}
        {...form.register('valorPedido')}
      />
      <Button type="submit" className="w-full" disabled={registrar.isPending}>
        Registrar
      </Button>
    </form>
  );
}

function FormularioDeRecusa({
  pacienteId,
  pedidoId,
  aoSalvar,
}: {
  pacienteId: string;
  pedidoId: string;
  aoSalvar: () => void;
}) {
  const form = useForm<DadosDaRecusa>({
    resolver: zodResolver(esquemaRecusa),
    defaultValues: { motivo: '' },
  });
  const recusar = useMutation({
    ...recusarPedidoDoTitularMutation(),
    onSuccess: () => {
      toast.success('Pedido recusado');
      aoSalvar();
    },
  });
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) => recusar.mutate({ path: { pacienteId, pedidoId }, body: d }))}
    >
      {recusar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(recusar.error)}
        </p>
      )}
      <CampoTexto
        id="motivo"
        rotulo="Motivo da recusa"
        erro={form.formState.errors.motivo?.message}
        {...form.register('motivo')}
      />
      <Button type="submit" className="w-full" disabled={recusar.isPending}>
        Recusar pedido
      </Button>
    </form>
  );
}
