import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router';
import { afterEach, describe, expect, it } from 'vitest';
import { useSessao } from '@/stores/sessao';
import { simularApi } from '@/test/apiFalsa';
import { logarComo, TODAS_ADMIN } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { Shell } from './Shell';

function tela() {
  return renderizar(
    <Routes>
      <Route path="/" element={<Shell />}>
        <Route index element={<p>Conteúdo</p>} />
      </Route>
      <Route path="/entrar" element={<p>Tela de login</p>} />
    </Routes>,
  );
}

describe('Shell', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('administrador vê o menu de administração', () => {
    logarComo(TODAS_ADMIN);
    tela();
    const menu = within(screen.getByRole('navigation', { name: 'Menu principal' }));
    for (const item of [
      'Início',
      'Clínica',
      'Unidades',
      'Salas',
      'Equipamentos',
      'Usuários',
      'Parâmetros',
      'Auditoria',
    ]) {
      expect(menu.getByRole('link', { name: item })).toBeInTheDocument();
    }
  });

  it('recepção não vê administração', () => {
    logarComo(['CLINICA_LER', 'ESTRUTURA_LER', 'AGENDA_LER'], ['RECEPCAO']);
    tela();
    const menu = within(screen.getByRole('navigation', { name: 'Menu principal' }));
    expect(menu.getByRole('link', { name: 'Início' })).toBeInTheDocument();
    expect(menu.queryByRole('link', { name: 'Usuários' })).not.toBeInTheDocument();
    expect(menu.queryByRole('link', { name: 'Unidades' })).not.toBeInTheDocument();
    expect(screen.getByText(/Recepção/)).toBeInTheDocument();
  });

  it('sair encerra a sessão e volta para o login', async () => {
    restaurar = simularApi(() => ({ status: 204 }));
    logarComo(TODAS_ADMIN);
    tela();
    await userEvent.click(screen.getByRole('button', { name: 'Sair' }));
    expect(await screen.findByText('Tela de login')).toBeInTheDocument();
    expect(useSessao.getState().estado).toBe('anonimo');
  });
});
