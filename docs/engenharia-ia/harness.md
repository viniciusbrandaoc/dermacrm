# O harness do DermaCRM

Harness Engineering: montar, antes do código, o ambiente que faz o agente acertar sozinho. Contexto certo, regras que se verificam sozinhas, ferramentas e laços de retorno rápidos. Cada peça abaixo tem o motivo e um caso real em que ela evitou ou pegou um erro (números de `metricas.md`).

## 1. Contexto

| Peça | Por que existe | Caso real |
|---|---|---|
| `CLAUDE.md` da raiz (menos de 150 linhas) | Uma sessão nova entende produto, regras, comandos e fluxo sem ler o projeto inteiro | Base de toda sessão; aponta para documentos em vez de copiar |
| `backend/CLAUDE.md`, `frontend/CLAUDE.md` | Convenções e armadilhas de cada lado, só quando se trabalha nele | Armadilhas do Boot 4.2 (starter do RabbitMQ, Jackson 3, Testcontainers 2) registradas depois do item 1 de `metricas.md` |
| Skills em `.claude/skills/` | Conhecimento detalhado carregado só quando o assunto aparece, sem inflar o contexto | `seguranca-lgpd` traz o checklist que o `revisor-seguranca` usa |
| Documento de arquitetura em Markdown | Fonte de verdade legível pelo agente | Toda divergência vira ADR (005 e 006 nesta fase) |
| Cerebro (`~/Cerebro/02 Projetos/DermaCRM`) | Memória entre sessões: decisões, status, lições | Plano da sessão 1 gravado antes do código |

## 2. Sensores (laços de retorno)

| Sensor | Onde | Tempo | Caso real |
|---|---|---|---|
| `ModularidadeTest` (Spring Modulith) | todo `./mvnw verify` | segundos | Garante os 8 módulos do documento e as fronteiras |
| `ArquiteturaTest` (ArchUnit) | todo `./mvnw verify` | menos de 1 s | Camadas: controller sem repository, domínio sem web |
| Testes de integração com Testcontainers | `./mvnw verify` | cerca de 1 min | Pegou o starter errado do RabbitMQ (item 1) e o 403 no lugar de 401 (item 3) |
| JaCoCo e Vitest com mínimo de 70% | `verify` e `test:cov` | junto dos testes | Pegou cobertura de 47% e 57% (itens 4 e 11) |
| Contrato OpenAPI versionado | CI | segundos | Falha se a API mudou sem regenerar `docs/api/openapi.json` |
| Playwright com axe | `make e2e` e CI | segundos | Página inicial sem violação WCAG AA em desktop e tablet |
| npm audit, OWASP Dependency Check, gitleaks | CI | minutos | npm audit pegou CVE alta em js-yaml (item 8) |

## 3. Guardas (hooks e permissões)

| Guarda | O que faz | Caso real |
|---|---|---|
| `proteger.py` (antes de editar) | Bloqueia `docs/arquitetura/`, `.env*` e migration que já está na `main` | Testado com os três casos; bloqueia com motivo que o agente lê |
| `formatar.sh` (depois de editar) | Spotless só no arquivo Java; Prettier e ESLint só no arquivo TS | Devolveu ao agente um `any` proibido (item 16). Medido: 7 a 8 s; estouro de 9 s vira checagem do CI (item 15) |
| `permissions` em `.claude/settings.json` | Libera build, teste e git do dia a dia; nega force push, push e merge na `main`, `reset --hard`, `terraform apply`, leitura de `.env` | Somado à guarda global do dono, que bloqueou o push do commit inicial (item 17) |
| Guarda global `~/.claude/hooks/guarda.py` | Camada do dono, vale em todos os projetos | Bloqueou push na `main` e cópia de arquivo de segredos |

## 4. Ferramentas e fluxo

| Peça | Uso |
|---|---|
| `Makefile` | Um comando por ação: `infra`, `up`, `api`, `web`, `test`, `lint`, `e2e`, `api-client`, `verificar` |
| `/fase`, `/verificar`, `/pr`, `/registrar` | Abrir fase, checar tudo, abrir PR no formato, registrar métricas e Cerebro |
| `revisor-seguranca`, `revisor-arquitetura`, `pesquisa` | Subagentes só de leitura, usados nos casos de `workflows.md` |
| `TestDermaCrmApplication` | Sobe a API com a infraestrutura em Testcontainers, sem compose |
| Cliente gerado (`@hey-api/openapi-ts`) | Front nunca escreve chamada HTTP à mão; contrato quebrado vira erro de tipo |
