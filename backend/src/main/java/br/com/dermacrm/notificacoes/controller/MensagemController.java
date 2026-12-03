package br.com.dermacrm.notificacoes.controller;

import br.com.dermacrm.notificacoes.domain.MensagemEnviada;
import br.com.dermacrm.notificacoes.service.MensagemService;
import br.com.dermacrm.pacientes.PacientesApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mensagens")
@Tag(name = "Mensagens")
public class MensagemController {

    public record MensagemDto(UUID id, MensagemEnviada.Canal canal, MensagemEnviada.Tipo tipo,
            MensagemEnviada.Status status, String destino, String conteudo, UUID pacienteId, String pacienteNome,
            UUID agendamentoId, int tentativas, String erro, MensagemEnviada.Resposta resposta,
            boolean aceitaResposta, Instant criadoEm) {
    }

    public record RespostaSimuladaRequest(@NotNull MensagemEnviada.Resposta resposta) {
    }

    private final MensagemService mensagens;
    private final PacientesApi pacientes;

    MensagemController(MensagemService mensagens, PacientesApi pacientes) {
        this.mensagens = mensagens;
        this.pacientes = pacientes;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('LEAD_LER')")
    @Operation(summary = "Mensagens recentes; com status FALHA, as que não puderam ser enviadas")
    public List<MensagemDto> listarMensagens(@RequestParam(required = false) MensagemEnviada.Status status) {
        return dtos(mensagens.listar(status));
    }

    @PostMapping("/{id}/resposta-simulada")
    @PreAuthorize("hasAuthority('LEAD_EDITAR')")
    @Operation(summary = "Webhook simulado: o paciente confirmou ou cancelou. Muda o status do agendamento")
    public MensagemDto simularRespostaDoPaciente(@PathVariable UUID id,
            @Valid @RequestBody RespostaSimuladaRequest r) {
        return dtos(List.of(mensagens.simularResposta(id, r.resposta()))).getFirst();
    }

    private List<MensagemDto> dtos(List<MensagemEnviada> lista) {
        Map<UUID, PacientesApi.PacienteResumo> nomes = pacientes.resumos(lista.stream().map(
                MensagemEnviada::getPacienteId).filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        return lista.stream().map(m -> {
            var p = m.getPacienteId() == null ? null : nomes.get(m.getPacienteId());
            return new MensagemDto(m.getId(), m.getCanal(), m.getTipo(), m.getStatus(), m.getDestino(), m
                    .getConteudo(), m.getPacienteId(), p == null ? null : p.nome(), m.getAgendamentoId(),
                    m
                            .getTentativas(),
                    m.getErro(), m.getResposta(), m.aceitaResposta(), m.getCriadoEm());
        }).toList();
    }
}
