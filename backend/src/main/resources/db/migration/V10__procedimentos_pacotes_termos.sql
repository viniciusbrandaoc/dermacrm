-- Fase 4: catálogo de procedimentos, pacotes com saldo de sessões, produtos aplicados e termos de
-- consentimento. Tudo pertence a uma clínica. Termo assinado e aplicação de produto nunca são apagados.

CREATE TABLE procedimento
(
    id                     UUID PRIMARY KEY,
    clinica_id             UUID                     NOT NULL REFERENCES clinica (id),
    nome                   VARCHAR(120)             NOT NULL,
    categoria              VARCHAR(20)              NOT NULL,
    duracao_minutos        INT                      NOT NULL,
    preco                  NUMERIC(12, 2)           NOT NULL,
    intervalo_retorno_dias INT,
    ativo                  BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em              TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em          TIMESTAMP WITH TIME ZONE NOT NULL,
    versao                 BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_procedimento_duracao CHECK (duracao_minutos BETWEEN 1 AND 480),
    CONSTRAINT ck_procedimento_preco CHECK (preco >= 0),
    CONSTRAINT ck_procedimento_retorno CHECK (intervalo_retorno_dias IS NULL OR intervalo_retorno_dias > 0)
);
CREATE UNIQUE INDEX uk_procedimento_nome ON procedimento (clinica_id, lower(nome));

CREATE TABLE produto
(
    id             UUID PRIMARY KEY,
    clinica_id     UUID                     NOT NULL REFERENCES clinica (id),
    nome           VARCHAR(120)             NOT NULL,
    fabricante     VARCHAR(120),
    unidade_medida VARCHAR(20)              NOT NULL,
    ativo          BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    versao         BIGINT                   NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX uk_produto_nome ON produto (clinica_id, lower(nome));

-- Pacote vendido a um paciente. sessoes_usadas conta reservadas e consumidas; a trava de linha no
-- serviço e este CHECK garantem que o saldo nunca fique negativo, mesmo com reservas simultâneas.
CREATE TABLE pacote
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id     UUID                     NOT NULL REFERENCES paciente (id),
    procedimento_id UUID                     NOT NULL REFERENCES procedimento (id),
    quantidade      INT                      NOT NULL,
    sessoes_usadas  INT                      NOT NULL DEFAULT 0,
    valor_total     NUMERIC(12, 2)           NOT NULL,
    validade        DATE                     NOT NULL,
    cancelado_em    TIMESTAMP WITH TIME ZONE,
    cancelado_por   UUID REFERENCES usuario (id),
    motivo_cancelamento VARCHAR(500),
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_pacote_quantidade CHECK (quantidade BETWEEN 1 AND 100),
    CONSTRAINT ck_pacote_saldo CHECK (sessoes_usadas >= 0 AND sessoes_usadas <= quantidade),
    CONSTRAINT ck_pacote_valor CHECK (valor_total >= 0)
);
CREATE INDEX ix_pacote_paciente ON pacote (clinica_id, paciente_id, criado_em);

-- Uma sessão por agendamento: a unicidade impede consumir a mesma sessão duas vezes.
CREATE TABLE sessao_pacote
(
    id             UUID PRIMARY KEY,
    clinica_id     UUID                     NOT NULL REFERENCES clinica (id),
    pacote_id      UUID                     NOT NULL REFERENCES pacote (id),
    agendamento_id UUID                     NOT NULL REFERENCES agendamento (id),
    status         VARCHAR(20)              NOT NULL,
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    versao         BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT uk_sessao_pacote_agendamento UNIQUE (agendamento_id)
);
CREATE INDEX ix_sessao_pacote_pacote ON sessao_pacote (pacote_id);

-- O agendamento guarda só o vínculo; a regra do saldo mora em procedimentos.
ALTER TABLE agendamento
    ADD COLUMN procedimento_id UUID REFERENCES procedimento (id),
    ADD COLUMN pacote_id       UUID REFERENCES pacote (id);

CREATE TABLE aplicacao_produto
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id   UUID                     NOT NULL REFERENCES paciente (id),
    produto_id    UUID                     NOT NULL REFERENCES produto (id),
    lote          VARCHAR(60)              NOT NULL,
    validade      DATE                     NOT NULL,
    quantidade    NUMERIC(10, 2)           NOT NULL,
    aplicado_por  UUID                     NOT NULL REFERENCES usuario (id),
    aplicado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_aplicacao_quantidade CHECK (quantidade > 0)
);
CREATE INDEX ix_aplicacao_produto_paciente ON aplicacao_produto (clinica_id, paciente_id, aplicado_em);

CREATE TABLE modelo_termo
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    titulo        VARCHAR(160)             NOT NULL,
    conteudo      TEXT                     NOT NULL,
    versao_texto  INT                      NOT NULL DEFAULT 1,
    ativo         BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0
);
CREATE INDEX ix_modelo_termo_clinica ON modelo_termo (clinica_id);

-- Guarda a cópia do texto assinado: mudar o modelo depois não altera o que o paciente assinou.
CREATE TABLE termo_assinado
(
    id             UUID PRIMARY KEY,
    clinica_id     UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id    UUID                     NOT NULL REFERENCES paciente (id),
    modelo_id      UUID                     NOT NULL REFERENCES modelo_termo (id),
    titulo         VARCHAR(160)             NOT NULL,
    conteudo       TEXT                     NOT NULL,
    versao_texto   INT                      NOT NULL,
    nome_assinante VARCHAR(160)             NOT NULL,
    ip             VARCHAR(45)              NOT NULL,
    colhido_por    UUID                     NOT NULL REFERENCES usuario (id),
    assinado_em    TIMESTAMP WITH TIME ZONE NOT NULL,
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    versao         BIGINT                   NOT NULL DEFAULT 0
);
CREATE INDEX ix_termo_assinado_paciente ON termo_assinado (clinica_id, paciente_id, assinado_em);

-- Termo assinado e aplicação de produto são registro legal e clínico: o banco recusa alterar, apagar
-- ou esvaziar, mesmo para quem tem acesso direto (como prontuario_sem_exclusao na fase 3).
CREATE FUNCTION registro_imutavel() RETURNS trigger AS
$$
BEGIN
    RAISE EXCEPTION 'Registro imutável: % não pode ser alterado nem apagado', TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_termo_assinado_imutavel BEFORE UPDATE OR DELETE ON termo_assinado FOR EACH ROW EXECUTE FUNCTION registro_imutavel();
CREATE TRIGGER tg_termo_assinado_sem_truncate BEFORE TRUNCATE ON termo_assinado FOR EACH STATEMENT EXECUTE FUNCTION registro_imutavel();
CREATE TRIGGER tg_aplicacao_produto_imutavel BEFORE UPDATE OR DELETE ON aplicacao_produto FOR EACH ROW EXECUTE FUNCTION registro_imutavel();
CREATE TRIGGER tg_aplicacao_produto_sem_truncate BEFORE TRUNCATE ON aplicacao_produto FOR EACH STATEMENT EXECUTE FUNCTION registro_imutavel();
