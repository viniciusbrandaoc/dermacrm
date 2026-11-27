package br.com.dermacrm.prontuario.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.envers.Audited;

/** Lesão marcada no mapa corporal (posição em porcentagem da figura, frente ou costas). */
@Entity
@Table(name = "lesao")
@Audited
public class Lesao extends EntidadeDaClinica {

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Vista vista;
    @Column(name = "pos_x", nullable = false, precision = 5, scale = 2)
    private BigDecimal posX;
    @Column(name = "pos_y", nullable = false, precision = 5, scale = 2)
    private BigDecimal posY;
    @Column(nullable = false)
    private String regiao;
    private String descricao;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoLesao situacao = SituacaoLesao.EM_ACOMPANHAMENTO;

    protected Lesao() {
    }

    public Lesao(UUID pacienteId, Vista vista, BigDecimal posX, BigDecimal posY, String regiao, String descricao) {
        this.pacienteId = pacienteId;
        this.vista = vista;
        mover(posX, posY);
        this.regiao = regiao;
        this.descricao = descricao;
    }

    public void alterar(String regiao, String descricao, SituacaoLesao situacao) {
        this.regiao = regiao;
        this.descricao = descricao;
        this.situacao = situacao;
    }

    private void mover(BigDecimal x, BigDecimal y) {
        if (fora(x) || fora(y)) {
            throw new IllegalArgumentException("A posição precisa estar dentro da figura (0 a 100).");
        }
        this.posX = x;
        this.posY = y;
    }

    private static boolean fora(BigDecimal v) {
        return v == null || v.signum() < 0 || v.compareTo(BigDecimal.valueOf(100)) > 0;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }

    public Vista getVista() {
        return vista;
    }

    public BigDecimal getPosX() {
        return posX;
    }

    public BigDecimal getPosY() {
        return posY;
    }

    public String getRegiao() {
        return regiao;
    }

    public String getDescricao() {
        return descricao;
    }

    public SituacaoLesao getSituacao() {
        return situacao;
    }
}
