import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PaginaMensagens } from './PaginaMensagens';

const MENSAGENS = [
  {
    id: 'm1',
    canal: 'WHATSAPP',
    tipo: 'CONFIRMACAO',
    status: 'ENVIADA',
    destino: '(**) *****-1234',
    conteudo: 'Olá, Maria! Seu atendimento foi agendado.',
    pacienteNome: 'Maria Silva',
    agendamentoId: 'a1',
    tentativas: 1,
    aceitaResposta: true,
  },
  {
    id: 'm2',
    canal: 'WHATSAPP',
    tipo: 'LEMBRETE',
    status: 'FALHA',
    destino: '(**) *****-9999',
    conteudo: 'Lembrete',
    tentativas: 3,
    erro: 'ConnectException',
    aceitaResposta: false,
  },
];

describe('mensagens', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('lista enviadas e com falha, e simula a resposta do paciente', async () => {
    logarComo(['LEAD_LER', 'LEAD_EDITAR', 'AGENDA_EDITAR', 'PACIENTE_EDITAR'], ['RECEPCAO']);
    const posts: { url?: string; corpo?: Record<string, unknown> }[] = [];
    restaurar = simularApi((c) => {
      if (c.method === 'post') {
        posts.push({ url: c.url, corpo: JSON.parse(String(c.data)) });
        return { status: 200, data: MENSAGENS[0] };
      }
      return { status: 200, data: MENSAGENS };
    });
    renderizar(<PaginaMensagens />);
    expect(await screen.findByText('Olá, Maria! Seu atendimento foi agendado.')).toBeInTheDocument();
    expect(screen.getByText('Falhou após 3 tentativas')).toBeInTheDocument();
    expect(screen.getByText('Erro: ConnectException')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /Simular/ })).toHaveLength(2);

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Simular: paciente confirmou' }));
    await waitFor(() => expect(posts).toHaveLength(1));
    expect(posts[0]?.url).toBe('/api/v1/mensagens/m1/resposta-simulada');
    expect(posts[0]?.corpo).toEqual({ resposta: 'CONFIRMOU' });

    await u.click(screen.getByRole('button', { name: 'Simular: paciente cancelou' }));
    await waitFor(() => expect(posts).toHaveLength(2));
    expect(posts[1]?.corpo).toEqual({ resposta: 'CANCELOU' });
  });

  it('mostra o erro da API ao simular e o estado vazio', async () => {
    logarComo(['LEAD_LER', 'LEAD_EDITAR', 'AGENDA_EDITAR', 'PACIENTE_EDITAR'], ['RECEPCAO']);
    restaurar = simularApi((c) =>
      c.method === 'post'
        ? { status: 422, data: { detail: 'O agendamento já foi cancelado.' } }
        : { status: 200, data: MENSAGENS },
    );
    renderizar(<PaginaMensagens />);
    await userEvent.click(await screen.findByRole('button', { name: 'Simular: paciente confirmou' }));
    expect(await screen.findByRole('alert')).toBeInTheDocument();
  });

  it('sem mensagens mostra o vazio e sem permissão de editar não mostra botões', async () => {
    logarComo(['LEAD_LER'], ['DERMATOLOGISTA']);
    restaurar = simularApi(() => ({ status: 200, data: [] }));
    renderizar(<PaginaMensagens />);
    expect(await screen.findByText('Nenhuma mensagem por aqui')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Simular/ })).not.toBeInTheDocument();
  });
});
