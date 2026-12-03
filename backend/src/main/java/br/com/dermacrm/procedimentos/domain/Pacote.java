package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Pacote de sessões vendido a um paciente. O saldo é quantidade menos sessões usadas. */
@Entity
@Table(name = "pacote")
public class Pacote extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "procedimento_id", nullable = false, updatable = false)
    private UUID procedimentoId;
    @Column(nullable = false, updatable = false)
    private int quantidade;
    @Column(name = "sessoes_usadas", nullable = false)
    private int sessoesUsadas;
    @Column(name = "valor_total", nullable = false, updatable = false)
    private BigDecimal valorTotal;
    @Column(nullable = false, updatable = false)
    private LocalDate validade;
    @Column(name = "cancelado_em")
    private Instant canceladoEm;
    @Column(name = "pago_em")
    private Instant pagoEm;
    @Column(name = "cancelado_por")
    private UUID canceladoPor;
    @Column(name = "motivo_cancelamento")
    private String motivoCancelamento;

    protected Pacote() {
    }

    public Pacote(UUID pacienteId, UUID procedimentoId, int quantidade, BigDecimal valorTotal, LocalDate validade) {
        this.pacienteId = pacienteId;
        this.procedimentoId = procedimentoId;
        this.quantidade = quantidade;
        this.valorTotal = valorTotal;
        this.validade = validade;
    }

    public int saldo() {
        return quantidade - sessoesUsadas;
    }

    /** Situação em uma data: cancelado vence tudo; depois a validade; depois o saldo. */
    public StatusPacote status(LocalDate hoje) {
        if (canceladoEm != null) {
            return StatusPacote.CANCELADO;
        }
        if (hoje.isAfter(validade)) {
            return StatusPacote.VENCIDO;
        }
        return saldo() <= 0 ? StatusPacote.ESGOTADO : StatusPacote.ATIVO;
    }

    public void usarSessao() {
        if (saldo() <= 0) {
            throw new IllegalStateException("Pacote sem saldo");
        }
        sessoesUsadas++;
    }

    public void devolverSessao() {
        if (sessoesUsadas <= 0) {
            throw new IllegalStateException("Nenhuma sessão para devolver");
        }
        sessoesUsadas--;
    }

    public void cancelar(UUID por, String motivo) {
        if (canceladoEm == null) {
            canceladoEm = Instant.now();
            canceladoPor = por;
            motivoCancelamento = motivo.trim();
        }
    }

    /** O pagamento só chega pelo financeiro; marcar duas vezes não muda a primeira data. */
    public void marcarPago(Instant quando) {
        if (pagoEm == null) {
            pagoEm = quando;
        }
    }

    public void desmarcarPago() {
        pagoEm = null;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getProcedimentoId() {
        return procedimentoId;
    }
    public int getQuantidade() {
        return quantidade;
    }
    public int getSessoesUsadas() {
        return sessoesUsadas;
    }
    public BigDecimal getValorTotal() {
        return valorTotal;
    }
    public LocalDate getValidade() {
        return validade;
    }
    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
    public UUID getCanceladoPor() {
        return canceladoPor;
    }
    public Instant getCanceladoEm() {
        return canceladoEm;
    }
    public Instant getPagoEm() {
        return pagoEm;
    }
}
