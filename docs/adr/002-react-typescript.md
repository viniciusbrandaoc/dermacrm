# ADR 002: React com TypeScript no frontend

* Status: aceito (documento de arquitetura v1, seção 10)
* Fonte: `docs/arquitetura/documento-arquitetura-v1.md`, ADR-002

**Contexto:** telas ricas (agenda com arrastar, mapa corporal, comparação de fotos, formulários longos) e integração confiável com a API Java. Avaliados React, Angular e Vue.

**Decisão:** React 19 com TypeScript e Vite, TanStack Query para dados do servidor, Zustand para estado local, Tailwind com shadcn/ui, tipos gerados do contrato OpenAPI.

**Consequências:** maior ecossistema e tipagem ponta a ponta; a equipe define os padrões de pastas, estado e chamadas, registrados na skill `frontend-react` e no `frontend/CLAUDE.md`.

**Na implementação:** o cliente inteiro (tipos, funções e opções do TanStack Query) é gerado pelo `@hey-api/openapi-ts` com transporte Axios, cumprindo "Axios com interceptador" e "tipos gerados" da seção 4.1.
