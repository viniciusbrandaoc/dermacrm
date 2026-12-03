import { zodResolver } from '@hookform/resolvers/zod';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { toast } from 'sonner';
import { z } from 'zod';
import { mensagemDeErro } from '@/api/erros';
import {
  alterarAgendamentoMutation,
  buscarPacientesOptions,
  criarAgendamentoMutation,
  listarPacotesOptions,
  listarProcedimentosOptions,
  recursosDaAgendaOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { AgendamentoDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useSessao } from '@/stores/sessao';
import { deCampo, ehListaDaAgenda, paraCampo, TIPOS } from './agenda';

const esquema = z
  .object({
    pacienteId: z.string().min(1, 'Escolha o paciente'),
    profissionalId: z.string().min(1, 'Escolha o profissional'),
    salaId: z.string().min(1, 'Escolha a sala'),
    equipamentoId: z.string(),
    tipo: z.enum(['CONSULTA', 'RETORNO', 'PROCEDIMENTO']),
    inicio: z.string().min(1, 'Informe o início'),
    fim: z.string().min(1, 'Informe o fim'),
    observacoes: z.string().max(1000),
    pacoteId: z.string(),
    procedimentoId: z.string(),
  })
  .refine((d) => !d.inicio || !d.fim || new Date(d.fim) > new Date(d.inicio), {
    path: ['fim'],
    message: 'O fim precisa ser depois do início',
  });
type Dados = z.infer<typeof esquema>;

function useAtrasado(valor: string, ms = 300) {
  const [atrasado, setAtrasado] = useState(valor);
  useEffect(() => {
    const t = setTimeout(() => setAtrasado(valor), ms);
    return () => clearTimeout(t);
  }, [valor, ms]);
  return atrasado;
}

/**
 * Cria (sem `agendamento`) ou altera um agendamento. Conflito de horário vem da API como 409 e
 * aparece no topo do formulário com a frase dela.
 */
export function FormularioAgendamento({
  agendamento,
  paciente,
  inicio,
  fim,
  profissionalId,
  aoSalvar,
}: {
  agendamento?: AgendamentoDto;
  /** Paciente já escolhido (vindo da lista de espera): dispensa a busca. */
  paciente?: { id: string; nome: string };
  inicio?: Date;
  fim?: Date;
  profissionalId?: string;
  aoSalvar: () => void;
}) {
  const queryClient = useQueryClient();
  const recursos = useQuery(recursosDaAgendaOptions());
  const [busca, setBusca] = useState('');
  const termo = useAtrasado(busca.trim());
  const pacientes = useQuery({
    ...buscarPacientesOptions({ query: { busca: termo || undefined, tamanho: 10 } }),
    enabled: !agendamento && !paciente,
    placeholderData: keepPreviousData,
  });
  const form = useForm<Dados>({
    resolver: zodResolver(esquema),
    defaultValues: {
      pacienteId: agendamento?.pacienteId ?? paciente?.id ?? '',
      profissionalId: agendamento?.profissionalId ?? profissionalId ?? '',
      salaId: agendamento?.salaId ?? '',
      equipamentoId: agendamento?.equipamentoId ?? '',
      tipo: agendamento?.tipo ?? 'CONSULTA',
      inicio: agendamento?.inicio ? paraCampo(new Date(agendamento.inicio)) : inicio ? paraCampo(inicio) : '',
      fim: agendamento?.fim ? paraCampo(new Date(agendamento.fim)) : fim ? paraCampo(fim) : '',
      observacoes: agendamento?.observacoes ?? '',
      pacoteId: agendamento?.pacoteId ?? '',
      procedimentoId: agendamento?.procedimentoId ?? '',
    },
  });
  const pacienteEscolhido = useWatch({ control: form.control, name: 'pacienteId' });
  const tipoEscolhido = useWatch({ control: form.control, name: 'tipo' });
  const pacoteEscolhido = useWatch({ control: form.control, name: 'pacoteId' });
  const podeVerPacotes = useSessao((s) => s.pode('PACOTE_LER'));
  // Pacote e procedimento só se escolhem ao criar um procedimento; depois ficam como foram gravados.
  const escolheProcedimento = !agendamento && tipoEscolhido === 'PROCEDIMENTO';
  const pacotes = useQuery({
    ...listarPacotesOptions({ path: { pacienteId: pacienteEscolhido } }),
    enabled: escolheProcedimento && podeVerPacotes && pacienteEscolhido !== '',
  });
  const pacotesUsaveis = pacotes.data?.filter((p) => p.status === 'ATIVO') ?? [];
  const procedimentos = useQuery({ ...listarProcedimentosOptions(), enabled: escolheProcedimento });
  const opcoes = {
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: ehListaDaAgenda });
      toast.success(agendamento ? 'Agendamento alterado' : 'Agendamento criado');
      aoSalvar();
    },
  };
  const criar = useMutation({ ...criarAgendamentoMutation(), ...opcoes });
  const alterar = useMutation({ ...alterarAgendamentoMutation(), ...opcoes });
  const erro = criar.error ?? alterar.error;
  const er = form.formState.errors;

  const enviar = form.handleSubmit((d) => {
    const corpo = {
      profissionalId: d.profissionalId,
      salaId: d.salaId,
      equipamentoId: d.equipamentoId || undefined,
      tipo: d.tipo,
      inicio: deCampo(d.inicio),
      fim: deCampo(d.fim),
      observacoes: d.observacoes.trim() || undefined,
    };
    if (agendamento?.id) {
      alterar.mutate({ path: { id: agendamento.id }, body: { ...corpo, versao: agendamento.versao ?? 0 } });
    } else {
      criar.mutate({
        body: {
          ...corpo,
          pacienteId: d.pacienteId,
          pacoteId: d.tipo === 'PROCEDIMENTO' && d.pacoteId ? d.pacoteId : undefined,
          procedimentoId:
            d.tipo === 'PROCEDIMENTO' && !d.pacoteId && d.procedimentoId ? d.procedimentoId : undefined,
        },
      });
    }
  });

  const r = recursos.data;
  return (
    <form noValidate className="space-y-3" onSubmit={enviar}>
      {erro && (
        <p role="alert" className="text-destructive text-sm">
          {mensagemDeErro(erro)}
        </p>
      )}
      {agendamento || paciente ? (
        <p className="text-sm">
          Paciente: <strong>{agendamento?.pacienteNome ?? paciente?.nome}</strong>
        </p>
      ) : (
        <div className="grid gap-3 sm:grid-cols-2">
          <Campo id="buscaPaciente" rotulo="Buscar paciente">
            <Input
              id="buscaPaciente"
              type="search"
              placeholder="Nome, CPF ou telefone"
              value={busca}
              onChange={(e) => setBusca(e.target.value)}
            />
          </Campo>
          <Campo id="pacienteId" rotulo="Paciente" erro={er.pacienteId?.message}>
            <select
              id="pacienteId"
              className={classeSelect}
              aria-invalid={!!er.pacienteId}
              aria-describedby={er.pacienteId ? 'pacienteId-erro' : undefined}
              {...form.register('pacienteId')}
            >
              <option value="">{pacientes.isFetching ? 'Buscando...' : 'Escolha'}</option>
              {pacientes.data?.itens?.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.nome}
                  {p.telefone ? ` · ${p.telefone}` : ''}
                </option>
              ))}
            </select>
          </Campo>
        </div>
      )}
      <div className="grid gap-3 sm:grid-cols-2">
        <Campo id="profissionalId" rotulo="Profissional" erro={er.profissionalId?.message}>
          <select
            id="profissionalId"
            className={classeSelect}
            aria-invalid={!!er.profissionalId}
            {...form.register('profissionalId')}
          >
            <option value="">Escolha</option>
            {r?.profissionais?.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nome}
              </option>
            ))}
          </select>
        </Campo>
        <Campo id="tipo" rotulo="Tipo">
          <select id="tipo" className={classeSelect} {...form.register('tipo')}>
            {Object.entries(TIPOS).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>
                {rotulo}
              </option>
            ))}
          </select>
        </Campo>
        <Campo id="salaId" rotulo="Sala" erro={er.salaId?.message}>
          <select
            id="salaId"
            className={classeSelect}
            aria-invalid={!!er.salaId}
            {...form.register('salaId')}
          >
            <option value="">Escolha</option>
            {r?.salas?.map((s) => (
              <option key={s.id} value={s.id}>
                {s.nome}
              </option>
            ))}
          </select>
        </Campo>
        <Campo id="equipamentoId" rotulo="Equipamento (opcional)">
          <select id="equipamentoId" className={classeSelect} {...form.register('equipamentoId')}>
            <option value="">Nenhum</option>
            {r?.equipamentos?.map((e) => (
              <option key={e.id} value={e.id}>
                {e.nome}
              </option>
            ))}
          </select>
        </Campo>
        <CampoTexto
          id="inicio"
          rotulo="Início"
          type="datetime-local"
          step={300}
          erro={er.inicio?.message}
          {...form.register('inicio')}
        />
        <CampoTexto
          id="fim"
          rotulo="Fim"
          type="datetime-local"
          step={300}
          erro={er.fim?.message}
          {...form.register('fim')}
        />
      </div>
      {escolheProcedimento && (
        <div className="grid gap-3 sm:grid-cols-2">
          {podeVerPacotes && (
            <Campo id="pacoteId" rotulo="Usar pacote (opcional)">
              <select id="pacoteId" className={classeSelect} {...form.register('pacoteId')}>
                <option value="">
                  {pacienteEscolhido === '' ? 'Escolha o paciente primeiro' : 'Sem pacote'}
                </option>
                {pacotesUsaveis.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.procedimentoNome} ({p.saldo} de {p.quantidade} sessões)
                  </option>
                ))}
              </select>
            </Campo>
          )}
          {!pacoteEscolhido && (
            <Campo id="procedimentoId" rotulo="Procedimento (opcional)">
              <select id="procedimentoId" className={classeSelect} {...form.register('procedimentoId')}>
                <option value="">Não informado</option>
                {procedimentos.data?.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nome}
                  </option>
                ))}
              </select>
            </Campo>
          )}
        </div>
      )}
      <Campo id="observacoes" rotulo="Observações">
        <textarea
          id="observacoes"
          rows={2}
          className="border-input bg-background focus-visible:ring-ring/50 w-full rounded-md border px-3 py-2 text-sm shadow-xs outline-none focus-visible:ring-[3px]"
          {...form.register('observacoes')}
        />
      </Campo>
      <Button type="submit" className="w-full" disabled={criar.isPending || alterar.isPending}>
        {agendamento ? 'Salvar alterações' : 'Agendar'}
      </Button>
    </form>
  );
}
