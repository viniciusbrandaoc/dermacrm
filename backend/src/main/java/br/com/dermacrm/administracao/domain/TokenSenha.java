package br.com.dermacrm.administracao.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Link de uso único para definir senha (convite) ou recuperá-la. O banco guarda só o hash. */
@Entity
@Table(name = "token_senha")
public class TokenSenha {

    public enum Tipo {
        CONVITE, RECUPERACAO
    }

    @Id
    private UUID id = UUID.randomUUID();

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false)
    private String hash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tipo tipo;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "usado_em")
    private Instant usadoEm;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    protected TokenSenha() {
    }

    public TokenSenha(UUID usuarioId, String hash, Tipo tipo, Instant expiraEm) {
        this.usuarioId = usuarioId;
        this.hash = hash;
        this.tipo = tipo;
        this.expiraEm = expiraEm;
    }

    public boolean utilizavel(Instant agora) {
        return usadoEm == null && agora.isBefore(expiraEm);
    }

    public void usar(Instant agora) {
        usadoEm = agora;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public Tipo getTipo() {
        return tipo;
    }
}
