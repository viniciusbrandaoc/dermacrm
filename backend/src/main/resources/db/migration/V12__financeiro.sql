-- Fase 6: orçamentos, cobranças, repasse por profissional e eventos de pagamento já processados.
-- Tudo pertence a uma clínica. O pagamento só vira PAGO pelo webhook do gateway (nunca pela tela).

-- O financeiro marca o pacote como pago pela API de procedimentos.
ALTER TABLE pacote
    ADD COLUMN pago_em TIMESTAMP WITH TIME ZONE;

CREATE TABLE orcamento
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id   UUID                     NOT NULL REFERENCES paciente (id),
    status        VARCHAR(20)              NOT NULL,
    validade      DATE                     NOT NULL,
    desconto      NUMERIC(12, 2)           NOT NULL DEFAULT 0,
    observacao    VARCHAR(500),
    enviado_em    TIMESTAMP WITH TIME ZONE,
    decidido_em   TIMESTAMP WITH TIME ZONE,
    excluido_em   TIMESTAMP WITH TIME ZONE,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_orcamento_status CHECK (status IN ('RASCUNHO', 'ENVIADO', 'APROVADO', 'RECUSADO')),
    CONSTRAINT ck_orcamento_desconto CHECK (desconto >= 0)
);
CREATE INDEX ix_orcamento_paciente ON orcamento (clinica_id, paciente_id, criado_em);

CREATE TABLE item_orcamento
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    orcamento_id    UUID                     NOT NULL REFERENCES orcamento (id),
    procedimento_id UUID                     NOT NULL REFERENCES procedimento (id),
    quantidade      INT                      NOT NULL,
    preco_unitario  NUMERIC(12, 2)           NOT NULL,
    pacote_id       UUID REFERENCES pacote (id),
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_item_orcamento_quantidade CHECK (quantidade BETWEEN 1 AND 100),
    CONSTRAINT ck_item_orcamento_preco CHECK (preco_unitario >= 0)
);
CREATE INDEX ix_item_orcamento_orcamento ON item_orcamento (clinica_id, orcamento_id);

-- id_externo é o identificador da cobrança no gateway: o webhook acha a cobrança por ele.
CREATE TABLE cobranca
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id     UUID                     NOT NULL REFERENCES paciente (id),
    orcamento_id    UUID REFERENCES orcamento (id),
    procedimento_id UUID REFERENCES procedimento (id),
    profissional_id UUID REFERENCES usuario (id),
    descricao       VARCHAR(200)             NOT NULL,
    valor           NUMERIC(12, 2)           NOT NULL,
    forma           VARCHAR(20)              NOT NULL,
    status          VARCHAR(20)              NOT NULL,
    vencimento      DATE                     NOT NULL,
    id_externo      VARCHAR(120)             NOT NULL,
    link_pagamento  VARCHAR(500)             NOT NULL,
    pago_em         TIMESTAMP WITH TIME ZONE,
    estornado_em    TIMESTAMP WITH TIME ZONE,
    cancelado_em    TIMESTAMP WITH TIME ZONE,
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_cobranca_valor CHECK (valor > 0),
    CONSTRAINT ck_cobranca_forma CHECK (forma IN ('PIX', 'BOLETO', 'CARTAO')),
    CONSTRAINT ck_cobranca_status CHECK (status IN ('PENDENTE', 'PAGO', 'CANCELADO', 'ESTORNADO'))
);
CREATE UNIQUE INDEX uk_cobranca_id_externo ON cobranca (id_externo);
-- Uma cobrança viva (pendente ou paga) por orçamento: a segunda quitaria o mesmo orçamento de novo.
CREATE UNIQUE INDEX uk_cobranca_orcamento_viva ON cobranca (orcamento_id)
    WHERE orcamento_id IS NOT NULL AND status IN ('PENDENTE', 'PAGO');
CREATE INDEX ix_cobranca_paciente ON cobranca (clinica_id, paciente_id, criado_em);
CREATE INDEX ix_cobranca_pagamento ON cobranca (clinica_id, status, pago_em);

CREATE TABLE repasse_profissional
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    profissional_id UUID                     NOT NULL REFERENCES usuario (id),
    percentual      NUMERIC(5, 2)            NOT NULL,
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_repasse_percentual CHECK (percentual BETWEEN 0 AND 100)
);
CREATE UNIQUE INDEX uk_repasse_profissional ON repasse_profissional (clinica_id, profissional_id);

-- Idempotência do webhook: o id do evento do gateway entra uma única vez. A chave primária global
-- é o que impede o mesmo evento de ter efeito duas vezes, mesmo com entregas simultâneas.
CREATE TABLE evento_pagamento_processado
(
    id_evento     VARCHAR(120) PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    cobranca_id   UUID                     NOT NULL REFERENCES cobranca (id),
    tipo          VARCHAR(30)              NOT NULL,
    processado_em TIMESTAMP WITH TIME ZONE NOT NULL
);
