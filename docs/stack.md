# Stack

Cada tecnologia, a versão e por que foi escolhida. Versões lidas de `backend/pom.xml` e `frontend/package.json`; versões de imagem, de `infra/docker/docker-compose.yml`. A escolha de ferramentas que divergiu do documento de arquitetura está no ADR 006.

## Backend

| Tecnologia | Versão | Por que |
|---|---|---|
| Java | 21 (`java.version`) | LTS, exigido pelo Spring Boot 4; compila com `release 21` e roda em qualquer JDK 21 ou superior |
| Spring Boot | 4.2.0 | Base do monolito (ADR 001); injeção de dependência, Actuator e perfis `local`, `demo` e `prod` |
| Spring Modulith | 2.2.0 | Verifica as fronteiras entre módulos no build (`ModularidadeTest`) e entrega o registro de eventos usado como Outbox (ADR 004) |
| Spring Security | da BOM do Boot | RBAC por `@PreAuthorize`, resource server JWT com RS256, cabeçalhos de segurança |
| Spring Data JPA e Hibernate Envers | da BOM do Boot | Persistência e histórico de revisões das entidades auditadas |
| PostgreSQL (driver) e Flyway | da BOM do Boot | Migrations versionadas e imutáveis depois de ir à `main`; tabelas em `src/main/resources/db/migration` |
| MapStruct | 1.6.3 | Mapeamento entre entidade e DTO em tempo de compilação, sem reflexão |
| springdoc OpenAPI | 3.2.1 | Gera o contrato `docs/api/openapi.json`, de onde sai o cliente do frontend |
| Spring AMQP (starter RabbitMQ) | da BOM do Boot | Externaliza os eventos do Outbox para o RabbitMQ |
| ShedLock | 7.12.0 | Lembretes a cada 5 minutos rodam em uma instância só |
| Bucket4j | 8.23.0 | Limite de requisições por IP (login), sustentado pelo Redis |
| AWS SDK for Java (S3) | 2.46.7 | Fotos e documentos no S3, com URL assinada; funciona igual no RustFS local |
| metadata-extractor | 2.19.0 | Lê só a orientação do EXIF antes de recodificar a foto sem metadados |
| OpenPDF | 2.2.2 | Receita, atestado e laudo em PDF sem licença comercial |
| Micrometer e Prometheus | da BOM do Boot | Métricas em `/actuator/prometheus`, na porta de gestão 9090 |
| Resiliência dos adaptadores | Resilience4j 2.3.0 (`circuitbreaker` e `retry`, sem starter) | Não há starter para o Spring Boot 4 (o `resilience4j-spring-boot3` é do Boot 3), então as bibliotecas entram direto e `compartilhado.resiliencia` monta, por integração, retentativa (3 tentativas, espera exponencial) por fora do circuit breaker. O timeout fica no cliente HTTP ou SMTP de cada tentativa, no lugar do `TimeLimiter`. Aplicado em `ViaCep`, `GatewayAsaas` e `EnviadorDeEmailSmtp`; política em `dermacrm.resiliencia.integracoes.<nome>` |

Qualidade do backend:

| Tecnologia | Versão | Por que |
|---|---|---|
| JUnit 5 e Spring Boot Test | da BOM do Boot | Testes unitários e de integração |
| Testcontainers | 2.0.5 | PostgreSQL, Redis, RabbitMQ e S3 reais nos testes de integração, sem mock de infraestrutura |
| ArchUnit | 1.5.1 | Regras de camada (`ArquiteturaTest`) |
| JaCoCo | 0.8.16 | Cobertura mínima de 70% no `verify` |
| Spotless | 3.12.0 | Formatação com o formatador Eclipse (o Palantir quebrou no JDK 27; ADR 006) |
| OWASP Dependency Check | 13.0.0 | Falha o CI com CVSS 7 ou maior em dependência Java |

## Frontend

| Tecnologia | Versão | Por que |
|---|---|---|
| React e React DOM | 19.3 | SPA de uma equipe pequena, com ecossistema maduro (ADR 002) |
| TypeScript | 6.0 | Contrato quebrado entre API e tela vira erro de tipo |
| Vite | 8.4 | Dev server e build rápidos |
| React Router | 8.5 | Rotas protegidas por permissão (`RotaProtegida`) |
| TanStack Query | 5.108 | Cache e invalidação do estado do servidor |
| Zustand | 5.1 | Estado local pequeno: sessão e permissões |
| React Hook Form e Zod | 7.92 e 4.6 | Formulários validados no navegador; o servidor valida de novo |
| Tailwind CSS e shadcn/ui | 4.3 | Componentes acessíveis, com os tokens da paleta CEUB (ADR 010) |
| FullCalendar | 7.1 | Agenda semanal com arrastar e soltar |
| Recharts | 3.11 | Gráficos do painel |
| Axios e `@hey-api/openapi-ts` | 1.21 e 0.99 | Cliente HTTP gerado do OpenAPI: o front nunca escreve chamada à mão |
| Lucide e Sonner | 1.81 e 2.0 | Ícones e avisos na tela |

Qualidade do frontend:

| Tecnologia | Versão | Por que |
|---|---|---|
| Vitest e Testing Library | 5.1 | Testes de componente rápidos, com cobertura mínima de 70% |
| Playwright e axe | 1.65 e 4.14 | Fluxos ponta a ponta contra o sistema de pé, com checagem de acessibilidade |
| ESLint (9.39), Prettier (3.10) | | ESLint 9 porque o 10 era incompatível com `jsx-a11y` (ADR 006) |

## Dados e infraestrutura

| Tecnologia | Versão | Por que |
|---|---|---|
| PostgreSQL | 17 | Dados relacionais, JSONB para anamnese, triggers que protegem o prontuário (ADR 003) |
| Redis | 8 | Cache e contadores do limite de requisições |
| RabbitMQ | 4 | Mensageria dos eventos de domínio |
| RustFS | 1.0.7 | S3 local; o MinIO deixou de publicar imagens (ADR 005) |
| Mailpit | 1.34 | Caixa de email falsa para desenvolvimento e demo |
| Caddy | 2 | Entrada da hospedagem: HTTPS automático, cabeçalhos de segurança e proxy do bucket (ADR 011) |
| Docker Compose | v2 | Um comando sobe tudo (`make up`); a hospedagem usa `docker-compose.prod.yml` |
| Prometheus e Grafana | 3.5 e 12.1 | Métricas e painel da API (`make observabilidade`) |
| Terraform | 1.x | Alvo AWS descrito como código; nunca foi aplicado |
| GitHub Actions | | CI com lint, testes, contrato OpenAPI, e2e, gitleaks e dependências |
| Trivy e gitleaks | | Imagens sem vulnerabilidade alta corrigível e nenhum segredo no repositório |
