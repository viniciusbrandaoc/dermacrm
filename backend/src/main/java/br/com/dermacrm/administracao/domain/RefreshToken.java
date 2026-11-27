package br.com.dermacrm.administracao.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Refresh token opaco: o banco guarda só o hash. Cada uso gera outro da mesma família. */
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

    @Id
    private UUID id = UUID.randomUUID();

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "familia_id", nullable = false)
    private UUID familiaId;

    @Column(nullable = false)
    private String hash;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "usado_em")
    private Instant usadoEm;

    @Column(name = "revogado_em")
    private Instant revogadoEm;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    protected RefreshToken() {
    }

    public RefreshToken(UUID usuarioId, UUID familiaId, String hash, Instant expiraEm) {
        this.usuarioId = usuarioId;
        this.familiaId = familiaId;
        this.hash = hash;
        this.expiraEm = expiraEm;
    }

    /** Válido só se nunca usado, não revogado e dentro do prazo. */
    public boolean utilizavel(Instant agora) {
        return usadoEm == null && revogadoEm == null && agora.isBefore(expiraEm);
    }

    /** Já foi trocado ou revogado: reapresentar indica roubo e derruba a família. */
    public boolean reutilizado() {
        return usadoEm != null || revogadoEm != null;
    }

    public void marcarUsado(Instant agora) {
        usadoEm = agora;
    }

    public void revogar(Instant agora) {
        if (revogadoEm == null) {
            revogadoEm = agora;
        }
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public UUID getFamiliaId() {
        return familiaId;
    }
}
