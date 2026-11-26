import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atualizarUsuarioMutation,
  criarUsuarioMutation,
  listarUsuariosOptions,
  listarUsuariosQueryKey,
  redefinirTotpMutation,
  reenviarConviteMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { UsuarioDto } from '@/api/gerado/types.gen';
import { nomeDoPerfil } from '@/lib/rotulos';
import { CampoTexto } from '@/components/Campo';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useSessao } from '@/stores/sessao';

const PERFIS = ['ADMINISTRADOR', 'DERMATOLOGISTA', 'ENFERMAGEM', 'RECEPCAO', 'FINANCEIRO'] as const;
const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome').max(160),
  email: z.email('Informe um email válido'),
  perfis: z.array(z.enum(PERFIS)).min(1, 'Escolha pelo menos um perfil'),
  crm: z.string().max(20),
  crmUf: z.string().regex(/^([A-Z]{2})?$/, 'UF com 2 letras maiúsculas'),
  rqe: z.string().max(20),
  especialidade: z.string().max(80),
  ativo: z.boolean(),
});
type Dados = z.infer<typeof esquema>;
const ouNada = (v: string) => v.trim() || undefined;

export function PaginaUsuarios() {
  const consulta = useQuery(listarUsuariosOptions());
  const [editando, setEditando] = useState<UsuarioDto | 'novo' | null>(null);
  const podeEditar = useSessao((s) => s.pode('USUARIO_EDITAR'));
  const queryClient = useQueryClient();
  const avisar = (texto: string) => ({
    onSuccess: () => {
      toast.success(texto);
      void queryClient.invalidateQueries({ queryKey: listarUsuariosQueryKey() });
    },
    onError: (e: unknown) => toast.error(mensagemDeErro(e)),
  });
  const totp = useMutation({
    ...redefinirTotpMutation(),
    ...avisar('O usuário vai configurar o segundo fator no próximo login'),
  });
  const convite = useMutation({ ...reenviarConviteMutation(), ...avisar('Convite reenviado') });
  return (
    <section>
      <Cabecalho
        titulo="Usuários"
        descricao="Quem acessa o sistema e com qual perfil. A senha é definida pelo próprio usuário pelo convite."
        acao={podeEditar && <Button onClick={() => setEditando('novo')}>Novo usuário</Button>}
      />
      <ListaComEstados consulta={consulta} vazio="Nenhum usuário cadastrado">
        {(usuarios) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Nome</TableHead>
                <TableHead>Email</TableHead>
                <TableHead>Perfis</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {usuarios.map((u) => (
                <TableRow key={u.id}>
                  <TableCell className="font-medium">{u.nome}</TableCell>
                  <TableCell>{u.email}</TableCell>
                  <TableCell>{u.perfis?.map(nomeDoPerfil).join(', ')}</TableCell>
                  <TableCell className="space-x-1">
                    {!u.ativo ? (
                      <Badge variant="secondary">Inativo</Badge>
                    ) : u.senhaDefinida ? (
                      <Badge>Ativo</Badge>
                    ) : (
                      <Badge variant="outline">Convite pendente</Badge>
                    )}
                  </TableCell>
                  <TableCell className="space-x-1 text-right whitespace-nowrap">
                    {podeEditar && (
                      <>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => setEditando(u)}
                          aria-label={`Editar ${u.nome}`}
                        >
                          Editar
                        </Button>
                        {u.totpAtivo && (
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => u.id && totp.mutate({ path: { id: u.id } })}
                            aria-label={`Redefinir segundo fator de ${u.nome}`}
                          >
                            Redefinir 2FA
                          </Button>
                        )}
                        {!u.senhaDefinida && (
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => u.id && convite.mutate({ path: { id: u.id } })}
                            aria-label={`Reenviar convite para ${u.nome}`}
                          >
                            Reenviar convite
                          </Button>
                        )}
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
            <DialogTitle>{editando === 'novo' ? 'Novo usuário' : 'Editar usuário'}</DialogTitle>
          </DialogHeader>
          {editando !== null && (
            <FormularioUsuario
              usuario={editando === 'novo' ? undefined : editando}
              aoSalvar={() => setEditando(null)}
            />
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}

function FormularioUsuario({ usuario, aoSalvar }: { usuario?: UsuarioDto; aoSalvar: () => void }) {
  const queryClient = useQueryClient();
  const p = usuario?.profissional;
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: usuario?.nome ?? '',
      email: usuario?.email ?? '',
      perfis: usuario?.perfis ?? [],
      crm: p?.crm ?? '',
      crmUf: p?.crmUf ?? '',
      rqe: p?.rqe ?? '',
      especialidade: p?.especialidade ?? '',
      ativo: usuario?.ativo ?? true,
    },
  });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: listarUsuariosQueryKey() });
      toast.success(usuario ? 'Usuário salvo' : 'Usuário criado. O convite foi enviado por email.');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarUsuarioMutation(), ...opcoes });
  const atualizar = useMutation({ ...atualizarUsuarioMutation(), ...opcoes });
  const erro = criar.error ?? atualizar.error;
  const er = form.formState.errors;

  function enviar(d: Dados) {
    const profissional = {
      crm: ouNada(d.crm),
      crmUf: ouNada(d.crmUf),
      rqe: ouNada(d.rqe),
      especialidade: ouNada(d.especialidade),
    };
    const body = {
      nome: d.nome,
      email: d.email,
      perfis: d.perfis,
      ativo: d.ativo,
      profissional: Object.values(profissional).some(Boolean) ? profissional : undefined,
    };
    if (usuario?.id) atualizar.mutate({ path: { id: usuario.id }, body });
    else criar.mutate({ body });
  }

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
        id="email"
        rotulo="Email"
        type="email"
        erro={er.email?.message}
        className="sm:col-span-2"
        {...form.register('email')}
      />
      <fieldset className="sm:col-span-2" aria-describedby={er.perfis ? 'perfis-erro' : undefined}>
        <legend className="mb-2 text-sm font-medium">Perfis</legend>
        <div className="flex flex-wrap gap-3">
          {PERFIS.map((perfil) => (
            <label key={perfil} className="flex items-center gap-2 text-sm">
              <input type="checkbox" className="size-4" value={perfil} {...form.register('perfis')} />{' '}
              {nomeDoPerfil(perfil)}
            </label>
          ))}
        </div>
        {er.perfis && (
          <p id="perfis-erro" className="text-destructive mt-1 text-sm">
            {er.perfis.message}
          </p>
        )}
      </fieldset>
      <CampoTexto id="crm" rotulo="CRM (profissional de saúde)" {...form.register('crm')} />
      <CampoTexto
        id="crmUf"
        rotulo="UF do CRM"
        maxLength={2}
        erro={er.crmUf?.message}
        {...form.register('crmUf')}
      />
      <CampoTexto id="rqe" rotulo="RQE" {...form.register('rqe')} />
      <CampoTexto id="especialidade" rotulo="Especialidade" {...form.register('especialidade')} />
      {usuario && (
        <label className="flex items-center gap-2 text-sm sm:col-span-2">
          <input type="checkbox" className="size-4" {...form.register('ativo')} /> Usuário ativo
        </label>
      )}
      <Button type="submit" className="sm:col-span-2" disabled={criar.isPending || atualizar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
