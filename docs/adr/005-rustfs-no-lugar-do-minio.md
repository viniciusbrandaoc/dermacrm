# ADR 005: RustFS no lugar do MinIO no ambiente local

* Status: aceito
* Data: 2026-11-26
* Diverge: seções 4.3 ("MinIO no ambiente local") e 9 (Docker Compose com MinIO)

**Contexto:** ao montar o `docker-compose.yml`, nenhuma imagem do MinIO pôde ser baixada: `minio/minio`, `minio/mc` e `quay.io/minio/*` não existem mais nos registros públicos (o projeto deixou de distribuir imagens da edição comunitária). O documento só exige um armazenamento local com a mesma API do S3.

**Decisão:** usar o RustFS (`rustfs/rustfs`, Apache 2.0, compatível com a API S3, com console web) no serviço `s3` do compose, e o `amazon/aws-cli` no `s3-init` para criar o bucket privado com versionamento. A aplicação fala só S3 (AWS SDK com endpoint configurável), então trocar por MinIO compilado, Garage ou o S3 real é só mudar `S3_ENDPOINT`.

**Alternativas:** compilar o MinIO a partir do código (build lento e sem manutenção da edição comunitária); Garage (sem console, configuração em arquivo); LocalStack (imagem não disponível sem conta).

**Consequências:** mesmo desenho lógico do documento. Console do armazenamento em `localhost:9001`. Se o MinIO voltar a publicar imagens, a troca é de uma linha.
