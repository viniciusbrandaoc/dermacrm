package br.com.dermacrm.prontuario.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.prontuario.domain.Atestado;
import br.com.dermacrm.prontuario.domain.ItemDeReceita;
import br.com.dermacrm.prontuario.domain.Receita;
import br.com.dermacrm.prontuario.domain.UsoDoMedicamento;
import br.com.dermacrm.prontuario.repository.AtestadoRepository;
import br.com.dermacrm.prontuario.repository.ReceitaRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Uma receita e um atestado fictícios para a primeira paciente da demo. */
@Component
@Profile("demo")
@Order(41)
class SeedDemoDocumentos implements ApplicationRunner {

    private final OperacaoDeSistema sistema;
    private final PacientesApi pacientes;
    private final AdministracaoApi administracao;
    private final ReceitaRepository receitas;
    private final AtestadoRepository atestados;
    private final JsonMapper json;

    SeedDemoDocumentos(OperacaoDeSistema sistema, PacientesApi pacientes, AdministracaoApi administracao,
            ReceitaRepository receitas, AtestadoRepository atestados, JsonMapper json) {
        this.sistema = sistema;
        this.pacientes = pacientes;
        this.administracao = administracao;
        this.receitas = receitas;
        this.atestados = atestados;
        this.json = json;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(SeedDemoProntuario.CLINICA_DEMO, () -> {
            semear();
            return null;
        });
    }

    private void semear() {
        if (receitas.count() > 0) {
            return;
        }
        var dermato = administracao.profissionais().stream().filter(p -> "Dermatologia".equals(p.especialidade()))
                .findFirst();
        var lista = pacientes.ativos(1);
        if (dermato.isEmpty() || lista.isEmpty()) {
            return;
        }
        var paciente = lista.getFirst().id();
        var medica = dermato.get().id();
        var itens = List.of(new ItemDeReceita("Protetor solar FPS 50", "Aplicar pela manhã e reaplicar a cada 2 horas",
                "1 frasco", UsoDoMedicamento.TOPICO),
                new ItemDeReceita("Isotretinoína 20 mg",
                        "1 cápsula ao dia, após o almoço", "30 cápsulas", UsoDoMedicamento.ORAL));
        var receita = new Receita(paciente, medica, json.writeValueAsString(itens), "Receita fictícia da demonstração.",
                Instant.now());
        receita.paraClinica(SeedDemoProntuario.CLINICA_DEMO);
        receitas.save(receita);
        var atestado = new Atestado(paciente, medica, 2, LocalDate.now(ProntuarioService.FUSO), null, false,
                "Atestado fictício da demonstração.", Instant.now());
        atestado.paraClinica(SeedDemoProntuario.CLINICA_DEMO);
        atestados.save(atestado);
    }
}
