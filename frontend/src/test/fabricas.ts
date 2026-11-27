import type { UsuarioLogadoDto } from '@/api/gerado/types.gen';
import { useSessao, type Permissao } from '@/stores/sessao';

/** Usuário fictício logado com as permissões pedidas. */
export function logarComo(permissoes: Permissao[], perfis: UsuarioLogadoDto['perfis'] = ['ADMINISTRADOR']) {
  const usuario: UsuarioLogadoDto = {
    id: 'u1',
    nome: 'Ana Teste',
    email: 'ana@teste.local',
    clinicaNome: 'Clínica Teste',
    perfis,
    permissoes,
  };
  useSessao.getState().entrar('token-de-teste', usuario);
  return usuario;
}

export const TODAS_ADMIN: Permissao[] = [
  'CLINICA_LER',
  'CLINICA_EDITAR',
  'ESTRUTURA_LER',
  'ESTRUTURA_EDITAR',
  'USUARIO_LER',
  'USUARIO_EDITAR',
  'PARAMETRO_LER',
  'PARAMETRO_EDITAR',
  'AUDITORIA_LER',
];
