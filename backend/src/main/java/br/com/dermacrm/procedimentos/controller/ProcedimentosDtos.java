package br.com.dermacrm.procedimentos.controller;

import br.com.dermacrm.procedimentos.domain.CategoriaProcedimento;
import br.com.dermacrm.procedimentos.domain.StatusPacote;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ProcedimentosDtos {

    private ProcedimentosDtos() {
    }

    public record ProcedimentoRequest(@NotBlank @Size(max = 120) String nome, @NotNull CategoriaProcedimento categoria,
            @NotNull @Min(1) @Max(480) Integer duracaoMinutos,
            @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal preco,
            @Min(1) @Max(3650) Integer intervaloRetornoDias, Boolean ativo) {
    }

    public record ProcedimentoDto(UUID id, String nome, CategoriaProcedimento categoria, int duracaoMinutos,
            BigDecimal preco, Integer intervaloRetornoDias, boolean ativo) {
    }

    public record ProdutoRequest(@NotBlank @Size(max = 120) String nome, @Size(max = 120) String fabricante,
            @NotBlank @Size(max = 20) String unidadeMedida, Boolean ativo) {
    }

    public record ProdutoDto(UUID id, String nome, String fabricante, String unidadeMedida, boolean ativo) {
    }

    public record VendaDePacoteRequest(@NotNull UUID procedimentoId, @NotNull @Min(1) @Max(100) Integer quantidade,
            @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal valorTotal,
            @NotNull LocalDate validade) {
    }

    public record CancelamentoDePacoteRequest(@NotBlank @Size(max = 500) String motivo) {
    }

    public record PacoteDto(UUID id, UUID pacienteId, UUID procedimentoId, String procedimentoNome, int quantidade,
            int sessoesUsadas, int saldo, BigDecimal valorTotal, LocalDate validade, StatusPacote status,
            Instant pagoEm, String motivoCancelamento, Instant criadoEm) {
    }

    public record AplicacaoProdutoRequest(@NotNull UUID produtoId, @NotBlank @Size(max = 60) String lote,
            @NotNull LocalDate validade,
            @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal quantidade) {
    }

    public record AplicacaoProdutoDto(UUID id, UUID produtoId, String produtoNome, String unidadeMedida, String lote,
            LocalDate validade, BigDecimal quantidade, Instant aplicadoEm) {
    }

    public record ModeloTermoRequest(@NotBlank @Size(max = 160) String titulo,
            @NotBlank @Size(max = 20000) String conteudo,
            Boolean ativo) {
    }

    public record ModeloTermoDto(UUID id, String titulo, String conteudo, int versaoTexto, boolean ativo) {
    }

    public record AssinaturaRequest(@NotNull UUID modeloId, @NotBlank @Size(max = 160) String nomeAssinante,
            @AssertTrue(message = "o aceite é obrigatório") boolean aceite) {
    }

    public record TermoAssinadoDto(UUID id, UUID modeloId, String titulo, int versaoTexto, String conteudo,
            String nomeAssinante, Instant assinadoEm, String ip) {
    }
}
