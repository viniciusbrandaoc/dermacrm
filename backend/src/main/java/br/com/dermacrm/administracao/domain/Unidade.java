package br.com.dermacrm.administracao.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "unidade")
public class Unidade extends EntidadeDaClinica {

    @Column(nullable = false)
    private String nome;

    private String telefone;

    @Embedded
    private Endereco endereco;

    @Column(nullable = false)
    private boolean ativa = true;

    protected Unidade() {
    }

    public Unidade(String nome, String telefone, Endereco endereco) {
        atualizar(nome, telefone, endereco, true);
    }

    public void atualizar(String nome, String telefone, Endereco endereco, boolean ativa) {
        this.nome = nome;
        this.telefone = telefone;
        this.endereco = endereco;
        this.ativa = ativa;
    }

    public void paraClinica(java.util.UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public String getNome() {
        return nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public Endereco getEndereco() {
        return endereco;
    }

    public boolean isAtiva() {
        return ativa;
    }
}
