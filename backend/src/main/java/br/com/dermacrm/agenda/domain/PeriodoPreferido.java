package br.com.dermacrm.agenda.domain;

import java.time.LocalTime;

/** Período do dia em que a pessoa da lista de espera aceita ser chamada. */
public enum PeriodoPreferido {
    MANHA, TARDE, QUALQUER;

    /** Manhã é antes do meio-dia (hora local da clínica); tarde, do meio-dia em diante. */
    public boolean aceita(LocalTime horaDeInicio) {
        return switch (this) {
            case QUALQUER -> true;
            case MANHA -> horaDeInicio.isBefore(LocalTime.NOON);
            case TARDE -> !horaDeInicio.isBefore(LocalTime.NOON);
        };
    }
}
