package br.com.dermacrm.lgpd;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Direitos do titular: exportação, pedidos de correção e relatório do DPO. */
@TesteDeIntegracao
class LgpdIT {

    private static final List<String> SECOES = List.of("cadastro", "consentimentos", "agendamentos", "anamnese",
            "evolucoes", "lesoes", "fotos", "receitas", "atestados", "laudos", "pacotes", "termos",
            "produtosAplicados", "orcamentos", "cobrancas", "nps", "mensagens");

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
    void exportacaoTrazTodasAsSecoesEGravaLogAcesso() throws Exception {
        MvcTestResult r = get("/api/v1/pacientes/" + c.pacienteId() + "/exportacao", DERMATOLOGISTA);

        assertThat(r).hasStatusOk();
        assertThat(r.getResponse().getHeader("Content-Disposition")).startsWith("attachment");
        String json = r.getResponse().getContentAsString();
        for (String secao : SECOES) {
            assertThat((Object) JsonPath.read(json, "$." + secao)).as(secao).isInstanceOf(List.class);
        }
        assertThat((String) JsonPath.read(json, "$.titularId")).isEqualTo(c.pacienteId().toString());
        assertThat((List<?>) JsonPath.read(json, "$.cadastro")).hasSize(1);
        assertThat((List<?>) JsonPath.read(json, "$.consentimentos")).hasSize(2);
        assertThat((List<?>) JsonPath.read(json, "$.agendamentos")).isNotEmpty();
        assertThat((List<?>) JsonPath.read(json, "$.evolucoes")).isNotEmpty();
        // Só metadados: a chave do objeto no bucket nunca sai.
        assertThat(json).doesNotContain("clinicas/").doesNotContain("chaveMiniatura");
        Integer registros = jdbc.queryForObject("select count(*) from log_acesso where paciente_id = ? and"
                + " usuario_id = ? and acao = 'EXPORTACAO'", Integer.class, c.pacienteId(),
                c.usuario(
                        DERMATOLOGISTA).id());
        assertThat(registros).isEqualTo(1);
    }

    @Test
    void somenteDermatologiaExportaEAdministradorRecepcaoFinanceiroEEnfermagemNao() throws Exception {
        String uri = "/api/v1/pacientes/" + c.pacienteId() + "/exportacao";
        for (Perfil negado : List.of(ADMINISTRADOR, RECEPCAO, FINANCEIRO, ENFERMAGEM)) {
            assertThat(get(uri, negado)).as(negado.name()).hasStatus(403);
        }
        Integer exportacoesNegadas = jdbc.queryForObject("select count(*) from log_acesso where paciente_id = ? and"
                + " usuario_id in (?, ?, ?, ?)", Integer.class, c.pacienteId(), c.usuario(ADMINISTRADOR).id(),
                c.usuario(RECEPCAO).id(),
                c.usuario(
                        FINANCEIRO).id(),
                c.usuario(ENFERMAGEM).id());
        assertThat(exportacoesNegadas).isZero();
    }

    @Test
    void pedidoDeCorrecaoPassaPorAbertoEAtendidoEnaoSeEncerraDuasVezes() throws Exception {
        String base = "/api/v1/pacientes/" + c.pacienteId() + "/pedidos-do-titular";
        var criado = post(base, RECEPCAO, "{\"campo\":\"TELEFONE\",\"valorPedido\":\"(61) 98888-0000\"}");
        assertThat(criado).hasStatus(201).bodyJson().extractingPath("$.status").isEqualTo("ABERTO");
        String id = JsonPath.read(criado.getResponse().getContentAsString(), "$.id");

        assertThat(post(base + "/" + id + "/atendimento", RECEPCAO, null)).hasStatusOk().bodyJson().extractingPath(
                "$.status").isEqualTo("ATENDIDO");
        assertThat(post(base + "/" + id + "/atendimento", RECEPCAO, null)).hasStatus(409);
        assertThat(get(base, RECEPCAO)).hasStatusOk().bodyJson().extractingPath("$[0].status").isEqualTo("ATENDIDO");
    }

    @Test
    void pedidoDeCpfFicaCifradoNoBancoEMascaradoNaApi() throws Exception {
        String base = "/api/v1/pacientes/" + c.pacienteId() + "/pedidos-do-titular";
        var criado = post(base, RECEPCAO, "{\"campo\":\"CPF\",\"valorPedido\":\"529.982.247-25\"}");

        assertThat(criado).hasStatus(201).bodyJson().extractingPath("$.valorPedido").isEqualTo("***.***.247-**");
        String guardado = jdbc.queryForObject("select valor_pedido from pedido_titular where paciente_id = ?",
                String.class, c.pacienteId());
        assertThat(guardado).doesNotContain("52998224725").doesNotContain("529.982.247-25");
        assertThat(get(base, RECEPCAO)).hasStatusOk().bodyJson().extractingPath("$[0].valorPedido").isEqualTo(
                "***.***.247-**");
        assertThat(get(base, FINANCEIRO)).hasStatusOk();
    }

    @Test
    void recusarPedidoExigeMotivo() throws Exception {
        String base = "/api/v1/pacientes/" + c.pacienteId() + "/pedidos-do-titular";
        String id = JsonPath.read(post(base, RECEPCAO, "{\"campo\":\"NOME\",\"valorPedido\":\"Nome Correto\"}")
                .getResponse().getContentAsString(), "$.id");

        assertThat(post(base + "/" + id + "/recusa", RECEPCAO, "{\"motivo\":\" \"}")).hasStatus(400);
        var recusado = post(base + "/" + id + "/recusa", RECEPCAO, "{\"motivo\":\"Documento não confere\"}");
        assertThat(recusado).hasStatusOk().bodyJson().extractingPath("$.motivoRecusa").isEqualTo(
                "Documento não confere");
    }

    @Test
    void pedidoDeOutroPacienteOuCampoInventadoNaoPassa() throws Exception {
        String base = "/api/v1/pacientes/" + c.pacienteId() + "/pedidos-do-titular";
        assertThat(post(base, RECEPCAO, "{\"campo\":\"SENHA\",\"valorPedido\":\"x\"}")).hasStatus(400);
        String id = JsonPath.read(post(base, RECEPCAO, "{\"campo\":\"EMAIL\",\"valorPedido\":\"a@b.com\"}")
                .getResponse().getContentAsString(), "$.id");
        String outroPaciente = "/api/v1/pacientes/" + c.outroPacienteId() + "/pedidos-do-titular/" + id;
        assertThat(post(outroPaciente + "/atendimento", RECEPCAO, null)).hasStatus(404);
    }

    @Test
    void relatorioDoDpoMostraQuemAcessouComNomes() throws Exception {
        get("/api/v1/pacientes/" + c.pacienteId() + "/prontuario", DERMATOLOGISTA);

        var r = get("/api/v1/lgpd/relatorio-dpo?pacienteId=" + c.pacienteId(), ADMINISTRADOR);

        assertThat(r).hasStatusOk();
        String json = r.getResponse().getContentAsString();
        assertThat((List<?>) JsonPath.read(json, "$.itens[?(@.recurso=='prontuario')]")).isNotEmpty();
        assertThat((List<?>) JsonPath.read(json, "$.itens[?(@.usuarioNome != null && @.pacienteNome != null)]"))
                .isNotEmpty();
    }

    @Test
    void relatorioDoDpoNaoMostraAcessoDeOutraClinica() throws Exception {
        ClinicaDeTeste outra = cenario.novaClinica();
        get("/api/v1/pacientes/" + outra.pacienteId() + "/prontuario", outra, DERMATOLOGISTA);

        String json = get("/api/v1/lgpd/relatorio-dpo", ADMINISTRADOR).getResponse().getContentAsString();

        assertThat(json).doesNotContain(outra.pacienteId().toString());
    }

    private MvcTestResult get(String uri, Perfil perfil) {
        return get(uri, c, perfil);
    }

    private MvcTestResult get(String uri, ClinicaDeTeste clinica, Perfil perfil) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + clinica.token(perfil)).exchange();
    }

    private MvcTestResult post(String uri, Perfil perfil, String corpo) {
        var req = mvc.post().uri(uri).header("Authorization", "Bearer " + c.token(perfil));
        return (corpo == null ? req : req.contentType(MediaType.APPLICATION_JSON).content(corpo)).exchange();
    }
}
