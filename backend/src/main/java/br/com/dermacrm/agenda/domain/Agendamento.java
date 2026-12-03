package br.com.dermacrm.agenda.domain;

import br.com.dermacrm.compartilhado.dominio.EntidadeDaClinica;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "agendamento")
public class Agendamento extends EntidadeDaClinica {

    public static final Duration DURACAO_MAXIMA = Duration.ofHours(8);

    @Column(name = "paciente_id", nullable = false, updatable = false)
    private UUID pacienteId;
    @Column(name = "profissional_id", nullable = false)
    private UUID profissionalId;
    @Column(name = "sala_id", nullable = false)
    private UUID salaId;
    @Column(name = "equipamento_id")
    private UUID equipamentoId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAgendamento tipo;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusAgendamento status = StatusAgendamento.AGENDADO;
    @Column(nullable = false)
    private Instant inicio;
    @Column(nullable = false)
    private Instant fim;
    private String observacoes;
    @Column(name = "motivo_cancelamento")
    private String motivoCancelamento;
    @Column(name = "procedimento_id")
    private UUID procedimentoId;
    @Column(name = "pacote_id")
    private UUID pacoteId;

    protected Agendamento() {
    }

    public Agendamento(UUID pacienteId, UUID profissionalId, UUID salaId, UUID equipamentoId, TipoAgendamento tipo,
            Instant inicio, Instant fim, String observacoes) {
        this.pacienteId = pacienteId;
        definir(profissionalId, salaId, equipamentoId, tipo, inicio, fim, observacoes);
    }

    /** Muda horário e recursos. Volta para AGENDADO: o novo horário precisa ser confirmado de novo. */
    public boolean alterar(UUID profissionalId, UUID salaId, UUID equipamentoId, TipoAgendamento tipo,
            Instant inicio, Instant fim, String observacoes) {
        boolean mudouHorario = !inicio.equals(this.inicio) || !fim.equals(this.fim) || !profissionalId.equals(
                this.profissionalId) || !salaId.equals(this.salaId);
        if (mudouHorario && !status.remarcavel()) {
            throw new IllegalStateException("Só agendamento agendado ou confirmado pode mudar de horário");
        }
        definir(profissionalId, salaId, equipamentoId, tipo, inicio, fim, observacoes);
        if (mudouHorario) {
            status = StatusAgendamento.AGENDADO;
        }
        return mudouHorario;
    }

    public void mudarStatus(StatusAgendamento novo, String motivo) {
        if (!status.proximos().contains(novo)) {
            throw new IllegalStateException("Não é possível passar de " + status + " para " + novo);
        }
        if (novo == StatusAgendamento.CANCELADO) {
            this.motivoCancelamento = motivo == null || motivo.isBlank() ? null : motivo.trim();
        }
        this.status = novo;
    }

    private void definir(UUID profissionalId, UUID salaId, UUID equipamentoId, TipoAgendamento tipo, Instant inicio,
            Instant fim, String observacoes) {
        if (!fim.isAfter(inicio)) {
            throw new IllegalArgumentException("O fim precisa ser depois do início");
        }
        if (Duration.between(inicio, fim).compareTo(DURACAO_MAXIMA) > 0) {
            throw new IllegalArgumentException("Um agendamento dura no máximo 8 horas");
        }
        this.profissionalId = profissionalId;
        this.salaId = salaId;
        this.equipamentoId = equipamentoId;
        this.tipo = tipo;
        this.inicio = inicio;
        this.fim = fim;
        this.observacoes = observacoes == null || observacoes.isBlank() ? null : observacoes.trim();
    }

    /** Procedimento do atendimento e, se houver, o pacote cuja sessão ele consome. Definido só ao criar. */
    public void vincularProcedimento(UUID procedimentoId, UUID pacoteId) {
        this.procedimentoId = procedimentoId;
        this.pacoteId = pacoteId;
    }

    public void paraClinica(UUID clinicaId) {
        definirClinica(clinicaId);
    }

    public UUID getPacienteId() {
        return pacienteId;
    }
    public UUID getProfissionalId() {
        return profissionalId;
    }
    public UUID getSalaId() {
        return salaId;
    }
    public UUID getEquipamentoId() {
        return equipamentoId;
    }
    public TipoAgendamento getTipo() {
        return tipo;
    }
    public StatusAgendamento getStatus() {
        return status;
    }
    public Instant getInicio() {
        return inicio;
    }
    public Instant getFim() {
        return fim;
    }
    public String getObservacoes() {
        return observacoes;
    }
    public UUID getProcedimentoId() {
        return procedimentoId;
    }
    public UUID getPacoteId() {
        return pacoteId;
    }
    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}
