package br.com.dermacrm.compartilhado.auditoria;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

/** Revisão do Envers com o usuário que fez a alteração. */
@Entity
@Table(name = "revisao")
@RevisionEntity(OuvinteDeRevisao.class)
public class Revisao {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "revisao_seq")
    @SequenceGenerator(name = "revisao_seq", sequenceName = "revisao_seq", allocationSize = 50)
    @RevisionNumber
    private Long id;

    @RevisionTimestamp
    @Column(nullable = false)
    private long momento;

    @Column(name = "usuario_id")
    private UUID usuarioId;

    public Long getId() {
        return id;
    }

    public long getMomento() {
        return momento;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    void setUsuarioId(UUID usuarioId) {
        this.usuarioId = usuarioId;
    }
}
