package br.com.dermacrm.financeiro.adapter;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Gateway de mentira (padrão): gera identificador e link fictícios e não fala com ninguém. */
@Component
@ConditionalOnProperty(name = "dermacrm.financeiro.gateway", havingValue = "falso", matchIfMissing = true)
class GatewayFalso implements GatewayDePagamento {

    @Override
    public CobrancaCriada criar(Pedido pedido) {
        String id = "pay_falso_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        return new CobrancaCriada(id, "https://pagamento.exemplo.invalid/falso/" + id);
    }

    @Override
    public void cancelar(String idExterno) {
        // Nada a cancelar fora do banco.
    }
}
