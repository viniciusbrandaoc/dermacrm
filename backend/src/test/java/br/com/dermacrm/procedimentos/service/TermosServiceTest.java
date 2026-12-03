package br.com.dermacrm.procedimentos.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TermosServiceTest {

    @Test
    void aceitaIpv4EIpv6Literais() {
        assertThat(TermosService.ipSeguro("203.0.113.7")).isEqualTo("203.0.113.7");
        assertThat(TermosService.ipSeguro("2001:db8::1")).isEqualTo("2001:db8::1");
    }

    @Test
    void valorEstranhoNuncaQuebraEViraTextoTruncado() {
        assertThat(TermosService.ipSeguro("999.1.1.1")).isEqualTo("999.1.1.1");
        assertThat(TermosService.ipSeguro("a".repeat(200))).hasSize(45);
        assertThat(TermosService.ipSeguro("<script>".repeat(10))).hasSize(45);
        assertThat(TermosService.ipSeguro(null)).isEqualTo("desconhecido");
        assertThat(TermosService.ipSeguro("  ")).isEqualTo("desconhecido");
    }
}
