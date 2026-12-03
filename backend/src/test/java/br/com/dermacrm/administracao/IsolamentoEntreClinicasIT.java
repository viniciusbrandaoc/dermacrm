package br.com.dermacrm.administracao;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.ADMINISTRADOR;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.DERMATOLOGISTA;
import static br.com.dermacrm.compartilhado.seguranca.Perfil.RECEPCAO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import br.com.dermacrm.compartilhado.seguranca.Perfil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** Pronto da fase 1: a clínica A não lê nem altera nada da clínica B. */
@TesteDeIntegracao
@org.springframework.context.annotation.Import(br.com.dermacrm.financeiro.FinanceiroDeTeste.class)
class IsolamentoEntreClinicasIT {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    Cenario cenario;

    @Autowired
    br.com.dermacrm.financeiro.FinanceiroDeTeste financeiro;

    ClinicaDeTeste a;
    ClinicaDeTeste b;

    @BeforeEach
    void preparar() {
        a = cenario.novaClinica();
        b = cenario.novaClinica();
    }

    @Test
    void listagensSoTrazemDadosDaPropriaClinica() throws Exception {
        String token = a.token(ADMINISTRADOR);
        for (String uri : new String[]{"/api/v1/unidades", "/api/v1/salas", "/api/v1/usuarios"}) {
            String corpo = mvc.get().uri(uri).header("Authorization", "Bearer " + token).exchange().getResponse()
                    .getContentAsString();
            assertThat(corpo).as(uri).doesNotContain(b.unidadeId().toString()).doesNotContain(b.salaId().toString())
                    .doesNotContain(b.usuario(Perfil.RECEPCAO).id().toString());
        }
    }

    @Test
    void lerRecursoDeOutraClinicaPeloIdDevolve404() {
        String token = a.token(ADMINISTRADOR);
        assertThat(get("/api/v1/unidades/" + b.unidadeId(), token)).hasStatus(404);
        assertThat(get("/api/v1/salas/" + b.salaId(), token)).hasStatus(404);
        assertThat(get("/api/v1/usuarios/" + b.usuario(Perfil.RECEPCAO).id(), token)).hasStatus(404);
    }

    @Test
    void alterarRecursoDeOutraClinicaDevolve404() {
        String token = a.token(ADMINISTRADOR);
        assertThat(mvc.put().uri("/api/v1/unidades/" + b.unidadeId()).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Invadida\",\"endereco\":{}}"))
                .hasStatus(404);
        assertThat(mvc.post().uri("/api/v1/usuarios/" + b.usuario(Perfil.RECEPCAO).id() + "/totp/redefinir")
                .header("Authorization", "Bearer " + token)).hasStatus(404);
    }

    @Test
    void naoCriaSalaEmUnidadeDeOutraClinica() {
        assertThat(mvc.post().uri("/api/v1/salas").header("Authorization", "Bearer " + a.token(ADMINISTRADOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"unidadeId\":\"" + b.unidadeId()
                        + "\",\"nome\":\"Sala intrusa\",\"tipo\":\"CONSULTORIO\"}"))
                .hasStatus(422);
    }

    @Test
    void clinicaVemDoTokenNuncaDoCorpo() throws Exception {
        var r = mvc.post().uri("/api/v1/unidades").header("Authorization", "Bearer " + a.token(ADMINISTRADOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Unidade Nova\",\"clinicaId\":\"" + b.id()
                        + "\",\"endereco\":{}}")
                .exchange();
        assertThat(r).hasStatus(201);
        String id = com.jayway.jsonpath.JsonPath
                .read(r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8), "$.id");
        assertThat(get("/api/v1/unidades/" + id, a.token(ADMINISTRADOR))).hasStatus(200);
        assertThat(get("/api/v1/unidades/" + id, b.token(ADMINISTRADOR))).hasStatus(404);
    }

    @Test
    void documentosDoProntuarioDeOutraClinicaDevolvem404() throws Exception {
        String base = "/api/v1/pacientes/" + b.pacienteId();
        String tokenB = b.token(Perfil.DERMATOLOGISTA);
        var receita = mvc.post().uri(base + "/receitas").header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON).content("{\"itens\":[{\"medicamento\":\"X\","
                        + "\"posologia\":\"Y\",\"quantidade\":\"1\",\"uso\":\"ORAL\"}]}")
                .exchange();
        String id = com.jayway.jsonpath.JsonPath.read(receita.getResponse().getContentAsString(
                java.nio.charset.StandardCharsets.UTF_8), "$.id");
        String tokenA = a.token(Perfil.DERMATOLOGISTA);
        assertThat(get("/api/v1/receitas/" + id + "/pdf", tokenB)).hasStatus(200);
        assertThat(get("/api/v1/receitas/" + id + "/pdf", tokenA)).hasStatus(404);
        assertThat(get(base + "/receitas", tokenA)).hasStatus(404);
        var atestado = mvc.post().uri(base + "/atestados").header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON).content("{\"diasAfastamento\":1,\"data\":\"2031-01-06\"}")
                .exchange();
        String idAtestado = com.jayway.jsonpath.JsonPath.read(atestado.getResponse().getContentAsString(
                java.nio.charset.StandardCharsets.UTF_8), "$.id");
        assertThat(get("/api/v1/atestados/" + idAtestado + "/pdf", tokenB)).hasStatus(200);
        assertThat(get("/api/v1/atestados/" + idAtestado + "/pdf", tokenA)).hasStatus(404);
        var laudo = mvc.post().uri(base + "/laudos").multipart()
                .file(new org.springframework.mock.web.MockMultipartFile(
                        "arquivo", "l.pdf", "application/pdf", "%PDF-1.4 x\n%%EOF".getBytes()))
                .file(new org.springframework.mock.web.MockMultipartFile("titulo", null, "text/plain",
                        "Laudo".getBytes()))
                .header("Authorization", "Bearer " + tokenB).exchange();
        String idLaudo = com.jayway.jsonpath.JsonPath.read(laudo.getResponse().getContentAsString(
                java.nio.charset.StandardCharsets.UTF_8), "$.id");
        assertThat(get("/api/v1/laudos/" + idLaudo + "/url", tokenB)).hasStatus(200);
        assertThat(get("/api/v1/laudos/" + idLaudo + "/url", tokenA)).hasStatus(404);
        assertThat(get(base + "/laudos", tokenA)).hasStatus(404);
    }

    @Test
    void cadaUmVeASuaPropriaClinica() {
        assertThat(get("/api/v1/clinica", b.token(Perfil.RECEPCAO))).bodyJson().extractingPath("$.id").isEqualTo(b
                .id().toString());
    }

    @Test
    void listaDeEsperaEHistoricoDaAgendaNaoCruzamClinicas() {
        String entradaDeA = a.listaEsperaId().toString();
        assertThat(get("/api/v1/lista-espera", a.token(RECEPCAO))).bodyText().contains(entradaDeA);
        assertThat(get("/api/v1/lista-espera", b.token(RECEPCAO))).bodyText().doesNotContain(entradaDeA);
        assertThat(mvc.post().uri("/api/v1/lista-espera/" + entradaDeA + "/remocao").header("Authorization",
                "Bearer " + b.token(RECEPCAO))).hasStatus(404);
        assertThat(get("/api/v1/lista-espera", a.token(RECEPCAO))).as("a entrada de A segue ativa").bodyText()
                .contains(entradaDeA);
        assertThat(get("/api/v1/agendamentos/" + a.agendamentoId() + "/candidatos", b.token(RECEPCAO))).hasStatus(404);
        assertThat(get("/api/v1/pacientes/" + a.pacienteId() + "/historico-agenda", b.token(RECEPCAO))).hasStatus(
                404);
        assertThat(get("/api/v1/pacientes/" + a.pacienteId() + "/historico-agenda", a.token(RECEPCAO))).bodyText()
                .contains(a.agendamentoId().toString());
        assertThat(mvc.post().uri("/api/v1/lista-espera").header("Authorization", "Bearer " + b.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content("{\"pacienteId\":\"" + a.pacienteId()
                        + "\",\"periodo\":\"QUALQUER\",\"aPartirDe\":\"2040-01-01\"}"))
                .as(
                        "paciente de outra clínica")
                .hasStatus(422);
    }

    @Test
    void catalogoPacotesETermosNaoCruzamClinicas() {
        String procedimentoDeA = a.procedimentoId().toString();
        assertThat(get("/api/v1/procedimentos", a.token(RECEPCAO))).bodyText().contains(procedimentoDeA);
        assertThat(get("/api/v1/procedimentos", b.token(RECEPCAO))).bodyText().doesNotContain(procedimentoDeA);
        assertThat(get("/api/v1/produtos", b.token(RECEPCAO))).bodyText().doesNotContain(a.produtoId().toString());
        assertThat(get("/api/v1/modelos-termo", b.token(RECEPCAO))).bodyText().doesNotContain(a.modeloTermoId()
                .toString());
        assertThat(get("/api/v1/pacientes/" + a.pacienteId() + "/pacotes", b.token(RECEPCAO))).hasStatus(404);
        assertThat(get("/api/v1/pacientes/" + a.pacienteId() + "/termos", b.token(Perfil.DERMATOLOGISTA)))
                .hasStatus(404);
        assertThat(mvc.post().uri("/api/v1/pacotes/" + a.pacoteId() + "/cancelamento").header("Authorization",
                "Bearer " + b.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"x\"}"))
                .hasStatus(404);
        assertThat(mvc.put().uri("/api/v1/procedimentos/" + procedimentoDeA).header("Authorization", "Bearer " + b
                .token(Perfil.DERMATOLOGISTA)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"nome\":\"Invadido\",\"categoria\":\"CLINICO\",\"duracaoMinutos\":10,\"preco\":1}"))
                .hasStatus(404);
        assertThat(mvc.post().uri("/api/v1/pacientes/" + b.pacienteId() + "/pacotes").header("Authorization",
                "Bearer " + b.token(RECEPCAO)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"procedimentoId\":\"" + procedimentoDeA
                                + "\",\"quantidade\":1,\"valorTotal\":10,\"validade\":\"2035-12-31\"}"))
                .as("procedimento de outra clínica").hasStatus(422);
    }

    @Test
    void financeiroNaoCruzaClinicas() {
        var ids = financeiro.criar(a);
        String token = b.token(Perfil.FINANCEIRO);
        assertThat(get("/api/v1/orcamentos/" + ids.orcamentoId(), token)).hasStatus(404);
        assertThat(get("/api/v1/orcamentos", token)).bodyText().doesNotContain(ids.orcamentoId().toString());
        assertThat(get("/api/v1/cobrancas/" + ids.cobrancaId(), token)).hasStatus(404);
        assertThat(get("/api/v1/cobrancas", token)).bodyText().doesNotContain(ids.cobrancaId().toString());
        assertThat(mvc.post().uri("/api/v1/orcamentos/" + ids.orcamentoId() + "/envio").header("Authorization",
                "Bearer " + token)).hasStatus(404);
        assertThat(mvc.post().uri("/api/v1/cobrancas/" + ids.cobrancaId() + "/cancelamento").header(
                "Authorization", "Bearer " + token)).hasStatus(404);
        assertThat(mvc.post().uri("/api/v1/cobrancas").header("Authorization", "Bearer " + token).contentType(
                MediaType.APPLICATION_JSON).content(
                        "{\"pacienteId\":\"" + a.pacienteId()
                                + "\",\"descricao\":\"x\",\"valor\":10,\"forma\":\"PIX\",\"vencimento\":\"2035-12-31\"}"))
                .as("paciente de outra clínica").hasStatus(422);
    }

    @Test
    void exportacaoEPedidosDoTitularDeOutraClinicaDevolvem404() {
        String token = a.token(DERMATOLOGISTA);
        assertThat(get("/api/v1/pacientes/" + b.pacienteId() + "/exportacao", token)).hasStatus(404);
        assertThat(get("/api/v1/pacientes/" + b.pacienteId() + "/pedidos-do-titular", a.token(RECEPCAO)))
                .hasStatus(404);
        Integer exportacoes = jdbcExportacoes(b);
        assertThat(exportacoes).as("nada foi gravado no log da clínica B").isZero();
    }

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbc;

    private Integer jdbcExportacoes(ClinicaDeTeste clinica) {
        return jdbc.queryForObject("select count(*) from log_acesso where clinica_id = ? and acao = 'EXPORTACAO'",
                Integer.class, clinica.id());
    }

    @Test
    void leadsEMensagensNaoCruzamClinicas() {
        String leadDeA = a.leadId().toString();
        assertThat(get("/api/v1/leads", a.token(RECEPCAO))).bodyText().contains(leadDeA);
        assertThat(get("/api/v1/leads", b.token(RECEPCAO))).bodyText().doesNotContain(leadDeA);
        assertThat(get("/api/v1/leads/" + leadDeA, b.token(RECEPCAO))).hasStatus(404);
        assertThat(mvc.delete().uri("/api/v1/leads/" + leadDeA).header("Authorization", "Bearer " + b.token(
                RECEPCAO))).hasStatus(404);
        assertThat(get("/api/v1/mensagens", b.token(RECEPCAO))).bodyText().doesNotContain(a.mensagemId()
                .toString());
        assertThat(get("/api/v1/leads/" + leadDeA, a.token(RECEPCAO))).as("o lead de A segue lá").hasStatus(200);
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult get(String uri, String token) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + token).exchange();
    }
}
