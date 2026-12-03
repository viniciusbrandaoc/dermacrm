import { expect, test } from '@playwright/test';
import { semViolacoesWcag } from './acessibilidade';
import { entrar, USUARIOS } from './demo';

// O mesmo código TOTP não serve duas vezes: os testes que usam TOTP rodam em série.
test.describe.configure({ mode: 'serial' });

test('tela de login é acessível e rota protegida manda para o login', async ({ page }) => {
  await page.goto('/admin/usuarios');
  await expect(page).toHaveURL(/\/entrar$/);
  await expect(page.getByRole('heading', { name: 'DermaCRM' })).toBeVisible();
  await semViolacoesWcag(page);
});

test('recepção entra sem segundo fator e não vê administração', async ({ page }) => {
  await entrar(page, USUARIOS.recepcao);
  const menu = page.getByRole('navigation', { name: 'Menu principal' });
  await expect(menu.getByRole('link', { name: 'Início' })).toBeVisible();
  await expect(menu.getByRole('link', { name: 'Usuários' })).toHaveCount(0);
  await page.goto('/admin/usuarios');
  await expect(page.getByRole('heading', { name: 'Sem permissão' })).toBeVisible();
  await semViolacoesWcag(page);
});

test('administrador entra com TOTP, vê as telas de administração e cria uma sala', async ({ page }, info) => {
  test.skip(info.project.name !== 'desktop', 'TOTP de uso único: um projeto só');
  await entrar(page, USUARIOS.admin, true);
  await page.getByRole('navigation', { name: 'Menu principal' }).getByRole('link', { name: 'Salas' }).click();
  await expect(page.getByRole('heading', { name: 'Salas' })).toBeVisible();
  await expect(page.getByText('Sala de Laser')).toBeVisible();
  await semViolacoesWcag(page);

  await page.getByRole('button', { name: 'Nova sala' }).click();
  const dialogo = page.getByRole('dialog');
  await dialogo.getByLabel('Unidade').selectOption({ label: 'Unidade Asa Sul' });
  const nome = `Sala E2E ${Date.now()}`;
  await dialogo.getByLabel('Nome').fill(nome);
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(page.getByRole('cell', { name: nome, exact: true })).toBeVisible();

  for (const [link, titulo] of [
    ['Usuários', 'Usuários'],
    ['Unidades', 'Unidades'],
    ['Parâmetros', 'Parâmetros'],
    ['Auditoria', 'Auditoria'],
    ['Clínica', 'Clínica'],
  ] as const) {
    await page.getByRole('navigation', { name: 'Menu principal' }).getByRole('link', { name: link }).click();
    await expect(page.getByRole('heading', { level: 1, name: titulo })).toBeVisible();
    await semViolacoesWcag(page);
  }

  await page.getByRole('button', { name: 'Sair' }).click();
  await expect(page).toHaveURL(/\/entrar$/);
});

test('a sessão sobrevive a recarregar a página (refresh pelo cookie)', async ({ page }) => {
  await entrar(page, USUARIOS.financeiro);
  await page.reload();
  await expect(
    page.getByRole('heading', { level: 1, name: /(Bom dia|Boa tarde|Boa noite), Fernanda/ }),
  ).toBeVisible();
});
