package br.com.dermacrm.compartilhado.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;
import org.hibernate.annotations.TenantId;

/**
 * Base de todo dado que pertence a uma clínica. O {@code clinica_id} é o tenant do Hibernate: ele é
 * preenchido ao gravar com a clínica do usuário autenticado e toda consulta e busca por id é filtrada
 * por ele. Nunca aceite este valor vindo do cliente.
 */
@MappedSuperclass
public abstract class EntidadeDaClinica extends EntidadeBase {

    @TenantId
    @Column(name = "clinica_id", nullable = false, updatable = false)
    private UUID clinicaId;

    public UUID getClinicaId() {
        return clinicaId;
    }

    /** Só para operações de sistema (seed) que gravam em nome de uma clínica específica. */
    protected void definirClinica(UUID clinicaId) {
        this.clinicaId = clinicaId;
    }
}
