import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { InternalAxiosRequestConfig } from 'axios';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import type { AgendamentoDto } from '@/api/gerado/types.gen';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { DetalheAgendamento } from './DetalheAgendamento';
import { FormularioAgendamento } from './FormularioAgendamento';
import { PaginaAgenda } from './PaginaAgenda';
import { deCampo, paraCampo } from './agenda';

const RECURSOS = {
  profissionais: [
    { id: 'prof1', nome: 'Dra. Helena Prado' },
    { id: 'prof2', nome: 'Enf. Carla Dias' },
  ],
  salas: [{ id: 'sala1', nome: 'Consultório 1' }],
  equipamentos: [{ id: 'eq1', nome: 'Laser fracionado' }],
};

const AGENDAMENTO: AgendamentoDto = {
  id: 'a1',
  pacienteId: 'p1',
  pacienteNome: 'Maria das Dores',
  pacienteTelefone: '(61) 98888-7766',
  profissionalId: 'prof1',
  profissionalNome: 'Dra. Helena Prado',
  salaId: 'sala1',
  salaNome: 'Consultório 1',
  tipo: 'CONSULTA',
  status: 'AGENDADO',
  inicio: '2032-03-01T13:00:00Z',
  fim: '2032-03-01T13:30:00Z',
  proximos: ['CONFIRMADO', 'EM_ATENDIMENTO', 'FALTOU', 'CANCELADO'],
  versao: 0,
};

type Chamada = {
  metodo?: string;
  url?: string;
  corpo?: Record<string, unknown>;
  params?: Record<string, unknown>;
};

function api(chamadas: Chamada[], respostas: (c: Chamada) => { status: number; data?: unknown } | undefined) {
  return simularApi((c: InternalAxiosRequestConfig) => {
    const [caminho, busca = ''] = (c.url ?? '').split('?');
    const chamada: Chamada = {
      metodo: c.method,
      url: caminho,
      corpo: typeof c.data === 'string' ? JSON.parse(c.data) : c.data,
      params: { ...Object.fromEntries(new URLSearchParams(busca)), ...c.params },
    };
    chamadas.push(chamada);
    const r = respostas(chamada);
    if (r) return r;
    if (chamada.url === '/api/v1/agenda/recursos') return { status: 200, data: RECURSOS };
    if (chamada.url === '/api/v1/pacientes') {
      return {
        status: 200,
        data: { itens: [{ id: 'p1', nome: 'Maria das Dores', telefone: '(61) 98888-7766' }], total: 1 },
      };
    }
    return { status: 404, data: { detail: 'Não encontrado' } };
  });
}

describe('agenda', () => {
  let restaurar = () => {};
  beforeEach(() => logarComo(['AGENDA_LER', 'AGENDA_EDITAR', 'PACIENTE_LER'], ['RECEPCAO']));
  afterEach(() => restaurar());

  it('converte o horário do campo para ISO em UTC e volta', () => {
    const d = new Date(2032, 2, 1, 10, 30);
    expect(paraCampo(d)).toBe('2032-03-01T10:30');
    expect(deCampo('2032-03-01T10:30')).toBe(d.toISOString());
  });

  it('agenda com paciente buscado e horário em UTC', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas, (c) =>
      c.metodo === 'post' ? { status: 201, data: { ...AGENDAMENTO, id: 'novo' } } : undefined,
    );
    let salvou = false;
    const inicio = new Date(2032, 2, 1, 10, 0);
    renderizar(
      <FormularioAgendamento
        inicio={inicio}
        fim={new Date(2032, 2, 1, 10, 30)}
        aoSalvar={() => (salvou = true)}
      />,
    );
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Buscar paciente'), 'Maria');
    await waitFor(() =>
      expect(chamadas.some((c) => c.url === '/api/v1/pacientes' && c.params?.busca === 'Maria')).toBe(true),
    );
    await screen.findByRole('option', { name: /Maria das Dores/ });
    await u.selectOptions(screen.getByLabelText('Paciente'), 'p1');
    await screen.findByRole('option', { name: 'Dra. Helena Prado' });
    await u.selectOptions(screen.getByLabelText('Profissional'), 'prof1');
    await u.selectOptions(screen.getByLabelText('Sala'), 'sala1');
    await u.selectOptions(screen.getByLabelText('Tipo'), 'RETORNO');
    await u.click(screen.getByRole('button', { name: 'Agendar' }));
    await waitFor(() => expect(salvou).toBe(true));
    const post = chamadas.find((c) => c.metodo === 'post');
    expect(post?.url).toBe('/api/v1/agendamentos');
    expect(post?.corpo).toMatchObject({
      pacienteId: 'p1',
      profissionalId: 'prof1',
      salaId: 'sala1',
      tipo: 'RETORNO',
      inicio: inicio.toISOString(),
    });
    expect(post?.corpo?.equipamentoId).toBeUndefined();
  });

  it('agenda um procedimento usando o saldo de um pacote do paciente', async () => {
    logarComo(['AGENDA_LER', 'AGENDA_EDITAR', 'PACIENTE_LER', 'PACOTE_LER'], ['RECEPCAO']);
    const chamadas: Chamada[] = [];
    const pacotes = [
      { id: 'pc1', procedimentoNome: 'Peeling', quantidade: 6, saldo: 4, status: 'ATIVO' },
      { id: 'pc2', procedimentoNome: 'Laser', quantidade: 3, saldo: 0, status: 'ESGOTADO' },
    ];
    restaurar = api(chamadas, (c) => {
      if (c.metodo === 'post') return { status: 201, data: { ...AGENDAMENTO, id: 'novo' } };
      if (c.url === '/api/v1/pacientes/p1/pacotes') return { status: 200, data: pacotes };
      if (c.url === '/api/v1/procedimentos') return { status: 200, data: [] };
      return undefined;
    });
    let salvou = false;
    renderizar(
      <FormularioAgendamento
        inicio={new Date(2032, 2, 1, 10, 0)}
        fim={new Date(2032, 2, 1, 10, 30)}
        aoSalvar={() => (salvou = true)}
      />,
    );
    const u = userEvent.setup();
    await u.type(screen.getByLabelText('Buscar paciente'), 'Maria');
    await screen.findByRole('option', { name: /Maria das Dores/ });
    await u.selectOptions(screen.getByLabelText('Paciente'), 'p1');
    await screen.findByRole('option', { name: 'Dra. Helena Prado' });
    await u.selectOptions(screen.getByLabelText('Profissional'), 'prof1');
    await u.selectOptions(screen.getByLabelText('Sala'), 'sala1');
    expect(screen.queryByLabelText('Usar pacote (opcional)')).not.toBeInTheDocument();
    await u.selectOptions(screen.getByLabelText('Tipo'), 'PROCEDIMENTO');
    const opcao = await screen.findByRole('option', { name: 'Peeling (4 de 6 sessões)' });
    expect(opcao).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /^Laser \(/ })).not.toBeInTheDocument();
    await u.selectOptions(screen.getByLabelText('Usar pacote (opcional)'), 'pc1');
    expect(screen.queryByLabelText('Procedimento (opcional)')).not.toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: 'Agendar' }));
    await waitFor(() => expect(salvou).toBe(true));
    const post = chamadas.find((c) => c.metodo === 'post');
    expect(post?.corpo).toMatchObject({ pacienteId: 'p1', tipo: 'PROCEDIMENTO', pacoteId: 'pc1' });
    expect(post?.corpo?.procedimentoId).toBeUndefined();
  });

  it('mostra o conflito que a API devolve e não fecha', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas, (c) =>
      c.metodo === 'post'
        ? { status: 409, data: { codigo: 'sala-ocupada', detail: 'A sala já está ocupada neste horário.' } }
        : undefined,
    );
    let salvou = false;
    renderizar(
      <FormularioAgendamento
        inicio={new Date(2032, 2, 1, 10, 0)}
        fim={new Date(2032, 2, 1, 10, 30)}
        profissionalId="prof1"
        aoSalvar={() => (salvou = true)}
      />,
    );
    const u = userEvent.setup();
    await screen.findByRole('option', { name: /Maria das Dores/ });
    await u.selectOptions(screen.getByLabelText('Paciente'), 'p1');
    await screen.findByRole('option', { name: 'Consultório 1' });
    await u.selectOptions(screen.getByLabelText('Sala'), 'sala1');
    await u.click(screen.getByRole('button', { name: 'Agendar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('A sala já está ocupada neste horário.');
    expect(salvou).toBe(false);
  });

  it('não envia sem paciente e com fim antes do início', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas, () => undefined);
    renderizar(
      <FormularioAgendamento
        inicio={new Date(2032, 2, 1, 10, 0)}
        fim={new Date(2032, 2, 1, 9, 0)}
        aoSalvar={() => {}}
      />,
    );
    await userEvent.setup().click(screen.getByRole('button', { name: 'Agendar' }));
    expect(await screen.findByText('Escolha o paciente')).toBeInTheDocument();
    expect(screen.getByText('O fim precisa ser depois do início')).toBeInTheDocument();
    expect(chamadas.some((c) => c.metodo === 'post')).toBe(false);
  });

  it('remarca enviando a versão que o usuário viu', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas, (c) => (c.metodo === 'put' ? { status: 200, data: AGENDAMENTO } : undefined));
    let salvou = false;
    renderizar(
      <FormularioAgendamento agendamento={{ ...AGENDAMENTO, versao: 3 }} aoSalvar={() => (salvou = true)} />,
    );
    expect(screen.getByText('Maria das Dores')).toBeInTheDocument();
    expect(screen.queryByLabelText('Buscar paciente')).not.toBeInTheDocument();
    await screen.findByRole('option', { name: 'Consultório 1' });
    await userEvent.setup().click(screen.getByRole('button', { name: 'Salvar alterações' }));
    await waitFor(() => expect(salvou).toBe(true));
    const put = chamadas.find((c) => c.metodo === 'put');
    expect(put?.url).toBe('/api/v1/agendamentos/a1');
    expect(put?.corpo).toMatchObject({
      versao: 3,
      inicio: new Date(AGENDAMENTO.inicio ?? '').toISOString(),
      fim: new Date(AGENDAMENTO.fim ?? '').toISOString(),
    });
  });

  it('detalhe oferece só as próximas ações da API e cancela com motivo', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas, (c) =>
      c.metodo === 'post'
        ? {
            status: 200,
            data: {
              ...AGENDAMENTO,
              status: c.corpo?.status,
              motivoCancelamento: c.corpo?.motivo,
              proximos: [],
            },
          }
        : undefined,
    );
    let atual: AgendamentoDto | undefined;
    renderizar(
      <DetalheAgendamento agendamento={AGENDAMENTO} aoEditar={() => {}} aoMudar={(a) => (atual = a)} />,
    );
    expect(screen.getByRole('link', { name: 'Maria das Dores' })).toHaveAttribute('href', '/pacientes/p1');
    expect(screen.getByRole('button', { name: 'Confirmar presença' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Marcar falta' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Concluir atendimento' })).not.toBeInTheDocument();
    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Cancelar agendamento' }));
    await u.type(screen.getByLabelText('Motivo do cancelamento'), 'Paciente viajou');
    await u.click(screen.getByRole('button', { name: 'Confirmar cancelamento' }));
    await waitFor(() => expect(atual?.status).toBe('CANCELADO'));
    expect(chamadas.find((c) => c.metodo === 'post')).toMatchObject({
      url: '/api/v1/agendamentos/a1/status',
      corpo: { status: 'CANCELADO', motivo: 'Paciente viajou' },
    });
  });

  it('quem só lê a agenda não vê ações', () => {
    logarComo(['AGENDA_LER'], ['ENFERMAGEM']);
    restaurar = api([], () => undefined);
    renderizar(<DetalheAgendamento agendamento={AGENDAMENTO} aoEditar={() => {}} aoMudar={() => {}} />);
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
    expect(screen.queryByRole('link')).not.toBeInTheDocument();
  });

  it('página pede a semana visível e mostra os agendamentos', async () => {
    const chamadas: Chamada[] = [];
    const hoje = new Date();
    hoje.setHours(10, 0, 0, 0);
    if (hoje.getDay() === 0) hoje.setDate(hoje.getDate() + 1);
    const evento = {
      ...AGENDAMENTO,
      inicio: hoje.toISOString(),
      fim: new Date(hoje.getTime() + 30 * 60_000).toISOString(),
    };
    restaurar = api(chamadas, (c) =>
      c.url === '/api/v1/agendamentos' && c.metodo === 'get' ? { status: 200, data: [evento] } : undefined,
    );
    renderizar(<PaginaAgenda />);
    expect(await screen.findByText(/Maria das Dores · Consulta/)).toBeInTheDocument();
    const lista = chamadas.find((c) => c.url === '/api/v1/agendamentos');
    expect(lista?.params?.inicio).toMatch(/^\d{4}-\d{2}-\d{2}T/);
    expect(lista?.params?.fim).toMatch(/^\d{4}-\d{2}-\d{2}T/);
    expect(screen.getByRole('button', { name: 'Novo agendamento' })).toBeInTheDocument();
  });

  it('página sem permissão de edição não oferece novo agendamento', async () => {
    logarComo(['AGENDA_LER'], ['ENFERMAGEM']);
    restaurar = api([], (c) => (c.url === '/api/v1/agendamentos' ? { status: 200, data: [] } : undefined));
    renderizar(<PaginaAgenda />);
    expect(await screen.findByRole('heading', { name: 'Agenda' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Novo agendamento' })).not.toBeInTheDocument();
  });
});
