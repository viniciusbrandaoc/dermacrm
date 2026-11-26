package br.com.dermacrm;

import br.com.dermacrm.compartilhado.email.EnviadorDeEmail;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Guarda os emails em memória nos testes (o SMTP real é o Mailpit na demo). */
@TestConfiguration(proxyBeanMethods = false)
public class EmailCapturado {

    public record Email(String para, String assunto, String texto) {
    }

    public static final List<Email> ENVIADOS = new CopyOnWriteArrayList<>();

    @Bean
    @Primary
    EnviadorDeEmail enviadorDeTeste() {
        return (para, assunto, texto) -> ENVIADOS.add(new Email(para, assunto, texto));
    }

    public static Email ultimoPara(String para) {
        return ENVIADOS.reversed().stream().filter(e -> e.para().equals(para)).findFirst().orElseThrow();
    }
}
