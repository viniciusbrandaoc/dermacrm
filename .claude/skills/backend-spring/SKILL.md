---
name: backend-spring
description: Convenções do backend do DermaCRM (Spring Boot 4, Spring Modulith, camadas controller service repository domain, DTO com MapStruct, Problem Details, Outbox e eventos, adaptadores de integração, Flyway, módulos painel e notificações). Use ao criar ou alterar qualquer código Java, migration ou configuração do backend.
---

# Backend Spring do DermaCRM

## Módulos e pacotes
`br.com.dermacrm.<modulo>`: o pacote raiz é a API pública (interface de serviço `XxxApi`, records de evento, DTOs que outros módulos usam). Subpacotes são internos:
```
<modulo>/
  package-info.java        @ApplicationModule
  PacientesApi.java         interface pública (outros módulos só veem isto)
  AgendamentoCriado.java    evento (record), no pacote raiz do módulo que o publica
  controller/               @RestController, DTOs de entrada e saída, mapper MapStruct
  service/                  regras e @Transactional; implementa a Api
  repository/               Spring Data JPA
  domain/                   entidades e invariantes (sem Spring Web)
  adapter/                  integrações externas (interface + real + falso)
```
`compartilhado` expõe só os subpacotes com `@NamedInterface` (`web`, `dominio`, `log`, `seguranca`, `auditoria`).

Sensores: `ModularidadeTest` (Spring Modulith) e `ArquiteturaTest` (ArchUnit). Se falharem, corrija o desenho, nunca o teste.

Módulos reais: `administracao`, `pacientes`, `agenda`, `prontuario`, `procedimentos`, `relacionamento`, `financeiro`, `notificacoes`, `painel`, `lgpd` e `compartilhado`. Dependências conferidas em `docs/arquitetura-c4/03-componentes-backend.md`. `painel` só lê pelas `*Api` dos outros e não tem tabela nem migration. `prontuario` e `notificacoes` não expõem `*Api`.

## Regras
* Controller só fala com service; recebe e devolve DTO (record), nunca entidade.
* `@PreAuthorize` em todo método de controller (ver skill `seguranca-lgpd`).
* Entidade estende `EntidadeBase` (UUID, `criado_em`, `atualizado_em`, `versao`). Dado da clínica estende `EntidadeDaClinica` (tem `clinica_id` e filtro).
* Validação com Bean Validation nos DTOs; regra de negócio no service.
* Erros: lance `Erros.NaoEncontrado` (404, também para recurso de outra clínica), `Erros.Conflito` (409), `Erros.RegraViolada` (422). O `TratadorDeErros` converte em Problem Details com `codigo` e `correlacaoId`.
* MapStruct com `componentModel=spring` e `unmappedTargetPolicy=ERROR` (configurado no compilador).
* Migration Flyway nova sempre (`V<n>__descricao.sql`); o hook bloqueia editar migration da `main`. `ddl-auto=validate`.
* Dado clínico: exclusão lógica (`excluido_em`), nunca `DELETE`. Auditoria com `@Audited` (Envers).
* Spring Boot 4: starters modulares (`spring-boot-starter-webmvc`, `-flyway`, `-rabbitmq`; `-amqp` é o cliente AMQP 1.0 genérico, não use). Jackson 3 (`tools.jackson`). Testes MVC precisam de `spring-boot-starter-webmvc-test`; `@AutoConfigureMockMvc` vem de `org.springframework.boot.webmvc.test.autoconfigure`.

## Eventos e Outbox (ADR 004)
* Publique com `ApplicationEventPublisher` dentro da transação. O registro de publicações do Spring Modulith (tabela `event_publication`) é o Outbox; publicação incompleta é reenviada na subida.
* Consumidor interno: `@ApplicationModuleListener` (assíncrono, transação própria, após o commit), como em `notificacoes/service/OuvintesDeEventos.java`.
* Evento para o RabbitMQ: anote o record com `@Externalized("dermacrm.eventos::<chave>")`, por exemplo `agenda.lembrete.devido`.
* Consumidor idempotente: grava a chave do evento tratado na mesma transação do efeito e ignora o repetido (`NotificacoesService`). Falha de envio vira status `FALHA` após 3 tentativas; não há DLQ própria no RabbitMQ.
* Eventos já publicados e ainda sem consumidor: `AgendamentoRemarcado`, `ProcedimentoRealizado`, `TermoAssinado`, `PagamentoConfirmado`.
* Tarefa agendada que dispara evento usa `@Scheduled` com `@SchedulerLock` (ShedLock) e unicidade no banco (`lembrete_emitido`), como `LembretesAgendados`.

## Integrações (adaptador)
Interface no `adapter/` do módulo, implementação real e falsa escolhidas por `@ConditionalOnProperty`: `CanalWhatsApp` (`WhatsAppFalso`), `GatewayDePagamento` (`GatewayFalso` por padrão, `GatewayAsaas` com `dermacrm.financeiro.gateway=asaas`), `ConsultaCep` (`ViaCep` com timeout de 2 s e 3 s, `CepFalso`), `ArmazenamentoDeArquivos` (S3). Falso é o padrão em dev, teste e demo. Resilience4j 2.3.0 (`circuitbreaker` e `retry`, sem starter: não existe para o Boot 4) em `compartilhado.resiliencia`: todo adaptador de chamada externa real cria sua política com `FabricaDePoliticas.criar(nome, FalhasDeInfra::http, codigo, mensagem)` e envolve a chamada em `executar(...)`. Retentativa (3x, espera exponencial) fica por fora do circuit breaker; falha de infraestrutura ou circuito aberto vira `Erros.ServicoIndisponivel` (503) e 4xx não é repetido. O timeout de cada tentativa é do cliente HTTP ou SMTP. Ajuste em `dermacrm.resiliencia.integracoes.<nome>` no `application.yml`. ViaCEP fora do ar devolve 503 "CEP não encontrado agora, preencha à mão"; o gateway devolve 503 sem criar cobrança. Os adaptadores falsos não passam por isso. Teste: `ServidorHttpFalso` (HTTP local que conta chamadas) mostra as 3 tentativas e a abertura do circuito.

Webhook de pagamento (`POST /api/v1/webhooks/pagamentos`): único endpoint público de negócio. Valida o token do cabeçalho em tempo constante antes de tudo, sem token configurado fora de `local` e `demo` fica fechado, é idempotente pelo id do evento e roda no tenant da cobrança (`OperacaoDeSistema`). Simulações (`SimulacaoDePagamentoController`, `MensagemSimulacaoController`) só nos perfis `local` e `demo`.

## Cache
Não há cache de aplicação implementado nesta entrega (o documento prevê catálogo e disponibilidade; fica para depois). O Redis hoje serve ao limite de requisições. Nunca cachear prontuário nem foto.

## Logs
JSON estruturado (logstash) com `correlacaoId` no MDC. Nunca logar dado clínico; CPF, telefone e email só com `Mascara`.

## Armadilhas já pegas
* MapStruct usa qualquer método `default` com a assinatura certa para converter campos: um `String mascarar(String)` no mapper mascarou todos os campos texto. Helper de conversão fica fora do mapper ou com `@Named`.
* Jackson 3 recusa campo primitivo ausente num record (`boolean` faltando no JSON vira 400). Nos DTOs de entrada use `Boolean` e trate nulo no mapper.
* Validação do `@RequestBody` roda antes do `@PreAuthorize`: corpo inválido de quem não tem permissão devolve 400, não 403. A matriz de permissões usa corpo válido.
