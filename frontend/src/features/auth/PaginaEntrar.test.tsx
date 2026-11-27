import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { useSessao } from '@/stores/sessao';
import { simularApi } from '@/test/apiFalsa';
import { renderizar } from '@/test/utils';
import { PaginaEntrar } from './PaginaEntrar';

function tela() {
  return renderizar(
    <Routes>
      <Route path="/entrar" element={<PaginaEntrar />} />
      <Route path="/" element={<p>Área logada</p>} />
    </Routes>,
    { rota: '/entrar' },
  );
}

async function preencher(email: string, senha: string) {
  await userEvent.type(screen.getByLabelText('Email'), email);
  await userEvent.type(screen.getByLabelText('Senha'), senha);
  await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
}

describe('PaginaEntrar', () => {
  let restaurar = () => {};
  beforeEach(() => useSessao.getState().sair());
  afterEach(() => restaurar());

  it('valida os campos antes de chamar a API', async () => {
    let chamou = false;
    restaurar = simularApi(() => {
      chamou = true;
      return { status: 200 };
    });
    tela();
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByText('Informe um email válido')).toBeInTheDocument();
    expect(screen.getByText('Informe a senha')).toBeInTheDocument();
    expect(chamou).toBe(false);
  });

  it('recepção entra direto e vai para a área logada', async () => {
    restaurar = simularApi(() => ({
      status: 200,
      data: { etapa: 'CONCLUIDO', tokenAcesso: 'tk', usuario: { nome: 'Bruno', permissoes: ['AGENDA_LER'] } },
    }));
    tela();
    await preencher('recepcao@demo.local', 'DermaDemo2026');
    expect(await screen.findByText('Área logada')).toBeInTheDocument();
    expect(useSessao.getState().tokenAcesso).toBe('tk');
  });

  it('mostra o erro da API sem dizer se o email existe', async () => {
    restaurar = simularApi(() => ({
      status: 401,
      data: { detail: 'Email ou senha inválidos.', codigo: 'credenciais-invalidas' },
    }));
    tela();
    await preencher('x@demo.local', 'errada');
    expect(await screen.findByRole('alert')).toHaveTextContent('Email ou senha inválidos.');
  });

  it('médico passa pelo código do app autenticador', async () => {
    restaurar = simularApi((config) =>
      config.url?.endsWith('/auth/login')
        ? { status: 200, data: { etapa: 'TOTP', desafio: 'd1' } }
        : JSON.parse(config.data as string).codigo === '123456'
          ? { status: 200, data: { etapa: 'CONCLUIDO', tokenAcesso: 'tk', usuario: { permissoes: [] } } }
          : { status: 401, data: { detail: 'Código inválido.' } },
    );
    tela();
    await preencher('helena@demo.local', 'DermaDemo2026');
    const campo = await screen.findByLabelText('Código de 6 dígitos');
    await userEvent.type(campo, '12');
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }));
    expect(await screen.findByText('Informe os 6 dígitos do app')).toBeInTheDocument();
    await userEvent.clear(campo);
    await userEvent.type(campo, '000000');
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Código inválido.');
    await userEvent.clear(campo);
    await userEvent.type(campo, '123456');
    await userEvent.click(screen.getByRole('button', { name: 'Confirmar' }));
    expect(await screen.findByText('Área logada')).toBeInTheDocument();
  });

  it('primeiro login de administrador mostra o QR code e a chave', async () => {
    restaurar = simularApi(() => ({
      status: 200,
      data: {
        etapa: 'CONFIGURAR_TOTP',
        desafio: 'd1',
        otpauthUri: 'otpauth://totp/DermaCRM:a?secret=ABC',
        segredoTotp: 'ABC',
      },
    }));
    tela();
    await preencher('admin@demo.local', 'DermaDemo2026');
    expect(await screen.findByTitle('QR code para o app autenticador')).toBeInTheDocument();
    expect(screen.getByText('ABC')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Voltar' }));
    expect(screen.getByLabelText('Senha')).toBeInTheDocument();
  });
});
