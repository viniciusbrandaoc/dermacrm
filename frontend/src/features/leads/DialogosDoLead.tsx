import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atualizarLeadMutation,
  converterLeadMutation,
  criarLeadMutation,
  excluirLeadMutation,
  mudarStatusDoLeadMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { LeadDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Button } from '@/components/ui/button';
import { ehConsultaDeLeads, ORIGENS } from './leads';

function useAposSalvar(mensagem: string, aoConcluir: () => void) {
  const queryClient = useQueryClient();
  return {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehConsultaDeLeads });
      toast.success(mensagem);
      aoConcluir();
    },
  };
}

function ErroDaOperacao({ erro }: { erro: unknown }) {
  if (!erro) return null;
  return (
    <p role="alert" className="text-destructive text-sm">
      {mensagemDeErro(erro)}
    </p>
  );
}

const esquemaDoLead = z.object({
  nome: z.string().trim().min(1, 'Informe o nome').max(160),
  telefone: z
    .string()
    .trim()
    .regex(/^[\d()+\-\s]{10,20}$/, 'Telefone com DDD'),
  email: z.union([z.literal(''), z.email('Email inválido')]),
  origem: z.enum(['INSTAGRAM', 'INDICACAO', 'SITE', 'GOOGLE', 'WHATSAPP', 'OUTRO']),
  interesse: z.string().trim().max(200),
});
type DadosDoLead = z.infer<typeof esquemaDoLead>;

/** Cadastro e edição de lead. Sem `lead`, cria um novo (entra na etapa Novo). */
export function FormularioLead({ lead, aoSalvar }: { lead?: LeadDto; aoSalvar: () => void }) {
  const opcoes = useAposSalvar('Lead salvo', aoSalvar);
  const criar = useMutation({ ...criarLeadMutation(), ...opcoes });
  const atualizar = useMutation({ ...atualizarLeadMutation(), ...opcoes });
  const form = useForm<DadosDoLead>({
    resolver: zodResolver(esquemaDoLead),
    defaultValues: {
      nome: lead?.nome ?? '',
      telefone: lead?.telefone ?? '',
      email: lead?.email ?? '',
      origem: lead?.origem ?? 'INSTAGRAM',
      interesse: lead?.interesse ?? '',
    },
  });
  const er = form.formState.errors;
  const enviar = form.handleSubmit((d) => {
    const body = { ...d, email: d.email || undefined, interesse: d.interesse || undefined };
    if (lead?.id) atualizar.mutate({ path: { id: lead.id }, body });
    else criar.mutate({ body });
  });
  return (
    <form noValidate className="space-y-3" onSubmit={enviar}>
      <ErroDaOperacao erro={criar.error ?? atualizar.error} />
      <CampoTexto id="lead-nome" rotulo="Nome" erro={er.nome?.message} {...form.register('nome')} />
      <CampoTexto
        id="lead-telefone"
        rotulo="Telefone"
        type="tel"
        erro={er.telefone?.message}
        {...form.register('telefone')}
      />
      <CampoTexto
        id="lead-email"
        rotulo="Email"
        type="email"
        erro={er.email?.message}
        {...form.register('email')}
      />
      <Campo id="lead-origem" rotulo="Origem">
        <select id="lead-origem" className={classeSelect} {...form.register('origem')}>
          {Object.entries(ORIGENS).map(([valor, rotulo]) => (
            <option key={valor} value={valor}>
              {rotulo}
            </option>
          ))}
        </select>
      </Campo>
      <CampoTexto
        id="lead-interesse"
        rotulo="Interesse"
        erro={er.interesse?.message}
        {...form.register('interesse')}
      />
      <Button type="submit" className="w-full" disabled={criar.isPending || atualizar.isPending}>
        Salvar lead
      </Button>
    </form>
  );
}

const esquemaDaPerda = z.object({ motivo: z.string().trim().min(1, 'Informe o motivo da perda').max(300) });

/** Marcar como perdido exige o motivo (a API também exige). */
export function FormularioPerda({ lead, aoConcluir }: { lead: LeadDto; aoConcluir: () => void }) {
  const mudar = useMutation({
    ...mudarStatusDoLeadMutation(),
    ...useAposSalvar('Lead marcado como perdido', aoConcluir),
  });
  const form = useForm<z.infer<typeof esquemaDaPerda>>({
    resolver: zodResolver(esquemaDaPerda),
    defaultValues: { motivo: '' },
  });
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((d) =>
        mudar.mutate({ path: { id: lead.id ?? '' }, body: { status: 'PERDIDO', motivo: d.motivo } }),
      )}
    >
      <ErroDaOperacao erro={mudar.error} />
      <CampoTexto
        id="perda-motivo"
        rotulo="Motivo da perda"
        erro={form.formState.errors.motivo?.message}
        {...form.register('motivo')}
      />
      <Button type="submit" className="w-full" disabled={mudar.isPending}>
        Marcar como perdido
      </Button>
    </form>
  );
}

const esquemaDaConversao = z.object({
  dataNascimento: z.string().min(1, 'Informe a data de nascimento'),
  sexo: z.enum(['FEMININO', 'MASCULINO', 'OUTRO', 'NAO_INFORMADO']),
});

/** Converter em paciente pede só o que o cadastro exige e o lead não tem. */
export function FormularioConversao({ lead, aoConcluir }: { lead: LeadDto; aoConcluir: () => void }) {
  const converter = useMutation({
    ...converterLeadMutation(),
    ...useAposSalvar('Lead convertido em paciente', aoConcluir),
  });
  const form = useForm<z.infer<typeof esquemaDaConversao>>({
    resolver: zodResolver(esquemaDaConversao),
    defaultValues: { dataNascimento: '', sexo: 'NAO_INFORMADO' },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={form.handleSubmit((body) => converter.mutate({ path: { id: lead.id ?? '' }, body }))}
    >
      <p className="text-muted-foreground text-sm">
        O cadastro do paciente nasce com o nome, o telefone e o email de {lead.nome}. O restante se completa
        depois em Pacientes.
      </p>
      <ErroDaOperacao erro={converter.error} />
      <CampoTexto
        id="conversao-nascimento"
        rotulo="Data de nascimento"
        type="date"
        erro={er.dataNascimento?.message}
        {...form.register('dataNascimento')}
      />
      <Campo id="conversao-sexo" rotulo="Sexo">
        <select id="conversao-sexo" className={classeSelect} {...form.register('sexo')}>
          <option value="FEMININO">Feminino</option>
          <option value="MASCULINO">Masculino</option>
          <option value="OUTRO">Outro</option>
          <option value="NAO_INFORMADO">Não informado</option>
        </select>
      </Campo>
      <Button type="submit" className="w-full" disabled={converter.isPending}>
        Converter em paciente
      </Button>
    </form>
  );
}

export function ConfirmarExclusao({ lead, aoConcluir }: { lead: LeadDto; aoConcluir: () => void }) {
  const excluir = useMutation({ ...excluirLeadMutation(), ...useAposSalvar('Lead excluído', aoConcluir) });
  return (
    <div className="space-y-3">
      <p className="text-sm">
        Excluir o lead <strong>{lead.nome}</strong>? Esta ação não pode ser desfeita.
      </p>
      <ErroDaOperacao erro={excluir.error} />
      <div className="flex justify-end gap-2">
        <Button variant="outline" onClick={aoConcluir}>
          Cancelar
        </Button>
        <Button
          variant="destructive"
          disabled={excluir.isPending}
          onClick={() => excluir.mutate({ path: { id: lead.id ?? '' } })}
        >
          Excluir lead
        </Button>
      </div>
    </div>
  );
}
