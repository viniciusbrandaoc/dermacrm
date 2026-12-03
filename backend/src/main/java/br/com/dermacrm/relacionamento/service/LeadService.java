package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.relacionamento.LeadCriado;
import br.com.dermacrm.relacionamento.domain.Lead;
import br.com.dermacrm.relacionamento.domain.OrigemLead;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Funil de leads: cadastro, etapas e conversão em paciente (pela API pública de pacientes). */
@Service
@Transactional
public class LeadService {

    public record Dados(String nome, String telefone, String email, OrigemLead origem, String interesse) {
    }

    private final LeadRepository leads;
    private final PacientesApi pacientes;
    private final ApplicationEventPublisher eventos;

    LeadService(LeadRepository leads, PacientesApi pacientes, ApplicationEventPublisher eventos) {
        this.leads = leads;
        this.pacientes = pacientes;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<Lead> listar(StatusLead status) {
        return leads.porStatus(status);
    }

    @Transactional(readOnly = true)
    public Lead obter(UUID id) {
        return leads.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Lead"));
    }

    public Lead criar(Dados d) {
        Lead lead = leads
                .saveAndFlush(regra(() -> new Lead(d.nome(), d.telefone(), d.email(), d.origem(), d.interesse())));
        eventos.publishEvent(new LeadCriado(lead.getId(), lead.getClinicaId()));
        return lead;
    }

    public Lead atualizar(UUID id, Dados d) {
        Lead lead = obter(id);
        regra(() -> {
            lead.editar(d.nome(), d.telefone(), d.email(), d.origem(), d.interesse());
            return lead;
        });
        return lead;
    }

    public Lead mudarStatus(UUID id, StatusLead novo, String motivo) {
        Lead lead = obter(id);
        regra(() -> {
            lead.mudarStatus(novo, motivo);
            return lead;
        });
        return lead;
    }

    /** Cadastra o paciente com os dados do lead e fecha o lead como convertido, na mesma transação. */
    public Lead converter(UUID id, LocalDate dataNascimento, PacientesApi.Sexo sexo) {
        Lead lead = obter(id);
        if (lead.getStatus() == StatusLead.CONVERTIDO || lead.getStatus() == StatusLead.PERDIDO) {
            throw new Erros.RegraViolada("regra-do-lead", "Só lead em aberto pode ser convertido.");
        }
        PacientesApi.PacienteResumo paciente = regra(() -> pacientes.cadastrar(new PacientesApi.NovoPaciente(lead
                .getNome(), dataNascimento, sexo, lead.getTelefone(), lead.getEmail())));
        lead.converter(paciente.id());
        return lead;
    }

    public void excluir(UUID id) {
        Lead lead = obter(id);
        if (lead.getStatus() == StatusLead.CONVERTIDO) {
            throw new Erros.RegraViolada("lead-convertido", "Lead convertido não pode ser excluído.");
        }
        leads.delete(lead);
    }

    private static <T> T regra(Supplier<T> bloco) {
        try {
            return bloco.get();
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new Erros.RegraViolada("regra-do-lead", e.getMessage() + ".");
        }
    }
}
