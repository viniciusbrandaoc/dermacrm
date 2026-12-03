package br.com.dermacrm.compartilhado.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CifradorTest {

    private static final String CHAVE = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8=";
    private final Cifrador cifrador = new Cifrador(props(CHAVE, CHAVE));

    static PropriedadesDeSeguranca props(String cifra, String hash) {
        return new PropriedadesDeSeguranca(null, null, true, cifra, hash, true, true, null, null, null, null);
    }

    @Test
    void cifraEDecifraComIvAleatorio() {
        String a = cifrador.cifrar("123.456.789-09");
        String b = cifrador.cifrar("123.456.789-09");
        assertThat(a).isNotEqualTo(b).doesNotContain("123");
        assertThat(cifrador.decifrar(a)).isEqualTo("123.456.789-09");
        assertThat(cifrador.cifrar(null)).isNull();
        assertThat(cifrador.decifrar(null)).isNull();
    }

    @Test
    void hashDeBuscaEhDeterministico() {
        assertThat(cifrador.hashDeBusca("12345678909")).isEqualTo(cifrador.hashDeBusca("12345678909")).hasSize(64);
    }

    @Test
    void textoAdulteradoNaoDecifra() {
        String c = cifrador.cifrar("segredo");
        String adulterado = c.substring(0, c.length() - 4) + "AAAA";
        assertThatThrownBy(() -> cifrador.decifrar(adulterado)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void exigeChaveDe32Bytes() {
        assertThatThrownBy(() -> new Cifrador(props(null, CHAVE))).hasMessageContaining("chave-cifra");
        assertThatThrownBy(() -> new Cifrador(props("AAEC", CHAVE))).hasMessageContaining("32 bytes");
    }
}
