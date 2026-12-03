package br.com.dermacrm.lgpd.controller;

import br.com.dermacrm.lgpd.domain.CampoCadastral;
import br.com.dermacrm.lgpd.domain.PedidoDoTitular;
import br.com.dermacrm.lgpd.domain.StatusPedido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class LgpdDtos {

    private LgpdDtos() {
    }

    public record PedidoRequest(@NotNull CampoCadastral campo, @NotBlank @Size(max = 500) String valorPedido) {
    }

    public record RecusaRequest(@NotBlank @Size(max = 500) String motivo) {
    }

    public record PedidoDto(UUID id, UUID pacienteId, CampoCadastral campo, String valorPedido, StatusPedido status,
            String motivoRecusa, Instant criadoEm, Instant atendidoEm) {

        static PedidoDto de(PedidoDoTitular p, String valorParaExibir) {
            return new PedidoDto(p.getId(), p.getPacienteId(), p.getCampo(), valorParaExibir, p.getStatus(), p
                    .getMotivoRecusa(), p.getCriadoEm(), p.getAtendidoEm());
        }
    }
}
