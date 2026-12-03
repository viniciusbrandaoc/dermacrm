import { zodResolver } from '@hookform/resolvers/zod';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  buscarPacientesOptions,
  incluirNaListaDeEsperaMutation,
  listarListaDeEsperaOptions,
  recursosDaAgendaOptions,
  removerDaListaDeEsperaMutation,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { EntradaListaEsperaDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useSessao } from '@/stores/sessao';
import { dataDoDia, ehListaDaAgenda, PERIODOS } from './agenda';

const esquema = z.object({
  pacienteId: z.string().min(1, 'Escolha o paciente'),
  profissionalId: z.string(),
  periodo: z.enum(['MANHA', 'TARDE', 'QUALQUER']),
  aPartirDe: z.string().min(1, 'Informe a partir de quando'),
  observacao: z.string().max(500),
});
type Dados = z.infer<typeof esquema>;

/** Painel da lista de espera: quem aguarda um horário, e o formulário para incluir mais gente. */
export function ListaDeEspera() {
  const queryClient = useQueryClient();
  const podeEditar = useSessao((s) => s.pode('AGENDA_EDITAR'));
  const lista = useQuery(listarListaDeEsperaOptions());
  const remover = useMutation({
    ...removerDaListaDeEsperaMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehListaDaAgenda });
      toast.success('Removido da lista de espera');
    },
  });

  return (
    <div className="space-y-5">
      {remover.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(remover.error)}
        </p>
      )}
      <ListaComEstados consulta={lista} vazio="Ninguém na lista de espera.">
        {(itens: EntradaListaEsperaDto[]) => (
          <ul aria-label="Lista de espera" className="divide-y rounded-md border">
            {itens.map((e) => (
              <li key={e.id} className="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
                <div>
                  <p className="font-medium">{e.pacienteNome}</p>
                  <p className="text-muted-foreground">
                    {e.profissionalNome ?? 'Qualquer profissional'} · {PERIODOS[e.periodo ?? 'QUALQUER']} · a
                    partir de {dataDoDia(e.aPartirDe)}
                  </p>
                  {e.observacao && <p className="text-muted-foreground">{e.observacao}</p>}
                </div>
                {podeEditar && (
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={remover.isPending}
                    aria-label={`Remover ${e.pacienteNome} da lista de espera`}
                    onClick={() => remover.mutate({ path: { id: e.id ?? '' } })}
                  >
                    Remover
                  </Button>
                )}
              </li>
            ))}
          </ul>
        )}
      </ListaComEstados>
      {podeEditar && <FormularioListaDeEspera />}
    </div>
  );
}

function FormularioListaDeEspera() {
  const queryClient = useQueryClient();
  const recursos = useQuery(recursosDaAgendaOptions());
  const [busca, setBusca] = useState('');
  const pacientes = useQuery({
    ...buscarPacientesOptions({ query: { busca: busca.trim() || undefined, tamanho: 10 } }),
    placeholderData: keepPreviousData,
  });
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: { pacienteId: '', profissionalId: '', periodo: 'QUALQUER', aPartirDe: '', observacao: '' },
  });
  const incluir = useMutation({
    ...incluirNaListaDeEsperaMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehListaDaAgenda });
      toast.success('Incluído na lista de espera');
      form.reset();
      setBusca('');
    },
  });
  const er = form.formState.errors;
  const enviar = form.handleSubmit((d) =>
    incluir.mutate({
      body: {
        pacienteId: d.pacienteId,
        profissionalId: d.profissionalId || undefined,
        periodo: d.periodo,
        aPartirDe: d.aPartirDe,
        observacao: d.observacao.trim() || undefined,
      },
    }),
  );

  return (
    <form noValidate className="space-y-3" onSubmit={enviar} aria-labelledby="titulo-incluir-espera">
      <h2 id="titulo-incluir-espera" className="text-base font-semibold">
        Incluir na lista de espera
      </h2>
      {incluir.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(incluir.error)}
        </p>
      )}
      <div className="grid gap-3 sm:grid-cols-2">
        <Campo id="espera-busca" rotulo="Buscar paciente">
          <Input
            id="espera-busca"
            type="search"
            placeholder="Nome, CPF ou telefone"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
          />
        </Campo>
        <Campo id="espera-paciente" rotulo="Paciente" erro={er.pacienteId?.message}>
          <select
            id="espera-paciente"
            className={classeSelect}
            aria-invalid={!!er.pacienteId}
            aria-describedby={er.pacienteId ? 'espera-paciente-erro' : undefined}
            {...form.register('pacienteId')}
          >
            <option value="">{pacientes.isFetching ? 'Buscando...' : 'Escolha'}</option>
            {pacientes.data?.itens?.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nome}
              </option>
            ))}
          </select>
        </Campo>
        <Campo id="espera-profissional" rotulo="Profissional (opcional)">
          <select id="espera-profissional" className={classeSelect} {...form.register('profissionalId')}>
            <option value="">Sem preferência</option>
            {recursos.data?.profissionais?.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nome}
              </option>
            ))}
          </select>
        </Campo>
        <Campo id="espera-periodo" rotulo="Período">
          <select id="espera-periodo" className={classeSelect} {...form.register('periodo')}>
            {Object.entries(PERIODOS).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>
                {rotulo}
              </option>
            ))}
          </select>
        </Campo>
        <CampoTexto
          id="espera-a-partir-de"
          rotulo="A partir de"
          type="date"
          erro={er.aPartirDe?.message}
          {...form.register('aPartirDe')}
        />
        <CampoTexto
          id="espera-observacao"
          rotulo="Observação"
          aria-describedby="espera-observacao-ajuda"
          {...form.register('observacao')}
        />
        <p id="espera-observacao-ajuda" className="text-muted-foreground text-xs sm:col-span-2">
          Não registre informação clínica aqui.
        </p>
      </div>
      <Button type="submit" className="w-full" disabled={incluir.isPending}>
        Incluir na lista
      </Button>
    </form>
  );
}
