package br.com.dermacrm.agenda;

import java.util.UUID;

/** API pública da agenda para os outros módulos. */
public interface AgendaApi {

    /** Verdadeiro se o agendamento existe na clínica atual e é deste paciente. */
    boolean agendamentoDoPaciente(UUID agendamentoId, UUID pacienteId);
}
