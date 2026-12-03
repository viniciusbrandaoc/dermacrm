> Parcialmente substituído pelo ADR 013 (fila morta e consumidores).

# ADR 004: Outbox pelo registro de eventos do Spring Modulith

* Status: aceito
* Data: 2026-11-26
* Relaciona: seção 5.3 do documento (Outbox, consumidores idempotentes, 3 retentativas, DLQ)

**Contexto:** o documento pede que todo evento de domínio seja gravado na mesma transação do dado e publicado depois no RabbitMQ, sem perda se a aplicação cair logo após o commit.

**Decisão:** usar o Event Publication Registry do Spring Modulith 2.2 (`spring-modulith-starter-jdbc`) como tabela Outbox (`event_publication`, criada pela migration V1 com o esquema v2 do Modulith) e a externalização para AMQP (`spring-modulith-events-amqp`) com `@Externalized`. Publicações incompletas são republicadas na subida (`republish-outstanding-events-on-restart`). Idempotência do consumidor por tabela `evento_processado`; retentativas e DLQ configuradas no RabbitMQ.

**Alternativas:** tabela Outbox própria com publicador agendado (mais código e mais teste para o mesmo resultado); Debezium com CDC (infraestrutura extra sem ganho nesta escala).

**Consequências:** menos código próprio e integração com os testes de módulo (`Scenario`). Ficamos presos ao formato da tabela do Modulith: atualização de versão do Modulith exige conferir o esquema e criar migration nova se mudar.
