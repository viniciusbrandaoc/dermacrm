package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import br.com.dermacrm.financeiro.FinanceiroApi;
import br.com.dermacrm.financeiro.repository.CobrancaRepository;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.financeiro.repository.OrcamentoRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class FinanceiroApiImpl implements FinanceiroApi {

    private final RelatoriosService relatorios;
    private final OrcamentoRepository orcamentos;
    private final ItemOrcamentoRepository itens;
    private final CobrancaRepository cobrancas;

    FinanceiroApiImpl(RelatoriosService relatorios, OrcamentoRepository orcamentos, ItemOrcamentoRepository itens,
            CobrancaRepository cobrancas) {
        this.relatorios = relatorios;
        this.orcamentos = orcamentos;
        this.itens = itens;
        this.cobrancas = cobrancas;
    }

    @Override
    public List<ReceitaDeProcedimento> receitaPorProcedimento(LocalDate de, LocalDate ate) {
        return relatorios.receitaPorProcedimento(de, ate).stream().map(l -> new ReceitaDeProcedimento(l.nome(), l
                .total())).toList();
    }

    @Override
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        var doPaciente = orcamentos.doPaciente(pacienteId);
        var itensPorOrcamento = itens.findByOrcamentoIdIn(doPaciente.stream().map(o -> o.getId()).toList()).stream()
                .collect(java.util.stream.Collectors.groupingBy(i -> i.getOrcamentoId()));
        var linhasDeOrcamento = doPaciente.stream().map(o -> LinhaDeExportacao.de("id", o.getId(), "status", o
                .getStatus(), "validade", o.getValidade(), "desconto", o.getDesconto(), "observacao",
                o
                        .getObservacao(),
                "enviadoEm", o.getEnviadoEm(), "decididoEm", o.getDecididoEm(), "itens",
                itensPorOrcamento.getOrDefault(o.getId(), List.of()).stream().map(i -> LinhaDeExportacao.de(
                        "procedimentoId", i.getProcedimentoId(), "quantidade", i.getQuantidade(), "precoUnitario", i
                                .getPrecoUnitario()))
                        .toList()))
                .toList();
        var linhasDeCobranca = cobrancas.doPaciente(pacienteId).stream().map(c -> LinhaDeExportacao.de("id", c.getId(),
                "descricao", c.getDescricao(), "valor", c.getValor(), "forma", c.getForma(), "status", c.getStatus(),
                "vencimento", c.getVencimento(), "pagoEm", c.getPagoEm(), "estornadoEm", c.getEstornadoEm(),
                "canceladoEm", c.getCanceladoEm())).toList();
        return Map.of("orcamentos", linhasDeOrcamento, "cobrancas", linhasDeCobranca);
    }
}
