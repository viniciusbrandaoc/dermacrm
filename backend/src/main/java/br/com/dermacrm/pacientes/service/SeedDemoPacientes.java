package br.com.dermacrm.pacientes.service;

import br.com.dermacrm.compartilhado.seguranca.Cifrador;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.pacientes.domain.Fototipo;
import br.com.dermacrm.pacientes.domain.Paciente;
import br.com.dermacrm.pacientes.domain.Sexo;
import br.com.dermacrm.pacientes.repository.PacienteRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** 40 pacientes 100% fictícios para a demo (nomes inventados, CPFs gerados, telefones 99999). */
@Component
@Profile("demo")
@Order(20)
class SeedDemoPacientes implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoPacientes.class);
    /** Mesma clínica da demo criada pelo seed da administração. */
    static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");

    private static final String[] NOMES_F = {"Ana", "Beatriz", "Camila", "Daniela", "Eduarda", "Fernanda", "Gabriela",
            "Helena", "Isabela", "Juliana", "Larissa", "Mariana", "Natália", "Olívia", "Patrícia", "Renata", "Sofia",
            "Tatiane", "Valentina", "Yasmin"};
    private static final String[] NOMES_M = {"André", "Bruno", "Caio", "Diego", "Eduardo", "Felipe", "Gustavo",
            "Henrique", "Igor", "João", "Lucas", "Marcelo", "Nicolas", "Otávio", "Pedro", "Rafael", "Samuel",
            "Thiago", "Vinícius", "Wagner"};
    private static final String[] SOBRENOMES = {"Almeida", "Barbosa", "Cardoso", "Dias", "Esteves", "Farias",
            "Gomes", "Lima", "Moreira", "Nogueira", "Oliveira", "Pereira", "Queiroz", "Ribeiro", "Santos", "Teixeira"};
    private static final String[] CONVENIOS = {null, "Particular", "Saúde Fictícia", "Plano Exemplo", null};
    private static final String[] ALERGIAS = {null, null, "Dipirona", "Látex", "Lidocaína", null, "Níquel"};

    private final OperacaoDeSistema sistema;
    private final PacienteRepository pacientes;
    private final Cifrador cifrador;

    SeedDemoPacientes(OperacaoDeSistema sistema, PacienteRepository pacientes, Cifrador cifrador) {
        this.sistema = sistema;
        this.pacientes = pacientes;
        this.cifrador = cifrador;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            if (pacientes.count() > 0) {
                return null;
            }
            Instant agora = Instant.now();
            for (int i = 0; i < 40; i++) {
                boolean mulher = i % 3 != 2;
                String primeiro = mulher ? NOMES_F[i % NOMES_F.length] : NOMES_M[i % NOMES_M.length];
                String nome = primeiro + " " + SOBRENOMES[i % SOBRENOMES.length] + " " + SOBRENOMES[(i * 7 + 3)
                        % SOBRENOMES.length];
                String cpf = cpfFicticio(i);
                var dados = new Paciente.Dados(nome, null, LocalDate.of(1960 + (i * 7) % 45, 1 + i % 12, 1 + (i * 3)
                        % 28), mulher ? Sexo.FEMININO : Sexo.MASCULINO, String.format("(61) 99999-%04d", 1000 + i),
                        "paciente" + (i + 1) + "@exemplo.dermacrm.local", "70390000", "SHCS Quadra 103", String
                                .valueOf(10 + i),
                        null, "Asa Sul", "Brasília", "DF", Fototipo.values()[i % 6],
                        ALERGIAS[i % ALERGIAS.length], CONVENIOS[i % CONVENIOS.length], null,
                        "Paciente fictício da demonstração.", true, i % 2 == 0, true);
                Paciente p = new Paciente(dados, cifrador.cifrar(cpf), cifrador.hashDeBusca(cpf), agora);
                p.paraClinica(CLINICA_DEMO);
                pacientes.save(p);
            }
            log.info("Seed de demonstração: 40 pacientes fictícios");
            return null;
        });
    }

    /** CPF fictício com dígitos verificadores válidos, gerado a partir do índice. */
    static String cpfFicticio(int i) {
        String base = String.format("%09d", 123_456_000 + i * 7919);
        int[] d = new int[11];
        for (int k = 0; k < 9; k++) {
            d[k] = base.charAt(k) - '0';
        }
        d[9] = verificador(d, 9);
        d[10] = verificador(d, 10);
        StringBuilder sb = new StringBuilder();
        for (int x : d) {
            sb.append(x);
        }
        return sb.toString();
    }

    private static int verificador(int[] d, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += d[i] * (tamanho + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
