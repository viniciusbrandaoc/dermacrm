package br.com.dermacrm.compartilhado.auditoria;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.TenantId;

/** Registro imutável de cada leitura ou alteração de dado clínico (seção 6.2). */
@Entity
@Table(name = "log_acesso")
@Immutable
public class LogAcesso {

    @Id
    private UUID id = UUID.randomUUID();

    @TenantId
    @Column(name = "clinica_id", nullable = false, updatable = false)
    private UUID clinicaId;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "paciente_id")
    private UUID pacienteId;

    @Column(nullable = false)
    private String recurso;

    @Column(name = "recurso_id")
    private UUID recursoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AcaoDeAcesso acao;

    private String ip;

    @Column(name = "correlacao_id")
    private String correlacaoId;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    protected LogAcesso() {
    }

    public static LogAcesso novo(UUID usuarioId, UUID pacienteId, String recurso, UUID recursoId, AcaoDeAcesso acao,
            String ip, String correlacaoId) {
        return new LogAcesso(usuarioId, pacienteId, recurso, recursoId, acao, ip, correlacaoId);
    }

    private LogAcesso(UUID usuarioId, UUID pacienteId, String recurso, UUID recursoId, AcaoDeAcesso acao, String ip,
            String correlacaoId) {
        this.usuarioId = usuarioId;
        this.pacienteId = pacienteId;
        this.recurso = recurso;
        this.recursoId = recursoId;
        this.acao = acao;
        this.ip = ip;
        this.correlacaoId = correlacaoId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClinicaId() {
        return clinicaId;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public String getRecurso() {
        return recurso;
    }

    public UUID getRecursoId() {
        return recursoId;
    }

    public AcaoDeAcesso getAcao() {
        return acao;
    }

    public String getIp() {
        return ip;
    }

    public String getCorrelacaoId() {
        return correlacaoId;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
