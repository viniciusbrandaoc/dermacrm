package br.com.dermacrm.compartilhado.web;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@TesteDeIntegracao
@WithMockUser
class TratadorDeErrosTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void errosDeNegocioViramProblemDetailsComCodigo() {
        String[][] casos = {{"404", "404", "nao-encontrado"}, {"409", "409", "horario-ocupado"},
                {"422", "422", "saldo-zerado"}, {"401", "401", "credencial-invalida"}, {"423", "423",
                        "conta-bloqueada"},
                {"429", "429", "limite-excedido"}, {"403", "403", "acesso-negado"},
                {"versao", "409", "versao-desatualizada"}, {"integridade", "409", "conflito-de-dados"}};
        for (String[] c : casos) {
            var r = mvc.get().uri("/teste/erros/" + c[0]).exchange();
            assertThat(r).hasStatus(Integer.parseInt(c[1]));
            assertThat(r).bodyJson().extractingPath("$.codigo").isEqualTo(c[2]);
            assertThat(r).bodyJson().extractingPath("$.correlacaoId").isNotNull();
        }
    }

    @Test
    void erroInesperadoNaoVazaDetalheInterno() throws Exception {
        var r = mvc.get().uri("/teste/erros/outro").exchange();
        assertThat(r).hasStatus(500);
        assertThat(r.getResponse().getContentAsString()).doesNotContain("detalhe interno");
    }

    @Test
    void validacaoListaOsCampos() {
        var r = mvc.post().uri("/teste/erros/validacao").contentType(MediaType.APPLICATION_JSON).content(
                "{\"nome\":\"\"}").exchange();
        assertThat(r).hasStatus(400);
        assertThat(r).bodyJson().extractingPath("$.campos[0].campo").isEqualTo("nome");
    }

    @Test
    void jsonMalformadoDevolve400() {
        var r = mvc.post().uri("/teste/erros/validacao").contentType(MediaType.APPLICATION_JSON).content("{nome")
                .exchange();
        assertThat(r).hasStatus(400);
        assertThat(r).bodyJson().extractingPath("$.correlacaoId").isNotNull();
    }
}
