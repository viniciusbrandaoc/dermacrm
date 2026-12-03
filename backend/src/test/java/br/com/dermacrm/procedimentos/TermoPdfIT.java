package br.com.dermacrm.procedimentos;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.RECEPCAO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** PDF do termo assinado: tipo certo, log_acesso de exportação e negação para quem não pode ler. */
@TesteDeIntegracao
class TermoPdfIT {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    Cenario cenario;
    @Autowired
    JdbcTemplate jdbc;

    ClinicaDeTeste c;
    String termoId;

    @BeforeEach
    void preparar() throws Exception {
        c = cenario.novaClinica();
        String corpo = "{\"modeloId\":\"" + c.modeloTermoId()
                + "\",\"nomeAssinante\":\"Paciente Fictício\",\"aceite\":true}";
        termoId = JsonPath.read(mvc.post().uri("/api/v1/pacientes/" + c.pacienteId() + "/termos").header(
                "Authorization", "Bearer " + c.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(corpo)
                .exchange().getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
    }

    @Test
    void baixarGeraPdfEGravaLogDeExportacao() {
        var r = mvc.get().uri("/api/v1/termos/" + termoId + "/pdf").header("Authorization", "Bearer " + c.token(
                DERMATOLOGISTA)).exchange();
        assertThat(r).hasStatusOk().hasContentType(MediaType.APPLICATION_PDF);
        assertThat(new String(r.getResponse().getContentAsByteArray(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo(
                "%PDF");
        assertThat(exportacoes()).isEqualTo(1);
    }

    @Test
    void quemNaoLeTermoRecebe403SemLog() {
        var r = mvc.get().uri("/api/v1/termos/" + termoId + "/pdf").header("Authorization", "Bearer " + c.token(
                RECEPCAO)).exchange();
        assertThat(r).hasStatus(403);
        assertThat(exportacoes()).isZero();
    }

    @Test
    void termoDeOutraClinicaNaoExiste() {
        var outra = cenario.novaClinica();
        var r = mvc.get().uri("/api/v1/termos/" + termoId + "/pdf").header("Authorization", "Bearer " + outra.token(
                DERMATOLOGISTA)).exchange();
        assertThat(r).hasStatus(404);
    }

    private int exportacoes() {
        return jdbc.queryForObject("select count(*) from log_acesso where paciente_id = ? and recurso = 'termo' and"
                + " acao = 'EXPORTACAO'", Integer.class, c.pacienteId());
    }
}
