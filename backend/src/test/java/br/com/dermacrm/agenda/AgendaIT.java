package br.com.dermacrm.agenda;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Fluxo 5.1 sem pacote: agendar, conflitos, concorrência, status, remarcação e eventos pelo Outbox. */
@TesteDeIntegracao
class AgendaIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    JdbcTemplate jdbc;

    ClinicaDeTeste c;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
    }

    @Test
    void agendaComNomesEGravaOEventoNoOutbox() throws Exception {
        var r = agendar(c.usuario(DERMATOLOGISTA).id().toString(), c.salaId().toString(), null,
                "2032-03-01T13:00:00Z", "2032-03-01T13:30:00Z");
        assertThat(r).hasStatus(201).bodyJson().extractingPath("$.status").isEqualTo("AGENDADO");
        assertThat(r).bodyJson().extractingPath("$.pacienteNome").asString().startsWith("Paciente Fictício");
        assertThat(r).bodyJson().extractingPath("$.profissionalNome").isEqualTo("Usuário DERMATOLOGISTA");
        assertThat(r).bodyJson().extractingPath("$.proximos").asArray().contains("CONFIRMADO", "CANCELADO");
        String id = JsonPath.read(texto(r), "$.id");
        Integer eventos = jdbc.queryForObject(
                "select count(distinct serialized_event) from event_publication where event_type like '%AgendamentoCriado' and serialized_event like ?",
                Integer.class, "%" + id + "%");
        assertThat(eventos).as("evento gravado na mesma transação (Outbox)").isEqualTo(1);
    }

    @Test
    void conflitoDeProfissionalSalaEEquipamentoDevolve409() {
        String derm = c.usuario(DERMATOLOGISTA).id().toString();
        String enf = c.usuario(ENFERMAGEM).id().toString();
        assertThat(agendar(derm, c.salaId().toString(), c.equipamentoId().toString(), "2032-03-02T13:00:00Z",
                "2032-03-02T14:00:00Z")).hasStatus(201);
        assertThat(agendar(derm, c.salaId().toString(), null, "2032-03-02T13:30:00Z", "2032-03-02T14:30:00Z"))
                .hasStatus(409).bodyJson().extractingPath("$.codigo").isEqualTo("profissional-ocupado");
        assertThat(agendar(enf, c.salaId().toString(), null, "2032-03-02T13:45:00Z", "2032-03-02T14:15:00Z"))
                .hasStatus(409).bodyJson().extractingPath("$.codigo").isEqualTo("sala-ocupada");
        assertThat(agendar(enf, novaSala(), c.equipamentoId().toString(), "2032-03-02T13:15:00Z",
                "2032-03-02T13:45:00Z")).hasStatus(409).bodyJson().extractingPath("$.codigo").isEqualTo(
                        "equipamento-ocupado");
        assertThat(agendar(derm, c.salaId().toString(), null, "2032-03-02T14:00:00Z", "2032-03-02T14:30:00Z"))
                .as("encostar no fim do anterior não é conflito").hasStatus(201);
    }

    @Test
    void duasReservasSimultaneasNoMesmoHorarioResultamEmUmaSo() throws Exception {
        var pronto = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(4);
        Callable<Integer> tarefa = () -> {
            pronto.await();
            return agendar(c.usuario(DERMATOLOGISTA).id().toString(), c.salaId().toString(), null,
                    "2032-03-03T13:00:00Z", "2032-03-03T13:30:00Z").getResponse().getStatus();
        };
        var futuros = List.of(pool.submit(tarefa), pool.submit(tarefa), pool.submit(tarefa), pool.submit(tarefa));
        pronto.countDown();
        List<Integer> status = new java.util.ArrayList<>();
        for (var f : futuros) {
            status.add(f.get());
        }
        pool.shutdown();
        assertThat(status).as("status recebidos: %s", status).filteredOn(s -> s == 201).hasSize(1);
        assertThat(status).as("status recebidos: %s", status).filteredOn(s -> s == 409).hasSize(3);
    }

    @Test
    void transicoesDeStatusECancelamentoLiberaOHorario() throws Exception {
        String derm = c.usuario(DERMATOLOGISTA).id().toString();
        String id = JsonPath.read(texto(agendar(derm, c.salaId().toString(), null, "2032-03-04T13:00:00Z",
                "2032-03-04T13:30:00Z")), "$.id");
        assertThat(status(id, "REALIZADO")).as("pular etapas").hasStatus(422);
        assertThat(status(id, "CONFIRMADO")).hasStatusOk().bodyJson().extractingPath("$.status").isEqualTo(
                "CONFIRMADO");
        var cancelado = mvc.post().uri("/api/v1/agendamentos/" + id + "/status").header("Authorization", "Bearer " + c
                .token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"status\":\"CANCELADO\",\"motivo\":\"Paciente pediu\"}")
                .exchange();
        assertThat(cancelado).hasStatusOk().bodyJson().extractingPath("$.motivoCancelamento").isEqualTo(
                "Paciente pediu");
        assertThat(status(id, "CONFIRMADO")).as("cancelado é final").hasStatus(422);
        assertThat(agendar(derm, c.salaId().toString(), null, "2032-03-04T13:00:00Z", "2032-03-04T13:30:00Z")).as(
                "horário liberado").hasStatus(201);
    }

    @Test
    void remarcarExigeAVersaoAtualEVoltaParaAgendado() throws Exception {
        String derm = c.usuario(DERMATOLOGISTA).id().toString();
        String id = JsonPath.read(texto(agendar(derm, c.salaId().toString(), null, "2032-03-05T13:00:00Z",
                "2032-03-05T13:30:00Z")), "$.id");
        var confirmado = status(id, "CONFIRMADO");
        int versao = JsonPath.read(texto(confirmado), "$.versao");
        assertThat(alterar(id, versao - 1, derm, "2032-03-05T15:00:00Z", "2032-03-05T15:30:00Z")).as(
                "versão antiga").hasStatus(409).bodyJson().extractingPath("$.codigo").isEqualTo("versao-desatualizada");
        var remarcado = alterar(id, versao, derm, "2032-03-05T15:00:00Z", "2032-03-05T15:30:00Z");
        assertThat(remarcado).hasStatusOk().bodyJson().extractingPath("$.status").isEqualTo("AGENDADO");
        assertThat(remarcado).bodyJson().extractingPath("$.inicio").isEqualTo("2032-03-05T15:00:00Z");
        Integer eventos = jdbc.queryForObject(
                "select count(distinct serialized_event) from event_publication where event_type like '%AgendamentoRemarcado' and serialized_event like ?",
                Integer.class, "%" + id + "%");
        assertThat(eventos).isEqualTo(1);
    }

    @Test
    void regrasDeHorarioEReferencias() {
        String derm = c.usuario(DERMATOLOGISTA).id().toString();
        assertThat(agendar(derm, c.salaId().toString(), null, "2032-03-06T14:00:00Z", "2032-03-06T13:00:00Z"))
                .hasStatus(422);
        assertThat(agendar(c.usuario(RECEPCAO).id().toString(), c.salaId().toString(), null, "2032-03-06T13:00:00Z",
                "2032-03-06T13:30:00Z")).as("recepção não é profissional de saúde").hasStatus(422).bodyJson()
                .extractingPath("$.codigo").isEqualTo("profissional-inexistente");
        ClinicaDeTeste outra = cenario.novaClinica();
        assertThat(agendar(derm, outra.salaId().toString(), null, "2032-03-06T13:00:00Z", "2032-03-06T13:30:00Z"))
                .as("sala de outra clínica").hasStatus(422);
    }

    @Test
    void listaDoPeriodoFiltraEOutraClinicaNaoVe() throws Exception {
        String derm = c.usuario(DERMATOLOGISTA).id().toString();
        String id = JsonPath.read(texto(agendar(derm, c.salaId().toString(), null, "2032-03-09T13:00:00Z",
                "2032-03-09T13:30:00Z")), "$.id");
        String lista = texto(get("/api/v1/agendamentos?inicio=2032-03-09T00:00:00Z&fim=2032-03-10T00:00:00Z"
                + "&profissionalId=" + derm, c.token(RECEPCAO)));
        assertThat(lista).contains(id);
        assertThat(texto(get("/api/v1/agendamentos?inicio=2032-03-09T00:00:00Z&fim=2032-03-10T00:00:00Z"
                + "&profissionalId=" + c.usuario(ENFERMAGEM).id(), c.token(RECEPCAO)))).doesNotContain(id);
        ClinicaDeTeste outra = cenario.novaClinica();
        assertThat(get("/api/v1/agendamentos/" + id, outra.token(RECEPCAO))).hasStatus(404);
        assertThat(texto(get("/api/v1/agendamentos?inicio=2032-03-09T00:00:00Z&fim=2032-03-10T00:00:00Z", outra
                .token(RECEPCAO)))).doesNotContain(id);
        assertThat(get("/api/v1/agendamentos?inicio=2032-03-09T00:00:00Z&fim=2032-06-10T00:00:00Z", c.token(
                RECEPCAO))).as("janela máxima").hasStatus(422);
    }

    @Test
    void recursosTrazemSoProfissionaisDeSaude() throws Exception {
        String r = texto(get("/api/v1/agenda/recursos", c.token(RECEPCAO)));
        assertThat(r).contains(c.usuario(DERMATOLOGISTA).id().toString()).contains(c.usuario(ENFERMAGEM).id()
                .toString()).doesNotContain(c.usuario(RECEPCAO).id().toString()).contains(c.salaId().toString());
    }

    private String novaSala() {
        var r = mvc.post().uri("/api/v1/salas").header("Authorization", "Bearer " + c.token(ADMINISTRADOR)).contentType(
                MediaType.APPLICATION_JSON).content(
                        "{\"unidadeId\":\"" + c.unidadeId()
                                + "\",\"nome\":\"Sala B\",\"tipo\":\"PROCEDIMENTO\"}")
                .exchange();
        try {
            return JsonPath.read(texto(r), "$.id");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private MvcTestResult agendar(String profissional, String sala, String equipamento, String inicio, String fim) {
        String corpo = "{\"pacienteId\":\"" + c.pacienteId() + "\",\"profissionalId\":\"" + profissional
                + "\",\"salaId\":\"" + sala + "\"," + (equipamento == null
                        ? ""
                        : "\"equipamentoId\":\"" + equipamento
                                + "\",")
                + "\"tipo\":\"CONSULTA\",\"inicio\":\"" + inicio + "\",\"fim\":\"" + fim + "\"}";
        return mvc.post().uri("/api/v1/agendamentos").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private MvcTestResult alterar(String id, int versao, String profissional, String inicio, String fim) {
        String corpo = "{\"versao\":" + versao + ",\"profissionalId\":\"" + profissional + "\",\"salaId\":\"" + c
                .salaId() + "\",\"tipo\":\"RETORNO\",\"inicio\":\"" + inicio + "\",\"fim\":\"" + fim + "\"}";
        return mvc.put().uri("/api/v1/agendamentos/" + id).header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private MvcTestResult status(String id, String novo) {
        return mvc.post().uri("/api/v1/agendamentos/" + id + "/status").header("Authorization", "Bearer " + c.token(
                RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + novo + "\"}").exchange();
    }

    private MvcTestResult get(String uri, String token) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + token).exchange();
    }

    private static String texto(MvcTestResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
