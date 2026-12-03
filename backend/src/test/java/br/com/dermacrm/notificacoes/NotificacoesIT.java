package br.com.dermacrm.notificacoes;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.ENFERMAGEM;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.RECEPCAO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.agenda.AgendamentoCriado;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.repository.MensagemRepository;
import br.com.dermacrm.notificacoes.service.AnonimizacaoDeAvisosDeLead;
import br.com.dermacrm.notificacoes.service.NotificacoesService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Consumidor idempotente e a simulação da resposta do paciente, com banco e API reais. */
@TesteDeIntegracao
class NotificacoesIT {

    @Autowired
    NotificacoesService notificacoes;
    @Autowired
    MensagemRepository mensagens;
    @Autowired
    AgendamentoRepository agendamentos;
    @Autowired
    OperacaoDeSistema sistema;
    @Autowired
    MockMvcTester mvc;
    @Autowired
    Cenario cenario;
    @Autowired
    AnonimizacaoDeAvisosDeLead anonimizacaoDeAvisos;
    @Autowired
    JdbcTemplate jdbc;

    ClinicaDeTeste clinica;

    @BeforeEach
    void preparar() {
        clinica = cenario.novaClinica();
    }

    @Test
    void oMesmoEventoDuasVezesNaoDuplicaMensagem() {
        var evento = new AgendamentoCriado(clinica.agendamentoId(), clinica.id(), clinica.pacienteId(), clinica
                .usuario(DERMATOLOGISTA).id(), Instant.parse("2032-02-02T13:00:00Z"),
                Instant.parse(
                        "2032-02-02T13:30:00Z"));

        notificacoes.aoCriarAgendamento(evento);
        long aposOPrimeiro = confirmacoes();
        notificacoes.aoCriarAgendamento(evento);

        assertThat(aposOPrimeiro).as("a primeira entrega gera mensagem").isPositive();
        assertThat(confirmacoes()).as("a segunda entrega do mesmo evento não gera nada").isEqualTo(aposOPrimeiro);
    }

    @Test
    void avisoDeLeadAntigoPerdeONomeDoLeadNoJobDiario() {
        UUID antigo = sistema.comoClinica(clinica.id(), () -> {
            var m = new MensagemEnviada(MensagemEnviada.Canal.SISTEMA, MensagemEnviada.Tipo.AVISO_LEAD, "Recepção",
                    "Novo lead: Fulana de Tal (origem SITE). Entre em contato.", null, null, 1, null);
            m.paraClinica(clinica.id());
            return mensagens.save(m).getId();
        });
        jdbc.update("update mensagem_enviada set criado_em = ? where id = ?", java.sql.Timestamp.from(Instant.now()
                .minusSeconds(3L * 365 * 24 * 3600)), antigo);

        anonimizacaoDeAvisos.anonimizarAntigos(Instant.now());

        String conteudo = jdbc.queryForObject("select conteudo from mensagem_enviada where id = ?", String.class,
                antigo);
        assertThat(conteudo).doesNotContain("Fulana");
    }

    @Test
    void eventoDeOutraClinicaNaoGravaNaClinicaDoUsuario() {
        var outra = cenario.novaClinica();
        // Evento diz que é da clínica "outra", mas o paciente é desta: não existe lá, então nada é enviado.
        var evento = new AgendamentoCriado(clinica.agendamentoId(), outra.id(), clinica.pacienteId(), clinica.usuario(
                DERMATOLOGISTA).id(), Instant.now(), Instant.now().plusSeconds(1800));
        notificacoes.aoCriarAgendamento(evento);
        assertThat(confirmacoes()).isZero();
    }

    @Test
    void pacienteConfirmaPelaSimulacaoEAgendaMuda() {
        String mensagem = clinica.mensagemId().toString();
        var r = simular(clinica.token(RECEPCAO), mensagem, "CONFIRMOU");
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(statusDoAgendamento()).isEqualTo(StatusAgendamento.CONFIRMADO);

        // Já respondida: a mesma mensagem não aceita outra resposta.
        assertThat(simular(clinica.token(RECEPCAO), mensagem, "CANCELOU").getResponse().getStatus()).isEqualTo(422);
        assertThat(statusDoAgendamento()).isEqualTo(StatusAgendamento.CONFIRMADO);
    }

    @Test
    void pacienteCancelaPelaSimulacaoEAgendaMuda() {
        var r = simular(clinica.token(DERMATOLOGISTA), clinica.mensagemId().toString(), "CANCELOU");
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(statusDoAgendamento()).isEqualTo(StatusAgendamento.CANCELADO);
    }

    @Test
    void naoSimulaRespostaDeMensagemDeOutraClinicaNemSemPermissao() {
        var outra = cenario.novaClinica();
        assertThat(simular(outra.token(RECEPCAO), clinica.mensagemId().toString(), "CONFIRMOU").getResponse()
                .getStatus()).isEqualTo(404);
        assertThat(simular(clinica.token(ENFERMAGEM), clinica.mensagemId().toString(), "CONFIRMOU").getResponse()
                .getStatus()).isEqualTo(403);
        assertThat(simular(clinica.token(Perfil.ADMINISTRADOR), clinica.mensagemId().toString(), "CONFIRMOU")
                .getResponse().getStatus()).as("administrador não mexe na agenda").isEqualTo(403);
        assertThat(statusDoAgendamento()).isEqualTo(StatusAgendamento.AGENDADO);
    }

    @Test
    void listaFiltraPorFalha() {
        sistema.comoClinica(clinica.id(), () -> {
            var falha = new MensagemEnviada(MensagemEnviada.Canal.WHATSAPP, MensagemEnviada.Tipo.LEMBRETE,
                    "(**) *****-1234", "Olá!", clinica.pacienteId(), null, 3, "ConnectException");
            falha.paraClinica(clinica.id());
            mensagens.save(falha);
            return null;
        });
        var corpo = mvc.get().uri("/api/v1/mensagens?status=FALHA").header("Authorization", "Bearer " + clinica.token(
                RECEPCAO)).exchange().getResponse();
        assertThat(corpo.getStatus()).isEqualTo(200);
        assertThat(contentAsString(corpo)).contains("ConnectException").doesNotContain(clinica.mensagemId()
                .toString());
    }

    private long confirmacoes() {
        return sistema.comoClinica(clinica.id(), () -> mensagens.contarDoAgendamento(clinica.agendamentoId(),
                MensagemEnviada.Tipo.CONFIRMACAO)) - 1;
    }

    private StatusAgendamento statusDoAgendamento() {
        return sistema.comoClinica(clinica.id(), () -> agendamentos.findById(clinica.agendamentoId()).orElseThrow()
                .getStatus());
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult simular(String token, String mensagem,
            String resposta) {
        return mvc.post().uri("/api/v1/mensagens/" + mensagem + "/resposta-simulada").header("Authorization",
                "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content("{\"resposta\":\"" + resposta
                        + "\"}")
                .exchange();
    }

    private static String contentAsString(org.springframework.mock.web.MockHttpServletResponse r) {
        try {
            return r.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
