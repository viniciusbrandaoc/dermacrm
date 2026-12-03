import type { PacoteDto, ProcedimentoDto } from '@/api/gerado/types.gen';
import type { Query } from '@tanstack/react-query';

export const CATEGORIAS: Record<NonNullable<ProcedimentoDto['categoria']>, string> = {
  CLINICO: 'Clínico',
  CIRURGICO: 'Cirúrgico',
  ESTETICO: 'Estético',
};

export const STATUS_DO_PACOTE: Record<NonNullable<PacoteDto['status']>, string> = {
  ATIVO: 'Ativo',
  ESGOTADO: 'Esgotado',
  VENCIDO: 'Vencido',
  CANCELADO: 'Cancelado',
};

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
export const formatarMoeda = (valor?: number) => (valor === undefined ? '' : moeda.format(valor));

/** Data ISO (aaaa-mm-dd) para dd/mm/aaaa sem passar por fuso. */
export function formatarData(iso?: string) {
  if (!iso) return '';
  const [a, m, d] = iso.slice(0, 10).split('-');
  return `${d}/${m}/${a}`;
}

export const formatarDataHora = (iso?: string) => (iso ? new Date(iso).toLocaleString('pt-BR') : '');

/** Número digitado no formato brasileiro (vírgula ou ponto). NaN se não for número. */
export const lerNumero = (texto: string) => Number(texto.trim().replace(',', '.'));

/** Casa com todas as consultas de uma operação do cliente gerado, qualquer que seja o parâmetro. */
export const daOperacao =
  (...operacoes: string[]) =>
  (consulta: Query) =>
    operacoes.includes((consulta.queryKey[0] as { _id?: string })._id ?? '');
