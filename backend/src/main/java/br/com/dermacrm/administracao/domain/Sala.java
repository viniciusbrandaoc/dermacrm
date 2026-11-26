package br.com.dermacrm.administracao.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "sala")
public class Sala extends EntidadeDaClinica {

    @Column(name = "unidade_id", nullable = false)
    private UUID unidadeId;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoSala tipo;

    @Column(nullable = false)
    private boolean ativa = true;

    protected Sala() {
    }

    public Sala(UUID unidadeId, String nome, TipoSala tipo) {
        atualizar(unidadeId, nome, tipo, true);
    }

    public void atualizar(UUID unidadeId, String nome, TipoSala tipo, boolean ativa) {
        this.unidadeId = unidadeId;
        this.nome = nome;
        this.tipo = tipo;
        this.ativa = ativa;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getUnidadeId() {
        return unidadeId;
    }

    public String getNome() {
        return nome;
    }

    public TipoSala getTipo() {
        return tipo;
    }

    public boolean isAtiva() {
        return ativa;
    }
}
