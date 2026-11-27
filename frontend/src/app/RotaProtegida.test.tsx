import { screen } from '@testing-library/react';
import { Route, Routes } from 'react-router';
import { beforeEach, describe, expect, it } from 'vitest';
import { useSessao } from '@/stores/sessao';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { RotaProtegida } from './RotaProtegida';

function tela() {
  return renderizar(
    <Routes>
      <Route path="/entrar" element={<p>Tela de login</p>} />
      <Route
        path="/usuarios"
        element={
          <RotaProtegida permissao="USUARIO_LER">
            <p>Lista de usuários</p>
          </RotaProtegida>
        }
      />
    </Routes>,
    { rota: '/usuarios' },
  );
}

describe('RotaProtegida', () => {
  beforeEach(() => useSessao.setState({ estado: 'verificando', tokenAcesso: null, usuario: null }));

  it('enquanto verifica a sessão mostra carregando', () => {
    tela();
    expect(screen.getByRole('status', { name: 'Verificando sua sessão' })).toBeInTheDocument();
  });

  it('sem sessão vai para o login', () => {
    useSessao.getState().sair();
    tela();
    expect(screen.getByText('Tela de login')).toBeInTheDocument();
  });

  it('sem a permissão mostra aviso e não o conteúdo', () => {
    logarComo(['AGENDA_LER'], ['RECEPCAO']);
    tela();
    expect(screen.getByRole('heading', { name: 'Sem permissão' })).toBeInTheDocument();
    expect(screen.queryByText('Lista de usuários')).not.toBeInTheDocument();
  });

  it('com a permissão mostra o conteúdo', () => {
    logarComo(['USUARIO_LER']);
    tela();
    expect(screen.getByText('Lista de usuários')).toBeInTheDocument();
  });
});
