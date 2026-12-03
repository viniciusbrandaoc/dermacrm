package br.com.dermacrm.procedimentos.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

/** Uma sessão do pacote ligada a um agendamento (única por agendamento, garantido pelo banco). */
@Entity
@Table(name = "sessao_pacote")
public class SessaoPacote extends EntidadeDaClinica {

    @Column(name = "pacote_id", nullable = false, updatable = false)
    private UUID pacoteId;
    @Column(name = "agendamento_id", nullable = false, updatable = false)
    private UUID agendamentoId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusSessao status = StatusSessao.RESERVADA;

    protected SessaoPacote() {
    }

    public SessaoPacote(UUID pacoteId, UUID agendamentoId) {
        this.pacoteId = pacoteId;
        this.agendamentoId = agendamentoId;
    }

    public void consumir() {
        if (status == StatusSessao.RESERVADA) {
            status = StatusSessao.CONSUMIDA;
        }
    }

    /** Devolve só o que ainda está reservado: sessão consumida não volta. */
    public boolean devolver() {
        if (status != StatusSessao.RESERVADA) {
            return false;
        }
        status = StatusSessao.DEVOLVIDA;
        return true;
    }

    public UUID getPacoteId() {
        return pacoteId;
    }
    public UUID getAgendamentoId() {
        return agendamentoId;
    }
    public StatusSessao getStatus() {
        return status;
    }
}
