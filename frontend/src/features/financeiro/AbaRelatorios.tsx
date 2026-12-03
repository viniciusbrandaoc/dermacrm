import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { toast } from 'sonner';
import { mensagemDeErro } from '@/api/erros';
import {
  definirPercentualDeRepasseMutation,
  relatorioDeFaturamentoOptions,
  relatorioDeReceitaPorProcedimentoOptions,
  relatorioDeRepasseOptions,
} from '@/api/gerado/@tanstack/react-query.gen';
import type { LinhaDeRepasseDto } from '@/api/gerado/types.gen';
import { CampoTexto } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Cabecalho, ListaComEstados } from '@/components/ListaComEstados';
import { Button } from '@/components/ui/button';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { daOperacao, formatarData, formatarMoeda, lerNumero } from '@/features/procedimentos/formato';
import { useSessao } from '@/stores/sessao';

const dosRepasses = daOperacao('relatorioDeRepasse');
const isoDeHoje = () => new Date().toISOString().slice(0, 10);
const inicioDoMes = () => `${isoDeHoje().slice(0, 8)}01`;

/** Aba "Relatórios": faturamento, repasse e receita por procedimento, só do que foi pago no período. */
export function AbaRelatorios() {
  const [de, setDe] = useState(inicioDoMes);
  const [ate, setAte] = useState(isoDeHoje);
  const periodoValido = de !== '' && ate !== '' && de <= ate;
  const query = { de, ate };
  const faturamento = useQuery({ ...relatorioDeFaturamentoOptions({ query }), enabled: periodoValido });
  const repasse = useQuery({ ...relatorioDeRepasseOptions({ query }), enabled: periodoValido });
  const receita = useQuery({
    ...relatorioDeReceitaPorProcedimentoOptions({ query }),
    enabled: periodoValido,
  });
  return (
    <div className="space-y-8">
      <Cabecalho titulo="Relatórios" descricao="Considera só as cobranças pagas, pela data do pagamento." />
      <div className="flex flex-wrap items-end gap-3">
        <CampoTexto
          id="relatorio-de"
          rotulo="De"
          type="date"
          value={de}
          onChange={(e) => setDe(e.target.value)}
        />
        <CampoTexto
          id="relatorio-ate"
          rotulo="Até"
          type="date"
          value={ate}
          onChange={(e) => setAte(e.target.value)}
        />
      </div>
      {!periodoValido && (
        <p role="alert" className="text-destructive text-sm">
          Informe um período em que a data inicial não passe da final.
        </p>
      )}

      <section aria-labelledby="titulo-faturamento" className="space-y-2">
        <h2 id="titulo-faturamento" className="text-lg font-semibold">
          Faturamento
        </h2>
        {faturamento.isPending && <Carregando rotulo="Carregando faturamento" />}
        {faturamento.isError && (
          <ErroAoCarregar
            mensagem={mensagemDeErro(faturamento.error)}
            aoTentarDeNovo={() => void faturamento.refetch()}
          />
        )}
        {faturamento.data && (
          <>
            <p className="text-sm">
              Total no período: <strong>{formatarMoeda(faturamento.data.total)}</strong> em{' '}
              {faturamento.data.quantidade} pagamento(s).
            </p>
            {(faturamento.data.dias ?? []).length === 0 ? (
              <Vazio titulo="Nenhum pagamento no período" />
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Dia</TableHead>
                    <TableHead>Pagamentos</TableHead>
                    <TableHead>Total</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {(faturamento.data.dias ?? []).map((d) => (
                    <TableRow key={d.data}>
                      <TableCell>{formatarData(d.data)}</TableCell>
                      <TableCell>{d.quantidade}</TableCell>
                      <TableCell>{formatarMoeda(d.total)}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            )}
          </>
        )}
      </section>

      <section aria-labelledby="titulo-repasse" className="space-y-2">
        <h2 id="titulo-repasse" className="text-lg font-semibold">
          Repasse por profissional
        </h2>
        <ListaComEstados consulta={repasse} vazio="Nenhum profissional cadastrado">
          {(lista) => (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Profissional</TableHead>
                  <TableHead>Faturado</TableHead>
                  <TableHead>Percentual</TableHead>
                  <TableHead>Repasse</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {lista.map((l) => (
                  <LinhaDeRepasse key={l.profissionalId} linha={l} />
                ))}
              </TableBody>
            </Table>
          )}
        </ListaComEstados>
      </section>

      <section aria-labelledby="titulo-receita" className="space-y-2">
        <h2 id="titulo-receita" className="text-lg font-semibold">
          Receita por procedimento
        </h2>
        <ListaComEstados consulta={receita} vazio="Nenhuma receita no período">
          {(lista) => (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Procedimento</TableHead>
                  <TableHead>Receita</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {lista.map((l) => (
                  <TableRow key={l.procedimentoId ?? 'sem-procedimento'}>
                    <TableCell>{l.nome}</TableCell>
                    <TableCell>{formatarMoeda(l.total)}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </ListaComEstados>
      </section>
    </div>
  );
}

function LinhaDeRepasse({ linha }: { linha: LinhaDeRepasseDto }) {
  const podeEditar = useSessao((s) => s.pode('FINANCEIRO_EDITAR'));
  const queryClient = useQueryClient();
  const [texto, setTexto] = useState(String(linha.percentual ?? 40));
  const numero = lerNumero(texto);
  const valido = texto.trim() !== '' && numero >= 0 && numero <= 100;
  const salvar = useMutation({
    ...definirPercentualDeRepasseMutation(),
    onSuccess: () => {
      void queryClient.invalidateQueries({ predicate: dosRepasses });
      toast.success('Percentual salvo');
    },
    onError: (e) => toast.error(mensagemDeErro(e)),
  });
  return (
    <TableRow>
      <TableCell className="font-medium">{linha.nome}</TableCell>
      <TableCell>{formatarMoeda(linha.faturado)}</TableCell>
      <TableCell>
        {podeEditar ? (
          <div className="flex items-end gap-2">
            <CampoTexto
              id={`percentual-${linha.profissionalId}`}
              rotulo={`Percentual de ${linha.nome} (%)`}
              inputMode="decimal"
              className="w-40"
              value={texto}
              erro={valido ? undefined : 'De 0 a 100'}
              onChange={(e) => setTexto(e.target.value)}
            />
            <Button
              size="sm"
              variant="outline"
              disabled={!valido || salvar.isPending}
              aria-label={`Salvar percentual de ${linha.nome}`}
              onClick={() =>
                salvar.mutate({ path: { id: linha.profissionalId ?? '' }, body: { percentual: numero } })
              }
            >
              Salvar
            </Button>
          </div>
        ) : (
          `${linha.percentual}%`
        )}
      </TableCell>
      <TableCell>{formatarMoeda(linha.repasse)}</TableCell>
    </TableRow>
  );
}
