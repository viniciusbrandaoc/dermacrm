# C4 nível 2: contêineres

Três desenhos do mesmo sistema lógico: o compose local (desenvolvimento e demo), a hospedagem de servidor único e o alvo AWS descrito no documento de arquitetura (seção 7) e no Terraform, que nunca foi aplicado.

## Compose local (`make up`)

Arquivo: `infra/docker/docker-compose.yml`. Tudo na máquina, portas publicadas no host.

```mermaid
flowchart LR
    U([Navegador]) -->|":5173"| WEB["web<br/>Nginx com a SPA React"]
    WEB -->|"/api"| API
    U -->|":8080 Swagger"| API["api<br/>Spring Boot 4, Java 21<br/>perfis local e demo"]
    API --> PG[("postgres 17<br/>dados e Outbox")]
    API --> RD[("redis 8<br/>cache e limite de requisições")]
    API -->|"eventos"| MQ[["rabbitmq 4<br/>:5672 e :15672"]]
    MQ -->|"consumo"| API
    API -->|"fotos e documentos"| S3[("s3 RustFS<br/>:9000 e :9001")]
    U -->|"URL assinada de 5 min"| S3
    API -->|"SMTP :1025"| MP["mailpit<br/>caixa em :8025"]
    INIT["s3-init<br/>cria o bucket versionado"] -.-> S3
    PROM["prometheus :9091"] -.->|"métricas :9090"| API
    GRAF["grafana :3000"] -.-> PROM
```

Prometheus e Grafana sobem pelo `make observabilidade`.

## Hospedagem de servidor único (`make prod-up`)

Arquivo: `infra/docker/docker-compose.prod.yml`, runbook em `docs/runbooks/hospedar.md`. Só o Caddy publica portas (80 e 443); o resto fica na rede interna do compose.

```mermaid
flowchart LR
    U([Navegador]) -->|"80 e 443, HTTPS automático"| CD["caddy<br/>SPA, proxy e cabeçalhos de segurança"]
    CD -->|"/api/*"| API["api<br/>perfis prod e demo<br/>gestão em :9090 interno"]
    CD -->|"/bucket/*<br/>URL assinada"| S3[("s3 RustFS")]
    API --> PG[("postgres 17")]
    API --> RD[("redis 8")]
    API --> MQ[["rabbitmq 4"]]
    API --> S3
    API --> MP["mailpit<br/>sem porta publicada"]
    INIT["s3-init"] -.-> S3
    CF(["Cloudflare Tunnel<br/>opcional"]) -.-> CD
```

Segredos vêm de `infra/docker/.env.prod` (gerado, permissão 600, fora do git). O compose recusa variável vazia.

## Alvo AWS (documento de arquitetura, seção 7)

Descrito em `infra/terraform/`. Nunca foi aplicado; aplicar depende da conta AWS e da aprovação de João Pedro ou Vinicius.

```mermaid
flowchart LR
    U([Navegador]) --> R53["Route 53 e ACM"]
    R53 --> CF["CloudFront"]
    CF -->|"SPA"| S3W[("S3 da SPA")]
    CF -->|"/api/*"| ALB["Application Load Balancer<br/>TLS, health em :9090"]
    ALB --> ECS["ECS Fargate<br/>api, 2 a 6 tarefas, 2 zonas"]
    ECS --> RDS[("RDS PostgreSQL 17<br/>Multi AZ, backup de 35 dias")]
    ECS --> EC[("ElastiCache Redis")]
    ECS --> MQ[["Amazon MQ RabbitMQ"]]
    ECS --> S3F[("S3 privado versionado<br/>fotos e documentos")]
    ECS --> SES["Amazon SES"]
    ECS --> SM["Secrets Manager"]
    ECS --> CW["CloudWatch Logs e alarmes"]
    U -->|"URL assinada de 5 min"| S3F
```

## Correspondência entre os ambientes

| Papel | Local | Hospedagem | AWS |
|---|---|---|---|
| Entrega da SPA | Nginx (`web`) | Caddy | CloudFront e S3 |
| Proxy e TLS | nenhum | Caddy | ALB e CloudFront |
| Banco | postgres | postgres | RDS Multi AZ |
| Cache | redis | redis | ElastiCache |
| Mensageria | rabbitmq | rabbitmq | Amazon MQ |
| Arquivos | RustFS | RustFS (ADR 005) | S3 |
| Email | Mailpit | Mailpit interno | SES |
| Segredos | padrões do compose | `.env.prod` gerado | Secrets Manager |
