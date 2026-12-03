package br.com.dermacrm.agenda.service;

import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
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

    @Override
    public Indicadores indicadores(Instant de, Instant ate, Set<UUID> salaIds, ZoneId fuso) {
        var doRecorte = agendamentos.comInicioNoPeriodo(de, ate).stream().filter(a -> salaIds == null || salaIds
                .contains(a.getSalaId())).toList();
        var realizadosPorPaciente = doRecorte.stream().filter(a -> a.getStatus() == StatusAgendamento.REALIZADO)
                .collect(Collectors.groupingBy(a -> a.getPacienteId(), Collectors.counting()));
        Map<LocalDate, Long> ativosPorDia = doRecorte.stream().filter(a -> a.getStatus() != StatusAgendamento.CANCELADO)
                .collect(Collectors.groupingBy(a -> a.getInicio().atZone(fuso).toLocalDate(), TreeMap::new,
                        Collectors.counting()));
        return new Indicadores(doRecorte.size(), doRecorte.stream().filter(a -> a
                .getStatus() == StatusAgendamento.REALIZADO).count(), doRecorte.stream().filter(
                        a -> a
                                .getStatus() == StatusAgendamento.FALTOU)
                        .count(),
                realizadosPorPaciente.size(),
                realizadosPorPaciente.values().stream().filter(n -> n >= 2).count(), ativosPorDia);
    }

    @Override
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        var linhas = agendamentos.doPaciente(pacienteId, PageRequest.of(0, 5000)).stream().map(a -> LinhaDeExportacao
                .de("id", a.getId(), "tipo", a.getTipo(), "status", a.getStatus(), "inicio", a.getInicio(), "fim", a
                        .getFim(), "observacoes", a.getObservacoes(), "motivoCancelamento",
                        a
                                .getMotivoCancelamento()))
                .toList();
        return Map.of("agendamentos", linhas);
    }
}
