import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { FinanceiroDoPaciente } from './FinanceiroDoPaciente';
import { PaginaFinanceiro } from './PaginaFinanceiro';

type Chamada = { metodo?: string; url?: string; corpo?: Record<string, unknown> };

const ORCAMENTO = {
  id: 'o1',
  pacienteId: 'p1',
  pacienteNome: 'Paciente Fictícia',
  status: 'RASCUNHO',
  validade: '2035-12-31',
  desconto: 10,
  subtotal: 400,
  total: 390,
  itens: [
    {
      id: 'i1',
      procedimentoId: 'pr1',
      procedimentoNome: 'Peeling',
      quantidade: 2,
      precoUnitario: 200,
      subtotal: 400,
    },
  ],
};
const COBRANCA = {
  id: 'c1',
  pacienteId: 'p1',
  pacienteNome: 'Paciente Fictícia',
  descricao: 'Sessão de peeling',
  forma: 'PIX',
  valor: 400,
  status: 'PENDENTE',
  vencimento: '2035-12-31',
  idExterno: 'pay_x',
  linkPagamento: 'https://pagamento.exemplo.invalid/falso/pay_x',
};
const PACIENTES = [{ id: 'p1', nome: 'Paciente Fictícia' }];
const PROCEDIMENTOS = [{ id: 'pr1', nome: 'Peeling', preco: 200, ativo: true }];

function api(respostas: Record<string, unknown>, chamadas: Chamada[] = []) {
  return simularApi((c) => {
    if (c.method !== 'get') {
      chamadas.push({
        metodo: c.method,
        url: c.url,
        corpo: c.data ? JSON.parse(String(c.data)) : undefined,
      });
      return { status: 200, data: ORCAMENTO };
    }
    return { status: 200, data: respostas[(c.url ?? '').split('?')[0] ?? ''] ?? [] };
  });
}

describe('financeiro', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('mostra só as abas permitidas ao perfil', async () => {
    logarComo(['ORCAMENTO_LER'], ['DERMATOLOGISTA']);
    restaurar = api({ '/api/v1/orcamentos': [ORCAMENTO] });
    renderizar(<PaginaFinanceiro />);
    expect(await screen.findByText('Paciente Fictícia')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Orçamentos' })).toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Cobranças' })).not.toBeInTheDocument();
    expect(screen.queryByRole('tab', { name: 'Relatórios' })).not.toBeInTheDocument();
    // Quem só lê não vê botões de escrita.
    expect(screen.queryByRole('button', { name: 'Novo orçamento' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Enviar orçamento/ })).not.toBeInTheDocument();
  });

  it('cria um orçamento validando os campos e envia o rascunho', async () => {
    logarComo(['ORCAMENTO_LER', 'ORCAMENTO_EDITAR'], ['RECEPCAO']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/orcamentos': [ORCAMENTO],
        '/api/v1/financeiro/pacientes': PACIENTES,
        '/api/v1/procedimentos': PROCEDIMENTOS,
      },
      chamadas,
    );
    renderizar(<PaginaFinanceiro />);
    expect(await screen.findByText('Rascunho')).toBeInTheDocument();

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Novo orçamento' }));
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    expect(await screen.findByText('Escolha o paciente')).toBeInTheDocument();
    expect(screen.getByText('Informe a validade')).toBeInTheDocument();
    expect(screen.getByText('Escolha o procedimento')).toBeInTheDocument();

    await u.selectOptions(await screen.findByLabelText('Paciente'), 'p1');
    await u.type(screen.getByLabelText('Validade'), '2035-12-31');
    await u.selectOptions(screen.getByLabelText('Procedimento'), 'pr1');
    await u.clear(screen.getByLabelText('Qtd.'));
    await u.type(screen.getByLabelText('Qtd.'), '2');
    expect(screen.getByText('R$ 400,00', { selector: 'strong' })).toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: 'Salvar' }));
    await waitFor(() => expect(chamadas.find((c) => c.metodo === 'post')).toBeDefined());
    const post = chamadas.find((c) => c.metodo === 'post');
    expect(post?.url).toBe('/api/v1/orcamentos');
    expect(post?.corpo).toMatchObject({
      pacienteId: 'p1',
      validade: '2035-12-31',
      itens: [{ procedimentoId: 'pr1', quantidade: 2 }],
    });

    await u.click(await screen.findByRole('button', { name: /Enviar orçamento/ }));
    await waitFor(() => expect(chamadas.some((c) => c.url?.endsWith('/o1/envio'))).toBe(true));
  });

  it('exclui o rascunho depois de confirmar', async () => {
    logarComo(['ORCAMENTO_LER', 'ORCAMENTO_EDITAR'], ['RECEPCAO']);
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/orcamentos': [ORCAMENTO] }, chamadas);
    renderizar(<PaginaFinanceiro />);
    const u = userEvent.setup();
    await u.click(await screen.findByRole('button', { name: /Excluir orçamento/ }));
    await u.click(await screen.findByRole('button', { name: 'Excluir rascunho' }));
    await waitFor(() => expect(chamadas.some((c) => c.metodo === 'delete')).toBe(true));
  });

  it('aprova o orçamento enviado gerando pacotes e permite recusar', async () => {
    logarComo(['ORCAMENTO_LER', 'FINANCEIRO_EDITAR'], ['FINANCEIRO']);
    const chamadas: Chamada[] = [];
    restaurar = api({ '/api/v1/orcamentos': [{ ...ORCAMENTO, status: 'ENVIADO' }] }, chamadas);
    renderizar(<PaginaFinanceiro />);
    const u = userEvent.setup();
    expect(await screen.findByText('Enviado')).toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: /Aprovar orçamento/ }));
    await u.click(screen.getByLabelText('Gerar um pacote de sessões para cada item'));
    await u.click(screen.getByRole('button', { name: 'Confirmar aprovação' }));
    await waitFor(() =>
      expect(chamadas.find((c) => c.url?.endsWith('/aprovacao'))?.corpo).toEqual({ gerarPacotes: true }),
    );
    await u.click(screen.getByRole('button', { name: /Recusar orçamento/ }));
    await waitFor(() => expect(chamadas.some((c) => c.url?.endsWith('/recusa'))).toBe(true));
  });

  it('abre os detalhes do orçamento e o formulário de cobrança do aprovado', async () => {
    logarComo(['ORCAMENTO_LER', 'COBRANCA_CRIAR'], ['RECEPCAO']);
    restaurar = api({
      '/api/v1/orcamentos': [{ ...ORCAMENTO, status: 'APROVADO' }],
      '/api/v1/financeiro/pacientes': PACIENTES,
      '/api/v1/financeiro/profissionais': [{ id: 'u2', nome: 'Dra. Fictícia' }],
      '/api/v1/procedimentos': PROCEDIMENTOS,
    });
    renderizar(<PaginaFinanceiro />);
    const u = userEvent.setup();
    await u.click(await screen.findByRole('button', { name: /Detalhes do orçamento/ }));
    expect(await screen.findByText('Não gerado')).toBeInTheDocument();
    await u.keyboard('{Escape}');
    await u.click(screen.getByRole('button', { name: /Gerar cobrança do orçamento/ }));
    expect(await screen.findByLabelText('Valor (R$)')).toHaveValue('390');
    await u.click(screen.getByRole('button', { name: 'Criar cobrança' }));
    expect(await screen.findByText('Informe o vencimento')).toBeInTheDocument();
  });

  it('lista cobranças, simula o pagamento e cancela', async () => {
    logarComo(['COBRANCA_LER', 'COBRANCA_CRIAR', 'FINANCEIRO_EDITAR'], ['FINANCEIRO']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/cobrancas': [COBRANCA, { ...COBRANCA, id: 'c2', descricao: 'Já paga', status: 'PAGO' }],
        '/api/v1/sistema/info': { nome: 'DermaCRM', versao: 'dev', demonstracao: true },
      },
      chamadas,
    );
    renderizar(<PaginaFinanceiro />);
    const u = userEvent.setup();
    expect(await screen.findByText('Sessão de peeling')).toBeInTheDocument();
    expect(screen.getByText('Pago')).toBeInTheDocument();
    expect(await screen.findAllByRole('button', { name: /Simular pagamento/ })).toHaveLength(1);
    await u.click(screen.getByRole('button', { name: /Simular pagamento/ }));
    await waitFor(() => expect(chamadas.some((c) => c.url?.endsWith('/c1/simulacao-pagamento'))).toBe(true));
    await u.click(screen.getByRole('button', { name: /Cancelar cobrança/ }));
    await waitFor(() => expect(chamadas.some((c) => c.url?.endsWith('/c1/cancelamento'))).toBe(true));
  });

  it('esconde a simulação quando a API não está em demonstração', async () => {
    logarComo(['COBRANCA_LER', 'FINANCEIRO_EDITAR'], ['FINANCEIRO']);
    restaurar = api({
      '/api/v1/cobrancas': [COBRANCA],
      '/api/v1/sistema/info': { nome: 'DermaCRM', versao: '1', demonstracao: false },
    });
    renderizar(<PaginaFinanceiro />);
    expect(await screen.findByText('Sessão de peeling')).toBeInTheDocument();
    expect(await screen.findByRole('button', { name: /Cancelar cobrança/ })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Simular pagamento/ })).not.toBeInTheDocument();
  });

  it('cria uma cobrança pela tela', async () => {
    logarComo(['COBRANCA_LER', 'COBRANCA_CRIAR'], ['RECEPCAO']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/cobrancas': [COBRANCA],
        '/api/v1/financeiro/pacientes': PACIENTES,
        '/api/v1/financeiro/profissionais': [],
        '/api/v1/procedimentos': PROCEDIMENTOS,
      },
      chamadas,
    );
    renderizar(<PaginaFinanceiro />);
    const u = userEvent.setup();
    expect(await screen.findByText('Sessão de peeling')).toBeInTheDocument();
    // Recepção cria, mas não simula nem cancela.
    expect(screen.queryByRole('button', { name: /Simular pagamento/ })).not.toBeInTheDocument();
    await u.click(screen.getByRole('button', { name: 'Nova cobrança' }));
    await u.selectOptions(await screen.findByLabelText('Paciente'), 'p1');
    await u.type(screen.getByLabelText('Descrição'), 'Entrada');
    await u.type(screen.getByLabelText('Valor (R$)'), '150,50');
    await u.type(screen.getByLabelText('Vencimento'), '2035-12-31');
    await u.click(screen.getByRole('button', { name: 'Criar cobrança' }));
    await waitFor(() => expect(chamadas.find((c) => c.url === '/api/v1/cobrancas')).toBeDefined());
    expect(chamadas.find((c) => c.url === '/api/v1/cobrancas')?.corpo).toMatchObject({
      pacienteId: 'p1',
      valor: 150.5,
      forma: 'PIX',
    });
  });

  it('mostra os relatórios e salva o percentual de repasse', async () => {
    logarComo(['FINANCEIRO_LER', 'FINANCEIRO_EDITAR'], ['FINANCEIRO']);
    const chamadas: Chamada[] = [];
    restaurar = api(
      {
        '/api/v1/relatorios/faturamento': {
          total: 500,
          quantidade: 1,
          dias: [{ data: '2035-01-02', quantidade: 1, total: 500 }],
        },
        '/api/v1/relatorios/repasse': [
          { profissionalId: 'u2', nome: 'Dra. Fictícia', percentual: 40, faturado: 500, repasse: 200 },
        ],
        '/api/v1/relatorios/receita-por-procedimento': [
          { procedimentoId: 'pr1', nome: 'Peeling', total: 500 },
        ],
      },
      chamadas,
    );
    renderizar(<PaginaFinanceiro />);
    const u = userEvent.setup();
    expect(await screen.findByText('02/01/2035')).toBeInTheDocument();
    expect(await screen.findByText('Dra. Fictícia')).toBeInTheDocument();
    expect(await screen.findByText('Peeling')).toBeInTheDocument();
    const campo = screen.getByLabelText('Percentual de Dra. Fictícia (%)');
    await u.clear(campo);
    await u.type(campo, '150');
    expect(screen.getByText('De 0 a 100')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Salvar percentual/ })).toBeDisabled();
    await u.clear(campo);
    await u.type(campo, '50');
    await u.click(screen.getByRole('button', { name: /Salvar percentual/ }));
    await waitFor(() =>
      expect(chamadas.find((c) => c.url?.endsWith('/percentual-repasse'))?.corpo).toEqual({ percentual: 50 }),
    );
    // Período invertido avisa em texto.
    await u.clear(screen.getByLabelText('Até'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Informe um período');
  });

  it('o repasse é só leitura para quem não edita', async () => {
    logarComo(['FINANCEIRO_LER'], ['ADMINISTRADOR']);
    restaurar = api({
      '/api/v1/relatorios/repasse': [
        { profissionalId: 'u2', nome: 'Dra. Fictícia', percentual: 40, faturado: 0, repasse: 0 },
      ],
    });
    renderizar(<PaginaFinanceiro />);
    expect(await screen.findByText('40%')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Salvar percentual/ })).not.toBeInTheDocument();
  });

  it('a aba do paciente lista orçamentos e cobranças dele', async () => {
    logarComo(['ORCAMENTO_LER', 'COBRANCA_LER'], ['RECEPCAO']);
    restaurar = api({ '/api/v1/orcamentos': [ORCAMENTO], '/api/v1/cobrancas': [COBRANCA] });
    renderizar(<FinanceiroDoPaciente pacienteId="p1" />);
    expect(await screen.findByText('Peeling')).toBeInTheDocument();
    expect(await screen.findByText('Sessão de peeling')).toBeInTheDocument();
    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Detalhes' }));
    const dialogo = await screen.findByRole('dialog');
    expect(within(dialogo).getByText('Desconto')).toBeInTheDocument();
  });

  it('mostra o erro da API ao carregar', async () => {
    logarComo(['ORCAMENTO_LER'], ['DERMATOLOGISTA']);
    restaurar = simularApi(() => ({ status: 500, data: {} }));
    renderizar(<PaginaFinanceiro />);
    expect(await screen.findByText('Não foi possível carregar')).toBeInTheDocument();
  });
});
