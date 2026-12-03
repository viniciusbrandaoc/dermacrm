# Atalhos do DermaCRM. Rode `make` para ver a lista.
# O .env da raiz é opcional; sem ele valem os padrões locais do compose e do perfil "local".
COMPOSE := docker compose -f infra/docker/docker-compose.yml $(if $(wildcard .env),--env-file .env,)

.DEFAULT_GOAL := ajuda
.PHONY: ajuda infra up down logs api web test test-api test-web lint e2e api-client verificar observabilidade carga prod-up prod-down prod-logs

ajuda: ## Lista os comandos
	@grep -E '^[a-z-]+:.*## ' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  make %-11s %s\n", $$1, $$2}'

infra: ## Sobe só a infraestrutura (Postgres, Redis, RabbitMQ, S3 local, Mailpit)
	$(COMPOSE) up -d --wait postgres redis rabbitmq s3 mailpit
	$(COMPOSE) up s3-init

up: ## Sobe tudo em contêiner, inclusive api e web (demo)
	$(COMPOSE) --profile app up -d --build --wait

down: ## Derruba tudo (mantém os volumes)
	$(COMPOSE) --profile app --profile observabilidade down

logs: ## Acompanha os logs da api
	$(COMPOSE) --profile app logs -f api

api: ## Roda o backend na máquina (precisa de make infra)
	cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo

web: ## Roda o frontend na máquina (porta 5173)
	cd frontend && npm run dev

test: test-api test-web ## Todos os testes com cobertura mínima de 70%

test-api: ## Testes do backend (Testcontainers, Modulith, ArchUnit, JaCoCo)
	cd backend && ./mvnw -B verify

test-web: ## Testes do frontend (Vitest com cobertura)
	cd frontend && npm run test:cov

lint: ## Spotless no backend; ESLint, Prettier e tsc no frontend
	cd backend && ./mvnw -B -q spotless:check
	cd frontend && npm run lint && npm run format:check && npm run typecheck

e2e: ## Playwright com axe (precisa de make up)
	cd frontend && npx playwright test

api-client: ## Exporta o OpenAPI (via teste) e regenera o cliente do frontend
	cd backend && ./mvnw -B -q test -Dtest=AplicacaoIT -Djacoco.skip=true -Dsurefire.failIfNoSpecifiedTests=false
	cd frontend && npm run api:gerar

observabilidade: ## Sobe Prometheus (9091) e Grafana (3000); a api precisa estar de pé (make up)
	$(COMPOSE) --profile observabilidade up -d prometheus grafana

carga: ## Teste de carga k6 contra a api local (precisa de make up e do k6; ver docs/runbooks/carga.md)
	k6 run -e BASE_URL=$${BASE_URL:-http://localhost:5173} infra/carga/carga.js

PROD := docker compose -f infra/docker/docker-compose.prod.yml --env-file infra/docker/.env.prod

prod-up: ## Sobe a hospedagem de servidor único (Caddy, api e dados); gere antes os segredos
	@test -f infra/docker/.env.prod || { echo "Falta infra/docker/.env.prod: rode infra/docker/gerar-segredos.sh [dominio]"; exit 1; }
	$(PROD) up -d --build --wait

prod-down: ## Derruba a hospedagem de servidor único (mantém os volumes)
	$(PROD) down

prod-logs: ## Acompanha os logs da api e do Caddy em produção
	$(PROD) logs -f api caddy

verificar: lint test ## Conjunto completo de checagens locais
