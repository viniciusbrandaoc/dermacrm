import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { InternalAxiosRequestConfig } from 'axios';
import { Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import type { EvolucaoDto, ProntuarioDto } from '@/api/gerado/types.gen';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PaginaProntuario } from './PaginaProntuario';
import { formatarData, regiaoSugerida } from './prontuario';

const RASCUNHO: EvolucaoDto = {
  id: 'e1',
  profissionalNome: 'Dra. Helena Duarte',
  queixa: 'Pinta que cresceu',
  hipoteseCid: 'D22.5',
  hipoteseDescricao: 'Nevo melanocítico do tronco',
  status: 'RASCUNHO',
  criadoEm: '2026-11-20T13:00:00Z',
  minha: true,
  versao: 0,
};

const ASSINADA_DE_OUTRA: EvolucaoDto = {
  ...RASCUNHO,
  id: 'e2',
  profissionalNome: 'Dr. Rafael Moura',
  status: 'ASSINADA',
  assinadaEm: '2026-10-01T13:00:00Z',
  minha: false,
};

const PRONTUARIO: ProntuarioDto = {
  paciente: {
    id: 'p1',
    nome: 'Maria das Dores',
    idade: 41,
    sexo: 'FEMININO',
    fototipo: 'III',
    alergias: 'Dipirona',
  },
  limitado: false,
  anamnese: { exposicaoSolar: 'Alta', usaFotoprotetor: false },
  versaoAnamnese: 2,
  evolucoes: [RASCUNHO, ASSINADA_DE_OUTRA],
  lesoes: [
    {
      id: 'l1',
      vista: 'COSTAS',
      x: 40,
      y: 30,
      regiao: 'Dorso',
      situacao: 'EM_ACOMPANHAMENTO',
      quantidadeDeFotos: 2,
      versao: 0,
    },
  ],
};

const FOTOS = [
  {
    id: 'f1',
    lesaoId: 'l1',
    tipo: 'CLINICA',
    tiradaEm: '2026-05-10',
    url: 'http://s3/f1',
    urlMiniatura: 'http://s3/f1m',
  },
  {
    id: 'f2',
    lesaoId: 'l1',
    tipo: 'CLINICA',
    tiradaEm: '2026-11-10',
    url: 'http://s3/f2',
    urlMiniatura: 'http://s3/f2m',
  },
];

type Chamada = { metodo?: string; url: string; corpo?: unknown; params: Record<string, string> };

function api(chamadas: Chamada[], prontuario: ProntuarioDto = PRONTUARIO) {
  return simularApi((c: InternalAxiosRequestConfig) => {
    const [url = '', busca = ''] = (c.url ?? '').split('?');
    const corpo = typeof c.data === 'string' ? JSON.parse(c.data) : c.data;
    chamadas.push({ metodo: c.method, url, corpo, params: Object.fromEntries(new URLSearchParams(busca)) });
    if (c.method === 'get' && url === '/api/v1/pacientes/p1/prontuario')
      return { status: 200, data: prontuario };
    if (c.method === 'get' && url === '/api/v1/lesoes/l1/fotos') return { status: 200, data: FOTOS };
    if (c.method === 'post' && url === '/api/v1/pacientes/p1/evolucoes')
      return { status: 201, data: RASCUNHO };
    if (c.method === 'post' && url.startsWith('/api/v1/evolucoes/')) return { status: 200, data: RASCUNHO };
    if (c.method === 'post' && url === '/api/v1/lesoes/l1/fotos') return { status: 201, data: FOTOS[1] };
    if (c.method === 'put' && url === '/api/v1/pacientes/p1/anamnese') {
      return { status: 200, data: { campos: corpo.campos, versao: 3 } };
    }
    return { status: 404, data: { detail: 'Não encontrado' } };
  });
}

function tela() {
  return renderizar(
    <Routes>
      <Route path="/pacientes/:id/prontuario" element={<PaginaProntuario />} />
    </Routes>,
    { rota: '/pacientes/p1/prontuario' },
  );
}

describe('prontuário', () => {
  let restaurar = () => {};
  beforeEach(() => logarComo(['PRONTUARIO_LER', 'PRONTUARIO_EDITAR', 'PACIENTE_LER'], ['DERMATOLOGISTA']));
  afterEach(() => restaurar());

  it('sugere a região pelo ponto clicado e formata data sem fuso', () => {
    expect(regiaoSugerida('FRENTE', 50, 5)).toBe('Face');
    expect(regiaoSugerida('COSTAS', 50, 25)).toBe('Dorso');
    expect(regiaoSugerida('FRENTE', 20, 25)).toBe('Braço direito');
    expect(regiaoSugerida('COSTAS', 20, 25)).toBe('Braço esquerdo');
    expect(regiaoSugerida('FRENTE', 40, 65)).toBe('Coxa direita');
    expect(formatarData('2026-03-01')).toBe('01/03/2026');
  });

  it('mostra cabeçalho com alergia, mapa, fotos e compara duas datas', async () => {
    restaurar = api([]);
    tela();
    expect(await screen.findByRole('heading', { level: 1, name: 'Maria das Dores' })).toBeInTheDocument();
    expect(screen.getByText('Dipirona')).toBeInTheDocument();
    expect(screen.getByText('Fototipo III')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Lesão 1: Dorso' })).toBeInTheDocument();
    expect(await screen.findByAltText('Foto clínica de 10/05/2026')).toHaveAttribute('src', 'http://s3/f1m');
    const u = userEvent.setup();
    await u.click(screen.getByLabelText(/10\/05\/2026/));
    await u.click(screen.getByLabelText(/10\/11\/2026/));
    const comparacao = screen.getByRole('figure', { name: 'Comparação de fotos' });
    expect(within(comparacao).getByAltText('Antes: foto de 10/05/2026')).toHaveAttribute(
      'src',
      'http://s3/f1',
    );
    expect(within(comparacao).getByAltText('Depois: foto de 10/11/2026')).toHaveAttribute(
      'src',
      'http://s3/f2',
    );
  });

  it('leitura limitada não mostra evoluções nem anamnese nem edição', async () => {
    logarComo(['PRONTUARIO_LER_LIMITADO', 'PROCEDIMENTO_REGISTRAR'], ['ENFERMAGEM']);
    restaurar = api([], { ...PRONTUARIO, limitado: true, anamnese: undefined, evolucoes: undefined });
    tela();
    expect(await screen.findByText(/Leitura limitada/)).toBeInTheDocument();
    expect(screen.getAllByRole('tab').map((t) => t.textContent)).toEqual(['Mapa e fotos (1)', 'Documentos']);
    expect(screen.queryByRole('tab', { name: /Evoluções/ })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Editar lesão' })).not.toBeInTheDocument();
    expect(await screen.findByRole('form', { name: 'Enviar foto' })).toBeInTheDocument();
  });

  it('nova evolução valida o CID, completa a descrição e grava em maiúsculas', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas);
    tela();
    const u = userEvent.setup();
    await u.click(await screen.findByRole('tab', { name: /Evoluções/ }));
    await u.click(screen.getByRole('button', { name: 'Nova evolução' }));
    const cid = screen.getByLabelText('CID 10');
    await u.type(cid, 'melasma');
    await u.click(screen.getByRole('button', { name: 'Salvar rascunho' }));
    expect(screen.getByText(/formato do CID 10/)).toBeInTheDocument();
    expect(chamadas.some((c) => c.metodo === 'post')).toBe(false);
    await u.clear(cid);
    await u.type(cid, 'l70.0');
    await u.type(screen.getByLabelText('Queixa e história'), 'Acne inflamatória');
    await u.click(screen.getByRole('button', { name: 'Salvar rascunho' }));
    await waitFor(() => expect(chamadas.some((c) => c.metodo === 'post')).toBe(true));
    expect(chamadas.find((c) => c.metodo === 'post')).toMatchObject({
      url: '/api/v1/pacientes/p1/evolucoes',
      corpo: { hipoteseCid: 'L70.0', queixa: 'Acne inflamatória' },
    });
  });

  it('o autor assina o rascunho; evolução de outro profissional não tem ações', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas);
    tela();
    const u = userEvent.setup();
    await u.click(await screen.findByRole('tab', { name: /Evoluções/ }));
    expect(screen.getAllByRole('button', { name: 'Assinar' })).toHaveLength(1);
    expect(screen.getAllByRole('button', { name: 'Invalidar' })).toHaveLength(1);
    await u.click(screen.getByRole('button', { name: 'Assinar' }));
    await waitFor(() => expect(chamadas.some((c) => c.url === '/api/v1/evolucoes/e1/assinatura')).toBe(true));
  });

  it('invalidar exige motivo e envia o texto', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas);
    tela();
    const u = userEvent.setup();
    await u.click(await screen.findByRole('tab', { name: /Evoluções/ }));
    await u.click(screen.getByRole('button', { name: 'Invalidar' }));
    expect(screen.getByRole('button', { name: 'Confirmar invalidação' })).toBeDisabled();
    await u.type(screen.getByLabelText('Motivo da invalidação'), 'Paciente errado');
    await u.click(screen.getByRole('button', { name: 'Confirmar invalidação' }));
    await waitFor(() =>
      expect(chamadas.find((c) => c.url === '/api/v1/evolucoes/e1/invalidacao')?.corpo).toEqual({
        motivo: 'Paciente errado',
      }),
    );
  });

  it('envio de foto recusa o que não é JPEG ou PNG e manda o tipo', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas);
    tela();
    const u = userEvent.setup({ applyAccept: false });
    const arquivo = await screen.findByLabelText(/Arquivo/);
    await u.upload(arquivo, new File(['%PDF'], 'laudo.pdf', { type: 'application/pdf' }));
    await u.click(screen.getByRole('button', { name: 'Enviar foto' }));
    expect(within(screen.getByRole('form', { name: 'Enviar foto' })).getByRole('alert')).toHaveTextContent(
      'JPEG ou PNG',
    );
    await u.upload(arquivo, new File([new Uint8Array([0xff, 0xd8])], 'foto.jpg', { type: 'image/jpeg' }));
    await u.selectOptions(screen.getByLabelText('Tipo'), 'DERMATOSCOPICA');
    await u.click(screen.getByRole('button', { name: 'Enviar foto' }));
    await waitFor(() => expect(chamadas.some((c) => c.metodo === 'post')).toBe(true));
    const envio = chamadas.find((c) => c.metodo === 'post');
    expect(envio?.url).toBe('/api/v1/lesoes/l1/fotos');
    expect(envio?.params.tipo).toBe('DERMATOSCOPICA');
    expect(envio?.corpo).toBeInstanceOf(FormData);
  });

  it('anamnese salva com a versão que foi lida', async () => {
    const chamadas: Chamada[] = [];
    restaurar = api(chamadas);
    tela();
    const u = userEvent.setup();
    await u.click(await screen.findByRole('tab', { name: 'Anamnese' }));
    expect(screen.getByRole('button', { name: 'Salvar anamnese' })).toBeDisabled();
    await u.click(screen.getByLabelText('Histórico familiar de câncer de pele'));
    await u.click(screen.getByRole('button', { name: 'Salvar anamnese' }));
    await waitFor(() => expect(chamadas.some((c) => c.metodo === 'put')).toBe(true));
    expect(chamadas.find((c) => c.metodo === 'put')?.corpo).toMatchObject({
      versao: 2,
      campos: { exposicaoSolar: 'Alta', historicoFamiliarCancerPele: true },
    });
  });

  it('mostra o erro da API quando o prontuário não abre', async () => {
    restaurar = simularApi(() => ({ status: 403, data: { detail: 'Acesso negado' } }));
    tela();
    expect(await screen.findByText('Acesso negado')).toBeInTheDocument();
  });
});
