# DermaCRM: montar o harness, construir a aplicação e entregar documentação e apresentação

Você vai construir o DermaCRM, um CRM médico para clínicas dermatológicas, seguindo o documento de arquitetura aprovado. O trabalho tem três entregas: a aplicação funcionando, a documentação completa e uma apresentação que mostra como o sistema funciona e como ele foi feito com Engenharia de IA e Harness Engineering. Trabalhe sozinho até o fim de cada fase. Só preciso aprovar o merge na `main`.

Se a skill `/planejar` estiver disponível, rode ela primeiro com este documento como entrada e siga o plano que ela gerar. Se não estiver, siga este documento como plano.

## 1. O produto em uma página

Aplicação web para clínicas dermatológicas de pequeno e médio porte, com uma ou mais unidades, cobrindo dermatologia clínica, cirúrgica e estética. Usuários: dermatologistas, enfermagem e equipe técnica, recepção, financeiro e gestão. O paciente não acessa o sistema na v1; ele recebe e responde mensagens por WhatsApp e email.

Módulos da v1: Pacientes, Agenda, Prontuário Eletrônico Dermatológico (com mapa corporal de lesões e fotos comparativas), Procedimentos e Pacotes, Relacionamento (CRM), Financeiro básico, Administração, Relatórios e painel gerencial, e Notificações.

Fora da v1 (não construa): faturamento TISS, telemedicina, app nativo, portal do paciente, estoque completo, nota fiscal. Memed e Google Calendar são opcionais e ficam para o fim, se sobrar tempo.

Regras de produto que nunca mudam:

* **Dado de saúde é dado sensível (LGPD art. 11).** Prontuário nunca é apagado fisicamente, todo acesso a dado clínico é auditado, fotos ficam em bucket privado com URL assinada de 5 minutos e sem EXIF.
* **A decisão de acesso é sempre do backend.** O frontend só esconde botões para melhorar a experiência.
* **Toda consulta é filtrada pela clínica do usuário.** Uma clínica nunca vê dado de outra.
* **Nenhum dado real de paciente** em desenvolvimento, testes, capturas ou apresentação. Só dados fictícios gerados pelo seed.

## 2. Fonte de verdade

Você está na pasta `~/Projetos/dermacrm`. Nela estão `Documento_de_Arquitetura_DermaCRM_v1.docx` e este prompt (`PROMPT_DERMACRM.md`).

1. Converta o documento para Markdown com `pandoc` em `docs/arquitetura/documento-arquitetura-v1.md`, extraindo as imagens para `docs/arquitetura/media/`. Mantenha o `.docx` original em `docs/arquitetura/original/`.
2. Leia o documento inteiro antes de escrever qualquer código. As seções 3 a 10 são obrigatórias: estilo arquitetural, stack, modelo de dados, fluxos, eventos, segurança, cache, ambientes e ADRs.
3. O documento é só leitura. Se a implementação precisar divergir dele (versão de biblioteca que não existe, decisão que não fecha), não edite o documento: registre um novo ADR em `docs/adr/` explicando o motivo e liste no relatório.
4. Se algum detalhe não estiver no documento, escolha o que segue a arquitetura, implemente e registre como decisão sua. Não pare para perguntar, a não ser em algo que não dá para desfazer.

Antes de usar qualquer biblioteca, confira a documentação atual pelo Context7. Atenção especial a Spring Boot 4, Spring Modulith, Spring Security, springdoc, Testcontainers, React 19, TanStack Query, shadcn/ui, Tailwind e FullCalendar: versões e APIs mudam, e o que você lembra pode estar desatualizado.

## 3. Cerebro

Este projeto entra no Cerebro como os outros.

1. Localize o vault do Cerebro pela configuração que você já usa nas outras sessões. Leia as notas de forma de trabalho, da Orquestra e os padrões do UPick antes de começar.
2. Crie a área `DermaCRM` no vault com: visão geral do projeto (link para o repositório), equipe (João Pedro e Vinicius Brandão de Carvalho), status por fase, decisões (um resumo de cada ADR com link), lições aprendidas e métricas de Engenharia de IA (seção 6).
3. Registre cada sessão no Cerebro, como de costume: o que foi feito, onde parou, o que precisa de decisão minha.
4. O repositório é a fonte de verdade do código e da documentação técnica. O Cerebro guarda o contexto, as decisões e o histórico. Não duplique documentos inteiros; use resumo e link.

## 4. Repositório

1. Rode `git init` com a branch `main`. Mova este prompt para `docs/prompt-inicial.md`.
2. Crie o repositório privado com `gh repo create Jpsoupa1/dermacrm --private --source . --remote origin`.
3. O único commit direto na `main` é o inicial: `README.md`, `.gitignore`, `CLAUDE.md`, `docs/arquitetura/` e `docs/prompt-inicial.md`. Mensagem: `chore: documento de arquitetura e base do repositório`.
4. Todo o resto vai em branch e Pull Request. Nunca faça merge na `main`; quem aprova sou eu ou o Vinicius.
5. Se o plano do GitHub permitir, proteja a `main` exigindo PR, CI verde e uma revisão.
6. Se o Linear estiver conectado, crie o projeto DermaCRM (separado do UPick) com uma issue por fase e uma subissue por entrega de cada fase.

Estrutura do monorepo:

```
backend/          API Spring Boot (Maven), um pacote por módulo de domínio
frontend/         SPA React com Vite
infra/
  docker/         docker-compose.yml do ambiente local e de demonstração
  terraform/      alvo de produção na AWS (fase 9)
  observabilidade/  Prometheus, Grafana (painéis e alertas)
docs/
  arquitetura/    documento original e diagramas C4
  adr/            decisões, começando pelas ADR 001 a 003 do documento
  api/            contrato OpenAPI exportado
  runbooks/       subir o ambiente, backup e restauração, incidentes
  manual/         manual do usuário por perfil
  engenharia-ia/  como o sistema foi construído (seção 6)
  apresentacao/   roteiro, slides e roteiro da demonstração
.claude/          o harness (seção 5)
```

## 5. Fase 0 primeiro: o harness

Harness Engineering aqui significa construir, antes do código, o ambiente que faz o agente acertar sozinho: contexto certo, regras que se verificam, ferramentas e laços de retorno rápidos. O harness também é parte da entrega e vai ser mostrado na apresentação.

### 5.1 Contexto

* `CLAUDE.md` na raiz, curto (até 150 linhas): o que é o produto, regras que nunca mudam, estrutura, comandos (subir ambiente, testar, rodar lint), fluxo de branch e PR, e onde está cada coisa. Aponte para os documentos em vez de copiar.
* `backend/CLAUDE.md` e `frontend/CLAUDE.md` com as convenções de cada lado.
* Skills do projeto em `.claude/skills/`, cada uma com `SKILL.md` curto e objetivo, carregadas só quando o assunto aparece:
  * `dermacrm-dominio`: entidades, status do agendamento, regras de pacote, campanhas de retorno, glossário.
  * `backend-spring`: módulos, camadas (controller, service, repository, domain), DTOs com MapStruct, Problem Details, Outbox, eventos, Resilience4j, padrão de adaptador para integrações.
  * `frontend-react`: pastas, TanStack Query, Zustand, formulários com React Hook Form e Zod, cliente gerado do OpenAPI, estados de carregamento, vazio e erro.
  * `seguranca-lgpd`: RBAC, filtro por clínica, criptografia de CPF com hash de busca, auditoria, upload, fotos, logs mascarados, checklist OWASP.
  * `qa-testes`: pirâmide de testes, Testcontainers, testes de módulo, testes de permissão, Playwright com axe, dados fictícios.
  * Se as skills do UPick (`seguranca`, `qa-testing`, `frontend-dev`, `debugging-workflow`) estiverem disponíveis, use como referência de nível de detalhe e troque Supabase pelo stack deste projeto.

### 5.2 Sensores e guardas (laços de retorno)

* **Testes de arquitetura:** `ApplicationModules.verify()` do Spring Modulith falhando o build se um módulo acessar o interno de outro. Complete com ArchUnit para as regras de camada (controller não chama repository, domain não depende de Spring Web).
* **Hooks do Claude Code** em `.claude/settings.json`, sempre rápidos (cada um abaixo de 10 s; se passar disso, vira etapa de CI):
  * Depois de editar arquivo Java: formatação com Spotless só no arquivo alterado.
  * Depois de editar arquivo TS ou TSX: Prettier e ESLint só no arquivo alterado.
  * Antes de editar: bloquear escrita em `docs/arquitetura/`, em `.env*` e em migrations Flyway já aplicadas na `main` (migration nova sempre, nunca editar antiga).
* **Permissões:** liberar os comandos de build, teste e git do dia a dia; negar `git push --force`, `git push` para `main`, comandos destrutivos fora do repositório e leitura de `.env`.
* **Comandos do projeto** em `.claude/commands/`: `/fase` (abre a próxima fase: branch, issue, plano curto), `/verificar` (roda o conjunto completo de checagens locais e resume o resultado), `/pr` (abre o PR no formato da seção 10), `/registrar` (atualiza o Cerebro e as métricas da seção 6).

### 5.3 Quando usar cada tipo de workflow

Não orquestre tudo. O padrão é **um agente só**, trabalhando em sequência com os testes como retorno. Use subagentes apenas nestes casos, cada um definido em `.claude/agents/`:

* `revisor-seguranca`: revisa o diff de cada PR que toque autenticação, prontuário, fotos, pagamentos ou webhooks. Só lê e aponta; não edita.
* `revisor-arquitetura`: confere fronteiras de módulo, eventos e aderência ao documento no fim de cada fase.
* `pesquisa`: investiga uma dúvida de biblioteca ou API externa quando a resposta exige ler muita documentação, devolvendo só a conclusão.
* Tarefas paralelas só quando forem realmente independentes (por exemplo, frontend de uma tela enquanto o backend de outro módulo já está pronto e com contrato fechado).

Registre em `docs/engenharia-ia/workflows.md` a regra acima e cada vez que precisou fugir dela, com o motivo.

### 5.4 Base técnica da fase 0 (`fase-0-harness-base`)

* Backend: projeto Maven com Java 21 e Spring Boot 4, os oito módulos vazios com `package-info.java`, Actuator, springdoc, Flyway, Testcontainers configurado e um teste de módulos verde.
* Frontend: Vite, React 19, TypeScript estrito, Tailwind com shadcn/ui, React Router, TanStack Query, Zustand, ESLint, Prettier, Vitest, Playwright com `@axe-core/playwright`.
* `infra/docker/docker-compose.yml` com PostgreSQL 17, Redis, RabbitMQ, MinIO e Mailpit; `.env.example` sem valores reais.
* CI no GitHub Actions: lint, testes unitários e de integração com Testcontainers, cobertura mínima de 70% (JaCoCo e Vitest), build, gitleaks, OWASP Dependency Check e `npm audit --audit-level=high`. SonarCloud e Trivy entram na fase 9.
* Logs em JSON com identificador de correlação por requisição desde o primeiro endpoint.
* **Pronto quando:** `docker compose up` sobe tudo em uma máquina limpa seguindo só o README, CI verde, teste de módulos verde, hooks funcionando, e uma sessão nova do Claude Code consegue explicar o projeto e os comandos só lendo o `CLAUDE.md`.

## 6. Engenharia de IA: medir e documentar como foi feito

O "como foi feito" da apresentação sai daqui, então registre durante o trabalho, não no fim.

* `docs/engenharia-ia/metricas.md`: uma linha por fase com tempo estimado, tempo real, número de sessões, PRs, retrabalho (quantas vezes um teste ou revisão pegou erro do agente), falhas pegas por cada sensor (testes de módulo, hooks, revisor de segurança, CI) e consumo aproximado de tokens, se disponível.
* `docs/engenharia-ia/harness.md`: cada peça do harness, por que existe e um exemplo real em que ela evitou um erro.
* `docs/engenharia-ia/diario.md`: decisões, erros do agente e como o harness foi ajustado depois de cada um. Quando um erro se repetir, a correção vai para uma skill, hook ou teste, não só para o código.
* `docs/engenharia-ia/workflows.md`: conforme a seção 5.3.
* Se uma fase passar de duas vezes o tempo estimado, pare, anote a causa provável no diário (contexto grande demais, hook lento, subagente desnecessário, plano vago) e ajuste o harness antes de seguir.

## 7. Regras de implementação que não mudam

1. **Monolito modular.** Módulos: `pacientes`, `agenda`, `prontuario`, `procedimentos`, `relacionamento`, `financeiro`, `administracao`, `notificacoes`. Cada um expõe só interface pública de serviço e eventos.
2. **Comunicação entre módulos** por chamada de serviço público quando precisa ser na mesma transação, e por evento de domínio quando pode ser assíncrona. Eventos publicados pelo padrão Outbox; consumidores idempotentes, 3 retentativas com espera crescente e DLQ.
3. **API REST em `/api/v1`**, OpenAPI 3, erros em Problem Details (RFC 7807) com os códigos 400, 401, 403, 404, 409 e 422 do documento. O cliente do frontend é gerado do contrato, nunca escrito à mão.
4. **Autenticação** conforme a seção 6.1 do documento: JWT RS256 de 15 min, refresh de 7 dias em cookie HttpOnly, Secure e SameSite Strict com rotação, revogação no Redis, BCrypt, TOTP para médicos e administradores, bloqueio após 5 tentativas.
5. **Autorização** com `@PreAuthorize` em todo endpoint e filtro por clínica em toda consulta. Cada endpoint tem teste de permissão para cada perfil, inclusive os casos negados.
6. **Dados:** UUID, colunas de criação e atualização, exclusão lógica para dado clínico, CPF criptografado na aplicação com hash separado para busca, binários só no S3 (MinIO local) com metadados no banco, anamnese configurável em JSONB, Hibernate Envers e tabela `log_acesso` para o prontuário.
7. **Integrações atrás de adaptador:** WhatsApp Cloud API, Amazon SES, ViaCEP, Asaas e S3. Cada uma tem implementação falsa para desenvolvimento, testes e demonstração (WhatsApp falso grava a mensagem e permite simular a resposta do paciente; SES vira Mailpit; Asaas falso simula o webhook de pagamento). Timeout, retentativa e circuit breaker com Resilience4j. Webhooks validados por assinatura e idempotentes.
8. **Uploads:** só JPEG, PNG, HEIC e PDF, validados pelo tipo real do arquivo, até 20 MB. Fotos vão direto para o bucket por URL assinada; o evento `FotoEnviada` gera miniatura e remove EXIF.
9. **Logs sem dado clínico.** CPF e telefone sempre mascarados.
10. **Cache só onde o documento manda** (catálogo, profissionais, salas, convênios com TTL de 10 min; disponibilidade da agenda com 60 s). Prontuário e fotos nunca em cache compartilhado.
11. **Frontend:** estados de carregamento, vazio e erro em toda tela com dados; WCAG 2.1 AA (contraste, foco visível, rótulos, teclado), Playwright com axe sem violações; uso confortável em computador e tablet.
12. **Domínio em português no código,** como no documento: `Paciente`, `Agendamento`, `Atendimento`, `Evolucao`, `Lesao`, `FotoClinica`, `Pacote`, `SessaoPacote`, `AplicacaoProduto`, `TermoConsentimento`, `Lead`, `Campanha`, `Orcamento`, `Pagamento`, `LogAcesso`. Termos técnicos genéricos podem ficar em inglês.
13. **Seed de demonstração** (`backend/src/main/resources/db/seed/` ou perfil `demo`): uma clínica com duas unidades, um usuário por perfil, profissionais, salas, um laser, catálogo de procedimentos, 40 pacientes fictícios, agenda de duas semanas, pacotes, lesões com fotos ilustrativas geradas (nunca fotos reais de pele de pessoas), leads e pagamentos. Credenciais da demo só no README e no `.env.example`.

## 8. Fases

Cada fase é uma branch e um PR. Se o PR anterior ainda não foi aprovado, crie a branch seguinte a partir dele e aponte o novo PR para a branch anterior. Cada fase entrega backend, frontend, testes e a parte da documentação correspondente juntos.

### Fase 0: harness e base (`fase-0-harness-base`)

Seção 5.

### Fase 1: núcleo de acesso (`fase-1-acesso`)

* Administração: clínica, unidades, salas, equipamentos, usuários, perfis e parâmetros.
* Login, refresh com rotação, logout, TOTP, bloqueio por tentativas, recuperação de senha por email (Mailpit), limite de requisições com Bucket4j e Redis.
* RBAC com os cinco perfis do documento e filtro por clínica aplicado de forma central.
* Auditoria: Envers e `log_acesso` prontos para os módulos seguintes.
* Frontend: login, shell com menu por perfil, rotas protegidas, telas de administração.
* **Pronto quando:** testes de permissão cobrem cada perfil em cada endpoint, inclusive negados; teste prova que a clínica A não lê nada da clínica B; revisor de segurança sem pendência crítica.

### Fase 2: pacientes e agenda (`fase-2-pacientes-agenda`)

* Pacientes: cadastro completo, busca por nome, CPF (pelo hash) ou telefone, CEP pelo ViaCEP, consentimentos LGPD, linha do tempo.
* Agenda com FullCalendar: dia, semana, por profissional, sala e equipamento; arrastar para remarcar; lista de espera; faltas.
* Regras: disponibilidade de profissional, sala e equipamento, sem conflito, versão otimista contra reserva simultânea.
* Eventos `AgendamentoCriado`, `AgendamentoRemarcado`, `AgendamentoCancelado` pelo Outbox, e `LembreteDevido` por tarefa com ShedLock (24 h e 2 h antes).
* **Pronto quando:** o fluxo da seção 5.1 do documento passa ponta a ponta (sem o pacote, que entra na fase 4); teste de concorrência prova que duas reservas no mesmo horário resultam em uma só; p95 dos endpoints da agenda abaixo de 300 ms com o seed.

### Fase 3: prontuário dermatológico (`fase-3-prontuario`)

* Anamnese configurável (JSONB) com fototipo de Fitzpatrick, alergias, exposição solar e histórico familiar; exame físico; hipótese com CID 10; conduta e prescrição.
* Mapa corporal em SVG próprio (frente e costas), marcação de lesões, fotos clínicas e dermatoscópicas por lesão, comparação lado a lado por data.
* Upload por URL assinada, `FotoEnviada` com miniatura e remoção de EXIF, anexos de laudo em PDF.
* Receitas e atestados em PDF com OpenPDF.
* Acesso conforme perfil (enfermagem com leitura limitada; recepção e financeiro sem acesso), auditoria de toda leitura e alteração, exclusão só lógica.
* **Pronto quando:** teste confirma que toda leitura de prontuário gera `log_acesso`; foto enviada sai sem EXIF; URL expira em 5 minutos; recepção recebe 403 em todo endpoint clínico.

### Fase 4: procedimentos, pacotes e termos (`fase-4-procedimentos`)

* Catálogo de procedimentos clínicos, cirúrgicos e estéticos; venda de pacotes; sessões e saldo; produto, lote, validade e quantidade aplicada.
* Termos de consentimento com modelo, versão, data, IP e assinatura eletrônica; `TermoAssinado` gera o PDF, guarda no bucket e envia por email.
* Agendar procedimento a partir de pacote consome a sessão na mesma transação (o fluxo completo da seção 5.1).
* `ProcedimentoRealizado` baixa a sessão, envia cuidados e agenda a campanha de retorno.
* **Pronto quando:** o fluxo da seção 5.1 passa inteiro, inclusive saldo zerado devolvendo 422; teste prova que nenhuma sessão é consumida duas vezes.

### Fase 5: relacionamento e notificações (`fase-5-crm`)

* Funil de leads (novo contato, avaliação agendada, orçamento enviado, convertido, perdido), `LeadCriado`.
* Campanhas de retorno por regra de procedimento (ex.: toxina 4 meses depois), aniversariantes, NPS.
* Módulo de notificações consumindo os eventos: WhatsApp (adaptador falso com simulação de resposta e o real atrás da mesma interface), email pelo SES ou Mailpit, webhook de resposta do paciente atualizando o agendamento para confirmado.
* DLQ com alerta.
* **Pronto quando:** na demo, criar agendamento gera a mensagem, simular a resposta muda o status na tela; consumidor processando o mesmo evento duas vezes não duplica efeito; mensagem com falha termina na DLQ.

### Fase 6: financeiro (`fase-6-financeiro`)

* Orçamentos em PDF, pagamentos por Pix, cartão e boleto pelo adaptador Asaas (falso por padrão, sandbox quando eu passar a chave), repasse por profissional, relatório de faturamento.
* `PagamentoConfirmado` por webhook validado e idempotente libera o pacote. O sistema nunca marca pagamento como pago sem o webhook.
* **Pronto quando:** webhook repetido não gera efeito duplicado; webhook com assinatura inválida é recusado; financeiro não acessa prontuário.

### Fase 7: relatórios e painel (`fase-7-painel`)

* Ocupação da agenda, taxa de faltas, conversão de leads, receita por procedimento e retenção, com Recharts e filtros por período e unidade.
* **Pronto quando:** números do painel batem com consultas SQL de conferência sobre o seed (teste automatizado).

### Fase 8: LGPD e direitos do titular (`fase-8-lgpd`)

* Exportação dos dados do paciente, correção cadastral, anonimização de leads não convertidos após 2 anos (tarefa agendada), relatório de quem acessou cada prontuário para o DPO da clínica.
* Rotina que encontra arquivos no bucket sem registro no banco (consequência do ADR 003).
* **Pronto quando:** checklist da skill `seguranca-lgpd` todo marcado e revisado pelo revisor de segurança.

### Fase 9: operação, observabilidade e alvo de produção (`fase-9-operacao`)

* Actuator com liveness e readiness (PostgreSQL, Redis, RabbitMQ), Micrometer, Prometheus e Grafana no compose com os painéis e os alertas da seção 8.3 do documento.
* Cabeçalhos de segurança, CSP restritiva, CORS por ambiente.
* CI completo: SonarCloud, Trivy na imagem, imagem publicada; workflows de deploy de homologação e produção escritos mas desligados até eu configurar a AWS (OIDC, sem chave permanente).
* Terraform do alvo AWS do documento (VPC, ECS Fargate, ALB, RDS, ElastiCache, Amazon MQ, S3, CloudFront, Secrets Manager, Route 53, ACM). Só `terraform validate` e `plan`; nunca rode `apply`.
* Teste de carga com k6 nos endpoints principais, comparando com a meta de 300 ms.
* **Pronto quando:** CI completo verde, painel do Grafana mostrando a demo em uso, `terraform validate` sem erro, relatório do k6 em `docs/`.

### Fase 10: documentação final e apresentação (`fase-10-entrega`)

Documentação em `docs/`, revisada para quem nunca viu o projeto:

* `README.md` com o que é, como subir em 5 minutos, credenciais da demo e mapa da documentação.
* Diagramas C4 (contexto, contêineres, componentes do backend) e diagramas de sequência dos fluxos principais em Mermaid, coerentes com o documento.
* ADRs completos, incluindo os criados durante o trabalho.
* Contrato OpenAPI exportado e publicado como página estática.
* Runbooks: subir o ambiente, backup e restauração, resposta a incidente, rotação de segredos.
* Manual do usuário por perfil, com capturas geradas pelo Playwright a partir do seed.
* `docs/engenharia-ia/` fechado: harness, workflows, métricas consolidadas e lições.

Apresentação em `docs/apresentacao/`:

* `roteiro.md`: slide a slide, com título, mensagem principal, o que mostrar e o que falar, para 15 a 20 minutos. Duas partes:
  1. **Como funciona:** o problema das clínicas, a solução, arquitetura (alto nível, módulos, eventos), segurança e LGPD, e a demonstração.
  2. **Como foi feito:** Engenharia de IA e Harness Engineering: o Cerebro como memória, o harness (contexto, skills, hooks, testes de arquitetura, revisores), quando usar cada workflow, métricas reais da seção 6 (tempo, retrabalho, erros pegos por sensor), o que deu errado e como o harness foi ajustado, e o papel humano (planejar, revisar, aprovar merge).
* `slides/`: os slides em Slidev, com os diagramas em Mermaid e as capturas reais do sistema, exportáveis para PDF.
* `demo.md`: roteiro da demonstração ao vivo com o seed (login por perfil, agenda, agendamento a partir de pacote, mensagem e confirmação simulada, prontuário com mapa corporal e comparação de fotos, pagamento confirmado por webhook, painel, trilha de auditoria), com um plano B.
* `videos/`: gravação do roteiro da demo feita pelo Playwright, para usar se a demo ao vivo falhar.
* **Pronto quando:** uma pessoa de fora sobe o sistema e segue a demo só com o README e o `demo.md`; os slides exportam para PDF sem erro; todos os números citados vêm de `metricas.md`.

## 9. Nesta primeira sessão

Faça as seções 2, 3 e 4 e as fases 0 e 1, nesta ordem, abrindo um PR por fase. Se sobrar contexto, comece a fase 2 só pelo backend de pacientes. Atualize o Cerebro e `metricas.md` antes de encerrar.

## 10. Pendências que você não deve decidir sozinho

Implemente o padrão indicado e deixe fácil de trocar:

* **Prazo de entrega e data da apresentação:** pergunte no relatório; até lá, siga a ordem das fases.
* **Usuário do Vinicius no GitHub:** pergunte no relatório para adicionar como colaborador e revisor.
* **WhatsApp Cloud API e Asaas reais:** use os adaptadores falsos até eu passar as credenciais de teste, que vão só para variáveis de ambiente.
* **Domínio:** use `dermacrm.local` na documentação até eu definir.
* **AWS:** nada de `terraform apply`, criação de conta ou recurso pago.
* **Memed e Google Calendar:** só se eu pedir depois da fase 10.

## 11. Como trabalhar e relatar

* Commits pequenos no padrão Conventional Commits, em português.
* Cada PR tem: o que foi feito, como testar, capturas das telas novas, o resultado do revisor de segurança ou de arquitetura quando aplicável, o que divergiu do documento e o ADR correspondente.
* No fim da sessão, me entregue um relatório curto:
  1. PRs abertos, com link.
  2. O que ficou pronto e o que ficou pela metade.
  3. Decisões que você tomou sozinho.
  4. O que precisa de decisão minha.
  5. Métricas da sessão (tempo, retrabalho, erros pegos pelo harness).
  6. O próximo passo.
