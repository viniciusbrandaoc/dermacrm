package br.com.dermacrm.agenda;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Agendar a partir de pacote: reserva na mesma transação, saldo zerado, devolução e baixa definitiva. */
@TesteDeIntegracao
class PacoteNaAgendaIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    ClinicaDeTeste c;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
    }

    @Test
    void saldoZeradoDevolve422EODesfazOAgendamento() throws Exception {
        // O pacote do cenário tem 2 sessões.
        idDe(agendar("2032-06-01T13:00:00Z", "2032-06-01T13:30:00Z", c.pacoteId()));
        idDe(agendar("2032-06-02T13:00:00Z", "2032-06-02T13:30:00Z", c.pacoteId()));
        assertThat(saldo()).isEqualTo(0);

        var terceiro = agendar("2032-06-03T13:00:00Z", "2032-06-03T13:30:00Z", c.pacoteId());
        assertThat(terceiro).hasStatus(422).bodyText().contains("saldo-zerado");
        assertThat(listarAgenda("2032-06-03T00:00:00Z", "2032-06-04T00:00:00Z")).as("agendamento desfeito")
                .doesNotContain("2032-06-03T13:00:00Z");
        assertThat(saldo()).isEqualTo(0);
    }

    @Test
    void cancelarEFaltarDevolvemEORealizadoConsomeDeVez() throws Exception {
        String cancelado = idDe(agendar("2032-07-01T13:00:00Z", "2032-07-01T13:30:00Z", c.pacoteId()));
        String faltou = idDe(agendar("2032-07-02T13:00:00Z", "2032-07-02T13:30:00Z", c.pacoteId()));
        assertThat(saldo()).isEqualTo(0);

        assertThat(status(cancelado, "{\"status\":\"CANCELADO\",\"motivo\":\"teste\"}")).hasStatusOk();
        assertThat(saldo()).as("cancelar devolve").isEqualTo(1);
        assertThat(status(faltou, "{\"status\":\"FALTOU\"}")).hasStatusOk();
        assertThat(saldo()).as("faltar devolve").isEqualTo(2);

        String realizado = idDe(agendar("2032-07-03T13:00:00Z", "2032-07-03T13:30:00Z", c.pacoteId()));
        assertThat(saldo()).isEqualTo(1);
        for (String novo : new String[]{"EM_ATENDIMENTO", "REALIZADO"}) {
            assertThat(status(realizado, "{\"status\":\"" + novo + "\"}")).hasStatusOk();
        }
        assertThat(saldo()).as("realizado consome de vez").isEqualTo(1);
        assertThat(status(realizado, "{\"status\":\"CANCELADO\"}")).as("realizado não volta atrás").hasStatus(422);
        assertThat(saldo()).isEqualTo(1);
    }

    @Test
    void pacoteDeOutroPacienteOuCanceladoNaoPodeSerUsado() throws Exception {
        var outroPaciente = agendar(c.outroPacienteId(), "2032-08-01T13:00:00Z", "2032-08-01T13:30:00Z", c
                .pacoteId());
        assertThat(outroPaciente).hasStatus(422).bodyText().contains("pacote-de-outro-paciente");

        var semMotivo = mvc.post().uri("/api/v1/pacotes/" + c.pacoteId() + "/cancelamento").header("Authorization",
                "Bearer " + c.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content("{}").exchange();
        assertThat(semMotivo).as("motivo é obrigatório").hasStatus(400);
        var cancelado = mvc.post().uri("/api/v1/pacotes/" + c.pacoteId() + "/cancelamento").header("Authorization",
                "Bearer " + c.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"motivo\":\"Desistência\"}")
                .exchange();
        assertThat(cancelado).hasStatusOk().bodyText().contains("Desistência");
        assertThat(agendar("2032-08-02T13:00:00Z", "2032-08-02T13:30:00Z", c.pacoteId())).hasStatus(422).bodyText()
                .contains("pacote-cancelado");
    }

    @Test
    void remarcarParaDepoisDaValidadeDevolve422() throws Exception {
        // O pacote do cenário vale até 2035-12-31.
        String id = idDe(agendar("2032-09-01T13:00:00Z", "2032-09-01T13:30:00Z", c.pacoteId()));
        var versao = JsonPath.read(texto(mvc.get().uri("/api/v1/agendamentos/" + id).header("Authorization",
                "Bearer " + c.token(RECEPCAO)).exchange()), "$.versao");
        String corpo = "{\"versao\":" + versao + ",\"profissionalId\":\"" + c.usuario(DERMATOLOGISTA).id()
                + "\",\"salaId\":\"" + c.salaId() + "\",\"tipo\":\"PROCEDIMENTO\",\"inicio\":\"2036-01-10T13:00:00Z\","
                + "\"fim\":\"2036-01-10T13:30:00Z\"}";
        var r = mvc.put().uri("/api/v1/agendamentos/" + id).header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
        assertThat(r).hasStatus(422).bodyText().contains("pacote-vencido");
    }

    private int saldo() throws Exception {
        var r = mvc.get().uri("/api/v1/pacientes/" + c.pacienteId() + "/pacotes").header("Authorization", "Bearer "
                + c.token(RECEPCAO)).exchange();
        return JsonPath.read(texto(r), "$[0].saldo");
    }

    private String listarAgenda(String inicio, String fim) throws Exception {
        return texto(mvc.get().uri("/api/v1/agendamentos?inicio=" + inicio + "&fim=" + fim).header("Authorization",
                "Bearer " + c.token(RECEPCAO)).exchange());
    }

    private MvcTestResult agendar(String inicio, String fim, UUID pacoteId) {
        return agendar(c.pacienteId(), inicio, fim, pacoteId);
    }

    private MvcTestResult agendar(UUID paciente, String inicio, String fim, UUID pacoteId) {
        String corpo = "{\"pacienteId\":\"" + paciente + "\",\"profissionalId\":\"" + c.usuario(DERMATOLOGISTA).id()
                + "\",\"salaId\":\"" + c.salaId() + "\",\"tipo\":\"PROCEDIMENTO\",\"inicio\":\"" + inicio
                + "\",\"fim\":\"" + fim + "\",\"pacoteId\":\"" + pacoteId + "\"}";
        return mvc.post().uri("/api/v1/agendamentos").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private MvcTestResult status(String agendamento, String corpo) {
        return mvc.post().uri("/api/v1/agendamentos/" + agendamento + "/status").header("Authorization", "Bearer "
                + c.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private static String idDe(MvcTestResult r) throws Exception {
        assertThat(r).hasStatus(201);
        return JsonPath.read(texto(r), "$.id");
    }

    private static String texto(MvcTestResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
