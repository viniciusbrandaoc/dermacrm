import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PaginaRelacionamento } from './PaginaRelacionamento';

describe('relacionamento', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('mostra aniversariantes e a média do NPS, e registra uma nota', async () => {
    logarComo(['LEAD_LER', 'LEAD_EDITAR', 'PACIENTE_LER'], ['RECEPCAO']);
    const posts: Record<string, unknown>[] = [];
    restaurar = simularApi((c) => {
      if (c.method === 'post') {
        posts.push(JSON.parse(String(c.data)));
        return { status: 201, data: {} };
      }
      if (c.url?.includes('aniversariantes')) {
        return { status: 200, data: [{ pacienteId: 'p1', nome: 'Ana Souza', dia: 12, idade: 34 }] };
      }
      if (c.url?.includes('/nps')) {
        return {
          status: 200,
          data: {
            media: 9,
            total: 2,
            recentes: [{ id: 'n1', pacienteNome: 'Maria Silva', nota: 10, comentario: 'Atendimento ótimo' }],
          },
        };
      }
      return { status: 200, data: { itens: [{ id: 'p1', nome: 'Ana Souza' }], total: 1 } };
    });
    renderizar(<PaginaRelacionamento />);
    expect(await screen.findByText('Ana Souza', { selector: 'span' })).toBeInTheDocument();
    expect(screen.getByText('dia 12 · 34 anos')).toBeInTheDocument();
    expect(await screen.findByTestId('nps-media')).toHaveTextContent('9.0');
    expect(screen.getByText('Atendimento ótimo')).toBeInTheDocument();

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Registrar nota' }));
    expect(await screen.findByText('Escolha o paciente')).toBeInTheDocument();
    expect(posts).toHaveLength(0);
    await screen.findByRole('option', { name: 'Ana Souza' });
    await u.selectOptions(screen.getByLabelText('Paciente'), 'p1');
    await u.type(screen.getByLabelText('Nota de 0 a 10'), '8');
    await u.click(screen.getByRole('button', { name: 'Registrar nota' }));
    await waitFor(() => expect(posts).toHaveLength(1));
    expect(posts[0]).toMatchObject({ pacienteId: 'p1', nota: 8 });
  });

  it('sem respostas mostra o vazio e sem permissão de editar não mostra o formulário', async () => {
    logarComo(['LEAD_LER'], ['DERMATOLOGISTA']);
    restaurar = simularApi((c) =>
      c.url?.includes('/nps')
        ? { status: 200, data: { media: 0, total: 0, recentes: [] } }
        : { status: 200, data: [] },
    );
    renderizar(<PaginaRelacionamento />);
    expect(await screen.findByText('Nenhuma resposta registrada')).toBeInTheDocument();
    expect(screen.getByText('Ninguém faz aniversário neste mês')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Registrar nota' })).not.toBeInTheDocument();
  });
});
