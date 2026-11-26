import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { listarUnidades } from '@/api/gerado/sdk.gen';
import { useSessao } from '@/stores/sessao';
import { simularApi } from '@/test/apiFalsa';
import { instalarInterceptadores, restaurarSessao } from './sessao';

describe('interceptadores da sessão', () => {
  let restaurar = () => {};
  beforeEach(() => {
    instalarInterceptadores();
    useSessao.getState().entrar('token-velho', { permissoes: [] });
  });
  afterEach(() => restaurar());

  it('envia o token e, num 401, renova uma vez e repete a requisição', async () => {
    const autorizacoes: (string | undefined)[] = [];
    restaurar = simularApi((config) => {
      if (config.url?.endsWith('/auth/refresh'))
        return {
          status: 200,
          data: { etapa: 'CONCLUIDO', tokenAcesso: 'token-novo', usuario: { permissoes: [] } },
        };
      autorizacoes.push(config.headers.get('Authorization') as string | undefined);
      return autorizacoes.length === 1
        ? { status: 401 }
        : { status: 200, data: [{ id: '1', nome: 'Unidade' }] };
    });
    const { data } = await listarUnidades({ throwOnError: true });
    expect(data).toHaveLength(1);
    expect(autorizacoes).toEqual(['Bearer token-velho', 'Bearer token-novo']);
    expect(useSessao.getState().tokenAcesso).toBe('token-novo');
  });

  it('se a renovação falha, encerra a sessão e devolve o erro', async () => {
    restaurar = simularApi(() => ({ status: 401 }));
    await expect(listarUnidades({ throwOnError: true })).rejects.toBeTruthy();
    expect(useSessao.getState().estado).toBe('anonimo');
  });

  it('403 não tenta renovar', async () => {
    let chamadas = 0;
    restaurar = simularApi(() => {
      chamadas++;
      return { status: 403 };
    });
    await expect(listarUnidades({ throwOnError: true })).rejects.toBeTruthy();
    expect(chamadas).toBe(1);
    expect(useSessao.getState().estado).toBe('autenticado');
  });

  it('restaura a sessão pelo cookie ao abrir o app', async () => {
    useSessao.getState().sair();
    restaurar = simularApi(() => ({
      status: 200,
      data: { etapa: 'CONCLUIDO', tokenAcesso: 'novo', usuario: { nome: 'Ana', permissoes: [] } },
    }));
    await restaurarSessao();
    expect(useSessao.getState().usuario?.nome).toBe('Ana');
  });
});
