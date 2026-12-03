package br.com.dermacrm.relacionamento;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.RECEPCAO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.notificacoes.service.NotificacoesService;
import br.com.dermacrm.procedimentos.ProcedimentoRealizado;
import br.com.dermacrm.relacionamento.service.RetornosService;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Regras de retorno pela API, consumidor idempotente de ProcedimentoRealizado e envio na data. */
@TesteDeIntegracao
class CampanhasRetornoIT {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    Cenario cenario;
    @Autowired
    RetornosService retornos;
    @Autowired
    NotificacoesService notificacoes;
    @Autowired
    JdbcTemplate jdbc;

    ClinicaDeTeste c;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
    }

    @Test
    void oMesmoEventoDuasVezesNaoDuplicaORetorno() throws Exception {
        criarRegra(c.procedimentoId().toString(), 3, true);
        var evento = evento(Instant.now());

        assertThat(retornos.aoRealizarProcedimento(evento)).isEqualTo(1);
        assertThat(retornos.aoRealizarProcedimento(evento)).as("segunda entrega do mesmo evento").isZero();

        assertThat(contarRetornos("PROGRAMADO")).isEqualTo(1);
        var lista = mvc.get().uri("/api/v1/campanhas/retornos").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .exchange();
        assertThat(lista).hasStatusOk().bodyJson().extractingPath("$[0].status").isEqualTo("PROGRAMADO");
    }

    @Test
    void regraInativaNaoProgramaRetorno() throws Exception {
        criarRegra(c.procedimentoId().toString(), 3, false);
        assertThat(retornos.aoRealizarProcedimento(evento(Instant.now()))).isZero();
        assertThat(contarRetornos("PROGRAMADO")).isZero();
    }

    @Test
    void naDataOReturnoSaiUmaVezEViraMensagemDeWhatsApp() throws Exception {
        criarRegra(c.procedimentoId().toString(), 3, true);
        // Atendimento de um ano atrás: o retorno previsto para nove meses atrás já venceu.
        retornos.aoRealizarProcedimento(evento(Instant.now().minus(365, ChronoUnit.DAYS)));

        assertThat(retornos.emitirDevidos(Instant.now())).isPositive();
        assertThat(contarRetornos("ENVIADO")).isEqualTo(1);
        assertThat(retornos.emitirDevidos(Instant.now())).as("já enviado, não sai de novo").isZero();

        String retornoId = jdbc.queryForObject("select id::text from retorno_programado where clinica_id = ?",
                String.class, c.id());
        var evento = new RetornoDevido(java.util.UUID.fromString(retornoId), c.id(), c.pacienteId());
        notificacoes.aoDevidoRetorno(evento);
        notificacoes.aoDevidoRetorno(evento);
        assertThat(jdbc.queryForObject("select count(*) from mensagem_enviada where clinica_id = ? and tipo ="
                + " 'RETORNO' and canal = 'WHATSAPP'", Integer.class, c.id())).isEqualTo(1);
    }

    @Test
    void pacienteInativoOuSemConsentimentoNaoRecebeERetornoViraCancelado() throws Exception {
        criarRegra(c.procedimentoId().toString(), 3, true);
        retornos.aoRealizarProcedimento(evento(Instant.now().minus(365, ChronoUnit.DAYS)));
        jdbc.update("update paciente set consentimento_lgpd = false where id = ?", c.pacienteId());

        assertThat(retornos.emitirDevidos(Instant.now())).isZero();

        assertThat(contarRetornos("CANCELADO")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select motivo_cancelamento from retorno_programado where clinica_id = ?",
                String.class, c.id())).contains("consentimento");
        assertThat(jdbc.queryForObject("select count(*) from mensagem_enviada where clinica_id = ? and tipo ="
                + " 'RETORNO'", Integer.class, c.id())).isZero();
    }

    @Test
    void pacienteInativoNaoRecebeRetorno() throws Exception {
        criarRegra(c.procedimentoId().toString(), 3, true);
        retornos.aoRealizarProcedimento(evento(Instant.now().minus(365, ChronoUnit.DAYS)));
        jdbc.update("update paciente set ativo = false where id = ?", c.pacienteId());

        assertThat(retornos.emitirDevidos(Instant.now())).isZero();

        assertThat(contarRetornos("CANCELADO")).isEqualTo(1);
    }

    @Test
    void regraDeOutraClinicaNaoApareceNemMudaPelaAPI() throws Exception {
        String id = criarRegra(c.procedimentoId().toString(), 3, true);
        var outra = cenario.novaClinica();
        var lista = mvc.get().uri("/api/v1/campanhas/regras").header("Authorization", "Bearer " + outra.token(
                RECEPCAO)).exchange();
        assertThat(lista).hasStatusOk();
        assertThat(lista.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain(id);
        var put = mvc.put().uri("/api/v1/campanhas/regras/" + id).header("Authorization", "Bearer " + outra.token(
                RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(corpo(outra.procedimentoId().toString(), 4,
                        true))
                .exchange();
        assertThat(put).hasStatus(404);
    }

    @Test
    void mensagemEMesesInvalidosViram400() {
        var r = mvc.post().uri("/api/v1/campanhas/regras").header("Authorization", "Bearer " + c.token(DERMATOLOGISTA))
                .contentType(MediaType.APPLICATION_JSON).content(corpo(c.procedimentoId().toString(), 0, true))
                .exchange();
        assertThat(r).hasStatus(400);
    }

    private ProcedimentoRealizado evento(Instant quando) {
        return new ProcedimentoRealizado(c.agendamentoId(), c.id(), c.pacienteId(), c.usuario(DERMATOLOGISTA).id(), c
                .procedimentoId(), null, quando);
    }

    private int contarRetornos(String status) {
        return jdbc.queryForObject("select count(*) from retorno_programado where clinica_id = ? and status = ?",
                Integer.class, c.id(), status);
    }

    private static String corpo(String procedimentoId, int meses, boolean ativa) {
        return "{\"procedimentoId\":\"" + procedimentoId + "\",\"mesesDepois\":" + meses
                + ",\"mensagem\":\"Hora de agendar o seu retorno.\",\"ativa\":" + ativa + "}";
    }

    private String criarRegra(String procedimentoId, int meses, boolean ativa) throws Exception {
        var r = mvc.post().uri("/api/v1/campanhas/regras").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo(procedimentoId, meses, ativa)).exchange();
        assertThat(r).hasStatus(201);
        return JsonPath.read(r.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
    }
}
