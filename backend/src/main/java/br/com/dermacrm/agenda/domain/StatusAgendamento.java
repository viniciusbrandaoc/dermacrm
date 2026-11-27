package br.com.dermacrm.agenda.domain;

import java.util.EnumSet;
import java.util.Set;

/** Status do agendamento (seção 4.3) e as transições permitidas. */
public enum StatusAgendamento {
    AGENDADO, CONFIRMADO, EM_ATENDIMENTO, REALIZADO, FALTOU, CANCELADO;

    public Set<StatusAgendamento> proximos() {
        return switch (this) {
            case AGENDADO -> EnumSet.of(CONFIRMADO, EM_ATENDIMENTO, FALTOU, CANCELADO);
            case CONFIRMADO -> EnumSet.of(EM_ATENDIMENTO, FALTOU, CANCELADO);
            case EM_ATENDIMENTO -> EnumSet.of(REALIZADO);
            case REALIZADO, FALTOU, CANCELADO -> EnumSet.noneOf(StatusAgendamento.class);
        };
    }

    /** Ocupa o horário do profissional, da sala e do equipamento. */
    public boolean ocupaHorario() {
        return this != CANCELADO && this != FALTOU;
    }

    /** Ainda pode mudar de horário (arrastar na agenda). */
    public boolean remarcavel() {
        return this == AGENDADO || this == CONFIRMADO;
    }
}
