package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.envers.Audited;

/** Metadados da foto; o arquivo (já sem EXIF) fica no bucket privado, nunca no banco. */
@Entity
@Table(name = "foto_clinica")
@Audited
public class FotoClinica extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "lesao_id", nullable = false, updatable = false)
    private UUID lesaoId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoFoto tipo;
    @Column(nullable = false, updatable = false)
    private String chave;
    @Column(name = "chave_miniatura", nullable = false, updatable = false)
    private String chaveMiniatura;
    @Column(nullable = false)
    private int largura;
    @Column(nullable = false)
    private int altura;
    @Column(name = "tamanho_bytes", nullable = false)
    private long tamanhoBytes;
    @Column(name = "tirada_em", nullable = false)
    private LocalDate tiradaEm;
    private String observacao;
    @Column(name = "enviada_por", nullable = false, updatable = false)
    private UUID enviadaPor;

    protected FotoClinica() {
    }

    public FotoClinica(UUID id, UUID pacienteId, UUID lesaoId, TipoFoto tipo, String chave, String chaveMiniatura,
            int largura, int altura, long tamanhoBytes, LocalDate tiradaEm, String observacao, UUID enviadaPor) {
        definirId(id);
        this.pacienteId = pacienteId;
        this.lesaoId = lesaoId;
        this.tipo = tipo;
        this.chave = chave;
        this.chaveMiniatura = chaveMiniatura;
        this.largura = largura;
        this.altura = altura;
        this.tamanhoBytes = tamanhoBytes;
        this.tiradaEm = tiradaEm;
        this.observacao = observacao;
        this.enviadaPor = enviadaPor;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public UUID getLesaoId() {
        return lesaoId;
    }

    public TipoFoto getTipo() {
        return tipo;
    }

    public String getChave() {
        return chave;
    }

    public String getChaveMiniatura() {
        return chaveMiniatura;
    }

    public int getLargura() {
        return largura;
    }

    public int getAltura() {
        return altura;
    }

    public long getTamanhoBytes() {
        return tamanhoBytes;
    }

    public LocalDate getTiradaEm() {
        return tiradaEm;
    }

    public String getObservacao() {
        return observacao;
    }

    public UUID getEnviadaPor() {
        return enviadaPor;
    }
}
