package br.com.dermacrm.agenda;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Lista de espera: inclusão, duplicidade, candidatos a um horário vago, baixa ao agendar e histórico. */
@TesteDeIntegracao
class ListaEsperaIT {

    // 15h e 9h no horário de Brasília (UTC-3).
    static final String TARDE_INICIO = "2032-05-04T18:00:00Z";
    static final String TARDE_FIM = "2032-05-04T18:30:00Z";
    static final String MANHA_INICIO = "2032-05-04T12:00:00Z";
    static final String MANHA_FIM = "2032-05-04T12:30:00Z";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    ClinicaDeTeste c;
    String derm;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
        derm = c.usuario(DERMATOLOGISTA).id().toString();
    }

    @Test
    void incluiListaERemove() throws Exception {
        var r = incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-01");
        assertThat(r).hasStatus(201).bodyJson().extractingPath("$.status").isEqualTo("ATIVA");
        assertThat(r).bodyJson().extractingPath("$.pacienteNome").asString().startsWith("Paciente Fictício");
        assertThat(r).bodyJson().extractingPath("$.profissionalNome").isEqualTo("Usuário DERMATOLOGISTA");
        String id = JsonPath.read(texto(r), "$.id");

        assertThat(texto(get("/api/v1/lista-espera", c.token(ENFERMAGEM)))).contains(id);

        assertThat(post("/api/v1/lista-espera/" + id + "/remocao", c.token(RECEPCAO))).hasStatusOk().bodyJson()
                .extractingPath("$.status").isEqualTo("REMOVIDA");
        assertThat(texto(get("/api/v1/lista-espera", c.token(RECEPCAO)))).doesNotContain(id);
        assertThat(texto(get("/api/v1/lista-espera?status=REMOVIDA", c.token(RECEPCAO)))).contains(id);
        assertThat(incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-01")).as("pode voltar depois de remover")
                .hasStatus(201);
    }

    @Test
    void duasEntradasAtivasDoMesmoPacienteParaOMesmoProfissionalDevolvem409() {
        assertThat(incluir(c.pacienteId().toString(), derm, "MANHA", "2032-05-01")).hasStatus(201);
        assertThat(incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-02")).hasStatus(409).bodyJson()
                .extractingPath("$.codigo").isEqualTo("lista-espera-duplicada");
        assertThat(incluir(c.pacienteId().toString(), null, "QUALQUER", "2032-05-01")).as("outro profissional")
                .hasStatus(
                        201);
        assertThat(incluir(c.pacienteId().toString(), null, "MANHA", "2032-05-01")).as("sem preferência de novo")
                .hasStatus(409);
    }

    @Test
    void pacienteInativoOuInexistenteDevolve422() {
        assertThat(mvc.put().uri("/api/v1/pacientes/" + c.pacienteId()).header("Authorization", "Bearer " + c.token(
                RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"nome\":\"Paciente X\",\"dataNascimento\":\"1990-01-01\",\"sexo\":\"FEMININO\","
                                + "\"telefone\":\"(61) 99999-1111\",\"ativo\":false}"))
                .hasStatusOk();
        assertThat(incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-01")).hasStatus(422).bodyJson()
                .extractingPath("$.codigo").isEqualTo("paciente-inexistente");
        assertThat(incluir(java.util.UUID.randomUUID().toString(), derm, "TARDE", "2032-05-01")).hasStatus(422);
    }

    @Test
    void profissionalQueNaoEDaClinicaDevolve422() {
        assertThat(incluir(c.pacienteId().toString(), c.usuario(RECEPCAO).id().toString(), "TARDE", "2032-05-01"))
                .hasStatus(422).bodyJson().extractingPath("$.codigo").isEqualTo("profissional-inexistente");
    }

    @Test
    void candidatosSaoOsCompativeisComOHorarioDoAgendamentoCancelado() throws Exception {
        String tarde = idDe(agendar(derm, TARDE_INICIO, TARDE_FIM));
        String manha = idDe(agendar(derm, MANHA_INICIO, MANHA_FIM));
        String daTarde = idDe(incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-01"));
        String qualquerSemPreferencia = idDe(incluir(c.pacienteId().toString(), null, "QUALQUER", "2032-05-04"));
        var outro = cenario.novaClinica(); // outra clínica nunca aparece
        incluir(outro, outro.pacienteId().toString(), outro.usuario(DERMATOLOGISTA).id().toString(), "QUALQUER",
                "2032-05-01");
        String doEnfermeiro = idDe(incluir(c.pacienteId().toString(), c.usuario(ENFERMAGEM).id().toString(), "TARDE",
                "2032-05-01"));
        String futura = idDe(incluir(c.outroPacienteId().toString(), c.usuario(ENFERMAGEM).id().toString(),
                "QUALQUER", "2032-05-05"));
        cancelar(tarde);
        cancelar(manha);

        String aTarde = texto(get("/api/v1/agendamentos/" + tarde + "/candidatos", c.token(RECEPCAO)));
        assertThat(aTarde).contains(daTarde, qualquerSemPreferencia).doesNotContain(doEnfermeiro).doesNotContain(
                futura);

        String aManha = texto(get("/api/v1/agendamentos/" + manha + "/candidatos", c.token(RECEPCAO)));
        assertThat(aManha).as("às 9 h a entrada da tarde não serve").doesNotContain(daTarde).contains(
                qualquerSemPreferencia);

        post("/api/v1/lista-espera/" + daTarde + "/remocao", c.token(RECEPCAO));
        assertThat(texto(get("/api/v1/agendamentos/" + tarde + "/candidatos", c.token(RECEPCAO)))).as(
                "removida não é candidata").doesNotContain(daTarde);
    }

    @Test
    void candidatosDeAgendamentoQueNaoFoiCanceladoDevolve422() throws Exception {
        String id = idDe(agendar(derm, TARDE_INICIO, TARDE_FIM));
        assertThat(get("/api/v1/agendamentos/" + id + "/candidatos", c.token(RECEPCAO))).hasStatus(422).bodyJson()
                .extractingPath("$.codigo").isEqualTo("agendamento-nao-cancelado");
    }

    @Test
    void enfermagemVeOTelefoneMascaradoERecepcaoVeInteiro() throws Exception {
        incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-01");
        assertThat(texto(get("/api/v1/lista-espera", c.token(ENFERMAGEM)))).contains("(**) *****-0000").doesNotContain(
                "99999-0000");
        assertThat(texto(get("/api/v1/lista-espera", c.token(RECEPCAO)))).contains("(61) 99999-0000");
    }

    @Test
    void lembreteForaDeUmaAteCentoESessentaEOitoHorasDevolve422() {
        for (String valor : new String[]{"0", "169", "24,500", "24,0"}) {
            assertThat(mvc.put().uri("/api/v1/parametros/agenda.lembretes-horas").header("Authorization", "Bearer " + c
                    .token(ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON).content("{\"valor\":\"" + valor
                            + "\"}"))
                    .as(valor).hasStatus(422);
        }
        assertThat(mvc.put().uri("/api/v1/parametros/agenda.lembretes-horas").header("Authorization", "Bearer " + c
                .token(ADMINISTRADOR)).contentType(MediaType.APPLICATION_JSON).content("{\"valor\":\"168,24,2\"}"))
                .hasStatusOk();
    }

    @Test
    void semNinguemNaListaOsCandidatosVemVazios() throws Exception {
        String id = idDe(agendar(derm, TARDE_INICIO, TARDE_FIM));
        cancelar(id);
        assertThat(get("/api/v1/agendamentos/" + id + "/candidatos", c.token(DERMATOLOGISTA))).hasStatusOk().bodyJson()
                .extractingPath("$").asArray().isEmpty();
    }

    @Test
    void agendarQuemEstavaNaListaMarcaAEntradaComoAtendida() throws Exception {
        String entrada = idDe(incluir(c.pacienteId().toString(), derm, "TARDE", "2032-05-01"));
        String outraManha = idDe(incluir(c.pacienteId().toString(), c.usuario(ENFERMAGEM).id().toString(), "MANHA",
                "2032-05-01"));

        assertThat(agendar(derm, TARDE_INICIO, TARDE_FIM)).hasStatus(201);

        assertThat(texto(get("/api/v1/lista-espera?status=ATENDIDA", c.token(RECEPCAO)))).contains(entrada);
        assertThat(texto(get("/api/v1/lista-espera", c.token(RECEPCAO))))
                .as("a outra entrada não serve para este horário")
                .doesNotContain(entrada).contains(outraManha);
        assertThat(post("/api/v1/lista-espera/" + entrada + "/remocao", c.token(RECEPCAO))).as(
                "atendida não pode ser removida").hasStatus(422);
    }

    @Test
    void historicoDaAgendaTrazTudoDoMaisRecenteAoMaisAntigo() throws Exception {
        String realizado = idDe(agendar(derm, "2032-06-01T13:00:00Z", "2032-06-01T13:30:00Z"));
        status(realizado, "CONFIRMADO");
        status(realizado, "EM_ATENDIMENTO");
        status(realizado, "REALIZADO");
        String faltou = idDe(agendar(derm, "2032-06-02T13:00:00Z", "2032-06-02T13:30:00Z"));
        status(faltou, "FALTOU");
        String cancelado = idDe(agendar(derm, "2032-06-03T13:00:00Z", "2032-06-03T13:30:00Z"));
        cancelar(cancelado);

        var r = get("/api/v1/pacientes/" + c.pacienteId() + "/historico-agenda", c.token(RECEPCAO));
        assertThat(r).hasStatusOk();
        List<String> status = JsonPath.read(texto(r), "$[*].status");
        assertThat(status).as("o AGENDADO de 2031 é o do cenário").containsExactly("CANCELADO", "FALTOU", "REALIZADO",
                "AGENDADO");
        assertThat(JsonPath.<String>read(texto(r), "$[0].profissionalNome")).isEqualTo("Usuário DERMATOLOGISTA");
        assertThat(texto(r)).as("sem observações livres").doesNotContain("observacoes");
    }

    @Test
    void historicoDePacienteSemAgendamentoVemVazioEDeIdDesconhecidoDa404() {
        assertThat(get("/api/v1/pacientes/" + c.outroPacienteId() + "/historico-agenda", c.token(RECEPCAO)))
                .hasStatusOk().bodyJson().extractingPath("$").asArray().isEmpty();
        assertThat(get("/api/v1/pacientes/" + java.util.UUID.randomUUID() + "/historico-agenda", c.token(RECEPCAO)))
                .hasStatus(404);
    }

    private MvcTestResult incluir(String paciente, String profissional, String periodo, String aPartirDe) {
        return incluir(c, paciente, profissional, periodo, aPartirDe);
    }

    private MvcTestResult incluir(ClinicaDeTeste clinica, String paciente, String profissional, String periodo,
            String aPartirDe) {
        String corpo = "{\"pacienteId\":\"" + paciente + "\"," + (profissional == null
                ? ""
                : "\"profissionalId\":\"" + profissional + "\",") + "\"periodo\":\"" + periodo + "\",\"aPartirDe\":\""
                + aPartirDe + "\"}";
        return mvc.post().uri("/api/v1/lista-espera").header("Authorization", "Bearer " + clinica.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private MvcTestResult agendar(String profissional, String inicio, String fim) {
        String corpo = "{\"pacienteId\":\"" + c.pacienteId() + "\",\"profissionalId\":\"" + profissional
                + "\",\"salaId\":\"" + c.salaId() + "\",\"tipo\":\"CONSULTA\",\"inicio\":\"" + inicio
                + "\",\"fim\":\"" + fim + "\"}";
        return mvc.post().uri("/api/v1/agendamentos").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private void cancelar(String id) {
        assertThat(status(id, "CANCELADO")).hasStatusOk();
    }

    private MvcTestResult status(String id, String novo) {
        return post("/api/v1/agendamentos/" + id + "/status", "{\"status\":\"" + novo + "\"}", c.token(RECEPCAO));
    }

    private MvcTestResult post(String uri, String token) {
        return mvc.post().uri(uri).header("Authorization", "Bearer " + token).exchange();
    }

    private MvcTestResult post(String uri, String corpo, String token) {
        return mvc.post().uri(uri).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(corpo).exchange();
    }

    private MvcTestResult get(String uri, String token) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + token).exchange();
    }

    private static String idDe(MvcTestResult r) throws Exception {
        return JsonPath.read(texto(r), "$.id");
    }

    private static String texto(MvcTestResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
