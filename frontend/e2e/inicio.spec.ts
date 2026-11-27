import { expect, test } from '@playwright/test';
import { semViolacoesWcag } from './acessibilidade';

test('página inicial mostra a API de pé e não tem violação de acessibilidade', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { level: 1, name: 'DermaCRM' })).toBeVisible();
  await expect(page.getByText(/versão/)).toBeVisible();
  await semViolacoesWcag(page);
});
