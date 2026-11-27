package br.com.dermacrm.pacientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.pacientes.domain.Cpf;
import org.junit.jupiter.api.Test;

class CpfTest {

    @Test
    void validaPelosDigitosVerificadores() {
        assertThat(Cpf.valido("529.982.247-25")).isTrue();
        assertThat(Cpf.valido("52998224725")).isTrue();
        assertThat(Cpf.valido("529.982.247-24")).isFalse();
        assertThat(Cpf.valido("111.111.111-11")).isFalse();
        assertThat(Cpf.valido("123")).isFalse();
        assertThat(Cpf.valido(null)).isFalse();
    }

    @Test
    void formataENaoAceitaInvalido() {
        assertThat(Cpf.de("52998224725").formatado()).isEqualTo("529.982.247-25");
        assertThatThrownBy(() -> Cpf.de("00000000000")).isInstanceOf(IllegalArgumentException.class);
    }
}
