package br.com.dermacrm.agenda.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.AgendamentoCancelado;
import br.com.dermacrm.agenda.AgendamentoCriado;
import br.com.dermacrm.agenda.AgendamentoRemarcado;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.domain.TipoAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da agenda (seção 5.1): disponibilidade do profissional, da sala e do equipamento e ausência
 * de conflito. A checagem aqui dá a mensagem certa; a restrição de exclusão no banco garante que duas
 * reservas simultâneas no mesmo horário resultem em uma só.
 */
@Service
@Transactional
public class AgendaService {

    public record Dados(UUID profissionalId, UUID salaId, UUID equipamentoId, TipoAgendamento tipo, Instant inicio,
            Instant fim, String observacoes) {
    }

    private static final Duration JANELA_MAXIMA = Duration.ofDays(62);
    private static final int LIMITE_DO_HISTORICO = 200;

    private final AgendamentoRepository agendamentos;
    private final AdministracaoApi administracao;
    private final PacientesApi pacientes;
    private final ListaEsperaService listaDeEspera;
    private final ProcedimentosApi procedimentos;
    private final ApplicationEventPublisher eventos;

    AgendaService(AgendamentoRepository agendamentos, AdministracaoApi administracao, PacientesApi pacientes,
            ListaEsperaService listaDeEspera, ProcedimentosApi procedimentos, ApplicationEventPublisher eventos) {
        this.agendamentos = agendamentos;
        this.administracao = administracao;
        this.pacientes = pacientes;
        this.listaDeEspera = listaDeEspera;
        this.procedimentos = procedimentos;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<Agendamento> noPeriodo(Instant inicio, Instant fim, UUID profissionalId, UUID salaId,
            UUID equipamentoId) {
        if (!fim.isAfter(inicio) || Duration.between(inicio, fim).compareTo(JANELA_MAXIMA) > 0) {
            throw new Erros.RegraViolada("periodo-invalido", "Período inválido (máximo de 62 dias).");
        }
        return agendamentos.noPeriodo(inicio, fim, profissionalId, salaId, equipamentoId);
    }

    @Transactional(readOnly = true)
    public Agendamento obter(UUID id) {
        return agendamentos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Agendamento"));
    }

    /** Histórico do paciente, do mais recente ao mais antigo, de qualquer status. */
    @Transactional(readOnly = true)
    public List<Agendamento> historicoDoPaciente(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
        return agendamentos.doPaciente(pacienteId, PageRequest.ofSize(LIMITE_DO_HISTORICO));
    }

    public Agendamento agendar(UUID pacienteId, Dados d) {
        return agendar(pacienteId, d, null, null);
    }

    /**
     * Agenda e, se vier um pacote, reserva a sessão na mesma transação: saldo zerado (422) desfaz o
     * agendamento. Sem pacote, o procedimento (opcional) só precisa existir e estar ativo.
     */
    public Agendamento agendar(UUID pacienteId, Dados d, UUID procedimentoId, UUID pacoteId) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        validarRecursos(d);
        exigirHorarioLivre(new UUID(0, 0), d);
        Agendamento a = regra(() -> new Agendamento(pacienteId, d.profissionalId(), d.salaId(), d.equipamentoId(), d
                .tipo(), d.inicio(), d.fim(), d.observacoes()));
        if (procedimentoId != null && pacoteId == null) {
            procedimentos.exigirProcedimentoAtivo(procedimentoId);
        }
        a.vincularProcedimento(pacoteId == null ? procedimentoId : null, pacoteId);
        gravar(a);
        if (pacoteId != null) {
            a.vincularProcedimento(procedimentos.reservarSessao(pacoteId, pacienteId, a.getId(), d.inicio()), pacoteId);
        }
        listaDeEspera.atenderAoAgendar(pacienteId, d.profissionalId(), d.inicio());
        eventos.publishEvent(new AgendamentoCriado(a.getId(), a.getClinicaId(), a.getPacienteId(), a
                .getProfissionalId(), a.getInicio(), a.getFim()));
        return a;
    }

    public Agendamento alterar(UUID id, long versao, Dados d) {
        Agendamento a = obter(id);
        if (!Objects.equals(a.getVersao(), versao)) {
            throw new Erros.Conflito("versao-desatualizada",
                    "O agendamento foi alterado por outra pessoa. Recarregue.");
        }
        validarRecursos(d);
        exigirHorarioLivre(id, d);
        boolean remarcou = regra(() -> a.alterar(d.profissionalId(), d.salaId(), d.equipamentoId(), d.tipo(), d
                .inicio(), d.fim(), d.observacoes()));
        if (remarcou && a.getPacoteId() != null) {
            procedimentos.exigirPacoteValidoEm(a.getPacoteId(), a.getInicio());
        }
        gravar(a);
        if (remarcou) {
            eventos.publishEvent(new AgendamentoRemarcado(a.getId(), a.getClinicaId(), a.getPacienteId(), a
                    .getProfissionalId(), a.getInicio(), a.getFim()));
        }
        return a;
    }

    public Agendamento mudarStatus(UUID id, StatusAgendamento novo, String motivo) {
        Agendamento a = obter(id);
        regra(() -> {
            a.mudarStatus(novo, motivo);
            return a;
        });
        if (a.getPacoteId() != null && (novo == StatusAgendamento.CANCELADO || novo == StatusAgendamento.FALTOU)) {
            procedimentos.devolverSessao(a.getId());
        }
        if (novo == StatusAgendamento.REALIZADO && (a.getTipo() == TipoAgendamento.PROCEDIMENTO
                || a.getPacoteId() != null)) {
            procedimentos.registrarRealizacao(new ProcedimentosApi.Realizacao(a.getId(), a.getClinicaId(), a
                    .getPacienteId(), a.getProfissionalId(), a.getProcedimentoId(), a.getPacoteId(), Instant.now()));
        }
        if (novo == StatusAgendamento.CANCELADO) {
            eventos.publishEvent(new AgendamentoCancelado(a.getId(), a.getClinicaId(), a.getPacienteId(), a
                    .getProfissionalId(), a.getInicio(), a.getFim()));
        }
        return a;
    }

    private void validarRecursos(Dados d) {
        administracao.profissional(d.profissionalId()).orElseThrow(() -> new Erros.RegraViolada(
                "profissional-inexistente", "Profissional não encontrado nesta clínica."));
        administracao.sala(d.salaId()).filter(AdministracaoApi.Recurso::ativo).orElseThrow(
                () -> new Erros.RegraViolada("sala-inexistente", "Sala não encontrada ou inativa."));
        if (d.equipamentoId() != null) {
            administracao.equipamento(d.equipamentoId()).filter(AdministracaoApi.Recurso::ativo).orElseThrow(
                    () -> new Erros.RegraViolada("equipamento-inexistente", "Equipamento não encontrado ou inativo."));
        }
    }

    private void exigirHorarioLivre(UUID ignorar, Dados d) {
        for (Agendamento c : agendamentos.conflitos(ignorar, d.inicio(), d.fim(), d.profissionalId(), d.salaId(), d
                .equipamentoId())) {
            if (c.getProfissionalId().equals(d.profissionalId())) {
                throw new Erros.Conflito("profissional-ocupado", "O profissional já tem atendimento neste horário.");
            }
            if (c.getSalaId().equals(d.salaId())) {
                throw new Erros.Conflito("sala-ocupada", "A sala já está reservada neste horário.");
            }
            throw new Erros.Conflito("equipamento-ocupado", "O equipamento já está reservado neste horário.");
        }
    }

    /** Grava já: a restrição de exclusão do banco dispara aqui e vira 409, não 500. */
    private void gravar(Agendamento a) {
        try {
            agendamentos.saveAndFlush(a);
        } catch (DataIntegrityViolationException | PessimisticLockingFailureException e) {
            // Reservas simultâneas no mesmo horário: o Postgres pode escolher uma como vítima de deadlock na
            // checagem das constraints de exclusão. Para o cliente é o mesmo caso de horário já reservado.
            throw new Erros.Conflito("horario-ocupado", "Este horário acabou de ser reservado. Escolha outro.");
        }
    }

    private static <T> T regra(java.util.function.Supplier<T> bloco) {
        try {
            return bloco.get();
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new Erros.RegraViolada("regra-da-agenda", e.getMessage() + ".");
        }
    }
}
