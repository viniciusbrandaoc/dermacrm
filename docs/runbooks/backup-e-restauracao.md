# Runbook: backup e restauração do Postgres e do bucket

Vale para o compose local (`infra/docker/docker-compose.yml`) e para a hospedagem (`infra/docker/docker-compose.prod.yml`). No alvo AWS o backup é do RDS (35 dias, recuperação para um ponto no tempo) e o versionamento do S3 (documento de arquitetura, seção 8.1); este runbook cobre o servidor único.

Metas do documento: RPO de 15 minutos e RTO de 4 horas. No servidor único o RPO real é o intervalo entre backups: **faça pelo menos um por dia** e antes de qualquer atualização.

Os arquivos de backup contêm dado de paciente (fictício na demo, real em outro uso). Guarde fora do repositório, com permissão restrita (`chmod 600`).

## Variáveis dos comandos

```
# local
C="docker compose -f infra/docker/docker-compose.yml"
# hospedagem
C="docker compose -f infra/docker/docker-compose.prod.yml --env-file infra/docker/.env.prod"
```

O usuário do banco é `dermacrm` e o banco também (`DB_USER` no `.env.prod`).

## Backup do Postgres

```
$C exec -T postgres pg_dump -U dermacrm -Fc dermacrm > backup-$(date +%F).dump
```

`-Fc` gera o formato customizado, comprimido, que o `pg_restore` lê. Confira que o arquivo não está vazio: `ls -l backup-*.dump`.

## Restauração do Postgres

Em um ambiente de teste primeiro. Restaurar sobre um banco em uso apaga o que há nele.

1. Pare a API para ninguém gravar: `$C stop api`.
2. Recrie o banco vazio:
   ```
   $C exec -T postgres psql -U dermacrm -d postgres -c "DROP DATABASE dermacrm WITH (FORCE)"
   $C exec -T postgres psql -U dermacrm -d postgres -c "CREATE DATABASE dermacrm OWNER dermacrm"
   ```
3. Restaure: `$C exec -T postgres pg_restore -U dermacrm -d dermacrm --no-owner < backup-AAAA-MM-DD.dump`
4. Suba a API: `$C start api`. O Flyway confere as migrations; ele não reaplica as que já constam no histórico restaurado.
5. Valide: `curl -s http://localhost:8080/actuator/health/readiness` (na hospedagem, `curl -i http://localhost/api/v1/sistema/info`), entre com um usuário e abra um paciente e a agenda.

Os triggers que impedem apagar prontuário e `log_acesso` vêm no dump (são parte do esquema); o `pg_restore` os recria.

## Backup do bucket de fotos e documentos

O bucket (`dermacrm-arquivos`) é versionado: apagar ou sobrescrever um arquivo mantém a versão anterior. Mesmo assim, copie para fora do servidor. Com o cliente `aws` (ou o contêiner `amazon/aws-cli`) apontando para o RustFS:

```
docker run --rm --network <rede-do-compose> -v "$PWD/backup-bucket:/dados" \
  -e AWS_ACCESS_KEY_ID=<S3_ACCESS_KEY> -e AWS_SECRET_ACCESS_KEY=<S3_SECRET_KEY> -e AWS_DEFAULT_REGION=sa-east-1 \
  amazon/aws-cli --endpoint-url http://s3:9000 s3 sync s3://dermacrm-arquivos /dados
```

A rede do compose aparece em `docker network ls` (`dermacrm-prod_default` na hospedagem). As chaves vêm do `.env.prod`; no local são `dermacrm` e `dermacrm_local`.

Alternativa mais simples para o servidor único: copiar o volume do RustFS com o serviço parado (`$C stop s3`, `docker run --rm -v <volume>:/dados -v "$PWD":/saida alpine tar czf /saida/s3-$(date +%F).tgz -C /dados .`, `$C start s3`).

## Restauração do bucket

```
docker run --rm --network <rede-do-compose> -v "$PWD/backup-bucket:/dados" \
  -e AWS_ACCESS_KEY_ID=<S3_ACCESS_KEY> -e AWS_SECRET_ACCESS_KEY=<S3_SECRET_KEY> -e AWS_DEFAULT_REGION=sa-east-1 \
  amazon/aws-cli --endpoint-url http://s3:9000 s3 sync /dados s3://dermacrm-arquivos
```

Para recuperar um arquivo apagado por engano, liste as versões (`s3api list-object-versions`) e copie a versão desejada de volta.

Banco e bucket devem ser restaurados do mesmo momento: a tabela `foto_clinica` aponta para chaves do bucket. Se divergirem, a tela mostra a foto sem imagem; restaure o bucket mais recente.

## Teste de restauração

Uma vez por mês, restaure o último dump num ambiente de teste (`make up` em outra máquina ou pasta), confira que a API sobe e que um paciente com fotos abre, e anote o tempo gasto (documento, seção 8.1).

## Redis e filas

Não precisam de backup: o cache se reconstrói do banco e eventos pendentes ficam na tabela de Outbox (`event_publication`), que está no dump. Depois de restaurar, o Modulith reenvia na subida o que estava incompleto.
