package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.envers.Audited;

/**
 * Anamnese dermatológica do paciente, uma por paciente. Os campos ficam em JSONB para que o
 * formulário evolua sem migration; o serviço converte de e para um record tipado.
 */
@Entity
@Table(name = "anamnese")
@Audited
public class Anamnese extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;

    @Column(nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String dados;

    protected Anamnese() {
    }

    public Anamnese(UUID pacienteId, String dados) {
        this.pacienteId = pacienteId;
        this.dados = dados;
    }

    public void atualizar(String dados) {
        this.dados = dados;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public String getDados() {
        return dados;
    }
}
