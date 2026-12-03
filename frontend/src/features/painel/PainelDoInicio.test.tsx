import { screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PainelDoInicio } from './PainelDoInicio';

const PERIODO = { de: '2020-03-01', ate: '2020-03-02' };
const COMPLETO = {
  periodo: PERIODO,
  ocupacaoDaAgenda: { percentual: 50, parte: 3, total: 6 },
  taxaDeFaltas: { percentual: 25, parte: 1, total: 4 },
  conversaoDeLeads: { percentual: 25, parte: 1, total: 4 },
  retencao: { percentual: 50, parte: 1, total: 2 },
  receitaPorProcedimento: [{ procedimento: 'Peeling', total: 400 }],
  agendamentosPorDia: [
    { data: '2020-03-01', quantidade: 2 },
    { data: '2020-03-02', quantidade: 3 },
  ],
};

function api(painel: unknown, status = 200) {
  return simularApi((c) => {
    if ((c.url ?? '').startsWith('/api/v1/painel')) return { status, data: painel };
    return { status: 200, data: [] };
  });
}

describe('PainelDoInicio', () => {
  let restaurar: () => void = () => {};
  afterEach(() => restaurar());

  it('mostra os cartões e os gráficos com os números da API', async () => {
    logarComo([]);
    restaurar = api(COMPLETO);
    renderizar(<PainelDoInicio />);
    expect(await screen.findByText('Ocupação da agenda')).toBeInTheDocument();
    expect(screen.getByText('3 de 6')).toBeInTheDocument();
    expect(screen.getByText('Retenção')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: /Receita por procedimento: Peeling/ })).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Agendamentos por dia: 5 no período' })).toBeInTheDocument();
  });

  it('esconde o cartão e o gráfico que vieram nulos', async () => {
    logarComo([]);
    restaurar = api({
      periodo: PERIODO,
      ocupacaoDaAgenda: COMPLETO.ocupacaoDaAgenda,
      agendamentosPorDia: COMPLETO.agendamentosPorDia,
    });
    renderizar(<PainelDoInicio />);
    expect(await screen.findByText('Ocupação da agenda')).toBeInTheDocument();
    expect(screen.queryByText('Taxa de faltas')).not.toBeInTheDocument();
    expect(screen.queryByText('Conversão de leads')).not.toBeInTheDocument();
    expect(screen.queryByText('Receita por procedimento')).not.toBeInTheDocument();
  });

  it('mostra o estado vazio quando não há movimento', async () => {
    logarComo([]);
    restaurar = api({
      periodo: PERIODO,
      ocupacaoDaAgenda: { percentual: 0, parte: 0, total: 0 },
      receitaPorProcedimento: [],
      agendamentosPorDia: [{ data: '2020-03-01', quantidade: 0 }],
    });
    renderizar(<PainelDoInicio />);
    expect(await screen.findByText('Sem movimento no período')).toBeInTheDocument();
  });

  it('mostra o erro com a opção de tentar de novo', async () => {
    logarComo([]);
    restaurar = api({ detail: 'falhou' }, 500);
    renderizar(<PainelDoInicio />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar');
  });
});
