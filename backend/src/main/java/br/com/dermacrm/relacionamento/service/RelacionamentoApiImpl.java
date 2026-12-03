package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.relacionamento.RelacionamentoApi;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import br.com.dermacrm.relacionamento.repository.RetornoProgramadoRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class RelacionamentoApiImpl implements RelacionamentoApi {

    private final LeadRepository leads;
    private final RetornoProgramadoRepository retornos;

    RelacionamentoApiImpl(LeadRepository leads, RetornoProgramadoRepository retornos) {
        this.leads = leads;
        this.retornos = retornos;
    }

    @Override
    public Optional<RetornoResumo> retorno(UUID id) {
        return retornos.findById(id).map(r -> new RetornoResumo(r.getId(), r.getPacienteId(), r.getMensagem()));
    }

    @Override
    public Optional<LeadResumo> lead(UUID id) {
        return leads.findById(id).map(l -> new LeadResumo(l.getId(), l.getNome(), l.getOrigem().name(), l
                .getInteresse()));
    }

    @Override
    public ConversaoDeLeads conversaoDeLeads(Instant de, Instant ate) {
        return new ConversaoDeLeads(leads.criadosNoPeriodo(de, ate), leads.criadosNoPeriodoComStatus(de, ate,
                StatusLead.CONVERTIDO));
    }
}
