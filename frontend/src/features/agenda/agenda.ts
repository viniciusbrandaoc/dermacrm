import type { AgendamentoDto } from '@/api/gerado/types.gen';

export type Status = NonNullable<AgendamentoDto['status']>;
export type Tipo = NonNullable<AgendamentoDto['tipo']>;

export const STATUS: Record<Status, { rotulo: string; fundo: string; texto: string; acao: string }> = {
  AGENDADO: {
    rotulo: 'Agendado',
    fundo: 'var(--status-agendado)',
    texto: 'var(--status-agendado-texto)',
    acao: 'Voltar para agendado',
  },
  CONFIRMADO: {
    rotulo: 'Confirmado',
    fundo: 'var(--status-confirmado)',
    texto: 'var(--status-confirmado-texto)',
    acao: 'Confirmar presença',
  },
  EM_ATENDIMENTO: {
    rotulo: 'Em atendimento',
    fundo: 'var(--status-em-atendimento)',
    texto: 'var(--status-em-atendimento-texto)',
    acao: 'Iniciar atendimento',
  },
  REALIZADO: {
    rotulo: 'Realizado',
    fundo: 'var(--status-realizado)',
    texto: 'var(--status-realizado-texto)',
    acao: 'Concluir atendimento',
  },
  FALTOU: {
    rotulo: 'Faltou',
    fundo: 'var(--status-faltou)',
    texto: 'var(--status-faltou-texto)',
    acao: 'Marcar falta',
  },
  CANCELADO: {
    rotulo: 'Cancelado',
    fundo: 'var(--status-cancelado)',
    texto: 'var(--status-cancelado-texto)',
    acao: 'Cancelar agendamento',
  },
};

export const TIPOS: Record<Tipo, string> = {
  CONSULTA: 'Consulta',
  RETORNO: 'Retorno',
  PROCEDIMENTO: 'Procedimento',
};

/** Só agendado e confirmado mudam de horário (a API confere de novo). */
export function remarcavel(a: AgendamentoDto) {
  return a.status === 'AGENDADO' || a.status === 'CONFIRMADO';
}

const dois = (n: number) => String(n).padStart(2, '0');

/** Date para o valor de um input datetime-local, no fuso do navegador. */
export function paraCampo(d: Date) {
  return `${d.getFullYear()}-${dois(d.getMonth() + 1)}-${dois(d.getDate())}T${dois(d.getHours())}:${dois(d.getMinutes())}`;
}

/** Valor de um input datetime-local para ISO em UTC, como a API espera. */
export function deCampo(valor: string) {
  return new Date(valor).toISOString();
}

const formatoHora = new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' });
const formatoDia = new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: '2-digit', month: 'long' });

export function descreverHorario(inicio?: string, fim?: string) {
  if (!inicio || !fim) return '';
  const i = new Date(inicio);
  return `${formatoDia.format(i)}, das ${formatoHora.format(i)} às ${formatoHora.format(new Date(fim))}`;
}

const CONSULTAS_DA_AGENDA = ['listarAgendamentos', 'listarListaDeEspera', 'candidatosDoHorario'];

/**
 * Casa com as consultas que mudam quando a agenda muda: a lista de agendamentos (qualquer período e
 * filtro), a lista de espera e os candidatos a um horário.
 */
export function ehListaDaAgenda(q: { queryKey: readonly unknown[] }) {
  const id = (q.queryKey[0] as { _id?: string } | undefined)?._id;
  return id !== undefined && CONSULTAS_DA_AGENDA.includes(id);
}

export const PERIODOS = { MANHA: 'Manhã', TARDE: 'Tarde', QUALQUER: 'Qualquer horário' } as const;

const formatoData = new Intl.DateTimeFormat('pt-BR');

/** "2032-05-01" como data local, sem o deslocamento de fuso que `new Date(texto)` causaria. */
export function dataDoDia(dia?: string) {
  if (!dia) return '';
  const [ano, mes, dd] = dia.split('-').map(Number);
  return formatoData.format(new Date(ano ?? 0, (mes ?? 1) - 1, dd ?? 1));
}
