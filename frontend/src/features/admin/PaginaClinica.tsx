import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  atualizarClinicaMutation,
  obterClinicaOptions,
  obterClinicaQueryKey,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { ClinicaDto } from '@/api/gerado/types.gen';
import { CampoTexto } from '@/components/Campo';
import { Carregando, ErroAoCarregar } from '@/components/EstadoDaTela';
import { Cabecalho } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';

const emailOpcional = z.union([z.literal(''), z.email('Email inválido')]);
const esquema = z.object({
  nome: z.string().trim().min(1, 'Informe o nome').max(160),
  cnpj: z.string().regex(/^(\d{14})?$/, 'CNPJ com 14 dígitos, só números'),
  telefone: z.string().max(20),
  email: emailOpcional,
  dpoNome: z.string().max(160),
  dpoEmail: emailOpcional,
});
type Dados = z.infer<typeof esquema>;

export function PaginaClinica() {
  const consulta = useQuery(obterClinicaOptions());
  return (
    <section className="max-w-2xl">
      <Cabecalho
        titulo="Clínica"
        descricao="Dados da clínica e do encarregado de dados (DPO), exigido pela LGPD."
      />
      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <ErroAoCarregar
          mensagem={mensagemDeErro(consulta.error)}
          aoTentarDeNovo={() => void consulta.refetch()}
        />
      ) : (
        <FormularioClinica clinica={consulta.data} />
      )}
    </section>
  );
}

function FormularioClinica({ clinica }: { clinica: ClinicaDto }) {
  const queryClient = useQueryClient();
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      nome: clinica.nome ?? '',
      cnpj: clinica.cnpj ?? '',
      telefone: clinica.telefone ?? '',
      email: clinica.email ?? '',
      dpoNome: clinica.dpoNome ?? '',
      dpoEmail: clinica.dpoEmail ?? '',
    },
  });
  const salvar = useMutation({
    ...atualizarClinicaMutation(),
    onSuccess: () => {
      toast.success('Dados da clínica salvos');
      void queryClient.invalidateQueries({ queryKey: obterClinicaQueryKey() });
    },
  });
  const er = form.formState.errors;
  const ou = (v: string) => v.trim() || undefined;
  return (
    <form
      noValidate
      className="grid gap-3 sm:grid-cols-2"
      onSubmit={form.handleSubmit((d) =>
        salvar.mutate({
          body: {
            nome: d.nome,
            cnpj: ou(d.cnpj),
            telefone: ou(d.telefone),
            email: ou(d.email),
            dpoNome: ou(d.dpoNome),
            dpoEmail: ou(d.dpoEmail),
          },
        }),
      )}
    >
      {salvar.isError && (
        <p role="alert" className="text-destructive sm:col-span-2">
          {mensagemDeErro(salvar.error)}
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
        id="cnpj"
        rotulo="CNPJ"
        inputMode="numeric"
        erro={er.cnpj?.message}
        {...form.register('cnpj')}
      />
      <CampoTexto id="telefone" rotulo="Telefone" {...form.register('telefone')} />
      <CampoTexto
        id="email"
        rotulo="Email de contato"
        type="email"
        erro={er.email?.message}
        className="sm:col-span-2"
        {...form.register('email')}
      />
      <CampoTexto id="dpoNome" rotulo="Encarregado de dados (DPO)" {...form.register('dpoNome')} />
      <CampoTexto
        id="dpoEmail"
        rotulo="Email do DPO"
        type="email"
        erro={er.dpoEmail?.message}
        {...form.register('dpoEmail')}
      />
      <Button type="submit" className="sm:col-span-2" disabled={salvar.isPending}>
        Salvar
      </Button>
    </form>
  );
}
