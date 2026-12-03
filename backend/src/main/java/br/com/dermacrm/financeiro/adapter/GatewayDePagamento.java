package br.com.dermacrm.financeiro.adapter;

import br.com.dermacrm.financeiro.domain.FormaDePagamento;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Porta para o gateway de pagamento. O sistema só pede a cobrança e guarda o identificador externo;
 * a confirmação volta pelo webhook, nunca pela resposta destas chamadas.
 */
public interface GatewayDePagamento {

    record Pedido(String referencia, BigDecimal valor, FormaDePagamento forma, String descricao,
            LocalDate vencimento) {
    }

    record CobrancaCriada(String idExterno, String linkPagamento) {
    }

    CobrancaCriada criar(Pedido pedido);

    void cancelar(String idExterno);
}
