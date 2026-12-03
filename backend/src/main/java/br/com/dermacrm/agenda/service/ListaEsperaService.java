package br.com.dermacrm.agenda.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.ListaEspera;
import br.com.dermacrm.agenda.domain.PeriodoPreferido;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.domain.StatusListaEspera;
import br.com.dermacrm.agenda.repository.ListaEsperaRepository;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista de espera: quem quer ser encaixado quando um horário vagar. Um paciente tem no máximo uma entrada
 * ativa por profissional; a restrição única do banco garante isso mesmo com duas inclusões simultâneas.
 */
@Service
@Transactional
public class ListaEsperaService {

    private final ListaEsperaRepository entradas;
    private final PacientesApi pacientes;
    private final AdministracaoApi administracao;

    ListaEsperaService(ListaEsperaRepository entradas, PacientesApi pacientes, AdministracaoApi administracao) {
        this.entradas = entradas;
        this.pacientes = pacientes;
        this.administracao = administracao;
    }

    @Transactional(readOnly = true)
    public List<ListaEspera> listar(StatusListaEspera status) {
        return entradas.porStatus(status);
    }

    public ListaEspera incluir(UUID pacienteId, UUID profissionalId, PeriodoPreferido periodo, LocalDate aPartirDe,
            String observacao) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        if (profissionalId != null) {
            administracao.profissional(profissionalId).orElseThrow(() -> new Erros.RegraViolada(
                    "profissional-inexistente", "Profissional não encontrado nesta clínica."));
        }
        if (!entradas.ativasDoPacienteParaProfissional(pacienteId, profissionalId).isEmpty()) {
            throw duplicada();
        }
        try {
            return entradas.saveAndFlush(new ListaEspera(pacienteId, profissionalId, periodo, aPartirDe, observacao));
        } catch (DataIntegrityViolationException e) {
            throw duplicada();
        }
    }

    /** Remover uma entrada já removida não muda nada; uma atendida não pode ser removida (422). */
    public ListaEspera remover(UUID id) {
        ListaEspera entrada = entradas.findById(id).orElseThrow(() -> new Erros.NaoEncontrado(
                "Entrada da lista de espera"));
        try {
            entrada.remover();
        } catch (IllegalStateException e) {
            throw new Erros.RegraViolada("lista-espera-atendida", e.getMessage() + ".");
        }
        return entrada;
    }

    /** Entradas ativas compatíveis com o horário do agendamento (por exemplo, um que acabou de ser cancelado). */
    @Transactional(readOnly = true)
    public List<ListaEspera> candidatos(Agendamento horario) {
        if (horario.getStatus() != StatusAgendamento.CANCELADO) {
            throw new Erros.RegraViolada("agendamento-nao-cancelado",
                    "Só um agendamento cancelado tem horário para ocupar.");
        }
        LocalDate dia = horario.getInicio().atZone(ListaEspera.FUSO).toLocalDate();
        List<ListaEspera> compativeis = entradas.ativasAte(dia).stream().filter(e -> e.serveParaHorario(horario
                .getProfissionalId(), horario.getInicio())).toList();
        var ativos = pacientes.resumos(compativeis.stream().map(ListaEspera::getPacienteId).toList());
        return compativeis.stream().filter(e -> ativos.containsKey(e.getPacienteId()) && ativos.get(e
                .getPacienteId()).ativo()).toList();
    }

    /** Quem foi agendado deixa a lista: as entradas ativas do paciente que servem para o horário viram atendidas. */
    public void atenderAoAgendar(UUID pacienteId, UUID profissionalId, Instant inicio) {
        entradas.ativasDoPaciente(pacienteId).stream().filter(e -> e.serveParaHorario(profissionalId, inicio))
                .forEach(ListaEspera::atender);
    }

    private static Erros.Conflito duplicada() {
        return new Erros.Conflito("lista-espera-duplicada",
                "Este paciente já está na lista de espera para este profissional.");
    }
}
