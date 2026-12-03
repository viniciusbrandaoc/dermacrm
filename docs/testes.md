# Testes

## Pirâmide

```
            e2e: Playwright com axe (frontend/e2e), contra o sistema inteiro em contêiner
        integração: Testcontainers com PostgreSQL, Redis, RabbitMQ e S3 reais (sufixo IT)
     módulo e arquitetura: ModularidadeTest (Spring Modulith) e ArquiteturaTest (ArchUnit)
  unitários: regras de domínio, máscaras, cifra, CPF, TOTP, imagem (backend) e componentes (Vitest)
```

Quanto mais embaixo, mais rápido e mais numeroso. A infraestrutura dos testes de integração é real: nada de banco ou S3 simulado, porque as regras de segurança dependem de trigger, de política do bucket e de transação.

## O que cada tipo cobre

| Tipo | Onde | Cobre |
|---|---|---|
| Unitário backend | `backend/src/test/java/br/com/dermacrm/**/*Test.java` | `CpfTest`, `TotpTest`, `CifradorTest`, `MascaraTest`, `EvolucaoTest`, `ProcessadorDeImagemTest`, `TratadorDeErrosTest`, `NotificacoesServiceTest`, `TermosServiceTest`, `SimulacaoDePagamentoTest` |
| Arquitetura | `ArquiteturaTest.java` | Camadas dentro de cada módulo (controller, service, repository, domain, adapter) |
| Módulos | `ModularidadeTest.java` | Módulo só usa a API pública de outro (pacote raiz) ou eventos; ciclos entre módulos |
| Sensor de segurança | `compartilhado/seguranca/EndpointsProtegidosTest.java` | Todo método de endpoint declara `@PreAuthorize`: esquecer a anotação falha o build |
| Integração | `**/*IT.java` | Fluxo completo com banco, Redis, RabbitMQ e S3 reais |
| Frontend | `frontend/src/**/*.test.tsx` | Telas e componentes com a API simulada pelo adaptador do Axios |
| E2E | `frontend/e2e/*.spec.ts` | Login por perfil, agenda, pacientes, prontuário e início, com verificação axe de acessibilidade |

## Testes-chave

| Teste | Prova |
|---|---|
| `administracao/PermissoesIT.java` | Matriz de permissões: cada endpoint protegido contra cada um dos cinco perfis, mais sem token. O método `todoEndpointDaApiEstaNaMatriz` obriga quem cria endpoint novo a acrescentar a linha. Cobre os casos negados (403 e 401) |
| `administracao/IsolamentoEntreClinicasIT.java` | A clínica A não lê nem altera nada da clínica B, em todos os módulos |
| `compartilhado/seguranca/EndpointsProtegidosTest.java` | Nenhum endpoint sem `@PreAuthorize` |
| `ModularidadeTest.java` | Fronteiras do monolito modular |
| `ArquiteturaTest.java` | Camadas e dependências permitidas |
| `administracao/AutenticacaoIT.java` | Login em dois passos, bloqueio após 5 falhas, rotação e revogação do refresh |
| `compartilhado/auditoria/AuditoriaIT.java` | `log_acesso` gravado e imutável no banco |
| `agenda/AgendaIT.java` | Quatro reservas simultâneas no mesmo horário, uma só aceita (409 nas outras) |
| `agenda/PacoteNaAgendaIT.java` | Agendar por pacote consome o saldo na mesma transação; saldo zerado desfaz (422) |
| `agenda/LembretesIT.java` | Um lembrete por agendamento e antecedência, mesmo com disparos repetidos |
| `prontuario/ProntuarioIT.java` | Foto baixada pela URL assinada não tem GPS; sem assinatura o bucket responde 403; o banco recusa apagar prontuário |
| `prontuario/DocumentosIT.java` | Receita, atestado e laudo em PDF, com permissões e isolamento |
| `procedimentos/RegistrosImutaveisIT.java` | Termo assinado e registros de procedimento não mudam nem se apagam |
| `financeiro/FinanceiroIT.java` | Webhook sem token (401), idempotência por id do evento, estorno desfaz o pacote pago, cobrança com o valor exato do orçamento |
| `notificacoes/NotificacoesIT.java` | Consumidores idempotentes, retentativas e telefone mascarado no log |
| `painel/PainelIT.java` | Cada indicador conferido contra SQL direto sobre um cenário conhecido |
| `frontend/e2e/acesso.spec.ts` | Entrada por perfil, rotas negadas e axe nas telas |

Os testes de integração usam `TesteDeIntegracao` (anotação) e `TestcontainersConfig`, e criam as clínicas pelo helper `Cenario`.

## Como rodar

| Comando | O que roda |
|---|---|
| `make test-api` | `./mvnw verify` no backend, com JaCoCo exigindo 70% |
| `make test-web` | `npm run test:cov` no frontend, com limite de 70% em linhas, funções, instruções e ramos (`frontend/vite.config.ts`) |
| `make test` | Os dois |
| `make lint` | Spotless; ESLint, Prettier e `tsc` |
| `make e2e` | Playwright com axe (precisa de `make up`) |
| `make verificar` | `lint` e `test` |

No CI (`.github/workflows/ci.yml`) rodam: backend (Spotless, `verify` com JaCoCo, conferência de que `docs/api/openapi.json` está atualizado), frontend (lint, tipos, testes com cobertura, `npm audit`), e2e em contêiner, gitleaks e OWASP Dependency Check (falha com CVSS 7 ou maior).

## Números atuais

| Medida | Valor | Fonte |
|---|---|---|
| Métodos de teste no backend | 194 anotações `@Test` ou `@ParameterizedTest` em 35 classes (17 de integração e 18 unitárias ou de arquitetura) | `grep` no código |
| Execuções no backend | 719 (os parametrizados da matriz de permissões se multiplicam por perfil e endpoint) | `./mvnw verify` na integração das fases 5 a 7, PR #11 |
| Testes no frontend | 118 em 23 arquivos | Vitest, PR #11 |
| Cenários e2e | 18 na fase 3, 5 arquivos de especificação | relatório da fase 3, `frontend/e2e` |
| Cobertura mínima | 70% no backend (JaCoCo) e no frontend (Vitest) | `pom.xml` e `frontend/vite.config.ts` |

## O que ficou de fora

Por decisão do dono, a entrega de 03/12 reduziu os testes ao mínimo exigido pelo build (ADR 012). Cada endpoint novo tem a matriz de perfis e o isolamento entre clínicas, mais um teste de integração do fluxo principal. Não há:

* e2e para as fases 4 a 7 (procedimentos, leads, mensagens, financeiro e painel): só unitários e integração;
* teste de carga com p95 medido (existe o script `infra/carga/carga.js` e o runbook, mas sem execução registrada);
* testes de concorrência fora da agenda;
* testes do adaptador real do Asaas e do WhatsApp (só os falsos).

O risco e o que fazer depois estão em `docs/adr/012-testes-minimos-na-entrega.md`.
