-- Prontuário dermatológico (fase 3). Nada aqui é apagado fisicamente (LGPD art. 11 e Lei 13.787/2018):
-- evolução errada é invalidada com motivo, lesão curada vira "resolvida" e o trigger recusa DELETE.

CREATE TABLE anamnese
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id   UUID                     NOT NULL REFERENCES paciente (id),
    dados         JSONB                    NOT NULL DEFAULT '{}'::jsonb,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT uk_anamnese_paciente UNIQUE (clinica_id, paciente_id)
);

CREATE TABLE evolucao
(
    id                 UUID PRIMARY KEY,
    clinica_id         UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id        UUID                     NOT NULL REFERENCES paciente (id),
    agendamento_id     UUID REFERENCES agendamento (id),
    profissional_id    UUID                     NOT NULL REFERENCES usuario (id),
    queixa             TEXT,
    exame_fisico       TEXT,
    hipotese_cid       VARCHAR(8),
    hipotese_descricao VARCHAR(200),
    conduta            TEXT,
    prescricao         TEXT,
    status             VARCHAR(20)              NOT NULL,
    assinada_em        TIMESTAMP WITH TIME ZONE,
    invalidada_em      TIMESTAMP WITH TIME ZONE,
    motivo_invalidacao VARCHAR(500),
    criado_em          TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    versao             BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_evolucao_status CHECK (status IN ('RASCUNHO', 'ASSINADA', 'INVALIDADA')),
    CONSTRAINT ck_evolucao_cid CHECK (hipotese_cid IS NULL OR hipotese_cid ~ '^[A-Z][0-9]{2}(\.[0-9])?$'),
    CONSTRAINT ck_evolucao_assinada CHECK (status = 'RASCUNHO' OR assinada_em IS NOT NULL OR status = 'INVALIDADA'),
    CONSTRAINT ck_evolucao_invalidada CHECK (status <> 'INVALIDADA' OR motivo_invalidacao IS NOT NULL)
);
CREATE INDEX ix_evolucao_paciente ON evolucao (clinica_id, paciente_id, criado_em DESC);

CREATE TABLE lesao
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id   UUID                     NOT NULL REFERENCES paciente (id),
    vista         VARCHAR(10)              NOT NULL,
    pos_x         NUMERIC(5, 2)            NOT NULL,
    pos_y         NUMERIC(5, 2)            NOT NULL,
    regiao        VARCHAR(80)              NOT NULL,
    descricao     VARCHAR(1000),
    situacao      VARCHAR(20)              NOT NULL,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_lesao_vista CHECK (vista IN ('FRENTE', 'COSTAS')),
    CONSTRAINT ck_lesao_situacao CHECK (situacao IN ('EM_ACOMPANHAMENTO', 'RESOLVIDA')),
    CONSTRAINT ck_lesao_posicao CHECK (pos_x BETWEEN 0 AND 100 AND pos_y BETWEEN 0 AND 100)
);
CREATE INDEX ix_lesao_paciente ON lesao (clinica_id, paciente_id);

CREATE TABLE foto_clinica
(
    id               UUID PRIMARY KEY,
    clinica_id       UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id      UUID                     NOT NULL REFERENCES paciente (id),
    lesao_id         UUID                     NOT NULL REFERENCES lesao (id),
    tipo             VARCHAR(20)              NOT NULL,
    chave            VARCHAR(300)             NOT NULL UNIQUE,
    chave_miniatura  VARCHAR(300)             NOT NULL UNIQUE,
    largura          INTEGER                  NOT NULL,
    altura           INTEGER                  NOT NULL,
    tamanho_bytes    BIGINT                   NOT NULL,
    tirada_em        DATE                     NOT NULL,
    observacao       VARCHAR(500),
    enviada_por      UUID                     NOT NULL REFERENCES usuario (id),
    criado_em        TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em    TIMESTAMP WITH TIME ZONE NOT NULL,
    versao           BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_foto_tipo CHECK (tipo IN ('CLINICA', 'DERMATOSCOPICA'))
);
CREATE INDEX ix_foto_lesao ON foto_clinica (clinica_id, lesao_id, tirada_em);

-- Prontuário nunca é apagado fisicamente, nem por SQL direto.
CREATE FUNCTION prontuario_sem_exclusao() RETURNS trigger AS
$$
BEGIN
    RAISE EXCEPTION 'Prontuário não é apagado: use invalidação ou situação resolvida (%).', TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_anamnese_sem_exclusao BEFORE DELETE ON anamnese FOR EACH ROW EXECUTE FUNCTION prontuario_sem_exclusao();
CREATE TRIGGER tg_evolucao_sem_exclusao BEFORE DELETE ON evolucao FOR EACH ROW EXECUTE FUNCTION prontuario_sem_exclusao();
CREATE TRIGGER tg_lesao_sem_exclusao BEFORE DELETE ON lesao FOR EACH ROW EXECUTE FUNCTION prontuario_sem_exclusao();
CREATE TRIGGER tg_foto_sem_exclusao BEFORE DELETE ON foto_clinica FOR EACH ROW EXECUTE FUNCTION prontuario_sem_exclusao();

-- Evolução assinada não muda de conteúdo; só pode ser invalidada com motivo.
CREATE FUNCTION evolucao_assinada_imutavel() RETURNS trigger AS
$$
BEGIN
    IF OLD.status = 'ASSINADA' AND (NEW.status <> 'INVALIDADA'
        OR NEW.queixa IS DISTINCT FROM OLD.queixa OR NEW.exame_fisico IS DISTINCT FROM OLD.exame_fisico
        OR NEW.hipotese_cid IS DISTINCT FROM OLD.hipotese_cid
        OR NEW.hipotese_descricao IS DISTINCT FROM OLD.hipotese_descricao
        OR NEW.conduta IS DISTINCT FROM OLD.conduta OR NEW.prescricao IS DISTINCT FROM OLD.prescricao) THEN
        RAISE EXCEPTION 'Evolução assinada não pode ser alterada.';
    END IF;
    IF OLD.status = 'INVALIDADA' THEN
        RAISE EXCEPTION 'Evolução invalidada não pode ser alterada.';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_evolucao_assinada_imutavel BEFORE UPDATE ON evolucao FOR EACH ROW EXECUTE FUNCTION evolucao_assinada_imutavel();

-- Histórico de alterações (Hibernate Envers).
CREATE TABLE anamnese_aud
(
    id            UUID   NOT NULL,
    rev           BIGINT NOT NULL REFERENCES revisao (id),
    revtype       SMALLINT,
    clinica_id    UUID,
    paciente_id   UUID,
    dados         JSONB,
    criado_em     TIMESTAMP WITH TIME ZONE,
    atualizado_em TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);

CREATE TABLE evolucao_aud
(
    id                 UUID   NOT NULL,
    rev                BIGINT NOT NULL REFERENCES revisao (id),
    revtype            SMALLINT,
    clinica_id         UUID,
    paciente_id        UUID,
    agendamento_id     UUID,
    profissional_id    UUID,
    queixa             TEXT,
    exame_fisico       TEXT,
    hipotese_cid       VARCHAR(8),
    hipotese_descricao VARCHAR(200),
    conduta            TEXT,
    prescricao         TEXT,
    status             VARCHAR(20),
    assinada_em        TIMESTAMP WITH TIME ZONE,
    invalidada_em      TIMESTAMP WITH TIME ZONE,
    motivo_invalidacao VARCHAR(500),
    criado_em          TIMESTAMP WITH TIME ZONE,
    atualizado_em      TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);

CREATE TABLE lesao_aud
(
    id            UUID   NOT NULL,
    rev           BIGINT NOT NULL REFERENCES revisao (id),
    revtype       SMALLINT,
    clinica_id    UUID,
    paciente_id   UUID,
    vista         VARCHAR(10),
    pos_x         NUMERIC(5, 2),
    pos_y         NUMERIC(5, 2),
    regiao        VARCHAR(80),
    descricao     VARCHAR(1000),
    situacao      VARCHAR(20),
    criado_em     TIMESTAMP WITH TIME ZONE,
    atualizado_em TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);

CREATE TABLE foto_clinica_aud
(
    id              UUID   NOT NULL,
    rev             BIGINT NOT NULL REFERENCES revisao (id),
    revtype         SMALLINT,
    clinica_id      UUID,
    paciente_id     UUID,
    lesao_id        UUID,
    tipo            VARCHAR(20),
    chave           VARCHAR(300),
    chave_miniatura VARCHAR(300),
    largura         INTEGER,
    altura          INTEGER,
    tamanho_bytes   BIGINT,
    tirada_em       DATE,
    observacao      VARCHAR(500),
    enviada_por     UUID,
    criado_em       TIMESTAMP WITH TIME ZONE,
    atualizado_em   TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);
