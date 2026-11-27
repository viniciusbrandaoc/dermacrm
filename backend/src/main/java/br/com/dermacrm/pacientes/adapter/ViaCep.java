package br.com.dermacrm.pacientes.adapter;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * ViaCEP real, com timeout curto: se o serviço não responder, o cadastro segue sem preenchimento
 * automático (o endereço é digitado). Resilience4j completo entra com as integrações da fase 5.
 */
@Component
@ConditionalOnProperty(name = "dermacrm.integracoes.viacep", havingValue = "real", matchIfMissing = true)
class ViaCep implements ConsultaCep {

    private static final Logger log = LoggerFactory.getLogger(ViaCep.class);
    private final RestClient cliente;

    ViaCep() {
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(3));
        this.cliente = RestClient.builder().baseUrl("https://viacep.com.br/ws").requestFactory(fabrica).build();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<Endereco> buscar(String cep) {
        try {
            Map<String, Object> r = cliente.get().uri("/{cep}/json/", cep).retrieve().body(Map.class);
            if (r == null || Boolean.TRUE.equals(r.get("erro")) || "true".equals(String.valueOf(r.get("erro")))) {
                return Optional.empty();
            }
            return Optional.of(new Endereco(cep, (String) r.get("logradouro"), (String) r.get("bairro"), (String) r
                    .get("localidade"), (String) r.get("uf")));
        } catch (RestClientException e) {
            log.warn("ViaCEP indisponível: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
    }
}
