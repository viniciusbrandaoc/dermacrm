package br.com.dermacrm.relacionamento.domain;

/** Etapas do funil. CONVERTIDO só se alcança convertendo o lead em paciente. */
public enum StatusLead {
    NOVO, AVALIACAO_AGENDADA, ORCAMENTO_ENVIADO, CONVERTIDO, PERDIDO
}
