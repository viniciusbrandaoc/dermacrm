package br.com.dermacrm.notificacoes.adapter;

import br.com.dermacrm.compartilhado.log.Mascara;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Não fala com ninguém: só loga, com o telefone mascarado e sem o texto. É o padrão em todo ambiente. */
@Component
@ConditionalOnProperty(name = "dermacrm.whatsapp.canal", havingValue = "falso", matchIfMissing = true)
class WhatsAppFalso implements CanalWhatsApp {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppFalso.class);

    @Override
    public void enviar(String telefone, String texto) {
        log.info("WhatsApp (falso) para {}: {} caracteres", Mascara.telefone(telefone), texto.length());
    }
}
