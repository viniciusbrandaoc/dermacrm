package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

/** Modelo de termo de consentimento. Mudar o texto sobe a versão do texto; o assinado guarda a cópia. */
@Entity
@Table(name = "modelo_termo")
public class ModeloTermo extends EntidadeDaClinica {

    @Column(nullable = false)
    private String titulo;
    @Column(nullable = false)
    private String conteudo;
    @Column(name = "versao_texto", nullable = false)
    private int versaoTexto = 1;
    @Column(nullable = false)
    private boolean ativo = true;

    protected ModeloTermo() {
    }

    public ModeloTermo(String titulo, String conteudo) {
        this.titulo = titulo.trim();
        this.conteudo = conteudo.trim();
    }

    public void atualizar(String titulo, String conteudo, boolean ativo) {
        String novoTitulo = titulo.trim();
        String novoConteudo = conteudo.trim();
        if (!novoConteudo.equals(this.conteudo) || !novoTitulo.equals(this.titulo)) {
            versaoTexto++;
        }
        this.titulo = novoTitulo;
        this.conteudo = novoConteudo;
        this.ativo = ativo;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public String getTitulo() {
        return titulo;
    }
    public String getConteudo() {
        return conteudo;
    }
    public int getVersaoTexto() {
        return versaoTexto;
    }
    public boolean isAtivo() {
        return ativo;
    }
}
