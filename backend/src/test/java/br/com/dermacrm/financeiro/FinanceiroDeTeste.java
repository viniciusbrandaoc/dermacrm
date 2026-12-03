package br.com.dermacrm.financeiro;

import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.FormaDePagamento;
import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import br.com.dermacrm.financeiro.domain.Orcamento;
import br.com.dermacrm.financeiro.repository.CobrancaRepository;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.financeiro.repository.OrcamentoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Dados financeiros de uma clínica de teste: dois rascunhos e uma cobrança pendente. */
@Component
public class FinanceiroDeTeste {

    public record Ids(UUID orcamentoId, UUID orcamentoParaExcluirId, UUID cobrancaId, String idExterno) {
    }

    @Autowired
    OperacaoDeSistema sistema;
    @Autowired
    OrcamentoRepository orcamentos;
    @Autowired
    ItemOrcamentoRepository itens;
    @Autowired
    CobrancaRepository cobrancas;

    public Ids criar(ClinicaDeTeste c) {
        return sistema.comoClinica(c.id(), () -> {
            UUID a = rascunho(c);
            UUID b = rascunho(c);
            String idExterno = "pay_teste_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            Cobranca cobranca = new Cobranca(new Cobranca.Dados(c.pacienteId(), null, c.procedimentoId(), c.usuario(
                    Perfil.DERMATOLOGISTA).id(), "Cobrança de teste", new BigDecimal("100.00"), FormaDePagamento.PIX,
                    LocalDate.now().plusDays(5), idExterno, "https://pagamento.exemplo.invalid/teste/" + idExterno));
            cobranca.paraClinica(c.id());
            cobrancas.save(cobranca);
            return new Ids(a, b, cobranca.getId(), idExterno);
        });
    }

    private UUID rascunho(ClinicaDeTeste c) {
        Orcamento o = new Orcamento(c.pacienteId(), new Orcamento.Dados(LocalDate.now().plusDays(30),
                BigDecimal.ZERO, null));
        o.paraClinica(c.id());
        orcamentos.save(o);
        ItemOrcamento i = new ItemOrcamento(o.getId(), c.procedimentoId(), 2, new BigDecimal("100.00"));
        i.paraClinica(c.id());
        itens.save(i);
        return o.getId();
    }
}
