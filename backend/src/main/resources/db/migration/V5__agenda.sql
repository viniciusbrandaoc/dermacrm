-- Fase 2: agenda. A restrição de exclusão garante no banco que um profissional, uma sala ou um
-- equipamento nunca tenham dois agendamentos ativos sobrepostos, mesmo com reservas simultâneas.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE agendamento
(
    id                   UUID PRIMARY KEY,
    clinica_id           UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id          UUID                     NOT NULL REFERENCES paciente (id),
    profissional_id      UUID                     NOT NULL REFERENCES usuario (id),
    sala_id              UUID                     NOT NULL REFERENCES sala (id),
    equipamento_id       UUID REFERENCES equipamento (id),
    tipo                 VARCHAR(20)              NOT NULL,
    status               VARCHAR(20)              NOT NULL,
    inicio               TIMESTAMP WITH TIME ZONE NOT NULL,
    fim                  TIMESTAMP WITH TIME ZONE NOT NULL,
    observacoes          VARCHAR(1000),
    motivo_cancelamento  VARCHAR(500),
    criado_em            TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em        TIMESTAMP WITH TIME ZONE NOT NULL,
    versao               BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_agendamento_periodo CHECK (fim > inicio),
    CONSTRAINT ex_agendamento_profissional EXCLUDE USING gist (profissional_id WITH =, tstzrange(inicio, fim) WITH &&)
        WHERE (status NOT IN ('CANCELADO', 'FALTOU')),
    CONSTRAINT ex_agendamento_sala EXCLUDE USING gist (sala_id WITH =, tstzrange(inicio, fim) WITH &&)
        WHERE (status NOT IN ('CANCELADO', 'FALTOU')),
    CONSTRAINT ex_agendamento_equipamento EXCLUDE USING gist (equipamento_id WITH =, tstzrange(inicio, fim) WITH &&)
        WHERE (status NOT IN ('CANCELADO', 'FALTOU') AND equipamento_id IS NOT NULL)
);
CREATE INDEX ix_agendamento_periodo ON agendamento (clinica_id, inicio);
CREATE INDEX ix_agendamento_paciente ON agendamento (clinica_id, paciente_id, inicio);
