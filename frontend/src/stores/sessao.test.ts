import { beforeEach, describe, expect, it } from 'vitest';
import { useSessao } from './sessao';

describe('sessão', () => {
  beforeEach(() => useSessao.getState().sair());

  it('começa sem permissão e passa a ter ao entrar', () => {
    expect(useSessao.getState().pode('USUARIO_LER')).toBe(false);
    useSessao.getState().entrar('t', { permissoes: ['USUARIO_LER'] });
    expect(useSessao.getState().estado).toBe('autenticado');
    expect(useSessao.getState().pode('USUARIO_LER')).toBe(true);
    expect(useSessao.getState().pode('PRONTUARIO_LER')).toBe(false);
  });

  it('renova o token e limpa tudo ao sair', () => {
    useSessao.getState().entrar('t1', { permissoes: [] });
    useSessao.getState().renovarToken('t2');
    expect(useSessao.getState().tokenAcesso).toBe('t2');
    useSessao.getState().sair();
    expect(useSessao.getState()).toMatchObject({ estado: 'anonimo', tokenAcesso: null, usuario: null });
  });
});
