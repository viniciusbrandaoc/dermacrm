# Métricas de Engenharia de IA

Uma linha por fase, preenchida durante o trabalho (comando `/registrar`). Tempos em horas de relógio da sessão do agente. "Retrabalho" conta as vezes em que um teste, sensor ou revisão pegou erro do agente e ele precisou refazer. Tokens: o Claude Code não expõe o consumo por fase nesta sessão; fica em branco até haver medição.

| Fase | Estimado | Real | Sessões | PRs | Retrabalho | Testes e arquitetura | Hooks | Guardas | Build e ambiente | Revisor seg. | Revisor arq. | CI | Tokens |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 0 Harness e base | 3,0 h | 1,1 h | 1 | 1 | 12 | 7 | 2 | 1 | 7 | n/a | 4 (2 corrigidos) | pendente | n/d |
| 1 Núcleo de acesso | 4,0 h | 1,2 h | 1 | 1 | 14 | 9 | 1 | 0 | 3 | 14 (10 corrigidos) | (junto da fase 0) | verde (o e2e falhou 1 vez por limite do Maven Central) | n/d |
| 2 Pacientes e agenda (parcial: sem lembretes nem linha do tempo) | 3 h | 2 h | 1 | 1 | 15 | 9 | 1 | 1 | 4 | n/a | n/a | pendente | n/d |
| 3 Prontuário (sem PDFs nem laudos) | 3 h | 1,5 h | 1 | 1 | 2 | 1 | 1 | 0 | 0 | ver PR | n/a | pendente | n/d |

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

## Fase 1: o que cada sensor pegou

| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | Autorrevisão do agente | Exceção dentro da transação desfazia o contador de falhas: o bloqueio nunca aconteceria | Erro vira valor e é lançado depois do commit; teste de bloqueio |
| 2 | Autorrevisão do agente | `@Version` primitivo com UUID da aplicação: todo `save` viraria `merge` recusado pelo Hibernate 7 | Versão `Long` |
| 3 | `ddl-auto=validate` | `CHAR` na migration contra `VARCHAR` na entidade | `VARCHAR` |
| 4 | Flyway | `sed` do agente gerou `VARVARCHAR` | Corrigido; lição de regex com borda |
| 5 | PostgreSQL (teste de integração) | Segredo TOTP cifrado maior que a coluna | Coluna de 200 |
| 6 | Testcontainers | Limite de requisições lia propriedades que o `@ServiceConnection` não preenche | `DataRedisConnectionDetails` |
| 7 | `PermissoesIT` | 500 ao renomear sala para nome repetido | 409 `conflito-de-dados` no tratador |
| 8 | `PermissoesIT` | Três endpoints fora da matriz | Linhas acrescentadas |
| 9 | `PermissoesIT` | Correção nova (revogação por usuário) derrubou o token usado pelo próprio teste | Usuário alvo separado no `Cenario` |
| 10 | Compilador | `getContentAsString` sem `throws` (**repetido da fase 0**) | Armadilha na skill `qa-testes` |
| 11 | Compilador | Substituição de texto do agente não casou porque o hook já tinha reformatado o arquivo | Regex tolerante a quebra de linha |
| 12 | Hook de lint | `react-refresh/only-export-components` no momento da edição | Constantes em `lib/rotulos.ts` e `app/layout/menu.ts` |
| 13 | Prettier no CI (antecipado) | Arquivo e2e da fase 0 fora do padrão | Corrigido nas duas branches |
| 14 | Playwright | Seletor ambíguo (botão Editar tem o nome da sala) | `exact: true` |
| 15 | axe (Playwright) | Contraste 4,25:1 no aviso de sucesso e nome acessível sem o texto visível | Sem `richColors`; `aria-label` com o texto visível. Sensor passou a mostrar o elemento |
| 16 | Flyway (demo) | Checksum: o agente editou a V2 já aplicada na demo | Trigger movida para V3; V2 restaurada |
| 17 | Revisor de segurança | 2 altos, 6 médios, 6 baixos (ver ADR 007) | 10 corrigidos com teste; 4 riscos aceitos e registrados |
| 18 | Revisor de arquitetura | Raiz do módulo sem API pública, enum de domínio no DTO, regras de camada faltando, imagens sem versão | Regras de ArchUnit e versões fixadas; os dois primeiros entram na fase 2 |

Testes ao fim da fase 1: 192 no backend (cobertura de linhas 87%), 42 no frontend (93%), 10 cenários e2e com axe em desktop e tablet.

## Fase 2 (parcial: cadastro de pacientes)

| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | `PacientesIT` | MapStruct usou o método auxiliar `mascarar(String)` em todos os campos texto: o paciente inteiro saía mascarado e o banco recusava a UF com 3 caracteres | Helper fora do mapper; armadilha na skill `backend-spring` |
| 2 | `PermissoesIT` | 400 no lugar de 403: o Jackson 3 recusa `boolean` ausente num record | `Boolean` no DTO; armadilha na skill |
| 3 | `PacientesIT` | Busca com acento falhava por codificação dupla da URL no teste | `.param()` no MockMvc |
| 4 | Compilador e testes | Terceira vez que uma substituição de texto do agente não casou porque o hook já tinha reformatado a linha | Agora toda substituição confere a contagem |
| 5 | CI (e2e) | Maven Central devolveu 429 ao baixar o Maven dentro do build Docker no runner | Jar compilado no runner com cache; imagem só copia (`Dockerfile.pronto`) |
| 6 | docker compose | Interpolação na forma em linha do YAML quebrou o arquivo (pego antes de chegar ao CI) | Forma em bloco |
| 7 | Playwright | CEP fictício não existe no ViaCEP real; seletores ambíguos ("Número" e "Número da carteirinha") | CEP real no e2e; `exact: true` |
| 8 | Guarda global | Bloqueou um comando com `push` e `-f` (do docker compose) na mesma linha, lido como push forçado | Comandos separados |
| 9 | Limite de requisições (produto) | Rodar o e2e duas vezes seguidas estourou o limite de 10 logins por minuto: o controle funcionando | Esperar a janela; registrado no plano B da demo |

Testes com o cadastro de pacientes: 230 no backend, 54 no frontend, 12 cenários e2e com axe.

## Fase 2, agenda: o que cada sensor pegou
| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | Compilador | Campo novo no `Cenario` sem o parâmetro no construtor (substituição de texto que só casou em parte) | Parâmetro no construtor |
| 2 | Typecheck | FullCalendar 7 renomeou `slotLabelInterval` para `slotHeaderInterval` | Nome novo |
| 3 | Vitest | O cliente gerado manda a query dentro da URL, não em `params`; a busca com atraso de 300 ms ainda não tinha saído | Simulador lê a query da URL; teste espera a busca |
| 4 | axe (e2e) | Botão "Hoje" do FullCalendar com nome acessível "Esta semana" | `todayHint="Hoje"` |
| 5 | axe (e2e) | Botão destrutivo do shadcn com contraste 4:1 | Variante sólida, contraste 4,8:1 |
| 6 | axe (e2e) | Toast no meio da animação lido como contraste baixo | Verificador espera as animações finitas terminarem |
| 7 | Playwright | Execução que falhou no meio deixou agendamento ocupando a sala do sábado | Horário sorteado e duração de 10 min, que o seed não usa |
| 8 | Limite de requisições (produto) | A suíte e2e passou de 10 logins por minuto do mesmo IP | Teto configurável, padrão 10; só o e2e do CI sobe 60 |
| 9 | CI do PR #3 | Prettier recusou `Pacientes.test.tsx` | Formatado |

Testes com a agenda: 268 no backend (8 da agenda, inclusive 4 reservas simultâneas no mesmo horário com uma só aceita), 63 no frontend, 15 cenários e2e com axe.

## Fase 3: o que cada sensor pegou
| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | Vitest | Dois `role="alert"` na tela (alergia e erro do envio): o teste precisava do escopo do formulário | `within` no formulário |
| 2 | Hook de lint | Hook do React com nome fora do padrão (`usarDebounce`) | Renomeado (pego antes, na agenda) |

Testes com o prontuário: 338 no backend (10 de integração do prontuário com S3 real em Testcontainers, matriz de permissões com 233 casos, 5 do processador de imagem), 72 no frontend, 18 cenários e2e com axe.

