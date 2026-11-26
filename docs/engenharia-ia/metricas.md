# Métricas de Engenharia de IA

Uma linha por fase, preenchida durante o trabalho (comando `/registrar`). Tempos em horas de relógio da sessão do agente. "Retrabalho" conta as vezes em que um teste, sensor ou revisão pegou erro do agente e ele precisou refazer. Tokens: o Claude Code não expõe o consumo por fase nesta sessão; fica em branco até haver medição.

| Fase | Estimado | Real | Sessões | PRs | Retrabalho | Testes e arquitetura | Hooks | Guardas | Build e ambiente | Revisor seg. | Revisor arq. | CI | Tokens |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 0 Harness e base | 3,0 h | 1,4 h | 1 | 1 | 12 | 7 | 2 | 1 | 7 | n/a | ver PR | ver PR | n/d |

## Fase 0: o que cada sensor pegou

| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | Teste de integração (readiness) | `spring-boot-starter-amqp` no Boot 4.2 é AMQP 1.0 genérico; não havia RabbitMQ nem saúde dele. Primeiro diagnóstico do agente estava errado (escreveu um indicador próprio) | Trocado por `spring-boot-starter-rabbitmq`, indicador próprio apagado, armadilha no `backend/CLAUDE.md` |
| 2 | ArchUnit | Regras de camada sem classes para checar falhavam na base vazia | `allowEmptyShould(true)` nas regras que valem para código futuro |
| 3 | Teste de integração | Rota protegida respondia 403 em vez de 401 sem token | Ponto de entrada 401 na cadeia de segurança |
| 4 | JaCoCo 70% | Cobertura do backend em 47% | Testes do tratador de erros e da entidade base (99%) |
| 5 | Compilador | Exceção verificada não declarada em teste | Corrigido |
| 6 | Spotless | Palantir quebra no JDK 27 (API interna do javac) | Formatador Eclipse (ADR 006) |
| 7 | npm (peer deps) | ESLint 10 incompatível com jsx-a11y | ESLint 9 (ADR 006) |
| 8 | npm audit | CVE alta em js-yaml herdada do gerador de cliente | `overrides` (ADR 006) |
| 9 | Vitest | Mock do axios no lugar errado (o cliente gerado chama a instância, não `.request`) | Helper `simularApi` pelo adapter do axios |
| 10 | Vitest | jsdom sem `matchMedia` | Stub no setup |
| 11 | Vitest 70% | Cobertura do front em 57% | Testes de EstadoDaTela e PaginaInicial |
| 12 | docker compose | Imagens do MinIO não existem mais | RustFS (ADR 005) |
| 13 | Build da imagem web (tsc) | `nodenext` no tsconfig dos testes e2e | `bundler` |
| 14 | Ambiente | Porta 8080 ocupada por outro serviço da máquina | Portas do host configuráveis no compose |
| 15 | Medição dos hooks | ESLint (12 s) e Spotless (9,2 s) acima do limite de 10 s | Binários diretos, JVM com JIT reduzido, estouro vira checagem do CI |
| 16 | Hook (lint) | `any` proposital num arquivo de teste do hook | Hook devolveu o erro ao agente (exit 2) |
| 17 | Guarda global (`guarda.py`) | Push na `main`, cópia de `.env.example` e texto com comando de infraestrutura num heredoc | Push do commit inicial fica com o dono; `.env.example` é pendência do dono; texto longo vai pela ferramenta de escrita |

Como contar: cada item soma 1 na coluna do sensor que o pegou (Testes e arquitetura: 1, 2, 3, 4, 9, 10, 11; Hooks: 15, 16; Guardas: 17; Build e ambiente: 5, 6, 7, 8, 12, 13, 14). Retrabalho soma os itens em que algo que o agente já tinha feito precisou ser refeito: 1 a 7, 9, 10, 11, 13 e 15.
