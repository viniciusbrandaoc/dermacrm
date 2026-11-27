package br.com.dermacrm.compartilhado.log;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MascaraTest {

    @Test
    void cpfMostraSoTresDigitos() {
        assertThat(Mascara.cpf("123.456.789-09")).isEqualTo("***.***.789-**");
        assertThat(Mascara.cpf("12345678909")).isEqualTo("***.***.789-**");
        assertThat(Mascara.cpf("123")).isEqualTo("***");
        assertThat(Mascara.cpf(null)).isNull();
    }

    @Test
    void telefoneMostraSoQuatroFinais() {
        assertThat(Mascara.telefone("(61) 99999-1234")).isEqualTo("(**) *****-1234");
        assertThat(Mascara.telefone("12")).isEqualTo("***");
        assertThat(Mascara.telefone(null)).isNull();
    }

    @Test
    void emailMostraSoPrimeiraLetraEDominio() {
        assertThat(Mascara.email("maria.silva@exemplo.com")).isEqualTo("m***@exemplo.com");
        assertThat(Mascara.email("semarroba")).isEqualTo("***");
        assertThat(Mascara.email(null)).isNull();
    }
}
