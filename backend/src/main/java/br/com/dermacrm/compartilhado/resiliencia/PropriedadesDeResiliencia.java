package br.com.dermacrm.compartilhado.resiliencia;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Política por integração, em {@code dermacrm.resiliencia.integracoes.<nome>}. Integração sem
 * entrada usa os padrões abaixo. O timeout de cada tentativa fica no cliente HTTP ou SMTP do adaptador.
 */
@ConfigurationProperties("dermacrm.resiliencia")
public record PropriedadesDeResiliencia(@DefaultValue Map<String, Politica> integracoes) {

    public record Politica(
            @DefaultValue("3") int tentativas,
            @DefaultValue("500ms") Duration espera,
            @DefaultValue("2") double multiplicador,
            @DefaultValue("10") int janela,
            @DefaultValue("5") int minimoDeChamadas,
            @DefaultValue("50") float taxaDeFalha,
            @DefaultValue("30s") Duration abertoPor) {
    }

    public Politica de(String nome) {
        return integracoes.getOrDefault(nome, new Politica(3, Duration.ofMillis(500), 2, 10, 5, 50, Duration
                .ofSeconds(30)));
    }
}
