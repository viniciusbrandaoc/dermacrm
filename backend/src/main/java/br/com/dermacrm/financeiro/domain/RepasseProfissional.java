package br.com.dermacrm.financeiro.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Percentual de repasse de um profissional. Sem registro, vale o padrão de 40%. */
@Entity
@Table(name = "repasse_profissional")
public class RepasseProfissional extends EntidadeDaClinica {

    public static final BigDecimal PADRAO = new BigDecimal("40.00");

    @Column(name = "profissional_id", nullable = false, updatable = false)
    private UUID profissionalId;
    @Column(nullable = false)
    private BigDecimal percentual;

    protected RepasseProfissional() {
    }

    public RepasseProfissional(UUID profissionalId, BigDecimal percentual) {
        this.profissionalId = profissionalId;
        this.percentual = percentual;
    }

    public void definir(BigDecimal percentual) {
        this.percentual = percentual;
    }

    public UUID getProfissionalId() {
        return profissionalId;
    }
    public BigDecimal getPercentual() {
        return percentual;
    }
}
