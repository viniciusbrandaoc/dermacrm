# Backend do DermaCRM

Spring Boot 4.2, Java 21 (compila com `release 21`; localmente qualquer JDK 21 ou superior), Maven pelo wrapper `./mvnw`. Convenções completas na skill `backend-spring`; segurança na `seguranca-lgpd`; testes na `qa-testes`.

## Comandos
* `./mvnw -B verify`: tudo (Testcontainers precisa de Docker), com JaCoCo mínimo de 70%.
* `./mvnw -q -B test -Dtest=ModularidadeTest,ArquiteturaTest -Djacoco.skip=true`: só arquitetura, segundos.
* `./mvnw -q -B spotless:apply` e `spotless:check`: formatação (Eclipse, ver `formatador-eclipse.properties`). O hook já formata cada arquivo editado.
* `./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo` com `make infra` de pé; ou rode `TestDermaCrmApplication` (sobe a infraestrutura em Testcontainers).

## Pacotes
`br.com.dermacrm.<modulo>` com `controller/`, `service/`, `repository/`, `domain/`, `adapter/`. O pacote raiz do módulo é a API pública. `compartilhado` guarda erros, correlação, entidade base, máscara, segurança e auditoria.

## Regras rápidas
* Controller: `@PreAuthorize` em todo método, DTO record, nunca entidade.
* Exceção de negócio: `Erros.NaoEncontrado` (404), `Erros.Conflito` (409), `Erros.RegraViolada` (422).
* Migration nova sempre; `ddl-auto=validate`.
* Teste de integração termina em `IT` e usa `@Import(TestcontainersConfig.class)`.
* Contrato: `AplicacaoIT` exporta `docs/api/openapi.json`; o CI falha se ele mudou sem commit.

## Armadilhas do Spring Boot 4.2 (já pegas)
* `spring-boot-starter-amqp` é o cliente AMQP 1.0 genérico; para RabbitMQ use `spring-boot-starter-rabbitmq` (senão não há `RabbitTemplate` nem saúde do Rabbit).
* Testes MVC: `spring-boot-starter-webmvc-test`, pacote `org.springframework.boot.webmvc.test.autoconfigure`.
* Jackson 3: `tools.jackson.databind`.
* Testcontainers 2: `org.testcontainers.postgresql.PostgreSQLContainer`, artefatos `testcontainers-<modulo>`.
* Palantir e google-java-format quebram em JDK 25 ou superior; por isso o Spotless usa o formatador do Eclipse.
