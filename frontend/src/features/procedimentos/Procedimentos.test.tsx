import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PacotesDoPaciente } from './PacotesDoPaciente';
import { PaginaProcedimentos } from './PaginaProcedimentos';
import { TermosDoPaciente } from './TermosDoPaciente';

type Chamada = { metodo?: string; url?: string; corpo?: Record<string, unknown> };

const PROCEDIMENTO = {
  id: 'pr1',
  nome: 'Peeling',
  categoria: 'ESTETICO',
  duracaoMinutos: 40,
  preco: 400,
  intervaloRetornoDias: 30,
  ativo: true,
};
const PRODUTO = {
  id: 'po1',
  nome: 'Ácido glicólico',
  fabricante: 'Vitaderm',
  unidadeMedida: 'mL',
  ativo: true,
};
const MODELO = {
  id: 'm1',
  titulo: 'Termo de peeling',
  conteudo: 'Texto do termo.',
  versaoTexto: 2,
  ativo: true,
};
const PACOTE = {
  id: 'pc1',
  procedimentoId: 'pr1',
  procedimentoNome: 'Peeling',
  quantidade: 6,
  saldo: 4,
  valorTotal: 1800,
  validade: '2035-12-31',
  status: 'ATIVO',
};

/** Responde a lista pela URL e registra as escritas. */
function api(respostas: Record<string, unknown>, chamadas: Chamada[] = []) {
  return simularApi((c) => {
    if (c.method !== 'get') {
      chamadas.push({
        metodo: c.method,
        url: c.url,
        corpo: c.data ? JSON.parse(String(c.data)) : undefined,
      });
      return { status: 200, data: { ...PROCEDIMENTO, ativo: false } };
    }
    return { status: 200, data: respostas[(c.url ?? '').split('?')[0] ?? ''] ?? [] };
  });
}

describe('procedimentos, produtos e modelos de termo', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('lista o catálogo, cria e desativa um procedimento', async () => {
    logarComo(['CATALOGO_LER', 'CATALOGO_EDITAR'], ['DERMATOLOGISTA']);
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/procedimentos': [PROCEDIMENTO] }, chamadas);
    renderizar(<PaginaProcedimentos />);
    expect(await screen.findByText('Peeling')).toBeInTheDocument();
    expect(screen.getByText('30 dias')).toBeInTheDocument();

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Novo procedimento' }));
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('Informe o nome')).toBeInTheDocument();
    expect(screen.getByText('Informe o preço')).toBeInTheDocument();
    await u.type(screen.getByLabelText('Nome'), 'Laser');
    await u.type(screen.getByLabelText('Preço (R$)'), '900,50');
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]).toMatchObject({
      metodo: 'post',
      url: '/api/v1/procedimentos',
      corpo: { nome: 'Laser', preco: 900.5, duracaoMinutos: 30, categoria: 'ESTETICO', ativo: true },
    });

    await u.click(screen.getByRole('button', { name: 'Desativar Peeling' }));
    await waitFor(() => expect(chamadas).toHaveLength(2));
    expect(chamadas[1]).toMatchObject({
      metodo: 'put',
      url: '/api/v1/procedimentos/pr1',
      corpo: { ativo: false },
    });
  });

  it('sem permissão de editar esconde os botões e mostra o vazio', async () => {
    logarComo(['CATALOGO_LER'], ['ENFERMAGEM']);
    restaurar = api({ '/api/v1/procedimentos': [PROCEDIMENTO] });
    renderizar(<PaginaProcedimentos />);
    expect(await screen.findByText('Peeling')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Novo procedimento' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Desativar/ })).not.toBeInTheDocument();
  });

  it('mostra o erro de carga com a ação de tentar de novo', async () => {
    logarComo(['CATALOGO_LER'], ['ENFERMAGEM']);
    restaurar = simularApi(() => ({ status: 500 }));
    renderizar(<PaginaProcedimentos />);
    expect(await screen.findByText('Não foi possível carregar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Tentar de novo' })).toBeInTheDocument();
  });

  it('gerencia produtos e modelos de termo nas abas', async () => {
    logarComo(['CATALOGO_LER', 'CATALOGO_EDITAR', 'TERMO_MODELO_EDITAR'], ['DERMATOLOGISTA']);
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/produtos': [PRODUTO], '/api/v1/modelos-termo': [MODELO] }, chamadas);
    renderizar(<PaginaProcedimentos />);
    const u = userEvent.setup();

    await u.click(screen.getByRole('tab', { name: 'Produtos' }));
    expect(await screen.findByText('Ácido glicólico')).toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: 'Novo produto' }));
    await u.type(screen.getByLabelText('Nome'), 'Toxina');
    await u.type(screen.getByLabelText('Unidade de medida (U, mL, mg...)'), 'U');
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]).toMatchObject({
      url: '/api/v1/produtos',
      corpo: { nome: 'Toxina', unidadeMedida: 'U' },
    });
    await u.click(screen.getByRole('button', { name: 'Desativar Ácido glicólico' }));
    await waitFor(() => expect(chamadas).toHaveLength(2));

    await u.click(screen.getByRole('tab', { name: 'Modelos de termo' }));
    expect(await screen.findByText('Termo de peeling')).toBeInTheDocument();
    expect(screen.getByText('v2')).toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: 'Editar Termo de peeling' }));
    await u.clear(screen.getByLabelText('Texto do termo'));
    await u.type(screen.getByLabelText('Texto do termo'), 'Novo texto');
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(chamadas).toHaveLength(3));
    expect(chamadas[2]).toMatchObject({
      metodo: 'put',
      url: '/api/v1/modelos-termo/m1',
      corpo: { titulo: 'Termo de peeling', conteudo: 'Novo texto' },
    });
    await u.click(screen.getByRole('button', { name: 'Desativar Termo de peeling' }));
    await waitFor(() => expect(chamadas).toHaveLength(4));
  });
});

describe('pacotes e termos do paciente', () => {
  let restaurar = () => {};
  afterEach(() => {
    restaurar();
    vi.restoreAllMocks();
  });

  it('mostra o saldo, vende e cancela um pacote, e registra produto aplicado', async () => {
    logarComo(['PACOTE_LER', 'PACOTE_VENDER', 'PROCEDIMENTO_REGISTRAR'], ['DERMATOLOGISTA']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/pacientes/p1/pacotes': [PACOTE, { ...PACOTE, id: 'pc2', status: 'CANCELADO' }],
        '/api/v1/procedimentos': [PROCEDIMENTO],
        '/api/v1/produtos': [PRODUTO],
        '/api/v1/pacientes/p1/produtos-aplicados': [
          { id: 'a1', produtoNome: 'Ácido glicólico', quantidade: 2, unidadeMedida: 'mL', lote: 'L9' },
        ],
      },
      chamadas,
    );
    renderizar(<PacotesDoPaciente pacienteId="p1" />);
    expect((await screen.findAllByText('4 de 6 sessões')).length).toBeGreaterThan(0);
    expect(screen.getByText('Cancelado')).toBeInTheDocument();
    expect(await screen.findByText('L9')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: /Cancelar pacote/ })).toHaveLength(1);

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: /Cancelar pacote de Peeling/ }));
    await u.click(screen.getByRole('button', { name: 'Confirmar cancelamento' }));
    expect(await screen.findByText('Informe o motivo')).toBeInTheDocument();
    await u.type(screen.getByLabelText('Motivo do cancelamento'), 'Desistência');
    await u.click(screen.getByRole('button', { name: 'Confirmar cancelamento' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]?.url).toBe('/api/v1/pacotes/pc1/cancelamento');
    expect(chamadas[0]?.corpo).toEqual({ motivo: 'Desistência' });

    await u.click(screen.getByRole('button', { name: 'Vender pacote' }));
    await u.click(screen.getByRole('button', { name: 'Vender' }));
    expect(await screen.findByText('Escolha o procedimento')).toBeInTheDocument();
    await u.selectOptions(screen.getByLabelText('Procedimento'), 'pr1');
    await u.type(screen.getByLabelText('Valor total (R$)'), '1800');
    await u.type(screen.getByLabelText('Validade'), '2035-12-31');
    await u.click(screen.getByRole('button', { name: 'Vender' }));
    await waitFor(() => expect(chamadas).toHaveLength(2));
    expect(chamadas[1]).toMatchObject({
      url: '/api/v1/pacientes/p1/pacotes',
      corpo: { procedimentoId: 'pr1', quantidade: 6, valorTotal: 1800, validade: '2035-12-31' },
    });

    await u.click(screen.getByRole('button', { name: 'Registrar aplicação' }));
    await u.click(screen.getByRole('button', { name: 'Registrar' }));
    expect(await screen.findByText('Escolha o produto')).toBeInTheDocument();
    await u.selectOptions(screen.getByLabelText('Produto'), 'po1');
    await u.type(screen.getByLabelText('Lote'), 'L10');
    await u.type(screen.getByLabelText('Validade do lote'), '2035-12-31');
    await u.type(screen.getByLabelText('Quantidade'), '1,5');
    await u.click(screen.getByRole('button', { name: 'Registrar' }));
    await waitFor(() => expect(chamadas).toHaveLength(3));
    expect(chamadas[2]).toMatchObject({
      url: '/api/v1/pacientes/p1/produtos-aplicados',
      corpo: { produtoId: 'po1', lote: 'L10', quantidade: 1.5 },
    });
  });

  it('recepção vê pacotes sem produtos aplicados e sem vender se não tiver a permissão', async () => {
    logarComo(['PACOTE_LER'], ['ENFERMAGEM']);
    restaurar = api({ '/api/v1/pacientes/p1/pacotes': [] });
    renderizar(<PacotesDoPaciente pacienteId="p1" />);
    expect(await screen.findByText('Este paciente não tem pacotes')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Vender pacote' })).not.toBeInTheDocument();
    expect(screen.queryByText('Produtos aplicados')).not.toBeInTheDocument();
  });

  it('recepção só colhe assinatura: não pede nem mostra os termos assinados', async () => {
    logarComo(['TERMO_ASSINAR'], ['RECEPCAO']);
    const urls: string[] = [];
    restaurar = simularApi((c) => {
      urls.push(c.url ?? '');
      return { status: 200, data: [] };
    });
    renderizar(<TermosDoPaciente pacienteId="p1" />);
    expect(await screen.findByRole('button', { name: 'Colher assinatura' })).toBeInTheDocument();
    expect(screen.getByText(/não aparecem para o seu perfil/)).toBeInTheDocument();
    expect(urls.some((u) => u.endsWith('/termos'))).toBe(false);
  });

  it('colhe a assinatura exigindo nome e aceite, e mostra o termo assinado', async () => {
    logarComo(['TERMO_ASSINAR', 'TERMO_LER'], ['DERMATOLOGISTA']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/pacientes/p1/termos': [
          {
            id: 't1',
            titulo: 'Termo de peeling',
            versaoTexto: 1,
            conteudo: 'Texto assinado.',
            nomeAssinante: 'Maria Souza',
            assinadoEm: '2032-05-01T12:00:00Z',
            ip: '10.0.0.1',
          },
        ],
        '/api/v1/modelos-termo': [MODELO],
      },
      chamadas,
    );
    renderizar(<TermosDoPaciente pacienteId="p1" />);
    expect(await screen.findByText('Maria Souza')).toBeInTheDocument();

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Ver Termo de peeling' }));
    expect(await screen.findByText('Texto assinado.')).toBeInTheDocument();
    await u.keyboard('{Escape}');

    await u.click(screen.getByRole('button', { name: 'Colher assinatura' }));
    await u.click(screen.getByRole('button', { name: 'Assinar' }));
    expect(await screen.findByText('Escolha o termo')).toBeInTheDocument();
    expect(chamadas).toHaveLength(0);
    await u.selectOptions(screen.getByLabelText('Termo'), 'm1');
    expect(screen.getByText('Texto do termo.')).toBeInTheDocument();
    await u.type(screen.getByLabelText(/Nome de quem assina/), 'Maria Souza');
    await u.click(screen.getByRole('button', { name: 'Assinar' }));
    expect(await screen.findByText('É preciso aceitar o termo')).toBeInTheDocument();
    await u.click(screen.getByRole('checkbox', { name: /Li e aceito/ }));
    await u.click(screen.getByRole('button', { name: 'Assinar' }));
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]).toMatchObject({
      url: '/api/v1/pacientes/p1/termos',
      corpo: { modeloId: 'm1', nomeAssinante: 'Maria Souza', aceite: true },
    });
  });
});
