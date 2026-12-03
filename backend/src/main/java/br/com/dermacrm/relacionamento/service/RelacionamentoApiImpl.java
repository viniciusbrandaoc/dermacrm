package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.relacionamento.RelacionamentoApi;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class RelacionamentoApiImpl implements RelacionamentoApi {

    private final LeadRepository leads;

    RelacionamentoApiImpl(LeadRepository leads) {
        this.leads = leads;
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
