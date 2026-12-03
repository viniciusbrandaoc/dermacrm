# Runbook: subir o ambiente

Para quem nunca viu o projeto. Três formas, da mais simples à hospedada.

## 1. Demo completa em contêiner (`make up`)

Requisitos: Docker com Compose v2 e `make`.

1. `git clone https://github.com/Jpsoupa1/dermacrm.git && cd dermacrm`
2. `make up`. Constrói a API e a SPA e sobe Postgres, Redis, RabbitMQ, RustFS (S3), Mailpit, `api` e `web`. Espera todos ficarem saudáveis.
3. Abra http://localhost:5173 e entre com um usuário do README (senha local `DermaDemo2026`).
4. Confira a saúde: `curl -s http://localhost:8080/actuator/health/readiness` deve responder `{"status":"UP"}`.
5. `make logs` acompanha a API. `make down` derruba tudo e mantém os volumes (dados). Para zerar os dados: `docker compose -f infra/docker/docker-compose.yml --profile app down -v`.

Porta ocupada: `API_PORTA=8081 WEB_PORTA=5174 make up`.

## 2. Desenvolvimento (infra em contêiner, código na máquina)

Requisitos: JDK 21 ou superior, Node 22 ou superior, Docker.

1. `make infra`: só os serviços de apoio.
2. `make api` em um terminal (porta 8080, perfis `local` e `demo`, com o seed fictício).
3. `make web` em outro (porta 5173; `/api` vai para o backend).
4. `make verificar` antes de abrir PR.

## 3. Hospedagem em servidor único

Veja `docs/runbooks/hospedar.md`: gerar os segredos com `infra/docker/gerar-segredos.sh`, `make prod-up`, domínio e HTTPS.

## Observabilidade local

`make observabilidade` sobe Prometheus (http://localhost:9091) e Grafana (http://localhost:3000). A API precisa estar de pé.

## Se algo não sobe

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| `bind: address already in use` | Porta do host ocupada | Troque a porta (`API_PORTA`, `WEB_PORTA`, `POSTGRES_PORTA`...) |
| API reinicia sem parar | Postgres ainda não saudável, ou migration falhando | `make logs`; leia a primeira exceção, não a última |
| Tela de login responde 429 | Limite de tentativas por IP | Espere um minuto |
| Login de médico pede segundo fator | Esperado no local | Cadastre a chave do README no app autenticador |
| Foto não abre | URL assinada vence em 5 minutos | Recarregue a tela |
| `make prod-up` recusa subir | Variável vazia no `.env.prod` | Gere de novo os segredos (`rotacao-de-segredos.md`) |
