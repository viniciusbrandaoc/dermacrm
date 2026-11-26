package br.com.dermacrm;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.compartilhado.web.FiltroCorrelacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class AplicacaoIT {

    @Autowired
    MockMvcTester mvc;

    @Test
    void saudeProntaComBancoRedisERabbit() {
        assertThat(mvc.get().uri("/actuator/health/readiness"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("UP");
    }

    @Test
    void endpointPublicoDevolveCorrelacao() {
        var r = mvc.get().uri("/api/v1/sistema/info").exchange();
        assertThat(r).hasStatusOk().bodyJson().extractingPath("$.nome").isEqualTo("DermaCRM");
        assertThat(r.getResponse().getHeader(FiltroCorrelacao.CABECALHO)).isNotBlank();
    }

    @Test
    void correlacaoDoClienteComFormatoSeguroEhMantida() {
        var r = mvc.get()
                .uri("/api/v1/sistema/info")
                .header(FiltroCorrelacao.CABECALHO, "teste-correlacao-123")
                .exchange();
        assertThat(r.getResponse().getHeader(FiltroCorrelacao.CABECALHO)).isEqualTo("teste-correlacao-123");
    }

    @Test
    void correlacaoMaliciosaEhDescartada() {
        var r = mvc.get()
                .uri("/api/v1/sistema/info")
                .header(FiltroCorrelacao.CABECALHO, "x\nINFO falso")
                .exchange();
        assertThat(r.getResponse().getHeader(FiltroCorrelacao.CABECALHO)).doesNotContain("\n");
    }

    @Test
    void rotaProtegidaSemTokenDevolve401() {
        assertThat(mvc.get().uri("/api/v1/qualquer-coisa")).hasStatus(401);
    }

    /**
     * Exporta o contrato para docs/api/openapi.json. O frontend gera o cliente a partir dele e o CI
     * falha se o arquivo versionado estiver diferente do que a API publica.
     */
    @Test
    void contratoOpenApiDisponivelEExportado() throws Exception {
        var r = mvc.get().uri("/v3/api-docs").exchange();
        assertThat(r).hasStatusOk().bodyJson().extractingPath("$.openapi").asString().startsWith("3.");
        var mapper = tools.jackson.databind.json.JsonMapper.builder()
                .enable(tools.jackson.databind.SerializationFeature.INDENT_OUTPUT)
                .enable(tools.jackson.databind.SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .build();
        Object arvore = mapper.readValue(r.getResponse().getContentAsString(), Object.class);
        var destino = java.nio.file.Path.of("..", "docs", "api", "openapi.json");
        java.nio.file.Files.createDirectories(destino.getParent());
        java.nio.file.Files.writeString(destino, mapper.writeValueAsString(arvore) + "\n");
    }
}
