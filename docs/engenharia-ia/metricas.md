# Métricas de Engenharia de IA

Uma linha por fase, preenchida durante o trabalho (comando `/registrar`). Tempos em horas de relógio da sessão do agente. "Retrabalho" conta as vezes em que um teste, sensor ou revisão pegou erro do agente e ele precisou refazer. Tokens: o Claude Code não expõe o consumo por fase nesta sessão; fica em branco até haver medição.

| Fase | Estimado | Real | Sessões | PRs | Retrabalho | Testes e arquitetura | Hooks | Guardas | Build e ambiente | Revisor seg. | Revisor arq. | CI | Tokens |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 0 Harness e base | 3,0 h | 1,1 h | 1 | 1 | 12 | 7 | 2 | 1 | 7 | n/a | 4 (2 corrigidos) | pendente | n/d |
| 1 Núcleo de acesso | 4,0 h | 1,2 h | 1 | 1 | 14 | 9 | 1 | 0 | 3 | 14 (10 corrigidos) | (junto da fase 0) | verde (o e2e falhou 1 vez por limite do Maven Central) | n/d |
| 2 Pacientes e agenda (parcial: sem lembretes nem linha do tempo) | 3 h | 2 h | 1 | 1 | 15 | 9 | 1 | 1 | 4 | n/a | n/a | pendente | n/d |
| 3 Prontuário (sem PDFs nem laudos) | 3 h | 1,5 h | 1 | 1 | 2 | 1 | 1 | 0 | 0 | ver PR | n/a | pendente | n/d |
| 2 Lembretes, lista de espera e linha do tempo (PR #6) | n/d | 0,5 h (08:34 a 09:00) | 1 de 5 em paralelo | 1 | 5 | n/d | n/d | n/d | n/d | 0 alto; 2 médios e 3 baixos corrigidos | revisor: 4 baixos | verde | n/d |
| 3 Receita, atestado e laudo em PDF (PR #8) | n/d | 0,4 h (08:32 a 08:57) | 1 de 5 | 1 | 5 | n/d | n/d | n/d | n/d | 0 alto; 2 médios e 3 baixos corrigidos | n/a | verde | n/d |
| Identidade CEUB (PR #7) | n/d | 0,1 h (08:55 a 08:56) | 1 de 5 | 1 | 0 | n/d | n/d | n/d | 1 (CVE em cross-spawn) | n/a | n/a | verde | n/d |
| 4 Procedimentos, pacotes e termos (PR #9) | n/d | 0,3 h (08:58 a 09:17) | 1 de 5 | 1 | 5 | n/d | n/d | n/d | n/d | 0 alto; 3 médios e 2 baixos corrigidos | n/a | verde | n/d |
| 5 a 7 CRM, financeiro e painel (PR #11) | n/d | 0,5 h (09:16 a 09:47) | 3 de 5 | 1 | 7 | n/d | n/d | n/d | n/d | fase 6: 1 alto corrigido; fase 5: achados corrigidos (6 itens no commit) | n/a | pendente | n/d |
| 9 Hospedagem e operação (PR #10) | n/d | 1 h (08:48 a 09:59) | 1 de 5 | 1 | 4 | n/d | n/d | 1 (Trivy) | n/d | 1 alto e 1 médio corrigidos, baixos de HSTS e CSP | n/a | pendente | n/d |
| 8 e 10 LGPD, documentação e pendências (PR #12) | n/d | 1,5 h | 2 de 5 | 1 | 6 | n/d | n/d | 2 (push forçado; push e main no mesmo comando) | n/d | 2 altos corrigidos (exportação pelo administrador; anonimização de lead perdido) | n/a | verde | n/d |
| Fechamento: Resilience4j, demo, revisores, design e capturas (PRs #13 a #18) | n/d | 4 h | 1 com 3 agentes | 6 | 4 | n/d | n/d | 1 (push e main no mesmo comando) | 2 (build Docker travado; push grande com HTTP 408) | aprovado com ressalvas, corrigidas no #16 | aprovado com ressalvas, ADR 013 | verde (1 falha de rede do Maven, reexecutada) | n/d |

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


## Dia 03/12 (fases 2 a 9, em paralelo)

Cinco implementadores trabalharam em worktrees separadas no mesmo dia, por pedido do dono por causa do prazo da entrega (ver `workflows.md`). Os tempos acima vêm do `git log` das branches `claude/*` (primeiro e último commit de cada fase) e se sobrepõem: somados passariam de 3 horas, o relógio real foi de cerca de 1,5 hora. "Retrabalho" aqui é o número de achados de auditoria corrigidos, tirado das descrições dos PRs #6 a #11 e dos commits `fix`. Onde o PR não detalha a contagem, a coluna diz n/d. Tokens: não medidos.

| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | Auditor de segurança, fase 2 | Linha do tempo devolvia o prontuário inteiro; telefone e observação visíveis a quem só lê a lista de espera | Resumo das evoluções assinadas por rota própria com `log_acesso`; telefone mascarado |
| 2 | Auditor de segurança, documentos | Título do laudo na URL; endpoints por id sem checar o isolamento | Título fora da URL; isolamento coberto em `DocumentosIT` |
| 3 | Auditor de segurança, procedimentos | IP do termo vindo do cliente; registros mutáveis no banco; recepção lendo termos | IP validado no servidor; triggers; permissão `TERMO_LER` |
| 4 | Auditor de segurança, CRM | Simulação aberta a qualquer perfil; conversão de lead sem `PACIENTE_EDITAR`; leituras sem `PACIENTE_LER` | Simulação só em demo e com `LEAD_EDITAR` e `AGENDA_EDITAR`; permissões completadas |
| 5 | Auditor de segurança, financeiro (alto) | Cobrança de orçamento aceitava valor diferente do total; estorno deixava o pacote pago; token de demonstração previsível | Cobrança exige o total e só uma viva; estorno desfaz o pacote; token aleatório (`FinanceiroIT`) |
| 6 | Auditor de segurança, hospedagem (alto) | Senha da demo pública com o segundo fator desligado; IP real atrás do túnel; CSP larga | Senha gerada por instalação e recusa da padrão em `prod`; `CF-Connecting-IP` só da rede privada; CSP e HSTS mais estreitos |
| 7 | Teste de integração | Deadlock entre duas reservas simultâneas respondia 500 | Resposta 409 |
| 8 | npm audit | Alerta crítico em `cross-spawn` | `overrides` para a 7.1.2 |
| 9 | CI (Trivy) | Vulnerabilidade alta corrigível nas imagens bloqueia a entrega | Triagem pelo dono; a regra não foi afrouxada |
| 10 | Prettier no CI | Arquivo de cabeçalhos do nginx fora do padrão | Formatado |

Testes ao fim do dia: 719 execuções no backend (`./mvnw verify` na integração das fases 5 a 7) e 118 no frontend.

## Fechamento da entrega: o que cada sensor pegou

| # | Sensor | O que pegou | Correção |
|---|---|---|---|
| 1 | `revisor-seguranca` na `main` final | Administrador criava cobrança e editava orçamento; webhook sem limite próprio | Permissões do financeiro só no perfil Financeiro; limite de 30 por minuto por IP no webhook (#16) |
| 2 | Log de integração | `evento_processado` gravado com `clinica_id` nulo: `LeadCriado` publicado antes do flush | `saveAndFlush` no lead e no termo; teste em `RelacionamentoIT` (#16) |
| 3 | `revisor-arquitetura` | Divergências do documento espalhadas (cache, DLQ, Outbox) | ADR 013 reúne todas (#16) |
| 4 | e2e local | 429 no login com dois sistemas logando ao mesmo tempo | Rodar o e2e sozinho com `LIMITE_LOGIN=60` |
| 5 | Prettier | Formatou o `seguranca.inc` do nginx e quebrou a CSP | Arquivo restaurado e no `.prettierignore` |
| 6 | Conferência visual das capturas | Lista de pacientes capturada carregando; coluna do menu curta nas páginas longas | Captura espera a tabela; coluna do menu com altura total (#18) |

Testes no fim do dia (`/verificar` na `main`): 834 no backend com 93% de cobertura, 126 no frontend com 83%, e2e com axe 18 de 18.
