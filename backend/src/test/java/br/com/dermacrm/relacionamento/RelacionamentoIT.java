package br.com.dermacrm.relacionamento;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.RECEPCAO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Funil de leads, conversão em paciente, NPS e aniversariantes pela API. */
@TesteDeIntegracao
class RelacionamentoIT {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    Cenario cenario;
    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    ClinicaDeTeste clinica;
    String token;

    @BeforeEach
    void preparar() {
        clinica = cenario.novaClinica();
        token = clinica.token(RECEPCAO);
    }

    @Test
    void percorreOFunilEConverteEmPaciente() throws Exception {
        String id = criarLead("Marina Teste");
        assertThat(chamar(HttpMethod.GET, "/api/v1/leads?status=NOVO", null)).contains(id);

        assertThat(status(id, "AVALIACAO_AGENDADA", null)).isEqualTo(200);
        assertThat(chamar(HttpMethod.GET, "/api/v1/leads?status=NOVO", null)).doesNotContain(id);
        assertThat(status(id, "CONVERTIDO", null)).as("convertido só pela conversão").isEqualTo(422);

        var conversao = mvc.post().uri("/api/v1/leads/" + id + "/conversao").header("Authorization",
                "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"dataNascimento\":\"1992-06-15\",\"sexo\":\"FEMININO\"}")
                .exchange();
        assertThat(conversao.getResponse().getStatus()).isEqualTo(200);
        String corpo = conversao.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat((String) JsonPath.read(corpo, "$.status")).isEqualTo("CONVERTIDO");
        String pacienteId = JsonPath.read(corpo, "$.pacienteId");
        assertThat(chamar(HttpMethod.GET, "/api/v1/pacientes/" + pacienteId, null)).contains("Marina Teste");

        assertThat(status(id, "NOVO", null)).as("convertido não volta").isEqualTo(422);
        assertThat(mvc.delete().uri("/api/v1/leads/" + id).header("Authorization", "Bearer " + token).exchange()
                .getResponse().getStatus()).as("convertido não é excluído").isEqualTo(422);
    }

    /** O evento sai com a clínica já preenchida: o ouvinte assíncrono grava o aviso na clínica certa. */
    @Test
    void leadNovoGeraAvisoNaClinicaCerta() throws Exception {
        criarLead("Aviso Teste");
        String sql = "select count(*) from mensagem_enviada where tipo = 'AVISO_LEAD' and clinica_id = ?";
        long fim = System.currentTimeMillis() + 10_000;
        Integer avisos = 0;
        while (avisos == 0 && System.currentTimeMillis() < fim) {
            Thread.sleep(100);
            avisos = jdbc.queryForObject(sql, Integer.class, clinica.id());
        }
        assertThat(avisos).as("aviso gravado na clínica do lead").isEqualTo(1);
    }

    @Test
    void perdidoPedeMotivoEPodeSerReaberto() throws Exception {
        String id = criarLead("Pedro Teste");
        assertThat(status(id, "PERDIDO", null)).isEqualTo(422);
        assertThat(status(id, "PERDIDO", "Achou caro")).isEqualTo(200);
        assertThat(status(id, "ORCAMENTO_ENVIADO", null)).as("perdido só reabre como novo").isEqualTo(422);
        assertThat(status(id, "NOVO", null)).isEqualTo(200);
        assertThat(mvc.delete().uri("/api/v1/leads/" + id).header("Authorization", "Bearer " + token).exchange()
                .getResponse().getStatus()).isEqualTo(204);
        assertThat(mvc.get().uri("/api/v1/leads/" + id).header("Authorization", "Bearer " + token).exchange()
                .getResponse().getStatus()).isEqualTo(404);
    }

    @Test
    void administradorNaoConverteLeadENenhumPacienteNasce() throws Exception {
        String id = criarLead("Lead do Admin");
        String antes = chamar(HttpMethod.GET, "/api/v1/pacientes?tamanho=100", null);
        var r = mvc.post().uri("/api/v1/leads/" + id + "/conversao").header("Authorization",
                "Bearer " + clinica.token(Perfil.ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"dataNascimento\":\"1992-06-15\",\"sexo\":\"FEMININO\"}")
                .exchange();
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
        assertThat(chamar(HttpMethod.GET, "/api/v1/pacientes?tamanho=100", null)).isEqualTo(antes).doesNotContain(
                "Lead do Admin");
    }

    @Test
    void sexoInvalidoETelefoneInvalidoViram400SemVazarDetalhe() throws Exception {
        String id = criarLead("Lead Validacao");
        var r = mvc.post().uri("/api/v1/leads/" + id + "/conversao").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"dataNascimento\":\"1992-06-15\",\"sexo\":\"XYZ\"}")
                .exchange();
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        assertThat(r.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain("br.com.dermacrm");
        var tel = mvc.post().uri("/api/v1/leads").header("Authorization", "Bearer " + token).contentType(
                MediaType.APPLICATION_JSON).content("{\"nome\":\"A\",\"telefone\":\"abc\",\"origem\":\"SITE\"}")
                .exchange();
        assertThat(tel.getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void dadosInvalidosDeLeadViramErroDeValidacao() {
        var r = mvc.post().uri("/api/v1/leads").header("Authorization", "Bearer " + token).contentType(
                MediaType.APPLICATION_JSON).content("{\"nome\":\"\",\"telefone\":\"1\",\"origem\":\"SITE\"}")
                .exchange();
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void npsGuardaNotaEMostraMedia() throws Exception {
        String corpo = "{\"pacienteId\":\"" + clinica.pacienteId() + "\",\"nota\":%d,\"comentario\":\"Ótimo\"}";
        for (int nota : new int[]{10, 8}) {
            var r = mvc.post().uri("/api/v1/nps").header("Authorization", "Bearer " + token).contentType(
                    MediaType.APPLICATION_JSON).content(corpo.formatted(nota)).exchange();
            assertThat(r.getResponse().getStatus()).isEqualTo(201);
        }
        var invalida = mvc.post().uri("/api/v1/nps").header("Authorization", "Bearer " + token).contentType(
                MediaType.APPLICATION_JSON).content(corpo.formatted(11)).exchange();
        assertThat(invalida.getResponse().getStatus()).as("nota acima de 10").isEqualTo(400);

        String resumo = chamar(HttpMethod.GET, "/api/v1/nps", clinica.token(DERMATOLOGISTA));
        assertThat((Double) JsonPath.read(resumo, "$.media")).isEqualTo(9.0);
        assertThat((Integer) JsonPath.read(resumo, "$.total")).isEqualTo(2);
    }

    @Test
    void aniversariantesDoMesTrazSoOsDoMes() {
        // O paciente do Cenario nasceu em março de 1985 (o "outro"); o mês 3 o traz, o mês 4 não.
        assertThat(chamar(HttpMethod.GET, "/api/v1/aniversariantes?mes=3", null)).contains(clinica.outroPacienteId()
                .toString());
        assertThat(chamar(HttpMethod.GET, "/api/v1/aniversariantes?mes=4", null)).doesNotContain(clinica
                .outroPacienteId().toString());
    }

    private String criarLead(String nome) throws Exception {
        var r = mvc.post().uri("/api/v1/leads").header("Authorization", "Bearer " + token).contentType(
                MediaType.APPLICATION_JSON).content(
                        "{\"nome\":\"" + nome
                                + "\",\"telefone\":\"(61) 95555-0000\",\"origem\":\"INSTAGRAM\",\"interesse\":\"Peeling\"}")
                .exchange();
        assertThat(r.getResponse().getStatus()).isEqualTo(201);
        return JsonPath.read(r.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
    }

    private int status(String id, String novo, String motivo) {
        String corpo = "{\"status\":\"" + novo + "\"" + (motivo == null ? "" : ",\"motivo\":\"" + motivo + "\"")
                + "}";
        return mvc.post().uri("/api/v1/leads/" + id + "/status").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange().getResponse().getStatus();
    }

    private String chamar(HttpMethod metodo, String uri, String outroToken) {
        MockHttpServletResponse r = mvc.method(metodo).uri(uri)
                .header("Authorization", "Bearer " + (outroToken == null ? token : outroToken)).exchange()
                .getResponse();
        try {
            return r.getContentAsString(StandardCharsets.UTF_8);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
