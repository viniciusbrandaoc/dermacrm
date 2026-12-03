package br.com.dermacrm.pacientes.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.compartilhado.resiliencia.ServidorHttpFalso;
import br.com.dermacrm.compartilhado.web.Erros;
import org.junit.jupiter.api.Test;

class ViaCepTest {

    @Test
    void devolveEnderecoQuandoOServicoResponde() throws Exception {
        try (var servidor = new ServidorHttpFalso(200,
                "{\"logradouro\":\"Rua A\",\"bairro\":\"Centro\",\"localidade\":\"Recife\",\"uf\":\"PE\"}")) {
            var viaCep = new ViaCep(ServidorHttpFalso.fabricaRapida("viacep"), servidor.url());

            assertThat(viaCep.buscar("50000000")).get().extracting(ConsultaCep.Endereco::cidade).isEqualTo("Recife");
        }
    }

    @Test
    void tentaTresVezesEAbreOCircuitoQuandoOServicoFalha() throws Exception {
        try (var servidor = new ServidorHttpFalso(503, "{}")) {
            var viaCep = new ViaCep(ServidorHttpFalso.fabricaRapida("viacep"), servidor.url());

            assertThatThrownBy(() -> viaCep.buscar("50000000")).isInstanceOf(Erros.ServicoIndisponivel.class)
                    .hasMessage("CEP não encontrado agora, preencha à mão.");
            assertThat(servidor.chamadas()).isEqualTo(3);

            assertThatThrownBy(() -> viaCep.buscar("50000000")).isInstanceOf(Erros.ServicoIndisponivel.class);
            int comCircuitoAberto = servidor.chamadas();
            assertThatThrownBy(() -> viaCep.buscar("50000000")).isInstanceOf(Erros.ServicoIndisponivel.class);
            assertThat(servidor.chamadas()).isEqualTo(comCircuitoAberto);
        }
    }

    @Test
    void cepDesconhecidoNaoContaComoFalhaNemRepete() throws Exception {
        try (var servidor = new ServidorHttpFalso(404, "{}")) {
            var viaCep = new ViaCep(ServidorHttpFalso.fabricaRapida("viacep"), servidor.url());

            assertThat(viaCep.buscar("00000000")).isEmpty();
            assertThat(servidor.chamadas()).isEqualTo(1);
        }
    }
}
