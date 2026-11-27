package br.com.dermacrm.prontuario;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import br.com.dermacrm.prontuario.adapter.ArmazenamentoDeArquivos;
import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.exif.GpsDirectory;
import com.jayway.jsonpath.JsonPath;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Critérios da fase 3: auditoria de toda leitura, EXIF removido, URL de 5 minutos, 403 fora da clínica. */
@TesteDeIntegracao
class ProntuarioIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ArmazenamentoDeArquivos arquivos;

    @Autowired
    br.com.dermacrm.compartilhado.seguranca.EmissorDeToken emissor;

    ClinicaDeTeste c;

    @BeforeEach
    void preparar() {
        c = cenario.novaClinica();
    }

    @Test
    void todaLeituraDoProntuarioGravaLogAcesso() throws Exception {
        int antes = acessos("prontuario", "LEITURA");
        var r = get("/api/v1/pacientes/" + c.pacienteId() + "/prontuario", DERMATOLOGISTA);
        assertThat(r).hasStatusOk().bodyJson().extractingPath("$.limitado").isEqualTo(false);
        assertThat(r).bodyJson().extractingPath("$.evolucoes[0].hipoteseCid").isEqualTo("L70.0");
        assertThat(r).bodyJson().extractingPath("$.lesoes[0].regiao").isEqualTo("Tórax");
        assertThat(acessos("prontuario", "LEITURA")).isEqualTo(antes + 1);
        assertThat(r).headers().hasValue("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate");
        Integer doUsuario = jdbc.queryForObject("select count(*) from log_acesso where paciente_id = ? and"
                + " usuario_id = ? and recurso = 'prontuario'", Integer.class, c.pacienteId(),
                c.usuario(
                        DERMATOLOGISTA).id());
        assertThat(doUsuario).isEqualTo(1);

        get("/api/v1/lesoes/" + c.lesaoId() + "/fotos", ENFERMAGEM);
        assertThat(acessos("foto", "LEITURA")).isEqualTo(1);
    }

    @Test
    void enfermagemVeSoALeituraLimitada() throws Exception {
        var r = get("/api/v1/pacientes/" + c.pacienteId() + "/prontuario", ENFERMAGEM);
        assertThat(r).hasStatusOk().bodyJson().extractingPath("$.limitado").isEqualTo(true);
        String corpo = texto(r);
        assertThat((Object) JsonPath.read(corpo, "$.evolucoes")).isNull();
        assertThat((Object) JsonPath.read(corpo, "$.anamnese")).isNull();
        assertThat(corpo).doesNotContain("Queixa de teste").as("descrição é texto livre do médico").doesNotContain(
                "Nevo de teste").contains("Tórax");
        assertThat(acessos("prontuario", "LEITURA")).isEqualTo(1);
    }

    @Test
    void recepcaoFinanceiroEAdministradorRecebem403EmTodoEndpointClinico() {
        String[] leituras = {"/api/v1/pacientes/" + c.pacienteId() + "/prontuario", "/api/v1/lesoes/" + c.lesaoId()
                + "/fotos"};
        for (Perfil p : List.of(RECEPCAO, FINANCEIRO, ADMINISTRADOR)) {
            for (String uri : leituras) {
                assertThat(get(uri, p)).as("%s em %s", p, uri).hasStatus(403);
            }
            assertThat(enviarFoto(c, p, ImagensDeTeste.jpeg(20, 20))).as("%s enviando foto", p).hasStatus(403);
        }
        assertThat(acessos("prontuario", "LEITURA")).as("negado não chega a ler").isZero();
    }

    @Test
    void outraClinicaNaoVeNemPelaUrl() {
        ClinicaDeTeste outra = cenario.novaClinica();
        assertThat(get("/api/v1/pacientes/" + c.pacienteId() + "/prontuario", outra, DERMATOLOGISTA)).hasStatus(404);
        assertThat(get("/api/v1/lesoes/" + c.lesaoId() + "/fotos", outra, DERMATOLOGISTA)).hasStatus(404);
        assertThat(mvc.post().uri("/api/v1/evolucoes/" + c.evolucaoId() + "/assinatura").header("Authorization",
                "Bearer " + outra.token(DERMATOLOGISTA)).exchange()).hasStatus(404);
        assertThat(enviarFoto(c, outra, DERMATOLOGISTA, ImagensDeTeste.jpeg(20, 20))).hasStatus(404);
    }

    @Test
    void fotoChegaAoBucketSemExifEComUrlDeCincoMinutos() throws Exception {
        var r = enviarFoto(c, DERMATOLOGISTA, ImagensDeTeste.jpegComExif(60, 30, 6));
        assertThat(r).hasStatus(201).bodyJson().extractingPath("$.largura").isEqualTo(30);
        String url = JsonPath.read(texto(r), "$.url");
        assertThat(url).contains("X-Amz-Expires=300").contains("X-Amz-Signature=");

        String chave = jdbc.queryForObject("select chave from foto_clinica where lesao_id = ?", String.class, c
                .lesaoId());
        assertThat(chave).startsWith("clinicas/" + c.id() + "/pacientes/" + c.pacienteId() + "/fotos/");
        byte[] gravado = arquivos.ler(chave);
        assertThat(ImageMetadataReader.readMetadata(new ByteArrayInputStream(gravado)).getFirstDirectoryOfType(
                GpsDirectory.class)).as("sem GPS no bucket").isNull();

        var http = HttpClient.newHttpClient();
        var assinada = http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers
                .ofByteArray());
        assertThat(assinada.statusCode()).isEqualTo(200);
        assertThat(assinada.body()).isEqualTo(gravado);
        String semAssinatura = url.substring(0, url.indexOf('?'));
        assertThat(http.send(HttpRequest.newBuilder(URI.create(semAssinatura)).build(), HttpResponse.BodyHandlers
                .discarding()).statusCode()).as("bucket privado").isEqualTo(403);
        assertThat(acessos("foto", "CRIACAO")).isEqualTo(1);
    }

    @Test
    void enfermagemEnviaFotoMasNaoEscreveEvolucao() {
        assertThat(enviarFoto(c, ENFERMAGEM, ImagensDeTeste.png(30, 30))).hasStatus(201);
        assertThat(post("/api/v1/pacientes/" + c.pacienteId() + "/evolucoes", ENFERMAGEM, "{\"queixa\":\"x\"}"))
                .hasStatus(403);
        assertThat(enviarFoto(c, DERMATOLOGISTA, "não é imagem".getBytes(StandardCharsets.UTF_8))).hasStatus(422)
                .bodyJson().extractingPath("$.codigo").isEqualTo("imagem-invalida");
    }

    @Test
    void cicloDaEvolucaoRascunhoAssinaturaEInvalidacao() throws Exception {
        var criada = post("/api/v1/pacientes/" + c.pacienteId() + "/evolucoes", DERMATOLOGISTA,
                "{\"agendamentoId\":\"" + c.agendamentoId() + "\",\"queixa\":\"Pinta que mudou de cor\","
                        + "\"hipoteseCid\":\"d22.5\",\"hipoteseDescricao\":\"Nevo melanocítico do tronco\"}");
        assertThat(criada).hasStatus(201).bodyJson().extractingPath("$.status").isEqualTo("RASCUNHO");
        assertThat(criada).bodyJson().extractingPath("$.hipoteseCid").isEqualTo("D22.5");
        assertThat(criada).bodyJson().extractingPath("$.minha").isEqualTo(true);
        String id = JsonPath.read(texto(criada), "$.id");
        int versao = JsonPath.read(texto(criada), "$.versao");

        assertThat(put("/api/v1/evolucoes/" + id, "{\"versao\":" + (versao + 5) + ",\"queixa\":\"x\"}")).hasStatus(
                409);
        var editada = put("/api/v1/evolucoes/" + id, "{\"versao\":" + versao
                + ",\"queixa\":\"Pinta que mudou de cor há 3 meses\",\"conduta\":\"Dermatoscopia e retorno\"}");
        assertThat(editada).hasStatusOk().bodyJson().extractingPath("$.conduta").isEqualTo("Dermatoscopia e retorno");
        assertThat(post("/api/v1/evolucoes/" + id + "/assinatura", DERMATOLOGISTA, null)).hasStatusOk().bodyJson()
                .extractingPath("$.status").isEqualTo("ASSINADA");
        int depois = JsonPath.read(texto(get("/api/v1/pacientes/" + c.pacienteId() + "/prontuario", DERMATOLOGISTA)),
                "$.evolucoes[0].versao");
        assertThat(put("/api/v1/evolucoes/" + id, "{\"versao\":" + depois + ",\"queixa\":\"mudar\"}")).as(
                "assinada é imutável").hasStatus(422);
        assertThat(post("/api/v1/evolucoes/" + id + "/invalidacao", DERMATOLOGISTA, "{\"motivo\":\"\"}")).hasStatus(
                400);
        assertThat(post("/api/v1/evolucoes/" + id + "/invalidacao", DERMATOLOGISTA,
                "{\"motivo\":\"Registrada no paciente errado\"}")).hasStatusOk().bodyJson().extractingPath(
                        "$.status")
                .isEqualTo("INVALIDADA");
        assertThat(acessos("evolucao", "ALTERACAO")).isEqualTo(3);
    }

    @Test
    void regrasDaEvolucao() {
        assertThat(post("/api/v1/pacientes/" + c.pacienteId() + "/evolucoes", DERMATOLOGISTA,
                "{\"hipoteseCid\":\"melasma\"}")).hasStatus(422);
        ClinicaDeTeste outra = cenario.novaClinica();
        assertThat(post("/api/v1/pacientes/" + c.pacienteId() + "/evolucoes", DERMATOLOGISTA, "{\"agendamentoId\":\""
                + outra.agendamentoId() + "\",\"queixa\":\"x\"}")).as("agendamento de outra clínica").hasStatus(422);
    }

    @Test
    void agendamentoDeOutroPacienteDaMesmaClinicaERecusado() throws Exception {
        var outro = mvc.post().uri("/api/v1/pacientes").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(
                        "{\"nome\":\"Outro Paciente\",\"dataNascimento\":\"1980-01-01\",\"sexo\":\"MASCULINO\","
                                + "\"telefone\":\"(61) 98888-0000\"}")
                .exchange();
        String outroId = JsonPath.read(texto(outro), "$.id");
        var ag = mvc.post().uri("/api/v1/agendamentos").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content("{\"pacienteId\":\"" + outroId
                        + "\",\"profissionalId\":\"" + c.usuario(DERMATOLOGISTA).id() + "\",\"salaId\":\"" + c.salaId()
                        + "\",\"tipo\":\"CONSULTA\",\"inicio\":\"2033-01-10T13:00:00Z\",\"fim\":\"2033-01-10T13:30:00Z\"}")
                .exchange();
        String agId = JsonPath.read(texto(ag), "$.id");
        assertThat(post("/api/v1/pacientes/" + c.pacienteId() + "/evolucoes", DERMATOLOGISTA, "{\"agendamentoId\":\""
                + agId + "\",\"queixa\":\"x\"}")).hasStatus(422).bodyJson().extractingPath("$.codigo").isEqualTo(
                        "agendamento-invalido");
    }

    @Test
    void outroDermatologistaNaoMexeNaEvolucaoAlheia() {
        String colega = emissor.emitir(java.util.UUID.randomUUID(), c.id(), "colega@teste.dermacrm.local", java.util.Set
                .of(DERMATOLOGISTA)).valor();
        for (String uri : List.of("/api/v1/evolucoes/" + c.evolucaoId() + "/assinatura", "/api/v1/evolucoes/" + c
                .evolucaoId() + "/invalidacao")) {
            var r = mvc.post().uri(uri).header("Authorization", "Bearer " + colega).contentType(
                    MediaType.APPLICATION_JSON).content("{\"motivo\":\"não é meu\"}").exchange();
            assertThat(r).as(uri).hasStatus(422);
        }
        assertThat(mvc.put().uri("/api/v1/evolucoes/" + c.evolucaoId()).header("Authorization", "Bearer " + colega)
                .contentType(MediaType.APPLICATION_JSON).content("{\"versao\":0,\"queixa\":\"outra\"}").exchange())
                .hasStatus(422);
        assertThat(jdbc.queryForObject("select status from evolucao where id = ?", String.class, c.evolucaoId()))
                .isEqualTo("RASCUNHO");
    }

    @Test
    void bancoRecusaApagarOuMudarEvolucaoAssinada() {
        assertThatThrownBy(() -> jdbc.update("delete from evolucao where id = ?", c.evolucaoId())).hasMessageContaining(
                "não é apagado");
        assertThatThrownBy(() -> jdbc.update("delete from lesao where id = ?", c.lesaoId())).hasMessageContaining(
                "não é apagado");
        assertThatThrownBy(() -> jdbc.execute("truncate foto_clinica")).hasMessageContaining("não é apagado");
        jdbc.update("update evolucao set status = 'ASSINADA', assinada_em = now() where id = ?", c.evolucaoId());
        assertThatThrownBy(() -> jdbc.update("update evolucao set conduta = 'outra' where id = ?", c.evolucaoId()))
                .hasMessageContaining("não pode ser alterada");
    }

    @Test
    void anamneseEmJsonbComVersaoELesaoMarcadaNoMapa() throws Exception {
        String url = "/api/v1/pacientes/" + c.pacienteId() + "/anamnese";
        var primeira = mvc.put().uri(url).header("Authorization", "Bearer " + c.token(DERMATOLOGISTA)).contentType(
                MediaType.APPLICATION_JSON).content(
                        "{\"campos\":{\"exposicaoSolar\":\"Alta, trabalha ao ar livre\","
                                + "\"usaFotoprotetor\":false,\"historicoFamiliarCancerPele\":true}}")
                .exchange();
        assertThat(primeira).hasStatusOk().bodyJson().extractingPath("$.campos.historicoFamiliarCancerPele").isEqualTo(
                true);
        int versao = JsonPath.read(texto(primeira), "$.versao");
        assertThat(mvc.put().uri(url).header("Authorization", "Bearer " + c.token(DERMATOLOGISTA)).contentType(
                MediaType.APPLICATION_JSON).content("{\"campos\":{}}").exchange()).as("sem versão não sobrescreve")
                .hasStatus(409);
        assertThat(mvc.put().uri(url).header("Authorization", "Bearer " + c.token(DERMATOLOGISTA)).contentType(
                MediaType.APPLICATION_JSON).content("{\"versao\":" + versao + ",\"campos\":{\"usaFotoprotetor\":true}}")
                .exchange()).hasStatusOk();
        assertThat(jdbc.queryForObject("select dados ->> 'usaFotoprotetor' from anamnese where paciente_id = ?",
                String.class, c.pacienteId())).isEqualTo("true");

        var lesao = post("/api/v1/pacientes/" + c.pacienteId() + "/lesoes", DERMATOLOGISTA,
                "{\"vista\":\"COSTAS\",\"x\":42.5,\"y\":38,\"regiao\":\"Dorso\",\"descricao\":\"Nevo atípico\"}");
        assertThat(lesao).hasStatus(201).bodyJson().extractingPath("$.situacao").isEqualTo("EM_ACOMPANHAMENTO");
        assertThat(post("/api/v1/pacientes/" + c.pacienteId() + "/lesoes", DERMATOLOGISTA,
                "{\"vista\":\"COSTAS\",\"x\":142,\"y\":38,\"regiao\":\"Dorso\"}")).hasStatus(400);
        String id = JsonPath.read(texto(lesao), "$.id");
        assertThat(mvc.put().uri("/api/v1/lesoes/" + id).header("Authorization", "Bearer " + c.token(DERMATOLOGISTA))
                .contentType(MediaType.APPLICATION_JSON).content(
                        "{\"versao\":0,\"regiao\":\"Dorso\",\"situacao\":\"RESOLVIDA\"}")
                .exchange()).hasStatusOk()
                .bodyJson().extractingPath("$.situacao").isEqualTo("RESOLVIDA");
    }

    private int acessos(String recurso, String acao) {
        return jdbc.queryForObject("select count(*) from log_acesso where paciente_id = ? and recurso = ? and acao = ?",
                Integer.class, c.pacienteId(), recurso, acao);
    }

    private MvcTestResult get(String uri, Perfil p) {
        return get(uri, c, p);
    }

    private MvcTestResult get(String uri, ClinicaDeTeste clinica, Perfil p) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + clinica.token(p)).exchange();
    }

    private MvcTestResult post(String uri, Perfil p, String corpo) {
        var req = mvc.post().uri(uri).header("Authorization", "Bearer " + c.token(p));
        if (corpo != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        return req.exchange();
    }

    private MvcTestResult put(String uri, String corpo) {
        return mvc.put().uri(uri).header("Authorization", "Bearer " + c.token(DERMATOLOGISTA)).contentType(
                MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private MvcTestResult enviarFoto(ClinicaDeTeste alvo, Perfil p, byte[] imagem) {
        return enviarFoto(alvo, alvo, p, imagem);
    }

    private MvcTestResult enviarFoto(ClinicaDeTeste alvo, ClinicaDeTeste quem, Perfil p, byte[] imagem) {
        return mvc.post().uri("/api/v1/lesoes/" + alvo.lesaoId() + "/fotos").multipart().file(new MockMultipartFile(
                "arquivo", "foto.jpg", "image/jpeg", imagem)).param("tipo", "CLINICA").header("Authorization",
                        "Bearer " + quem.token(p))
                .exchange();
    }

    private static String texto(MvcTestResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
