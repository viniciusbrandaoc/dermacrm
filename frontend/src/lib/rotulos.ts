/** Rótulos em português dos valores que a API devolve como enum. */
export const TIPOS_DE_SALA = {
  CONSULTORIO: 'Consultório',
  PROCEDIMENTO: 'Procedimento',
  CIRURGIA: 'Cirurgia',
} as const;

export const TIPOS_DE_EQUIPAMENTO = {
  LASER: 'Laser',
  LUZ_PULSADA: 'Luz pulsada',
  DERMATOSCOPIO: 'Dermatoscópio',
  CRIOCIRURGIA: 'Criocirurgia',
  RADIOFREQUENCIA: 'Radiofrequência',
  OUTRO: 'Outro',
} as const;

const NOMES_DE_PERFIL: Record<string, string> = {
  ADMINISTRADOR: 'Administrador',
  DERMATOLOGISTA: 'Dermatologista',
  ENFERMAGEM: 'Enfermagem',
  RECEPCAO: 'Recepção',
  FINANCEIRO: 'Financeiro',
};

export function nomeDoPerfil(p: string) {
  return NOMES_DE_PERFIL[p] ?? p;
}
