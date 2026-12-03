import { expect, type Page, test } from '@playwright/test';
import { entrar, USUARIOS } from './demo';

/**
 * Grava em vídeo um percurso só de leitura pela demonstração (plano B de `docs/apresentacao/demo.md`),
 * um arquivo por perfil, em `docs/apresentacao/videos/`. Não altera o seed. Uso:
 * `npx playwright test e2e/demo-video.spec.ts --project=desktop`
 */
test.describe.configure({ mode: 'serial' });
test.skip(({ viewport }) => (viewport?.width ?? 0) < 1000, 'o vídeo é só de desktop');
test.use({
  video: { mode: 'on', size: { width: 1280, height: 720 } },
  viewport: { width: 1280, height: 720 },
});

const PASTA = '../docs/apresentacao/videos';
const PAUSA_MS = 1800;

async function ver(page: Page) {
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(PAUSA_MS);
}

async function irPara(page: Page, item: string) {
  await page.getByRole('navigation', { name: 'Menu principal' }).getByRole('link', { name: item }).click();
  await ver(page);
}

async function abrirAba(page: Page, nome: string) {
  await page.getByRole('tab', { name: new RegExp(`^${nome}( \\(\\d+\\))?$`) }).click();
  await ver(page);
}

async function abrirPrimeiroPaciente(page: Page) {
  await irPara(page, 'Pacientes');
  await page.getByRole('table').getByRole('link').first().click();
  await expect(page.getByRole('tab', { name: 'Cadastro', exact: true })).toBeVisible();
  await ver(page);
}

/** O vídeo só fica pronto quando a página fecha; por isso salva depois do `close`. */
async function salvar(page: Page, nome: string) {
  const video = page.video();
  await page.close();
  await video?.saveAs(`${PASTA}/${nome}.webm`);
}

test('vídeo da recepção: menu por perfil, agenda, pacotes, mensagens, leads e campanhas', async ({
  page,
}) => {
  await entrar(page, USUARIOS.recepcao);
  await ver(page);
  await irPara(page, 'Agenda');
  await page.getByRole('button', { name: 'Lista de espera' }).click();
  await ver(page);
  await page.keyboard.press('Escape');
  await abrirPrimeiroPaciente(page);
  await abrirAba(page, 'Pacotes');
  await abrirAba(page, 'Termos');
  await irPara(page, 'Mensagens');
  await irPara(page, 'Leads');
  await irPara(page, 'Campanhas');
  await page.goto('/admin/usuarios');
  await expect(page.getByText(/Sem permissão/).first()).toBeVisible();
  await ver(page);
  await salvar(page, '1-recepcao');
});

test('vídeo da dermatologia: prontuário com mapa, fotos e documentos', async ({ page }) => {
  await entrar(page, USUARIOS.dermatologista, true);
  await ver(page);
  await abrirPrimeiroPaciente(page);
  await page.getByRole('link', { name: 'Abrir prontuário' }).click();
  await expect(page.getByRole('button', { name: /Lesão 1: Dorso/ })).toBeVisible();
  await ver(page);
  const datas = page.getByRole('checkbox', { name: /Clínica$/ });
  await datas.nth(0).check();
  await datas.nth(2).check();
  await expect(page.getByRole('figure', { name: 'Comparação de fotos' })).toBeVisible();
  await ver(page);
  await abrirAba(page, 'Evoluções');
  await abrirAba(page, 'Documentos');
  await salvar(page, '2-dermatologia');
});

test('vídeo do financeiro: orçamentos, cobranças e relatórios', async ({ page }) => {
  await entrar(page, USUARIOS.financeiro);
  await irPara(page, 'Financeiro');
  await abrirAba(page, 'Cobranças');
  await abrirAba(page, 'Relatórios');
  await salvar(page, '3-financeiro');
});

test('vídeo da administração: painel, auditoria e LGPD', async ({ page }) => {
  await entrar(page, USUARIOS.admin, true);
  await ver(page);
  await irPara(page, 'Auditoria');
  await irPara(page, 'LGPD');
  await abrirAba(page, 'Arquivos órfãos');
  await salvar(page, '4-administracao');
});
