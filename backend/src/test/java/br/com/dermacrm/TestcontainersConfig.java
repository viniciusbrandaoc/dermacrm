package br.com.dermacrm;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Infraestrutura real nos testes de integração: PostgreSQL 17, RabbitMQ e Redis. Os contêineres são
 * estáticos: todos os contextos de teste da execução usam os mesmos.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    static final RabbitMQContainer RABBIT = new RabbitMQContainer(DockerImageName.parse(
            "rabbitmq:4-management-alpine"));
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:8-alpine"))
            .withExposedPorts(6379);
    /** S3 local (o mesmo RustFS do compose) para as fotos clínicas. */
    static final GenericContainer<?> S3 = new GenericContainer<>(DockerImageName.parse("rustfs/rustfs:1.0.7"))
            .withEnv("RUSTFS_ACCESS_KEY", "teste").withEnv("RUSTFS_SECRET_KEY", "teste-segredo")
            .withExposedPorts(9000).waitingFor(Wait.forHttp("/health").forPort(9000));

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }

    @Bean
    @ServiceConnection
    RabbitMQContainer rabbit() {
        return RABBIT;
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return REDIS;
    }

    @Bean
    DynamicPropertyRegistrar armazenamento() {
        return registro -> {
            if (!S3.isRunning()) {
                S3.start();
            }
            String endpoint = "http://" + S3.getHost() + ":" + S3.getMappedPort(9000);
            registro.add("dermacrm.arquivos.endpoint", () -> endpoint);
            registro.add("dermacrm.arquivos.endpoint-publico", () -> endpoint);
            registro.add("dermacrm.arquivos.access-key", () -> "teste");
            registro.add("dermacrm.arquivos.secret-key", () -> "teste-segredo");
        };
    }
}
