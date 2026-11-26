import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { InternalAxiosRequestConfig } from 'axios';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo, TODAS_ADMIN } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PaginaAuditoria } from './PaginaAuditoria';
import { PaginaClinica } from './PaginaClinica';
import { PaginaEquipamentos } from './PaginaEquipamentos';
import { PaginaParametros } from './PaginaParametros';
import { PaginaSalas } from './PaginaSalas';
import { PaginaUnidades } from './PaginaUnidades';
import { PaginaUsuarios } from './PaginaUsuarios';

type Chamada = { metodo?: string; url?: string; corpo?: unknown };

/** API em memória: GET por rota, e registra os POST e PUT. */
function api(rotas: Record<string, unknown>, chamadas: Chamada[] = []) {
  return simularApi((c: InternalAxiosRequestConfig) => {
    const url = c.url ?? '';
    if (c.method !== 'get') {
      chamadas.push({ metodo: c.method, url, corpo: c.data ? JSON.parse(c.data as string) : undefined });
      return { status: c.method === 'post' ? 201 : 200, data: {} };
    }
    const chave = Object.keys(rotas).find((r) => url.endsWith(r));
    return chave ? { status: 200, data: rotas[chave] } : { status: 404 };
  });
}

const UNIDADES = [
  {
    id: 'u1',
    nome: 'Unidade Asa Sul',
    telefone: '6130000000',
    endereco: { cidade: 'Brasília' },
    ativa: true,
  },
  { id: 'u2', nome: 'Unidade Águas Claras', endereco: {}, ativa: false },
];

describe('telas de administração', () => {
  let restaurar = () => {};
  beforeEach(() => logarComo(TODAS_ADMIN));
  afterEach(() => restaurar());

  it('unidades: lista, estado vazio e erro', async () => {
    restaurar = api({ '/api/v1/unidades': UNIDADES });
    const { unmount } = renderizar(<PaginaUnidades />);
    expect(await screen.findByText('Unidade Asa Sul')).toBeInTheDocument();
    expect(screen.getByText('Inativa')).toBeInTheDocument();
    unmount();
    restaurar();

    restaurar = api({ '/api/v1/unidades': [] });
    const vazio = renderizar(<PaginaUnidades />);
    expect(await screen.findByText('Nenhuma unidade cadastrada')).toBeInTheDocument();
    vazio.unmount();
    restaurar();

    restaurar = simularApi(() => ({ status: 500 }));
    renderizar(<PaginaUnidades />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar');
  });

  it('unidades: cria com validação de CEP', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/unidades': UNIDADES }, chamadas);
    renderizar(<PaginaUnidades />);
    await userEvent.click(await screen.findByRole('button', { name: 'Nova unidade' }));
    const dialogo = within(await screen.findByRole('dialog'));
    await userEvent.type(dialogo.getByLabelText('Nome'), 'Unidade Nova');
    await userEvent.type(dialogo.getByLabelText('CEP'), '123');
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    expect(await dialogo.findByText('CEP com 8 dígitos, só números')).toBeInTheDocument();
    await userEvent.clear(dialogo.getByLabelText('CEP'));
    await userEvent.type(dialogo.getByLabelText('CEP'), '70390000');
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    await screen.findByText('Unidade Asa Sul');
    expect(chamadas[0]).toMatchObject({
      metodo: 'post',
      corpo: { nome: 'Unidade Nova', endereco: { cep: '70390000' } },
    });
  });

  it('unidades: edita e desativa', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/unidades': UNIDADES }, chamadas);
    renderizar(<PaginaUnidades />);
    await userEvent.click(await screen.findByRole('button', { name: 'Editar Unidade Asa Sul' }));
    const dialogo = within(await screen.findByRole('dialog'));
    await userEvent.click(dialogo.getByLabelText('Unidade ativa'));
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    await screen.findByText('Unidade Asa Sul');
    expect(chamadas[0]).toMatchObject({ metodo: 'put', url: '/api/v1/unidades/u1', corpo: { ativa: false } });
  });

  it('salas: lista com o nome da unidade e cria', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/salas': [
          { id: 's1', unidadeId: 'u1', nome: 'Consultório 1', tipo: 'CONSULTORIO', ativa: true },
        ],
        '/api/v1/unidades': UNIDADES,
      },
      chamadas,
    );
    renderizar(<PaginaSalas />);
    expect(await screen.findByText('Consultório 1')).toBeInTheDocument();
    expect(await screen.findByText('Unidade Asa Sul')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Nova sala' }));
    const dialogo = within(await screen.findByRole('dialog'));
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    expect(await dialogo.findByText('Escolha a unidade')).toBeInTheDocument();
    await userEvent.selectOptions(dialogo.getByLabelText('Unidade'), 'u1');
    await userEvent.type(dialogo.getByLabelText('Nome'), 'Sala de Laser');
    await userEvent.selectOptions(dialogo.getByLabelText('Tipo'), 'PROCEDIMENTO');
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    await screen.findByText('Consultório 1');
    expect(chamadas[0]).toMatchObject({
      metodo: 'post',
      corpo: { unidadeId: 'u1', nome: 'Sala de Laser', tipo: 'PROCEDIMENTO' },
    });
  });

  it('equipamentos: lista e cria um laser', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/equipamentos': [
          { id: 'e1', unidadeId: 'u1', nome: 'Laser CO2', tipo: 'LASER', ativo: true },
        ],
        '/api/v1/unidades': UNIDADES,
      },
      chamadas,
    );
    renderizar(<PaginaEquipamentos />);
    expect(await screen.findByText('Laser CO2')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Novo equipamento' }));
    const dialogo = within(await screen.findByRole('dialog'));
    await userEvent.selectOptions(await dialogo.findByLabelText('Unidade'), 'u1');
    await userEvent.type(dialogo.getByLabelText('Nome'), 'Laser Novo');
    await userEvent.type(dialogo.getByLabelText('Número de série'), 'SN1');
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    await screen.findByText('Laser CO2');
    expect(chamadas[0]).toMatchObject({ corpo: { nome: 'Laser Novo', tipo: 'LASER', numeroSerie: 'SN1' } });
  });

  it('usuários: mostra situação e exige perfil ao criar', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/usuarios': [
          {
            id: 'a',
            nome: 'Ana',
            email: 'ana@d.local',
            perfis: ['ADMINISTRADOR'],
            ativo: true,
            senhaDefinida: true,
            totpAtivo: true,
          },
          {
            id: 'b',
            nome: 'Bruno',
            email: 'bruno@d.local',
            perfis: ['RECEPCAO'],
            ativo: true,
            senhaDefinida: false,
          },
        ],
      },
      chamadas,
    );
    renderizar(<PaginaUsuarios />);
    expect(await screen.findByText('Convite pendente')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Reenviar convite para Bruno' }));
    await userEvent.click(screen.getByRole('button', { name: 'Redefinir segundo fator de Ana' }));
    await userEvent.click(screen.getByRole('button', { name: 'Novo usuário' }));
    const dialogo = within(await screen.findByRole('dialog'));
    await userEvent.type(dialogo.getByLabelText('Nome'), 'Carla');
    await userEvent.type(dialogo.getByLabelText('Email'), 'carla@d.local');
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    expect(await dialogo.findByText('Escolha pelo menos um perfil')).toBeInTheDocument();
    await userEvent.click(dialogo.getByLabelText('Enfermagem'));
    await userEvent.click(dialogo.getByRole('button', { name: 'Salvar' }));
    await screen.findByText('Ana');
    expect(chamadas.map((c) => c.url)).toEqual([
      '/api/v1/usuarios/b/convite',
      '/api/v1/usuarios/a/totp/redefinir',
      '/api/v1/usuarios',
    ]);
    expect(chamadas[2]?.corpo).toMatchObject({ nome: 'Carla', perfis: ['ENFERMAGEM'] });
  });

  it('usuários: quem só lê não vê botões de edição', async () => {
    logarComo(['USUARIO_LER']);
    restaurar = api({
      '/api/v1/usuarios': [
        { id: 'a', nome: 'Ana', perfis: ['ADMINISTRADOR'], ativo: true, senhaDefinida: true },
      ],
    });
    renderizar(<PaginaUsuarios />);
    expect(await screen.findByText('Ana')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Novo usuário' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Editar Ana' })).not.toBeInTheDocument();
  });

  it('parâmetros: altera um valor', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/parametros': [
          {
            chave: 'agenda.duracao-padrao-minutos',
            valor: '30',
            padrao: '30',
            descricao: 'Duração padrão de uma consulta',
          },
        ],
      },
      chamadas,
    );
    renderizar(<PaginaParametros />);
    const campo = await screen.findByLabelText('Duração padrão de uma consulta');
    await userEvent.clear(campo);
    await userEvent.type(campo, '40');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(chamadas[0]).toMatchObject({
      metodo: 'put',
      url: '/api/v1/parametros/agenda.duracao-padrao-minutos',
      corpo: { valor: '40' },
    });
  });

  it('clínica: salva dados do DPO', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/clinica': { id: 'c', nome: 'Clínica Teste' } }, chamadas);
    renderizar(<PaginaClinica />);
    const nome = await screen.findByLabelText('Nome');
    expect(nome).toHaveValue('Clínica Teste');
    await userEvent.type(screen.getByLabelText('Email do DPO'), 'invalido');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('Email inválido')).toBeInTheDocument();
    await userEvent.clear(screen.getByLabelText('Email do DPO'));
    await userEvent.type(screen.getByLabelText('Email do DPO'), 'dpo@teste.local');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(await screen.findByLabelText('Nome')).toBeInTheDocument();
    await vi_esperar(() => chamadas.length > 0);
    expect(chamadas[0]).toMatchObject({
      metodo: 'put',
      corpo: { nome: 'Clínica Teste', dpoEmail: 'dpo@teste.local' },
    });
  });

  it('auditoria: lista acessos com o nome de quem acessou', async () => {
    restaurar = api({
      '/api/v1/auditoria/acessos': {
        itens: [
          {
            id: 'l1',
            usuarioId: 'a',
            recurso: 'prontuario',
            acao: 'LEITURA',
            ip: '10.0.0.1',
            criadoEm: '2026-11-26T12:00:00Z',
          },
        ],
        total: 1,
      },
      '/api/v1/usuarios': [{ id: 'a', nome: 'Dra. Helena' }],
    });
    renderizar(<PaginaAuditoria />);
    expect(await screen.findByText('prontuario')).toBeInTheDocument();
    expect(await screen.findByText('Dra. Helena')).toBeInTheDocument();
    expect(screen.getByText('Leitura')).toBeInTheDocument();
  });

  it('auditoria: período sem acesso mostra estado vazio', async () => {
    restaurar = api({ '/api/v1/auditoria/acessos': { itens: [], total: 0 }, '/api/v1/usuarios': [] });
    renderizar(<PaginaAuditoria />);
    expect(await screen.findByText('Nenhum acesso a dado clínico no período')).toBeInTheDocument();
  });
});

async function vi_esperar(condicao: () => boolean) {
  for (let i = 0; i < 50 && !condicao(); i++) await new Promise((r) => setTimeout(r, 20));
}
