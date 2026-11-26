import AxeBuilder from '@axe-core/playwright';
import { expect, type Page } from '@playwright/test';

/** Falha se a página tiver qualquer violação WCAG 2.1 A ou AA detectável pelo axe. */
export async function semViolacoesWcag(page: Page) {
  // Espera as transições finitas (toast entrando ou saindo, diálogo abrindo): no meio delas o texto
  // está semitransparente e o axe acusa contraste que não existe na tela parada.
  // Texto, e não função: o tsconfig do e2e não carrega os tipos do DOM.
  await page.evaluate(`Promise.all(
    document.getAnimations()
      .filter((a) => Number.isFinite(Number(a.effect?.getComputedTiming().endTime)))
      .map((a) => a.finished.catch(() => undefined)),
  )`);
  const resultado = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  // Mostra a regra e os elementos: a falha já diz o que corrigir.
  const violacoes = resultado.violations.map(
    (v) =>
      `${v.id} (${page.url()}): ${v.nodes.map((n) => `${n.target.join(' ')} -> ${n.failureSummary?.split('\n')[1]?.trim() ?? ''}`).join(' | ')}`,
  );
  expect(violacoes).toEqual([]);
}
