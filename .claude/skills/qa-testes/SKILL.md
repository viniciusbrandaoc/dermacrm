---
name: qa-testes
description: Como testar o DermaCRM (pirâmide, Testcontainers com Postgres RabbitMQ e Redis reais, testes de módulo do Spring Modulith, testes de permissão por perfil, isolamento por clínica, concorrência, Vitest, Playwright com axe, dados fictícios). Use ao escrever ou rodar testes ou ao decidir se uma fase está pronta.
---

# Testes no DermaCRM

## Pirâmide
1. Unidade (JUnit 5, Mockito; Vitest): regra de domínio, máscaras, validações, componentes. Rápidos, sem Spring.
2. Módulo (`@ApplicationModuleTest`): um módulo com seus eventos, `Scenario` para publicar e esperar evento.
3. Integração (`@SpringBootTest` + `@Import(TestcontainersConfig.class)`): HTTP real com MockMvcTester, Postgres 17, RabbitMQ e Redis em contêiner. Nome termina em `IT`.
4. Arquitetura: `ModularidadeTest` e `ArquiteturaTest` em todo build.
5. E2E (Playwright, desktop e tablet) com `semViolacoesWcag(page)` em toda tela.

`./mvnw verify` roda unidade, módulo, integração e arquitetura com JaCoCo (mínimo 70% de linhas). `npm run test:cov` no front com mínimo 70%.

## Estado real da suíte
`docs/testes.md` tem o mapa e os números. Testes por fase seguem o mínimo do ADR 012: `PermissoesIT` nos cinco perfis, `IsolamentoEntreClinicasIT` e um `*IT` do fluxo (`FinanceiroIT`, `NotificacoesIT`, `PainelIT`...). `PermissoesIT.todoEndpointDaApiEstaNaMatriz` falha se um endpoint novo não tiver linha. Webhook, notificação e lembrete são testados pela idempotência (mesmo evento duas vezes, um efeito). E2E do Playwright cobre acesso, agenda, pacientes, prontuário e início; as fases 4 a 7 não têm e2e.

## Regra de ouro: o caso negado
Cada endpoint tem teste para cada um dos cinco perfis. Use a matriz de `PermissoesIT` (perfil × endpoint → status esperado) e acrescente a linha do endpoint novo. Também:
* sem token → 401;
* perfil sem permissão → 403;
* recurso de outra clínica → 404 e ausência na listagem;
* entrada inválida → 400 com `campos`;
* regra violada → 422; conflito → 409.

## Testcontainers
Um contêiner por tipo, reaproveitado entre classes (contexto Spring em cache). Não use `@DirtiesContext` sem motivo. Limpe dados criando clínicas novas por teste (UUID), não truncando tabelas.

## Concorrência e idempotência
* Reserva simultânea: duas threads com `CountDownLatch` no mesmo horário; exatamente uma passa.
* Consumidor de evento: processar o mesmo evento duas vezes produz um efeito só.
* Webhook repetido: mesma resposta, nenhum efeito duplicado.

## Dados fictícios
Helper `Cenario` (clínicas e usuários por perfil), `FinanceiroDeTeste`, `ImagensDeTeste` e o seed do perfil `demo`. Nomes, CPFs (válidos e gerados) e telefones fictícios. Nunca dado real; nunca foto real de pele.

## Frontend
`renderizar(ui)` e `simularApi(fn)` em `src/test/`. Teste os estados carregando, vazio e erro. Para "não aparece", espere a leitura terminar (`findBy...` do que aparece) antes do `queryBy...`.

## Pronto
Lint, tipos, testes e build verdes (`/verificar`), CI verde, e o critério "Pronto quando" da fase coberto por teste automatizado.

## Armadilhas já pegas (erro repetido vira regra aqui)
* `MockHttpServletResponse.getContentAsString(...)` lança `UnsupportedEncodingException`: declare `throws Exception` no método de teste. Pego duas vezes pelo compilador (fases 0 e 1).
* `@WithMockUser` não tem `Jwt`: `UsuarioAtual` fica vazio e o tenant vira NINGUEM. Para teste que lê ou grava dado, use o token do `Cenario`.
* O limite de login (10 por minuto por IP) vale nos testes: use um IP próprio por teste com `.with(r -> { r.setRemoteAddr(ip); return r; })`.
