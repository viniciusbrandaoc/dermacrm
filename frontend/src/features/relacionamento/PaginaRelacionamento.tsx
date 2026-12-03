import { zodResolver } from '@hookform/resolvers/zod';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  aniversariantesOptions,
  buscarPacientesOptions,
  registrarNpsMutation,
  resumoDoNpsOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { AniversarianteDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useSessao } from '@/stores/sessao';

const MESES = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
];

/** Aniversariantes do mês e NPS: o que a recepção usa para cuidar de quem já é paciente. */
export function PaginaRelacionamento() {
  return (
    <section className="space-y-8">
      <Cabecalho
        titulo="Relacionamento"
        descricao="Aniversariantes do mês e satisfação dos pacientes (NPS)."
      />
      <Aniversariantes />
      <Nps />
    </section>
  );
}

function Aniversariantes() {
  const [mes, setMes] = useState(new Date().getMonth() + 1);
  const consulta = useQuery(aniversariantesOptions({ query: { mes } }));
  return (
    <section aria-labelledby="titulo-aniversariantes" className="space-y-3">
      <h2 id="titulo-aniversariantes" className="text-lg font-semibold">
        Aniversariantes do mês
      </h2>
      <Campo id="mes-aniversario" rotulo="Mês" className="max-w-xs">
        <select
          id="mes-aniversario"
          className={classeSelect}
          value={mes}
          onChange={(e) => setMes(Number(e.target.value))}
        >
          {MESES.map((nome, i) => (
            <option key={nome} value={i + 1}>
              {nome}
            </option>
          ))}
        </select>
      </Campo>
      <ListaComEstados consulta={consulta} vazio="Ninguém faz aniversário neste mês">
        {(itens: AniversarianteDto[]) => (
          <ul aria-label="Aniversariantes" className="divide-y rounded-md border">
            {itens.map((a) => (
              <li key={a.pacienteId} className="flex justify-between gap-2 p-3 text-sm">
                <span className="font-medium">{a.nome}</span>
                <span className="text-muted-foreground">
                  dia {a.dia} · {a.idade} anos
                </span>
              </li>
            ))}
          </ul>
        )}
      </ListaComEstados>
    </section>
  );
}

const esquemaDoNps = z.object({
  pacienteId: z.string().min(1, 'Escolha o paciente'),
  nota: z.coerce.number('Informe a nota').int().min(0, 'De 0 a 10').max(10, 'De 0 a 10'),
  comentario: z.string().max(500),
});
type DadosDoNps = z.input<typeof esquemaDoNps>;

function Nps() {
  const podeEditar = useSessao((s) => s.pode('LEAD_EDITAR'));
  const resumo = useQuery(resumoDoNpsOptions());
  return (
    <section aria-labelledby="titulo-nps" className="space-y-3">
      <h2 id="titulo-nps" className="text-lg font-semibold">
        NPS
      </h2>
      {resumo.isPending && <Carregando />}
      {resumo.isError && (
        <ErroAoCarregar
          mensagem={mensagemDeErro(resumo.error)}
          aoTentarDeNovo={() => void resumo.refetch()}
        />
      )}
      {resumo.data && (
        <>
          <p className="text-sm">
            Nota média:{' '}
            <strong data-testid="nps-media">
              {resumo.data.total ? resumo.data.media?.toFixed(1) : 'sem respostas'}
            </strong>
            {resumo.data.total ? ` em ${resumo.data.total} respostas` : ''}
          </p>
          {(resumo.data.recentes ?? []).length === 0 ? (
            <Vazio titulo="Nenhuma resposta registrada" />
          ) : (
            <ul aria-label="Respostas do NPS" className="divide-y rounded-md border">
              {resumo.data.recentes?.map((r) => (
                <li key={r.id} className="p-3 text-sm">
                  <p>
                    <span className="font-medium">{r.pacienteNome}</span> · nota {r.nota}
                  </p>
                  {r.comentario && <p className="text-muted-foreground">{r.comentario}</p>}
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      {podeEditar && <FormularioNps />}
    </section>
  );
}

function FormularioNps() {
  const queryClient = useQueryClient();
  const [busca, setBusca] = useState('');
  const pacientes = useQuery({
    ...buscarPacientesOptions({ query: { busca: busca.trim() || undefined, tamanho: 10 } }),
    placeholderData: keepPreviousData,
  });
  const form = useForm<DadosDoNps>({
    resolver: zodResolver(esquemaDoNps),
    defaultValues: { pacienteId: '', nota: '', comentario: '' },
  });
  const registrar = useMutation({
    ...registrarNpsMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({
        predicate: (q) => (q.queryKey[0] as { _id?: string } | undefined)?._id === 'resumoDoNps',
      });
      toast.success('Nota registrada');
      form.reset();
      setBusca('');
    },
  });
  const er = form.formState.errors;
  return (
    <form
      noValidate
      className="space-y-3"
      aria-labelledby="titulo-registrar-nps"
      onSubmit={form.handleSubmit((d) => {
        const v = esquemaDoNps.parse(d);
        registrar.mutate({
          body: { pacienteId: v.pacienteId, nota: v.nota, comentario: v.comentario.trim() || undefined },
        });
      })}
    >
      <h3 id="titulo-registrar-nps" className="text-base font-semibold">
        Registrar nota
      </h3>
      {registrar.error && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(registrar.error)}
        </p>
      )}
      <div className="grid gap-3 sm:grid-cols-2">
        <Campo id="nps-busca" rotulo="Buscar paciente">
          <Input
            id="nps-busca"
            type="search"
            placeholder="Nome, CPF ou telefone"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
          />
        </Campo>
        <Campo id="nps-paciente" rotulo="Paciente" erro={er.pacienteId?.message}>
          <select id="nps-paciente" className={classeSelect} {...form.register('pacienteId')}>
            <option value="">{pacientes.isFetching ? 'Buscando...' : 'Escolha'}</option>
            {pacientes.data?.itens?.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nome}
              </option>
            ))}
          </select>
        </Campo>
        <CampoTexto
          id="nps-nota"
          rotulo="Nota de 0 a 10"
          type="number"
          min={0}
          max={10}
          erro={er.nota?.message}
          {...form.register('nota')}
        />
        <CampoTexto
          id="nps-comentario"
          rotulo="Comentário"
          aria-describedby="nps-comentario-ajuda"
          {...form.register('comentario')}
        />
        <p id="nps-comentario-ajuda" className="text-muted-foreground text-xs sm:col-span-2">
          Não registre informação clínica aqui.
        </p>
      </div>
      <Button type="submit" disabled={registrar.isPending}>
        Registrar nota
      </Button>
    </form>
  );
}
