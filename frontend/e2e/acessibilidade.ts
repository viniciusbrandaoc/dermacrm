import AxeBuilder from '@axe-core/playwright';
import { expect, type Page } from '@playwright/test';

/** Falha se a página tiver qualquer violação WCAG 2.1 A ou AA detectável pelo axe. */
export async function semViolacoesWcag(page: Page) {
  const resultado = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  expect(resultado.violations.map((v) => `${v.id}: ${v.help}`)).toEqual([]);
}
