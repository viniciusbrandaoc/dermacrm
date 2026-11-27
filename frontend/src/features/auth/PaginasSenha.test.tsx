import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { renderizar } from '@/test/utils';
import { PaginaEsqueciSenha, PaginaRedefinirSenha } from './PaginasSenha';

describe('recuperação de senha', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('esqueci a senha sempre mostra a mesma confirmação', async () => {
    restaurar = simularApi(() => ({ status: 202 }));
    renderizar(<PaginaEsqueciSenha />);
    await userEvent.type(screen.getByLabelText('Email'), 'qualquer@demo.local');
    await userEvent.click(screen.getByRole('button', { name: 'Enviar link' }));
    expect(await screen.findByRole('status')).toHaveTextContent('Se o email estiver cadastrado');
  });

  it('sem token no link avisa que é inválido', () => {
    renderizar(<PaginaRedefinirSenha />, { rota: '/redefinir-senha' });
    expect(screen.getByRole('alert')).toHaveTextContent('Link inválido');
  });

  it('exige senha forte e confirmação igual', async () => {
    restaurar = simularApi(() => ({ status: 204 }));
    renderizar(<PaginaRedefinirSenha />, { rota: '/redefinir-senha?token=abc' });
    await userEvent.type(screen.getByLabelText('Nova senha'), 'fraca');
    await userEvent.type(screen.getByLabelText('Repita a senha'), 'outra');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar senha' }));
    expect(await screen.findByText(/Use de 10 a 72 caracteres/)).toBeInTheDocument();
    expect(screen.getByText('As senhas não conferem')).toBeInTheDocument();

    await userEvent.clear(screen.getByLabelText('Nova senha'));
    await userEvent.clear(screen.getByLabelText('Repita a senha'));
    await userEvent.type(screen.getByLabelText('Nova senha'), 'SenhaNova2026');
    await userEvent.type(screen.getByLabelText('Repita a senha'), 'SenhaNova2026');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar senha' }));
    expect(await screen.findByRole('status')).toHaveTextContent('Senha definida');
  });

  it('link expirado mostra o erro da API', async () => {
    restaurar = simularApi(() => ({ status: 422, data: { detail: 'Link inválido ou expirado.' } }));
    renderizar(<PaginaRedefinirSenha />, { rota: '/redefinir-senha?token=velho' });
    await userEvent.type(screen.getByLabelText('Nova senha'), 'SenhaNova2026');
    await userEvent.type(screen.getByLabelText('Repita a senha'), 'SenhaNova2026');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar senha' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Link inválido ou expirado.');
  });
});
