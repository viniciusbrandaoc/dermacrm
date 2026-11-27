import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { InternalAxiosRequestConfig } from 'axios';
import { Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { simularApi } from '@/test/apiFalsa';
import { logarComo } from '@/test/fabricas';
import { renderizar } from '@/test/utils';
import { PaginaPaciente } from './PaginaPaciente';
import { PaginaPacientes } from './PaginaPacientes';

const PACIENTE = {
  id: 'p1',
  nome: 'Maria das Dores',
  dataNascimento: '1985-03-20',
  idade: 41,
  sexo: 'FEMININO',
  cpf: '529.982.247-25',
  telefone: '(61) 98888-7766',
  email: 'maria@exemplo.local',
  alergias: 'Dipirona',
  fototipo: 'III',
  consentimentoLgpd: true,
  consentimentoLgpdEm: '2026-11-26T12:00:00Z',
  consentimentoImagem: false,
  ativo: true,
};

type Chamada = { metodo?: string; url?: string; corpo?: Record<string, unknown>; params?: unknown };

function telas(rota: string) {
  return renderizar(
    <Routes>
      <Route path="/pacientes" element={<PaginaPacientes />} />
      <Route path="/pacientes/:id" element={<PaginaPaciente />} />
    </Routes>,
    { rota },
  );
}

describe('pacientes', () => {
  let restaurar = () => {};
  beforeEach(() => logarComo(['PACIENTE_LER', 'PACIENTE_EDITAR'], ['RECEPCAO']));
  afterEach(() => restaurar());

  it('lista com CPF mascarado e busca pelo que foi digitado', async () => {
    const chamadas: Chamada[] = [];
    restaurar = simularApi((c: InternalAxiosRequestConfig) => {
      chamadas.push({ url: c.url, params: c.params });
      return {
        status: 200,
        data: {
          itens: [
            {
              id: 'p1',
              nome: 'Maria das Dores',
              idade: 41,
              cpfMascarado: '***.***.247-**',
              telefone: '(61) 98888-7766',
              ativo: true,
            },
          ],
          total: 1,
          pagina: 0,
          tamanho: 15,
        },
      };
    });
    telas('/pacientes');
    expect(await screen.findByRole('link', { name: 'Maria das Dores' })).toBeInTheDocument();
    expect(screen.getByText('***.***.247-**')).toBeInTheDocument();
    expect(screen.getByText('1 paciente · página 1 de 1')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('Buscar paciente'), 'maria');
    await waitFor(() =>
      expect(chamadas.some((c) => `${c.url ?? ''}${JSON.stringify(c.params ?? {})}`.includes('maria'))).toBe(
        true,
      ),
    );
  });

  it('busca sem resultado mostra estado vazio com atalho de cadastro', async () => {
    restaurar = simularApi(() => ({ status: 200, data: { itens: [], total: 0 } }));
    telas('/pacientes');
    expect(await screen.findByText('Nenhum paciente cadastrado')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Cadastrar paciente' })).toBeInTheDocument();
  });

  it('erro na lista mostra mensagem e permite tentar de novo', async () => {
    restaurar = simularApi(() => ({ status: 500 }));
    telas('/pacientes');
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível carregar');
  });

  it('quem só lê não vê o botão de novo paciente', async () => {
    logarComo(['PACIENTE_LER'], ['FINANCEIRO']);
    restaurar = simularApi(() => ({ status: 200, data: { itens: [], total: 0 } }));
    telas('/pacientes');
    expect(await screen.findByText('Nenhum paciente cadastrado')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /Novo paciente|Cadastrar paciente/ })).not.toBeInTheDocument();
  });

  it('cadastro valida, aplica máscaras, preenche pelo CEP e envia', async () => {
    const chamadas: Chamada[] = [];
    restaurar = simularApi((c) => {
      if (c.url?.includes('/cep/'))
        return {
          status: 200,
          data: {
            cep: '70390000',
            logradouro: 'SHCS Quadra 103',
            bairro: 'Asa Sul',
            cidade: 'Brasília',
            uf: 'DF',
          },
        };
      if (c.method === 'post') {
        chamadas.push({ metodo: 'post', corpo: JSON.parse(c.data as string) });
        return { status: 201, data: { ...PACIENTE, id: 'novo-id' } };
      }
      return { status: 200, data: PACIENTE };
    });
    telas('/pacientes/novo');
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar paciente' }));
    expect(await screen.findByText('Informe o nome completo')).toBeInTheDocument();
    expect(screen.getByText('Informe a data de nascimento')).toBeInTheDocument();
    expect(screen.getByText('Telefone com DDD')).toBeInTheDocument();

    await userEvent.type(screen.getByLabelText('Nome completo'), 'Maria das Dores');
    await userEvent.type(screen.getByLabelText('Data de nascimento'), '1985-03-20');
    await userEvent.type(screen.getByLabelText('CPF (opcional)'), '52998224724');
    await userEvent.type(screen.getByLabelText('Telefone (WhatsApp)'), '61988887766');
    expect(screen.getByLabelText('Telefone (WhatsApp)')).toHaveValue('(61) 98888-7766');
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar paciente' }));
    expect(await screen.findByText('CPF inválido')).toBeInTheDocument();
    await userEvent.clear(screen.getByLabelText('CPF (opcional)'));
    await userEvent.type(screen.getByLabelText('CPF (opcional)'), '52998224725');
    expect(screen.getByLabelText('CPF (opcional)')).toHaveValue('529.982.247-25');

    await userEvent.type(screen.getByLabelText('CEP'), '70390-000');
    await userEvent.click(screen.getByRole('button', { name: 'Buscar CEP' }));
    await waitFor(() => expect(screen.getByLabelText('Cidade')).toHaveValue('Brasília'));
    expect(screen.getByLabelText('Logradouro')).toHaveValue('SHCS Quadra 103');
    await userEvent.selectOptions(screen.getByLabelText('Fototipo de Fitzpatrick'), 'III');
    await userEvent.click(screen.getByLabelText(/autorizou o tratamento dos seus dados/));
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar paciente' }));

    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]?.corpo).toMatchObject({
      nome: 'Maria das Dores',
      cpf: '529.982.247-25',
      telefone: '(61) 98888-7766',
      cep: '70390000',
      cidade: 'Brasília',
      uf: 'DF',
      fototipo: 'III',
      consentimentoLgpd: true,
    });
    expect(chamadas[0]?.corpo).not.toHaveProperty('email');
  });

  it('CPF já usado aparece no próprio campo', async () => {
    restaurar = simularApi((c) =>
      c.method === 'post'
        ? { status: 409, data: { codigo: 'cpf-em-uso', detail: 'Já existe um paciente com este CPF.' } }
        : { status: 200, data: PACIENTE },
    );
    telas('/pacientes/novo');
    await userEvent.type(screen.getByLabelText('Nome completo'), 'Repetida');
    await userEvent.type(screen.getByLabelText('Data de nascimento'), '1990-01-01');
    await userEvent.type(screen.getByLabelText('CPF (opcional)'), '52998224725');
    await userEvent.type(screen.getByLabelText('Telefone (WhatsApp)'), '61977776655');
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar paciente' }));
    expect(await screen.findByText('Já existe um paciente com este CPF')).toBeInTheDocument();
  });

  it('mostra o cadastro e salva só o que mudou', async () => {
    const chamadas: Chamada[] = [];
    restaurar = simularApi((c) => {
      if (c.method === 'put') {
        chamadas.push({ url: c.url, corpo: JSON.parse(c.data as string) });
        return { status: 200, data: { ...PACIENTE, alergias: 'Dipirona, látex' } };
      }
      return { status: 200, data: PACIENTE };
    });
    telas('/pacientes/p1');
    expect(await screen.findByRole('heading', { level: 1, name: 'Maria das Dores' })).toBeInTheDocument();
    expect(screen.getByText('41 anos')).toBeInTheDocument();
    expect(screen.getByText(/Registrado em/)).toBeInTheDocument();
    const salvar = screen.getByRole('button', { name: 'Salvar alterações' });
    expect(salvar).toBeDisabled();
    await userEvent.clear(screen.getByLabelText('Alergias'));
    await userEvent.type(screen.getByLabelText('Alergias'), 'Dipirona, látex');
    await userEvent.click(salvar);
    await waitFor(() => expect(chamadas).toHaveLength(1));
    expect(chamadas[0]).toMatchObject({
      url: '/api/v1/pacientes/p1',
      corpo: { alergias: 'Dipirona, látex', ativo: true },
    });
  });

  it('paciente inexistente ou de outra clínica mostra erro', async () => {
    restaurar = simularApi(() => ({ status: 404, data: { detail: 'Paciente não encontrado' } }));
    telas('/pacientes/outro');
    expect(await screen.findByRole('alert')).toHaveTextContent('Paciente não encontrado');
  });
});
