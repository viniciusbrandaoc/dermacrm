package br.com.dermacrm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DermaCrmApplication {

    public static void main(String[] args) {
        SpringApplication.run(DermaCrmApplication.class, args);
    }
}
