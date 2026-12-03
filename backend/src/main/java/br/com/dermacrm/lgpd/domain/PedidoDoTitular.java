package br.com.dermacrm.lgpd.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Pedido de correção cadastral do titular. Só muda de ABERTO para ATENDIDO ou RECUSADO, uma vez. */
@Entity
@Table(name = "pedido_titular")
public class PedidoDoTitular extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private CampoCadastral campo;
    @Column(name = "valor_pedido", nullable = false, updatable = false)
    private String valorPedido;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPedido status = StatusPedido.ABERTO;
    @Column(name = "motivo_recusa")
    private String motivoRecusa;
    @Column(name = "registrado_por", nullable = false, updatable = false)
    private UUID registradoPor;
    @Column(name = "atendido_por")
    private UUID atendidoPor;
    @Column(name = "atendido_em")
    private Instant atendidoEm;

    protected PedidoDoTitular() {
    }

    public PedidoDoTitular(UUID pacienteId, CampoCadastral campo, String valorPedido, UUID registradoPor) {
        this.pacienteId = pacienteId;
        this.campo = campo;
        this.valorPedido = valorPedido.trim();
        this.registradoPor = registradoPor;
    }

    public void atender(UUID usuarioId) {
        exigirAberto();
        status = StatusPedido.ATENDIDO;
        encerrar(usuarioId);
    }

    public void recusar(UUID usuarioId, String motivo) {
        exigirAberto();
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Informe o motivo da recusa");
        }
        status = StatusPedido.RECUSADO;
        motivoRecusa = motivo.trim();
        encerrar(usuarioId);
    }

    private void exigirAberto() {
        if (status != StatusPedido.ABERTO) {
            throw new IllegalStateException("Pedido já encerrado");
        }
    }

    private void encerrar(UUID usuarioId) {
        atendidoPor = usuarioId;
        atendidoEm = Instant.now();
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public CampoCadastral getCampo() {
        return campo;
    }

    public String getValorPedido() {
        return valorPedido;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public String getMotivoRecusa() {
        return motivoRecusa;
    }

    public UUID getRegistradoPor() {
        return registradoPor;
    }

    public UUID getAtendidoPor() {
        return atendidoPor;
    }

    public Instant getAtendidoEm() {
        return atendidoEm;
    }
}
