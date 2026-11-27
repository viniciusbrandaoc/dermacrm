package br.com.dermacrm.pacientes;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** CRUD de pacientes ponta a ponta: cadastro, busca, edição, desativação, CPF cifrado e isolamento. */
@TesteDeIntegracao
class PacientesIT {

    static final String CPF = "529.982.247-25";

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
    void cadastraLeEditaEDesativa() throws Exception {
        var criado = criar(corpo("Maria das Dores", CPF, "(61) 98888-7766"));
        assertThat(criado).hasStatus(201);
        String id = JsonPath.read(texto(criado), "$.id");
        assertThat(criado).bodyJson().extractingPath("$.cpf").isEqualTo(CPF);
        assertThat(criado).bodyJson().extractingPath("$.consentimentoLgpdEm").isNotNull();

        var lido = get("/api/v1/pacientes/" + id, c.token(DERMATOLOGISTA));
        assertThat(lido).hasStatusOk().bodyJson().extractingPath("$.nome").isEqualTo("Maria das Dores");
        assertThat(lido).bodyJson().extractingPath("$.alergias").isEqualTo("Dipirona");

        var editado = put(id, corpo("Maria das Dores Silva", CPF, "(61) 98888-7766").replace("\"ativo\":true",
                "\"ativo\":false"));
        assertThat(editado).hasStatusOk().bodyJson().extractingPath("$.nome").isEqualTo("Maria das Dores Silva");
        assertThat(editado).bodyJson().extractingPath("$.ativo").isEqualTo(false);

        assertThat(texto(get("/api/v1/pacientes?busca=Maria", c.token(RECEPCAO)))).as("inativo some da lista")
                .doesNotContain(id);
        assertThat(texto(get("/api/v1/pacientes?busca=Maria&incluirInativos=true", c.token(RECEPCAO)))).contains(id);
    }

    @Test
    void cpfFicaCifradoNoBancoEMascaradoNaLista() throws Exception {
        String id = JsonPath.read(texto(criar(corpo("João Cifrado", CPF, "(61) 97777-6655"))), "$.id");
        var linha = jdbc.queryForMap("select cpf_cifrado, cpf_hash from paciente where id = ?::uuid", id);
        assertThat(String.valueOf(linha.get("cpf_cifrado"))).doesNotContain("52998224725").doesNotContain("529.982");
        assertThat(String.valueOf(linha.get("cpf_hash"))).hasSize(64);
        var lista = get("/api/v1/pacientes?busca=Cifrado", c.token(RECEPCAO));
        assertThat(lista).bodyJson().extractingPath("$.itens[0].cpfMascarado").isEqualTo("***.***.247-**");
        assertThat(texto(lista)).doesNotContain(CPF);
    }

    @Test
    void buscaPorNomeCpfETelefone() throws Exception {
        String id = JsonPath.read(texto(criar(corpo("Lúcia Buscável", CPF, "(61) 96666-5544"))), "$.id");
        criar(corpo("Outro Paciente", "", "(61) 95555-4433"));
        for (String busca : new String[]{"lúcia", "BUSCÁVEL", "52998224725", CPF, "6666-5544", "966665544"}) {
            var r = mvc.get().uri("/api/v1/pacientes").param("busca", busca).header("Authorization", "Bearer " + c
                    .token(RECEPCAO)).exchange();
            assertThat(r).as(busca).hasStatusOk().bodyJson().extractingPath("$.total").isEqualTo(1);
            assertThat(texto(r)).as(busca).contains(id);
        }
        assertThat(get("/api/v1/pacientes?busca=ninguem-com-este-nome", c.token(RECEPCAO))).bodyJson()
                .extractingPath("$.total").isEqualTo(0);
    }

    @Test
    void cpfRepetidoNaMesmaClinicaDevolve409MasEmOutraClinicaPode() {
        assertThat(criar(corpo("Primeira", CPF, "(61) 94444-3322"))).hasStatus(201);
        assertThat(criar(corpo("Segunda", CPF, "(61) 94444-3311"))).hasStatus(409).bodyJson().extractingPath(
                "$.codigo").isEqualTo("cpf-em-uso");
        ClinicaDeTeste outra = cenario.novaClinica();
        assertThat(mvc.post().uri("/api/v1/pacientes").header("Authorization", "Bearer " + outra.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Na outra clínica", CPF, "(61) 94444-3300")))
                .hasStatus(201);
    }

    @Test
    void validaCpfDataETelefone() {
        assertThat(criar(corpo("CPF errado", "111.111.111-11", "(61) 93333-2211"))).hasStatus(422).bodyJson()
                .extractingPath("$.codigo").isEqualTo("cpf-invalido");
        assertThat(criar(corpo("Sem telefone", CPF, ""))).hasStatus(400);
        assertThat(criar(corpo("Futuro", CPF, "(61) 93333-2211").replace("1985-03-20", "2999-01-01"))).hasStatus(
                400);
        assertThat(criar("{\"nome\":\"\"}")).hasStatus(400).bodyJson().extractingPath("$.campos").asArray()
                .isNotEmpty();
    }

    @Test
    void outraClinicaNaoLeNemAlteraOPaciente() throws Exception {
        String id = JsonPath.read(texto(criar(corpo("Paciente Isolado", CPF, "(61) 92222-1100"))), "$.id");
        ClinicaDeTeste outra = cenario.novaClinica();
        assertThat(get("/api/v1/pacientes/" + id, outra.token(RECEPCAO))).hasStatus(404);
        assertThat(texto(get("/api/v1/pacientes?busca=Isolado", outra.token(RECEPCAO)))).doesNotContain(id);
        assertThat(mvc.put().uri("/api/v1/pacientes/" + id).header("Authorization", "Bearer " + outra.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Invadido", "", "(61) 92222-1100")))
                .hasStatus(404);
    }

    @Test
    void consultaCepPeloAdaptador() {
        assertThat(get("/api/v1/cep/70390000", c.token(RECEPCAO))).hasStatusOk().bodyJson().extractingPath(
                "$.cidade").isEqualTo("Brasília");
        assertThat(get("/api/v1/cep/00000000", c.token(RECEPCAO))).hasStatus(404);
        assertThat(get("/api/v1/cep/123", c.token(RECEPCAO))).hasStatus(422);
    }

    @Test
    void paginacao() throws Exception {
        for (int i = 0; i < 3; i++) {
            criar(corpo("Paginado " + i, "", "(61) 91111-000" + i));
        }
        var r = get("/api/v1/pacientes?busca=Paginado&tamanho=2&pagina=1", c.token(RECEPCAO));
        assertThat(r).bodyJson().extractingPath("$.total").isEqualTo(3);
        assertThat(r).bodyJson().extractingPath("$.itens").asArray().hasSize(1);
    }

    static String corpo(String nome, String cpf, String telefone) {
        return """
                {"nome":"%s","dataNascimento":"1985-03-20","sexo":"FEMININO","cpf":"%s","telefone":"%s",
                 "email":"ficticio@exemplo.dermacrm.local","cep":"70390000","cidade":"Brasília","uf":"DF",
                 "fototipo":"III","alergias":"Dipirona","convenio":"Particular",
                 "consentimentoLgpd":true,"consentimentoImagem":false,"ativo":true}
                """.formatted(nome, cpf, telefone);
    }

    private MvcTestResult criar(String json) {
        return mvc.post().uri("/api/v1/pacientes").header("Authorization", "Bearer " + c.token(RECEPCAO)).contentType(
                MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult put(String id, String json) {
        return mvc.put().uri("/api/v1/pacientes/" + id).header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    private MvcTestResult get(String uri, String token) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + token).exchange();
    }

    private static String texto(MvcTestResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
