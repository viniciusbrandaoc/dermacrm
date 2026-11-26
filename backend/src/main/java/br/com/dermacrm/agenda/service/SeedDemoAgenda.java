package br.com.dermacrm.agenda.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.domain.TipoAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import br.com.dermacrm.pacientes.PacientesApi;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Agenda de duas semanas para a demo (semana atual e a próxima, de segunda a sexta), sem conflitos:
 * cada profissional na sua sala; procedimentos de laser na sala de laser com o equipamento.
 */
@Component
@Profile("demo")
@Order(30)
class SeedDemoAgenda implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDemoAgenda.class);
    static final UUID CLINICA_DEMO = UUID.fromString("00000000-0000-4000-8000-000000000001");
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    /** Horários de cada dia: início, duração em minutos e tipo. */
    private static final Object[][] GRADE = {{"08:00", 30, TipoAgendamento.CONSULTA}, {"09:00", 30,
            TipoAgendamento.RETORNO}, {"10:00", 60, TipoAgendamento.PROCEDIMENTO},
            {"11:30", 30,
                    TipoAgendamento.CONSULTA},
            {"14:00", 30, TipoAgendamento.CONSULTA}, {"15:00", 45,
                    TipoAgendamento.PROCEDIMENTO},
            {"16:30", 30, TipoAgendamento.RETORNO}};

    private final OperacaoDeSistema sistema;
    private final AgendamentoRepository agendamentos;
    private final AdministracaoApi administracao;
    private final PacientesApi pacientes;

    SeedDemoAgenda(OperacaoDeSistema sistema, AgendamentoRepository agendamentos, AdministracaoApi administracao,
            PacientesApi pacientes) {
        this.sistema = sistema;
        this.agendamentos = agendamentos;
        this.administracao = administracao;
        this.pacientes = pacientes;
    }

    @Override
    public void run(ApplicationArguments args) {
        sistema.comoClinica(CLINICA_DEMO, () -> {
            if (agendamentos.count() > 0) {
                return null;
            }
            var profissionais = administracao.profissionais();
            var salas = administracao.salas().stream().filter(s -> s.tipo().equals("CONSULTORIO")).toList();
            var laser = administracao.salas().stream().filter(s -> s.nome().contains("Laser")).findFirst();
            var equipamentoLaser = administracao.equipamentos().stream().filter(e -> e.tipo().equals("LASER"))
                    .findFirst();
            List<PacientesApi.PacienteResumo> lista = pacientes.ativos(40);
            if (profissionais.isEmpty() || salas.isEmpty() || lista.isEmpty()) {
                return null;
            }
            LocalDate hoje = LocalDate.now(FUSO);
            LocalDate segunda = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            Instant agora = Instant.now();
            int n = 0;
            for (int dia = 0; dia < 12; dia++) {
                LocalDate data = segunda.plusDays(dia);
                if (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    continue;
                }
                for (int p = 0; p < Math.min(profissionais.size(), salas.size()); p++) {
                    for (int h = 0; h < GRADE.length; h++) {
                        if ((dia + p + h) % 4 == 3) {
                            continue; // deixa horários livres na agenda
                        }
                        var tipo = (TipoAgendamento) GRADE[h][2];
                        Instant inicio = data.atTime(LocalTime.parse((String) GRADE[h][0])).plusMinutes(p * 10L)
                                .atZone(FUSO).toInstant();
                        Instant fim = inicio.plusSeconds(60L * (Integer) GRADE[h][1]);
                        boolean comLaser = tipo == TipoAgendamento.PROCEDIMENTO && p == 0 && laser.isPresent()
                                && equipamentoLaser.isPresent();
                        UUID sala = comLaser ? laser.get().id() : salas.get(p).id();
                        UUID equipamento = comLaser ? equipamentoLaser.get().id() : null;
                        var a = new Agendamento(lista.get(n % lista.size()).id(), profissionais.get(p).id(), sala,
                                equipamento, tipo, inicio, fim, comLaser ? "Sessão de laser fracionado." : null);
                        a.paraClinica(CLINICA_DEMO);
                        avancarStatus(a, inicio, agora, n);
                        agendamentos.save(a);
                        n++;
                    }
                }
            }
            log.info("Seed de demonstração: {} agendamentos em duas semanas", n);
            return null;
        });
    }

    /** Passado: realizado (ou falta, 1 em 8). Futuro: confirmado ou só agendado. */
    private static void avancarStatus(Agendamento a, Instant inicio, Instant agora, int n) {
        if (inicio.isBefore(agora)) {
            if (n % 8 == 5) {
                a.mudarStatus(StatusAgendamento.FALTOU, null);
            } else {
                a.mudarStatus(StatusAgendamento.CONFIRMADO, null);
                a.mudarStatus(StatusAgendamento.EM_ATENDIMENTO, null);
                a.mudarStatus(StatusAgendamento.REALIZADO, null);
            }
        } else if (n % 3 != 0) {
            a.mudarStatus(StatusAgendamento.CONFIRMADO, null);
        }
    }
}
