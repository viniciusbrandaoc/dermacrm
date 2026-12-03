import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { listarOrcamentosOptions } from '@/api/gerado/@tanstack/react-query.gen';
import type { OrcamentoDto } from '@/api/gerado/types.gen';
import { ListaComEstados } from '@/components/ListaComEstados';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent } from '@/components/ui/dialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatarData, formatarMoeda } from '@/features/procedimentos/formato';
import { useSessao } from '@/stores/sessao';
import { CobrancasDoPaciente } from './AbaCobrancas';
import { DetalheDoOrcamento } from './AbaOrcamentos';
import { STATUS_DO_ORCAMENTO, VARIANTE_DO_ORCAMENTO } from './rotulos';

/** Aba "Financeiro" do paciente: orçamentos e cobranças dele, só leitura. */
export function FinanceiroDoPaciente({ pacienteId }: { pacienteId: string }) {
  const verOrcamentos = useSessao((s) => s.pode('ORCAMENTO_LER'));
  const verCobrancas = useSessao((s) => s.pode('COBRANCA_LER'));
  return (
    <div className="space-y-8">
      {verOrcamentos && <OrcamentosDoPaciente pacienteId={pacienteId} />}
      {verCobrancas && (
        <section aria-labelledby="titulo-cobrancas-paciente" className="space-y-2">
          <h2 id="titulo-cobrancas-paciente" className="text-lg font-semibold">
            Cobranças
          </h2>
          <CobrancasDoPaciente pacienteId={pacienteId} />
        </section>
      )}
    </div>
  );
}

function OrcamentosDoPaciente({ pacienteId }: { pacienteId: string }) {
  const consulta = useQuery(listarOrcamentosOptions({ query: { pacienteId } }));
  const [aberto, setAberto] = useState<OrcamentoDto | null>(null);
  return (
    <section aria-labelledby="titulo-orcamentos-paciente" className="space-y-2">
      <h2 id="titulo-orcamentos-paciente" className="text-lg font-semibold">
        Orçamentos
      </h2>
      <ListaComEstados consulta={consulta} vazio="Nenhum orçamento deste paciente">
        {(lista) => (
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>Itens</TableHead>
                <TableHead>Total</TableHead>
                <TableHead>Validade</TableHead>
                <TableHead>Situação</TableHead>
                <TableHead>
                  <span className="sr-only">Ações</span>
                </TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {lista.map((o) => (
                <TableRow key={o.id}>
                  <TableCell>{(o.itens ?? []).map((i) => i.procedimentoNome).join(', ')}</TableCell>
                  <TableCell>{formatarMoeda(o.total)}</TableCell>
                  <TableCell>{formatarData(o.validade)}</TableCell>
                  <TableCell>
                    <Badge variant={VARIANTE_DO_ORCAMENTO[o.status ?? 'RASCUNHO']}>
                      {STATUS_DO_ORCAMENTO[o.status ?? 'RASCUNHO']}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-right">
                    <Button variant="ghost" size="sm" onClick={() => setAberto(o)}>
                      Detalhes
                    </Button>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </ListaComEstados>
      <Dialog open={aberto !== null} onOpenChange={(a) => !a && setAberto(null)}>
        <DialogContent className="sm:max-w-xl">
          {aberto && <DetalheDoOrcamento orcamento={aberto} />}
        </DialogContent>
      </Dialog>
    </section>
  );
}
