# ADR 006: Versões das bibliotecas e formatador

* Status: aceito
* Data: 2026-11-26
* Diverge: só em detalhes de ferramenta; a stack do documento (seções 4.1 e 4.2) é mantida

**Contexto:** versões conferidas no Maven Central, no npm e no Context7 em 26/11/2026. Algumas combinações não fecham.

**Decisão:**
* Backend: Spring Boot 4.2.0, Spring Modulith 2.2.0, springdoc 3.2.1, Testcontainers 2.0.5, MapStruct 1.6.3 (a 1.7 ainda é beta), ArchUnit 1.5.1. Java 21 no CI e na imagem; o código compila com `release 21` em JDKs mais novos.
* RabbitMQ: `spring-boot-starter-rabbitmq` (no Boot 4.2 o `-amqp` é o cliente AMQP 1.0 genérico).
* Formatação Java: Spotless com o formatador do Eclipse. Palantir e google-java-format usam API interna do javac e quebram em JDK 25 ou superior, que é o que as máquinas da equipe têm.
* Logs JSON: o formato `logstash` nativo do Spring Boot (`logging.structured`), sem a dependência logstash-logback-encoder.
* Frontend: React 19.3, Vite 8, Tailwind 4.3, shadcn 4 (estilo radix-nova), React Router 8, TanStack Query 5, Zod 4. TypeScript travado em 6.0 (o typescript-eslint não aceita o 7) e ESLint 9 (o jsx-a11y não aceita o 10). `overrides` força js-yaml corrigido (CVE alta herdada do gerador de cliente).

**Consequências:** revisar as travas a cada fase; quando o typescript-eslint e o jsx-a11y aceitarem as versões novas, subir e registrar aqui.
