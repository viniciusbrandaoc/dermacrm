package br.com.dermacrm.compartilhado.resiliencia;

import br.com.dermacrm.compartilhado.web.Erros;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Retentativa por fora do circuit breaker: com o circuito aberto a chamada nem tenta. Falha de
 * infraestrutura (tentativas esgotadas ou circuito aberto) vira 503; o resto passa como veio.
 */
public final class PoliticaDeResiliencia {

    private final CircuitBreaker circuito;
    private final Retry retentativa;
    private final Predicate<Throwable> falhaDeInfra;
    private final String codigo;
    private final String mensagem;

    PoliticaDeResiliencia(CircuitBreaker circuito, Retry retentativa, Predicate<Throwable> falhaDeInfra,
            String codigo, String mensagem) {
        this.circuito = circuito;
        this.retentativa = retentativa;
        this.falhaDeInfra = falhaDeInfra;
        this.codigo = codigo;
        this.mensagem = mensagem;
    }

    public <T> T executar(Supplier<T> chamada) {
        Supplier<T> comCircuito = CircuitBreaker.decorateSupplier(circuito, chamada);
        try {
            return Retry.decorateSupplier(retentativa, comCircuito).get();
        } catch (CallNotPermittedException e) {
            throw new Erros.ServicoIndisponivel(codigo, mensagem);
        } catch (RuntimeException e) {
            if (falhaDeInfra.test(e)) {
                throw new Erros.ServicoIndisponivel(codigo, mensagem);
            }
            throw e;
        }
    }

    public void executar(Runnable chamada) {
        executar(() -> {
            chamada.run();
            return null;
        });
    }

    CircuitBreaker circuito() {
        return circuito;
    }
}
