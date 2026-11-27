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
