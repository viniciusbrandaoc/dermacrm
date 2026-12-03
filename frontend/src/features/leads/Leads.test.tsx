import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { destinosPossiveis } from './leads';
import { PaginaLeads } from './PaginaLeads';

const LEADS = [
  { id: 'l1', nome: 'Carolina Mendes', telefone: '(61) 98888-2000', origem: 'INSTAGRAM', status: 'NOVO' },
  {
    id: 'l2',
    nome: 'Sabrina Luz',
    telefone: '(61) 98888-2006',
    origem: 'INDICACAO',
    status: 'PERDIDO',
    motivoPerda: 'Achou o valor alto',
  },
];

type Chamada = { url?: string; method?: string; corpo?: Record<string, unknown> };

describe('funil de leads', () => {
  let restaurar = () => {};
  let chamadas: Chamada[] = [];
  beforeEach(() => {
    chamadas = [];
    logarComo(['LEAD_LER', 'LEAD_EDITAR', 'AGENDA_EDITAR', 'PACIENTE_EDITAR'], ['RECEPCAO']);
    restaurar = simularApi((c) => {
      if (c.method !== 'get') {
        chamadas.push({
          url: c.url,
          method: c.method,
          corpo: c.data ? JSON.parse(String(c.data)) : undefined,
        });
        return { status: c.method === 'delete' ? 204 : 200, data: LEADS[0] };
      }
      return { status: 200, data: LEADS };
    });
  });
  afterEach(() => restaurar());

  it('mostra o funil em colunas por etapa, com o motivo de quem foi perdido', async () => {
    renderizar(<PaginaLeads />);
    const novo = within(await screen.findByRole('region', { name: /Novo/ }));
    expect(novo.getByText('Carolina Mendes')).toBeInTheDocument();
    const perdido = within(screen.getByRole('region', { name: /Perdido/ }));
    expect(perdido.getByText('Motivo: Achou o valor alto')).toBeInTheDocument();
    expect(screen.getAllByText('Nenhum lead nesta etapa.')).toHaveLength(3);
  });

  it('filtra por etapa', async () => {
    renderizar(<PaginaLeads />);
    await screen.findByText('Carolina Mendes');
    await userEvent.selectOptions(screen.getByLabelText('Mostrar etapa'), 'PERDIDO');
    expect(screen.queryByText('Carolina Mendes')).not.toBeInTheDocument();
    expect(screen.getByText('Sabrina Luz')).toBeInTheDocument();
  });

  it('cadastra um lead novo', async () => {
    renderizar(<PaginaLeads />);
    await screen.findByText('Carolina Mendes');
    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Novo lead' }));
    await u.click(screen.getByRole('button', { name: 'Salvar lead' }));
    expect(await screen.findByText('Informe o nome')).toBeInTheDocument();
    await u.type(screen.getByLabelText('Nome'), 'Beatriz Souza');
    await u.type(screen.getByLabelText('Telefone'), '(61) 97777-1234');
    await u.click(screen.getByRole('button', { name: 'Salvar lead' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]?.url).toBe('/api/v1/leads');
    expect(chamadas[0]?.corpo).toMatchObject({ nome: 'Beatriz Souza', origem: 'INSTAGRAM' });
  });

  it('mover para perdido pede o motivo antes de chamar a API', async () => {
    renderizar(<PaginaLeads />);
    await screen.findByText('Carolina Mendes');
    const u = userEvent.setup();
    await u.selectOptions(screen.getByLabelText('Mover Carolina Mendes para'), 'PERDIDO');
    await u.click(await screen.findByRole('button', { name: 'Marcar como perdido' }));
    expect(await screen.findByText('Informe o motivo da perda')).toBeInTheDocument();
    expect(chamadas).toHaveLength(0);
    await u.type(screen.getByLabelText('Motivo da perda'), 'Sem interesse');
    await u.click(screen.getByRole('button', { name: 'Marcar como perdido' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]?.url).toBe('/api/v1/leads/l1/status');
    expect(chamadas[0]?.corpo).toEqual({ status: 'PERDIDO', motivo: 'Sem interesse' });
  });

  it('move de etapa, converte em paciente e exclui', async () => {
    renderizar(<PaginaLeads />);
    await screen.findByText('Carolina Mendes');
    const u = userEvent.setup();
    await u.selectOptions(screen.getByLabelText('Mover Carolina Mendes para'), 'AVALIACAO_AGENDADA');
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]?.corpo).toEqual({ status: 'AVALIACAO_AGENDADA' });

    await u.click(screen.getByRole('button', { name: 'Converter Carolina Mendes em paciente' }));
    await u.click(await screen.findByRole('button', { name: 'Converter em paciente' }));
    expect(await screen.findByText('Informe a data de nascimento')).toBeInTheDocument();
    await u.type(screen.getByLabelText('Data de nascimento'), '1990-05-20');
    await u.click(screen.getByRole('button', { name: 'Converter em paciente' }));
    await waitFor(() => expect(chamadas).toHaveLength(2));
    expect(chamadas[1]?.url).toBe('/api/v1/leads/l1/conversao');
    expect(chamadas[1]?.corpo).toMatchObject({ dataNascimento: '1990-05-20' });

    await u.click(screen.getByRole('button', { name: 'Excluir Carolina Mendes' }));
    await u.click(await screen.findByRole('button', { name: 'Excluir lead' }));
    await waitFor(() => expect(chamadas).toHaveLength(3));
    expect(chamadas[2]?.method).toBe('delete');
  });

  it('quem só lê não vê botões de escrita', async () => {
    logarComo(['LEAD_LER'], ['ENFERMAGEM']);
    renderizar(<PaginaLeads />);
    await screen.findByText('Carolina Mendes');
    expect(screen.queryByRole('button', { name: 'Novo lead' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Editar/ })).not.toBeInTheDocument();
  });

  it('regras de destino do funil', () => {
    expect(destinosPossiveis('CONVERTIDO')).toEqual([]);
    expect(destinosPossiveis('PERDIDO')).toEqual(['NOVO']);
    expect(destinosPossiveis('NOVO')).not.toContain('CONVERTIDO');
  });
});
