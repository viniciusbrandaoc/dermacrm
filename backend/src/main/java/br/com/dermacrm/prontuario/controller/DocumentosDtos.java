package br.com.dermacrm.prontuario.controller;

import br.com.dermacrm.prontuario.domain.UsoDoMedicamento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DocumentosDtos {

    private DocumentosDtos() {
    }

    public record ItemDeReceitaDto(@NotBlank @Size(max = 200) String medicamento,
            @NotBlank @Size(max = 500) String posologia, @NotBlank @Size(max = 60) String quantidade,
            @NotNull UsoDoMedicamento uso) {
    }

    public record EmitirReceitaRequest(@NotEmpty @Size(max = 20) List<@Valid ItemDeReceitaDto> itens,
            @Size(max = 500) String observacao) {
    }

    public record ReceitaDto(UUID id, List<ItemDeReceitaDto> itens, String observacao, String profissional,
            Instant emitidaEm) {
    }

    public record EmitirAtestadoRequest(@NotNull @Min(0) @Max(365) Integer diasAfastamento, @NotNull LocalDate data,
            @Pattern(regexp = "^[A-Z][0-9]{2}(\\.[0-9])?$", message = "CID inválido") String cid,
            boolean cidAutorizado, @Size(max = 500) String observacao) {
    }

    public record AtestadoDto(UUID id, int diasAfastamento, LocalDate data, String cid, boolean cidAutorizado,
            String observacao, String profissional, Instant emitidoEm) {
    }

    public record LaudoDto(UUID id, String titulo, long tamanhoBytes, String enviadoPor, Instant enviadoEm) {
    }

    /** URL assinada que expira em 5 minutos. */
    public record UrlTemporariaDto(String url) {
    }
}
