package br.com.dermacrm.compartilhado.resiliencia;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Servidor HTTP local que responde sempre o mesmo status e conta as chamadas. Só para testes. */
public final class ServidorHttpFalso implements AutoCloseable {

    private final HttpServer servidor;
    private final AtomicInteger chamadas = new AtomicInteger();

    public ServidorHttpFalso(int status, String corpo) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", troca -> {
            chamadas.incrementAndGet();
            byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(status, bytes.length);
            troca.getResponseBody().write(bytes);
            troca.close();
        });
        servidor.start();
    }

    public String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    public int chamadas() {
        return chamadas.get();
    }

    /** Fábrica com espera mínima: 3 tentativas, abre depois de 4 falhas registradas. */
    public static FabricaDePoliticas fabricaRapida(String integracao) {
        var politica = new PropriedadesDeResiliencia.Politica(3, Duration.ofMillis(5), 2, 10, 4, 50,
                Duration.ofSeconds(30));
        return new FabricaDePoliticas(new PropriedadesDeResiliencia(Map.of(integracao, politica)));
    }

    @Override
    public void close() {
        servidor.stop(0);
    }
}
