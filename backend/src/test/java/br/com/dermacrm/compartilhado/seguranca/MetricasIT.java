package br.com.dermacrm.compartilhado.seguranca;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.TestcontainersConfig;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** As métricas do Prometheus só existem na porta de gestão; a porta da API as nega. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "management.server.port=0")
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class MetricasIT {

    @LocalServerPort
    int portaDaApi;

    @LocalManagementPort
    int portaDeGestao;

    private static int status(int porta, String caminho) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho)).build();
        return HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void prometheusNaoEhPublicoNaPortaDaApi() throws Exception {
        assertThat(status(portaDaApi, "/actuator/prometheus")).isIn(401, 403, 404);
    }

    @Test
    void outrosEndpointsDoActuatorSeguemNegadosNaPortaDaApi() throws Exception {
        assertThat(status(portaDaApi, "/actuator/env")).isIn(401, 403, 404);
    }

    @Test
    void prometheusESaudeEstaoNaPortaDeGestao() throws Exception {
        assertThat(status(portaDeGestao, "/actuator/prometheus")).isEqualTo(200);
        assertThat(status(portaDeGestao, "/actuator/health/readiness")).isEqualTo(200);
    }
}
