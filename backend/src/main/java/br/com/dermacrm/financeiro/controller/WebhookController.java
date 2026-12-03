package br.com.dermacrm.financeiro.controller;

import br.com.dermacrm.financeiro.controller.FinanceiroDtos.EventoDePagamentoRequest;
import br.com.dermacrm.financeiro.service.WebhookDePagamentoService;
import br.com.dermacrm.financeiro.service.WebhookDePagamentoService.Evento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entrada do gateway. É pública na cadeia de segurança (não há usuário), mas só aceita quem manda o
 * token certo no cabeçalho: sem ele ou com ele errado, 401. Evento repetido devolve 200 sem efeito.
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@Tag(name = "Webhooks")
public class WebhookController {

    static final String CABECALHO_DO_TOKEN = "X-Webhook-Token";

    private final WebhookDePagamentoService webhook;

    WebhookController(WebhookDePagamentoService webhook) {
        this.webhook = webhook;
    }

    @PostMapping("/pagamentos")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Evento de pagamento do gateway (autenticado pelo cabeçalho X-Webhook-Token)")
    public Map<String, String> receberEventoDePagamento(
            @RequestHeader(value = CABECALHO_DO_TOKEN, required = false) String token,
            @RequestBody EventoDePagamentoRequest corpo) {
        var resultado = webhook.processar(token, new Evento(corpo.id(), corpo.tipo(), corpo.idExterno()));
        return Map.of("resultado", resultado.name());
    }
}
