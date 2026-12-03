package br.com.dermacrm.financeiro.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import br.com.dermacrm.compartilhado.web.Erros;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Cobrança emitida no gateway. Não existe caminho de tela para marcar como paga: quem chama
 * {@link #pagar} é o serviço do webhook.
 */
@Entity
@Table(name = "cobranca")
public class Cobranca extends EntidadeDaClinica {

    public record Dados(UUID pacienteId, UUID orcamentoId, UUID procedimentoId, UUID profissionalId,
            String descricao, BigDecimal valor, FormaDePagamento forma, LocalDate vencimento, String idExterno,
            String linkPagamento) {
    }

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "orcamento_id", updatable = false)
    private UUID orcamentoId;
    @Column(name = "procedimento_id", updatable = false)
    private UUID procedimentoId;
    @Column(name = "profissional_id", updatable = false)
    private UUID profissionalId;
    @Column(nullable = false, updatable = false)
    private String descricao;
    @Column(nullable = false, updatable = false)
    private BigDecimal valor;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private FormaDePagamento forma;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusCobranca status = StatusCobranca.PENDENTE;
    @Column(nullable = false, updatable = false)
    private LocalDate vencimento;
    @Column(name = "id_externo", nullable = false, updatable = false)
    private String idExterno;
    @Column(name = "link_pagamento", nullable = false, updatable = false)
    private String linkPagamento;
    @Column(name = "pago_em")
    private Instant pagoEm;
    @Column(name = "estornado_em")
    private Instant estornadoEm;
    @Column(name = "cancelado_em")
    private Instant canceladoEm;

    protected Cobranca() {
    }

    public Cobranca(Dados d) {
        this.pacienteId = d.pacienteId();
        this.orcamentoId = d.orcamentoId();
        this.procedimentoId = d.procedimentoId();
        this.profissionalId = d.profissionalId();
        this.descricao = d.descricao().trim();
        this.valor = d.valor();
        this.forma = d.forma();
        this.vencimento = d.vencimento();
        this.idExterno = d.idExterno();
        this.linkPagamento = d.linkPagamento();
    }

    /** Só o webhook chama. Devolve falso se a cobrança já não está pendente (nada muda). */
    public boolean pagar(Instant quando) {
        if (status != StatusCobranca.PENDENTE) {
            return false;
        }
        status = StatusCobranca.PAGO;
        pagoEm = quando;
        return true;
    }

    /** Só o webhook chama. Só o que foi pago se estorna. */
    public boolean estornar(Instant quando) {
        if (status != StatusCobranca.PAGO) {
            return false;
        }
        status = StatusCobranca.ESTORNADO;
        estornadoEm = quando;
        return true;
    }

    public void cancelar(Instant quando) {
        if (status != StatusCobranca.PENDENTE) {
            throw new Erros.RegraViolada("cobranca-nao-pendente", "Só a cobrança pendente pode ser cancelada.");
        }
        status = StatusCobranca.CANCELADO;
        canceladoEm = quando;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getOrcamentoId() {
        return orcamentoId;
    }
    public UUID getProcedimentoId() {
        return procedimentoId;
    }
    public UUID getProfissionalId() {
        return profissionalId;
    }
    public String getDescricao() {
        return descricao;
    }
    public BigDecimal getValor() {
        return valor;
    }
    public FormaDePagamento getForma() {
        return forma;
    }
    public StatusCobranca getStatus() {
        return status;
    }
    public LocalDate getVencimento() {
        return vencimento;
    }
    public String getIdExterno() {
        return idExterno;
    }
    public String getLinkPagamento() {
        return linkPagamento;
    }
    public Instant getPagoEm() {
        return pagoEm;
    }
    public Instant getEstornadoEm() {
        return estornadoEm;
    }
    public Instant getCanceladoEm() {
        return canceladoEm;
    }
}
