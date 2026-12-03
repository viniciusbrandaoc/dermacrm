package br.com.dermacrm.pacientes.adapter;

import br.com.dermacrm.compartilhado.resiliencia.FabricaDePoliticas;
import br.com.dermacrm.compartilhado.resiliencia.FalhasDeInfra;
import br.com.dermacrm.compartilhado.resiliencia.PoliticaDeResiliencia;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * ViaCEP real: timeout curto por tentativa, 3 tentativas com espera crescente e circuit breaker. Fora
 * do ar vira 503 e o cadastro segue com o endereço digitado à mão.
 */
@Component
@ConditionalOnProperty(name = "dermacrm.integracoes.viacep", havingValue = "real", matchIfMissing = true)
class ViaCep implements ConsultaCep {

    private final RestClient cliente;
    private final PoliticaDeResiliencia resiliencia;

    @org.springframework.beans.factory.annotation.Autowired
    ViaCep(FabricaDePoliticas politicas) {
        this(politicas, "https://viacep.com.br/ws");
    }

    ViaCep(FabricaDePoliticas politicas, String url) {
        this.resiliencia = politicas.criar("viacep", FalhasDeInfra::http, "cep-indisponivel",
                "CEP não encontrado agora, preencha à mão.");
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(3));
        this.cliente = RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<Endereco> buscar(String cep) {
        try {
            Map<String, Object> r = resiliencia.executar(() -> cliente.get().uri("/{cep}/json/", cep).retrieve()
                    .body(Map.class));
            if (r == null || Boolean.TRUE.equals(r.get("erro")) || "true".equals(String.valueOf(r.get("erro")))) {
                return Optional.empty();
            }
            return Optional.of(new Endereco(cep, (String) r.get("logradouro"), (String) r.get("bairro"), (String) r
                    .get("localidade"), (String) r.get("uf")));
        } catch (RestClientException e) {
            // 4xx: CEP malformado ou desconhecido, não é indisponibilidade
            return Optional.empty();
        }
    }
}
