import { expect, type Page, test } from '@playwright/test';
import { semViolacoesWcag } from './acessibilidade';
import { entrar, USUARIOS } from './demo';

/** Abre o prontuário do primeiro paciente da lista (o seed dá prontuário aos três primeiros). */
async function abrirPrimeiroProntuario(page: Page) {
  await page
    .getByRole('navigation', { name: 'Menu principal' })
    .getByRole('link', { name: 'Pacientes' })
    .click();
  await page.getByRole('table').getByRole('link').first().click();
  await page.getByRole('link', { name: 'Abrir prontuário' }).click();
  await expect(page.getByText('Prontuário', { exact: true })).toBeVisible();
  return page.url();
}

test('dermatologista vê o mapa, compara fotos, registra e assina evolução', async ({ page }, info) => {
  test.skip(info.project.name === 'tablet', 'o TOTP de um passo só aceita um login por vez');
  await entrar(page, USUARIOS.dermatologista, true);
  await abrirPrimeiroProntuario(page);
  await expect(page.getByRole('button', { name: /Lesão 1: Dorso/ })).toBeVisible();

  // A miniatura vem do bucket privado pela URL assinada: a imagem precisa carregar de verdade.
  const miniatura = page.getByRole('img', { name: /Foto clínica de/ }).first();
  await expect(miniatura).toBeVisible();
  await expect
    .poll(() => miniatura.evaluate((img) => (img as unknown as { naturalWidth: number }).naturalWidth))
    .toBeGreaterThan(0);
  const datas = page.getByRole('checkbox', { name: /Clínica$/ });
  await datas.first().check();
  await datas.last().check();
  await expect(page.getByRole('figure', { name: 'Comparação de fotos' })).toBeVisible();
  await semViolacoesWcag(page);
  if (info.project.name === 'desktop') {
    await page.screenshot({ path: '../docs/manual/capturas/prontuario-fotos.png', fullPage: true });
  }

  const foto = await page.screenshot({ clip: { x: 0, y: 0, width: 320, height: 240 } });
  await page.getByLabel(/Arquivo/).setInputFiles({ name: 'foto.png', mimeType: 'image/png', buffer: foto });
  await page.getByRole('button', { name: 'Enviar foto' }).click();
  await expect(page.getByText('Foto enviada sem metadados de localização')).toBeVisible();

  await page.getByRole('tab', { name: /Evoluções/ }).click();
  await expect(page.getByText('Nevo melanocítico do tronco').first()).toBeVisible();
  await page.getByRole('button', { name: 'Nova evolução' }).click();
  await page.getByLabel('Queixa e história').fill('Retorno: sem queixas novas.');
  await page.getByLabel('CID 10').fill('L81.1');
  await expect(page.getByLabel('Hipótese diagnóstica')).toHaveValue('Cloasma (melasma)');
  await page.getByLabel('Conduta').fill('Manter fotoproteção.');
  await semViolacoesWcag(page);
  await page.getByRole('button', { name: 'Salvar rascunho' }).click();
  await expect(page.getByText('Evolução registrada como rascunho')).toBeVisible();
  await page.getByRole('button', { name: 'Assinar' }).first().click();
  await expect(page.getByText('Evolução assinada')).toBeVisible();

  await page.getByRole('tab', { name: 'Anamnese' }).click();
  await expect(page.getByLabel('Histórico familiar de câncer de pele')).toBeChecked();
  await semViolacoesWcag(page);
});

test('enfermagem tem leitura limitada e recepção não abre o prontuário', async ({ page, browser }) => {
  await entrar(page, USUARIOS.enfermagem);
  const url = await abrirPrimeiroProntuario(page);
  await expect(page.getByText(/Leitura limitada/)).toBeVisible();
  // Mapa e fotos, mais Documentos só com os laudos (ADR 009).
  await expect(page.getByRole('tab')).toHaveCount(2);
  await expect(page.getByRole('form', { name: 'Enviar foto' })).toBeVisible();
  await semViolacoesWcag(page);

  const outra = await browser.newPage();
  await entrar(outra, USUARIOS.recepcao);
  await outra.goto(url);
  await expect(outra.getByRole('heading', { name: 'Sem permissão' })).toBeVisible();
  await outra.close();
});
