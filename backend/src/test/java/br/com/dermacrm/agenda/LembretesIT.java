package br.com.dermacrm.agenda;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.ADMINISTRADOR;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.agenda.domain.Agendamento;
import br.com.dermacrm.agenda.domain.StatusAgendamento;
import br.com.dermacrm.agenda.domain.TipoAgendamento;
import br.com.dermacrm.agenda.repository.AgendamentoRepository;
import br.com.dermacrm.agenda.service.LembretesAgendados;
import br.com.dermacrm.agenda.service.LembretesService;
import br.com.dermacrm.compartilhado.seguranca.OperacaoDeSistema;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Lembretes de 24 h e 2 h: um evento por agendamento e antecedência, só para quem ainda vai ao atendimento. */
@TesteDeIntegracao
class LembretesIT {

    @Autowired
    LembretesService lembretes;

    @Autowired
    LembretesAgendados agendador;

    @Autowired
    Cenario cenario;

    @Autowired
    OperacaoDeSistema sistema;

    @Autowired
    AgendamentoRepository agendamentos;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MockMvcTester mvc;

    ClinicaDeTeste c;
    Instant agora;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
        agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    @Test
    void confirmadoA24hGeraUmUnicoLembreteMesmoRodandoDuasVezes() {
        UUID id = agendar(c, agora.plus(Duration.ofHours(24)), StatusAgendamento.CONFIRMADO);

        lembretes.emitirDevidos(agora);
        lembretes.emitirDevidos(agora);

        assertThat(eventos(id, 24)).isEqualTo(1);
        assertThat(eventos(id, 2)).isZero();
        assertThat(registrados(id)).isEqualTo(1);
    }

    @Test
    void agendadoA2hGeraSoOLembreteDe2h() {
        UUID id = agendar(c, agora.plus(Duration.ofHours(2)), StatusAgendamento.AGENDADO);

        lembretes.emitirDevidos(agora);
        lembretes.emitirDevidos(agora);

        assertThat(eventos(id, 2)).isEqualTo(1);
        assertThat(eventos(id, 24)).as("agendado em cima da hora não recebe o de 24 h atrasado").isZero();
    }

    @Test
    void ordemDasFaixasUmAgendamentoDeVinteHorasRecebeOde24hEDepoisOde2h() {
        UUID id = agendar(c, agora.plus(Duration.ofHours(20)), StatusAgendamento.CONFIRMADO);

        lembretes.emitirDevidos(agora);
        assertThat(eventos(id, 24)).isEqualTo(1);
        assertThat(eventos(id, 2)).isZero();

        lembretes.emitirDevidos(agora.plus(Duration.ofHours(18)).plusSeconds(1));
        assertThat(eventos(id, 24)).as("não repete").isEqualTo(1);
        assertThat(eventos(id, 2)).isEqualTo(1);
    }

    @Test
    void foraDaJanelaNaoGeraLembrete() {
        UUID longe = agendar(c, agora.plus(Duration.ofHours(30)), StatusAgendamento.CONFIRMADO);
        UUID passado = agendar(c, agora.minus(Duration.ofMinutes(10)), StatusAgendamento.CONFIRMADO);

        lembretes.emitirDevidos(agora);

        assertThat(registrados(longe)).isZero();
        assertThat(registrados(passado)).isZero();
    }

    @Test
    void canceladoFaltouERealizadoNaoGeramLembrete() {
        UUID cancelado = agendar(c, agora.plus(Duration.ofHours(3)), StatusAgendamento.CANCELADO);
        UUID faltou = agendar(c, agora.plus(Duration.ofHours(4)), StatusAgendamento.FALTOU);
        UUID realizado = agendar(c, agora.plus(Duration.ofHours(5)), StatusAgendamento.REALIZADO);

        lembretes.emitirDevidos(agora);

        for (UUID id : List.of(cancelado, faltou, realizado)) {
            assertThat(registrados(id)).as("lembretes de %s", id).isZero();
            assertThat(eventosDoAgendamento(id)).isZero();
        }
    }

    @Test
    void remarcarLiberaLembreteParaOHorarioNovoSemRepetirOAntigo() {
        Instant antigo = agora.plus(Duration.ofHours(24));
        UUID id = agendar(c, antigo, StatusAgendamento.CONFIRMADO);
        lembretes.emitirDevidos(agora);
        assertThat(eventos(id, 24)).isEqualTo(1);

        Instant novo = agora.plus(Duration.ofHours(23));
        sistema.comoClinica(c.id(), () -> {
            agendamentos.findById(id).orElseThrow().alterar(c.usuario(DERMATOLOGISTA).id(), c.salaId(), null,
                    TipoAgendamento.CONSULTA, novo, novo.plusSeconds(1800), null);
            return null;
        });

        lembretes.emitirDevidos(agora);
        lembretes.emitirDevidos(agora);

        assertThat(eventos(id, 24)).as("um para o horário antigo e um para o novo").isEqualTo(2);
        assertThat(registrados(id)).isEqualTo(2);
    }

    @Test
    void duasExecucoesSimultaneasEmitemUmSoEvento() throws Exception {
        UUID id = agendar(c, agora.plus(Duration.ofHours(24)), StatusAgendamento.CONFIRMADO);
        var largada = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(4);
        Callable<Integer> tarefa = () -> {
            largada.await();
            return lembretes.emitirDevidos(agora);
        };
        var futuros = List.of(pool.submit(tarefa), pool.submit(tarefa), pool.submit(tarefa), pool.submit(tarefa));
        largada.countDown();
        for (var f : futuros) {
            f.get();
        }
        pool.shutdown();

        assertThat(eventos(id, 24)).isEqualTo(1);
        assertThat(registrados(id)).isEqualTo(1);
    }

    @Test
    void cadaClinicaUsaSuasAntecedenciasEUmaNuncaGeraComDadoDaOutra() {
        ClinicaDeTeste b = cenario.novaClinica();
        // A clínica B só quer lembrete de 1 hora.
        assertThat(mvc.put().uri("/api/v1/parametros/agenda.lembretes-horas").header("Authorization", "Bearer " + b
                .token(ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON).content("{\"valor\":\"1\"}"))
                .hasStatusOk();
        UUID daA = agendar(c, agora.plus(Duration.ofHours(24)), StatusAgendamento.CONFIRMADO);
        UUID daB = agendar(b, agora.plus(Duration.ofHours(24)), StatusAgendamento.CONFIRMADO);
        UUID daBEmUmaHora = agendar(b, agora.plus(Duration.ofMinutes(50)), StatusAgendamento.CONFIRMADO);

        lembretes.emitirDevidos(agora);

        assertThat(eventos(daA, 24)).isEqualTo(1);
        assertThat(eventosDoAgendamento(daB)).as("B não tem antecedência de 24 h").isZero();
        assertThat(eventos(daBEmUmaHora, 1)).isEqualTo(1);
        assertThat(clinicasDosEventos(daA)).containsOnly(c.id().toString());
        assertThat(clinicasDosEventos(daBEmUmaHora)).containsOnly(b.id().toString());
    }

    @Test
    void tarefaAgendadaRespeitaATravaDoShedlock() {
        UUID id = agendar(c, Instant.now().plus(Duration.ofHours(23)), StatusAgendamento.CONFIRMADO);
        jdbc.update("insert into shedlock (name, lock_until, locked_at, locked_by) values "
                + "('agenda.lembretes', timezone('utc', now()) + interval '1 hour', timezone('utc', now()), 'outra-instancia') on conflict (name) do update set lock_until = excluded.lock_until");

        assertThat(org.springframework.aop.support.AopUtils.isAopProxy(agendador)).as("tarefa com trava").isTrue();
        agendador.executar();
        assertThat(registrados(id)).as("outra instância segura a trava").isZero();

        // Libera vencendo a trava (apagar a linha confunde o cache do ShedLock, que já a conhece).
        jdbc.update("update shedlock set lock_until = timezone('utc', now()) - interval '1 minute' "
                + "where name = 'agenda.lembretes'");
        agendador.executar();
        assertThat(eventos(id, 24)).as("depois de liberar").isEqualTo(1);

        agendador.executar();
        assertThat(eventos(id, 24)).as("segunda chamada seguida é barrada ou não repete").isEqualTo(1);
    }

    private UUID agendar(ClinicaDeTeste clinica, Instant inicio, StatusAgendamento alvo) {
        return sistema.comoClinica(clinica.id(), () -> {
            var a = new Agendamento(clinica.pacienteId(), clinica.usuario(DERMATOLOGISTA).id(), clinica.salaId(), null,
                    TipoAgendamento.CONSULTA, inicio, inicio.plusSeconds(1800), null);
            a.paraClinica(clinica.id());
            for (var passo : caminho(alvo)) {
                a.mudarStatus(passo, null);
            }
            return agendamentos.saveAndFlush(a).getId();
        });
    }

    private static List<StatusAgendamento> caminho(StatusAgendamento alvo) {
        return switch (alvo) {
            case AGENDADO -> List.of();
            case CONFIRMADO -> List.of(StatusAgendamento.CONFIRMADO);
            case REALIZADO -> List.of(StatusAgendamento.EM_ATENDIMENTO, StatusAgendamento.REALIZADO);
            default -> List.of(alvo);
        };
    }

    private int eventos(UUID agendamentoId, int horas) {
        return jdbc.queryForObject(
                "select count(distinct serialized_event) from event_publication where event_type like '%LembreteDevido' "
                        + "and serialized_event like ? and serialized_event like ?",
                Integer.class, "%" + agendamentoId + "%",
                "%\"antecedenciaHoras\":" + horas + "}%");
    }

    private int eventosDoAgendamento(UUID agendamentoId) {
        return jdbc.queryForObject(
                "select count(distinct serialized_event) from event_publication where event_type like '%LembreteDevido' "
                        + "and serialized_event like ?",
                Integer.class, "%" + agendamentoId + "%");
    }

    private int registrados(UUID agendamentoId) {
        return jdbc.queryForObject("select count(*) from lembrete_emitido where agendamento_id = ?", Integer.class,
                agendamentoId);
    }

    private List<String> clinicasDosEventos(UUID agendamentoId) {
        return jdbc.queryForList("select distinct serialized_event::json ->> 'clinicaId' from event_publication where "
                + "event_type like '%LembreteDevido' and serialized_event like ?", String.class,
                "%" + agendamentoId
                        + "%");
    }
}
