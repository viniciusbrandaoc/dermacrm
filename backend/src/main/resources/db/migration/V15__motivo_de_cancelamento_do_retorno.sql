-- Por que o retorno foi cancelado (regra desativada, paciente inativo ou sem consentimento). Texto fixo, sem dado pessoal.
ALTER TABLE retorno_programado
    ADD COLUMN motivo_cancelamento VARCHAR(100);
