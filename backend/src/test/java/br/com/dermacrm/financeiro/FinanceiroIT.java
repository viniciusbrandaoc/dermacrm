package br.com.dermacrm.financeiro;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Fase 6: ciclo do orçamento, cobrança que só vira paga pelo webhook, idempotência e relatórios. */
@TesteDeIntegracao
class FinanceiroIT {

    static final String TOKEN_DO_WEBHOOK = "token-de-webhook-so-para-teste";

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
    void webhookSemTokenOuComTokenErradoDevolve401ENaoPagaNada() throws Exception {
        String cobranca = novaCobranca(null, "300.00", null);
        String idExterno = campo(cobranca, "$.idExterno");
        String corpo = evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO", idExterno);

        assertThat(webhook(null, corpo)).hasStatus(401);
        assertThat(webhook("token-errado", corpo)).hasStatus(401);
        assertThat(webhook("", corpo)).hasStatus(401);
        assertThat(get("/api/v1/cobrancas/" + campo(cobranca, "$.id"))).bodyJson().extractingPath("$.status")
                .isEqualTo("PENDENTE");
    }

    @Test
    void eventoRepetidoDevolve200SemEfeitoEPublicaUmaVez() throws Exception {
        String cobranca = novaCobranca(null, "300.00", null);
        String id = campo(cobranca, "$.id");
        String idEvento = "evt-" + java.util.UUID.randomUUID();
        String corpo = evento(idEvento, "PAGAMENTO_CONFIRMADO", campo(cobranca, "$.idExterno"));

        MvcTestResult primeiro = webhook(TOKEN_DO_WEBHOOK, corpo);
        assertThat(primeiro).hasStatus(200).bodyJson().extractingPath("$.resultado").isEqualTo("PROCESSADO");
        int publicados = publicados(id);
        assertThat(publicados).isEqualTo(1);

        assertThat(webhook(TOKEN_DO_WEBHOOK, corpo)).hasStatus(200).bodyJson().extractingPath("$.resultado")
                .isEqualTo("REPETIDO");
        // Outro id de evento para a mesma cobrança já paga: aceito, mas sem novo efeito.
        assertThat(webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO",
                campo(cobranca, "$.idExterno")))).hasStatus(200);
        assertThat(publicados(id)).isEqualTo(publicados);
        assertThat(jdbc.queryForObject("select count(*) from evento_pagamento_processado where id_evento = ?",
                Integer.class, idEvento)).isEqualTo(1);
        assertThat(get("/api/v1/cobrancas/" + id)).bodyJson().extractingPath("$.status").isEqualTo("PAGO");
    }

    @Test
    void eventoDeCobrancaDesconhecidaOuTipoInvalido() {
        assertThat(webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO",
                "pay_que_nao_existe"))).hasStatus(200).bodyJson().extractingPath("$.resultado").isEqualTo("IGNORADO");
        assertThat(webhook(TOKEN_DO_WEBHOOK, evento("evt-x", "OUTRA_COISA", "pay_x"))).hasStatus(422);
    }

    @Test
    void estornoSoValeParaCobrancaPaga() throws Exception {
        String cobranca = novaCobranca(null, "100.00", null);
        String id = campo(cobranca, "$.id");
        String idExterno = campo(cobranca, "$.idExterno");
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_ESTORNADO", idExterno));
        assertThat(get("/api/v1/cobrancas/" + id)).bodyJson().extractingPath("$.status").isEqualTo("PENDENTE");
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO", idExterno));
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_ESTORNADO", idExterno));
        assertThat(get("/api/v1/cobrancas/" + id)).bodyJson().extractingPath("$.status").isEqualTo("ESTORNADO");
    }

    @Test
    void orcamentoAprovadoGeraPacoteEOPagamentoMarcaOPacotePago() throws Exception {
        String orcamento = criarOrcamento(c.token(RECEPCAO));
        String id = campo(orcamento, "$.id");
        assertThat(campo(orcamento, "$.total")).isEqualTo("390.0");

        // Recepção cria e envia, mas não decide; a decisão é do financeiro ou do administrador.
        assertThat(post("/api/v1/orcamentos/" + id + "/aprovacao", "{\"gerarPacotes\":true}", c.token(RECEPCAO)))
                .hasStatus(403);
        assertThat(post("/api/v1/orcamentos/" + id + "/aprovacao", "{\"gerarPacotes\":true}", c.token(FINANCEIRO)))
                .as("ainda é rascunho").hasStatus(422);
        assertThat(post("/api/v1/orcamentos/" + id + "/envio", null, c.token(RECEPCAO))).hasStatus(200);
        assertThat(mvc.put().uri("/api/v1/orcamentos/" + id).header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpoOrcamento())).as("enviado não se altera")
                .hasStatus(422);
        assertThat(mvc.delete().uri("/api/v1/orcamentos/" + id).header("Authorization", "Bearer " + c.token(
                RECEPCAO))).hasStatus(422);

        MvcTestResult aprovado = post("/api/v1/orcamentos/" + id + "/aprovacao", "{\"gerarPacotes\":true}", c.token(
                FINANCEIRO));
        assertThat(aprovado).hasStatus(200).bodyJson().extractingPath("$.status").isEqualTo("APROVADO");
        assertThat(aprovado).bodyJson().extractingPath("$.itens[0].pacoteId").isNotNull();

        String pacotes = body(get("/api/v1/pacientes/" + c.pacienteId() + "/pacotes", c.token(FINANCEIRO)));
        assertThat(pacoteDeTrezentosENoventa(pacotes).get("pagoEm")).isNull();

        String cobranca = novaCobranca(id, "390.00", null);
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO", campo(cobranca,
                "$.idExterno")));
        pacotes = body(get("/api/v1/pacientes/" + c.pacienteId() + "/pacotes", c.token(FINANCEIRO)));
        assertThat(pacoteDeTrezentosENoventa(pacotes).get("pagoEm")).isNotNull();
    }

    @Test
    void orcamentoDescontoMaiorQueOTotalEPacienteDeOutraClinicaSaoRecusados() {
        assertThat(postarOrcamento(c.pacienteId().toString(), 999)).hasStatus(422);
        assertThat(postarOrcamento(cenario.novaClinica().pacienteId().toString(), 0)).hasStatus(422);
        assertThat(postarOrcamento(c.pacienteId().toString(), 0)).hasStatus(201);
    }

    @Test
    void cobrancaDeOrcamentoExigeOTotalEUmaSoCobrancaViva() throws Exception {
        String id = orcamentoAprovado();
        assertThat(postarCobranca(id, "0.01")).as("pagamento parcial não quita o orçamento").hasStatus(422);
        assertThat(postarCobranca(id, "390.00")).hasStatus(201);
        assertThat(postarCobranca(id, "390.00")).as("segunda cobrança viva do mesmo orçamento").hasStatus(409);
    }

    @Test
    void estornoDesfazAMarcaDePagoDoPacote() throws Exception {
        String id = orcamentoAprovado();
        String cobranca = body(postarCobranca(id, "390.00"));
        String idExterno = campo(cobranca, "$.idExterno");
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO", idExterno));
        assertThat(pacoteDeTrezentosENoventa(body(get("/api/v1/pacientes/" + c.pacienteId() + "/pacotes")))
                .get("pagoEm")).isNotNull();
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_ESTORNADO", idExterno));
        assertThat(pacoteDeTrezentosENoventa(body(get("/api/v1/pacientes/" + c.pacienteId() + "/pacotes")))
                .get("pagoEm")).isNull();
    }

    private MvcTestResult postarOrcamento(String pacienteId, int desconto) {
        String corpo = "{\"pacienteId\":\"%s\",\"validade\":\"2035-12-31\",\"desconto\":%d,\"itens\":[{\"procedimentoId\":\"%s\",\"quantidade\":1,\"precoUnitario\":100}]}"
                .formatted(pacienteId, desconto, c.procedimentoId());
        return mvc.post().uri("/api/v1/orcamentos").header("Authorization", "Bearer " + c.token(FINANCEIRO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    private MvcTestResult postarCobranca(String orcamentoId, String valor) {
        String corpo = "{\"pacienteId\":\"%s\",\"orcamentoId\":\"%s\",\"descricao\":\"Teste\",\"valor\":%s,\"forma\":\"PIX\",\"vencimento\":\"2035-12-31\"}"
                .formatted(c.pacienteId(), orcamentoId, valor);
        return mvc.post().uri("/api/v1/cobrancas").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
    }

    /** Orçamento de 390 aprovado, com pacote gerado. */
    private String orcamentoAprovado() throws Exception {
        String id = campo(criarOrcamento(c.token(RECEPCAO)), "$.id");
        post("/api/v1/orcamentos/" + id + "/envio", null, c.token(RECEPCAO));
        assertThat(post("/api/v1/orcamentos/" + id + "/aprovacao", "{\"gerarPacotes\":true}", c.token(FINANCEIRO)))
                .hasStatus(200);
        return id;
    }

    @Test
    void excluirRascunhoEhLogicoEIdempotente() throws Exception {
        String id = campo(criarOrcamento(c.token(RECEPCAO)), "$.id");
        assertThat(mvc.delete().uri("/api/v1/orcamentos/" + id).header("Authorization", "Bearer " + c.token(
                RECEPCAO))).hasStatus(204);
        assertThat(mvc.delete().uri("/api/v1/orcamentos/" + id).header("Authorization", "Bearer " + c.token(
                RECEPCAO))).hasStatus(204);
        assertThat(get("/api/v1/orcamentos/" + id)).hasStatus(404);
        assertThat(get("/api/v1/orcamentos")).bodyText().doesNotContain(id);
    }

    @Test
    void relatoriosSomamSoOQueFoiPagoEORepasseUsaOPercentual() throws Exception {
        String profissional = c.usuario(DERMATOLOGISTA).id().toString();
        String paga = novaCobranca(null, "500.00", profissional);
        novaCobranca(null, "900.00", profissional); // pendente: fica fora dos relatórios
        webhook(TOKEN_DO_WEBHOOK, evento("evt-" + java.util.UUID.randomUUID(), "PAGAMENTO_CONFIRMADO", campo(paga,
                "$.idExterno")));

        String faturamento = body(get("/api/v1/relatorios/faturamento"));
        assertThat(new BigDecimal(campo(faturamento, "$.total"))).isEqualByComparingTo("500.00");
        assertThat((Object) JsonPath.read(faturamento, "$.quantidade")).isEqualTo(1);

        assertThat(repasseDe(profissional)).isEqualByComparingTo("200.00"); // padrão de 40%
        assertThat(mvc.put().uri("/api/v1/profissionais/" + profissional + "/percentual-repasse").header(
                "Authorization", "Bearer " + c.token(FINANCEIRO)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"percentual\":50}"))
                .hasStatus(200);
        assertThat(repasseDe(profissional)).isEqualByComparingTo("250.00");
        assertThat(mvc.put().uri("/api/v1/profissionais/" + profissional + "/percentual-repasse").header(
                "Authorization", "Bearer " + c.token(FINANCEIRO)).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"percentual\":101}"))
                .hasStatus(400);

        assertThat(get("/api/v1/relatorios/receita-por-procedimento")).bodyText().contains("\"total\":500");
        assertThat(get("/api/v1/relatorios/faturamento?de=2030-02-01&ate=2030-01-01")).hasStatus(422);
        assertThat(get("/api/v1/relatorios/faturamento", c.token(RECEPCAO))).hasStatus(403);
    }

    private static java.util.Map<String, Object> pacoteDeTrezentosENoventa(String json) {
        java.util.List<java.util.Map<String, Object>> achados = JsonPath.read(json, "$[?(@.valorTotal == 390.0)]");
        assertThat(achados).hasSize(1);
        return achados.getFirst();
    }

    private BigDecimal repasseDe(String profissionalId) throws Exception {
        String lista = body(get("/api/v1/relatorios/repasse"));
        java.util.List<java.util.Map<String, Object>> achados = JsonPath.read(lista, "$[?(@.profissionalId == '"
                + profissionalId + "')]");
        assertThat(achados).hasSize(1);
        return new BigDecimal(achados.getFirst().get("repasse").toString());
    }

    private String criarOrcamento(String token) throws Exception {
        MvcTestResult r = mvc.post().uri("/api/v1/orcamentos").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpoOrcamento()).exchange();
        assertThat(r).hasStatus(201);
        return body(r);
    }

    private String corpoOrcamento() {
        return "{\"pacienteId\":\"" + c.pacienteId() + "\",\"validade\":\"2035-12-31\",\"desconto\":10,"
                + "\"observacao\":\"Fictício\",\"itens\":[{\"procedimentoId\":\"" + c.procedimentoId()
                + "\",\"quantidade\":2,\"precoUnitario\":200.00}]}";
    }

    /** Cria a cobrança pela API e devolve o JSON. Ela nasce sempre PENDENTE. */
    private String novaCobranca(String orcamentoId, String valor, String profissionalId) throws Exception {
        String corpo = "{\"pacienteId\":\"" + c.pacienteId() + "\",\"descricao\":\"Cobrança de teste\",\"valor\":"
                + valor + ",\"forma\":\"PIX\",\"vencimento\":\"2035-12-31\",\"procedimentoId\":\""
                + c.procedimentoId() + "\"" + (orcamentoId == null ? "" : ",\"orcamentoId\":\"" + orcamentoId + "\"")
                + (profissionalId == null ? "" : ",\"profissionalId\":\"" + profissionalId + "\"") + "}";
        MvcTestResult r = mvc.post().uri("/api/v1/cobrancas").header("Authorization", "Bearer " + c.token(RECEPCAO))
                .contentType(MediaType.APPLICATION_JSON).content(corpo).exchange();
        assertThat(r).hasStatus(201).bodyJson().extractingPath("$.status").isEqualTo("PENDENTE");
        return body(r);
    }

    private int publicados(String cobrancaId) {
        return jdbc.queryForObject("select count(*) from event_publication where event_type like '%PagamentoConfirmado'"
                + " and serialized_event like ?", Integer.class, "%" + cobrancaId + "%");
    }

    private static String evento(String id, String tipo, String idExterno) {
        return "{\"id\":\"" + id + "\",\"tipo\":\"" + tipo + "\",\"idExterno\":\"" + idExterno + "\"}";
    }

    private MvcTestResult webhook(String token, String corpo) {
        var req = mvc.post().uri("/api/v1/webhooks/pagamentos").contentType(MediaType.APPLICATION_JSON).content(
                corpo);
        if (token != null) {
            req = req.header("X-Webhook-Token", token);
        }
        return req.exchange();
    }

    private MvcTestResult post(String uri, String corpo, String token) {
        var req = mvc.post().uri(uri).header("Authorization", "Bearer " + token);
        if (corpo != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        return req.exchange();
    }

    private MvcTestResult get(String uri) {
        return get(uri, c.token(FINANCEIRO));
    }

    private MvcTestResult get(String uri, String token) {
        return mvc.get().uri(uri).header("Authorization", "Bearer " + token).exchange();
    }

    private static String body(MvcTestResult r) throws Exception {
        return r.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String campo(String json, String caminho) {
        return String.valueOf((Object) JsonPath.read(json, caminho));
    }
}
