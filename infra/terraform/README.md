# Terraform do DermaCRM (alvo AWS, sa-east-1)

Implementa a seção 7 do documento de arquitetura. **Nunca foi aplicado** e ninguém deve rodar `plan` ou `apply` sem a conta AWS e a aprovação de João Pedro ou Vinicius. Nenhum segredo literal: senhas do banco (gerenciada pelo RDS), Redis e RabbitMQ são geradas e ficam no Secrets Manager; as chaves JWT e de cifra são criadas vazias e preenchidas à mão.

## Módulos

| Módulo | Cria |
| --- | --- |
| `modulos/rede` | VPC com 2 zonas, sub-redes públicas e privadas, NAT por zona, security groups |
| `modulos/dados` | RDS PostgreSQL 17 Multi AZ (backup 35 dias), ElastiCache Redis, Amazon MQ RabbitMQ |
| `modulos/armazenamento` | S3 privado versionado das fotos e S3 da SPA |
| `modulos/aplicacao` | ECR, ECS Fargate (2 a 6 tarefas, CPU 70%), ALB com ACM, Secrets Manager, CloudWatch Logs e alarmes |
| `modulos/entrega` | CloudFront (SPA e `/api/*`), ACM em us-east-1, Route 53 |

A API publica a porta 8080 (tráfego) e a 9090 (gestão: health e Prometheus). Só o ALB alcança as duas, e o health check do ALB usa a 9090.

## Validar sem credencial

```
cd infra/terraform
terraform fmt -recursive
terraform init -backend=false
terraform validate
```

## Primeira subida (por uma pessoa)

1. `terraform init -backend-config=...` com o bucket de estado, depois `plan -var-file=ambientes/<amb>.tfvars -var tag_imagem_api=<sha>`.
2. Preencher os segredos listados em `segredos_a_preencher` (`aws secretsmanager put-secret-value`).
3. Criar o papel OIDC do GitHub e as variáveis do repositório dos workflows `deploy-*.yml` (ver comentários neles).
