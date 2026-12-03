import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { InternalAxiosRequestConfig } from 'axios';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { Documentos } from './Documentos';

const RECEITA = {
  id: 'r1',
  profissional: 'Dra. Helena Duarte',
  emitidaEm: '2026-11-20T13:00:00Z',
  itens: [{ medicamento: 'Protetor solar', posologia: 'De manhã', quantidade: '1 frasco', uso: 'TOPICO' }],
};
const LAUDO = {
  id: 'l1',
  titulo: 'Anatomopatológico',
  tamanhoBytes: 2048,
  enviadoPor: 'Dra. Helena Duarte',
  enviadoEm: '2026-11-20T13:00:00Z',
};

function api(chamadas: { metodo?: string; url: string; corpo?: unknown }[]) {
  return simularApi((c: InternalAxiosRequestConfig) => {
    const [url = ''] = (c.url ?? '').split('?');
    chamadas.push({
      metodo: c.method,
      url,
      corpo: typeof c.data === 'string' ? JSON.parse(c.data) : c.data,
    });
    if (c.method === 'get' && url === '/api/v1/pacientes/p1/receitas')
      return { status: 200, data: [RECEITA] };
    if (c.method === 'get' && url === '/api/v1/pacientes/p1/atestados') return { status: 200, data: [] };
    if (c.method === 'get' && url === '/api/v1/pacientes/p1/laudos') return { status: 200, data: [LAUDO] };
    if (c.method === 'post' && url === '/api/v1/pacientes/p1/receitas') return { status: 201, data: RECEITA };
    return { status: 404, data: { detail: 'Não encontrado' } };
  });
}

describe('documentos do prontuário', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('dermatologia vê as três listas, o estado vazio e emite receita', async () => {
    logarComo(['PRONTUARIO_LER', 'PRONTUARIO_EDITAR'], ['DERMATOLOGISTA']);
    const chamadas: { metodo?: string; url: string; corpo?: unknown }[] = [];
    restaurar = api(chamadas);
    renderizar(<Documentos pacienteId="p1" />);
    expect(await screen.findByText(/Protetor solar \(Uso tópico\)/)).toBeInTheDocument();
    expect(await screen.findByText('Nenhum atestado emitido')).toBeInTheDocument();
    expect(await screen.findByText('Anatomopatológico')).toBeInTheDocument();

    const u = userEvent.setup();
    await u.click(screen.getByRole('button', { name: 'Emitir receita' }));
    await u.click(screen.getByRole('button', { name: 'Emitir receita', description: '' }));
    expect(await screen.findByText('Informe o medicamento')).toBeInTheDocument();
    await u.type(screen.getByLabelText('Medicamento'), 'Hidratante');
    await u.type(screen.getByLabelText('Quantidade'), '1 pote');
    await u.type(screen.getByLabelText('Posologia'), 'Duas vezes ao dia');
    await u.click(screen.getByRole('button', { name: 'Emitir receita', description: '' }));
    await screen.findByText('Receita emitida').catch(() => undefined);
    const envio = chamadas.find((c) => c.metodo === 'post');
    expect(envio?.corpo).toMatchObject({
      itens: [{ medicamento: 'Hidratante', quantidade: '1 pote', uso: 'TOPICO' }],
    });
  });

  it('enfermagem só vê laudos e não tem botões de emissão', async () => {
    logarComo(['PRONTUARIO_LER_LIMITADO'], ['ENFERMAGEM']);
    const chamadas: { metodo?: string; url: string }[] = [];
    restaurar = api(chamadas);
    renderizar(<Documentos pacienteId="p1" />);
    expect(await screen.findByText('Anatomopatológico')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Emitir receita' })).not.toBeInTheDocument();
    expect(screen.queryByText('Receitas')).not.toBeInTheDocument();
    expect(chamadas.map((c) => c.url)).toEqual(['/api/v1/pacientes/p1/laudos']);
  });
});
