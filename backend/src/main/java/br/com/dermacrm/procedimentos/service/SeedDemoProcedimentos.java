package br.com.dermacrm.procedimentos.service;

import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.domain.CategoriaProcedimento;
import br.com.dermacrm.procedimentos.domain.ModeloTermo;
import br.com.dermacrm.procedimentos.domain.Pacote;
import br.com.dermacrm.procedimentos.domain.Procedimento;
import br.com.dermacrm.procedimentos.domain.Produto;
import br.com.dermacrm.procedimentos.repository.ModeloTermoRepository;
import br.com.dermacrm.procedimentos.repository.PacoteRepository;
import br.com.dermacrm.procedimentos.repository.ProcedimentoRepository;
import br.com.dermacrm.procedimentos.repository.ProdutoRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Catálogo, produtos, um modelo de termo e dois pacotes fictícios para a demonstração. */
@Component
@Profile("demo")
@Order(40)
class SeedDemoProcedimentos implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoProcedimentos.class);
    private static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private final OperacaoDeSistema sistema;
    private final ProcedimentoRepository procedimentos;
    private final ProdutoRepository produtos;
    private final PacoteRepository pacotes;
    private final ModeloTermoRepository modelos;
    private final PacientesApi pacientes;

    SeedDemoProcedimentos(OperacaoDeSistema sistema, ProcedimentoRepository procedimentos, ProdutoRepository produtos,
            PacoteRepository pacotes, ModeloTermoRepository modelos, PacientesApi pacientes) {
        this.sistema = sistema;
        this.procedimentos = procedimentos;
        this.produtos = produtos;
        this.pacotes = pacotes;
        this.modelos = modelos;
        this.pacientes = pacientes;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            if (procedimentos.count() > 0) {
                return null;
            }
            Procedimento peeling = null;
            Procedimento laser = null;
            for (Object[] d : new Object[][]{{"Consulta dermatológica", CategoriaProcedimento.CLINICO, 30, "350.00",
                    null}, {"Retorno", CategoriaProcedimento.CLINICO, 20, "0.00", null},
                    {"Toxina botulínica",
                            CategoriaProcedimento.ESTETICO, 45, "1200.00", 120},
                    {"Preenchimento",
                            CategoriaProcedimento.ESTETICO, 60, "1800.00", 365},
                    {"Peeling",
                            CategoriaProcedimento.ESTETICO, 40, "400.00", 30},
                    {"Laser fracionado",
                            CategoriaProcedimento.ESTETICO, 60, "900.00", 45}}) {
                Procedimento p = new Procedimento(new Procedimento.Dados((String) d[0], (CategoriaProcedimento) d[1],
                        (Integer) d[2], new BigDecimal((String) d[3]), (Integer) d[4], true));
                p.paraClinica(CLINICA_DEMO);
                procedimentos.save(p);
                if (p.getNome().equals("Peeling")) {
                    peeling = p;
                } else if (p.getNome().startsWith("Laser")) {
                    laser = p;
                }
            }
            for (String[] d : new String[][]{{"Toxina botulínica 100U", "Allergan", "U"}, {"Ácido hialurônico 1 mL",
                    "Galderma", "mL"}, {"Ácido glicólico 70%", "Vitaderm", "mL"}}) {
                Produto p = new Produto(new Produto.Dados(d[0], d[1], d[2], true));
                p.paraClinica(CLINICA_DEMO);
                produtos.save(p);
            }
            ModeloTermo termo = new ModeloTermo("Termo de consentimento para procedimento estético", """
                    Declaro que fui informado(a) sobre o procedimento, seus benefícios, riscos e cuidados após a \
                    aplicação, que tive a oportunidade de tirar minhas dúvidas e que autorizo a sua realização. \
                    Autorizo o registro do procedimento no meu prontuário.""");
            termo.paraClinica(CLINICA_DEMO);
            modelos.save(termo);

            List<PacientesApi.PacienteResumo> lista = pacientes.ativos(2);
            Procedimento[] vendidos = {peeling, laser};
            String[] valores = {"1800.00", "4500.00"};
            int[] quantidades = {6, 6};
            for (int i = 0; i < lista.size(); i++) {
                Pacote pacote = new Pacote(lista.get(i).id(), vendidos[i].getId(), quantidades[i], new BigDecimal(
                        valores[i]), LocalDate.now().plusMonths(6));
                pacote.paraClinica(CLINICA_DEMO);
                pacotes.save(pacote);
            }
            log.info("Seed de demonstração: catálogo, produtos, termo e {} pacotes", lista.size());
            return null;
        });
    }
}
