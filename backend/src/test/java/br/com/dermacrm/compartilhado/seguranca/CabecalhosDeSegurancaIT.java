package br.com.dermacrm.compartilhado.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.TesteDeIntegracao;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Cabeçalhos de segurança da API e CORS por propriedade (nunca curinga). */
@TesteDeIntegracao
class CabecalhosDeSegurancaIT {

    @Autowired
    MockMvcTester mvc;

    @Test
    void respostaTrazOsCabecalhosDeSeguranca() {
        var r = mvc.get().uri("/api/v1/sistema/info").exchange().getResponse();
        assertThat(r.getHeader("Strict-Transport-Security")).contains("max-age=31536000", "includeSubDomains");
        assertThat(r.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(r.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(r.getHeader("Content-Security-Policy")).isEqualTo("frame-ancestors 'none'");
        assertThat(r.getHeader("X-Frame-Options")).isEqualTo("DENY");
    }

    @Test
    void respostaNegadaTambemTrazOsCabecalhos() {
        var r = mvc.get().uri("/api/v1/pacientes").exchange().getResponse();
        assertThat(r.getStatus()).isEqualTo(401);
        assertThat(r.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
    }

    @Test
    void origemForaDaListaNaoRecebeCors() {
        var r = mvc.get()
                .uri("/api/v1/sistema/info")
                .header("Origin", "https://site-malicioso.example")
                .exchange()
                .getResponse();
        assertThat(r.getHeader("Access-Control-Allow-Origin")).isNull();
    }

    @Test
    void curingaEmCorsOrigensEhRecusado() {
        assertThatThrownBy(() -> new PropriedadesDeSeguranca(null, null, false, null, null, true, true, null,
                List.of("*"), null, null)).isInstanceOf(IllegalStateException.class);
    }
}
