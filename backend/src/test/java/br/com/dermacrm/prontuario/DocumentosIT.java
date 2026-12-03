package br.com.dermacrm.prontuario;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Receita, atestado e laudo: log_acesso na emissão e no download, PDF real e recusa de arquivo inválido. */
@TesteDeIntegracao
class DocumentosIT {

    static final String RECEITA = "{\"itens\":[{\"medicamento\":\"Protetor solar FPS 50\",\"posologia\":\"Aplicar de manhã\","
            + "\"quantidade\":\"1 frasco\",\"uso\":\"TOPICO\"}]}";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    JdbcTemplate jdbc;

    ClinicaDeTeste c;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
    }

    @Test
    void baixarReceitaGeraPdfEGravaLogAcesso() throws Exception {
        String id = criar("/receitas", RECEITA);
        assertThat(acessos("receita", "CRIACAO")).isEqualTo(1);

        var r = mvc.get().uri("/api/v1/receitas/" + id + "/pdf").header("Authorization", bearer()).exchange();
        assertThat(r).hasStatusOk().hasContentType(MediaType.APPLICATION_PDF);
        assertThat(new String(r.getResponse().getContentAsByteArray(), 0, 4, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF");
        assertThat(acessos("receita", "EXPORTACAO")).isEqualTo(1);
    }

    @Test
    void baixarAtestadoGravaLogAcessoESoMostraCidAutorizado() throws Exception {
        String id = criar("/atestados", "{\"diasAfastamento\":2,\"data\":\"2031-01-06\"}");
        var r = mvc.get().uri("/api/v1/atestados/" + id + "/pdf").header("Authorization", bearer()).exchange();
        assertThat(r).hasStatusOk();
        assertThat(acessos("atestado", "EXPORTACAO")).isEqualTo(1);

        // CID sem autorização do paciente é recusado (422) e nada é gravado.
        assertThat(mvc.post().uri("/api/v1/pacientes/" + c.pacienteId() + "/atestados").header("Authorization",
                bearer()).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"diasAfastamento\":1,\"data\":\"2031-01-06\",\"cid\":\"L70.0\",\"cidAutorizado\":false}"))
                .hasStatus(422);
        assertThat(jdbc.queryForObject("select count(*) from atestado where clinica_id = ?", Integer.class, c.id()))
                .isEqualTo(1);
    }

    @Test
    void laudoGuardaPdfLePorUrlEGravaLogAcesso() throws Exception {
        var enviado = enviarLaudo("%PDF-1.4\nlaudo fictício\n%%EOF".getBytes(StandardCharsets.US_ASCII));
        assertThat(enviado).hasStatus(201);
        String id = JsonPath.read(enviado.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
        assertThat(acessos("laudo", "CRIACAO")).isEqualTo(1);

        var url = mvc.get().uri("/api/v1/laudos/" + id + "/url").header("Authorization", bearer()).exchange();
        assertThat(url).hasStatusOk().bodyJson().extractingPath("$.url").asString().contains("X-Amz-Expires=300")
                .contains("response-content-disposition=attachment");
        assertThat(acessos("laudo", "LEITURA")).isEqualTo(1);
    }

    @Test
    void laudoQueNaoEPdfDevolve422() throws Exception {
        assertThat(enviarLaudo("<html>não sou PDF</html>".getBytes(StandardCharsets.UTF_8))).hasStatus(422);
        assertThat(enviarLaudo("%PDF<html>".getBytes(StandardCharsets.UTF_8))).hasStatus(422);
        assertThat(enviarLaudo(new byte[0])).hasStatus(422);
        assertThat(jdbc.queryForObject("select count(*) from laudo where clinica_id = ?", Integer.class, c.id()))
                .isZero();
    }

    @Test
    void documentoEmitidoNaoEApagadoNemAlterado() throws Exception {
        String id = criar("/receitas", RECEITA);
        assertThatThrownBy(() -> jdbc.update("delete from receita where id = ?::uuid", id)).hasMessageContaining(
                "não é apagado");
        assertThatThrownBy(() -> jdbc.update("update receita set observacao = 'x' where id = ?::uuid", id))
                .hasMessageContaining("não é apagado");
        assertThatThrownBy(() -> jdbc.execute("truncate atestado")).hasMessageContaining("não é apagado");
    }

    private String criar(String recurso, String corpo) throws Exception {
        var r = mvc.post().uri("/api/v1/pacientes/" + c.pacienteId() + recurso).header("Authorization", bearer())
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
        assertThat(r).hasStatus(201);
        return JsonPath.read(r.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult enviarLaudo(byte[] conteudo) {
        return mvc.post().uri("/api/v1/pacientes/" + c.pacienteId() + "/laudos").multipart().file(
                new MockMultipartFile("arquivo", "laudo.pdf", "application/pdf", conteudo))
                .file(new MockMultipartFile("titulo", null, "text/plain",
                        "Anatomopatológico".getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", bearer()).exchange();
    }

    private String bearer() {
        return "Bearer " + c.token(DERMATOLOGISTA);
    }

    private int acessos(String recurso, String acao) {
        return jdbc.queryForObject("select count(*) from log_acesso where paciente_id = ? and recurso = ? and"
                + " acao = ?", Integer.class, c.pacienteId(), recurso, acao);
    }
}
