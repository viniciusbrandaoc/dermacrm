# O harness do DermaCRM

Harness Engineering: montar, antes do código, o ambiente que faz o agente acertar sozinho. Contexto certo, regras que se verificam sozinhas, ferramentas e laços de retorno rápidos. Cada peça abaixo tem o motivo e um caso real em que ela evitou ou pegou um erro (números de `metricas.md`).

## 1. Contexto

| Peça | Por que existe | Caso real |
|---|---|---|
| `CLAUDE.md` da raiz (menos de 150 linhas) | Uma sessão nova entende produto, regras, comandos e fluxo sem ler o projeto inteiro | Base de toda sessão; aponta para documentos em vez de copiar |
| `backend/CLAUDE.md`, `frontend/CLAUDE.md` | Convenções e armadilhas de cada lado, só quando se trabalha nele | Armadilhas do Boot 4.2 (starter do RabbitMQ, Jackson 3, Testcontainers 2) registradas depois do item 1 de `metricas.md` |
| Skills em `.claude/skills/` | Conhecimento detalhado carregado só quando o assunto aparece, sem inflar o contexto | `seguranca-lgpd` traz o checklist que o `revisor-seguranca` usa |
| Documento de arquitetura em Markdown | Fonte de verdade legível pelo agente | Toda divergência vira ADR (005 e 006 nesta fase) |
| Cerebro (`~/Cerebro/02 Projetos/DermaCRM`) | Memória entre sessões: decisões, status, lições | Plano da sessão 1 gravado antes do código |

## 2. Sensores (laços de retorno)

| Sensor | Onde | Tempo | Caso real |
|---|---|---|---|
| `ModularidadeTest` (Spring Modulith) | todo `./mvnw verify` | segundos | Garante os 8 módulos do documento e as fronteiras |
| `ArquiteturaTest` (ArchUnit) | todo `./mvnw verify` | menos de 1 s | Camadas: controller sem repository, domínio sem web |
| Testes de integração com Testcontainers | `./mvnw verify` | cerca de 1 min | Pegou o starter errado do RabbitMQ (item 1) e o 403 no lugar de 401 (item 3) |
| JaCoCo e Vitest com mínimo de 70% | `verify` e `test:cov` | junto dos testes | Pegou cobertura de 47% e 57% (itens 4 e 11) |
| Contrato OpenAPI versionado | CI | segundos | Falha se a API mudou sem regenerar `docs/api/openapi.json` |
| Playwright com axe | `make e2e` e CI | segundos | Pegou contraste 4,25:1 e nome acessível errado (fase 1, item 15); a mensagem passou a apontar o elemento |
| `PermissoesIT` (perfil × endpoint) | `./mvnw verify` | segundos | Achou um 500 real e endpoints fora da matriz (fase 1, itens 7 e 8) |
| `EndpointsProtegidosTest` | `./mvnw verify` | menos de 1 s | Endpoint sem `@PreAuthorize` falha o build |
| `IsolamentoEntreClinicasIT` | `./mvnw verify` | segundos | Clínica A não lê nem altera nada da B |
| npm audit, OWASP Dependency Check, gitleaks | CI | minutos | npm audit pegou CVE alta em js-yaml (item 8) |

## 3. Guardas (hooks e permissões)

| Guarda | O que faz | Caso real |
|---|---|---|
| `proteger.py` (antes de editar) | Bloqueia `docs/arquitetura/`, `.env*` e migration que já está na `main` | Testado com os três casos; bloqueia com motivo que o agente lê |
| `formatar.sh` (depois de editar) | Spotless só no arquivo Java; Prettier e ESLint só no arquivo TS | Devolveu ao agente um `any` proibido (fase 0, item 16) e o aviso de fast refresh na hora da edição (fase 1, item 12). Medido: 7 a 8 s; estouro de 9 s vira checagem do CI |
| `permissions` em `.claude/settings.json` | Libera build, teste e git do dia a dia; nega force push, push e merge na `main`, `reset --hard`, `terraform apply`, leitura de `.env` | Somado à guarda global do dono, que bloqueou o push do commit inicial (item 17) |
| Guarda global `~/.claude/hooks/guarda.py` | Camada do dono, vale em todos os projetos | Bloqueou push na `main` e cópia de arquivo de segredos |

## 4. Ferramentas e fluxo

| Peça | Uso |
|---|---|
| `Makefile` | Um comando por ação: `infra`, `up`, `api`, `web`, `test`, `lint`, `e2e`, `api-client`, `verificar` |
| `/fase`, `/verificar`, `/pr`, `/registrar` | Abrir fase, checar tudo, abrir PR no formato, registrar métricas e Cerebro |
| `revisor-seguranca`, `revisor-arquitetura`, `pesquisa` | Subagentes só de leitura, usados nos casos de `workflows.md`. Na fase 1 o revisor de segurança achou 2 altos e 6 médios que os testes não pegavam (Bearer vencido no refresh, corrida no refresh, perfil demo numa staging) |
| `TestDermaCrmApplication` | Sobe a API com a infraestrutura em Testcontainers, sem compose |
| Cliente gerado (`@hey-api/openapi-ts`) | Front nunca escreve chamada HTTP à mão; contrato quebrado vira erro de tipo |

## 5. O que o harness pegou em 03/12

| Camada | O que pegou | Efeito |
|---|---|---|
| Guarda global do dono (`~/.claude/hooks/guarda.py`) | Tentativa de push forçado; tentativa de merge na `main`; escrita em arquivo `.env` | Bloqueou com motivo. O agente seguiu pelo caminho permitido: pendência anotada no PR em vez do arquivo de exemplo das variáveis (PR #10) |
| Classificador de permissões | Tentativa de afrouxar o Trivy no CI para passar a esteira | Bloqueado. A vulnerabilidade alta corrigível segue reprovando; a triagem é do dono |
| `proteger.py` | Edição de migration já na `main` e de `docs/arquitetura/` | Bloqueou; novas mudanças viraram migrations novas (V8 a V12) e ADR |
| `auditor-seguranca`, fase 6 | 1 alto: cobrança de orçamento com valor diferente do total, estorno que deixava o pacote pago, token de demonstração previsível | Corrigido com teste em `FinanceiroIT` antes do PR |
| `auditor-seguranca`, hospedagem | 1 alto: senha da demo pública com o segundo fator desligado, mais 1 médio (IP atrás do túnel) e baixos de HSTS e CSP | Senha gerada por instalação, recusa da senha padrão em `prod`, `CF-Connecting-IP` só da rede privada |
| `auditor-seguranca`, fases 2, 3 e 4 | 7 médios no total e 8 baixos | Corrigidos com teste |
| Testes de arquitetura e de permissão | `PermissoesIT.todoEndpointDaApiEstaNaMatriz` obriga linha para endpoint novo; `ModularidadeTest` e `EndpointsProtegidosTest` seguraram as fronteiras com cinco frentes mexendo ao mesmo tempo | Nenhuma violação chegou ao PR |
| CI | Contrato OpenAPI desatualizado e Prettier fora do padrão | Regenerado e formatado |

Lição que virou regra: com paralelismo, cada frente tem um dono por arquivo de contrato e por número de migration; o integrador é quem regenera `docs/api/openapi.json`.
