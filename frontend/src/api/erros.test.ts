import { AxiosError, AxiosHeaders } from 'axios';
import { describe, expect, it } from 'vitest';
import { codigoDeErro, mensagemDeErro } from './erros';

function erro(status?: number, data?: unknown) {
  const config = { headers: new AxiosHeaders() };
  return new AxiosError(
    'x',
    'x',
    config,
    undefined,
    status ? { status, data, statusText: '', headers: {}, config } : undefined,
  );
}

describe('mensagens de erro', () => {
  it('usa o detail do Problem Details', () => {
    expect(mensagemDeErro(erro(409, { detail: 'Email em uso', codigo: 'email-em-uso' }))).toBe(
      'Email em uso',
    );
    expect(codigoDeErro(erro(409, { codigo: 'email-em-uso' }))).toBe('email-em-uso');
  });
  it('sem resposta é falta de conexão', () => {
    expect(mensagemDeErro(erro())).toBe('Sem conexão com o servidor.');
  });
  it('erro desconhecido usa a mensagem padrão', () => {
    expect(mensagemDeErro(new Error('x'), 'Padrão')).toBe('Padrão');
    expect(codigoDeErro(new Error('x'))).toBeUndefined();
  });
});
