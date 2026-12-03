package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import br.com.dermacrm.relacionamento.RelacionamentoApi;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import br.com.dermacrm.relacionamento.repository.NpsRepository;
import br.com.dermacrm.relacionamento.repository.RetornoProgramadoRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class RelacionamentoApiImpl implements RelacionamentoApi {

    private final LeadRepository leads;
    private final NpsRepository nps;
    private final RetornoProgramadoRepository retornos;

    RelacionamentoApiImpl(LeadRepository leads, NpsRepository nps, RetornoProgramadoRepository retornos) {
        this.leads = leads;
        this.nps = nps;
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

    @Override
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        var respostas = nps.doPaciente(pacienteId).stream().map(n -> LinhaDeExportacao.de("id", n.getId(), "nota", n
                .getNota(), "comentario", n.getComentario(), "respondidoEm", n.getCriadoEm())).toList();
        return Map.of("nps", respostas);
    }
}
