package br.com.dermacrm.compartilhado.email;

import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.resiliencia.FabricaDePoliticas;
import br.com.dermacrm.compartilhado.resiliencia.FalhasDeInfra;
import br.com.dermacrm.compartilhado.resiliencia.PoliticaDeResiliencia;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Envio por SMTP. No local e na demo o servidor é o Mailpit (seção 9 do documento). */
@Component
class EnviadorDeEmailSmtp implements EnviadorDeEmail {

    private static final Logger log = LoggerFactory.getLogger(EnviadorDeEmailSmtp.class);
    private final JavaMailSender mail;
    private final String remetente;
    private final PoliticaDeResiliencia resiliencia;

    EnviadorDeEmailSmtp(JavaMailSender mail, FabricaDePoliticas politicas,
            @Value("${dermacrm.email.remetente:nao-responda@dermacrm.local}") String remetente) {
        this.mail = mail;
        this.remetente = remetente;
        this.resiliencia = politicas.criar("email", FalhasDeInfra::email, "email-indisponivel",
                "O envio de email não respondeu. Tente de novo.");
    }

    @Override
    public void enviar(String para, String assunto, String texto) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(remetente);
        msg.setTo(para);
        msg.setSubject(assunto);
        msg.setText(texto);
        resiliencia.executar(() -> mail.send(msg));
        log.info("Email enviado para {}: {}", Mascara.email(para), assunto);
    }
}
