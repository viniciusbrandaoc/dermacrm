import { expect, test } from '@playwright/test';
import { semViolacoesWcag } from './acessibilidade';
import { entrar, USUARIOS } from './demo';

const dois = (n: number) => String(n).padStart(2, '0');

/** Sábado da semana visível (o seed só ocupa dias úteis, a partir das 8h). */
function sabadoAs(hora: number, minuto: number) {
  const d = new Date();
  d.setDate(d.getDate() + (6 - d.getDay()));
  return `${d.getFullYear()}-${dois(d.getMonth() + 1)}-${dois(d.getDate())}T${dois(hora)}:${dois(minuto)}`;
}

test('recepção vê a semana, agenda, confirma e cancela', async ({ page }, info) => {
  // Desktop e tablet rodam juntos: cada um no seu horário para não disputar a mesma sala.
  // Horário variável no sábado (livre no seed): uma execução que falhou no meio não bloqueia a próxima.
  const sorteio = Math.floor(Date.now() / 1000);
  const hora = 7 + (sorteio % 6) * 2 + (info.project.name === 'tablet' ? 1 : 0);
  const minuto = 10 * (sorteio % 5);
  await entrar(page, USUARIOS.recepcao);
  await page
    .getByRole('navigation', { name: 'Menu principal' })
    .getByRole('link', { name: 'Agenda' })
    .click();
  await expect(page.getByRole('heading', { level: 1, name: 'Agenda' })).toBeVisible();
  await expect(page.getByText(/· (Consulta|Retorno|Procedimento)/).first()).toBeVisible();
  await semViolacoesWcag(page);
  if (info.project.name === 'desktop') {
    await page.screenshot({ path: '../docs/manual/capturas/agenda-semana.png', fullPage: true });
  }

  await page.getByRole('button', { name: 'Novo agendamento' }).click();
  const dialogo = page.getByRole('dialog', { name: 'Novo agendamento' });
  await dialogo.getByLabel('Buscar paciente').fill('Helena');
  await expect(
    dialogo.getByLabel('Paciente', { exact: true }).locator('option', { hasText: 'Helena' }).first(),
  ).toBeAttached();
  const paciente = await dialogo
    .getByLabel('Paciente', { exact: true })
    .locator('option', { hasText: 'Helena' })
    .first()
    .textContent();
  await dialogo.getByLabel('Paciente', { exact: true }).selectOption({ label: paciente ?? '' });
  await dialogo.getByLabel('Profissional').selectOption({ index: 1 });
  await dialogo.getByLabel('Sala').selectOption({ index: 1 });
  await dialogo.getByLabel('Início').fill(sabadoAs(hora, minuto));
  await dialogo.getByLabel('Fim').fill(sabadoAs(hora, minuto + 10));
  await semViolacoesWcag(page);
  await dialogo.getByRole('button', { name: 'Agendar' }).click();
  await expect(page.getByText('Agendamento criado')).toBeVisible();

  // O evento é um botão cujo nome começa por início e fim; 10 minutos é uma duração que o seed não usa.
  const faixa = `${dois(hora)}:${dois(minuto)} – ${dois(hora)}:${dois(minuto + 10)}`;
  const evento = page.getByRole('button', { name: new RegExp(`^${faixa} .*· Consulta`) });
  await evento.first().click();
  const detalhe = page.getByRole('dialog', { name: 'Agendamento' });
  await expect(detalhe.getByText('Agendado', { exact: true })).toBeVisible();
  await detalhe.getByRole('button', { name: 'Confirmar presença' }).click();
  await expect(detalhe.getByText('Confirmado', { exact: true })).toBeVisible();
  await semViolacoesWcag(page);
  await detalhe.getByRole('button', { name: 'Cancelar agendamento' }).click();
  await detalhe.getByLabel('Motivo do cancelamento').fill('Teste ponta a ponta');
  await detalhe.getByRole('button', { name: 'Confirmar cancelamento' }).click();
  await expect(detalhe.getByText('Teste ponta a ponta')).toBeVisible();
});

test('conflito de horário aparece com a frase da API', async ({ page }, info) => {
  test.skip(info.project.name === 'tablet', 'uma vez basta');
  await entrar(page, USUARIOS.recepcao);
  await page.goto('/agenda');
  await expect(page.getByText(/· (Consulta|Retorno|Procedimento)/).first()).toBeVisible();
  // O primeiro agendamento confirmado da semana que vem ocupa a sala: tentar o mesmo horário e sala.
  await page.getByRole('button', { name: 'Novo agendamento' }).click();
  const dialogo = page.getByRole('dialog', { name: 'Novo agendamento' });
  await expect(dialogo.getByLabel('Paciente', { exact: true }).locator('option').nth(1)).toBeAttached();
  await dialogo.getByLabel('Paciente', { exact: true }).selectOption({ index: 1 });
  await dialogo.getByLabel('Profissional').selectOption({ index: 1 });
  await dialogo.getByLabel('Sala').selectOption({ index: 1 });
  const segunda = new Date();
  segunda.setDate(segunda.getDate() + ((8 - segunda.getDay()) % 7 || 7));
  const dia = `${segunda.getFullYear()}-${dois(segunda.getMonth() + 1)}-${dois(segunda.getDate())}`;
  await dialogo.getByLabel('Início').fill(`${dia}T09:00`);
  await dialogo.getByLabel('Fim').fill(`${dia}T09:45`);
  await dialogo.getByRole('button', { name: 'Agendar' }).click();
  await expect(dialogo.getByRole('alert')).toContainText(/neste horário/);
});
