package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Termo assinado pelo paciente: cópia do texto, nome digitado, data e IP. Nunca é alterado nem apagado. */
@Entity
@Table(name = "termo_assinado")
public class TermoConsentimento extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "modelo_id", nullable = false, updatable = false)
    private UUID modeloId;
    @Column(nullable = false, updatable = false)
    private String titulo;
    @Column(nullable = false, updatable = false)
    private String conteudo;
    @Column(name = "versao_texto", nullable = false, updatable = false)
    private int versaoTexto;
    @Column(name = "nome_assinante", nullable = false, updatable = false)
    private String nomeAssinante;
    @Column(nullable = false, updatable = false)
    private String ip;
    @Column(name = "colhido_por", nullable = false, updatable = false)
    private UUID colhidoPor;
    @Column(name = "assinado_em", nullable = false, updatable = false)
    private Instant assinadoEm;

    protected TermoConsentimento() {
    }

    public TermoConsentimento(UUID pacienteId, ModeloTermo modelo, String nomeAssinante, String ip, UUID colhidoPor) {
        this.pacienteId = pacienteId;
        this.modeloId = modelo.getId();
        this.titulo = modelo.getTitulo();
        this.conteudo = modelo.getConteudo();
        this.versaoTexto = modelo.getVersaoTexto();
        this.nomeAssinante = nomeAssinante.trim();
        this.ip = ip;
        this.colhidoPor = colhidoPor;
        this.assinadoEm = Instant.now();
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getModeloId() {
        return modeloId;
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
    public String getNomeAssinante() {
        return nomeAssinante;
    }
    public String getIp() {
        return ip;
    }
    public UUID getColhidoPor() {
        return colhidoPor;
    }
    public Instant getAssinadoEm() {
        return assinadoEm;
    }
}
