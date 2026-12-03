package br.com.dermacrm.relacionamento.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Contato de retorno de um atendimento realizado, com a data prevista e a mensagem copiada da regra. */
@Entity
@Table(name = "retorno_programado")
public class RetornoProgramado extends EntidadeDaClinica {

    @Column(name = "regra_id", nullable = false, updatable = false)
    private UUID regraId;
    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "procedimento_id", nullable = false, updatable = false)
    private UUID procedimentoId;
    @Column(name = "agendamento_id", nullable = false, updatable = false)
    private UUID agendamentoId;
    @Column(name = "data_prevista", nullable = false, updatable = false)
    private LocalDate dataPrevista;
    @Column(nullable = false, updatable = false)
    private String mensagem;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusRetorno status = StatusRetorno.PROGRAMADO;
    @Column(name = "enviado_em")
    private Instant enviadoEm;
    @Column(name = "motivo_cancelamento")
    private String motivoCancelamento;

    protected RetornoProgramado() {
    }

    public RetornoProgramado(RegraDeRetorno regra, UUID pacienteId, UUID agendamentoId, LocalDate dataPrevista) {
        this.regraId = regra.getId();
        this.procedimentoId = regra.getProcedimentoId();
        this.mensagem = regra.getMensagem();
        this.pacienteId = pacienteId;
        this.agendamentoId = agendamentoId;
        this.dataPrevista = dataPrevista;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public void marcarEnviado(Instant quando) {
        status = StatusRetorno.ENVIADO;
        enviadoEm = quando;
    }

    public void cancelar(String motivo) {
        status = StatusRetorno.CANCELADO;
        motivoCancelamento = motivo;
    }

    public UUID getRegraId() {
        return regraId;
    }
    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getProcedimentoId() {
        return procedimentoId;
    }
    public UUID getAgendamentoId() {
        return agendamentoId;
    }
    public LocalDate getDataPrevista() {
        return dataPrevista;
    }
    public String getMensagem() {
        return mensagem;
    }
    public StatusRetorno getStatus() {
        return status;
    }
    public Instant getEnviadoEm() {
        return enviadoEm;
    }
    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}
