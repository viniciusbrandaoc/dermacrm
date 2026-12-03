package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import br.com.dermacrm.relacionamento.domain.Lead;
import br.com.dermacrm.relacionamento.domain.OrigemLead;
import br.com.dermacrm.relacionamento.domain.RegraDeRetorno;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import br.com.dermacrm.relacionamento.repository.RegraDeRetornoRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Oito leads fictícios em etapas variadas para a demonstração do funil. */
@Component
@Profile("demo")
@Order(55)
class SeedDemoRelacionamento implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoRelacionamento.class);
    static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private record Modelo(String nome, OrigemLead origem, String interesse, StatusLead status, String motivo) {
    }

    private static final Modelo[] LEADS = {
            new Modelo("Carolina Mendes", OrigemLead.INSTAGRAM, "Limpeza de pele", StatusLead.NOVO, null),
            new Modelo("Rodrigo Fontes", OrigemLead.SITE, "Consulta dermatológica", StatusLead.NOVO, null),
            new Modelo("Alice Prado", OrigemLead.INDICACAO, "Peeling", StatusLead.AVALIACAO_AGENDADA, null),
            new Modelo("Murilo Campos", OrigemLead.GOOGLE, "Laser para manchas", StatusLead.AVALIACAO_AGENDADA,
                    null),
            new Modelo("Letícia Barros", OrigemLead.WHATSAPP, "Botox", StatusLead.ORCAMENTO_ENVIADO, null),
            new Modelo("Fábio Neves", OrigemLead.INSTAGRAM, "Tratamento de acne", StatusLead.ORCAMENTO_ENVIADO,
                    null),
            new Modelo("Sabrina Luz", OrigemLead.INDICACAO, "Bioestimulador", StatusLead.PERDIDO,
                    "Achou o valor alto"),
            new Modelo("Heitor Matos", OrigemLead.OUTRO, "Retirada de pinta", StatusLead.PERDIDO,
                    "Foi para outra clínica")};

    private final OperacaoDeSistema sistema;
    private final LeadRepository leads;
    private final RegraDeRetornoRepository regras;
    private final ProcedimentosApi procedimentos;

    SeedDemoRelacionamento(OperacaoDeSistema sistema, LeadRepository leads, RegraDeRetornoRepository regras,
            ProcedimentosApi procedimentos) {
        this.sistema = sistema;
        this.leads = leads;
        this.regras = regras;
        this.procedimentos = procedimentos;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            semearRegras();
            if (leads.count() > 0) {
                return null;
            }
            int i = 0;
            for (Modelo m : LEADS) {
                Lead lead = new Lead(m.nome(), String.format("(61) 98888-%04d", 2000 + i), "lead" + (i + 1)
                        + "@exemplo.dermacrm.local", m.origem(), m.interesse());
                lead.paraClinica(CLINICA_DEMO);
                if (m.status() != StatusLead.NOVO) {
                    lead.mudarStatus(m.status(), m.motivo());
                }
                leads.save(lead);
                i++;
            }
            log.info("Seed de demonstração: {} leads fictícios", LEADS.length);
            return null;
        });
    }

    /** Duas regras de retorno sobre os primeiros procedimentos do catálogo fictício. */
    private void semearRegras() {
        if (regras.count() > 0) {
            return;
        }
        var catalogo = procedimentos.ativos();
        String[] mensagens = {"Já faz alguns meses do seu último atendimento. Que tal agendar o seu retorno?",
                "Está na hora de cuidar da sua pele de novo. Fale com a clínica para agendar."};
        int[] meses = {3, 6};
        for (int k = 0; k < Math.min(2, catalogo.size()); k++) {
            RegraDeRetorno r = new RegraDeRetorno(catalogo.get(k).id(), meses[k], mensagens[k], true);
            r.paraClinica(CLINICA_DEMO);
            regras.save(r);
        }
    }
}
