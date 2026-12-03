package br.com.dermacrm.procedimentos.service;

import br.com.dermacrm.compartilhado.dominio.LinhaDeExportacao;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentoRealizado;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import br.com.dermacrm.procedimentos.domain.Pacote;
import br.com.dermacrm.procedimentos.domain.Procedimento;
import br.com.dermacrm.procedimentos.domain.SessaoPacote;
import br.com.dermacrm.procedimentos.domain.StatusPacote;
import br.com.dermacrm.procedimentos.repository.AplicacaoProdutoRepository;
import br.com.dermacrm.procedimentos.repository.PacoteRepository;
import br.com.dermacrm.procedimentos.repository.ProcedimentoRepository;
import br.com.dermacrm.procedimentos.repository.SessaoPacoteRepository;
import br.com.dermacrm.procedimentos.repository.TermoConsentimentoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Venda de pacotes e o ciclo da sessão (reservar, devolver, consumir). A reserva trava a linha do
 * pacote; o CHECK de saldo e a unicidade da sessão por agendamento garantem no banco o que a trava
 * garante no serviço.
 */
@Service
@Transactional
public class PacotesService implements ProcedimentosApi {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final PacoteRepository pacotes;
    private final SessaoPacoteRepository sessoes;
    private final ProcedimentoRepository procedimentos;
    private final PacientesApi pacientes;
    private final ApplicationEventPublisher eventos;
    private final TermoConsentimentoRepository termos;
    private final AplicacaoProdutoRepository aplicacoes;

    PacotesService(PacoteRepository pacotes, SessaoPacoteRepository sessoes, ProcedimentoRepository procedimentos,
            PacientesApi pacientes, ApplicationEventPublisher eventos, TermoConsentimentoRepository termos,
            AplicacaoProdutoRepository aplicacoes) {
        this.termos = termos;
        this.aplicacoes = aplicacoes;
        this.pacotes = pacotes;
        this.sessoes = sessoes;
        this.procedimentos = procedimentos;
        this.pacientes = pacientes;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<Pacote> doPaciente(UUID pacienteId) {
        exigirPaciente(pacienteId);
        return pacotes.doPaciente(pacienteId);
    }

    @Override
    public UUID venderPacote(UUID pacienteId, UUID procedimentoId, int quantidade, BigDecimal valorTotal,
            LocalDate validade) {
        return vender(pacienteId, procedimentoId, quantidade, valorTotal, validade).getId();
    }

    @Override
    public void marcarPacotesPagos(Collection<UUID> pacoteIds, Instant pagoEm) {
        pacotes.findAllById(pacoteIds).forEach(p -> p.marcarPago(pagoEm));
    }

    @Override
    public void desmarcarPacotesPagos(Collection<UUID> pacoteIds) {
        pacotes.findAllById(pacoteIds).forEach(Pacote::desmarcarPago);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProcedimentoResumo> ativos() {
        return procedimentos.listar(false).stream().map(PacotesService::resumo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ProcedimentoResumo> resumos(Collection<UUID> ids) {
        return procedimentos.findAllById(ids).stream().collect(Collectors.toMap(Procedimento::getId,
                PacotesService::resumo));
    }

    private static ProcedimentoResumo resumo(Procedimento p) {
        return new ProcedimentoResumo(p.getId(), p.getNome(), p.getPreco(), p.isAtivo());
    }

    public Pacote vender(UUID pacienteId, UUID procedimentoId, int quantidade, BigDecimal valorTotal,
            LocalDate validade) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        exigirProcedimentoAtivo(procedimentoId);
        if (validade.isBefore(LocalDate.now(FUSO))) {
            throw new Erros.RegraViolada("validade-passada", "A validade do pacote não pode estar no passado.");
        }
        return pacotes.save(new Pacote(pacienteId, procedimentoId, quantidade, valorTotal, validade));
    }

    public Pacote cancelar(UUID id, UUID por, String motivo) {
        Pacote p = pacotes.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Pacote"));
        if (p.getCanceladoEm() != null) {
            throw new Erros.RegraViolada("pacote-cancelado", "O pacote já está cancelado.");
        }
        p.cancelar(por, motivo);
        return p;
    }

    @Override
    @Transactional(readOnly = true)
    public void exigirProcedimentoAtivo(UUID procedimentoId) {
        procedimentos.findById(procedimentoId).filter(p -> p.isAtivo()).orElseThrow(() -> new Erros.RegraViolada(
                "procedimento-inexistente", "Procedimento não encontrado ou desativado."));
    }

    @Override
    @Transactional(readOnly = true)
    public void exigirPacoteValidoEm(UUID pacoteId, Instant inicio) {
        Pacote p = pacotes.findById(pacoteId).orElseThrow(() -> new Erros.RegraViolada("pacote-inexistente",
                "Pacote não encontrado."));
        switch (p.status(inicio.atZone(FUSO).toLocalDate())) {
            case CANCELADO -> throw new Erros.RegraViolada("pacote-cancelado", "O pacote está cancelado.");
            case VENCIDO -> throw new Erros.RegraViolada("pacote-vencido", "O pacote vence antes deste atendimento.");
            default -> {
            }
        }
    }

    @Override
    public UUID reservarSessao(UUID pacoteId, UUID pacienteId, UUID agendamentoId, Instant inicio) {
        Pacote p = pacotes.travar(pacoteId).orElseThrow(() -> new Erros.RegraViolada("pacote-inexistente",
                "Pacote não encontrado."));
        if (!p.getPacienteId().equals(pacienteId)) {
            throw new Erros.RegraViolada("pacote-de-outro-paciente", "O pacote pertence a outro paciente.");
        }
        StatusPacote status = p.status(inicio.atZone(FUSO).toLocalDate());
        switch (status) {
            case CANCELADO -> throw new Erros.RegraViolada("pacote-cancelado", "O pacote está cancelado.");
            case VENCIDO -> throw new Erros.RegraViolada("pacote-vencido", "O pacote vence antes deste atendimento.");
            case ESGOTADO -> throw new Erros.RegraViolada("saldo-zerado", "O pacote não tem mais sessões.");
            case ATIVO -> {
            }
        }
        if (sessoes.findByAgendamentoId(agendamentoId).isPresent()) {
            throw new Erros.RegraViolada("sessao-ja-reservada", "Este agendamento já usa uma sessão de pacote.");
        }
        p.usarSessao();
        sessoes.save(new SessaoPacote(pacoteId, agendamentoId));
        return p.getProcedimentoId();
    }

    @Override
    public void devolverSessao(UUID agendamentoId) {
        sessoes.findByAgendamentoId(agendamentoId).ifPresent(s -> {
            // A trava do pacote vale também aqui: devolução e reserva simultâneas não se atropelam.
            Pacote p = pacotes.travar(s.getPacoteId()).orElseThrow();
            if (s.devolver()) {
                p.devolverSessao();
            }
        });
    }

    @Override
    public void registrarRealizacao(Realizacao r) {
        sessoes.findByAgendamentoId(r.agendamentoId()).ifPresent(SessaoPacote::consumir);
        eventos.publishEvent(new ProcedimentoRealizado(r.agendamentoId(), r.clinicaId(), r.pacienteId(), r
                .profissionalId(), r.procedimentoId(), r.pacoteId(), r.realizadoEm()));
    }

    private void exigirPaciente(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, List<Map<String, Object>>> dadosDoTitular(UUID pacienteId) {
        var linhasDePacote = pacotes.doPaciente(pacienteId).stream().map(p -> LinhaDeExportacao.de("id", p.getId(),
                "procedimentoId", p.getProcedimentoId(), "quantidade", p.getQuantidade(), "sessoesUsadas", p
                        .getSessoesUsadas(),
                "valorTotal", p.getValorTotal(), "validade", p.getValidade(), "pagoEm", p
                        .getPagoEm(),
                "canceladoEm", p.getCanceladoEm(), "motivoCancelamento", p
                        .getMotivoCancelamento()))
                .toList();
        var linhasDeTermo = termos.doPaciente(pacienteId).stream().map(t -> LinhaDeExportacao.de("id", t.getId(),
                "titulo", t.getTitulo(), "conteudo", t.getConteudo(), "versaoTexto", t.getVersaoTexto(),
                "nomeAssinante", t.getNomeAssinante(), "assinadoEm", t.getAssinadoEm())).toList();
        var linhasDeProduto = aplicacoes.doPaciente(pacienteId).stream().map(a -> LinhaDeExportacao.de("id", a.getId(),
                "produtoId", a.getProdutoId(), "lote", a.getLote(), "validade", a.getValidade(), "quantidade", a
                        .getQuantidade(),
                "aplicadoEm", a.getAplicadoEm())).toList();
        return Map.of("pacotes", linhasDePacote, "termos", linhasDeTermo, "produtosAplicados", linhasDeProduto);
    }
}
