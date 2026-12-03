-- Documentos do prontuário (fase 3): receita, atestado e laudo em PDF.
-- São registros de emissão: ficam imutáveis e nada é apagado, nem por SQL direto (LGPD art. 11).
-- O PDF de receita e de atestado é gerado sob demanda a partir destes dados; o laudo fica no bucket privado.

CREATE TABLE receita
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id     UUID                     NOT NULL REFERENCES paciente (id),
    profissional_id UUID                     NOT NULL REFERENCES usuario (id),
    itens           JSONB                    NOT NULL,
    observacao      VARCHAR(500),
    emitida_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_receita_itens CHECK (jsonb_typeof(itens) = 'array' AND jsonb_array_length(itens) > 0)
);
CREATE INDEX ix_receita_paciente ON receita (clinica_id, paciente_id, emitida_em DESC);

CREATE TABLE atestado
(
    id               UUID PRIMARY KEY,
    clinica_id       UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id      UUID                     NOT NULL REFERENCES paciente (id),
    profissional_id  UUID                     NOT NULL REFERENCES usuario (id),
    dias_afastamento INTEGER                  NOT NULL,
    data_atestado    DATE                     NOT NULL,
    cid              VARCHAR(8),
    cid_autorizado   BOOLEAN                  NOT NULL DEFAULT FALSE,
    observacao       VARCHAR(500),
    emitido_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    criado_em        TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em    TIMESTAMP WITH TIME ZONE NOT NULL,
    versao           BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_atestado_dias CHECK (dias_afastamento BETWEEN 0 AND 365),
    CONSTRAINT ck_atestado_cid CHECK (cid IS NULL OR cid ~ '^[A-Z][0-9]{2}(\.[0-9])?$'),
    -- O CID só é gravado quando o paciente autorizou.
    CONSTRAINT ck_atestado_cid_autorizado CHECK (cid IS NULL OR cid_autorizado)
);
CREATE INDEX ix_atestado_paciente ON atestado (clinica_id, paciente_id, emitido_em DESC);

CREATE TABLE laudo
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id   UUID                     NOT NULL REFERENCES paciente (id),
    titulo        VARCHAR(160)             NOT NULL,
    chave         VARCHAR(300)             NOT NULL UNIQUE,
    tamanho_bytes BIGINT                   NOT NULL,
    enviado_por   UUID                     NOT NULL REFERENCES usuario (id),
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0
);
CREATE INDEX ix_laudo_paciente ON laudo (clinica_id, paciente_id, criado_em DESC);

-- Documento emitido nunca é apagado nem alterado, e TRUNCATE também é recusado.
CREATE FUNCTION documento_imutavel() RETURNS trigger AS
$$
BEGIN
    RAISE EXCEPTION 'Documento do prontuário não é apagado nem alterado (%).', TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_receita_sem_exclusao BEFORE DELETE ON receita FOR EACH ROW EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_receita_sem_truncate BEFORE TRUNCATE ON receita FOR EACH STATEMENT EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_receita_imutavel BEFORE UPDATE ON receita FOR EACH ROW EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_atestado_sem_exclusao BEFORE DELETE ON atestado FOR EACH ROW EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_atestado_sem_truncate BEFORE TRUNCATE ON atestado FOR EACH STATEMENT EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_atestado_imutavel BEFORE UPDATE ON atestado FOR EACH ROW EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_laudo_sem_exclusao BEFORE DELETE ON laudo FOR EACH ROW EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_laudo_sem_truncate BEFORE TRUNCATE ON laudo FOR EACH STATEMENT EXECUTE FUNCTION documento_imutavel();
CREATE TRIGGER tg_laudo_imutavel BEFORE UPDATE ON laudo FOR EACH ROW EXECUTE FUNCTION documento_imutavel();
