-- Fase 2, fechamento: lembretes de atendimento, lista de espera e trava das tarefas agendadas.

-- Trava do ShedLock: só uma instância roda cada tarefa por vez. Colunas sem fuso, como o ShedLock
-- espera com usingDbTime (ele grava e compara em UTC).
CREATE TABLE shedlock
(
    name       VARCHAR(64)              NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP(3)             NOT NULL,
    locked_at  TIMESTAMP(3)             NOT NULL,
    locked_by  VARCHAR(255)             NOT NULL
);

-- Um lembrete por agendamento, antecedência e horário alvo: reexecução ou segunda instância não
-- repete; remarcar muda o horário alvo e libera um lembrete novo.
CREATE TABLE lembrete_emitido
(
    id                 UUID PRIMARY KEY,
    clinica_id         UUID                     NOT NULL REFERENCES clinica (id),
    agendamento_id     UUID                     NOT NULL REFERENCES agendamento (id),
    antecedencia_horas INT                      NOT NULL,
    horario_alvo       TIMESTAMP WITH TIME ZONE NOT NULL,
    emitido_em         TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_lembrete_emitido UNIQUE (agendamento_id, antecedencia_horas, horario_alvo)
);
CREATE INDEX ix_lembrete_emitido_clinica ON lembrete_emitido (clinica_id);

CREATE TABLE lista_espera
(
    id              UUID PRIMARY KEY,
    clinica_id      UUID                     NOT NULL REFERENCES clinica (id),
    paciente_id     UUID                     NOT NULL REFERENCES paciente (id),
    profissional_id UUID REFERENCES usuario (id),
    periodo         VARCHAR(10)              NOT NULL,
    a_partir_de     DATE                     NOT NULL,
    observacao      VARCHAR(500),
    status          VARCHAR(10)              NOT NULL,
    criado_em       TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em   TIMESTAMP WITH TIME ZONE NOT NULL,
    versao          BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT ck_lista_espera_periodo CHECK (periodo IN ('MANHA', 'TARDE', 'QUALQUER')),
    CONSTRAINT ck_lista_espera_status CHECK (status IN ('ATIVA', 'ATENDIDA', 'REMOVIDA'))
);
-- Um paciente tem no máximo uma entrada ativa por profissional (sem preferência conta como um só).
CREATE UNIQUE INDEX uk_lista_espera_ativa ON lista_espera
    (clinica_id, paciente_id, COALESCE(profissional_id, '00000000-0000-0000-0000-000000000000'::uuid))
    WHERE status = 'ATIVA';
CREATE INDEX ix_lista_espera_clinica ON lista_espera (clinica_id, status, a_partir_de);

-- Envers: histórico das alterações da lista de espera, como nas demais entidades auditadas.
CREATE TABLE lista_espera_aud
(
    id              UUID   NOT NULL,
    rev             BIGINT NOT NULL REFERENCES revisao (id),
    revtype         SMALLINT,
    clinica_id      UUID,
    paciente_id     UUID,
    profissional_id UUID,
    periodo         VARCHAR(10),
    a_partir_de     DATE,
    observacao      VARCHAR(500),
    status          VARCHAR(10),
    criado_em       TIMESTAMP WITH TIME ZONE,
    atualizado_em   TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (id, rev)
);
