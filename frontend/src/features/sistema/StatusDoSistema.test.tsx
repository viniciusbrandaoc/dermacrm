import { screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { renderizar } from '@/test/utils';
import { StatusDoSistema } from './StatusDoSistema';

describe('StatusDoSistema', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('mostra carregando e depois a versão', async () => {
    restaurar = simularApi(() => ({ status: 200, data: { nome: 'DermaCRM', versao: '1.0' } }));
    renderizar(<StatusDoSistema />);
    expect(screen.getByRole('status')).toBeInTheDocument();
    expect(await screen.findByText('versão 1.0')).toBeInTheDocument();
  });

  it('mostra erro com opção de tentar de novo', async () => {
    restaurar = simularApi(() => ({ status: 503 }));
    renderizar(<StatusDoSistema />);
    expect(await screen.findByRole('alert')).toHaveTextContent('A API não respondeu.');
    expect(screen.getByRole('button', { name: 'Tentar de novo' })).toBeInTheDocument();
  });
});
