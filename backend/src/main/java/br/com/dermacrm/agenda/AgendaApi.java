package br.com.dermacrm.agenda;

import java.util.UUID;

/** API pública da agenda para os outros módulos. */
public interface AgendaApi {

    /** Verdadeiro se o agendamento existe na clínica atual e é deste paciente. */
    boolean agendamentoDoPaciente(UUID agendamentoId, UUID pacienteId);

    /** Confirma o agendamento (resposta do paciente). Status que não permite vira {@code RegraViolada}. */
    void confirmar(UUID agendamentoId);

    /** Cancela o agendamento a pedido do paciente e publica {@link AgendamentoCancelado}. */
    void cancelarPeloPaciente(UUID agendamentoId);
}
