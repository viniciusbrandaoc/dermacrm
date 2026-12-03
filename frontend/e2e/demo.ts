import { createHmac } from 'node:crypto';
import { expect, type Page } from '@playwright/test';

/** Credenciais fictícias do seed da demo (README). */
export const SENHA_DEMO = 'DermaDemo2026';
export const TOTP_DEMO = 'JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP';
export const USUARIOS = {
  admin: 'admin@demo.dermacrm.local',
  dermatologista: 'helena@demo.dermacrm.local',
  enfermagem: 'enfermagem@demo.dermacrm.local',
  recepcao: 'recepcao@demo.dermacrm.local',
  financeiro: 'financeiro@demo.dermacrm.local',
} as const;

function base32(texto: string) {
  const alfabeto = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
  let bits = '';
  for (const c of texto.replace(/=+$/, '')) bits += alfabeto.indexOf(c).toString(2).padStart(5, '0');
  const bytes = bits.match(/.{8}/g) ?? [];
  return Buffer.from(bytes.map((b) => parseInt(b, 2)));
}

/** TOTP da RFC 6238 (SHA1, 6 dígitos, 30 s), igual ao do backend. */
export function codigoTotp(segredo = TOTP_DEMO, agora = Date.now(), deslocamento = 0) {
  const passo = Math.floor(agora / 1000 / 30) + deslocamento;
  const contador = Buffer.alloc(8);
  contador.writeBigUInt64BE(BigInt(passo));
  const h = createHmac('sha1', base32(segredo)).update(contador).digest();
  const o = (h[h.length - 1] ?? 0) & 0x0f;
  const n = (((h[o] ?? 0) & 0x7f) << 24) | ((h[o + 1] ?? 0) << 16) | ((h[o + 2] ?? 0) << 8) | (h[o + 3] ?? 0);
  return String(n % 1_000_000).padStart(6, '0');
}

export async function entrar(page: Page, email: string, totp = false) {
  await page.goto('/entrar');
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Senha').fill(SENHA_DEMO);
  await page.getByRole('button', { name: 'Entrar' }).click();
  if (totp) {
    // Passo seguinte (o servidor aceita um de tolerância): não colide com um código já usado numa execução anterior.
    await page.getByLabel('Código de 6 dígitos').fill(codigoTotp(TOTP_DEMO, Date.now(), 1));
    await page.getByRole('button', { name: 'Confirmar' }).click();
  }
  await expect(page.getByRole('heading', { level: 1, name: /Bom dia|Boa tarde|Boa noite/ })).toBeVisible();
}
