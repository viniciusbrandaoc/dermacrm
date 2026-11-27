import { render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { PaginaInicial } from './PaginaInicial';
import { Providers } from './providers';

describe('PaginaInicial', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('mostra o nome do produto e o status da API', async () => {
    restaurar = simularApi(() => ({ status: 200, data: { nome: 'DermaCRM', versao: 'dev' } }));
    render(
      <Providers>
        <PaginaInicial />
      </Providers>,
    );
    expect(screen.getByRole('heading', { level: 1, name: 'DermaCRM' })).toBeInTheDocument();
    expect(await screen.findByText('versão dev')).toBeInTheDocument();
  });
});
