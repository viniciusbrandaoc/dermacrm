package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.adapter.GatewayDePagamento;
import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.FormaDePagamento;
import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import br.com.dermacrm.financeiro.domain.Orcamento;
import br.com.dermacrm.financeiro.domain.StatusCobranca;
import br.com.dermacrm.financeiro.domain.StatusOrcamento;
import br.com.dermacrm.financeiro.repository.CobrancaRepository;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.financeiro.repository.OrcamentoRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cobranças: criação no gateway e cancelamento. Marcar como paga não está aqui de propósito: isso só
 * acontece pelo {@link WebhookDePagamentoService}.
 */
@Service
@Transactional
public class CobrancasService {

    public record NovaCobranca(UUID pacienteId, UUID orcamentoId, UUID procedimentoId, UUID profissionalId,
            String descricao, BigDecimal valor, FormaDePagamento forma, LocalDate vencimento) {
    }

    public record CobrancaView(Cobranca cobranca, String pacienteNome, String profissionalNome,
            String procedimentoNome) {
    }

    private final CobrancaRepository cobrancas;
    private final OrcamentoRepository orcamentos;
    private final ItemOrcamentoRepository itens;
    private final GatewayDePagamento gateway;
    private final PacientesApi pacientes;
    private final ProcedimentosApi procedimentos;
    private final AdministracaoApi administracao;

    CobrancasService(CobrancaRepository cobrancas, OrcamentoRepository orcamentos, ItemOrcamentoRepository itens,
            GatewayDePagamento gateway,
            PacientesApi pacientes, ProcedimentosApi procedimentos, AdministracaoApi administracao) {
        this.cobrancas = cobrancas;
        this.orcamentos = orcamentos;
        this.itens = itens;
        this.gateway = gateway;
        this.pacientes = pacientes;
        this.procedimentos = procedimentos;
        this.administracao = administracao;
    }

    @Transactional(readOnly = true)
    public List<CobrancaView> listar(UUID pacienteId, StatusCobranca status) {
        List<Cobranca> lista = pacienteId == null ? cobrancas.todas() : cobrancas.doPaciente(pacienteId);
        return montar(lista.stream().filter(c -> status == null || c.getStatus() == status).toList());
    }

    @Transactional(readOnly = true)
    public CobrancaView buscar(UUID id) {
        return montar(List.of(achar(id))).getFirst();
    }

    /** Profissionais que podem constar numa cobrança (base do repasse), só id e nome. */
    @Transactional(readOnly = true)
    public List<AdministracaoApi.Profissional> profissionais() {
        return administracao.profissionais();
    }

    public CobrancaView criar(NovaCobranca n) {
        pacientes.resumo(n.pacienteId()).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        if (n.vencimento().isBefore(LocalDate.now(OrcamentosService.FUSO))) {
            throw new Erros.RegraViolada("vencimento-passado", "O vencimento não pode estar no passado.");
        }
        if (n.orcamentoId() != null) {
            Orcamento o = orcamentos.findById(n.orcamentoId()).filter(x -> !x.excluido()).orElseThrow(
                    () -> new Erros.RegraViolada("orcamento-inexistente", "Orçamento não encontrado."));
            if (!o.getPacienteId().equals(n.pacienteId()) || o.getStatus() != StatusOrcamento.APROVADO) {
                throw new Erros.RegraViolada("orcamento-invalido",
                        "A cobrança precisa de um orçamento aprovado do mesmo paciente.");
            }
            // Quitar o orçamento com menos que o total (ou duas vezes) não é permitido.
            BigDecimal total = itens.findByOrcamentoId(o.getId()).stream().map(ItemOrcamento::subtotal).reduce(
                    BigDecimal.ZERO, BigDecimal::add).subtract(o.getDesconto());
            if (n.valor().compareTo(total) != 0) {
                throw new Erros.RegraViolada("valor-diferente-do-orcamento",
                        "O valor da cobrança deve ser o total do orçamento: " + total.toPlainString() + ".");
            }
            if (cobrancas.existeDoOrcamento(o.getId(), List.of(StatusCobranca.PENDENTE, StatusCobranca.PAGO))) {
                throw new Erros.Conflito("orcamento-ja-cobrado",
                        "Este orçamento já tem uma cobrança pendente ou paga.");
            }
        }
        if (n.procedimentoId() != null && !procedimentos.resumos(Set.of(n.procedimentoId())).containsKey(n
                .procedimentoId())) {
            throw new Erros.RegraViolada("procedimento-inexistente", "Procedimento não encontrado.");
        }
        if (n.profissionalId() != null && administracao.profissional(n.profissionalId()).isEmpty()) {
            throw new Erros.RegraViolada("profissional-inexistente", "Profissional não encontrado.");
        }
        var criada = gateway.criar(new GatewayDePagamento.Pedido(UUID.randomUUID().toString(), n.valor(), n.forma(), n
                .descricao(), n.vencimento()));
        Cobranca c = cobrancas.saveAndFlush(new Cobranca(new Cobranca.Dados(n.pacienteId(), n.orcamentoId(), n
                .procedimentoId(), n.profissionalId(), n.descricao(), n.valor(), n.forma(), n.vencimento(),
                criada
                        .idExterno(),
                criada.linkPagamento())));
        return buscar(c.getId());
    }

    public CobrancaView cancelar(UUID id) {
        Cobranca c = achar(id);
        c.cancelar(Instant.now());
        gateway.cancelar(c.getIdExterno());
        return buscar(id);
    }

    private Cobranca achar(UUID id) {
        return cobrancas.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Cobrança"));
    }

    private List<CobrancaView> montar(List<Cobranca> lista) {
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<UUID, PacientesApi.PacienteResumo> nomesPacientes = pacientes.resumos(lista.stream().map(
                Cobranca::getPacienteId).collect(Collectors.toSet()));
        Map<UUID, String> profissionais = administracao.profissionais().stream().collect(Collectors.toMap(
                AdministracaoApi.Profissional::id, AdministracaoApi.Profissional::nome));
        Map<UUID, ProcedimentosApi.ProcedimentoResumo> procs = procedimentos.resumos(lista.stream().map(
                Cobranca::getProcedimentoId).filter(Objects::nonNull).collect(Collectors.toSet()));
        return lista.stream().map(c -> {
            PacientesApi.PacienteResumo p = nomesPacientes.get(c.getPacienteId());
            var proc = c.getProcedimentoId() == null ? null : procs.get(c.getProcedimentoId());
            return new CobrancaView(c, p == null ? null : p.nome(), c.getProfissionalId() == null
                    ? null
                    : profissionais.get(c.getProfissionalId()), proc == null ? null : proc.nome());
        }).toList();
    }
}
