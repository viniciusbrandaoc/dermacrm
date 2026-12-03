---
name: frontend-react
description: Convenções do frontend do DermaCRM (React 19, Vite, TypeScript estrito, Tailwind 4 com shadcn/ui, React Router, TanStack Query com cliente gerado do OpenAPI, Zustand, React Hook Form com Zod, estados de carregamento vazio e erro, acessibilidade WCAG AA). Use ao criar ou alterar tela, componente, formulário ou chamada à API.
---

# Frontend React do DermaCRM

## Pastas
```
src/
  api/gerado/      cliente gerado do contrato (npm run api:gerar). Nunca editar nem versionar.
  api/configuracao.ts  baseURL, credenciais e interceptadores do axios
  app/             rotas, providers, shell, páginas de topo
  components/ui/   shadcn/ui (adicione com npx shadcn@latest add <nome>)
  components/      componentes comuns (EstadoDaTela, etc.)
  features/<modulo>/  telas, formulários e hooks de um módulo (espelha o backend)
  stores/          Zustand (sessão, filtros, preferências). Nunca dado do servidor.
  lib/             utilitários puros
  test/            setup, renderizar, simularApi
e2e/               Playwright com axe
```

## Features existentes (`src/features/`)
`admin`, `agenda`, `auth`, `financeiro`, `leads`, `mensagens`, `pacientes`, `painel`, `procedimentos`, `prontuario`, `relacionamento`, `sistema`. Cada uma tem `Pagina<Area>.tsx` na rota, componentes de apoio e `<Area>.test.tsx` ao lado. Abas usam `components/Abas.tsx`; abas que dependem de permissão são montadas condicionalmente (veja `PaginaPaciente.tsx` e `PaginaFinanceiro.tsx`).

## Menu e rotas
`app/layout/menu.ts` lista os itens e a permissão de cada um; `app/rotas.tsx` protege cada rota com `<RotaProtegida permissao=...>` (aceita lista: basta uma; duas exigências aninham dois `RotaProtegida`). Item novo precisa das duas coisas e da linha correspondente no e2e de acesso. As permissões espelham `Permissoes.java`; quem decide é a API.

## Tema
Paleta CEUB em tokens (ADR 010): use `bg-primary`, `text-brand-accent`, `bg-highlight` etc., nunca cor fixa (`#...` ou `text-purple-600`). Fonte `DT Jakob` com reserva Plus Jakarta Sans. O logo é só texto. Estado nunca só por cor.

## Dados do servidor
* Sempre pelo cliente gerado: `useQuery(xxxOptions())`, `useMutation(xxxMutation())`. Nunca `axios.get('/api/...')` escrito à mão.
* Mudou o backend? `make api-client` exporta o contrato e regenera.
* Após mutação, invalide a query afetada (`queryClient.invalidateQueries({ queryKey: xxxQueryKey() })`).
* Erros chegam como Problem Details: use `codigo` para a mensagem e mostre `correlacaoId` em erro inesperado.

## Estados obrigatórios
Toda tela com dados trata os três: `Carregando`, `Vazio`, `ErroAoCarregar` (`src/components/EstadoDaTela.tsx`). Teste cada um.

## Formulários
React Hook Form com `zodResolver`. O esquema Zod espelha as validações do DTO do backend; o backend continua sendo quem decide. Mostre erro de campo vindo do 400 (`campos[]`).

## Acesso
Rotas protegidas e menu por perfil só melhoram a experiência; a decisão é do backend. Nunca esconda dado sensível só no front: se a API devolveu, já vazou.

## Acessibilidade (WCAG 2.1 AA)
* Todo campo com `<Label htmlFor>`; botão de ícone com `aria-label`.
* Foco visível (não remova `outline` sem substituto), navegação por teclado, ordem lógica.
* Contraste AA (use as cores do tema shadcn; não clareie texto).
* Um `h1` por página. Mensagem de erro com `role="alert"`; carregamento com `role="status"`.
* E2E de cada tela nova chama `semViolacoesWcag(page)`.
* Layout confortável de 768 px (tablet) a desktop.

## Segurança
Sem `dangerouslySetInnerHTML` (ESLint bloqueia). Token de acesso só em memória (Zustand sem persistência); refresh em cookie HttpOnly que o JS não lê. Nenhum dado de paciente em `localStorage`. Ações de demonstração (simular pagamento, simular resposta do paciente) só aparecem quando a API informa que está em modo demo e a permissão existe; esconder o botão não protege: a API também recusa fora de `local` e `demo`.

## Testes
Vitest e Testing Library. `renderizar(ui)` dá QueryClient e Router; `simularApi(fn)` troca o transporte do axios. Cobertura mínima 70%.
