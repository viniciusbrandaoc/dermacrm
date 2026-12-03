package br.com.dermacrm.procedimentos.domain;

public enum StatusSessao {
    /** Separada para um agendamento que ainda não aconteceu. */
    RESERVADA,
    /** O procedimento foi realizado: baixa definitiva. */
    CONSUMIDA,
    /** O agendamento foi cancelado ou o paciente faltou: o saldo voltou. */
    DEVOLVIDA
}
