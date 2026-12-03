package br.com.dermacrm.financeiro.adapter;

import br.com.dermacrm.compartilhado.web.Erros;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Esqueleto do Asaas real, ligado só com {@code dermacrm.financeiro.gateway=asaas}. Falta o que o
 * Asaas exige e a demo não tem: cadastro do cliente no gateway (aqui vale um cliente padrão da
 * configuração) e a política de repetição com Resilience4j. A chave vem só de propriedade.
 */
@Component
@ConditionalOnProperty(name = "dermacrm.financeiro.gateway", havingValue = "asaas")
class GatewayAsaas implements GatewayDePagamento {

    private final RestClient http;
    private final String clientePadrao;

    GatewayAsaas(@Value("${dermacrm.financeiro.asaas.url:https://sandbox.asaas.com/api}") String url,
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
    }

    @Override
    @SuppressWarnings("unchecked")
    public CobrancaCriada criar(Pedido p) {
        String tipo = switch (p.forma()) {
            case PIX -> "PIX";
            case BOLETO -> "BOLETO";
            case CARTAO -> "CREDIT_CARD";
        };
        try {
            Map<String, Object> r = http.post().uri("/v3/payments").body(Map.of("customer", clientePadrao,
                    "billingType", tipo, "value", p.valor(), "dueDate", p.vencimento().toString(), "description", p
                            .descricao(),
                    "externalReference", p.referencia()))
                    .retrieve().body(Map.class);
            return new CobrancaCriada(String.valueOf(r.get("id")), String.valueOf(r.get("invoiceUrl")));
        } catch (RestClientException e) {
            throw new Erros.RegraViolada("gateway-indisponivel",
                    "O gateway de pagamento não respondeu. Tente de novo.");
        }
    }

    @Override
    public void cancelar(String idExterno) {
        try {
            http.delete().uri("/v3/payments/{id}", idExterno).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new Erros.RegraViolada("gateway-indisponivel",
                    "O gateway de pagamento não respondeu. Tente de novo.");
        }
    }
}
