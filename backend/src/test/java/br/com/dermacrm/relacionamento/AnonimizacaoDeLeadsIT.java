package br.com.dermacrm.relacionamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.relacionamento.domain.Lead;
import br.com.dermacrm.relacionamento.domain.OrigemLead;
import br.com.dermacrm.relacionamento.domain.StatusLead;
import br.com.dermacrm.relacionamento.repository.LeadRepository;
import br.com.dermacrm.relacionamento.service.AnonimizacaoDeLeads;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** LGPD: lead não convertido há mais de 2 anos é anonimizado; o recente e o convertido ficam intactos. */
@TesteDeIntegracao
class AnonimizacaoDeLeadsIT {

    @Autowired
    Cenario cenario;

    @Autowired
    OperacaoDeSistema sistema;

    @Autowired
    LeadRepository leads;

    @Autowired
    AnonimizacaoDeLeads anonimizacao;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void anonimizaSoOLeadAntigoNaoConvertido() {
        ClinicaDeTeste c = cenario.novaClinica();
        UUID antigo = novoLead(c, "Lead Antigo", null);
        UUID recente = novoLead(c, "Lead Recente", null);
        UUID antigoConvertido = novoLead(c, "Lead Antigo Convertido", c.outroPacienteId());
        envelhecer(antigo, 800);
        envelhecer(antigoConvertido, 800);
        envelhecer(recente, 700);

        int total = anonimizacao.anonimizarAntigos(Instant.now());

        assertThat(total).isGreaterThanOrEqualTo(1);
        var a = leitura(c, antigo);
        assertThat(a.getNome()).isEqualTo("Lead anonimizado");
        assertThat(a.getTelefone()).isEqualTo("anonimizado");
        assertThat(a.getEmail()).isNull();
        assertThat(a.getInteresse()).isNull();
        assertThat(a.getAnonimizadoEm()).isNotNull();
        assertThat(leitura(c, recente).getNome()).isEqualTo("Lead Recente");
        assertThat(leitura(c, recente).getAnonimizadoEm()).isNull();
        assertThat(leitura(c, antigoConvertido).getNome()).isEqualTo("Lead Antigo Convertido");
    }

    @Test
    void segundaExecucaoNaoAnonimizaDeNovo() {
        ClinicaDeTeste c = cenario.novaClinica();
        UUID antigo = novoLead(c, "Lead Antigo", null);
        envelhecer(antigo, 800);
        anonimizacao.anonimizarAntigos(Instant.now());
        Instant primeira = leitura(c, antigo).getAnonimizadoEm();

        anonimizacao.anonimizarAntigos(Instant.now().plus(1, ChronoUnit.DAYS));

        assertThat(leitura(c, antigo).getAnonimizadoEm()).isEqualTo(primeira);
    }

    @Test
    void anonimizaLeadPerdidoSemViolarOCheckDeMotivo() {
        ClinicaDeTeste c = cenario.novaClinica();
        UUID perdido = novoLead(c, "Lead Perdido", null);
        UUID novo = novoLead(c, "Lead Novo", null);
        sistema.comoClinica(c.id(), () -> {
            Lead l = leads.findById(perdido).orElseThrow();
            l.mudarStatus(StatusLead.PERDIDO, "Achou caro");
            return leads.save(l);
        });
        envelhecer(perdido, 1100);
        envelhecer(novo, 1100);

        anonimizacao.anonimizarAntigos(Instant.now());

        var p = leitura(c, perdido);
        assertThat(p.getAnonimizadoEm()).isNotNull();
        assertThat(p.getStatus()).isEqualTo(StatusLead.PERDIDO);
        assertThat(p.getMotivoPerda()).isEqualTo("anonimizado");
        var n = leitura(c, novo);
        assertThat(n.getAnonimizadoEm()).isNotNull();
        assertThat(n.getMotivoPerda()).isNull();
    }

    @Test
    void usaAUltimaAtividadeDoLeadParaOsDoisAnos() {
        ClinicaDeTeste c = cenario.novaClinica();
        UUID comAtividadeRecente = novoLead(c, "Lead Reativado", null);
        envelhecer(comAtividadeRecente, 1100);
        jdbc.update("update lead set atualizado_em = ? where id = ?", java.sql.Timestamp.from(Instant.now().minus(30,
                ChronoUnit.DAYS)), comAtividadeRecente);

        anonimizacao.anonimizarAntigos(Instant.now());

        assertThat(leitura(c, comAtividadeRecente).getAnonimizadoEm()).isNull();
    }

    private UUID novoLead(ClinicaDeTeste c, String nome, UUID pacienteConvertido) {
        return sistema.comoClinica(c.id(), () -> {
            Lead l = new Lead(nome, "(61) 95555-0000", nome + "@teste.local", OrigemLead.SITE, "Botox");
            l.paraClinica(c.id());
            if (pacienteConvertido != null) {
                l.converter(pacienteConvertido);
            }
            return leads.save(l).getId();
        });
    }

    /** Criado_em e atualizado_em são gravados pelo Hibernate; para simular o passado, atualiza direto no banco. */
    private void envelhecer(UUID leadId, int dias) {
        var data = java.sql.Timestamp.from(Instant.now().minus(dias, ChronoUnit.DAYS));
        jdbc.update("update lead set criado_em = ?, atualizado_em = ? where id = ?", data, data, leadId);
    }

    private Lead leitura(ClinicaDeTeste c, UUID id) {
        return sistema.comoClinica(c.id(), () -> leads.findById(id).orElseThrow());
    }
}
