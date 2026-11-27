import { AxiosError } from 'axios';

type ProblemDetails = {
  detail?: string;
  codigo?: string;
  correlacaoId?: string;
  campos?: { campo: string; mensagem: string }[];
};

/** Mensagem para o usuário a partir do Problem Details da API. */
export function mensagemDeErro(erro: unknown, padrao = 'Não foi possível concluir. Tente de novo.'): string {
  if (erro instanceof AxiosError) {
    const p = erro.response?.data as ProblemDetails | undefined;
    if (p?.detail) return p.detail;
    if (!erro.response) return 'Sem conexão com o servidor.';
  }
  return padrao;
}

export function codigoDeErro(erro: unknown): string | undefined {
  return erro instanceof AxiosError ? (erro.response?.data as ProblemDetails | undefined)?.codigo : undefined;
}
