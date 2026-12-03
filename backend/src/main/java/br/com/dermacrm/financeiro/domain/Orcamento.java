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
 * Proposta de procedimentos a um paciente. Só o rascunho se edita e se exclui; depois de enviado,
 * o orçamento só é aprovado ou recusado. A exclusão é lógica: o registro fica para o histórico.
 */
@Entity
@Table(name = "orcamento")
public class Orcamento extends EntidadeDaClinica {

    public record Dados(LocalDate validade, BigDecimal desconto, String observacao) {
    }

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusOrcamento status = StatusOrcamento.RASCUNHO;
    @Column(nullable = false)
    private LocalDate validade;
    @Column(nullable = false)
    private BigDecimal desconto;
    private String observacao;
    @Column(name = "enviado_em")
    private Instant enviadoEm;
    @Column(name = "decidido_em")
    private Instant decididoEm;
    @Column(name = "excluido_em")
    private Instant excluidoEm;

    protected Orcamento() {
    }

    public Orcamento(UUID pacienteId, Dados d) {
        this.pacienteId = pacienteId;
        copiar(d);
    }

    /** Só o rascunho muda. */
    public void atualizar(Dados d) {
        exigir(StatusOrcamento.RASCUNHO, "Só o rascunho pode ser alterado.");
        copiar(d);
    }

    public void enviar(Instant quando) {
        exigir(StatusOrcamento.RASCUNHO, "Só o rascunho pode ser enviado.");
        status = StatusOrcamento.ENVIADO;
        enviadoEm = quando;
    }

    public void aprovar(Instant quando) {
        exigir(StatusOrcamento.ENVIADO, "Só o orçamento enviado pode ser aprovado.");
        status = StatusOrcamento.APROVADO;
        decididoEm = quando;
    }

    public void recusar(Instant quando) {
        exigir(StatusOrcamento.ENVIADO, "Só o orçamento enviado pode ser recusado.");
        status = StatusOrcamento.RECUSADO;
        decididoEm = quando;
    }

    /** Idempotente: excluir o que já foi excluído não muda nada. */
    public void excluir(Instant quando) {
        if (excluidoEm != null) {
            return;
        }
        exigir(StatusOrcamento.RASCUNHO, "Só o rascunho pode ser excluído.");
        excluidoEm = quando;
    }

    public boolean excluido() {
        return excluidoEm != null;
    }

    private void exigir(StatusOrcamento esperado, String mensagem) {
        if (status != esperado) {
            throw new Erros.RegraViolada("orcamento-" + status.name().toLowerCase(), mensagem);
        }
    }

    private void copiar(Dados d) {
        this.validade = d.validade();
        this.desconto = d.desconto();
        this.observacao = d.observacao() == null || d.observacao().isBlank() ? null : d.observacao().trim();
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public StatusOrcamento getStatus() {
        return status;
    }
    public LocalDate getValidade() {
        return validade;
    }
    public BigDecimal getDesconto() {
        return desconto;
    }
    public String getObservacao() {
        return observacao;
    }
    public Instant getEnviadoEm() {
        return enviadoEm;
    }
    public Instant getDecididoEm() {
        return decididoEm;
    }
}
