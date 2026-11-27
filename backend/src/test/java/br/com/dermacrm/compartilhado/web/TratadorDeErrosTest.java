package br.com.dermacrm.compartilhado.web;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.compartilhado.seguranca.SegurancaConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = TratadorDeErrosTest.ControllerDeTeste.class)
@Import({TratadorDeErros.class, SegurancaConfig.class, FiltroCorrelacao.class,
        TratadorDeErrosTest.ControllerDeTeste.class})
@WithMockUser
class TratadorDeErrosTest {

    @RestController
    static class ControllerDeTeste {
        record Entrada(@NotBlank String nome) {
        }

        @GetMapping("/teste/{tipo}")
        String lanca(@PathVariable String tipo) {
            throw switch (tipo) {
                case "404" -> new Erros.NaoEncontrado("Sala");
                case "409" -> new Erros.Conflito("horario-ocupado", "Horário ocupado");
                case "422" -> new Erros.RegraViolada("saldo-zerado", "Pacote sem saldo");
                case "401" -> new Erros.NaoAutenticado("credencial-invalida", "Credencial inválida");
                case "423" -> new Erros.ContaBloqueada();
                case "429" -> new Erros.LimiteExcedido();
                case "403" -> new AccessDeniedException("negado");
                case "versao" -> new ObjectOptimisticLockingFailureException(Object.class, "id");
                default -> new IllegalStateException("detalhe interno que não pode vazar");
            };
        }

        @PostMapping("/teste/validacao")
        String valida(@Valid @RequestBody Entrada e) {
            return e.nome();
        }
    }

    @Autowired
    MockMvcTester mvc;

    @Test
    void errosDeNegocioViramProblemDetailsComCodigo() {
        String[][] casos = {
                {"404", "404", "nao-encontrado"},
                {"409", "409", "horario-ocupado"},
                {"422", "422", "saldo-zerado"},
                {"401", "401", "credencial-invalida"},
                {"423", "423", "conta-bloqueada"},
                {"429", "429", "limite-excedido"},
                {"403", "403", "acesso-negado"},
                {"versao", "409", "versao-desatualizada"}
        };
        for (String[] c : casos) {
            var r = mvc.get().uri("/teste/" + c[0]).exchange();
            assertThat(r).hasStatus(Integer.parseInt(c[1]));
            assertThat(r).bodyJson().extractingPath("$.codigo").isEqualTo(c[2]);
            assertThat(r).bodyJson().extractingPath("$.correlacaoId").isNotNull();
        }
    }

    @Test
    void erroInesperadoNaoVazaDetalheInterno() throws Exception {
        var r = mvc.get().uri("/teste/outro").exchange();
        assertThat(r).hasStatus(500);
        assertThat(r.getResponse().getContentAsString()).doesNotContain("detalhe interno");
    }

    @Test
    void validacaoListaOsCampos() {
        var r = mvc.post()
                .uri("/teste/validacao")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"\"}")
                .exchange();
        assertThat(r).hasStatus(400);
        assertThat(r).bodyJson().extractingPath("$.campos[0].campo").isEqualTo("nome");
    }

    @Test
    void jsonMalformadoDevolve400() {
        var r = mvc.post()
                .uri("/teste/validacao")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{nome")
                .exchange();
        assertThat(r).hasStatus(400);
        assertThat(r).bodyJson().extractingPath("$.correlacaoId").isNotNull();
    }
}
