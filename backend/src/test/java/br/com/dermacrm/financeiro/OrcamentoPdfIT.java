package br.com.dermacrm.financeiro;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.ENFERMAGEM;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.RECEPCAO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.TesteDeIntegracao;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** PDF do orçamento: tipo certo para quem lê orçamento e 403 para quem não lê. */
@TesteDeIntegracao
@Import(FinanceiroDeTeste.class)
class OrcamentoPdfIT {

    @Autowired
    MockMvcTester mvc;
    @Autowired
    Cenario cenario;
    @Autowired
    FinanceiroDeTeste financeiro;

    @Test
    void baixarGeraPdf() {
        var c = cenario.novaClinica();
        var ids = financeiro.criar(c);
        var r = mvc.get().uri("/api/v1/orcamentos/" + ids.orcamentoId() + "/pdf").header("Authorization", "Bearer "
                + c.token(RECEPCAO)).exchange();
        assertThat(r).hasStatusOk().hasContentType(MediaType.APPLICATION_PDF);
        assertThat(new String(r.getResponse().getContentAsByteArray(), 0, 4, StandardCharsets.US_ASCII)).isEqualTo(
                "%PDF");
    }

    @Test
    void enfermagemNaoBaixa() {
        var c = cenario.novaClinica();
        var ids = financeiro.criar(c);
        var r = mvc.get().uri("/api/v1/orcamentos/" + ids.orcamentoId() + "/pdf").header("Authorization", "Bearer "
                + c.token(ENFERMAGEM)).exchange();
        assertThat(r).hasStatus(403);
    }
}
