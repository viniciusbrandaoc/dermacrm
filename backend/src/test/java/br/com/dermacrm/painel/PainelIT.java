package br.com.dermacrm.painel;

import static br.com.dermacrm.compartilhado.seguranca.Perfil.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.dermacrm.Cenario;
import br.com.dermacrm.Cenario.ClinicaDeTeste;
import br.com.dermacrm.TesteDeIntegracao;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * Fase 7: cada indicador do painel confere com SQL direto sobre um cenário pequeno e conhecido (março de 2020, bem
 * longe dos dados do {@link Cenario}). Fuso da clínica: America/Sao_Paulo (UTC-3).
 *
 * <pre>
 * Agendamentos no período: P1 REALIZADO x2, P2 REALIZADO, P2 FALTOU, P1 CANCELADO, P1 AGENDADO (mais 1 fora)
 *   ocupação = 3/6 = 50,0   faltas = 1/(3+1) = 25,0   retenção = 1 recorrente (P1)/2 atendidos = 50,0
 * Leads criados no período: 4, 1 convertido -> 25,0 (um lead de fevereiro fica de fora)
 * Cobranças pagas: 300 + 100 no procedimento, 50 sem procedimento (pendente e de abril ficam de fora)
 * </pre>
 */
@TesteDeIntegracao
class PainelIT {

    static final String PERIODO = "?de=2020-03-01&ate=2020-03-31";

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
        agendamento(c.pacienteId(), "REALIZADO", "2020-03-02T13:00:00Z");
        agendamento(c.pacienteId(), "REALIZADO", "2020-03-03T13:00:00Z");
        agendamento(c.outroPacienteId(), "REALIZADO", "2020-03-04T13:00:00Z");
        agendamento(c.outroPacienteId(), "FALTOU", "2020-03-05T13:00:00Z");
        agendamento(c.pacienteId(), "CANCELADO", "2020-03-06T13:00:00Z");
        agendamento(c.pacienteId(), "AGENDADO", "2020-03-07T13:00:00Z");
        agendamento(c.pacienteId(), "REALIZADO", "2020-04-02T13:00:00Z");
        lead("NOVO", "2020-03-02T13:00:00Z");
        lead("NOVO", "2020-03-03T13:00:00Z");
        lead("PERDIDO", "2020-03-04T13:00:00Z");
        lead("CONVERTIDO", "2020-03-05T13:00:00Z");
        lead("CONVERTIDO", "2020-02-20T13:00:00Z");
        cobranca("PAGO", "300.00", c.procedimentoId(), "2020-03-10T15:00:00Z");
        cobranca("PAGO", "100.00", c.procedimentoId(), "2020-03-11T15:00:00Z");
        cobranca("PAGO", "50.00", null, "2020-03-12T15:00:00Z");
        cobranca("PENDENTE", "999.00", c.procedimentoId(), null);
        cobranca("PAGO", "70.00", c.procedimentoId(), "2020-04-10T15:00:00Z");
    }

    @Test
    void administradorVeTodosOsIndicadoresIguaisAoSql() throws Exception {
        String json = body(get(PERIODO, c.token(ADMINISTRADOR)));

        long total = sql("select count(*) from agendamento where clinica_id = ? and inicio >= '2020-03-01T03:00Z'"
                + " and inicio < '2020-04-01T03:00Z'");
        long realizados = sql("select count(*) from agendamento where clinica_id = ? and status = 'REALIZADO'"
                + " and inicio >= '2020-03-01T03:00Z' and inicio < '2020-04-01T03:00Z'");
        long faltas = sql("select count(*) from agendamento where clinica_id = ? and status = 'FALTOU'"
                + " and inicio >= '2020-03-01T03:00Z' and inicio < '2020-04-01T03:00Z'");
        long atendidos = sql("select count(distinct paciente_id) from agendamento where clinica_id = ?"
                + " and status = 'REALIZADO' and inicio >= '2020-03-01T03:00Z' and inicio < '2020-04-01T03:00Z'");
        long recorrentes = sql("select count(*) from (select paciente_id from agendamento where clinica_id = ?"
                + " and status = 'REALIZADO' and inicio >= '2020-03-01T03:00Z' and inicio < '2020-04-01T03:00Z'"
                + " group by paciente_id having count(*) >= 2) t");
        long leads = sql("select count(*) from lead where clinica_id = ? and criado_em >= '2020-03-01T03:00Z'"
                + " and criado_em < '2020-04-01T03:00Z'");
        long convertidos = sql("select count(*) from lead where clinica_id = ? and status = 'CONVERTIDO'"
                + " and criado_em >= '2020-03-01T03:00Z' and criado_em < '2020-04-01T03:00Z'");
        BigDecimal receitaDoProcedimento = jdbc.queryForObject("select sum(valor) from cobranca where clinica_id = ?"
                + " and status = 'PAGO' and procedimento_id = ? and pago_em >= '2020-03-01T03:00Z'"
                + " and pago_em < '2020-04-01T03:00Z'", BigDecimal.class, c.id(), c.procedimentoId());

        assertThat(new long[]{total, realizados, faltas, atendidos, recorrentes, leads, convertidos})
                .containsExactly(6, 3, 1, 2, 1, 4, 1);
        assertTaxa(json, "ocupacaoDaAgenda", 50.0, realizados, total);
        assertTaxa(json, "taxaDeFaltas", 25.0, faltas, realizados + faltas);
        assertTaxa(json, "retencao", 50.0, recorrentes, atendidos);
        assertTaxa(json, "conversaoDeLeads", 25.0, convertidos, leads);
        assertThat(receitaDoProcedimento).isEqualByComparingTo("400.00");
        assertThat(JsonPath.<Integer>read(json, "$.receitaPorProcedimento.length()")).isEqualTo(2);
        assertThat(new BigDecimal(JsonPath.<Object>read(json, "$.receitaPorProcedimento[0].total").toString()))
                .isEqualByComparingTo(receitaDoProcedimento);
        assertThat(JsonPath.<String>read(json, "$.receitaPorProcedimento[1].procedimento")).isEqualTo(
                "Sem procedimento");
        assertThat(new BigDecimal(JsonPath.<Object>read(json, "$.receitaPorProcedimento[1].total").toString()))
                .isEqualByComparingTo("50.00");
        // 31 dias no gráfico; 5 agendamentos não cancelados nos dias 2 a 5 e 7 (dia 6 só tem o cancelado).
        assertThat(JsonPath.<Integer>read(json, "$.agendamentosPorDia.length()")).isEqualTo(31);
        assertThat(JsonPath.<Integer>read(json, "$.agendamentosPorDia[1].quantidade")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(json, "$.agendamentosPorDia[5].quantidade")).isEqualTo(0);
        assertThat(JsonPath.<java.util.List<Integer>>read(json, "$.agendamentosPorDia[*].quantidade").stream()
                .mapToInt(Integer::intValue).sum()).isEqualTo(5);
    }

    @Test
    void cadaPerfilSoVeOsIndicadoresDaSuaPermissao() throws Exception {
        String dermato = body(get(PERIODO, c.token(DERMATOLOGISTA)));
        assertThat(visiveis(dermato)).containsExactlyInAnyOrder("ocupacaoDaAgenda", "taxaDeFaltas", "retencao",
                "agendamentosPorDia");
        String recepcao = body(get(PERIODO, c.token(RECEPCAO)));
        assertThat(visiveis(recepcao)).containsExactlyInAnyOrder("ocupacaoDaAgenda", "taxaDeFaltas",
                "conversaoDeLeads", "agendamentosPorDia");
        String enfermagem = body(get(PERIODO, c.token(ENFERMAGEM)));
        assertThat(visiveis(enfermagem)).containsExactlyInAnyOrder("ocupacaoDaAgenda", "agendamentosPorDia");
        String financeiro = body(get(PERIODO, c.token(FINANCEIRO)));
        assertThat(visiveis(financeiro)).containsExactlyInAnyOrder("ocupacaoDaAgenda", "taxaDeFaltas", "retencao",
                "conversaoDeLeads", "receitaPorProcedimento", "agendamentosPorDia");
    }

    @Test
    void unidadeFiltraAAgendaEUnidadeDesconhecidaDaZero() throws Exception {
        String propria = body(get(PERIODO + "&unidadeId=" + c.unidadeId(), c.token(ADMINISTRADOR)));
        assertThat(JsonPath.<Integer>read(propria, "$.ocupacaoDaAgenda.total")).isEqualTo(6);
        String outra = body(get(PERIODO + "&unidadeId=" + UUID.randomUUID(), c.token(ADMINISTRADOR)));
        assertThat(JsonPath.<Integer>read(outra, "$.ocupacaoDaAgenda.total")).isZero();
        assertThat(JsonPath.<Double>read(outra, "$.ocupacaoDaAgenda.percentual")).isZero();
    }

    @Test
    void periodoInvalidoDevolve422ESemTokenDevolve401() {
        assertThat(get("?de=2020-03-31&ate=2020-03-01", c.token(ADMINISTRADOR))).hasStatus(422);
        assertThat(mvc.get().uri("/api/v1/painel").exchange()).hasStatus(401);
    }

    @Test
    void outraClinicaNaoEnxergaOsNumeros() throws Exception {
        ClinicaDeTeste outra = cenario.novaClinica();
        String json = body(get(PERIODO, outra.token(ADMINISTRADOR)));
        assertThat(JsonPath.<Integer>read(json, "$.ocupacaoDaAgenda.total")).isZero();
        assertThat(JsonPath.<Integer>read(json, "$.conversaoDeLeads.total")).isZero();
        assertThat(JsonPath.<Integer>read(json, "$.receitaPorProcedimento.length()")).isZero();
    }

    private static void assertTaxa(String json, String campo, double percentual, long parte, long total) {
        assertThat(JsonPath.<Double>read(json, "$." + campo + ".percentual")).isEqualTo(percentual);
        assertThat(JsonPath.<Integer>read(json, "$." + campo + ".parte").longValue()).isEqualTo(parte);
        assertThat(JsonPath.<Integer>read(json, "$." + campo + ".total").longValue()).isEqualTo(total);
    }

    private static java.util.List<String> visiveis(String json) {
        java.util.Map<String, Object> mapa = JsonPath.read(json, "$");
        return mapa.entrySet().stream().filter(e -> e.getValue() != null && !e.getKey().equals("periodo")).map(
                java.util.Map.Entry::getKey).toList();
    }

    private long sql(String consulta) {
        return jdbc.queryForObject(consulta, Long.class, c.id());
    }

    private MvcTestResult get(String consulta, String token) {
        return mvc.get().uri("/api/v1/painel" + consulta).header("Authorization", "Bearer " + token).exchange();
    }

    private static String body(MvcTestResult r) throws Exception {
        assertThat(r).hasStatus(200);
        return r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    // Os horários não se sobrepõem: o banco tem restrição de exclusão por profissional e sala.
    private void agendamento(UUID pacienteId, String status, String inicio) {
        jdbc.update("insert into agendamento (id, clinica_id, paciente_id, profissional_id, sala_id, tipo, status,"
                + " inicio, fim, criado_em, atualizado_em) values (?, ?, ?, ?, ?, 'CONSULTA', ?, ?::timestamptz,"
                + " ?::timestamptz + interval '30 minutes', now(), now())", UUID.randomUUID(), c.id(), pacienteId,
                c
                        .usuario(DERMATOLOGISTA).id(),
                c.salaId(), status, inicio, inicio);
    }

    private void lead(String status, String criadoEm) {
        jdbc.update("insert into lead (id, clinica_id, nome, telefone, origem, status, motivo_perda, criado_em,"
                + " atualizado_em) values (?, ?, 'Lead Fictício', '(61) 90000-0000', 'SITE', ?, ?, ?::timestamptz,"
                + " ?::timestamptz)", UUID.randomUUID(), c.id(), status, "PERDIDO".equals(status) ? "Preço" : null,
                criadoEm, criadoEm);
    }

    private void cobranca(String status, String valor, UUID procedimentoId, String pagoEm) {
        String idExterno = "pay_painel_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.update("insert into cobranca (id, clinica_id, paciente_id, procedimento_id, descricao, valor, forma,"
                + " status, vencimento, id_externo, link_pagamento, pago_em, criado_em, atualizado_em) values (?, ?,"
                + " ?, ?, 'Cobrança fictícia', ?::numeric, 'PIX', ?, date '2020-04-30', ?, 'https://pagamento"
                + ".exemplo.invalid/x', ?::timestamptz, now(), now())", UUID.randomUUID(), c.id(), c.pacienteId(),
                procedimentoId, valor, status, idExterno, pagoEm);
    }
}
