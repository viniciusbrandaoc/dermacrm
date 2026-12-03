package br.com.dermacrm.compartilhado.sistema;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Liga o {@code @ApplicationModuleListener}: os consumidores de evento rodam fora da transação de quem publicou. */
@Configuration(proxyBeanMethods = false)
@EnableAsync
class ConfiguracaoAssincrona {
}
