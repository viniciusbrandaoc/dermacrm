# Estrutura do repositório

## Raiz

```
dermacrm/
  backend/               API Spring Boot (Maven Wrapper). Convenções em backend/CLAUDE.md
  frontend/              SPA React com Vite. Convenções em frontend/CLAUDE.md
  infra/
    docker/              docker-compose.yml (local), docker-compose.prod.yml (hospedagem),
                         Caddyfile, gerar-segredos.sh
    terraform/           alvo AWS, em módulos (rede, dados, armazenamento, aplicacao, entrega); nunca aplicado
    observabilidade/     Prometheus, alertas e painel do Grafana
    carga/               script k6 do teste de carga
  docs/
    arquitetura/         documento de arquitetura v1 (só leitura)
    arquitetura-c4/      diagramas C4 e de sequência em Mermaid
    adr/                 decisões de arquitetura 001 a 012
    api/                 openapi.json (gerado) e index.html (página navegável)
    runbooks/            subir, hospedar, backup, incidente, segredos, carga
    manual/              manual do usuário por perfil e capturas
    seguranca/           OWASP Top 10 e LGPD
    design-system/       paleta CEUB e tokens
    apresentacao/        roteiro, demo e prompt dos slides
    engenharia-ia/       harness, workflows, métricas e diário
    stack.md, estrutura.md, testes.md
  .claude/               harness do Claude Code: skills, agents, commands, hooks, settings.json
  .github/workflows/     CI e deploy
  Makefile               um comando por ação (make ajuda lista todos)
```

## Backend

Um pacote por módulo em `backend/src/main/java/br/com/dermacrm/`. O diagrama de dependências está em `docs/arquitetura-c4/03-componentes-backend.md`.

| Módulo | O que faz | API pública e eventos (pacote raiz) |
|---|---|---|
| `administracao` | Clínica, unidades, salas, equipamentos, usuários, parâmetros, login, TOTP | `AdministracaoApi` |
| `pacientes` | Cadastro, consentimentos, CPF cifrado, ViaCEP | `PacientesApi` |
| `agenda` | Agendamentos, lista de espera, lembretes, linha do tempo | `AgendaApi`; `AgendamentoCriado`, `AgendamentoRemarcado`, `AgendamentoCancelado`, `LembreteDevido` |
| `prontuario` | Anamnese, evoluções, lesões e mapa corporal, fotos, receita, atestado e laudo | usa `AgendaApi`, `PacientesApi`, `AdministracaoApi` |
| `procedimentos` | Catálogo, pacotes com saldo, produtos aplicados, termos | `ProcedimentosApi`; `ProcedimentoRealizado`, `TermoAssinado` |
| `relacionamento` | Leads e funil, NPS, aniversariantes | `RelacionamentoApi`; `LeadCriado` |
| `financeiro` | Orçamentos, cobranças (`Cobranca`), webhook de pagamento, relatórios | `FinanceiroApi`; `PagamentoConfirmado` |
| `notificacoes` | Mensagens por WhatsApp e email, consumidor dos eventos | nenhuma |
| `painel` | Indicadores agregados do início | nenhuma |
| `compartilhado` | Segurança, tenant, auditoria, erros, email, log mascarado, agendadores | usado por todos |

Camadas dentro de cada módulo (conferidas por `backend/src/test/java/br/com/dermacrm/ArquiteturaTest.java`):

```
<modulo>/
  <Modulo>Api.java e eventos   pacote raiz: o único que outro módulo enxerga
  controller/                  REST e DTOs; cada método com @PreAuthorize
  service/                     regras de negócio e transações
  domain/                      entidades, enums de status e regras
  repository/                  Spring Data JPA
  adapter/                     saída para fora (S3, gateway, WhatsApp, ViaCEP)
```

Outros caminhos do backend:

```
backend/src/main/resources/
  application.yml, application-local.yml, application-demo.yml
  db/migration/        V1 a V12 (Outbox, acesso, log_acesso, pacientes, agenda, prontuário,
                       lembretes, documentos, procedimentos, relacionamento, financeiro)
backend/src/test/java/br/com/dermacrm/   testes por módulo, mais ArquiteturaTest e ModularidadeTest
```

Exemplo de leitura de um módulo, o `financeiro`:

| Camada | Arquivo |
|---|---|
| Controller | `financeiro/controller/OrcamentosController.java`, `CobrancasController.java`, `WebhookController.java`, `RelatoriosController.java` |
| Serviço | `financeiro/service/OrcamentosService.java`, `CobrancasService.java`, `WebhookDePagamentoService.java` |
| Domínio | `financeiro/domain/Orcamento.java`, `Cobranca.java`, `StatusCobranca.java` |
| Adaptador | `financeiro/adapter/GatewayDePagamento.java` (interface), `GatewayFalso.java`, `GatewayAsaas.java` |
| API pública e evento | `financeiro/FinanceiroApi.java`, `financeiro/PagamentoConfirmado.java` |

## Frontend

```
frontend/src/
  app/                 Shell, menu (layout/menu.ts), rotas.tsx, RotaProtegida, providers
  features/            uma pasta por área: admin, agenda, auth, financeiro, leads, mensagens,
                       pacientes, painel, procedimentos, prontuario, relacionamento, sistema
  components/          componentes de uso geral (Abas, Campo, EstadoDaTela) e components/ui (shadcn)
  stores/              Zustand: sessão e permissões
  api/                 configuração do Axios, renovação de sessão e erros; gerado/ vem do OpenAPI
  lib/                 máscaras, rótulos e utilitários
  test/                fábricas e simulador da API para o Vitest
frontend/e2e/          Playwright com axe: acesso, agenda, pacientes, prontuário, início
```

`frontend/src/api/gerado/` não é versionado: `make api-client` o regenera a partir de `docs/api/openapi.json`. O frontend nunca escreve chamada HTTP à mão.

Cada feature segue o mesmo formato: `Pagina<Area>.tsx` na rota, componentes de apoio na mesma pasta e o teste ao lado (`<Area>.test.tsx`). O menu e as rotas escondem o que o perfil não pode usar, mas quem decide é a API.
