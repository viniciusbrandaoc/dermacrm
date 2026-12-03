import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { InternalAxiosRequestConfig } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { BotaoExportarDados } from './BotaoExportarDados';
import { PaginaLgpd } from './PaginaLgpd';
import { PedidosDoTitular } from './PedidosDoTitular';

type Chamada = { metodo?: string; url?: string; corpo?: unknown };

function api(rotas: Record<string, unknown>, chamadas: Chamada[] = []) {
  return simularApi((c: InternalAxiosRequestConfig) => {
    const url = c.url ?? '';
    if (c.method !== 'get') {
      chamadas.push({ metodo: c.method, url, corpo: c.data ? JSON.parse(c.data as string) : undefined });
      return { status: 200, data: { removidos: 1 } };
    }
    const chave = Object.keys(rotas).find((r) => url.endsWith(r));
    return chave ? { status: 200, data: rotas[chave] } : { status: 404 };
  });
}

const PEDIDOS = [
  {
    id: 'p1',
    campo: 'TELEFONE',
    valorPedido: '(61) 98888-0000',
    status: 'ABERTO',
    criadoEm: '2031-01-05T10:00:00Z',
  },
  {
    id: 'p2',
    campo: 'EMAIL',
    valorPedido: 'novo@teste.local',
    status: 'RECUSADO',
    motivoRecusa: 'Documento não confere',
    criadoEm: '2031-01-04T10:00:00Z',
  },
];

describe('LGPD', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('pedidos do titular: lista com situação em texto e marca como atendido', async () => {
    logarComo(['PACIENTE_LER', 'PACIENTE_EDITAR']);
    const chamadas: Chamada[] = [];
    restaurar = api({ '/pedidos-do-titular': PEDIDOS }, chamadas);
    renderizar(<PedidosDoTitular pacienteId="x1" />);

    expect(await screen.findByText('(61) 98888-0000')).toBeInTheDocument();
    expect(screen.getByText('Aberto')).toBeInTheDocument();
    expect(screen.getByText('Recusado')).toBeInTheDocument();
    expect(screen.getByText('Motivo: Documento não confere')).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: 'Marcar como atendido' }));
    await waitFor(() => expect(chamadas[0]?.url).toContain('/pedidos-do-titular/p1/atendimento'));
  });

  it('pedidos do titular: sem permissão de edição não mostra ações', async () => {
    logarComo(['PACIENTE_LER']);
    restaurar = api({ '/pedidos-do-titular': PEDIDOS });
    renderizar(<PedidosDoTitular pacienteId="x1" />);

    expect(await screen.findByText('(61) 98888-0000')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Marcar como atendido' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Registrar pedido' })).not.toBeInTheDocument();
  });

  it('pedidos do titular: estado vazio', async () => {
    logarComo(['PACIENTE_LER']);
    restaurar = api({ '/pedidos-do-titular': [] });
    renderizar(<PedidosDoTitular pacienteId="x1" />);
    expect(await screen.findByText('Nenhum pedido registrado')).toBeInTheDocument();
  });

  it('botão de exportar só aparece com a permissão', () => {
    logarComo(['PACIENTE_LER']);
    const { unmount } = renderizar(<BotaoExportarDados pacienteId="x1" />);
    expect(screen.queryByRole('button', { name: /Exportar dados/ })).not.toBeInTheDocument();
    unmount();

    logarComo(['LGPD_EXPORTAR']);
    renderizar(<BotaoExportarDados pacienteId="x1" />);
    expect(screen.getByRole('button', { name: /Exportar dados \(LGPD\)/ })).toBeInTheDocument();
  });

  it('relatório do DPO mostra quem acessou e o estado vazio', async () => {
    logarComo(['AUDITORIA_LER', 'LGPD_ADMINISTRAR']);
    restaurar = api({
      '/api/v1/lgpd/relatorio-dpo': {
        itens: [
          {
            id: 'a1',
            usuarioNome: 'Dra. Teste',
            pacienteNome: 'Paciente Fictício',
            recurso: 'prontuario',
            acao: 'LEITURA',
            ip: '127.0.0.1',
            criadoEm: '2031-01-05T10:00:00Z',
          },
        ],
      },
    });
    renderizar(<PaginaLgpd />);
    expect(await screen.findByText('Dra. Teste')).toBeInTheDocument();
    expect(screen.getByText('Paciente Fictício')).toBeInTheDocument();
    expect(screen.getByText('Leitura')).toBeInTheDocument();
  });

  it('arquivos órfãos: lista, exige seleção e só remove após confirmar', async () => {
    logarComo(['AUDITORIA_LER', 'LGPD_ADMINISTRAR']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/lgpd/relatorio-dpo': { itens: [] },
        '/api/v1/lgpd/arquivos-orfaos': [
          {
            chave: 'clinicas/c1/pacientes/p1/fotos/f1.jpg',
            tamanhoBytes: 2048,
            modificadoEm: '2031-01-01T10:00:00Z',
          },
        ],
      },
      chamadas,
    );
    renderizar(<PaginaLgpd />);
    await userEvent.click(await screen.findByRole('tab', { name: 'Arquivos órfãos' }));

    const remover = await screen.findByRole('button', { name: /Remover selecionados \(0\)/ });
    expect(remover).toBeDisabled();
    await userEvent.click(screen.getByRole('checkbox', { name: /f1.jpg/ }));
    await userEvent.click(screen.getByRole('button', { name: /Remover selecionados \(1\)/ }));
    expect(chamadas).toHaveLength(0);

    await userEvent.click(await screen.findByRole('button', { name: 'Confirmar remoção' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]?.corpo).toEqual({ chaves: ['clinicas/c1/pacientes/p1/fotos/f1.jpg'], confirmo: true });
  });
});
