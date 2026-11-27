import { describe, expect, it } from 'vitest';
import { apenasDigitos, cpfValido, formatarCpf, formatarTelefone } from './mascaras';

describe('máscaras', () => {
  it('formata CPF enquanto digita', () => {
    expect(formatarCpf('529')).toBe('529');
    expect(formatarCpf('5299822')).toBe('529.982.2');
    expect(formatarCpf('52998224725999')).toBe('529.982.247-25');
  });
  it('formata telefone celular e fixo', () => {
    expect(formatarTelefone('')).toBe('');
    expect(formatarTelefone('61')).toBe('(61');
    expect(formatarTelefone('6133')).toBe('(61) 33');
    expect(formatarTelefone('6133334444')).toBe('(61) 3333-4444');
    expect(formatarTelefone('61999991234')).toBe('(61) 99999-1234');
  });
  it('valida CPF pelos dígitos verificadores', () => {
    expect(cpfValido('529.982.247-25')).toBe(true);
    expect(cpfValido('529.982.247-24')).toBe(false);
    expect(cpfValido('111.111.111-11')).toBe(false);
  });
  it('mantém só dígitos com limite', () => {
    expect(apenasDigitos('70.390-000x', 8)).toBe('70390000');
  });
});
