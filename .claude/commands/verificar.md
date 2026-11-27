---
description: Roda todas as checagens locais do DermaCRM e resume o resultado
---
Rode o conjunto completo de checagens e mostre só falhas e o resumo.

1. `make lint` (Spotless check; ESLint, Prettier check e tsc).
2. `cd backend && ./mvnw -B verify` (unidade, módulo, integração com Testcontainers, Modulith, ArchUnit, JaCoCo 70%). Guarde a saída num arquivo do scratchpad e mostre só `Tests run`, `FAIL`, `ERROR` e a cobertura total de `target/site/jacoco/index.html`.
3. `cd frontend && npm run test:cov` (Vitest com cobertura 70%) e `npm run build`.
4. `cd frontend && npm audit --audit-level=high`.
5. Se `docs/api/openapi.json` mudou (`git diff --stat docs/api`), regenere o cliente (`npm run api:gerar`) e diga que o contrato mudou.
6. Se o sistema estiver de pé (`curl -fs localhost:8080/actuator/health/readiness`), rode `make e2e`.

Resumo final em tabela: checagem, resultado, tempo. Qualquer vermelho: diga a causa provável e pare antes do PR. Some 1 ao contador do sensor que pegou o erro em `docs/engenharia-ia/metricas.md`.
