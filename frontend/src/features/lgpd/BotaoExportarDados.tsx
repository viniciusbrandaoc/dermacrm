import { Download } from 'lucide-react';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import { exportarDadosDoTitular } from '@/api/gerado/sdk.gen';
import { Button } from '@/components/ui/button';
import { useSessao } from '@/stores/sessao';

/** Baixa um JSON com todos os dados do titular (LGPD art. 18). A API registra a exportação em log_acesso. */
export function BotaoExportarDados({ pacienteId }: { pacienteId: string }) {
  const pode = useSessao((s) => s.pode('LGPD_EXPORTAR'));
  const [baixando, setBaixando] = useState(false);
  if (!pode) return null;
  const exportar = async () => {
    setBaixando(true);
    try {
      const { data } = await exportarDadosDoTitular({ path: { pacienteId }, throwOnError: true });
      const arquivo = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(arquivo);
      const link = document.createElement('a');
      link.href = url;
      link.download = `dados-do-titular-${pacienteId}.json`;
      link.click();
      URL.revokeObjectURL(url);
      toast.success('Exportação gerada e registrada na auditoria');
    } catch (e) {
      toast.error(mensagemDeErro(e));
    } finally {
      setBaixando(false);
    }
  };
  return (
    <Button variant="outline" size="sm" disabled={baixando} onClick={() => void exportar()}>
      <Download aria-hidden="true" /> Exportar dados (LGPD)
    </Button>
  );
}
