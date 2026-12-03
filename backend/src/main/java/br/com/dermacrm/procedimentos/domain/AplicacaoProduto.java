package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Produto, lote, validade e quantidade aplicados em um paciente. Nunca é apagada. */
@Entity
@Table(name = "aplicacao_produto")
public class AplicacaoProduto extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "produto_id", nullable = false, updatable = false)
    private UUID produtoId;
    @Column(nullable = false, updatable = false)
    private String lote;
    @Column(nullable = false, updatable = false)
    private LocalDate validade;
    @Column(nullable = false, updatable = false)
    private BigDecimal quantidade;
    @Column(name = "aplicado_por", nullable = false, updatable = false)
    private UUID aplicadoPor;
    @Column(name = "aplicado_em", nullable = false, updatable = false)
    private Instant aplicadoEm;

    protected AplicacaoProduto() {
    }

    public AplicacaoProduto(UUID pacienteId, UUID produtoId, String lote, LocalDate validade, BigDecimal quantidade,
            UUID aplicadoPor) {
        this.pacienteId = pacienteId;
        this.produtoId = produtoId;
        this.lote = lote.trim();
        this.validade = validade;
        this.quantidade = quantidade;
        this.aplicadoPor = aplicadoPor;
        this.aplicadoEm = Instant.now();
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getProdutoId() {
        return produtoId;
    }
    public String getLote() {
        return lote;
    }
    public LocalDate getValidade() {
        return validade;
    }
    public BigDecimal getQuantidade() {
        return quantidade;
    }
    public UUID getAplicadoPor() {
        return aplicadoPor;
    }
    public Instant getAplicadoEm() {
        return aplicadoEm;
    }
}
