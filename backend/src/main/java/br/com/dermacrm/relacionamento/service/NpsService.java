package br.com.dermacrm.relacionamento.service;

import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.relacionamento.domain.NpsResposta;
import br.com.dermacrm.relacionamento.repository.NpsRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** NPS simples: uma nota de 0 a 10 por pesquisa, com a média da clínica. */
@Service
@Transactional
public class NpsService {

    private static final int RECENTES = 50;

    private final NpsRepository respostas;
    private final PacientesApi pacientes;

    NpsService(NpsRepository respostas, PacientesApi pacientes) {
        this.respostas = respostas;
        this.pacientes = pacientes;
    }

    public NpsResposta registrar(UUID pacienteId, int nota, String comentario) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        try {
            return respostas.save(new NpsResposta(pacienteId, nota, comentario));
        } catch (IllegalArgumentException e) {
            throw new Erros.RegraViolada("nota-invalida", e.getMessage() + ".");
        }
    }

    @Transactional(readOnly = true)
    public List<NpsResposta> recentes() {
        return respostas.recentes(PageRequest.ofSize(RECENTES));
    }

    @Transactional(readOnly = true)
    public long total() {
        return respostas.count();
    }

    /** Média das notas com uma casa; zero quando ainda não há respostas. */
    @Transactional(readOnly = true)
    public double media() {
        Double m = respostas.media();
        return m == null ? 0 : Math.round(m * 10) / 10.0;
    }
}
