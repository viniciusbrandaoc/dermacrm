package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Metadados do laudo em PDF; o arquivo fica no bucket privado, nunca no banco. */
@Entity
@Table(name = "laudo")
public class Laudo extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(nullable = false, updatable = false)
    private String titulo;
    @Column(nullable = false, updatable = false)
    private String chave;
    @Column(name = "tamanho_bytes", nullable = false, updatable = false)
    private long tamanhoBytes;
    @Column(name = "enviado_por", nullable = false, updatable = false)
    private UUID enviadoPor;

    protected Laudo() {
    }

    public Laudo(UUID id, UUID pacienteId, String titulo, String chave, long tamanhoBytes, UUID enviadoPor) {
        definirId(id);
        this.pacienteId = pacienteId;
        this.titulo = titulo;
        this.chave = chave;
        this.tamanhoBytes = tamanhoBytes;
        this.enviadoPor = enviadoPor;
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getChave() {
        return chave;
    }

    public long getTamanhoBytes() {
        return tamanhoBytes;
    }

    public UUID getEnviadoPor() {
        return enviadoPor;
    }
}
