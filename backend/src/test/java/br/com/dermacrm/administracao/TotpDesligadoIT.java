package br.com.dermacrm.administracao;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.ADMINISTRADOR;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Com {@code dermacrm.seguranca.totp-obrigatorio=false} (só o perfil demo) o login de médico e
 * administrador termina em um passo. O caso padrão (TOTP exigido) é o de {@link AutenticacaoIT}.
 */
@TesteDeIntegracao
@TestPropertySource(properties = "dermacrm.seguranca.totp-obrigatorio=false")
class TotpDesligadoIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Test
    void medicoEAdministradorEntramEmUmPassoSoQuandoOTotpEstaDesligado() {
        ClinicaDeTeste c = cenario.novaClinica();
        for (var perfil : new br.com.dermacrm.compartilhado.seguranca.Perfil[] {DERMATOLOGISTA, ADMINISTRADOR}) {
            var r = mvc.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(c.usuario(perfil).email(), Cenario.SENHA))
                    .exchange();
            assertThat(r).hasStatusOk().bodyJson().extractingPath("$.etapa").isEqualTo("CONCLUIDO");
            assertThat(r).bodyJson().extractingPath("$.tokenAcesso").isNotNull();
        }
    }

    @Test
    void senhaErradaContinuaNegadaSemTotp() {
        ClinicaDeTeste c = cenario.novaClinica();
        var r = mvc.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"senha\":\"SenhaErrada999\"}".formatted(c.usuario(ADMINISTRADOR).email()))
                .exchange();
        assertThat(r).hasStatus(401);
    }
}
