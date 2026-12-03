# DermaCRM

CRM médico para clínicas dermatológicas de pequeno e médio porte: pacientes, agenda, prontuário eletrônico dermatológico com mapa corporal e fotos comparativas, procedimentos e pacotes, relacionamento (CRM), financeiro básico, painel gerencial e notificações por WhatsApp e email.

Monolito modular em Spring Boot 4 (Java 21) com SPA em React 19. Projeto acadêmico de João Pedro Souza Passos e Vinicius Brandão de Carvalho.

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

| Perfil | Email | Segundo fator |
|---|---|---|
| Administrador | `admin@demo.dermacrm.local` | sim |
| Dermatologista | `helena@demo.dermacrm.local` (e `rafael@...`) | sim |
| Enfermagem | `enfermagem@demo.dermacrm.local` | não |
| Recepção | `recepcao@demo.dermacrm.local` | não |
| Financeiro | `financeiro@demo.dermacrm.local` | não |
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

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Modulith (módulos e Outbox), Spring Security (JWT RS256, RBAC), Flyway, MapStruct |
| Frontend | React 19, TypeScript, Vite, TanStack Query, Zustand, React Hook Form com Zod, shadcn/ui e Tailwind, cliente gerado do OpenAPI |
| Dados | PostgreSQL 17, Redis 8 (cache e limite de requisições), RabbitMQ 4 (eventos), S3 (RustFS no local) para fotos e documentos |
| Operação | Docker Compose, Caddy (hospedagem), Prometheus e Grafana, Terraform (alvo AWS, nunca aplicado), GitHub Actions |
| Qualidade | JUnit com Testcontainers, ArchUnit, teste do Modulith, JaCoCo 70%, Vitest, Playwright com axe, Trivy, gitleaks |

## Mapa da documentação

| O quê | Onde |
|---|---|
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

## Fluxo de trabalho

Cada fase é uma branch `fase-N-nome` e um Pull Request com CI verde. Só João Pedro ou Vinicius fazem merge na `main`.
