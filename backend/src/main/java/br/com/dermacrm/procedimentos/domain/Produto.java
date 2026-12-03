package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "produto")
public class Produto extends EntidadeDaClinica {

    public record Dados(String nome, String fabricante, String unidadeMedida, boolean ativo) {
    }

    @Column(nullable = false)
    private String nome;
    private String fabricante;
    @Column(name = "unidade_medida", nullable = false)
    private String unidadeMedida;
    @Column(nullable = false)
    private boolean ativo = true;

    protected Produto() {
    }

    public Produto(Dados d) {
        atualizar(d);
    }

    public void atualizar(Dados d) {
        this.nome = d.nome().trim();
        this.fabricante = d.fabricante() == null || d.fabricante().isBlank() ? null : d.fabricante().trim();
        this.unidadeMedida = d.unidadeMedida().trim();
        this.ativo = d.ativo();
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public String getNome() {
        return nome;
    }
    public String getFabricante() {
        return fabricante;
    }
    public String getUnidadeMedida() {
        return unidadeMedida;
    }
    public boolean isAtivo() {
        return ativo;
    }
}
