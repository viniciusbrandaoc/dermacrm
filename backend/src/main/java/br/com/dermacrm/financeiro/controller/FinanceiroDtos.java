package br.com.dermacrm.financeiro.controller;

import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.FormaDePagamento;
import br.com.dermacrm.financeiro.domain.Orcamento;
import br.com.dermacrm.financeiro.domain.StatusCobranca;
import br.com.dermacrm.financeiro.domain.StatusOrcamento;
import br.com.dermacrm.financeiro.service.CobrancasService.CobrancaView;
import br.com.dermacrm.financeiro.service.OrcamentosService.OrcamentoView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class FinanceiroDtos {

    private FinanceiroDtos() {
    }

    public record ItemOrcamentoRequest(@NotNull UUID procedimentoId, @NotNull @Min(1) @Max(100) Integer quantidade,
            @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal precoUnitario) {
    }

    /** O paciente só vale na criação: depois o orçamento não muda de paciente. */
    public record OrcamentoRequest(@NotNull UUID pacienteId, @NotNull LocalDate validade,
            @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal desconto,
            @Size(max = 500) String observacao,
            @NotEmpty @Size(max = 30) List<@Valid ItemOrcamentoRequest> itens) {
        Orcamento.Dados dados() {
            return new Orcamento.Dados(validade, desconto == null ? BigDecimal.ZERO : desconto, observacao);
        }
    }

    public record AprovacaoRequest(boolean gerarPacotes) {
    }

    public record ItemOrcamentoDto(UUID id, UUID procedimentoId, String procedimentoNome, int quantidade,
            BigDecimal precoUnitario, BigDecimal subtotal, UUID pacoteId) {
    }

    public record OrcamentoDto(UUID id, UUID pacienteId, String pacienteNome, StatusOrcamento status,
            LocalDate validade, BigDecimal desconto, String observacao, BigDecimal subtotal, BigDecimal total,
            List<ItemOrcamentoDto> itens, Instant enviadoEm, Instant decididoEm, Instant criadoEm) {

        static OrcamentoDto de(OrcamentoView v) {
            Orcamento o = v.orcamento();
            return new OrcamentoDto(o.getId(), o.getPacienteId(), v.pacienteNome(), o.getStatus(), o.getValidade(), o
                    .getDesconto(), o.getObservacao(), v.subtotal(), v.total(),
                    v.itens().stream().map(i -> new ItemOrcamentoDto(
                            i.item().getId(), i.item().getProcedimentoId(), i.procedimentoNome(), i.item()
                                    .getQuantidade(),
                            i.item().getPrecoUnitario(), i.subtotal(), i.item().getPacoteId())).toList(),
                    o.getEnviadoEm(), o.getDecididoEm(), o.getCriadoEm());
        }
    }

    public record PacienteOpcaoDto(UUID id, String nome) {
    }

    public record ProfissionalOpcaoDto(UUID id, String nome) {
    }

    public record CobrancaRequest(@NotNull UUID pacienteId, UUID orcamentoId, UUID procedimentoId,
            UUID profissionalId, @NotBlank @Size(max = 200) String descricao,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal valor,
            @NotNull FormaDePagamento forma, @NotNull LocalDate vencimento) {
    }

    public record CobrancaDto(UUID id, UUID pacienteId, String pacienteNome, UUID orcamentoId, UUID procedimentoId,
            String procedimentoNome, UUID profissionalId, String profissionalNome, String descricao,
            BigDecimal valor, FormaDePagamento forma, StatusCobranca status, LocalDate vencimento,
            String idExterno, String linkPagamento, Instant pagoEm, Instant criadoEm) {

        static CobrancaDto de(CobrancaView v) {
            Cobranca c = v.cobranca();
            return new CobrancaDto(c.getId(), c.getPacienteId(), v.pacienteNome(), c.getOrcamentoId(), c
                    .getProcedimentoId(), v.procedimentoNome(), c.getProfissionalId(), v.profissionalNome(),
                    c
                            .getDescricao(),
                    c.getValor(), c.getForma(), c.getStatus(), c.getVencimento(), c.getIdExterno(), c
                            .getLinkPagamento(),
                    c.getPagoEm(), c.getCriadoEm());
        }
    }

    /** Corpo do webhook. Validado à mão no serviço, depois do token: sem token válido nem se olha o corpo. */
    public record EventoDePagamentoRequest(String id, String tipo, String idExterno) {
    }

    public record PercentualRequest(
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percentual) {
    }

    public record PeriodoDto(LocalDate de, LocalDate ate) {
    }

    public record LinhaDeFaturamentoDto(LocalDate data, int quantidade, BigDecimal total) {
    }

    public record FaturamentoDto(PeriodoDto periodo, int quantidade, BigDecimal total,
            List<LinhaDeFaturamentoDto> dias) {
    }

    public record LinhaDeRepasseDto(UUID profissionalId, String nome, BigDecimal percentual, BigDecimal faturado,
            BigDecimal repasse) {
    }

    public record LinhaDeReceitaDto(UUID procedimentoId, String nome, BigDecimal total) {
    }
}
