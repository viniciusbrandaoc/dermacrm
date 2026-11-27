package br.com.dermacrm;

import org.springframework.boot.SpringApplication;

/** Sobe a API com a infraestrutura em Testcontainers, sem precisar do compose. */
public class TestDermaCrmApplication {

    public static void main(String[] args) {
        SpringApplication.from(DermaCrmApplication::main)
                .with(TestcontainersConfig.class)
                .run(args);
    }
}
