import { type FetchQueryOptions, type QueryKey, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';

/** Salva o blob como arquivo. O PDF vem pelo cliente gerado, então o token nunca aparece em URL. */
export function salvarArquivo(blob: Blob, nome: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = nome;
  link.click();
  URL.revokeObjectURL(url);
}

/** Baixa um PDF pelo cliente gerado: `baixar(id, nome, baixarXOptions({ path: { id } }))`. */
export function useBaixarPdf() {
  const queryClient = useQueryClient();
  const [baixando, setBaixando] = useState<string | null>(null);
  const baixar = async <TDados, TErro, TChave extends QueryKey>(
    id: string,
    nome: string,
    opcoes: FetchQueryOptions<TDados, TErro, TDados, TChave>,
  ) => {
    setBaixando(id);
    try {
      const dados = await queryClient.fetchQuery({ ...opcoes, staleTime: 0 });
      salvarArquivo(dados as unknown as Blob, nome);
    } catch (e) {
      toast.error(mensagemDeErro(e));
    } finally {
      setBaixando(null);
    }
  };
  return { baixando, baixar };
}
