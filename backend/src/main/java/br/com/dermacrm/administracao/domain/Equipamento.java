package br.com.dermacrm.administracao.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "equipamento")
public class Equipamento extends EntidadeDaClinica {

    @Column(name = "unidade_id", nullable = false)
    private UUID unidadeId;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEquipamento tipo;

    @Column(name = "numero_serie")
    private String numeroSerie;

    @Column(nullable = false)
    private boolean ativo = true;

    protected Equipamento() {
    }

    public Equipamento(UUID unidadeId, String nome, TipoEquipamento tipo, String numeroSerie) {
        atualizar(unidadeId, nome, tipo, numeroSerie, true);
    }

    public void atualizar(UUID unidadeId, String nome, TipoEquipamento tipo, String numeroSerie, boolean ativo) {
        this.unidadeId = unidadeId;
        this.nome = nome;
        this.tipo = tipo;
        this.numeroSerie = numeroSerie;
        this.ativo = ativo;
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

    public TipoEquipamento getTipo() {
        return tipo;
    }

    public String getNumeroSerie() {
        return numeroSerie;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
