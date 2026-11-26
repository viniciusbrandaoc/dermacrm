package br.com.dermacrm.compartilhado.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EntidadeBaseTest {

    static class Exemplo extends EntidadeBase {
    }

    static class Outra extends EntidadeBase {
    }

    @Test
    void geraIdEPreencheDatas() {
        var e = new Exemplo();
        assertThat(e.getId()).isNotNull();
        e.aoCriar();
        assertThat(e.getCriadoEm()).isNotNull().isEqualTo(e.getAtualizadoEm());
        e.aoAtualizar();
        assertThat(e.getAtualizadoEm()).isAfterOrEqualTo(e.getCriadoEm());
        assertThat(e.getVersao()).isNull();
    }

    @Test
    void igualdadePorIdETipo() {
        var a = new Exemplo();
        assertThat(a).isEqualTo(a).isNotEqualTo(new Exemplo()).isNotEqualTo(new Outra());
        assertThat(a.hashCode()).isEqualTo(a.getId().hashCode());
    }
}
