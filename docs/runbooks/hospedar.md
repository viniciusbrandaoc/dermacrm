# Runbook: hospedar em um servidor único

Sobe o DermaCRM inteiro (Caddy, API, PostgreSQL, Redis, RabbitMQ, RustFS e Mailpit) numa VM Linux com Docker, com o seed fictício da demo. Só o Caddy publica portas (80 e 443); os outros serviços ficam na rede interna do compose. Nunca coloque dado real de paciente nesse ambiente.

## Requisitos

VM com 2 vCPU e 4 GB de RAM, Docker com o plugin Compose, `make`, `openssl` e `git`.

## Subir

1. `git clone <repositório> && cd dermacrm`
2. Gere os segredos (cria `infra/docker/.env.prod`, permissão 600, fora do git):
   * com domínio: `infra/docker/gerar-segredos.sh dermacrm.exemplo.com.br`
   * sem domínio, por IP: `infra/docker/gerar-segredos.sh "" http://IP_DO_SERVIDOR`
3. `make prod-up` (o primeiro build leva alguns minutos).
4. Teste: `curl -i http://localhost/api/v1/sistema/info` deve devolver 200 com os cabeçalhos de segurança.
5. Logs: `make prod-logs`. Parar: `make prod-down`.

Os emails dos usuários da demo estão no README. A senha de todos NÃO é a do README: o script a gera e a mostra uma única vez no terminal (fica em `DEMO_SENHA` no `.env.prod`). Entregue ao professor por fora do repositório. A API em `prod` recusa subir com a senha padrão. Como o segundo fator está desligado nessa hospedagem, a senha é a única proteção: use só o seed fictício. A API não sobe se faltar segredo: o compose recusa variável vazia.

## Domínio e HTTPS

Aponte um registro `A` do domínio para o IP da VM e libere as portas 80 e 443 no firewall. Com `DOMINIO` preenchido o Caddy obtém e renova o certificado sozinho. Sem domínio o sistema responde em HTTP na porta 80 e o cookie de refresh não é marcado como seguro (`COOKIE_SEGURO=false`, gerado pelo script); é aceitável só para demonstração.

## Variáveis (`infra/docker/.env.prod`)

`DOMINIO`, `URL_FRONTEND`, `S3_ENDPOINT_PUBLICO` (a mesma URL pública, porque as fotos são servidas pelo Caddy em `/<bucket>/...`), `COOKIE_SEGURO`, `DEMO_SENHA`, `VIACEP`, `DB_USER`, `DB_PASSWORD`, `REDIS_PASSWORD`, `RABBITMQ_USER`, `RABBITMQ_PASSWORD`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET`, `JWT_CHAVE_PRIVADA`, `JWT_CHAVE_PUBLICA` (Base64 em uma linha), `CHAVE_CIFRA`, `CHAVE_HASH`. Tudo é gerado pelo script; não reutilize valores de outro ambiente.

## Alternativa: expor a máquina local com Cloudflare Tunnel

Sem VM nem domínio próprio, a máquina que roda `make prod-up` pode ser exposta por um túnel:

1. `infra/docker/gerar-segredos.sh "" https://SEU-SUBDOMINIO.trycloudflare.com` não conhece a URL antes de abrir o túnel. Por isso, abra o túnel primeiro: `cloudflared tunnel --url http://localhost:80` e copie a URL `https://...trycloudflare.com` que ele imprime.
2. Rode o script informando domínio vazio e essa URL, depois edite `.env.prod`: `COOKIE_SEGURO=true` (o navegador fala HTTPS com a Cloudflare) e acrescente `ATRAS_DE_CLOUDFLARE=true`, e rode `make prod-up`. Sem essa variável todo cliente chegaria com o mesmo IP e o limite de tentativas por IP viraria global; com ela o Caddy usa o cabeçalho `CF-Connecting-IP`, aceito só de conexões vindas da rede privada do Docker (o túnel).
3. Compartilhe a URL. Ela muda a cada vez que o túnel reinicia; para URL fixa use um túnel nomeado da Cloudflare com um domínio seu.

O túnel expõe a máquina pessoal: use só com o seed fictício e derrube com `Ctrl+C` e `make prod-down` ao terminar.

## Atualizar

`git pull && make prod-up` reconstrói e recria só o que mudou. Os volumes (banco, fotos, certificados) são mantidos.

## Backup mínimo

`docker compose -f infra/docker/docker-compose.prod.yml --env-file infra/docker/.env.prod exec postgres pg_dump -U dermacrm dermacrm > backup.sql`. O arquivo contém dados; guarde fora do repositório.
