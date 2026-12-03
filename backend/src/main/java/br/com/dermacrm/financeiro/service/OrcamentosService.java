package br.com.dermacrm.financeiro.service;

import br.com.dermacrm.administracao.AdministracaoApi;
import br.com.dermacrm.compartilhado.pdf.DocumentoPdf;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import br.com.dermacrm.financeiro.domain.Orcamento;
import br.com.dermacrm.financeiro.domain.StatusOrcamento;
import br.com.dermacrm.financeiro.repository.ItemOrcamentoRepository;
import br.com.dermacrm.financeiro.repository.OrcamentoRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orçamentos: rascunho, envio, aprovação e recusa. Aprovar pode vender os pacotes pela API de
 * procedimentos, na mesma transação: se a venda falhar, a aprovação inteira é desfeita.
 */
@Service
@Transactional
public class OrcamentosService {

    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final int MESES_DE_VALIDADE_DO_PACOTE = 6;

    /** Linha pedida pela tela. Sem preço, vale o preço de tabela do catálogo. */
    public record ItemDados(UUID procedimentoId, int quantidade, BigDecimal precoUnitario) {
    }

    public record ItemView(ItemOrcamento item, String procedimentoNome) {
        public BigDecimal subtotal() {
            return item.subtotal();
        }
    }

    public record OrcamentoView(Orcamento orcamento, String pacienteNome, List<ItemView> itens, BigDecimal subtotal,
            BigDecimal total) {
    }

    private final OrcamentoRepository orcamentos;
    private final ItemOrcamentoRepository itens;
    private final PacientesApi pacientes;
    private final ProcedimentosApi procedimentos;
    private final AdministracaoApi administracao;

    /** PDF pronto para baixar. */
    public record ArquivoPdf(String nome, byte[] conteudo) {
    }

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    OrcamentosService(OrcamentoRepository orcamentos, ItemOrcamentoRepository itens, PacientesApi pacientes,
            ProcedimentosApi procedimentos, AdministracaoApi administracao) {
        this.administracao = administracao;
        this.orcamentos = orcamentos;
        this.itens = itens;
        this.pacientes = pacientes;
        this.procedimentos = procedimentos;
    }

    @Transactional(readOnly = true)
    public List<OrcamentoView> listar(UUID pacienteId, StatusOrcamento status) {
        List<Orcamento> lista = pacienteId == null ? orcamentos.ativos() : orcamentos.doPaciente(pacienteId);
        return montar(lista.stream().filter(o -> status == null || o.getStatus() == status).toList());
    }

    @Transactional(readOnly = true)
    public OrcamentoView buscar(UUID id) {
        return montar(List.of(achar(id))).getFirst();
    }

    /** Proposta em PDF: itens, desconto, total e validade. */
    @Transactional(readOnly = true)
    public ArquivoPdf pdf(UUID id) {
        OrcamentoView v = buscar(id);
        Orcamento o = v.orcamento();
        NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));
        String clinica = administracao.cabecalhoDeDocumento(UsuarioAtual.obrigatorio().id()).map(
                AdministracaoApi.CabecalhoDeDocumento::clinicaNome).orElse("Clínica");
        List<List<String>> linhas = v.itens().stream().map(i -> List.of(i.procedimentoNome() == null
                ? "Procedimento"
                : i.procedimentoNome(), String.valueOf(i.item().getQuantidade()),
                moeda.format(i.item()
                        .getPrecoUnitario()),
                moeda.format(i.subtotal()))).toList();
        DocumentoPdf doc = DocumentoPdf.novo(clinica, "Orçamento").campo("Paciente", v.pacienteNome() == null
                ? ""
                : v.pacienteNome()).campo("Válido até", DATA.format(o.getValidade())).espaco().tabela(List.of(
                        "Procedimento", "Qtd", "Valor unitário", "Subtotal"), linhas, new float[]{5, 1, 2, 2})
                .espaco().campo("Subtotal", moeda.format(v.subtotal())).campo("Desconto", moeda.format(o
                        .getDesconto()))
                .campo("Total", moeda.format(v.total()));
        if (o.getObservacao() != null) {
            doc.espaco().campo("Observação", o.getObservacao());
        }
        return new ArquivoPdf("orcamento-" + id.toString().substring(0, 8) + ".pdf", doc.gerar());
    }

    /** Pacientes ativos (id e nome) para o seletor do formulário, para quem não tem acesso à lista de pacientes. */
    @Transactional(readOnly = true)
    public List<PacientesApi.PacienteResumo> pacientesParaSelecao() {
        return pacientes.ativos(500);
    }

    public OrcamentoView criar(UUID pacienteId, Orcamento.Dados dados, List<ItemDados> linhas) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        exigirValidadeFutura(dados.validade());
        Orcamento o = orcamentos.save(new Orcamento(pacienteId, dados));
        gravarItens(o, linhas);
        return buscar(o.getId());
    }

    public OrcamentoView atualizar(UUID id, Orcamento.Dados dados, List<ItemDados> linhas) {
        Orcamento o = achar(id);
        exigirValidadeFutura(dados.validade());
        o.atualizar(dados);
        itens.deleteByOrcamentoId(id);
        itens.flush();
        gravarItens(o, linhas);
        return buscar(id);
    }

    public void excluir(UUID id) {
        orcamentos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Orçamento")).excluir(Instant.now());
    }

    public OrcamentoView enviar(UUID id) {
        achar(id).enviar(Instant.now());
        return buscar(id);
    }

    public OrcamentoView recusar(UUID id) {
        achar(id).recusar(Instant.now());
        return buscar(id);
    }

    public OrcamentoView aprovar(UUID id, boolean gerarPacotes) {
        Orcamento o = achar(id);
        if (o.getValidade().isBefore(hoje())) {
            throw new Erros.RegraViolada("orcamento-vencido", "O orçamento venceu e não pode mais ser aprovado.");
        }
        o.aprovar(Instant.now());
        if (gerarPacotes) {
            List<ItemOrcamento> linhas = itens.findByOrcamentoId(id);
            BigDecimal subtotal = linhas.stream().map(ItemOrcamento::subtotal).reduce(BigDecimal.ZERO,
                    BigDecimal::add);
            BigDecimal total = subtotal.subtract(o.getDesconto());
            for (ItemOrcamento item : linhas) {
                // O desconto é rateado entre os itens na proporção do subtotal de cada um.
                BigDecimal valor = subtotal.signum() == 0
                        ? BigDecimal.ZERO
                        : item.subtotal().multiply(total).divide(subtotal, 2, RoundingMode.HALF_UP);
                item.vincularPacote(procedimentos.venderPacote(o.getPacienteId(), item.getProcedimentoId(), item
                        .getQuantidade(), valor, hoje().plusMonths(MESES_DE_VALIDADE_DO_PACOTE)));
            }
        }
        return buscar(id);
    }

    private void gravarItens(Orcamento o, List<ItemDados> linhas) {
        Map<UUID, ProcedimentosApi.ProcedimentoResumo> catalogo = procedimentos.resumos(linhas.stream().map(
                ItemDados::procedimentoId).toList());
        BigDecimal subtotal = BigDecimal.ZERO;
        for (ItemDados l : linhas) {
            ProcedimentosApi.ProcedimentoResumo p = catalogo.get(l.procedimentoId());
            if (p == null || !p.ativo()) {
                throw new Erros.RegraViolada("procedimento-inexistente", "Procedimento não encontrado ou desativado.");
            }
            BigDecimal preco = l.precoUnitario() == null ? p.preco() : l.precoUnitario();
            ItemOrcamento item = new ItemOrcamento(o.getId(), p.id(), l.quantidade(), preco);
            itens.save(item);
            subtotal = subtotal.add(item.subtotal());
        }
        if (o.getDesconto().compareTo(subtotal) > 0) {
            throw new Erros.RegraViolada("desconto-maior-que-o-total",
                    "O desconto não pode passar do total dos itens.");
        }
    }

    private Orcamento achar(UUID id) {
        return orcamentos.findById(id).filter(o -> !o.excluido()).orElseThrow(() -> new Erros.NaoEncontrado(
                "Orçamento"));
    }

    private void exigirValidadeFutura(LocalDate validade) {
        if (validade.isBefore(hoje())) {
            throw new Erros.RegraViolada("validade-passada", "A validade do orçamento não pode estar no passado.");
        }
    }

    private static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }

    /** Monta as visões em lote: uma consulta de itens, uma de pacientes e uma de procedimentos. */
    private List<OrcamentoView> montar(List<Orcamento> lista) {
        if (lista.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<ItemOrcamento>> porOrcamento = itens.findByOrcamentoIdIn(lista.stream().map(Orcamento::getId)
                .toList()).stream().collect(Collectors.groupingBy(ItemOrcamento::getOrcamentoId));
        Map<UUID, PacientesApi.PacienteResumo> nomesPacientes = pacientes.resumos(lista.stream().map(
                Orcamento::getPacienteId).collect(Collectors.toSet()));
        Collection<UUID> idsProcedimentos = porOrcamento.values().stream().flatMap(List::stream).map(
                ItemOrcamento::getProcedimentoId).collect(Collectors.toSet());
        Map<UUID, ProcedimentosApi.ProcedimentoResumo> nomes = procedimentos.resumos(idsProcedimentos);
        return lista.stream().map(o -> {
            List<ItemView> linhas = porOrcamento.getOrDefault(o.getId(), List.of()).stream().map(i -> new ItemView(i,
                    nomes.containsKey(i.getProcedimentoId()) ? nomes.get(i.getProcedimentoId()).nome() : null))
                    .toList();
            BigDecimal subtotal = linhas.stream().map(ItemView::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            PacientesApi.PacienteResumo p = nomesPacientes.get(o.getPacienteId());
            return new OrcamentoView(o, p == null ? null : p.nome(), linhas, subtotal, subtotal.subtract(o
                    .getDesconto()));
        }).toList();
    }
}
