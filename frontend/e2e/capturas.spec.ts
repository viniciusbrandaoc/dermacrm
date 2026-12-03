import { expect, type Page, test } from '@playwright/test';
import { entrar, USUARIOS } from './demo';

/**
 * Gera as capturas do manual (`docs/manual/capturas/`) a partir do seed fictício, com o tema CEUB.
 * Não é teste de regressão: só roda no desktop e sobrescreve os PNG. Uso:
 * `npx playwright test e2e/capturas.spec.ts --project=desktop`
 */
test.describe.configure({ mode: 'serial' });
test.skip(({ viewport }) => (viewport?.width ?? 0) < 1000, 'as capturas do manual são só de desktop');

const PASTA = '../docs/manual/capturas';

async function capturar(page: Page, nome: string) {
  await page.waitForLoadState('networkidle');
  // Espera as animações finitas (toast, diálogo) para a imagem não sair no meio da transição.
  await page.evaluate(`Promise.all(
    document.getAnimations()
      .filter((a) => Number.isFinite(Number(a.effect?.getComputedTiming().endTime)))
      .map((a) => a.finished.catch(() => undefined)),
  )`);
  await page.screenshot({ path: `${PASTA}/${nome}.png`, fullPage: true });
}

async function irPara(page: Page, item: string, titulo: string) {
  await page.getByRole('navigation', { name: 'Menu principal' }).getByRole('link', { name: item }).click();
  await expect(page.getByRole('heading', { level: 1, name: titulo })).toBeVisible();
}

async function abrirAba(page: Page, nome: string) {
  // Algumas abas trazem contagem no nome ("Evoluções (6)"), por isso casa pelo começo.
  const aba = page.getByRole('tab', { name: new RegExp(`^${nome}( \\(\\d+\\))?$`) });
  await aba.click();
  await expect(aba).toHaveAttribute('aria-selected', 'true');
}

async function abrirPrimeiroPaciente(page: Page) {
  await irPara(page, 'Pacientes', 'Pacientes');
  await page.getByRole('table').getByRole('link').first().click();
  await expect(page.getByRole('tab', { name: 'Cadastro', exact: true })).toBeVisible();
}

test('recepção: agenda, lista de espera, paciente, leads, mensagens e campanhas', async ({ page }) => {
  await entrar(page, USUARIOS.recepcao);
  await capturar(page, 'painel-recepcao');

  await irPara(page, 'Agenda', 'Agenda');
  await expect(page.getByText(/· (Consulta|Retorno|Procedimento)/).first()).toBeVisible();
  await capturar(page, 'agenda-semana');
  await page.getByRole('button', { name: 'Lista de espera' }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await capturar(page, 'lista-de-espera');
  await page.keyboard.press('Escape');

  await irPara(page, 'Pacientes', 'Pacientes');
  // A busca tem espera (debounce): só captura quando a tabela já tem linhas.
  await expect(page.getByRole('row').nth(1)).toBeVisible();
  await capturar(page, 'pacientes-lista');
  await page.getByRole('link', { name: 'Novo paciente' }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Novo paciente' })).toBeVisible();
  await capturar(page, 'paciente-novo');

  await abrirPrimeiroPaciente(page);
  await capturar(page, 'paciente-editar');
  for (const [aba, arquivo] of [
    ['Linha do tempo', 'paciente-linha-do-tempo'],
    ['Pacotes', 'paciente-pacotes'],
    ['Termos', 'paciente-termos'],
    ['Financeiro', 'paciente-financeiro'],
  ] as const) {
    await abrirAba(page, aba);
    await capturar(page, arquivo);
  }

  await irPara(page, 'Procedimentos', 'Procedimentos');
  await capturar(page, 'procedimentos-catalogo');
  await abrirAba(page, 'Modelos de termo');
  await capturar(page, 'procedimentos-modelos');

  await irPara(page, 'Leads', 'Leads');
  await capturar(page, 'leads');
  await irPara(page, 'Mensagens', 'Mensagens');
  await capturar(page, 'mensagens');
  await irPara(page, 'Relacionamento', 'Relacionamento');
  await capturar(page, 'relacionamento');
  await irPara(page, 'Campanhas', 'Campanhas');
  await capturar(page, 'campanhas');
});

test('dermatologista: prontuário com mapa, fotos e documentos', async ({ page }) => {
  await entrar(page, USUARIOS.dermatologista, true);
  await capturar(page, 'painel-dermatologia');
  await abrirPrimeiroPaciente(page);
  await page.getByRole('link', { name: 'Abrir prontuário' }).click();
  await expect(page.getByRole('button', { name: /Lesão 1: Dorso/ })).toBeVisible();
  const datas = page.getByRole('checkbox', { name: /Clínica$/ });
  // Primeira e terceira fotos clínicas do seed (as sintéticas, de 05, 08 e 11): a lesão cresceu.
  await datas.nth(0).check();
  await datas.nth(2).check();
  await expect(page.getByRole('figure', { name: 'Comparação de fotos' })).toBeVisible();
  await capturar(page, 'prontuario-fotos');
  for (const [aba, arquivo] of [
    ['Evoluções', 'prontuario-evolucoes'],
    ['Anamnese', 'prontuario-anamnese'],
    ['Documentos', 'prontuario-documentos'],
  ] as const) {
    await abrirAba(page, aba);
    await capturar(page, arquivo);
  }
});

test('financeiro: orçamentos, cobranças e relatórios', async ({ page }) => {
  await entrar(page, USUARIOS.financeiro);
  // A página do financeiro não tem título: abre direto nas abas.
  await page
    .getByRole('navigation', { name: 'Menu principal' })
    .getByRole('link', { name: 'Financeiro' })
    .click();
  await expect(page.getByRole('tab', { name: 'Orçamentos' })).toBeVisible();
  await capturar(page, 'financeiro-orcamentos');
  await abrirAba(page, 'Cobranças');
  await capturar(page, 'financeiro-cobrancas');
  await abrirAba(page, 'Relatórios');
  await capturar(page, 'financeiro-relatorios');
});

test('administrador: painel, estrutura, usuários, auditoria e LGPD', async ({ page }) => {
  await entrar(page, USUARIOS.admin, true);
  await capturar(page, 'painel-administrador');
  for (const [item, titulo, arquivo] of [
    ['Clínica', 'Clínica', 'admin-clinica'],
    ['Unidades', 'Unidades', 'admin-unidades'],
    ['Salas', 'Salas', 'admin-salas'],
    ['Equipamentos', 'Equipamentos', 'admin-equipamentos'],
    ['Usuários', 'Usuários', 'admin-usuarios'],
    ['Parâmetros', 'Parâmetros', 'admin-parametros'],
    ['Auditoria', 'Auditoria', 'admin-auditoria'],
  ] as const) {
    await irPara(page, item, titulo);
    await capturar(page, arquivo);
  }
  await irPara(page, 'LGPD', 'LGPD');
  await capturar(page, 'lgpd-dpo');
  await abrirAba(page, 'Arquivos órfãos');
  await capturar(page, 'lgpd-orfaos');
});
