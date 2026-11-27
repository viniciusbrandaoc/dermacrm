import type { EvolucaoDto, FotoDto, LesaoDto } from '@/api/gerado/types.gen';

export type Vista = NonNullable<LesaoDto['vista']>;
export type Situacao = NonNullable<LesaoDto['situacao']>;
export type TipoFoto = NonNullable<FotoDto['tipo']>;
export type StatusEvolucao = NonNullable<EvolucaoDto['status']>;

export const VISTAS: Record<Vista, string> = { FRENTE: 'Frente', COSTAS: 'Costas' };
export const SITUACOES: Record<Situacao, string> = {
  EM_ACOMPANHAMENTO: 'Em acompanhamento',
  RESOLVIDA: 'Resolvida',
};
export const TIPOS_DE_FOTO: Record<TipoFoto, string> = {
  CLINICA: 'Clínica',
  DERMATOSCOPICA: 'Dermatoscópica',
};
export const STATUS_DA_EVOLUCAO: Record<StatusEvolucao, string> = {
  RASCUNHO: 'Rascunho',
  ASSINADA: 'Assinada',
  INVALIDADA: 'Invalidada',
};

/** Sugestões de CID 10 mais comuns no consultório dermatológico (o campo aceita qualquer código). */
export const CIDS_COMUNS: { codigo: string; descricao: string }[] = [
  { codigo: 'L70.0', descricao: 'Acne vulgar' },
  { codigo: 'L71.9', descricao: 'Rosácea' },
  { codigo: 'L81.1', descricao: 'Cloasma (melasma)' },
  { codigo: 'L20.9', descricao: 'Dermatite atópica' },
  { codigo: 'L21.9', descricao: 'Dermatite seborreica' },
  { codigo: 'L30.9', descricao: 'Dermatite não especificada' },
  { codigo: 'L40.0', descricao: 'Psoríase vulgar' },
  { codigo: 'L57.0', descricao: 'Ceratose actínica' },
  { codigo: 'L63.9', descricao: 'Alopecia areata' },
  { codigo: 'L80', descricao: 'Vitiligo' },
  { codigo: 'L82', descricao: 'Ceratose seborreica' },
  { codigo: 'B35.4', descricao: 'Tinha do corpo' },
  { codigo: 'B07', descricao: 'Verrugas de origem viral' },
  { codigo: 'D22.5', descricao: 'Nevo melanocítico do tronco' },
  { codigo: 'D48.5', descricao: 'Neoplasia de comportamento incerto da pele' },
  { codigo: 'C43.5', descricao: 'Melanoma maligno do tronco' },
  { codigo: 'C44.3', descricao: 'Neoplasia maligna da pele da face (carcinoma)' },
];

export const PADRAO_CID = /^[A-Z][0-9]{2}(\.[0-9])?$/;

/**
 * Região sugerida pela posição do clique (em % da figura). Na vista de frente, o lado direito do
 * paciente fica à esquerda de quem olha.
 */
export function regiaoSugerida(vista: Vista, x: number, y: number) {
  const ladoPaciente =
    vista === 'FRENTE' ? (x < 50 ? 'direito' : 'esquerdo') : x < 50 ? 'esquerdo' : 'direito';
  const tronco = x > 33 && x < 67;
  const membro = (nome: string, feminino = false) =>
    `${nome} ${feminino ? ladoPaciente.replace(/o$/, 'a') : ladoPaciente}`;
  if (y < 13) return vista === 'FRENTE' ? 'Face' : 'Couro cabeludo';
  if (y < 17) return vista === 'FRENTE' ? 'Pescoço' : 'Nuca';
  if (y < 47 && !tronco) return y < 33 ? membro('Braço') : membro('Antebraço');
  if (y < 34) return vista === 'FRENTE' ? 'Tórax' : 'Dorso';
  if (y < 47) return vista === 'FRENTE' ? 'Abdome' : 'Região lombar';
  if (y < 55) return tronco ? (vista === 'FRENTE' ? 'Região inguinal' : 'Glúteos') : membro('Mão', true);
  if (y < 75) return membro('Coxa', true);
  if (y < 92) return membro('Perna', true);
  return membro('Pé');
}

const formatoData = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' });
const formatoDataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

/** Data ISO (AAAA-MM-DD) sem passar por fuso: 2026-03-01 é 01/03/2026 em qualquer lugar. */
export function formatarData(iso?: string) {
  if (!iso) return '';
  const [a, m, d] = iso.slice(0, 10).split('-').map(Number);
  return formatoData.format(new Date(a ?? 0, (m ?? 1) - 1, d ?? 1));
}

export function formatarDataHora(iso?: string) {
  return iso ? formatoDataHora.format(new Date(iso)) : '';
}

/** Filtra as consultas de prontuário no cache, qualquer paciente. */
export function ehConsulta(id: string) {
  return (q: { queryKey: readonly unknown[] }) => (q.queryKey[0] as { _id?: string } | undefined)?._id === id;
}
