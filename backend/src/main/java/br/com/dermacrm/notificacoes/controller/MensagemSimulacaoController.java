package br.com.dermacrm.notificacoes.controller;

import br.com.dermacrm.notificacoes.controller.MensagemController.MensagemDto;
import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.service.MensagemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Webhook simulado da resposta do paciente: só existe nos perfis de demonstração (local, demo) e no
 * de teste. Em homologação e produção o endpoint nem é registrado; o da Meta virá por token.
 */
@RestController
@Profile({"local", "demo", "test"})
@RequestMapping("/api/v1/mensagens")
@Tag(name = "Mensagens")
public class MensagemSimulacaoController {

    public record RespostaSimuladaRequest(@NotNull MensagemEnviada.Resposta resposta) {
    }

    private final MensagemService mensagens;
    private final MensagemController leitura;

    MensagemSimulacaoController(MensagemService mensagens, MensagemController leitura) {
        this.mensagens = mensagens;
        this.leitura = leitura;
    }

    @PostMapping("/{id}/resposta-simulada")
    @PreAuthorize("hasAuthority('LEAD_EDITAR') and hasAuthority('AGENDA_EDITAR')")
    @Operation(summary = "Webhook simulado: o paciente confirmou ou cancelou. Muda o status do agendamento")
    public MensagemDto simularRespostaDoPaciente(@PathVariable UUID id,
            @Valid @RequestBody RespostaSimuladaRequest r) {
        return leitura.dto(mensagens.simularResposta(id, r.resposta()));
    }
}
