-- Campanhas de retorno: regra por procedimento (meses depois, mensagem curta) e o retorno programado
-- de cada atendimento realizado. A mensagem não leva dado clínico. Tudo da clínica.

CREATE TABLE regra_retorno
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    procedimento_id UUID                     NOT NULL REFERENCES procedimento (id),
    meses_depois    INT                      NOT NULL,
    mensagem        VARCHAR(300)             NOT NULL,
    ativa           BOOLEAN                  NOT NULL DEFAULT TRUE,
    excluida_em     TIMESTAMP WITH TIME ZONE,
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_regra_retorno_meses CHECK (meses_depois BETWEEN 1 AND 60)
);
CREATE INDEX ix_regra_retorno_clinica ON regra_retorno (clinica_id, procedimento_id);

-- Um retorno por atendimento e regra: o evento entregue duas vezes não duplica (restrição única).
CREATE TABLE retorno_programado
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    regra_id        UUID                     NOT NULL REFERENCES regra_retorno (id),
    paciente_id     UUID                     NOT NULL REFERENCES paciente (id),
    procedimento_id UUID                     NOT NULL REFERENCES procedimento (id),
    agendamento_id  UUID                     NOT NULL REFERENCES agendamento (id),
    data_prevista   DATE                     NOT NULL,
    mensagem        VARCHAR(300)             NOT NULL,
    status          VARCHAR(12)              NOT NULL,
    enviado_em      TIMESTAMP WITH TIME ZONE,
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_retorno_status CHECK (status IN ('PROGRAMADO', 'ENVIADO', 'CANCELADO')),
    CONSTRAINT uq_retorno_atendimento_regra UNIQUE (agendamento_id, regra_id)
);
CREATE INDEX ix_retorno_clinica_data ON retorno_programado (clinica_id, status, data_prevista);

-- A mensagem de retorno entra no registro de mensagens enviadas.
ALTER TABLE mensagem_enviada DROP CONSTRAINT ck_mensagem_tipo;
ALTER TABLE mensagem_enviada
    ADD CONSTRAINT ck_mensagem_tipo CHECK (tipo IN ('CONFIRMACAO', 'LEMBRETE', 'CANCELAMENTO', 'AVISO_LEAD', 'RETORNO'));
