import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PaginaCampanhas } from './PaginaCampanhas';

const REGRA = {
  id: 'r1',
  procedimentoId: 'pr1',
  procedimentoNome: 'Limpeza de pele',
  mesesDepois: 3,
  mensagem: 'Hora de agendar o seu retorno.',
  ativa: true,
};
const RETORNO = {
  id: 't1',
  procedimentoNome: 'Limpeza de pele',
  dataPrevista: '2027-03-10',
  mensagem: 'Hora de agendar o seu retorno.',
  status: 'PROGRAMADO',
};

describe('campanhas de retorno', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('lista regras e retornos e valida a nova regra antes de enviar', async () => {
    logarComo(['LEAD_LER', 'CAMPANHA_EDITAR'], ['RECEPCAO']);
    const posts: Record<string, unknown>[] = [];
    restaurar = simularApi((c) => {
      if (c.method === 'post') {
        posts.push(JSON.parse(String(c.data)));
        return { status: 201, data: REGRA };
      }
      if (c.url?.includes('/campanhas/regras')) return { status: 200, data: [REGRA] };
      if (c.url?.includes('/campanhas/retornos')) return { status: 200, data: [RETORNO] };
      return { status: 200, data: [{ id: 'pr1', nome: 'Limpeza de pele', ativo: true }] };
    });
    renderizar(<PaginaCampanhas />);
    expect(await screen.findByText('Ativa')).toBeInTheDocument();
    expect(await screen.findByText('Programado')).toBeInTheDocument();
    expect(screen.getByText('10/03/2027')).toBeInTheDocument();

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Nova regra' }));
    expect(screen.getByText('Não escreva informação clínica.')).toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('Escolha o procedimento')).toBeInTheDocument();
    expect(screen.getByText('Escreva a mensagem')).toBeInTheDocument();
    expect(posts).toHaveLength(0);

    await screen.findByRole('option', { name: 'Limpeza de pele' });
    await u.selectOptions(screen.getByLabelText('Procedimento'), 'pr1');
    await u.type(screen.getByLabelText('Mensagem curta (sem dado clínico)'), 'Volte para o retorno.');
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(posts).toHaveLength(1));
    expect(posts[0]).toMatchObject({
      procedimentoId: 'pr1',
      mesesDepois: 3,
      mensagem: 'Volte para o retorno.',
      ativa: true,
    });
  });

  it('sem permissão de editar não mostra os botões de regra e mostra os vazios', async () => {
    logarComo(['LEAD_LER'], ['FINANCEIRO']);
    restaurar = simularApi(() => ({ status: 200, data: [] }));
    renderizar(<PaginaCampanhas />);
    expect(await screen.findByText('Nenhuma regra de retorno cadastrada')).toBeInTheDocument();
    expect(await screen.findByText('Nenhum retorno programado ainda')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Nova regra' })).not.toBeInTheDocument();
  });
});
