import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { CandidatosDoHorario } from './CandidatosDoHorario';
import { ListaDeEspera } from './ListaDeEspera';

const ENTRADA = {
  id: 'e1',
  pacienteId: 'p1',
  pacienteNome: 'Maria das Dores',
  profissionalNome: 'Dra. Helena Prado',
  periodo: 'TARDE',
  aPartirDe: '2032-05-01',
  status: 'ATIVA',
};

describe('lista de espera', () => {
  let restaurar = () => {};
  beforeEach(() => logarComo(['AGENDA_LER', 'AGENDA_EDITAR'], ['RECEPCAO']));
  afterEach(() => restaurar());

  it('lista as entradas, inclui uma nova e remove', async () => {
    const posts: { url?: string; corpo?: Record<string, unknown> }[] = [];
    restaurar = simularApi((c) => {
      if (c.method === 'post') {
        posts.push({ url: c.url, corpo: c.data ? JSON.parse(String(c.data)) : undefined });
        return { status: 201, data: ENTRADA };
      }
      if (c.url === '/api/v1/lista-espera') return { status: 200, data: [ENTRADA] };
      if (c.url === '/api/v1/agenda/recursos') {
        return { status: 200, data: { profissionais: [{ id: 'prof1', nome: 'Dra. Helena Prado' }] } };
      }
      return { status: 200, data: { itens: [{ id: 'p1', nome: 'Maria das Dores' }], total: 1 } };
    });
    renderizar(<ListaDeEspera />);
    expect(await screen.findByText('Maria das Dores')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Incluir na lista de espera' })).toBeInTheDocument();

    const u = userEvent.setup();
    await screen.findByRole('option', { name: 'Maria das Dores' });
    await u.selectOptions(screen.getByLabelText('Paciente'), 'p1');
    await u.selectOptions(screen.getByLabelText('Período'), 'TARDE');
    await u.type(screen.getByLabelText('A partir de'), '2032-05-01');
    await u.click(screen.getByRole('button', { name: 'Incluir na lista' }));
    await waitFor(() => expect(posts).toHaveLength(1));
    expect(posts[0]?.url).toBe('/api/v1/lista-espera');
    expect(posts[0]?.corpo).toMatchObject({ pacienteId: 'p1', periodo: 'TARDE', aPartirDe: '2032-05-01' });

    await u.click(screen.getByRole('button', { name: 'Remover Maria das Dores da lista de espera' }));
    await waitFor(() => expect(posts).toHaveLength(2));
    expect(posts[1]?.url).toBe('/api/v1/lista-espera/e1/remocao');
  });

  it('sem permissão de editar não mostra o formulário nem o botão de remover', async () => {
    logarComo(['AGENDA_LER'], ['ENFERMAGEM']);
    restaurar = simularApi(() => ({ status: 200, data: [ENTRADA] }));
    renderizar(<ListaDeEspera />);
    expect(await screen.findByText('Maria das Dores')).toBeInTheDocument();
    expect(screen.queryByText('Incluir na lista de espera')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Remover/ })).not.toBeInTheDocument();
  });

  it('mostra o estado vazio dos candidatos e a ação de ocupar o horário', async () => {
    restaurar = simularApi(() => ({ status: 200, data: [] }));
    const { unmount } = renderizar(<CandidatosDoHorario agendamentoId="a1" aoOcupar={vi.fn()} />);
    expect(await screen.findByText('Ninguém na lista de espera para este horário.')).toBeInTheDocument();
    unmount();
    restaurar();

    restaurar = simularApi(() => ({ status: 200, data: [ENTRADA] }));
    const aoOcupar = vi.fn();
    renderizar(<CandidatosDoHorario agendamentoId="a1" aoOcupar={aoOcupar} />);
    await userEvent.click(await screen.findByRole('button', { name: /Agendar Maria das Dores/ }));
    expect(aoOcupar).toHaveBeenCalledWith(expect.objectContaining({ id: 'e1' }));
  });
});
