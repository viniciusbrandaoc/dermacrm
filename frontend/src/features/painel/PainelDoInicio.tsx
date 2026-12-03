import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { mensagemDeErro } from '@/api/erros';
import { listarUnidadesOptions, painelOptions } from '@/api/gerado/@tanstack/react-query.gen';
import type { TaxaDto } from '@/api/gerado/types.gen';
import { Campo, CampoTexto, classeSelect } from '@/components/Campo';
import { Carregando, ErroAoCarregar, Vazio } from '@/components/EstadoDaTela';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { formatarData, formatarMoeda } from '@/features/procedimentos/formato';

const DIA_EM_MS = 24 * 60 * 60 * 1000;
/** Data local no formato aaaa-mm-dd (o toISOString usaria UTC e viraria o dia à noite). */
const isoLocal = (d: Date) =>
  `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const hoje = () => isoLocal(new Date());
const ha30Dias = () => isoLocal(new Date(Date.now() - 29 * DIA_EM_MS));

const CARTOES = [
  {
    campo: 'ocupacaoDaAgenda',
    titulo: 'Ocupação da agenda',
    ajuda: 'Atendimentos realizados sobre agendados',
  },
  { campo: 'taxaDeFaltas', titulo: 'Taxa de faltas', ajuda: 'Faltas sobre realizados mais faltas' },
  { campo: 'conversaoDeLeads', titulo: 'Conversão de leads', ajuda: 'Leads convertidos sobre criados' },
  { campo: 'retencao', titulo: 'Retenção', ajuda: 'Pacientes com 2 ou mais atendimentos' },
] as const;

/** Indicadores da clínica. O que o perfil não pode ver vem nulo da API e o cartão some. */
export function PainelDoInicio() {
  const [de, setDe] = useState(ha30Dias);
  const [ate, setAte] = useState(hoje);
  const [unidadeId, setUnidadeId] = useState('');
  const periodoValido = de !== '' && ate !== '' && de <= ate;
  const unidades = useQuery(listarUnidadesOptions());
  const painel = useQuery({
    ...painelOptions({ query: { de, ate, unidadeId: unidadeId || undefined } }),
    enabled: periodoValido,
  });
  const dados = painel.data;
  const cartoes = CARTOES.filter((c) => dados?.[c.campo]);
  const receita = (dados?.receitaPorProcedimento ?? []).map((r) => ({
    procedimento: r.procedimento,
    total: r.total ?? 0,
  }));
  const porDia = (dados?.agendamentosPorDia ?? []).map((d) => ({
    dia: formatarData(d.data).slice(0, 5),
    quantidade: d.quantidade ?? 0,
  }));
  const semNada =
    !!dados && cartoes.length === 0 && !dados.receitaPorProcedimento && !dados.agendamentosPorDia;
  const semMovimento =
    !!dados &&
    cartoes.every((c) => (dados[c.campo]?.total ?? 0) === 0) &&
    receita.length === 0 &&
    porDia.every((d) => d.quantidade === 0);

  return (
    <section aria-labelledby="titulo-painel" className="space-y-6">
      <h2 id="titulo-painel" className="text-xl font-semibold">
        Painel da clínica
      </h2>
      <div className="flex flex-wrap items-end gap-3">
        <CampoTexto
          id="painel-de"
          rotulo="De"
          type="date"
          value={de}
          onChange={(e) => setDe(e.target.value)}
        />
        <CampoTexto
          id="painel-ate"
          rotulo="Até"
          type="date"
          value={ate}
          onChange={(e) => setAte(e.target.value)}
        />
        <Campo id="painel-unidade" rotulo="Unidade">
          <select
            id="painel-unidade"
            className={classeSelect}
            value={unidadeId}
            onChange={(e) => setUnidadeId(e.target.value)}
          >
            <option value="">Todas as unidades</option>
            {(unidades.data ?? []).map((u) => (
              <option key={u.id} value={u.id}>
                {u.nome}
              </option>
            ))}
          </select>
        </Campo>
      </div>
      {!periodoValido && (
        <p role="alert" className="text-destructive text-sm">
          Informe um período em que a data inicial não passe da final.
        </p>
      )}
      {periodoValido && painel.isPending && <Carregando rotulo="Carregando painel" />}
      {painel.isError && (
        <ErroAoCarregar
          mensagem={mensagemDeErro(painel.error)}
          aoTentarDeNovo={() => void painel.refetch()}
        />
      )}
      {dados && (semNada || semMovimento) && <Vazio titulo="Sem movimento no período" />}
      {dados && !semNada && !semMovimento && (
        <>
          {cartoes.length > 0 && (
            <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              {cartoes.map((c) => (
                <li key={c.campo}>
                  <CartaoDeIndicador titulo={c.titulo} ajuda={c.ajuda} taxa={dados[c.campo]} />
                </li>
              ))}
            </ul>
          )}
          <div className="grid gap-4 lg:grid-cols-2">
            {dados.receitaPorProcedimento && (
              <Card>
                <CardHeader>
                  <CardTitle>
                    <h3>Receita por procedimento</h3>
                  </CardTitle>
                  <CardDescription>Cobranças pagas no período, em reais</CardDescription>
                </CardHeader>
                <CardContent>
                  {receita.length === 0 ? (
                    <Vazio titulo="Nenhuma receita no período" />
                  ) : (
                    <div
                      role="img"
                      aria-label={`Receita por procedimento: ${receita.map((r) => `${r.procedimento} ${formatarMoeda(r.total)}`).join(', ')}`}
                      className="h-64"
                    >
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={receita}>
                          <CartesianGrid stroke="var(--border)" vertical={false} />
                          <XAxis dataKey="procedimento" stroke="var(--muted-foreground)" fontSize={12} />
                          <YAxis stroke="var(--muted-foreground)" fontSize={12} />
                          <Tooltip formatter={(v) => formatarMoeda(Number(v))} />
                          <Bar dataKey="total" name="Receita" fill="var(--chart-1)" />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  )}
                </CardContent>
              </Card>
            )}
            {dados.agendamentosPorDia && (
              <Card>
                <CardHeader>
                  <CardTitle>
                    <h3>Agendamentos por dia</h3>
                  </CardTitle>
                  <CardDescription>Sem contar os cancelados</CardDescription>
                </CardHeader>
                <CardContent>
                  <div
                    role="img"
                    aria-label={`Agendamentos por dia: ${porDia.reduce((s, d) => s + d.quantidade, 0)} no período`}
                    className="h-64"
                  >
                    <ResponsiveContainer width="100%" height="100%">
                      <LineChart data={porDia}>
                        <CartesianGrid stroke="var(--border)" vertical={false} />
                        <XAxis dataKey="dia" stroke="var(--muted-foreground)" fontSize={12} />
                        <YAxis allowDecimals={false} stroke="var(--muted-foreground)" fontSize={12} />
                        <Tooltip />
                        <Line
                          type="monotone"
                          dataKey="quantidade"
                          name="Agendamentos"
                          stroke="var(--chart-2)"
                          strokeWidth={2}
                          dot={false}
                        />
                      </LineChart>
                    </ResponsiveContainer>
                  </div>
                </CardContent>
              </Card>
            )}
          </div>
        </>
      )}
    </section>
  );
}

function CartaoDeIndicador({ titulo, ajuda, taxa }: { titulo: string; ajuda: string; taxa?: TaxaDto }) {
  return (
    <Card className="h-full gap-2">
      <CardHeader>
        <CardTitle>
          <h3 className="text-muted-foreground text-[13px] font-semibold">{titulo}</h3>
        </CardTitle>
      </CardHeader>
      <CardContent className="space-y-1">
        <p className="text-[32px] leading-none font-extrabold" style={{ color: 'var(--titulo)' }}>
          {(taxa?.percentual ?? 0).toLocaleString('pt-BR')}%
        </p>
        <p className="text-muted-foreground text-[13px]">
          {taxa?.parte} de {taxa?.total}
        </p>
        <p className="text-muted-foreground text-xs">{ajuda}</p>
      </CardContent>
    </Card>
  );
}
