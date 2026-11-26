import { AxiosError, type InternalAxiosRequestConfig } from 'axios';
import { client } from './gerado/client.gen';
import { renovarSessao } from './gerado/sdk.gen';
import { useSessao } from '@/stores/sessao';

type ConfigComRetentativa = InternalAxiosRequestConfig & { _renovou?: boolean };

const ROTAS_SEM_RENOVACAO = [
  '/api/v1/auth/login',
  '/api/v1/auth/totp',
  '/api/v1/auth/refresh',
  '/api/v1/auth/logout',
];

let renovacaoEmAndamento: Promise<string | null> | null = null;

/** Uma única renovação por vez, mesmo com várias requisições recebendo 401 juntas. */
export function renovarToken(): Promise<string | null> {
  renovacaoEmAndamento ??= renovarSessao({ throwOnError: true })
    .then(({ data }) => {
      if (data.tokenAcesso && data.usuario) {
        useSessao.getState().entrar(data.tokenAcesso, data.usuario);
        return data.tokenAcesso;
      }
      return null;
    })
    .catch(() => {
      useSessao.getState().sair();
      return null;
    })
    .finally(() => {
      renovacaoEmAndamento = null;
    });
  return renovacaoEmAndamento;
}

/** Tenta restaurar a sessão pelo cookie de refresh ao abrir o app. */
export async function restaurarSessao() {
  const token = await renovarToken();
  if (!token) useSessao.getState().sair();
}

let instalado = false;

/** Envia o JWT e, num 401, renova uma vez e repete a requisição. */
export function instalarInterceptadores() {
  if (instalado) return;
  instalado = true;
  client.instance.interceptors.request.use((config) => {
    const token = useSessao.getState().tokenAcesso;
    if (token) config.headers.set('Authorization', `Bearer ${token}`);
    return config;
  });
  client.instance.interceptors.response.use(undefined, async (erro: AxiosError) => {
    const config = erro.config as ConfigComRetentativa | undefined;
    const url = config?.url ?? '';
    if (
      erro.response?.status !== 401 ||
      !config ||
      config._renovou ||
      ROTAS_SEM_RENOVACAO.some((r) => url.includes(r))
    ) {
      throw erro;
    }
    config._renovou = true;
    const token = await renovarToken();
    if (!token) throw erro;
    config.headers.set('Authorization', `Bearer ${token}`);
    return client.instance.request(config);
  });
}
