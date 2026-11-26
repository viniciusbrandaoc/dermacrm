import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { Carregando, ErroAoCarregar, Vazio } from './EstadoDaTela';

describe('EstadoDaTela', () => {
  it('carregando é anunciado para leitor de tela', () => {
    render(<Carregando rotulo="Carregando salas" />);
    expect(screen.getByRole('status', { name: 'Carregando salas' })).toBeInTheDocument();
  });

  it('vazio mostra o título e o conteúdo extra', () => {
    render(<Vazio titulo="Nenhuma sala cadastrada">Cadastre a primeira sala.</Vazio>);
    expect(screen.getByText('Nenhuma sala cadastrada')).toBeInTheDocument();
    expect(screen.getByText('Cadastre a primeira sala.')).toBeInTheDocument();
  });

  it('erro usa mensagem padrão e chama tentar de novo', async () => {
    const tentar = vi.fn();
    render(<ErroAoCarregar aoTentarDeNovo={tentar} />);
    expect(screen.getByRole('alert')).toHaveTextContent('Verifique sua conexão');
    await userEvent.click(screen.getByRole('button', { name: 'Tentar de novo' }));
    expect(tentar).toHaveBeenCalledOnce();
  });

  it('erro sem ação não mostra botão', () => {
    render(<ErroAoCarregar mensagem="Falhou" />);
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });
});
