package br.com.dermacrm.compartilhado.sistema;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Exchange do tipo topic onde os módulos publicam os eventos de domínio (seção 5.3). */
@Configuration(proxyBeanMethods = false)
class MensageriaConfig {

    @Bean
    TopicExchange eventosDeDominio() {
        return new TopicExchange("dermacrm.eventos", true, false);
    }
}
