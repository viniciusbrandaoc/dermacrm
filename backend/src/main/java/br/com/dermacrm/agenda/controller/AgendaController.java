package br.com.dermacrm.agenda.controller;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.controller.AgendaDtos.*;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.service.AgendaService;
import br.com.dermacrm.pacientes.PacientesApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Agenda")
public class AgendaController {

    private final AgendaService agenda;
    private final AdministracaoApi administracao;
    private final PacientesApi pacientes;

    AgendaController(AgendaService agenda, AdministracaoApi administracao, PacientesApi pacientes) {
        this.agenda = agenda;
        this.administracao = administracao;
        this.pacientes = pacientes;
    }

    @GetMapping("/agendamentos")
    @PreAuthorize("hasAuthority('AGENDA_LER')")
    @Operation(summary = "Agendamentos do período, por profissional, sala ou equipamento")
    public List<AgendamentoDto> listarAgendamentos(@RequestParam Instant inicio, @RequestParam Instant fim,
            @RequestParam(required = false) UUID profissionalId, @RequestParam(required = false) UUID salaId,
            @RequestParam(required = false) UUID equipamentoId) {
        return dtos(agenda.noPeriodo(inicio, fim, profissionalId, salaId, equipamentoId));
    }

    @GetMapping("/agendamentos/{id}")
    @PreAuthorize("hasAuthority('AGENDA_LER')")
    @Operation(summary = "Detalhe de um agendamento")
    public AgendamentoDto obterAgendamento(@PathVariable UUID id) {
        return dtos(List.of(agenda.obter(id))).getFirst();
    }

    @PostMapping("/agendamentos")
    @PreAuthorize("hasAuthority('AGENDA_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agenda consulta, retorno ou procedimento")
    public AgendamentoDto criarAgendamento(@Valid @RequestBody NovoAgendamentoRequest r) {
        var a = agenda.agendar(r.pacienteId(), new AgendaService.Dados(r.profissionalId(), r.salaId(), r
                .equipamentoId(), r.tipo(), r.inicio(), r.fim(), r.observacoes()), r.procedimentoId(), r.pacoteId());
        return dtos(List.of(a)).getFirst();
    }

    @PutMapping("/agendamentos/{id}")
    @PreAuthorize("hasAuthority('AGENDA_EDITAR')")
    @Operation(summary = "Remarca ou altera (exige a versão lida, contra edição simultânea)")
    public AgendamentoDto alterarAgendamento(@PathVariable UUID id, @Valid @RequestBody AlterarAgendamentoRequest r) {
        var a = agenda.alterar(id, r.versao(), new AgendaService.Dados(r.profissionalId(), r.salaId(), r
                .equipamentoId(), r.tipo(), r.inicio(), r.fim(), r.observacoes()));
        return dtos(List.of(a)).getFirst();
    }

    @PostMapping("/agendamentos/{id}/status")
    @PreAuthorize("hasAuthority('AGENDA_EDITAR')")
    @Operation(summary = "Confirma, inicia, conclui, registra falta ou cancela")
    public AgendamentoDto mudarStatusAgendamento(@PathVariable UUID id, @Valid @RequestBody MudarStatusRequest r) {
        return dtos(List.of(agenda.mudarStatus(id, r.status(), r.motivo()))).getFirst();
    }

    @GetMapping("/pacientes/{pacienteId}/historico-agenda")
    @PreAuthorize("hasAuthority('AGENDA_LER')")
    @Operation(summary = "Atendimentos, faltas e cancelamentos do paciente, do mais recente ao mais antigo")
    public List<HistoricoAgendaItemDto> historicoDeAgendaDoPaciente(@PathVariable UUID pacienteId) {
        Map<UUID, String> profs = administracao.profissionais().stream().collect(Collectors.toMap(
                AdministracaoApi.Profissional::id, AdministracaoApi.Profissional::nome));
        return agenda.historicoDoPaciente(pacienteId).stream().map(a -> new HistoricoAgendaItemDto(a.getId(), a
                .getTipo(), a.getStatus(), a.getInicio(), a.getFim(), a.getProfissionalId(),
                profs.get(a
                        .getProfissionalId()),
                a.getMotivoCancelamento())).toList();
    }

    @GetMapping("/agenda/recursos")
    @PreAuthorize("hasAuthority('AGENDA_LER')")
    @Operation(summary = "Profissionais, salas e equipamentos ativos para a agenda")
    public RecursosDaAgendaDto recursosDaAgenda() {
        return new RecursosDaAgendaDto(administracao.profissionais().stream().map(p -> new ItemDto(p.id(), p.nome(), p
                .especialidade())).toList(), administracao.salas().stream().filter(AdministracaoApi.Recurso::ativo)
                        .map(s -> new ItemDto(s.id(), s.nome(), s.tipo())).toList(),
                administracao.equipamentos().stream()
                        .filter(AdministracaoApi.Recurso::ativo).map(e -> new ItemDto(e.id(), e.nome(), e.tipo()))
                        .toList());
    }

    /** Nomes resolvidos em lote: uma consulta por tipo, não uma por agendamento. */
    private List<AgendamentoDto> dtos(List<Agendamento> lista) {
        Map<UUID, PacientesApi.PacienteResumo> pacs = pacientes.resumos(lista.stream().map(Agendamento::getPacienteId)
                .collect(Collectors.toSet()));
        Map<UUID, String> profs = administracao.profissionais().stream().collect(Collectors.toMap(
                AdministracaoApi.Profissional::id, AdministracaoApi.Profissional::nome));
        Map<UUID, String> salas = administracao.salas().stream().collect(Collectors.toMap(AdministracaoApi.Recurso::id,
                AdministracaoApi.Recurso::nome));
        Map<UUID, String> equips = administracao.equipamentos().stream().collect(Collectors.toMap(
                AdministracaoApi.Recurso::id, AdministracaoApi.Recurso::nome));
        Function<Agendamento, AgendamentoDto> mapa = a -> {
            var p = pacs.get(a.getPacienteId());
            return new AgendamentoDto(a.getId(), a.getVersao() == null ? 0 : a.getVersao(), a.getPacienteId(), p == null
                    ? null
                    : p.nome(), p == null ? null : p.telefone(), a.getProfissionalId(),
                    profs.get(a
                            .getProfissionalId()),
                    a.getSalaId(), salas.get(a.getSalaId()), a.getEquipamentoId(), a
                            .getEquipamentoId() == null ? null : equips.get(a.getEquipamentoId()),
                    a.getTipo(),
                    a.getStatus(), List.copyOf(a.getStatus().proximos()), a.getInicio(), a.getFim(), a
                            .getObservacoes(),
                    a.getMotivoCancelamento(), a.getProcedimentoId(), a.getPacoteId());
        };
        return lista.stream().map(mapa).toList();
    }
}
