package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "procedimento")
public class Procedimento extends EntidadeDaClinica {

    public record Dados(String nome, CategoriaProcedimento categoria, int duracaoMinutos, BigDecimal preco,
            Integer intervaloRetornoDias, boolean ativo) {
    }

    @Column(nullable = false)
    private String nome;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CategoriaProcedimento categoria;
    @Column(name = "duracao_minutos", nullable = false)
    private int duracaoMinutos;
    @Column(nullable = false)
    private BigDecimal preco;
    @Column(name = "intervalo_retorno_dias")
    private Integer intervaloRetornoDias;
    @Column(nullable = false)
    private boolean ativo = true;

    protected Procedimento() {
    }

    public Procedimento(Dados d) {
        atualizar(d);
    }

    public void atualizar(Dados d) {
        this.nome = d.nome().trim();
        this.categoria = d.categoria();
        this.duracaoMinutos = d.duracaoMinutos();
        this.preco = d.preco();
        this.intervaloRetornoDias = d.intervaloRetornoDias();
        this.ativo = d.ativo();
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public String getNome() {
        return nome;
    }
    public CategoriaProcedimento getCategoria() {
        return categoria;
    }
    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }
    public BigDecimal getPreco() {
        return preco;
    }
    public Integer getIntervaloRetornoDias() {
        return intervaloRetornoDias;
    }
    public boolean isAtivo() {
        return ativo;
    }
}
