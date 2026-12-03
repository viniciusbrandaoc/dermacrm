package br.com.dermacrm.relacionamento.controller;

import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.ConverterLeadRequest;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.LeadDto;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.LeadRequest;
import br.com.dermacrm.relacionamento.controller.RelacionamentoDtos.MudarStatusLeadRequest;
import br.com.dermacrm.relacionamento.domain.Lead;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.service.LeadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/leads")
@Tag(name = "Leads")
public class LeadController {

    private final LeadService leads;

    LeadController(LeadService leads) {
        this.leads = leads;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('LEAD_LER')")
    @Operation(summary = "Leads da clínica, do mais recente ao mais antigo; filtra por etapa do funil")
    public List<LeadDto> listarLeads(@RequestParam(required = false) StatusLead status) {
        return leads.listar(status).stream().map(LeadController::dto).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('LEAD_LER')")
    @Operation(summary = "Um lead")
    public LeadDto obterLead(@PathVariable UUID id) {
        return dto(leads.obter(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('LEAD_EDITAR')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um lead (etapa inicial: novo) e avisa a recepção")
    public LeadDto criarLead(@Valid @RequestBody LeadRequest r) {
        return dto(leads.criar(new LeadService.Dados(r.nome(), r.telefone(), r.email(), r.origem(), r
                .interesse())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('LEAD_EDITAR')")
    @Operation(summary = "Corrige os dados de contato do lead")
    public LeadDto atualizarLead(@PathVariable UUID id, @Valid @RequestBody LeadRequest r) {
        return dto(leads.atualizar(id, new LeadService.Dados(r.nome(), r.telefone(), r.email(), r.origem(), r
                .interesse())));
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAuthority('LEAD_EDITAR')")
    @Operation(summary = "Move o lead no funil; perdido exige motivo e convertido só pela conversão")
    public LeadDto mudarStatusDoLead(@PathVariable UUID id, @Valid @RequestBody MudarStatusLeadRequest r) {
        return dto(leads.mudarStatus(id, r.status(), r.motivo()));
    }

    @PostMapping("/{id}/conversao")
    @PreAuthorize("hasAuthority('LEAD_EDITAR') and hasAuthority('PACIENTE_EDITAR')")
    @Operation(summary = "Converte o lead em paciente (cria o cadastro com nome, telefone e email do lead)")
    public LeadDto converterLead(@PathVariable UUID id, @Valid @RequestBody ConverterLeadRequest r) {
        return dto(leads.converter(id, r.dataNascimento(), r.sexo()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('LEAD_EDITAR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui o lead (convertido não pode ser excluído)")
    public void excluirLead(@PathVariable UUID id) {
        leads.excluir(id);
    }

    private static LeadDto dto(Lead l) {
        return new LeadDto(l.getId(), l.getNome(), l.getTelefone(), l.getEmail(), l.getOrigem(), l.getInteresse(), l
                .getStatus(), l.getMotivoPerda(), l.getPacienteId(), l.getCriadoEm());
    }
}
