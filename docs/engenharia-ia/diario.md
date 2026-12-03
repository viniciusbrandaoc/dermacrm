# Diário de Engenharia de IA

Decisões, erros do agente e como o harness foi ajustado depois de cada um. Quando um erro se repete, a correção vai para uma skill, hook ou teste, não só para o código.

## 2026-11-26, sessão 1, fase 0

**Começo.** `/planejar` gerou o plano no Cerebro (`02 Projetos/DermaCRM/Planos/Montar harness e nucleo de acesso`). O prompt pedia `pandoc`, que não estava instalado: a conversão rodou pela imagem `pandoc/core` no Docker. A máquina tem JDK 27 e não tem Maven: Maven Wrapper gerado com um Maven baixado no scratchpad; o código compila com `release 21`.

**Erro do agente: diagnóstico errado no starter do RabbitMQ.** O teste de prontidão acusou "contribuidor de saúde rabbit não existe". O agente concluiu que o Boot 4.2 tinha removido o indicador e escreveu um próprio; a compilação mostrou que nem o `RabbitTemplate` existia. Causa real: no Boot 4.2, `spring-boot-starter-amqp` é o cliente AMQP 1.0 genérico e o RabbitMQ tem starter próprio. *Ajuste do harness:* armadilha registrada no `backend/CLAUDE.md` e na skill `backend-spring`. *Lição:* confirmar o conteúdo do jar (`unzip -l`) antes de escrever código para contornar ausência de classe.

**Formatador e JDK novo.** Palantir quebra no JDK 27. *Ajuste:* formatador do Eclipse (ADR 006) e armadilha no `backend/CLAUDE.md`.

**MinIO sumiu dos registros.** Nenhuma imagem baixou. *Decisão:* RustFS (ADR 005), com o bucket criado por `aws-cli` com versionamento.

**Hooks acima de 10 s.** Primeira medição: ESLint 12 s pelo `npx`, Spotless 9,2 s com a máquina ocupada. *Ajuste:* binários diretos em `node_modules/.bin`, JVM com `TieredStopAtLevel=1` no hook, e estouro (código 124) não trava o agente, porque o `spotless:check` e o `lint` do CI pegam. Remedido: 7 a 8 s.

**Guarda global do dono.** Bloqueou: push do commit inicial na `main` (o dono faz), cópia de `.env.example` para `.env` e até a criação do `.env.example` (regra de permissão do Claude Code para `.env*`), e um heredoc que citava comando de infraestrutura. *Decisão:* nada contornado. O compose ganhou valores padrão locais e o `.env` virou opcional; o `.env.example` fica com o dono. Texto longo que cita comandos sensíveis vai pela ferramenta de escrita, não por heredoc.

**Porta 8080 ocupada na máquina.** *Ajuste:* portas do host configuráveis no compose (`API_PORTA`, `WEB_PORTA`...).

**Esteira.** A regra global do dono manda passar por `/triagem` e usar staging; o prompt do projeto pede um agente só e PR por fase direto para a `main`. Valeu a regra do projeto, registrada em `workflows.md`.

## 2026-11-26, sessão 1, fase 1

**Bug do agente pego na revisão do próprio código, antes de qualquer teste.** No login, a exceção de senha errada era lançada dentro da transação: o rollback desfazia o contador de falhas e o bloqueio nunca aconteceria. Corrigido para a transação confirmar e o erro sair depois do commit. *Ajuste do harness:* `AutenticacaoIT.cincoFalhasBloqueiamAContaMesmoComASenhaCerta` cobre o caso; se voltar, o teste pega.

**Bug evitado por conhecimento do Hibernate 7.** UUID gerado na aplicação com `@Version` primitivo faz o Spring Data tratar entidade nova como existente (merge), e o Hibernate 7 recusa. Versão virou `Long`.

**Sensores que pegaram erro nesta fase:**
* `ddl-auto=validate`: colunas `CHAR` na migration onde a entidade espera `VARCHAR`. Na correção, um `sed` do agente gerou `VARVARCHAR` (pego pelo Flyway na hora). *Lição:* substituição em SQL com regex precisa de borda de palavra.
* PostgreSQL: segredo TOTP cifrado maior que a coluna de 64.
* Testcontainers: o `LimiteDeRequisicoes` lia `DataRedisProperties`, que não reflete o `@ServiceConnection`. Trocado por `DataRedisConnectionDetails`, que vale em teste e produção.
* `PermissoesIT`: achou um 500 real (renomear sala para nome repetido); virou 409 no `TratadorDeErros`. Também acusou três endpoints fora da matriz, como planejado.
* Compilador: `getContentAsString` sem `throws`, **erro repetido da fase 0**. *Ajuste do harness:* a armadilha entrou na skill `qa-testes` (seção "Armadilhas já pegas").
* Hook de lint: avisou `react-refresh/only-export-components` no momento da edição; constantes foram para `lib/rotulos.ts` e `app/layout/menu.ts`.
* Prettier no `format:check`: arquivo e2e da fase 0 fora do padrão; o CI da fase 0 ficaria vermelho. Corrigido nas duas branches.

**Decisões.** Filtro por clínica pelo `@TenantId` do Hibernate com negar por padrão, refresh no PostgreSQL só com hash, TOTP próprio, convite em vez de senha inicial (ADR 007). Biblioteca de TOTP removida por estar parada desde 2020. Cache de salas adiado para a fase 2 (entidade não vai para o Redis).

**Harness.** Os agentes de `.claude/agents/` criados no meio da sessão não foram carregados: o Claude Code lê a pasta só ao iniciar. Os dois revisores rodaram como agentes de uso geral seguindo o arquivo de definição. Nas próximas sessões eles carregam sozinhos.

## 2026-11-26, sessão 1, fase 2 (parcial)

**Mudança de prioridade do dono:** apresentação no mesmo dia, "o CRUD tem que estar perfeito". A fase 2 foi cortada para o cadastro de pacientes completo (backend, tela, busca, CPF cifrado, CEP, consentimentos, seed de 40 fictícios, testes e e2e). Agenda, eventos e lembretes ficam para a próxima sessão. Junto, o material da apresentação (`docs/apresentacao/roteiro.md` e `demo.md`).

**Erro repetido virou regra:** substituição de texto em arquivo que o hook já reformatou falhou pela terceira vez. Regra nova para o agente: toda substituição por script confere quantas trocas fez.

## 2026-11-26, sessão 1, fase 2 (agenda)

**Pedido do dono:** "faz a agenda agora". Entrou a agenda com regra de conflito no banco (constraint de exclusão com `tstzrange` por profissional, sala e equipamento), status com transições validadas no domínio, remarcação com versão otimista, eventos no Outbox e tela com FullCalendar 7 (semana e dia, filtros, novo agendamento, detalhe com ações e arrastar para remarcar). Ficaram de fora lembretes, lista de espera e linha do tempo.

**Decisão:** o teto de login virou configuração (`dermacrm.seguranca.limite-login-por-minuto`, padrão 10). Só o e2e do CI sobe para 60, porque todos os navegadores do Playwright saem do mesmo IP.

## 2026-11-27, sessão 1, fase 3 (prontuário)

**Pedido do dono:** "agora faz o prontuário". Entrou anamnese em JSONB, evolução com rascunho, assinatura e invalidação, CID 10, mapa corporal em SVG próprio, lesões, fotos clínicas e dermatoscópicas com comparação lado a lado, `log_acesso` em toda leitura e triggers que impedem apagar o prontuário. Ficaram de fora receita e atestado em PDF e anexos de laudo.

**Divergência registrada (ADR 008):** o upload passa pela API, que recodifica a foto e descarta EXIF e GPS antes de gravar; o documento previa upload direto por URL assinada com limpeza assíncrona, o que deixaria a foto com localização no bucket por um tempo.

**Teste com infraestrutura real:** o S3 (RustFS) entrou no Testcontainers; o teste baixa a foto pela URL assinada, confere que não tem GPS e que sem assinatura o bucket responde 403.

## 2026-12-03, fases 2 a 9 em paralelo e entrega

**Pedido do dono:** terminar todas as fases até a entrega de hoje, com paralelismo, sem perder a segurança. Os testes foram reduzidos ao mínimo do build (ADR 012).

**O que entrou:** lembretes de 24 h e 2 h com ShedLock, lista de espera e linha do tempo (PR #6); identidade visual CEUB (PR #7, ADR 010); receita, atestado e laudo em PDF (PR #8); catálogo, pacotes e termos, com agendamento por pacote (PR #9); hospedagem em servidor único com Caddy (PR #10, ADR 011); leads, notificações, financeiro com webhook e painel (PR #11). Depois, a documentação final: C4, ADRs, runbooks, manual, OpenAPI estático, segurança.

**Como foi feito:** cinco implementadores em worktrees, cada fase terminando com o `auditor-seguranca`, e um integrador para juntar as branches. Cada auditoria achou algo: dois médios na fase 2, dois nos documentos, três nos termos, o conjunto de permissões do CRM, um alto no financeiro (cobrança e estorno), um alto na hospedagem (senha pública com o segundo fator desligado). Todos corrigidos com teste antes do PR.

**Divergências registradas:** sem fila morta própria no RabbitMQ (falha de envio fica com status FALHA); webhook real da Meta fica para a próxima onda (campanhas de retorno foram implementadas depois, na integração final); ocupação do painel calculada sobre os agendados porque as salas não têm horário de disponibilidade; PDF do termo adiado e depois implementado na integração final; Resilience4j não adicionado.

**O que o harness segurou:** ver `harness.md`, seção de hoje.

**O que aprendi:** o paralelismo funcionou porque o contrato e as migrations tinham dono; o que mais custou foi integrar (contrato OpenAPI regenerado, ordem das migrations). Os testes mínimos (permissão por perfil e isolamento) foram suficientes para o auditor achar o resto; sem eles o risco seria maior.

## 2026-12-03, fechamento da entrega

**Pedido do dono:** deixar o site pronto para o professor testar pelo navegador, com o design do canvas e a paleta CEUB, o material da demo e um endereço público.

**O que entrou:** Resilience4j nos adaptadores (#14); roteiro, capturas e vídeos da demo (#15); correções dos revisores e ADR 013 (#16); o design do canvas aplicado ao frontend (#17); capturas e vídeos regravados com o design novo (#18). O `/verificar` fechou verde.

**Decisões:** a parte do design que não tem dado na API (seletor de unidade, alertas, ocupação por sala) ficou de fora para não mostrar número inventado. A demo pública vai por Quick Tunnel da Cloudflare apontando para a produção local, porque um subdomínio do UPick exporia os cookies do domínio pai daquele produto. O túnel com nome criado no caminho foi apagado com as credenciais.

**Erros do agente e ajuste:**
* `pkill -f` com o padrão na própria linha de comando matou o shell do agente duas vezes. Virou regra: `pgrep -f "padrã[o]"`.
* A guarda bloqueou comandos com push e `main` juntos (por exemplo, `git log origin/main` depois do push). Ajuste: push sempre num comando separado.
* O build da API no Docker travou no `dependency:go-offline` por mais de uma hora e o agente demorou a perceber, porque o build rodava com `-q`. Ajuste: build longo com `--progress plain` e checagem do processo antes de esperar; saída usada foi compilar o jar no host.
* O merge pelo `gh` continua negado pela permissão do Claude Code; o dono faz os merges.

**O que aprendi:** conferir as capturas antes do PR pegou dois defeitos que os testes não pegam (lista vazia e menu curto). Vale manter a conferência visual no fim de toda mudança de interface.

