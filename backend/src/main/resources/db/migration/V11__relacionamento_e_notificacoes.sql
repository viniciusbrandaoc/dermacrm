-- Fase 5: funil de leads, NPS, mensagens enviadas e controle de eventos já processados.
-- Tudo da clínica: clinica_id em toda tabela, filtrado pelo tenant do Hibernate.

CREATE TABLE lead
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    nome          VARCHAR(160)             NOT NULL,
    telefone      VARCHAR(30)              NOT NULL,
    email         VARCHAR(160),
    origem        VARCHAR(20)              NOT NULL,
    interesse     VARCHAR(200),
    status        VARCHAR(20)              NOT NULL,
    motivo_perda  VARCHAR(300),
    paciente_id   UUID REFERENCES paciente (id),
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_lead_origem CHECK (origem IN ('INSTAGRAM', 'INDICACAO', 'SITE', 'GOOGLE', 'WHATSAPP', 'OUTRO')),
    CONSTRAINT ck_lead_status CHECK (status IN
                                     ('NOVO', 'AVALIACAO_AGENDADA', 'ORCAMENTO_ENVIADO', 'CONVERTIDO', 'PERDIDO')),
    CONSTRAINT ck_lead_perdido_com_motivo CHECK (status <> 'PERDIDO' OR motivo_perda IS NOT NULL)
);
CREATE INDEX ix_lead_clinica_status ON lead (clinica_id, status, criado_em DESC);

-- Nota de 0 a 10 que o paciente deu à clínica. O comentário é livre e não deve ter dado clínico.
CREATE TABLE nps_resposta
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id   UUID                     NOT NULL REFERENCES paciente (id),
    nota          INT                      NOT NULL,
    comentario    VARCHAR(500),
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_nps_nota CHECK (nota BETWEEN 0 AND 10)
);
CREATE INDEX ix_nps_clinica ON nps_resposta (clinica_id, criado_em DESC);

-- Registro de cada mensagem preparada para o paciente (ou aviso à recepção). O destino fica
-- mascarado: o número completo nunca é copiado para esta tabela.
CREATE TABLE mensagem_enviada
(
    id             UUID PRIMARY KEY,
    clinica_id     UUID                     NOT NULL REFERENCES clinica (id),
    canal          VARCHAR(10)              NOT NULL,
    tipo           VARCHAR(20)              NOT NULL,
    status         VARCHAR(10)              NOT NULL,
    destino        VARCHAR(160)             NOT NULL,
    conteudo       VARCHAR(1000)            NOT NULL,
    paciente_id    UUID REFERENCES paciente (id),
    agendamento_id UUID REFERENCES agendamento (id),
    tentativas     INT                      NOT NULL DEFAULT 1,
    erro           VARCHAR(300),
    resposta       VARCHAR(10),
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    versao         BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_mensagem_canal CHECK (canal IN ('WHATSAPP', 'EMAIL', 'SISTEMA')),
    CONSTRAINT ck_mensagem_tipo CHECK (tipo IN ('CONFIRMACAO', 'LEMBRETE', 'CANCELAMENTO', 'AVISO_LEAD')),
    CONSTRAINT ck_mensagem_status CHECK (status IN ('ENVIADA', 'FALHA')),
    CONSTRAINT ck_mensagem_resposta CHECK (resposta IS NULL OR resposta IN ('CONFIRMOU', 'CANCELOU'))
);
CREATE INDEX ix_mensagem_clinica ON mensagem_enviada (clinica_id, criado_em DESC);
CREATE INDEX ix_mensagem_clinica_status ON mensagem_enviada (clinica_id, status);

-- Idempotência dos consumidores: o mesmo evento entregue duas vezes gera uma só mensagem. A chave é
-- montada a partir do tipo do evento e dos seus identificadores.
CREATE TABLE evento_processado
(
    id            VARCHAR(200) PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    processado_em TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX ix_evento_processado_clinica ON evento_processado (clinica_id);
