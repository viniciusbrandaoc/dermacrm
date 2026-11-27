package br.com.dermacrm.administracao.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.envers.Audited;

/** A clínica é o tenant: seu id é o clinica_id de todo o resto. */
@Entity
@Table(name = "clinica")
@Audited
public class Clinica extends EntidadeBase {

    @Column(nullable = false)
    private String nome;

    private String cnpj;
    private String telefone;
    private String email;

    @Column(name = "dpo_nome")
    private String dpoNome;

    @Column(name = "dpo_email")
    private String dpoEmail;

    @Column(nullable = false)
    private boolean ativa = true;

    protected Clinica() {
    }

    public Clinica(String nome) {
        this.nome = nome;
    }

    public void definirIdParaSeed(java.util.UUID id) {
        definirId(id);
    }

    public void atualizar(String nome, String cnpj, String telefone, String email, String dpoNome, String dpoEmail) {
        this.nome = nome;
        this.cnpj = cnpj;
        this.telefone = telefone;
        this.email = email;
        this.dpoNome = dpoNome;
        this.dpoEmail = dpoEmail;
    }

    public String getNome() {
        return nome;
    }

    public String getCnpj() {
        return cnpj;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
    }

    public String getDpoNome() {
        return dpoNome;
    }

    public String getDpoEmail() {
        return dpoEmail;
    }

    public boolean isAtiva() {
        return ativa;
    }
}
