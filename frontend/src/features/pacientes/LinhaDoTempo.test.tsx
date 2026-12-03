import { screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { LinhaDoTempo } from './LinhaDoTempo';

const HISTORICO = [
  {
    agendamentoId: 'a3',
    tipo: 'CONSULTA',
    status: 'CANCELADO',
    inicio: '2032-06-03T13:00:00Z',
    motivoCancelamento: 'Viagem',
  },
  { agendamentoId: 'a2', tipo: 'RETORNO', status: 'FALTOU', inicio: '2032-06-02T13:00:00Z' },
  { agendamentoId: 'a1', tipo: 'CONSULTA', status: 'REALIZADO', inicio: '2032-06-01T13:00:00Z' },
];
const PRONTUARIO = {
  evolucoes: [
    { id: 'e1', status: 'ASSINADA', assinadaEm: '2032-06-01T14:00:00Z', hipoteseDescricao: 'Acne vulgar' },
    { id: 'e2', status: 'RASCUNHO', criadoEm: '2032-06-03T14:00:00Z' },
  ],
};

describe('linha do tempo do paciente', () => {
  let restaurar = () => {};
  afterEach(() => restaurar());

  it('recepção vê os atendimentos do mais recente ao mais antigo e nenhuma evolução', async () => {
    logarComo(['AGENDA_LER', 'PACIENTE_LER'], ['RECEPCAO']);
    const urls: string[] = [];
    restaurar = simularApi((c) => {
      urls.push(c.url ?? '');
      return { status: 200, data: HISTORICO };
    });
    renderizar(<LinhaDoTempo pacienteId="p1" />);
    const itens = await screen.findAllByRole('listitem');
    expect(itens.map((i) => i.textContent)).toEqual([
      expect.stringContaining('Consulta · Cancelado'),
      expect.stringContaining('Retorno · Faltou'),
      expect.stringContaining('Consulta · Realizado'),
    ]);
    expect(screen.getByText(/Motivo: Viagem/)).toBeInTheDocument();
    expect(urls.some((u) => u.includes('/prontuario'))).toBe(false);
  });

  it('quem lê prontuário vê também as evoluções assinadas, e só elas', async () => {
    logarComo(['AGENDA_LER', 'PRONTUARIO_LER'], ['DERMATOLOGISTA']);
    restaurar = simularApi((c) => ({
      status: 200,
      data: c.url?.includes('/prontuario') ? PRONTUARIO : HISTORICO,
    }));
    renderizar(<LinhaDoTempo pacienteId="p1" />);
    expect(await screen.findByText('Evolução assinada')).toBeInTheDocument();
    expect(screen.getAllByRole('listitem')).toHaveLength(4);
    expect(screen.getByText(/Acne vulgar/)).toBeInTheDocument();
  });

  it('mostra o estado vazio', async () => {
    logarComo(['AGENDA_LER'], ['RECEPCAO']);
    restaurar = simularApi(() => ({ status: 200, data: [] }));
    renderizar(<LinhaDoTempo pacienteId="p1" />);
    expect(await screen.findByText('Nenhum atendimento registrado ainda.')).toBeInTheDocument();
  });

  it('mostra o erro com a opção de tentar de novo', async () => {
    logarComo(['AGENDA_LER'], ['RECEPCAO']);
    restaurar = simularApi(() => ({ status: 500, data: { detail: 'Falha' } }));
    renderizar(<LinhaDoTempo pacienteId="p1" />);
    expect(await screen.findByRole('alert')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Tentar de novo' })).toBeInTheDocument();
  });
});
