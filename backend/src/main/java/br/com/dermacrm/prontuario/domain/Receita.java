package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;

/**
 * Receita emitida pela dermatologista. Imutável (o banco recusa UPDATE e DELETE); o PDF é gerado
 * sob demanda a partir destes dados.
 */
@Entity
@Table(name = "receita")
public class Receita extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "profissional_id", nullable = false, updatable = false)
    private UUID profissionalId;
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String itens;
    @Column(updatable = false)
    private String observacao;
    @Column(name = "emitida_em", nullable = false, updatable = false)
    private Instant emitidaEm;

    protected Receita() {
    }

    public Receita(UUID pacienteId, UUID profissionalId, String itens, String observacao, Instant emitidaEm) {
        this.pacienteId = pacienteId;
        this.profissionalId = profissionalId;
        this.itens = itens;
        this.observacao = observacao;
        this.emitidaEm = emitidaEm;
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

    public String getItens() {
        return itens;
    }

    public String getObservacao() {
        return observacao;
    }

    public Instant getEmitidaEm() {
        return emitidaEm;
    }
}
