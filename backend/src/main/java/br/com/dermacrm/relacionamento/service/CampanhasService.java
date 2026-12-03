package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.procedimentos.ProcedimentosApi;
import br.com.dermacrm.relacionamento.domain.RegraDeRetorno;
import br.com.dermacrm.relacionamento.domain.RetornoProgramado;
import br.com.dermacrm.relacionamento.repository.RegraDeRetornoRepository;
import br.com.dermacrm.relacionamento.repository.RetornoProgramadoRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Regras da campanha de retorno (CRUD) e a consulta dos retornos programados. */
@Service
@Transactional
public class CampanhasService {

    private static final int RETORNOS_RECENTES = 100;

    public record Dados(UUID procedimentoId, int mesesDepois, String mensagem, boolean ativa) {
    }

    public record RegraView(RegraDeRetorno regra, String procedimentoNome) {
    }

    public record RetornoView(RetornoProgramado retorno, String procedimentoNome) {
    }

    private final RegraDeRetornoRepository regras;
    private final RetornoProgramadoRepository retornos;
    private final ProcedimentosApi procedimentos;

    CampanhasService(RegraDeRetornoRepository regras, RetornoProgramadoRepository retornos,
            ProcedimentosApi procedimentos) {
        this.regras = regras;
        this.retornos = retornos;
        this.procedimentos = procedimentos;
    }

    @Transactional(readOnly = true)
    public List<RegraView> listarRegras() {
        List<RegraDeRetorno> lista = regras.vigentes();
        Map<UUID, String> nomes = nomes(lista.stream().map(RegraDeRetorno::getProcedimentoId));
        return lista.stream().map(r -> new RegraView(r, nomes.get(r.getProcedimentoId()))).toList();
    }

    public RegraView criar(Dados d) {
        exigirProcedimentoAtivo(d.procedimentoId());
        RegraDeRetorno r = regras.save(new RegraDeRetorno(d.procedimentoId(), d.mesesDepois(), d.mensagem(), d
                .ativa()));
        return view(r);
    }

    /** O procedimento da regra não muda: para outro procedimento, crie outra regra. */
    public RegraView atualizar(UUID id, Dados d) {
        RegraDeRetorno r = achar(id);
        r.atualizar(d.mesesDepois(), d.mensagem(), d.ativa());
        return view(r);
    }

    /** Exclusão lógica e idempotente. Os retornos já programados são cancelados na hora do envio. */
    public void excluir(UUID id) {
        regras.findById(id).ifPresent(r -> r.excluir(Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<RetornoView> listarRetornos() {
        List<RetornoProgramado> lista = retornos.recentes(PageRequest.ofSize(RETORNOS_RECENTES));
        Map<UUID, String> nomes = nomes(lista.stream().map(RetornoProgramado::getProcedimentoId));
        return lista.stream().map(r -> new RetornoView(r, nomes.get(r.getProcedimentoId()))).toList();
    }

    private RegraDeRetorno achar(UUID id) {
        return regras.findById(id).filter(r -> r.getExcluidaEm() == null).orElseThrow(() -> new Erros.NaoEncontrado(
                "Regra de retorno"));
    }

    private void exigirProcedimentoAtivo(UUID procedimentoId) {
        var p = procedimentos.resumos(List.of(procedimentoId)).get(procedimentoId);
        if (p == null || !p.ativo()) {
            throw new Erros.RegraViolada("procedimento-inexistente", "Procedimento não encontrado ou desativado.");
        }
    }

    private RegraView view(RegraDeRetorno r) {
        return new RegraView(r, nomes(Stream.of(r.getProcedimentoId())).get(r.getProcedimentoId()));
    }

    private Map<UUID, String> nomes(Stream<UUID> ids) {
        return procedimentos.resumos(ids.distinct().toList()).values().stream().collect(Collectors.toMap(
                ProcedimentosApi.ProcedimentoResumo::id, ProcedimentosApi.ProcedimentoResumo::nome));
    }
}
