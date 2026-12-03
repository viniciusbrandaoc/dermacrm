package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Atestado emitido pela dermatologista. Imutável. O CID só existe quando o paciente autorizou (o
 * banco também confere), porque revela o diagnóstico a quem recebe o atestado.
 */
@Entity
@Table(name = "atestado")
public class Atestado extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "profissional_id", nullable = false, updatable = false)
    private UUID profissionalId;
    @Column(name = "dias_afastamento", nullable = false, updatable = false)
    private int diasAfastamento;
    @Column(name = "data_atestado", nullable = false, updatable = false)
    private LocalDate dataAtestado;
    @Column(updatable = false)
    private String cid;
    @Column(name = "cid_autorizado", nullable = false, updatable = false)
    private boolean cidAutorizado;
    @Column(updatable = false)
    private String observacao;
    @Column(name = "emitido_em", nullable = false, updatable = false)
    private Instant emitidoEm;

    protected Atestado() {
    }

    public Atestado(UUID pacienteId, UUID profissionalId, int diasAfastamento, LocalDate dataAtestado, String cid,
            boolean cidAutorizado, String observacao, Instant emitidoEm) {
        if (cid != null && !cidAutorizado) {
            throw new RegraDoProntuario("O CID só entra no atestado com a autorização do paciente.");
        }
        this.pacienteId = pacienteId;
        this.profissionalId = profissionalId;
        this.diasAfastamento = diasAfastamento;
        this.dataAtestado = dataAtestado;
        this.cid = cid;
        this.cidAutorizado = cidAutorizado;
        this.observacao = observacao;
        this.emitidoEm = emitidoEm;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public UUID getProfissionalId() {
        return profissionalId;
    }

    public int getDiasAfastamento() {
        return diasAfastamento;
    }

    public LocalDate getDataAtestado() {
        return dataAtestado;
    }

    public String getCid() {
        return cid;
    }

    public boolean isCidAutorizado() {
        return cidAutorizado;
    }

    public String getObservacao() {
        return observacao;
    }

    public Instant getEmitidoEm() {
        return emitidoEm;
    }
}
