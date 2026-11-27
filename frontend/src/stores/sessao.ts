import { create } from 'zustand';
import type { UsuarioLogadoDto } from '@/api/gerado/types.gen';

export type Permissao = NonNullable<UsuarioLogadoDto['permissoes']>[number];
export type EstadoSessao = 'verificando' | 'anonimo' | 'autenticado';

type Sessao = {
  estado: EstadoSessao;
  tokenAcesso: string | null;
  usuario: UsuarioLogadoDto | null;
  entrar: (token: string, usuario: UsuarioLogadoDto) => void;
  renovarToken: (token: string) => void;
  sair: () => void;
  pode: (p: Permissao) => boolean;
};

/**
 * Sessão só em memória: o token de acesso nunca vai para localStorage. Ao recarregar a página, a
 * sessão volta pelo cookie HttpOnly de refresh (ver restaurarSessao).
 */
export const useSessao = create<Sessao>((set, get) => ({
  estado: 'verificando',
  tokenAcesso: null,
  usuario: null,
  entrar: (tokenAcesso, usuario) => set({ estado: 'autenticado', tokenAcesso, usuario }),
  renovarToken: (tokenAcesso) => set({ tokenAcesso }),
  sair: () => set({ estado: 'anonimo', tokenAcesso: null, usuario: null }),
  pode: (p) => get().usuario?.permissoes?.includes(p) ?? false,
}));
