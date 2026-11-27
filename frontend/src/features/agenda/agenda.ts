import type { AgendamentoDto } from '@/api/gerado/types.gen';

export type Status = NonNullable<AgendamentoDto['status']>;
export type Tipo = NonNullable<AgendamentoDto['tipo']>;

export const STATUS: Record<Status, { rotulo: string; cor: string; acao: string }> = {
  AGENDADO: { rotulo: 'Agendado', cor: '#1d4ed8', acao: 'Voltar para agendado' },
  CONFIRMADO: { rotulo: 'Confirmado', cor: '#047857', acao: 'Confirmar presença' },
  EM_ATENDIMENTO: { rotulo: 'Em atendimento', cor: '#6d28d9', acao: 'Iniciar atendimento' },
  REALIZADO: { rotulo: 'Realizado', cor: '#475569', acao: 'Concluir atendimento' },
  FALTOU: { rotulo: 'Faltou', cor: '#b45309', acao: 'Marcar falta' },
  CANCELADO: { rotulo: 'Cancelado', cor: '#6b7280', acao: 'Cancelar agendamento' },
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

/** Casa com qualquer consulta da lista de agendamentos, de qualquer período e filtro. */
export function ehListaDaAgenda(q: { queryKey: readonly unknown[] }) {
  return (q.queryKey[0] as { _id?: string } | undefined)?._id === 'listarAgendamentos';
}
