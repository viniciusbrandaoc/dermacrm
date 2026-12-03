package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.FormaDePagamento;
import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import br.com.dermacrm.financeiro.domain.Orcamento;
import br.com.dermacrm.financeiro.repository.CobrancaRepository;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.financeiro.repository.OrcamentoRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Três orçamentos e quatro cobranças fictícias (duas pagas) para a demonstração. */
@Component
@Profile("demo")
@Order(50)
class SeedDemoFinanceiro implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoFinanceiro.class);
    private static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private final OperacaoDeSistema sistema;
    private final OrcamentoRepository orcamentos;
    private final ItemOrcamentoRepository itens;
    private final CobrancaRepository cobrancas;
    private final PacientesApi pacientes;
    private final ProcedimentosApi procedimentos;
    private final AdministracaoApi administracao;

    SeedDemoFinanceiro(OperacaoDeSistema sistema, OrcamentoRepository orcamentos, ItemOrcamentoRepository itens,
            CobrancaRepository cobrancas, PacientesApi pacientes, ProcedimentosApi procedimentos,
            AdministracaoApi administracao) {
        this.sistema = sistema;
        this.orcamentos = orcamentos;
        this.itens = itens;
        this.cobrancas = cobrancas;
        this.pacientes = pacientes;
        this.procedimentos = procedimentos;
        this.administracao = administracao;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            List<PacientesApi.PacienteResumo> lista = pacientes.ativos(3);
            List<ProcedimentosApi.ProcedimentoResumo> catalogo = procedimentos.ativos();
            List<AdministracaoApi.Profissional> profissionais = administracao.profissionais();
            if (cobrancas.count() > 0 || lista.isEmpty() || catalogo.size() < 2 || profissionais.isEmpty()) {
                return null;
            }
            UUID profissional = profissionais.getFirst().id();
            var primeiro = catalogo.get(0);
            var segundo = catalogo.get(1);
            LocalDate hoje = LocalDate.now();

            orcamento(lista.get(0).id(), hoje.plusDays(15), "0.00", "RASCUNHO", List.of(item(primeiro, 1)));
            orcamento(lista.get(1 % lista.size()).id(), hoje.plusDays(20), "50.00", "ENVIADO",
                    List.of(item(primeiro, 2),
                            item(segundo, 1)));
            Orcamento aprovado = orcamento(lista.get(2 % lista.size()).id(), hoje.plusDays(30), "0.00", "APROVADO",
                    List.of(item(segundo, 3)));

            cobranca(lista.get(0).id(), null, segundo, profissional, "Consulta e procedimento", "450.00",
                    FormaDePagamento.PIX, 2);
            cobranca(lista.get(1 % lista.size()).id(), null, primeiro, profissional, "Sessão avulsa", "900.00",
                    FormaDePagamento.CARTAO, 1);
            cobranca(lista.get(2 % lista.size()).id(), aprovado.getId(), null, profissional, "Entrada do orçamento",
                    segundo.preco().multiply(new BigDecimal(3)).toPlainString(), FormaDePagamento.BOLETO, null);
            cobranca(lista.get(0).id(), null, primeiro, profissional, "Retorno agendado", "350.00",
                    FormaDePagamento.PIX, null);
            log.info("Seed de demonstração: 3 orçamentos e 4 cobranças");
            return null;
        });
    }

    private ItemOrcamento item(ProcedimentosApi.ProcedimentoResumo p, int quantidade) {
        return new ItemOrcamento(null, p.id(), quantidade, p.preco());
    }

    private Orcamento orcamento(UUID pacienteId, LocalDate validade, String desconto, String status,
            List<ItemOrcamento> linhas) {
        Orcamento o = new Orcamento(pacienteId, new Orcamento.Dados(validade, new BigDecimal(desconto), null));
        o.paraClinica(CLINICA_DEMO);
        Instant agora = Instant.now();
        switch (status) {
            case "ENVIADO" -> o.enviar(agora);
            case "APROVADO" -> {
                o.enviar(agora);
                o.aprovar(agora);
            }
            default -> {
            }
        }
        orcamentos.save(o);
        for (ItemOrcamento modelo : linhas) {
            ItemOrcamento i = new ItemOrcamento(o.getId(), modelo.getProcedimentoId(), modelo.getQuantidade(), modelo
                    .getPrecoUnitario());
            i.paraClinica(CLINICA_DEMO);
            itens.save(i);
        }
        return o;
    }

    /** Pago há {@code diasAtras} dias; nulo deixa a cobrança pendente. */
    private void cobranca(UUID pacienteId, UUID orcamentoId, ProcedimentosApi.ProcedimentoResumo procedimento,
            UUID profissionalId, String descricao, String valor, FormaDePagamento forma, Integer diasAtras) {
        String idExterno = "pay_demo_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Cobranca c = new Cobranca(new Cobranca.Dados(pacienteId, orcamentoId, procedimento == null
                ? null
                : procedimento.id(), profissionalId, descricao, new BigDecimal(valor), forma,
                LocalDate.now().plusDays(
                        7),
                idExterno, "https://pagamento.exemplo.invalid/falso/" + idExterno));
        c.paraClinica(CLINICA_DEMO);
        if (diasAtras != null) {
            c.pagar(Instant.now().minus(diasAtras, ChronoUnit.DAYS));
        }
        cobrancas.save(c);
    }
}
