# DermaCRM

CRM médico para clínicas dermatológicas (pacientes, agenda, prontuário com mapa corporal e fotos, pacotes, CRM de retorno, financeiro, painel, notificações). Monolito modular Spring Boot 4 no backend e SPA React 19 no frontend. Projeto acadêmico de João Pedro e Vinicius Brandão de Carvalho.

Fale em português. Na escrita (docs, commits, PR) não use travessão nem hífen como pontuação.

## Fonte de verdade
* Arquitetura aprovada: `docs/arquitetura/documento-arquitetura-v1.md` (só leitura; o hook bloqueia escrita). Divergência vira ADR novo em `docs/adr/`.
* Fases, regras e entregas: `docs/prompt-inicial.md`. Cada fase é uma branch `fase-N-nome` e um PR.
* Identidade visual: `docs/design-system/` (paleta CEUB, obrigatória por enquanto).
* Decisões: `docs/adr/`. Como o sistema foi feito: `docs/engenharia-ia/`.

## Regras que nunca mudam
1. Dado de saúde é sensível (LGPD art. 11). Prontuário nunca é apagado fisicamente; todo acesso a dado clínico grava `log_acesso`; fotos em bucket privado, URL assinada de 5 min, sem EXIF.
2. A decisão de acesso é sempre do backend (`@PreAuthorize` em todo endpoint). O frontend só esconde botões.
3. Toda consulta é filtrada pela clínica do usuário (`clinica_id` vem do token, nunca do cliente). Uma clínica nunca vê dado de outra.
4. Nenhum dado real de paciente em dev, testes, capturas ou apresentação. Só o seed fictício.
5. Segredo nunca no repositório nem no front. Não leia nem imprima `.env`.
6. Logs sem dado clínico; CPF e telefone mascarados.
7. Módulo só usa a API pública de outro módulo (pacote raiz) ou eventos. O teste do Spring Modulith falha o build se não for assim.
8. Migration Flyway nova sempre; nunca editar uma que já está na `main` (o hook bloqueia).
9. Teste de permissão cobre cada perfil em cada endpoint, inclusive os negados.

## Estrutura
```
backend/              API Spring Boot (Maven Wrapper). Convenções em backend/CLAUDE.md
  src/main/java/br/com/dermacrm/<modulo>/   um pacote por módulo de domínio
frontend/             SPA React + Vite. Convenções em frontend/CLAUDE.md
infra/docker/         docker-compose.yml (Postgres 17, Redis, RabbitMQ, MinIO, Mailpit, api, web)
infra/terraform/      alvo AWS (fase 9; nunca aplicar)
infra/observabilidade/ Prometheus e Grafana
docs/                 arquitetura, adr, api, runbooks, manual, engenharia-ia, apresentacao
.claude/              harness: settings.json (hooks e permissões), skills, commands, agents, hooks
```
Módulos: `pacientes`, `agenda`, `prontuario`, `procedimentos`, `relacionamento`, `financeiro`, `administracao`, `notificacoes`, mais `compartilhado` (infra transversal: segurança, erros, auditoria, outbox).

## Comandos
Na raiz há um `Makefile` que resume tudo:
* `make infra`: sobe só a infraestrutura (Postgres, Redis, RabbitMQ, MinIO, Mailpit) para desenvolver.
* `make up` / `make down`: sobe e derruba tudo em contêiner (infra, api e web), como na demo.
* `make api`: roda o backend local (`cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev,demo`).
* `make web`: roda o frontend local (`cd frontend && npm run dev`, porta 5173).
* `make test`: testes do backend (`./mvnw verify`, inclui Testcontainers, Modulith, ArchUnit, JaCoCo 70%) e do frontend (`npm run test:cov`).
* `make lint`: Spotless check no backend; ESLint, Prettier check e `tsc` no frontend.
* `make e2e`: Playwright com axe (precisa de `make up`).
* `make api-client`: exporta o OpenAPI para `docs/api/openapi.json` e regenera o cliente em `frontend/src/api/gerado/`.
* `/verificar` roda tudo isso e resume; `/fase`, `/pr` e `/registrar` cuidam do fluxo (ver `.claude/commands/`).

Backend em `localhost:8080` (Swagger em `/swagger-ui.html`), frontend em `localhost:5173`, Mailpit em `localhost:8025`, RabbitMQ em `localhost:15672`, MinIO em `localhost:9001`.

## Fluxo de branch e PR
* `main` só recebe merge feito por João Pedro ou Vinicius. Nunca faça push nem merge na `main`.
* Uma branch por fase (`fase-1-acesso`). Se a fase anterior ainda não foi aprovada, crie a nova a partir dela e aponte o PR para ela.
* Commits pequenos em Conventional Commits, em português (`feat(agenda): ...`).
* PR no formato do `/pr`: o que foi feito, como testar, capturas, resultado dos revisores, divergências e ADR.
* Antes do PR: `/verificar` verde. PR que toca autenticação, prontuário, fotos, pagamentos ou webhooks passa pelo agente `revisor-seguranca`; fim de fase passa pelo `revisor-arquitetura`.

## Quando usar subagente
O padrão é um agente só, em sequência, com os testes como retorno. Subagentes só os de `.claude/agents/` (revisor-seguranca, revisor-arquitetura, pesquisa) e paralelismo só para trabalho realmente independente. Toda exceção vai para `docs/engenharia-ia/workflows.md`.

## Skills do projeto (carregue quando o assunto aparecer)
* `dermacrm-dominio`: entidades, status, pacotes, campanhas, glossário.
* `backend-spring`: módulos, camadas, MapStruct, Problem Details, Outbox, eventos, Resilience4j, adaptadores.
* `frontend-react`: pastas, TanStack Query, Zustand, RHF com Zod, cliente gerado, estados de tela.
* `seguranca-lgpd`: RBAC, filtro por clínica, CPF cifrado com hash, auditoria, upload, logs, OWASP.
* `qa-testes`: pirâmide, Testcontainers, testes de módulo e de permissão, Playwright com axe.

## Registro
* Métricas e diário em `docs/engenharia-ia/` durante o trabalho, não no fim (`/registrar`).
* Cerebro: `~/Cerebro/02 Projetos/DermaCRM/`. O repositório é a fonte do código; o Cerebro guarda contexto e histórico, com resumo e link.

## Ambiente local conhecido
Java 21 no CI; localmente qualquer JDK 21 ou superior (compila com `release 21`). Maven vem pelo wrapper `./mvnw`. Node 22 ou superior.
