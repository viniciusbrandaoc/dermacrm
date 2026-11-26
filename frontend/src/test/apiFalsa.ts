import { AxiosError, AxiosHeaders, type AxiosAdapter, type InternalAxiosRequestConfig } from 'axios';
import { client } from '@/api/gerado/client.gen';

type Resposta = { status: number; data?: unknown };
type Manipulador = (config: InternalAxiosRequestConfig) => Resposta | Promise<Resposta>;

/**
 * Troca o transporte do axios do cliente gerado por um manipulador em memória. Respostas 4xx e 5xx
 * viram AxiosError, como na rede de verdade. Devolve a função que restaura o transporte original.
 */
export function simularApi(manipulador: Manipulador) {
  const original = client.instance.defaults.adapter;
  const adapter: AxiosAdapter = async (config) => {
    const { status, data } = await manipulador(config);
    const resposta = { data, status, statusText: String(status), headers: new AxiosHeaders(), config };
    if (status >= 400) {
      throw new AxiosError(`HTTP ${status}`, String(status), config, undefined, resposta);
    }
    return resposta;
  };
  client.instance.defaults.adapter = adapter;
  return () => {
    client.instance.defaults.adapter = original;
  };
}
