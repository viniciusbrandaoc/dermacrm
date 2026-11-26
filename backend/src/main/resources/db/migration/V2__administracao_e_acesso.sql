-- Fase 1: estrutura da clínica, usuários, autenticação e auditoria.
-- Toda tabela de negócio tem clinica_id; o filtro por clínica é aplicado na aplicação.

CREATE TABLE clinica
(
    id            UUID PRIMARY KEY,
    nome          VARCHAR(160)             NOT NULL,
    cnpj          VARCHAR(14),
    telefone      VARCHAR(20),
    email         VARCHAR(160),
    dpo_nome      VARCHAR(160),
    dpo_email     VARCHAR(160),
    ativa         BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0
);

CREATE TABLE unidade
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    nome          VARCHAR(120)             NOT NULL,
    telefone      VARCHAR(20),
    cep           VARCHAR(8),
    logradouro    VARCHAR(160),
    numero        VARCHAR(20),
    complemento   VARCHAR(80),
    bairro        VARCHAR(80),
    cidade        VARCHAR(80),
    uf            VARCHAR(2),
    ativa         BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT uq_unidade_nome UNIQUE (clinica_id, nome)
);
CREATE INDEX ix_unidade_clinica ON unidade (clinica_id);

CREATE TABLE sala
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    unidade_id    UUID                     NOT NULL REFERENCES unidade (id),
    nome          VARCHAR(80)              NOT NULL,
    tipo          VARCHAR(30)              NOT NULL,
    ativa         BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT uq_sala_nome UNIQUE (unidade_id, nome)
);
CREATE INDEX ix_sala_clinica ON sala (clinica_id);

CREATE TABLE equipamento
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    unidade_id    UUID                     NOT NULL REFERENCES unidade (id),
    nome          VARCHAR(80)              NOT NULL,
    tipo          VARCHAR(30)              NOT NULL,
    numero_serie  VARCHAR(60),
    ativo         BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0
);
CREATE INDEX ix_equipamento_clinica ON equipamento (clinica_id);

CREATE TABLE usuario
(
    id                   UUID PRIMARY KEY,
    clinica_id           UUID                     NOT NULL REFERENCES clinica (id),
    nome                 VARCHAR(160)             NOT NULL,
    email                VARCHAR(160)             NOT NULL,
    senha_hash           VARCHAR(100),
    ativo                BOOLEAN                  NOT NULL DEFAULT TRUE,
    falhas_login         INT                      NOT NULL DEFAULT 0,
    bloqueado_ate        TIMESTAMP WITH TIME ZONE,
    totp_segredo         VARCHAR(200),
    totp_ativo           BOOLEAN                  NOT NULL DEFAULT FALSE,
    totp_ultimo_passo    BIGINT,
    crm                  VARCHAR(20),
    crm_uf               VARCHAR(2),
    rqe                  VARCHAR(20),
    especialidade        VARCHAR(80),
    criado_em            TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em        TIMESTAMP WITH TIME ZONE NOT NULL,
    versao               BIGINT                   NOT NULL DEFAULT 0
);
-- Email é o login: único no sistema inteiro, sem diferenciar maiúsculas.
CREATE UNIQUE INDEX uq_usuario_email ON usuario (lower(email));
CREATE INDEX ix_usuario_clinica ON usuario (clinica_id);

CREATE TABLE usuario_perfil
(
    usuario_id UUID        NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    perfil     VARCHAR(30) NOT NULL,
    PRIMARY KEY (usuario_id, perfil)
);

CREATE TABLE parametro_clinica
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL REFERENCES clinica (id),
    chave         VARCHAR(80)              NOT NULL,
    valor         VARCHAR(500)             NOT NULL,
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao        BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT uq_parametro UNIQUE (clinica_id, chave)
);

-- Refresh token opaco: só o hash fica no banco. Família para detectar reuso.
CREATE TABLE refresh_token
(
    id          UUID PRIMARY KEY,
    usuario_id  UUID                     NOT NULL REFERENCES usuario (id),
    familia_id  UUID                     NOT NULL,
    hash        VARCHAR(64)                 NOT NULL UNIQUE,
    expira_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    usado_em    TIMESTAMP WITH TIME ZONE,
    revogado_em TIMESTAMP WITH TIME ZONE,
    criado_em   TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX ix_refresh_familia ON refresh_token (familia_id);
CREATE INDEX ix_refresh_usuario ON refresh_token (usuario_id);

-- Token de recuperação de senha e de convite: só o hash, uso único.
CREATE TABLE token_senha
(
    id         UUID PRIMARY KEY,
    usuario_id UUID                     NOT NULL REFERENCES usuario (id),
    hash       VARCHAR(64)                 NOT NULL UNIQUE,
    tipo       VARCHAR(20)              NOT NULL,
    expira_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    usado_em   TIMESTAMP WITH TIME ZONE,
    criado_em  TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Trilha de acesso a dados clínicos e sensíveis (seção 6.2): nunca alterada nem apagada.
CREATE TABLE log_acesso
(
    id            UUID PRIMARY KEY,
    clinica_id    UUID                     NOT NULL,
    usuario_id    UUID                     NOT NULL,
    paciente_id   UUID,
    recurso       VARCHAR(60)              NOT NULL,
    recurso_id    UUID,
    acao          VARCHAR(20)              NOT NULL,
    ip            VARCHAR(45),
    correlacao_id VARCHAR(64),
    criado_em     TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX ix_log_acesso_paciente ON log_acesso (clinica_id, paciente_id, criado_em);
CREATE INDEX ix_log_acesso_usuario ON log_acesso (clinica_id, usuario_id, criado_em);

-- Hibernate Envers: revisão com o usuário que alterou.
CREATE SEQUENCE revisao_seq INCREMENT BY 50;
CREATE TABLE revisao
(
    id         BIGINT PRIMARY KEY,
    momento    BIGINT NOT NULL,
    usuario_id UUID
);

CREATE TABLE clinica_aud
(
    id        UUID     NOT NULL,
    rev       BIGINT   NOT NULL REFERENCES revisao (id),
    revtype   SMALLINT,
    nome      VARCHAR(160),
    cnpj      VARCHAR(14),
    telefone  VARCHAR(20),
    email     VARCHAR(160),
    dpo_nome  VARCHAR(160),
    dpo_email VARCHAR(160),
    ativa     BOOLEAN,
    criado_em TIMESTAMP WITH TIME ZONE,
    atualizado_em TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);

CREATE TABLE usuario_aud
(
    id            UUID     NOT NULL,
    rev           BIGINT   NOT NULL REFERENCES revisao (id),
    revtype       SMALLINT,
    clinica_id    UUID,
    nome          VARCHAR(160),
    email         VARCHAR(160),
    ativo         BOOLEAN,
    crm           VARCHAR(20),
    crm_uf        VARCHAR(2),
    rqe           VARCHAR(20),
    especialidade VARCHAR(80),
    criado_em     TIMESTAMP WITH TIME ZONE,
    atualizado_em TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);

CREATE TABLE usuario_perfil_aud
(
    rev        BIGINT      NOT NULL REFERENCES revisao (id),
    usuario_id UUID        NOT NULL,
    perfil     VARCHAR(30) NOT NULL,
    revtype    SMALLINT,
    PRIMARY KEY (rev, usuario_id, perfil)
);
