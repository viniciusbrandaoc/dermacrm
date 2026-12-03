package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import br.com.dermacrm.financeiro.domain.RepasseProfissional;
import br.com.dermacrm.financeiro.domain.StatusCobranca;
import br.com.dermacrm.financeiro.repository.CobrancaRepository;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.financeiro.repository.RepasseProfissionalRepository;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Relatórios sobre cobranças PAGAS no período (data do pagamento, no fuso da clínica). */
@Service
@Transactional(readOnly = true)
public class RelatoriosService {

    private static final long MAXIMO_DE_DIAS = 366;

    public record Periodo(LocalDate de, LocalDate ate) {
    }

    public record LinhaDeFaturamento(LocalDate data, int quantidade, BigDecimal total) {
    }

    public record Faturamento(Periodo periodo, int quantidade, BigDecimal total, List<LinhaDeFaturamento> dias) {
    }

    public record LinhaDeRepasse(UUID profissionalId, String nome, BigDecimal percentual, BigDecimal faturado,
            BigDecimal repasse) {
    }

    public record LinhaDeReceita(UUID procedimentoId, String nome, BigDecimal total) {
    }

    private final CobrancaRepository cobrancas;
    private final ItemOrcamentoRepository itens;
    private final RepasseProfissionalRepository repasses;
    private final AdministracaoApi administracao;
    private final ProcedimentosApi procedimentos;

    RelatoriosService(CobrancaRepository cobrancas, ItemOrcamentoRepository itens,
            RepasseProfissionalRepository repasses, AdministracaoApi administracao, ProcedimentosApi procedimentos) {
        this.cobrancas = cobrancas;
        this.itens = itens;
        this.repasses = repasses;
        this.administracao = administracao;
        this.procedimentos = procedimentos;
    }

    public Faturamento faturamento(LocalDate de, LocalDate ate) {
        Periodo periodo = periodo(de, ate);
        List<Cobranca> pagas = pagas(periodo);
        Map<LocalDate, List<Cobranca>> porDia = pagas.stream().collect(Collectors.groupingBy(c -> c.getPagoEm()
                .atZone(OrcamentosService.FUSO).toLocalDate(), TreeMap::new, Collectors.toList()));
        List<LinhaDeFaturamento> dias = porDia.entrySet().stream().map(e -> new LinhaDeFaturamento(e.getKey(), e
                .getValue().size(), soma(e.getValue()))).toList();
        return new Faturamento(periodo, pagas.size(), soma(pagas), dias);
    }

    /** Todos os profissionais da clínica aparecem, mesmo sem cobrança paga no período. */
    public List<LinhaDeRepasse> repasse(LocalDate de, LocalDate ate) {
        List<Cobranca> pagas = pagas(periodo(de, ate));
        Map<UUID, BigDecimal> percentuais = repasses.findAll().stream().collect(Collectors.toMap(
                RepasseProfissional::getProfissionalId, RepasseProfissional::getPercentual));
        return administracao.profissionais().stream().map(p -> {
            BigDecimal faturado = soma(pagas.stream().filter(c -> p.id().equals(c.getProfissionalId())).toList());
            BigDecimal percentual = percentuais.getOrDefault(p.id(), RepasseProfissional.PADRAO);
            BigDecimal repasse = faturado.multiply(percentual).divide(BigDecimal.valueOf(100), 2,
                    RoundingMode.HALF_UP);
            return new LinhaDeRepasse(p.id(), p.nome(), percentual, faturado, repasse);
        }).toList();
    }

    /**
     * Receita por procedimento. Cobrança de um procedimento conta inteira nele; cobrança de orçamento
     * se reparte entre os itens na proporção do subtotal; o resto vai para "Sem procedimento".
     */
    public List<LinhaDeReceita> receitaPorProcedimento(LocalDate de, LocalDate ate) {
        List<Cobranca> pagas = pagas(periodo(de, ate));
        List<UUID> orcamentos = pagas.stream().map(Cobranca::getOrcamentoId).filter(Objects::nonNull).distinct()
                .toList();
        Map<UUID, List<ItemOrcamento>> itensPorOrcamento = orcamentos.isEmpty()
                ? Map.of()
                : itens.findByOrcamentoIdIn(orcamentos).stream().collect(Collectors.groupingBy(
                        ItemOrcamento::getOrcamentoId));
        Map<UUID, BigDecimal> totais = new HashMap<>();
        for (Cobranca c : pagas) {
            if (c.getProcedimentoId() != null) {
                totais.merge(c.getProcedimentoId(), c.getValor(), BigDecimal::add);
                continue;
            }
            List<ItemOrcamento> linhas = c.getOrcamentoId() == null
                    ? List.of()
                    : itensPorOrcamento.getOrDefault(c.getOrcamentoId(), List.of());
            BigDecimal base = linhas.stream().map(ItemOrcamento::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (base.signum() == 0) {
                totais.merge(SEM_PROCEDIMENTO, c.getValor(), BigDecimal::add);
                continue;
            }
            for (ItemOrcamento i : linhas) {
                totais.merge(i.getProcedimentoId(), c.getValor().multiply(i.subtotal()).divide(base, 2,
                        RoundingMode.HALF_UP), BigDecimal::add);
            }
        }
        Map<UUID, ProcedimentosApi.ProcedimentoResumo> nomes = procedimentos.resumos(totais.keySet().stream().filter(
                id -> !SEM_PROCEDIMENTO.equals(id)).toList());
        List<LinhaDeReceita> linhas = new ArrayList<>();
        totais.forEach((id, total) -> linhas.add(SEM_PROCEDIMENTO.equals(id)
                ? new LinhaDeReceita(null, "Sem procedimento", total)
                : new LinhaDeReceita(id, nomes.containsKey(id) ? nomes.get(id).nome() : "Procedimento removido",
                        total)));
        linhas.sort(Comparator.comparing(LinhaDeReceita::total).reversed());
        return linhas;
    }

    @Transactional
    public LinhaDeRepasse definirPercentual(UUID profissionalId, BigDecimal percentual) {
        AdministracaoApi.Profissional p = administracao.profissional(profissionalId).orElseThrow(
                () -> new Erros.NaoEncontrado("Profissional"));
        repasses.findByProfissionalId(profissionalId).ifPresentOrElse(r -> r.definir(percentual), () -> repasses
                .save(new RepasseProfissional(profissionalId, percentual)));
        return new LinhaDeRepasse(p.id(), p.nome(), percentual, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private static final UUID SEM_PROCEDIMENTO = new UUID(0, 0);

    private List<Cobranca> pagas(Periodo p) {
        return cobrancas.pagasNoPeriodo(StatusCobranca.PAGO, p.de().atStartOfDay(OrcamentosService.FUSO).toInstant(),
                p.ate().plusDays(1).atStartOfDay(OrcamentosService.FUSO).toInstant());
    }

    private static Periodo periodo(LocalDate de, LocalDate ate) {
        LocalDate hoje = LocalDate.now(OrcamentosService.FUSO);
        LocalDate inicio = de == null ? hoje.withDayOfMonth(1) : de;
        LocalDate fim = ate == null ? hoje : ate;
        if (inicio.isAfter(fim) || ChronoUnit.DAYS.between(inicio, fim) > MAXIMO_DE_DIAS) {
            throw new Erros.RegraViolada("periodo-invalido", "Informe um período válido de até um ano.");
        }
        return new Periodo(inicio, fim);
    }

    private static BigDecimal soma(List<Cobranca> lista) {
        return lista.stream().map(Cobranca::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
