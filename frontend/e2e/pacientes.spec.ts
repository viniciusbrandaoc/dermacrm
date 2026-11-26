import { expect, test } from '@playwright/test';
import { semViolacoesWcag } from './acessibilidade';
import { entrar, USUARIOS } from './demo';

test('recepção busca, cadastra e edita paciente', async ({ page }) => {
  await entrar(page, USUARIOS.recepcao);
  await page
    .getByRole('navigation', { name: 'Menu principal' })
    .getByRole('link', { name: 'Pacientes' })
    .click();
  await expect(page.getByRole('heading', { level: 1, name: 'Pacientes' })).toBeVisible();
  await expect(page.getByText(/\d+ pacientes · página 1/)).toBeVisible();
  await semViolacoesWcag(page);

  await page.getByLabel('Buscar paciente').fill('Helena');
  await expect(page.getByRole('link', { name: /Helena/ }).first()).toBeVisible();

  const sufixo = Date.now().toString().slice(-6);
  const nome = `Paciente E2E ${sufixo}`;
  await page.getByRole('link', { name: 'Novo paciente' }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Novo paciente' })).toBeVisible();
  await semViolacoesWcag(page);
  await page.getByLabel('Nome completo').fill(nome);
  await page.getByLabel('Data de nascimento').fill('1992-07-15');
  await page.getByLabel('Telefone (WhatsApp)').fill(`6198${sufixo}0`);
  await page.getByLabel('CEP', { exact: true }).fill('01310100');
  await page.getByRole('button', { name: 'Buscar CEP' }).click();
  await expect(page.getByLabel('Cidade')).toHaveValue('São Paulo');
  await page.getByLabel('Número', { exact: true }).fill('42');
  await page.getByLabel('Fototipo de Fitzpatrick').selectOption('II');
  await page.getByLabel(/autorizou o tratamento dos seus dados/).check();
  await page.getByRole('button', { name: 'Cadastrar paciente' }).click();

  await expect(page.getByRole('heading', { level: 1, name: nome })).toBeVisible();
  await expect(page.getByText(/Registrado em/)).toBeVisible();
  await page.getByLabel('Alergias').fill('Látex');
  await page.getByRole('button', { name: 'Salvar alterações' }).click();
  await expect(page.getByText('Cadastro atualizado')).toBeVisible();
  await semViolacoesWcag(page);

  await page.getByRole('link', { name: 'Pacientes' }).first().click();
  await page.getByLabel('Buscar paciente').fill(sufixo);
  await expect(page.getByRole('link', { name: nome })).toBeVisible();
});

test('administrador não vê pacientes (não é profissional de saúde)', async ({ page }, info) => {
  test.skip(info.project.name !== 'desktop', 'TOTP de uso único: um projeto só');
  await page.goto('/entrar');
  await page.goto('/pacientes');
  await expect(page).toHaveURL(/\/entrar$/);
});
