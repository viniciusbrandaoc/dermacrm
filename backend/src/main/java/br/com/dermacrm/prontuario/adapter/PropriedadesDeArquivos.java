package br.com.dermacrm.prontuario.adapter;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("dermacrm.arquivos")
public record PropriedadesDeArquivos(String endpoint, String endpointPublico, String regiao, String bucket,
        String accessKey, String secretKey, Duration validadeUrl, boolean criarBucket) {

    public PropriedadesDeArquivos {
        validadeUrl = validadeUrl == null ? Duration.ofMinutes(5) : validadeUrl;
        regiao = regiao == null || regiao.isBlank() ? "us-east-1" : regiao;
    }
}
