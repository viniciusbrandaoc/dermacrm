package br.com.dermacrm.administracao.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Dados do profissional de saúde (seção 4.3): CRM, RQE e especialidade. */
@Embeddable
public record DadosProfissionais(String crm, @Column(name = "crm_uf") String crmUf, String rqe, String especialidade) {

    public boolean vazio() {
        return crm == null && rqe == null && especialidade == null;
    }
}
