package br.com.dermacrm.compartilhado.resiliencia;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.util.function.Predicate;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/** Cria uma política por integração a partir de {@code dermacrm.resiliencia.integracoes.<nome>}. */
@Component
@EnableConfigurationProperties(PropriedadesDeResiliencia.class)
public class FabricaDePoliticas {

    private final PropriedadesDeResiliencia propriedades;

    public FabricaDePoliticas(PropriedadesDeResiliencia propriedades) {
        this.propriedades = propriedades;
    }

    /**
     * @param falhaDeInfra o que conta como falha da integração (timeout, conexão, 5xx). Erro do
     *        pedido (4xx) não conta nem é repetido.
     */
    public PoliticaDeResiliencia criar(String nome, Predicate<Throwable> falhaDeInfra, String codigo,
            String mensagem) {
        var p = propriedades.de(nome);
        var circuito = CircuitBreaker.of(nome, CircuitBreakerConfig.custom().slidingWindowSize(p.janela())
                .minimumNumberOfCalls(p.minimoDeChamadas()).failureRateThreshold(p.taxaDeFalha())
                .waitDurationInOpenState(p.abertoPor()).recordException(falhaDeInfra).build());
        var retentativa = Retry.of(nome, RetryConfig.custom().maxAttempts(p.tentativas())
                .intervalFunction(IntervalFunction.ofExponentialBackoff(p.espera(), p.multiplicador()))
                .retryOnException(falhaDeInfra).build());
        return new PoliticaDeResiliencia(circuito, retentativa, falhaDeInfra, codigo, mensagem);
    }
}
