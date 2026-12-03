-- Fase 8: direitos do titular (LGPD art. 18). Tudo da clínica: clinica_id em toda tabela.

-- Leads não convertidos há mais de 2 anos são anonimizados; a data fica registrada.
ALTER TABLE lead
    ADD COLUMN anonimizado_em TIMESTAMP WITH TIME ZONE;

-- Pedido de correção cadastral feito pelo titular. A recepção aplica a mudança pela tela de edição do paciente e
-- marca o pedido como atendido (ou recusa, com motivo).
CREATE TABLE pedido_titular
(
    id             UUID PRIMARY KEY,
    clinica_id     UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id    UUID                     NOT NULL REFERENCES paciente (id),
    campo          VARCHAR(30)              NOT NULL,
    valor_pedido   VARCHAR(500)             NOT NULL,
    status         VARCHAR(10)              NOT NULL DEFAULT 'ABERTO',
    motivo_recusa  VARCHAR(500),
    registrado_por UUID                     NOT NULL,
    atendido_por   UUID,
    atendido_em    TIMESTAMP WITH TIME ZONE,
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    versao         BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_pedido_titular_status CHECK (status IN ('ABERTO', 'ATENDIDO', 'RECUSADO')),
    CONSTRAINT ck_pedido_titular_recusa CHECK (status <> 'RECUSADO' OR motivo_recusa IS NOT NULL)
);
CREATE INDEX ix_pedido_titular_paciente ON pedido_titular (clinica_id, paciente_id, criado_em DESC);
