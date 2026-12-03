# Diagramas de sequência

Quatro fluxos principais, conferidos no código. Os nomes de classe e de endpoint são os reais.

## 1. Agendar por pacote (seção 5.1 do documento)

A recepção agenda uma sessão que sai do saldo de um pacote. Agenda e reserva da sessão ficam na mesma transação: saldo zerado desfaz o agendamento (422).

```mermaid
sequenceDiagram
    autonumber
    actor R as Recepção
    participant W as SPA React
    participant S as Segurança (JWT e RBAC)
    participant A as AgendaController e AgendaService
    participant P as ProcedimentosApi
    participant DB as PostgreSQL
    participant OB as Outbox (event_publication)
    participant MQ as RabbitMQ
    participant N as notificacoes

    R->>W: escolhe paciente, pacote, profissional, sala e horário
    W->>W: valida com React Hook Form e Zod
    W->>S: POST /api/v1/agendamentos (Bearer)
    S->>S: confere assinatura, validade e @PreAuthorize AGENDA_EDITAR
    S->>A: a clínica vem do token, nunca do corpo
    A->>A: valida o DTO e checa conflito de profissional, sala e equipamento
    A->>P: reservarSessao(pacoteId, pacienteId, agendamentoId, início)
    P->>DB: baixa uma sessão do saldo, se o pacote estiver válido
    P-->>A: procedimento do pacote
    A->>DB: grava o agendamento
    A->>OB: publica AgendamentoCriado (mesma transação)
    DB-->>A: commit
    A-->>W: 201 Created
    W->>W: TanStack Query invalida a agenda
    OB-->>MQ: externaliza o evento depois do commit
    MQ-->>N: AgendamentoCriado
    N->>N: envia WhatsApp e email (ver fluxo 3)
```

Casos negados: sem `AGENDA_EDITAR` a resposta é 403 (enfermagem e financeiro); conflito de horário é 409; saldo zerado ou pacote vencido é 422 e nada é gravado; dois pedidos simultâneos para o mesmo horário deixam um só vencedor e o outro recebe 409.

## 2. Webhook de pagamento

O gateway avisa que uma cobrança foi paga. Não há usuário logado: o token do webhook autentica o gateway. Pagamento nunca vira "pago" pela tela.

```mermaid
sequenceDiagram
    autonumber
    participant G as Gateway (Asaas, ou simulação na demo)
    participant WC as WebhookController
    participant WS as WebhookDePagamentoService
    participant DB as PostgreSQL
    participant PR as ProcedimentosApi
    participant OB as Outbox

    G->>WC: POST /api/v1/webhooks/pagamentos com X-Webhook-Token, id do evento, tipo e idExterno
    WC->>WS: processar(token, evento)
    WS->>WS: compara o token em tempo constante (hash SHA-256)
    alt token ausente, errado ou não configurado
        WS-->>G: 401
    else evento sem id, tipo ou cobrança, ou tipo desconhecido
        WS-->>G: 422
    else evento válido
        WS->>DB: acha a cobrança pelo idExterno (busca de sistema)
        alt cobrança desconhecida
            WS-->>G: 200 sem efeito, para o gateway não repetir
        else cobrança achada
            WS->>DB: registra o id do evento no tenant da cobrança
            alt id já registrado (reentrega)
                WS-->>G: 200 REPETIDO, sem efeito
            else id novo
                WS->>DB: cobrança vira PAGA (ou ESTORNADA)
                WS->>PR: marcarPacotesPagos (no estorno, desmarcarPacotesPagos)
                WS->>OB: publica PagamentoConfirmado
                WS-->>G: 200 PROCESSADO
            end
        end
    end
```

Na demo e no ambiente local existe a simulação (`SimulacaoDePagamentoController`), que assina com o mesmo token aleatório gerado na subida e segue o caminho real. Fora desses perfis, sem token configurado o webhook fica fechado.

## 3. Lembrete e notificação

Uma tarefa agendada emite os lembretes devidos; o módulo de notificações consome e envia. Os dois lados são idempotentes.

```mermaid
sequenceDiagram
    autonumber
    participant T as LembretesAgendados (a cada 5 min, ShedLock)
    participant L as LembretesService
    participant DB as PostgreSQL
    participant OB as Outbox
    participant MQ as RabbitMQ
    participant O as OuvintesDeEventos
    participant NS as NotificacoesService
    participant PA as PacientesApi
    participant WA as CanalWhatsApp
    participant EM as EnviadorDeEmail

    T->>L: emitirDevidos(agora)
    L->>DB: acha agendamentos a 24 h e a 2 h do início
    L->>DB: INSERT em lembrete_emitido ON CONFLICT DO NOTHING
    Note over L,DB: a unicidade garante um lembrete por agendamento e antecedência, mesmo com duas instâncias
    L->>OB: publica LembreteDevido (só para os inseridos)
    OB-->>MQ: externaliza depois do commit
    MQ-->>O: LembreteDevido
    O->>NS: aoDevidoLembrete(evento), no tenant da clínica do evento
    NS->>DB: o evento já foi tratado?
    alt já tratado
        NS-->>O: ignora
    else novo
        NS->>PA: contato(pacienteId)
        NS->>WA: enviar(telefone, texto)
        NS->>EM: enviar(email, assunto, texto), se o paciente tiver email
        Note over NS,EM: até 3 tentativas por canal; cada canal vira uma linha em mensagem com status e telefone mascarado
    end
```

Se a aplicação cair no meio, o registro do Modulith reentrega o evento na subida; a idempotência evita mensagem duplicada. O mesmo caminho atende `AgendamentoCriado`, `AgendamentoCancelado` e `LeadCriado`. Na entrega o canal de WhatsApp é o `WhatsAppFalso` e o email vai ao Mailpit. Não há fila morta (DLQ) própria no RabbitMQ: falha de envio fica com status FALHA e a reentrega vem do registro do Outbox (divergência registrada no PR da fase 5).

## 4. Upload de foto clínica

A foto passa pela API, que a recodifica antes de gravar (ADR 008). A foto original, com GPS, nunca chega ao bucket.

```mermaid
sequenceDiagram
    autonumber
    actor M as Dermatologista ou enfermagem
    participant W as SPA React
    participant PC as ProntuarioController
    participant PS as ProntuarioService
    participant IMG as ProcessadorDeImagem
    participant S3 as ArmazenamentoS3 (bucket privado)
    participant DB as PostgreSQL

    M->>W: escolhe a foto de uma lesão
    W->>PC: POST /api/v1/lesoes/{id}/fotos (multipart, até 20 MB)
    PC->>PC: @PreAuthorize (editar prontuário, ou leitura limitada da enfermagem)
    PC->>PS: enviarFoto(lesaoId, bytes, tipo, data, observação)
    PS->>DB: a lesão existe na clínica do usuário?
    PS->>PS: data no futuro é recusada (422)
    PS->>IMG: processar(bytes)
    IMG->>IMG: só JPEG ou PNG, limite de megapixels, no máximo 2 decodificações simultâneas
    IMG->>IMG: aplica a orientação e recodifica do zero, sem EXIF, GPS nem miniatura embutida
    IMG-->>PS: JPEG limpo e miniatura
    PS->>S3: grava clinicas/{clínica}/pacientes/{paciente}/fotos/{id}.jpg e a miniatura
    PS->>DB: grava FotoClinica e registra log_acesso (criação)
    PS-->>PC: foto com URLs assinadas de 5 minutos
    PC-->>W: 201
    Note over W,S3: a leitura usa URL assinada de 5 min direto do bucket; sem assinatura o bucket responde 403
```

Casos negados: recepção, financeiro e administrador recebem 403; imagem que não é JPEG ou PNG, ou grande demais em pixels, é recusada com 422 e nada vai ao bucket.
