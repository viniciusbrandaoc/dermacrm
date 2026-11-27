---
name: backend-spring
description: Convenções do backend do DermaCRM (Spring Boot 4, Spring Modulith, camadas controller service repository domain, DTO com MapStruct, Problem Details, Outbox e eventos, Resilience4j, adaptadores de integração, Flyway). Use ao criar ou alterar qualquer código Java, migration ou configuração do backend.
---

# Backend Spring do DermaCRM

## Módulos e pacotes
`br.com.dermacrm.<modulo>`: o pacote raiz é a API pública (interface de serviço `XxxApi`, records de evento, DTOs que outros módulos usam). Subpacotes são internos:
```
<modulo>/
  package-info.java        @ApplicationModule
  PacienteApi.java          interface pública (outros módulos só veem isto)
  PacienteCadastrado.java   evento (record)
  controller/               @RestController, DTOs de entrada e saída, mapper MapStruct
  service/                  regras e @Transactional; implementa a Api
  repository/               Spring Data JPA
  domain/                   entidades e invariantes (sem Spring Web)
  adapter/                  integrações externas (interface + real + falso)
```
`compartilhado` expõe só os subpacotes com `@NamedInterface` (`web`, `dominio`, `log`, `seguranca`, `auditoria`).

Sensores: `ModularidadeTest` (Spring Modulith) e `ArquiteturaTest` (ArchUnit). Se falharem, corrija o desenho, nunca o teste.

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
* Publique com `ApplicationEventPublisher` dentro da transação. O registro de publicações do Spring Modulith (tabela `event_publication`) é o Outbox.
* Consumidor interno: `@ApplicationModuleListener` (assíncrono, transação própria, após o commit).
* Evento para o RabbitMQ: anote o record com `@Externalized("dermacrm.eventos::<chave>")`. Exchange topic `dermacrm.eventos`, uma fila por consumidor, DLQ `<fila>.dlq`.
* Consumidor idempotente: grava o id do evento processado (`evento_processado`) na mesma transação do efeito; repetido é ignorado. 3 tentativas com espera crescente, depois DLQ.

## Integrações (adaptador)
Interface no módulo (`EnviadorWhatsApp`), implementação real e falsa, escolhida por propriedade (`dermacrm.integracoes.whatsapp=falso|real`). Falsa é o padrão em dev, teste e demo. Real com Resilience4j (`@TimeLimiter`, `@Retry` com espera exponencial, `@CircuitBreaker`). Webhook: valida assinatura antes de tudo e é idempotente.

## Cache
Só catálogo, profissionais, salas, convênios (TTL 10 min, `@CacheEvict` na alteração) e disponibilidade da agenda (60 s). Nunca prontuário nem foto.

## Logs
JSON estruturado (logstash) com `correlacaoId` no MDC. Nunca logar dado clínico; CPF, telefone e email só com `Mascara`.

## Armadilhas já pegas
* MapStruct usa qualquer método `default` com a assinatura certa para converter campos: um `String mascarar(String)` no mapper mascarou todos os campos texto. Helper de conversão fica fora do mapper ou com `@Named`.
* Jackson 3 recusa campo primitivo ausente num record (`boolean` faltando no JSON vira 400). Nos DTOs de entrada use `Boolean` e trate nulo no mapper.
* Validação do `@RequestBody` roda antes do `@PreAuthorize`: corpo inválido de quem não tem permissão devolve 400, não 403. A matriz de permissões usa corpo válido.
