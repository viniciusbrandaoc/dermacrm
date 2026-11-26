package br.com.dermacrm.administracao.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "parametro_clinica")
public class ParametroClinica extends EntidadeDaClinica {

    @Column(nullable = false)
    private String chave;

    @Column(nullable = false)
    private String valor;

    protected ParametroClinica() {
    }

    public ParametroClinica(String chave, String valor) {
        this.chave = chave;
        this.valor = valor;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public void alterar(String valor) {
        this.valor = valor;
    }

    public String getChave() {
        return chave;
    }

    public String getValor() {
        return valor;
    }
}
