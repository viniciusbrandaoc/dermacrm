# DermaCRM

CRM médico para clínicas dermatológicas de pequeno e médio porte: pacientes, agenda, prontuário eletrônico dermatológico com mapa corporal e fotos comparativas, procedimentos e pacotes, relacionamento (CRM), financeiro básico, painel gerencial e notificações por WhatsApp e email.

Monolito modular em Spring Boot 4 (Java 21) com SPA em React 19. Projeto acadêmico de João Pedro Souza Passos e Vinicius Brandão de Carvalho.

## Demo hospedada

**URL_DA_DEMO**

Todos os dados são fictícios (seed). Na demo o segundo fator está desligado: entra-se com email e senha.

| Perfil | Email | O que ver |
|---|---|---|
| Recepção | `recepcao@demo.dermacrm.local` | Agenda, agendar por pacote, lista de espera, leads, mensagens |
| Dermatologista | `helena@demo.dermacrm.local` | Prontuário, mapa corporal, fotos, receita, atestado e laudo em PDF |
| Enfermagem | `enfermagem@demo.dermacrm.local` | Leitura limitada do prontuário, registro de procedimentos |
| Financeiro | `financeiro@demo.dermacrm.local` | Orçamentos, cobranças, simular pagamento, relatórios |
| Administrador | `admin@demo.dermacrm.local` | Painel completo, usuários, parâmetros, trilha de auditoria |
| **Avaliação (os cinco perfis)** | `avaliador@demo.dermacrm.local` | Tudo numa conta só: agenda, prontuário, financeiro e administração. Existe só no perfil demo; o acesso ao prontuário continua gravando `log_acesso` |

**Conta de avaliação:** junta os cinco perfis só para a banca testar tudo com um login, sobre dados 100% fictícios. Ela nasce do seed do perfil `demo`, que nunca deve ser ativado numa clínica real: sem `demo` a conta não existe.

**Senha da demo hospedada:** é gerada na instalação (`DEMO_SENHA`) e entregue por fora do repositório, junto com a URL. No ambiente local a senha é `DermaDemo2026` (veja Credenciais).

## Índice

1. [Subir local em 5 minutos](#subir-em-5-minutos)
2. [Stack](#stack)
3. [Estrutura do projeto](#estrutura-do-projeto)
4. [Testes](#testes)
5. [Segurança e LGPD](#segurança-e-lgpd)
6. [Documentação](#mapa-da-documentação)
7. [Harness do Claude Code](#harness-do-claude-code)
8. [Desenvolver](#desenvolver)

## Subir em 5 minutos

Pré-requisitos: Docker com Compose v2 e `make`. Nada mais para a demo.

```bash
git clone https://github.com/Jpsoupa1/dermacrm.git
cd dermacrm
make up        # constrói e sobe tudo: Postgres, Redis, RabbitMQ, S3 local, Mailpit, api e web
```

Quando terminar (o `make up` espera todos ficarem saudáveis):

| O quê | Endereço |
|---|---|
| Aplicação | http://localhost:5173 |
| API e Swagger | http://localhost:8080/swagger-ui.html |
| Saúde da API | http://localhost:8080/actuator/health/readiness |
| Emails enviados (Mailpit) | http://localhost:8025 |
| RabbitMQ | http://localhost:15672 (usuário `dermacrm`, senha `dermacrm_local`) |
| Console do S3 local (RustFS) | http://localhost:9001 (usuário `dermacrm`, senha `dermacrm_local`) |

Alguma porta já em uso? Troque só a do host: `API_PORTA=8081 WEB_PORTA=5174 make up`.

Para desligar: `make down`.

### Hospedar em um servidor (demo pública)

Para colocar a demo numa VM Linux com Docker (Caddy com HTTPS, só as portas 80 e 443 abertas):

```bash
infra/docker/gerar-segredos.sh dermacrm.exemplo.com.br   # ou: gerar-segredos.sh "" http://IP_DO_SERVIDOR
make prod-up
```

O script cria `infra/docker/.env.prod` (fora do git) com todos os segredos e **mostra uma única vez a senha da demo**. Passo a passo, domínio, túnel da Cloudflare e atualização em `docs/runbooks/hospedar.md`.

### Credenciais

As senhas de serviços acima valem só para a máquina local; são os padrões do `infra/docker/docker-compose.yml`. Para trocar, crie um `.env` na raiz com as mesmas variáveis (veja a seção Variáveis).

Usuários da demo (perfil `demo`, dados 100% fictícios). Os emails são os mesmos nos dois ambientes; a senha muda:

* **Local (`make up`):** `DermaDemo2026`, para todos.
* **Hospedada (`make prod-up`):** a senha é gerada pelo `gerar-segredos.sh` (variável `DEMO_SENHA` em `infra/docker/.env.prod`) e entregue por fora do repositório. A API em produção recusa subir com a senha padrão.

| Perfil | Email | Segundo fator (com `TOTP_OBRIGATORIO=true`) |
|---|---|---|
| Administrador | `admin@demo.dermacrm.local` | sim |
| Dermatologista | `helena@demo.dermacrm.local` (e `rafael@...`) | sim |
| Enfermagem | `enfermagem@demo.dermacrm.local` | não |
| Recepção | `recepcao@demo.dermacrm.local` | não |
| Financeiro | `financeiro@demo.dermacrm.local` | não |
| Avaliação, com os cinco perfis (só no perfil demo) | `avaliador@demo.dermacrm.local` | sim |
| Administrador de outra clínica (para ver o isolamento) | `admin@vizinha.dermacrm.local` | sim |

Na hospedagem o segundo fator vem desligado (`TOTP_OBRIGATORIO=false`, só no perfil demo; ADR 011): entra-se só com email e senha. No ambiente local ele vale. Para quem tem segundo fator, cadastre no app autenticador (Google Authenticator, Authy, 1Password) a chave **`JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP`** (conta "DermaCRM demo"). Essa chave só existe na demo. Emails de recuperação de senha e de convite chegam no Mailpit (http://localhost:8025).

## Desenvolver

Pré-requisitos: JDK 21 ou superior, Node 22 ou superior, Docker.

```bash
make infra     # só a infraestrutura
make api       # backend na máquina (porta 8080, perfis local e demo)
make web       # frontend na máquina (porta 5173, /api vai para o backend)
make verificar # lint e todos os testes, com cobertura mínima de 70%
make e2e       # Playwright com axe (precisa do sistema de pé)
make           # lista todos os comandos
```

### Variáveis

| Variável | Padrão local | Uso |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/dermacrm`, `dermacrm`, `dermacrm_local` | PostgreSQL |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD` | `localhost`, `6379`, `dermacrm_local` | Redis |
| `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | `localhost`, `5672`, `dermacrm`, `dermacrm_local` | RabbitMQ |
| `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET` | `http://localhost:9000`, `dermacrm`, `dermacrm_local`, `dermacrm-arquivos` | S3 local |
| `MAIL_HOST`, `MAIL_PORT` | `localhost`, `1025` | Mailpit |
| `API_PORTA`, `WEB_PORTA` e demais `*_PORTA` | 8080, 5173... | Portas do host no compose |
| `JWT_CHAVE_PRIVADA`, `JWT_CHAVE_PUBLICA` | geradas na subida (só local, demo e teste) | Assinatura RS256 do token de acesso |
| `CHAVE_CIFRA`, `CHAVE_HASH` | chaves de demo (só local, demo e teste) | AES-256-GCM e HMAC de busca (Base64 de 32 bytes) |
| `URL_FRONTEND` | `http://localhost:5173` | Base dos links enviados por email |

Em produção nada disso tem padrão: tudo vem do AWS Secrets Manager (seção 6.3 do documento).

## Stack

Versões e motivos em [docs/stack.md](docs/stack.md).

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Modulith 2.2 (módulos e Outbox), Spring Security (JWT RS256, RBAC), Flyway, Hibernate Envers, MapStruct, OpenPDF |
| Frontend | React 19, TypeScript 6, Vite 8, TanStack Query, Zustand, React Hook Form com Zod, Tailwind 4 e shadcn/ui, FullCalendar, Recharts, cliente gerado do OpenAPI |
| Dados | PostgreSQL 17, Redis 8 (cache e limite de requisições), RabbitMQ 4 (eventos), S3 (RustFS no local) para fotos e documentos |
| Operação | Docker Compose, Caddy (hospedagem), Prometheus e Grafana, Terraform (alvo AWS, nunca aplicado), GitHub Actions |
| Qualidade | JUnit com Testcontainers, ArchUnit, teste do Modulith, JaCoCo 70%, Vitest, Playwright com axe, Trivy, gitleaks |

## Estrutura do projeto

Árvore comentada em [docs/estrutura.md](docs/estrutura.md).

```
backend/    API Spring Boot: um pacote por módulo (pacientes, agenda, prontuario, procedimentos,
            relacionamento, financeiro, administracao, notificacoes, painel, compartilhado)
frontend/   SPA React: src/app (shell, rotas), src/features (uma pasta por área), src/api/gerado
infra/      docker (compose local e de hospedagem), terraform (AWS), observabilidade, carga
docs/       arquitetura, arquitetura-c4, adr, api, runbooks, manual, seguranca, engenharia-ia
.claude/    harness do Claude Code: skills, agentes, comandos e hooks
```

## Testes

Pirâmide, testes-chave e números em [docs/testes.md](docs/testes.md).

| Comando | O que roda |
|---|---|
| `make test` | Backend (`./mvnw verify`: Testcontainers, Modulith, ArchUnit, JaCoCo 70%) e frontend (Vitest com cobertura) |
| `make lint` | Spotless no backend; ESLint, Prettier e `tsc` no frontend |
| `make e2e` | Playwright com axe (precisa de `make up`) |
| `make verificar` | Lint e todos os testes |

Os testes de permissão cobrem cada perfil em cada endpoint, inclusive os negados (`PermissoesIT`), e o de isolamento prova que uma clínica não vê a outra (`IsolamentoEntreClinicasIT`). Na entrega de 03/12 os testes foram reduzidos ao mínimo exigido pelo build; o que ficou de fora está no ADR 012.

## Segurança e LGPD

Controle por controle, com o arquivo e o teste que o provam, em [docs/seguranca/owasp-top10.md](docs/seguranca/owasp-top10.md).

* Dado de saúde é sensível (LGPD art. 11): todo acesso a dado clínico grava `log_acesso`, que o banco não deixa alterar. Prontuário nunca é apagado (triggers).
* Direitos do titular (módulo `lgpd`): exportação dos dados do paciente, pedidos do titular com atendimento e recusa, relatório de acessos para o DPO e anonimização agendada de leads.
* O backend decide o acesso: `@PreAuthorize` em todo endpoint. O frontend só esconde botões.
* A clínica vem do token, nunca do cliente. Uma clínica não vê dado de outra.
* CPF cifrado (AES-256-GCM) com hash de busca. Logs com CPF e telefone mascarados.
* Fotos em bucket privado, URL assinada de 5 minutos, EXIF e GPS removidos no servidor.
* Segredo nunca no repositório: na hospedagem tudo vem do `.env.prod` gerado; no alvo AWS, do Secrets Manager.

## Mapa da documentação

| O quê | Onde |
|---|---|
| Stack, estrutura e testes | `docs/stack.md`, `docs/estrutura.md`, `docs/testes.md` |
| Segurança: OWASP Top 10 e LGPD | `docs/seguranca/owasp-top10.md` |
| Documento de arquitetura (fonte de verdade) | `docs/arquitetura/documento-arquitetura-v1.md` |
| Diagramas C4 e de sequência (Mermaid) | `docs/arquitetura-c4/` |
| Decisões (ADR 001 a 012) | `docs/adr/` |
| Contrato da API (OpenAPI 3) e página navegável | `docs/api/openapi.json` e `docs/api/index.html` |
| Runbooks: subir, hospedar, backup, incidente, segredos, carga | `docs/runbooks/` |
| Manual do usuário por perfil | `docs/manual/` |
| Identidade visual | `docs/design-system/` |
| Plano de fases | `docs/prompt-inicial.md` |
| Apresentação: roteiro, demo e prompt dos slides | `docs/apresentacao/` |
| Como o sistema foi construído com IA (harness, métricas, diário) | `docs/engenharia-ia/` |
| Regras para agentes de IA | `CLAUDE.md`, `backend/CLAUDE.md`, `frontend/CLAUDE.md`, `.claude/` |

## Harness do Claude Code

O sistema foi construído com Claude Code sob um harness versionado em `.claude/` (detalhes em `docs/engenharia-ia/harness.md`).

| Tipo | Item | Função |
|---|---|---|
| Skill | `dermacrm-dominio` | Entidades, status, pacotes, campanhas e glossário |
| Skill | `backend-spring` | Módulos, camadas, MapStruct, Problem Details, Outbox, eventos, adaptadores |
| Skill | `frontend-react` | Pastas, TanStack Query, Zustand, formulários, cliente gerado, estados de tela |
| Skill | `seguranca-lgpd` | RBAC, filtro por clínica, CPF cifrado, auditoria, upload, logs, OWASP |
| Skill | `qa-testes` | Pirâmide, Testcontainers, testes de módulo e de permissão, Playwright com axe |
| Agente | `revisor-seguranca` | Lê o diff de PR sensível e aponta falhas de segurança |
| Agente | `revisor-arquitetura` | Confere fronteiras de módulo e aderência ao documento |
| Agente | `pesquisa` | Lê documentação longa de biblioteca e devolve só a conclusão |
| Comando | `/fase`, `/verificar`, `/pr`, `/registrar` | Abrir fase, rodar todas as checagens, abrir PR no formato, registrar métricas |
| Hook | `proteger.py` (antes de editar) | Bloqueia `docs/arquitetura/`, `.env*` e migration que já está na `main` |
| Hook | `formatar.sh` (depois de editar) | Spotless, Prettier e ESLint no arquivo editado |
| Permissões | `.claude/settings.json` | Nega push e merge na `main`, `reset --hard`, aplicar Terraform e leitura de `.env` |

## Fluxo de trabalho

Cada fase é uma branch `fase-N-nome` e um Pull Request com CI verde. Só João Pedro ou Vinicius fazem merge na `main`.
