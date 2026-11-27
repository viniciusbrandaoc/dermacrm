package br.com.dermacrm.administracao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.administracao.domain.Totp;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Vetores de teste oficiais da RFC 6238 (SHA1), nos 6 últimos dígitos. */
class TotpTest {

    private static final byte[] CHAVE_RFC = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

    @Test
    void confereComOsVetoresDaRfc6238() {
        assertThat(Totp.gerar(CHAVE_RFC, 59 / 30)).isEqualTo("287082");
        assertThat(Totp.gerar(CHAVE_RFC, 1111111109L / 30)).isEqualTo("081804");
        assertThat(Totp.gerar(CHAVE_RFC, 1234567890L / 30)).isEqualTo("005924");
        assertThat(Totp.gerar(CHAVE_RFC, 2000000000L / 30)).isEqualTo("279037");
    }

    @Test
    void verificaComToleranciaDeUmPassoERecusaOResto() {
        String segredo = Totp.novoSegredo();
        Instant agora = Instant.parse("2026-11-26T12:00:00Z");
        String codigo = Totp.gerarAgora(segredo, agora);
        assertThat(Totp.verificar(segredo, codigo, agora)).isPresent();
        assertThat(Totp.verificar(segredo, codigo, agora.plusSeconds(30))).isPresent();
        assertThat(Totp.verificar(segredo, codigo, agora.plusSeconds(90))).isEmpty();
        assertThat(Totp.verificar(segredo, "12345", agora)).isEmpty();
        assertThat(Totp.verificar(segredo, null, agora)).isEmpty();
    }

    @Test
    void uriParaOAppAutenticador() {
        assertThat(Totp.uri("DermaCRM", "ana@demo.local", "ABC")).startsWith("otpauth://totp/DermaCRM:ana%40demo.local")
                .contains("secret=ABC").contains("issuer=DermaCRM");
    }
}
