import type { LeadDto } from '@/api/gerado/types.gen';

export type StatusDoLead = NonNullable<LeadDto['status']>;
export type OrigemDoLead = NonNullable<LeadDto['origem']>;

/** Etapas do funil na ordem em que aparecem nas colunas. */
export const ETAPAS: StatusDoLead[] = [
  'NOVO',
  'AVALIACAO_AGENDADA',
  'ORCAMENTO_ENVIADO',
  'CONVERTIDO',
  'PERDIDO',
];

export const ROTULO_DA_ETAPA: Record<StatusDoLead, string> = {
  NOVO: 'Novo',
  AVALIACAO_AGENDADA: 'Avaliação agendada',
  ORCAMENTO_ENVIADO: 'Orçamento enviado',
  CONVERTIDO: 'Convertido',
  PERDIDO: 'Perdido',
};

export const ORIGENS: Record<OrigemDoLead, string> = {
  INSTAGRAM: 'Instagram',
  INDICACAO: 'Indicação',
  SITE: 'Site',
  GOOGLE: 'Google',
  WHATSAPP: 'WhatsApp',
  OUTRO: 'Outro',
};

/** Para onde o lead pode ir a partir da etapa atual (a API confere de novo). */
export function destinosPossiveis(atual: StatusDoLead): StatusDoLead[] {
  if (atual === 'CONVERTIDO') return [];
  if (atual === 'PERDIDO') return ['NOVO'];
  return ['NOVO', 'AVALIACAO_AGENDADA', 'ORCAMENTO_ENVIADO', 'PERDIDO'].filter(
    (e) => e !== atual,
  ) as StatusDoLead[];
}

const CONSULTAS_DE_LEADS = ['listarLeads', 'obterLead'];

/** Predicado para invalidar toda consulta de leads (qualquer filtro) depois de uma mudança. */
export function ehConsultaDeLeads(q: { queryKey: readonly unknown[] }) {
  const id = (q.queryKey[0] as { _id?: string } | undefined)?._id;
  return id !== undefined && CONSULTAS_DE_LEADS.includes(id);
}
