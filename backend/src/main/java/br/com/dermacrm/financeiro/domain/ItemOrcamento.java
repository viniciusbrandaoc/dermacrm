package br.com.dermacrm.financeiro.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Linha do orçamento: procedimento do catálogo, quantidade e preço combinado. */
@Entity
@Table(name = "item_orcamento")
public class ItemOrcamento extends EntidadeDaClinica {

    @Column(name = "orcamento_id", nullable = false, updatable = false)
    private UUID orcamentoId;
    @Column(name = "procedimento_id", nullable = false, updatable = false)
    private UUID procedimentoId;
    @Column(nullable = false, updatable = false)
    private int quantidade;
    @Column(name = "preco_unitario", nullable = false, updatable = false)
    private BigDecimal precoUnitario;
    @Column(name = "pacote_id")
    private UUID pacoteId;

    protected ItemOrcamento() {
    }

    public ItemOrcamento(UUID orcamentoId, UUID procedimentoId, int quantidade, BigDecimal precoUnitario) {
        this.orcamentoId = orcamentoId;
        this.procedimentoId = procedimentoId;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
    }

    public BigDecimal subtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    public void vincularPacote(UUID pacoteId) {
        this.pacoteId = pacoteId;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getOrcamentoId() {
        return orcamentoId;
    }
    public UUID getProcedimentoId() {
        return procedimentoId;
    }
    public int getQuantidade() {
        return quantidade;
    }
    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }
    public UUID getPacoteId() {
        return pacoteId;
    }
}
