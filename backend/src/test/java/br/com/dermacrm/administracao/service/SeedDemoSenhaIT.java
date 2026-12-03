package br.com.dermacrm.administracao.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** A senha do seed da demo vem de {@code dermacrm.demo-senha}; a pública do README não vale quando trocada. */
@TesteDeIntegracao
@ActiveProfiles({"test", "demo"})
@TestPropertySource(properties = {"dermacrm.demo-senha=Outra-Senha-Da-Demo-9",
        "dermacrm.seguranca.totp-obrigatorio=false"})
class SeedDemoSenhaIT {

    @Autowired
    MockMvcTester mvc;

    private MvcTestResult login(String senha) {
        return login("admin@demo.dermacrm.local", senha);
    }

    private MvcTestResult login(String email, String senha) {
        return mvc.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, senha)).exchange();
    }

    @Test
    void contaDeAvaliacaoTemOsCincoPerfisEOAdministradorContinuaRestrito() {
        var avaliador = login(SeedDemoAdministracao.AVALIADOR, "Outra-Senha-Da-Demo-9");
        assertThat(avaliador).hasStatusOk().bodyJson().extractingPath("$.usuario.perfis").asArray()
                .containsExactlyInAnyOrder("ADMINISTRADOR", "DERMATOLOGISTA", "ENFERMAGEM", "RECEPCAO", "FINANCEIRO");
        assertThat(login("Outra-Senha-Da-Demo-9")).hasStatusOk().bodyJson().extractingPath("$.usuario.perfis")
                .asArray().containsExactly("ADMINISTRADOR");
    }

    @Test
    void seedAceitaASenhaConfiguradaENegaAPadrao() {
        assertThat(login("Outra-Senha-Da-Demo-9")).hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo(
                "CONCLUIDO");
        assertThat(login(SeedDemoAdministracao.SENHA_PADRAO)).hasStatus(401);
    }

    @Test
    void prodRecusaASenhaPadrao() {
        var prod = new MockEnvironment();
        prod.setActiveProfiles("prod", "demo");
        assertThatThrownBy(() -> new SeedDemoAdministracao(null, null, null, null, null, null, null, null,
                SeedDemoAdministracao.SENHA_PADRAO, prod)).isInstanceOf(IllegalStateException.class);
    }
}
