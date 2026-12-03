package br.com.dermacrm.painel.service;

import static br.com.dermacrm.compartilhado.seguranca.Permissao.PAINEL_AGENDA;
import static br.com.dermacrm.compartilhado.seguranca.Permissao.PAINEL_CONVERSAO;
import static br.com.dermacrm.compartilhado.seguranca.Permissao.PAINEL_FALTAS;
import static br.com.dermacrm.compartilhado.seguranca.Permissao.PAINEL_RECEITA;
import static br.com.dermacrm.compartilhado.seguranca.Permissao.PAINEL_RETENCAO;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.agenda.AgendaApi;
import br.com.dermacrm.compartilhado.seguranca.Permissao;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.FinanceiroApi;
import br.com.dermacrm.painel.controller.PainelDtos.*;
import br.com.dermacrm.relacionamento.RelacionamentoApi;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Indicadores do painel. Fórmulas (todas em percentual, uma casa):
 * <ul>
 * <li>Ocupação da agenda: agendamentos realizados sobre o total de agendamentos do período. A clínica
 * ainda não cadastra horário de funcionamento das salas, então não há "horas disponíveis" para dividir.</li>
 * <li>Taxa de faltas: FALTOU sobre (REALIZADO + FALTOU).</li>
 * <li>Conversão de leads: leads convertidos sobre leads criados no período.</li>
 * <li>Retenção: pacientes com 2 ou mais atendimentos realizados sobre pacientes com algum atendimento
 * realizado.</li>
 * <li>Receita por procedimento: cobranças pagas no período.</li>
 * </ul>
 * O filtro de unidade vale para os indicadores de agenda (pela sala do agendamento). Leads e cobranças não têm
 * unidade e seguem a clínica inteira.
 */
@Service
@Transactional(readOnly = true)
public class PainelService {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final long PADRAO_DE_DIAS = 30;
    private static final long MAXIMO_DE_DIAS = 366;

    private final AgendaApi agenda;
    private final RelacionamentoApi relacionamento;
    private final FinanceiroApi financeiro;
    private final AdministracaoApi administracao;

    PainelService(AgendaApi agenda, RelacionamentoApi relacionamento, FinanceiroApi financeiro,
            AdministracaoApi administracao) {
        this.agenda = agenda;
        this.relacionamento = relacionamento;
        this.financeiro = financeiro;
        this.administracao = administracao;
    }

    /** Padrão: últimos 30 dias, hoje incluído. Indicador que o chamador não pode ver vem nulo. */
    public PainelDto painel(LocalDate de, LocalDate ate, UUID unidadeId, Set<Permissao> permissoes) {
        LocalDate fim = ate == null ? LocalDate.now(FUSO) : ate;
        LocalDate inicio = de == null ? fim.minusDays(PADRAO_DE_DIAS - 1) : de;
        if (inicio.isAfter(fim) || ChronoUnit.DAYS.between(inicio, fim) > MAXIMO_DE_DIAS) {
            throw new Erros.RegraViolada("periodo-invalido", "Informe um período válido de até um ano.");
        }
        var instanteDe = inicio.atStartOfDay(FUSO).toInstant();
        var instanteAte = fim.plusDays(1).atStartOfDay(FUSO).toInstant();
        Set<UUID> salas = unidadeId == null
                ? null
                : administracao.salas().stream().filter(s -> unidadeId.equals(s
                        .unidadeId())).map(AdministracaoApi.Recurso::id).collect(Collectors.toSet());

        boolean precisaDaAgenda = Stream.of(PAINEL_AGENDA, PAINEL_FALTAS, PAINEL_RETENCAO).anyMatch(
                permissoes::contains);
        AgendaApi.Indicadores ag = precisaDaAgenda ? agenda.indicadores(instanteDe, instanteAte, salas, FUSO) : null;

        TaxaDto conversao = null;
        if (permissoes.contains(PAINEL_CONVERSAO)) {
            var leads = relacionamento.conversaoDeLeads(instanteDe, instanteAte);
            conversao = taxa(leads.convertidos(), leads.criados());
        }
        List<ReceitaPorProcedimentoDto> receita = null;
        if (permissoes.contains(PAINEL_RECEITA)) {
            receita = financeiro.receitaPorProcedimento(inicio, fim).stream().map(r -> new ReceitaPorProcedimentoDto(r
                    .nome(), r.total())).toList();
        }
        boolean vendoAgenda = permissoes.contains(PAINEL_AGENDA);
        return new PainelDto(new PeriodoDto(inicio, fim), unidadeId,
                vendoAgenda ? taxa(ag.realizados(), ag.total()) : null,
                permissoes.contains(PAINEL_FALTAS) ? taxa(ag.faltas(), ag.realizados() + ag.faltas()) : null,
                conversao,
                permissoes.contains(PAINEL_RETENCAO) ? taxa(ag.pacientesRecorrentes(), ag.pacientesAtendidos()) : null,
                receita, vendoAgenda ? porDia(inicio, fim, ag.ativosPorDia()) : null);
    }

    private static TaxaDto taxa(long parte, long total) {
        double percentual = total == 0 ? 0 : Math.round(parte * 1000.0 / total) / 10.0;
        return new TaxaDto(percentual, parte, total);
    }

    /** Todos os dias do período aparecem, inclusive os sem agendamento, para a linha do gráfico não pular. */
    private static List<AgendamentosNoDiaDto> porDia(LocalDate de, LocalDate ate, Map<LocalDate, Long> contagem) {
        return de.datesUntil(ate.plusDays(1)).map(d -> new AgendamentosNoDiaDto(d, contagem.getOrDefault(d, 0L)))
                .toList();
    }
}
