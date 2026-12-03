package br.com.dermacrm.financeiro.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.compartilhado.resiliencia.ServidorHttpFalso;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.domain.FormaDePagamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class GatewayAsaasTest {

    private static final GatewayDePagamento.Pedido PEDIDO = new GatewayDePagamento.Pedido("ref-1", BigDecimal.TEN,
            FormaDePagamento.PIX, "Consulta", LocalDate.now().plusDays(3));

    private static GatewayAsaas gateway(ServidorHttpFalso servidor) {
        return new GatewayAsaas(ServidorHttpFalso.fabricaRapida("gateway-pagamento"), servidor.url(), "chave-teste",
                "cus_1");
    }

    @Test
    void criaCobrancaQuandoOGatewayResponde() throws Exception {
        try (var servidor = new ServidorHttpFalso(200, "{\"id\":\"pay_1\",\"invoiceUrl\":\"https://x/pay_1\"}")) {
            var criada = gateway(servidor).criar(PEDIDO);

            assertThat(criada.idExterno()).isEqualTo("pay_1");
        }
    }

    @Test
    void tentaTresVezesEDevolve503SemCriarCobranca() throws Exception {
        try (var servidor = new ServidorHttpFalso(500, "{}")) {
            var gateway = gateway(servidor);

            assertThatThrownBy(() -> gateway.criar(PEDIDO)).isInstanceOfSatisfying(Erros.ServicoIndisponivel.class,
                    e -> assertThat(e.status().value()).isEqualTo(503));
            assertThat(servidor.chamadas()).isEqualTo(3);

            assertThatThrownBy(() -> gateway.criar(PEDIDO)).isInstanceOf(Erros.ServicoIndisponivel.class);
            int comCircuitoAberto = servidor.chamadas();
            assertThatThrownBy(() -> gateway.criar(PEDIDO)).isInstanceOf(Erros.ServicoIndisponivel.class);
            assertThat(servidor.chamadas()).isEqualTo(comCircuitoAberto);
        }
    }
}
