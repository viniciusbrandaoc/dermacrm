import { expect, test } from '@playwright/test';
import { semViolacoesWcag } from './acessibilidade';
import { entrar, USUARIOS } from './demo';

test('início mostra a API de pé e não tem violação de acessibilidade', async ({ page }) => {
  await entrar(page, USUARIOS.enfermagem);
  await expect(page.getByText(/versão/)).toBeVisible();
  await semViolacoesWcag(page);
});
