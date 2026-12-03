# C4 nível 3: componentes do backend

O backend é um monolito modular (ADR 001): um pacote por módulo em `backend/src/main/java/br/com/dermacrm/<modulo>/`. Um módulo só usa outro pela **API pública** (a interface `*Api` e os eventos no pacote raiz). O teste do Spring Modulith (`ModularidadeTest`) e o ArchUnit (`ArquiteturaTest`) quebram o build se alguém violar isso.

As setas abaixo foram conferidas nos `import` do código. Seta cheia é chamada à `*Api`; seta tracejada é evento publicado pelo Outbox e consumido por `@ApplicationModuleListener`.

```mermaid
flowchart TB
    C["Controllers REST em /api/v1<br/>cada método com @PreAuthorize"]

    ADM["administracao<br/>AdministracaoApi<br/>clínica, unidades, salas, equipamentos,<br/>usuários, parâmetros, login e TOTP"]
    PAC["pacientes<br/>PacientesApi<br/>cadastro, consentimentos, CPF cifrado,<br/>adaptador ViaCEP"]
    AGE["agenda<br/>AgendaApi<br/>agendamentos, lista de espera,<br/>lembretes com ShedLock"]
    PRO["procedimentos<br/>ProcedimentosApi<br/>catálogo, pacotes com saldo,<br/>produtos aplicados, termos"]
    PRT["prontuario<br/>anamnese, evoluções, lesões, fotos,<br/>receita, atestado e laudo em PDF<br/>adaptador S3"]
    REL["relacionamento<br/>RelacionamentoApi<br/>leads, funil, NPS, aniversariantes"]
    FIN["financeiro<br/>FinanceiroApi<br/>orçamentos, cobranças, webhook,<br/>relatórios; adaptador de gateway"]
    NOT["notificacoes<br/>mensagens WhatsApp e email,<br/>idempotentes, até 3 tentativas;<br/>adaptador WhatsApp"]
    PAI["painel<br/>indicadores agregados<br/>só lê, sem tabela própria"]
    CMP["compartilhado<br/>segurança, tenant, auditoria,<br/>erros, email, log mascarado"]

    C --> ADM & PAC & AGE & PRO & PRT & REL & FIN & NOT & PAI

    AGE --> ADM
    AGE --> PAC
    AGE --> PRO
    PRT --> ADM
    PRT --> AGE
    PRT --> PAC
    PRO --> PAC
    REL --> PAC
    FIN --> ADM
    FIN --> PAC
    FIN --> PRO
    NOT --> AGE
    NOT --> PAC
    NOT --> REL
    PAI --> ADM
    PAI --> AGE
    PAI --> REL
    PAI --> FIN

    AGE -.->|"AgendamentoCriado<br/>AgendamentoCancelado<br/>LembreteDevido"| NOT
    REL -.->|"LeadCriado"| NOT

    ADM --> CMP
    PAC --> CMP
    AGE --> CMP
    PRO --> CMP
    PRT --> CMP
    REL --> CMP
    FIN --> CMP
    NOT --> CMP
    PAI --> CMP
```

## O que cada módulo expõe

| Módulo | API pública (pacote raiz) | Eventos que publica |
|---|---|---|
| `administracao` | `AdministracaoApi` | nenhum |
| `pacientes` | `PacientesApi` | nenhum |
| `agenda` | `AgendaApi` | `AgendamentoCriado`, `AgendamentoRemarcado`, `AgendamentoCancelado`, `LembreteDevido` |
| `procedimentos` | `ProcedimentosApi` | `ProcedimentoRealizado`, `TermoAssinado` |
| `prontuario` | nenhuma de uso externo além de `AgendaApi` consumida por ele | nenhum |
| `relacionamento` | `RelacionamentoApi` | `LeadCriado` |
| `financeiro` | `FinanceiroApi` | `PagamentoConfirmado` |
| `notificacoes` | nenhuma | nenhum |
| `painel` | nenhuma | nenhum |

Todos os eventos são `@Externalized` para o RabbitMQ pelo registro de publicações do Spring Modulith (ADR 004). Hoje os consumidores ficam só em `notificacoes`: `AgendamentoCriado`, `AgendamentoCancelado`, `LembreteDevido` e `LeadCriado`. `AgendamentoRemarcado`, `ProcedimentoRealizado`, `TermoAssinado` e `PagamentoConfirmado` já são publicados e esperam consumidores (orientações pós-procedimento, PDF do termo, campanhas de retorno), que ficaram para a próxima onda.

## Estrutura interna de cada módulo

Camadas fixas dentro de cada pacote, conferidas pelo ArchUnit:

```
<modulo>/
  <Modulo>Api.java e eventos    pacote raiz: a única parte que outro módulo enxerga
  controller/                   REST, DTOs, @PreAuthorize
  service/                      regras e transações
  domain/                       entidades e regras do domínio
  repository/                   Spring Data JPA
  adapter/                      saída para o mundo (S3, gateway, WhatsApp, ViaCEP)
```

O módulo `compartilhado` é infraestrutura transversal e não conhece nenhum módulo de domínio. Nele ficam `seguranca` (JWT, `Permissoes`, `ContextoDeTenant`, `Cifrador`, limite de requisições), `auditoria` (`log_acesso` imutável e revisões), `web` (Problem Details e correlação), `email`, `log` (máscaras de CPF, telefone e email) e `sistema` (agendadores, mensageria, OpenAPI).

## Regras transversais

1. **Permissão**: `Permissoes` é o único lugar que diz o que cada perfil pode; o servidor calcula a cada requisição.
2. **Tenant**: toda consulta é filtrada pela clínica do token. Eventos carregam `clinicaId` e o consumidor roda no tenant dele.
3. **Auditoria**: todo acesso a dado clínico grava `log_acesso`, que o banco não deixa alterar nem apagar.
