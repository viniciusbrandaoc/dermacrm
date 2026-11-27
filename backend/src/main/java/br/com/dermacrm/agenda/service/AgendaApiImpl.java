package br.com.dermacrm.agenda.service;

import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AgendaApiImpl implements AgendaApi {

    private final AgendamentoRepository agendamentos;

    AgendaApiImpl(AgendamentoRepository agendamentos) {
        this.agendamentos = agendamentos;
    }

    @Override
    public boolean agendamentoDoPaciente(UUID agendamentoId, UUID pacienteId) {
        return agendamentos.findById(agendamentoId).map(a -> a.getPacienteId().equals(pacienteId)).orElse(false);
    }
}
