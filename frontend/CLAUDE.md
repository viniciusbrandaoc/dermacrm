# Frontend do DermaCRM

React 19, Vite 8, TypeScript 6 estrito, Tailwind 4 com shadcn/ui, React Router 8, TanStack Query 5, Zustand 5, React Hook Form com Zod 4. Convenções completas na skill `frontend-react`.

## Comandos

- `npm run dev` (porta 5173, `/api` vai para `localhost:8080`).
- `npm run lint`, `npm run format:check`, `npm run typecheck`, `npm run build`.
- `npm run test:cov` (Vitest, mínimo 70%), `npx playwright test` (precisa do sistema de pé).
- `npm run api:gerar`: gera `src/api/gerado` a partir de `../docs/api/openapi.json`. Roda sozinho antes de dev, build, test, lint e typecheck.

## Regras rápidas

- Dados do servidor só pelo cliente gerado (`xxxOptions()`, `xxxMutation()`); nunca axios à mão.
- Toda tela com dados: `Carregando`, `Vazio`, `ErroAoCarregar`.
- Formulário: React Hook Form + Zod; campo com `Label`.
- Sem `dangerouslySetInnerHTML`; token só em memória.
- Novo componente shadcn: `npx shadcn@latest add <nome>`.
- E2E de tela nova chama `semViolacoesWcag(page)`.
- Identidade visual: `docs/design-system/` (paleta CEUB obrigatória na fase acadêmica). Cor só por token, nunca fixa no código. Aplicação: `docs/design-system/implementacao.md`.

## Versões travadas e por quê

- TypeScript `~6.0`: o typescript-eslint ainda não aceita o 7.
- ESLint 9: o eslint-plugin-jsx-a11y ainda não aceita o 10.
- `overrides.js-yaml`: corrige CVE alta herdada do gerador de cliente.
