package br.com.dermacrm.financeiro.controller;

import br.com.dermacrm.financeiro.controller.FinanceiroDtos.CobrancaDto;
import br.com.dermacrm.financeiro.service.CobrancasService;
import br.com.dermacrm.financeiro.service.WebhookDePagamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Só nos perfis local e demo: faz o papel do gateway chamando o mesmo caminho do webhook real, assinado
 * com o mesmo token. A tela nunca marca pagamento por conta própria. Fora desses perfis a rota não existe.
 */
@RestController
@RequestMapping("/api/v1")
@Profile({"local", "demo"})
@Tag(name = "Cobranças")
public class SimulacaoDePagamentoController {

    private final CobrancasService cobrancas;
    private final WebhookDePagamentoService webhook;

    SimulacaoDePagamentoController(CobrancasService cobrancas, WebhookDePagamentoService webhook) {
        this.cobrancas = cobrancas;
        this.webhook = webhook;
    }

    @PostMapping("/cobrancas/{id}/simulacao-pagamento")
    @PreAuthorize("hasAuthority('FINANCEIRO_EDITAR')")
    @Operation(summary = "Demonstração: dispara o webhook de pagamento confirmado desta cobrança")
    public CobrancaDto simularPagamento(@PathVariable UUID id) {
        String idExterno = cobrancas.buscar(id).cobranca().getIdExterno();
        webhook.simular(idExterno, WebhookDePagamentoService.Tipo.PAGAMENTO_CONFIRMADO);
        return CobrancaDto.de(cobrancas.buscar(id));
    }
}
