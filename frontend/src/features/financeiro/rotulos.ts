import type { CobrancaDto, OrcamentoDto } from '@/api/gerado/types.gen';

export const STATUS_DO_ORCAMENTO: Record<NonNullable<OrcamentoDto['status']>, string> = {
  RASCUNHO: 'Rascunho',
  ENVIADO: 'Enviado',
  APROVADO: 'Aprovado',
  RECUSADO: 'Recusado',
};

export const STATUS_DA_COBRANCA: Record<NonNullable<CobrancaDto['status']>, string> = {
  PENDENTE: 'Pendente',
  PAGO: 'Pago',
  CANCELADO: 'Cancelado',
  ESTORNADO: 'Estornado',
};

export const FORMAS_DE_PAGAMENTO: Record<NonNullable<CobrancaDto['forma']>, string> = {
  PIX: 'Pix',
  BOLETO: 'Boleto',
  CARTAO: 'Cartão',
};

type VarianteDoBadge = 'default' | 'secondary' | 'destructive' | 'outline';

/** A situação sempre aparece em texto; a variante só reforça com o token do tema. */
export const VARIANTE_DO_ORCAMENTO: Record<NonNullable<OrcamentoDto['status']>, VarianteDoBadge> = {
  RASCUNHO: 'outline',
  ENVIADO: 'secondary',
  APROVADO: 'default',
  RECUSADO: 'destructive',
};

export const VARIANTE_DA_COBRANCA: Record<NonNullable<CobrancaDto['status']>, VarianteDoBadge> = {
  PENDENTE: 'secondary',
  PAGO: 'default',
  CANCELADO: 'outline',
  ESTORNADO: 'destructive',
};
