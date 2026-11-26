-- Fase 2: cadastro de pacientes. CPF só cifrado (AES-GCM na aplicação) com hash HMAC para busca.
CREATE TABLE paciente
(
    id                      UUID PRIMARY KEY,
    clinica_id              UUID                     NOT NULL REFERENCES clinica (id),
    nome                    VARCHAR(160)             NOT NULL,
    nome_social             VARCHAR(160),
    data_nascimento         DATE                     NOT NULL,
    sexo                    VARCHAR(20)              NOT NULL,
    cpf_cifrado             VARCHAR(200),
    cpf_hash                VARCHAR(64),
    telefone                VARCHAR(20)              NOT NULL,
    telefone_digitos        VARCHAR(20)              NOT NULL,
    email                   VARCHAR(160),
    cep                     VARCHAR(8),
    logradouro              VARCHAR(160),
    numero                  VARCHAR(20),
    complemento             VARCHAR(80),
    bairro                  VARCHAR(80),
    cidade                  VARCHAR(80),
    uf                      VARCHAR(2),
    fototipo                VARCHAR(4),
    alergias                VARCHAR(1000),
    convenio                VARCHAR(80),
    numero_carteirinha      VARCHAR(40),
    observacoes             VARCHAR(2000),
    consentimento_lgpd      BOOLEAN                  NOT NULL DEFAULT FALSE,
    consentimento_lgpd_em   TIMESTAMP WITH TIME ZONE,
    consentimento_imagem    BOOLEAN                  NOT NULL DEFAULT FALSE,
    consentimento_imagem_em TIMESTAMP WITH TIME ZONE,
    ativo                   BOOLEAN                  NOT NULL DEFAULT TRUE,
    criado_em               TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em           TIMESTAMP WITH TIME ZONE NOT NULL,
    versao                  BIGINT                   NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX uq_paciente_cpf ON paciente (clinica_id, cpf_hash) WHERE cpf_hash IS NOT NULL;
CREATE INDEX ix_paciente_nome ON paciente (clinica_id, lower(nome));
CREATE INDEX ix_paciente_telefone ON paciente (clinica_id, telefone_digitos);
