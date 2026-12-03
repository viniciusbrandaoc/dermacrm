package br.com.dermacrm.compartilhado.resiliencia;

import org.springframework.mail.MailException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** O que conta como falha da integração (e não do pedido): rede, timeout, 5xx e SMTP. */
public final class FalhasDeInfra {

    private FalhasDeInfra() {
    }

    public static boolean http(Throwable e) {
        return e instanceof ResourceAccessException || e instanceof HttpServerErrorException;
    }

    public static boolean email(Throwable e) {
        return e instanceof MailException;
    }
}
