package br.com.dermacrm.relacionamento.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Regra de campanha de retorno: depois de realizado o procedimento, avisar o paciente em N meses. A mensagem é
 * curta e não leva dado clínico. A exclusão é lógica, para o histórico dos retornos.
 */
@Entity
@Table(name = "regra_retorno")
public class RegraDeRetorno extends EntidadeDaClinica {

    @Column(name = "procedimento_id", nullable = false, updatable = false)
    private UUID procedimentoId;
    @Column(name = "meses_depois", nullable = false)
    private int mesesDepois;
    @Column(nullable = false)
    private String mensagem;
    @Column(nullable = false)
    private boolean ativa;
    @Column(name = "excluida_em")
    private Instant excluidaEm;

    protected RegraDeRetorno() {
    }

    public RegraDeRetorno(UUID procedimentoId, int mesesDepois, String mensagem, boolean ativa) {
        this.procedimentoId = procedimentoId;
        atualizar(mesesDepois, mensagem, ativa);
    }

    public void atualizar(int mesesDepois, String mensagem, boolean ativa) {
        this.mesesDepois = mesesDepois;
        this.mensagem = mensagem.trim();
        this.ativa = ativa;
    }

    /** Idempotente: excluir o que já foi excluído não muda nada. */
    public void excluir(Instant quando) {
        if (excluidaEm == null) {
            excluidaEm = quando;
            ativa = false;
        }
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getProcedimentoId() {
        return procedimentoId;
    }
    public int getMesesDepois() {
        return mesesDepois;
    }
    public String getMensagem() {
        return mensagem;
    }
    public boolean isAtiva() {
        return ativa;
    }
    public Instant getExcluidaEm() {
        return excluidaEm;
    }
}
