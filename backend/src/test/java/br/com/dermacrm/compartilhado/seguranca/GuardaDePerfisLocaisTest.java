package br.com.dermacrm.compartilhado.seguranca;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class GuardaDePerfisLocaisTest {

    @Test
    void perfisLocaisSobemSoForaDeHomologacaoEProducao() {
        assertThatCode(() -> GuardaDePerfisLocais.verificar("")).doesNotThrowAnyException();
        assertThatCode(() -> GuardaDePerfisLocais.verificar("demo")).doesNotThrowAnyException();
        assertThatThrownBy(() -> GuardaDePerfisLocais.verificar("producao")).hasMessageContaining("proibidos");
        assertThatThrownBy(() -> GuardaDePerfisLocais.verificar("Homologacao")).hasMessageContaining("proibidos");
    }
}
