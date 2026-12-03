package br.com.dermacrm.compartilhado.resiliencia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.compartilhado.web.Erros;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

class PoliticaDeResilienciaTest {

    private final PoliticaDeResiliencia politica = ServidorHttpFalso.fabricaRapida("email").criar("email",
            FalhasDeInfra::email, "email-indisponivel", "fora do ar");

    @Test
    void tentaTresVezesEDevolve503() {
        var tentativas = new AtomicInteger();

        assertThatThrownBy(() -> politica.executar(() -> {
            tentativas.incrementAndGet();
            throw new MailSendException("smtp fora");
        })).isInstanceOf(Erros.ServicoIndisponivel.class);

        assertThat(tentativas).hasValue(3);
    }

    @Test
    void abreOCircuitoDepoisDeFalhasSeguidasENaoChamaMais() {
        var tentativas = new AtomicInteger();
        Runnable falha = () -> {
            tentativas.incrementAndGet();
            throw new MailSendException("smtp fora");
        };
        assertThatThrownBy(() -> politica.executar(falha)).isInstanceOf(Erros.ServicoIndisponivel.class);
        assertThatThrownBy(() -> politica.executar(falha)).isInstanceOf(Erros.ServicoIndisponivel.class);
        int antes = tentativas.get();

        assertThatThrownBy(() -> politica.executar(falha)).isInstanceOf(Erros.ServicoIndisponivel.class);

        assertThat(tentativas).hasValue(antes);
        assertThat(politica.circuito().getState().name()).isEqualTo("OPEN");
    }

    @Test
    void erroQueNaoEDeInfraraPassaSemRepetir() {
        var tentativas = new AtomicInteger();

        assertThatThrownBy(() -> politica.executar(() -> {
            tentativas.incrementAndGet();
            throw new IllegalArgumentException("pedido inválido");
        })).isInstanceOf(IllegalArgumentException.class);

        assertThat(tentativas).hasValue(1);
    }

    @Test
    void devolveOResultadoQuandoDaCerto() {
        assertThat(politica.executar(() -> "ok")).isEqualTo("ok");
    }
}
