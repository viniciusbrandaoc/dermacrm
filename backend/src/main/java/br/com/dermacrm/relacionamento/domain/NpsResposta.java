package br.com.dermacrm.relacionamento.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Nota de 0 a 10 que um paciente deu à clínica, com comentário opcional. */
@Entity
@Table(name = "nps_resposta")
public class NpsResposta extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(nullable = false)
    private int nota;
    private String comentario;

    protected NpsResposta() {
    }

    public NpsResposta(UUID pacienteId, int nota, String comentario) {
        if (nota < 0 || nota > 10) {
            throw new IllegalArgumentException("A nota vai de 0 a 10");
        }
        this.pacienteId = pacienteId;
        this.nota = nota;
        this.comentario = comentario == null || comentario.isBlank() ? null : comentario.trim();
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public int getNota() {
        return nota;
    }
    public String getComentario() {
        return comentario;
    }
}
