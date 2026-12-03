package br.com.dermacrm.agenda.service;

import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AgendaApiImpl implements AgendaApi {

    private final AgendamentoRepository agendamentos;
    private final AgendaService agenda;

    AgendaApiImpl(AgendamentoRepository agendamentos, AgendaService agenda) {
        this.agendamentos = agendamentos;
        this.agenda = agenda;
    }

    @Override
    public boolean agendamentoDoPaciente(UUID agendamentoId, UUID pacienteId) {
        return agendamentos.findById(agendamentoId).map(a -> a.getPacienteId().equals(pacienteId)).orElse(false);
    }

    @Override
    @Transactional
    public void confirmar(UUID agendamentoId) {
        agenda.mudarStatus(agendamentoId, StatusAgendamento.CONFIRMADO, null);
    }

    @Override
    @Transactional
    public void cancelarPeloPaciente(UUID agendamentoId) {
        agenda.mudarStatus(agendamentoId, StatusAgendamento.CANCELADO, "Cancelado pelo paciente");
    }
}
