package br.com.dermacrm.financeiro.adapter;

import br.com.dermacrm.compartilhado.resiliencia.FabricaDePoliticas;
import br.com.dermacrm.compartilhado.resiliencia.FalhasDeInfra;
import br.com.dermacrm.compartilhado.resiliencia.PoliticaDeResiliencia;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Esqueleto do Asaas real, ligado só com {@code dermacrm.financeiro.gateway=asaas}. Falta o que o
 * Asaas exige e a demo não tem: cadastro do cliente no gateway (aqui vale um cliente padrão da
 * configuração). Timeout, 3 tentativas com espera crescente e circuit breaker; indisponível vira 503
 * sem criar cobrança. A chave vem só de propriedade.
 */
@Component
@ConditionalOnProperty(name = "dermacrm.financeiro.gateway", havingValue = "asaas")
class GatewayAsaas implements GatewayDePagamento {

    private final RestClient http;
    private final String clientePadrao;
    private final PoliticaDeResiliencia resiliencia;

    GatewayAsaas(FabricaDePoliticas politicas,
            @Value("${dermacrm.financeiro.asaas.url:https://sandbox.asaas.com/api}") String url,
            @Value("${dermacrm.financeiro.asaas.chave:}") String chave,
            @Value("${dermacrm.financeiro.asaas.cliente-padrao:}") String clientePadrao) {
        if (chave.isBlank()) {
            throw new IllegalStateException("Gateway asaas ligado sem dermacrm.financeiro.asaas.chave");
        }
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(3));
        fabrica.setReadTimeout(Duration.ofSeconds(8));
        this.http = RestClient.builder().baseUrl(url).requestFactory(fabrica).defaultHeader("access_token", chave)
                .build();
        this.clientePadrao = clientePadrao;
        this.resiliencia = politicas.criar("gateway-pagamento", FalhasDeInfra::http, "gateway-indisponivel",
                "O gateway de pagamento não respondeu. Tente de novo.");
    }

    @Override
    @SuppressWarnings("unchecked")
    public CobrancaCriada criar(Pedido p) {
        String tipo = switch (p.forma()) {
            case PIX -> "PIX";
            case BOLETO -> "BOLETO";
            case CARTAO -> "CREDIT_CARD";
        };
        Map<String, Object> r = resiliencia.executar(() -> http.post().uri("/v3/payments").body(Map.of("customer",
                clientePadrao, "billingType", tipo, "value", p.valor(), "dueDate", p.vencimento().toString(),
                "description", p.descricao(), "externalReference", p.referencia())).retrieve().body(Map.class));
        return new CobrancaCriada(String.valueOf(r.get("id")), String.valueOf(r.get("invoiceUrl")));
    }

    @Override
    public void cancelar(String idExterno) {
        resiliencia.executar(() -> http.delete().uri("/v3/payments/{id}", idExterno).retrieve().toBodilessEntity());
    }
}
