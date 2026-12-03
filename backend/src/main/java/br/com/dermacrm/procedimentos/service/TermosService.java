package br.com.dermacrm.procedimentos.service;

import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.pacientes.PacientesApi;
import br.com.dermacrm.procedimentos.TermoAssinado;
import br.com.dermacrm.procedimentos.domain.ModeloTermo;
import br.com.dermacrm.procedimentos.domain.TermoConsentimento;
import br.com.dermacrm.procedimentos.repository.ModeloTermoRepository;
import br.com.dermacrm.procedimentos.repository.TermoConsentimentoRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Modelos de termo com versão e assinatura pelo paciente (nome digitado, aceite, data e IP do servidor). */
@Service
@Transactional
public class TermosService {

    private final ModeloTermoRepository modelos;
    private final TermoConsentimentoRepository termos;
    private final PacientesApi pacientes;
    private final RegistroDeAcesso acessos;
    private final ApplicationEventPublisher eventos;

    TermosService(ModeloTermoRepository modelos, TermoConsentimentoRepository termos, PacientesApi pacientes,
            RegistroDeAcesso acessos, ApplicationEventPublisher eventos) {
        this.modelos = modelos;
        this.termos = termos;
        this.pacientes = pacientes;
        this.acessos = acessos;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public List<ModeloTermo> listarModelos(boolean inativos) {
        return modelos.listar(inativos);
    }

    public ModeloTermo criarModelo(String titulo, String conteudo) {
        return modelos.save(new ModeloTermo(titulo, conteudo));
    }

    public ModeloTermo alterarModelo(UUID id, String titulo, String conteudo, boolean ativo) {
        ModeloTermo m = modelos.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Modelo de termo"));
        m.atualizar(titulo, conteudo, ativo);
        return m;
    }

    @Transactional(readOnly = true)
    public List<TermoConsentimento> doPaciente(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
        acessos.registrar("termo", pacienteId, pacienteId, AcaoDeAcesso.LEITURA);
        return termos.doPaciente(pacienteId);
    }

    public TermoConsentimento assinar(UUID pacienteId, UUID modeloId, String nomeAssinante, String ip,
            UUID colhidoPor) {
        pacientes.resumo(pacienteId).filter(PacientesApi.PacienteResumo::ativo).orElseThrow(
                () -> new Erros.RegraViolada("paciente-inexistente", "Paciente não encontrado ou inativo."));
        ModeloTermo modelo = modelos.findById(modeloId).filter(m -> m.isAtivo()).orElseThrow(
                () -> new Erros.RegraViolada("modelo-inexistente", "Modelo de termo não encontrado ou desativado."));
        TermoConsentimento t = termos.save(new TermoConsentimento(pacienteId, modelo, nomeAssinante, ip,
                colhidoPor));
        acessos.registrar("termo", t.getId(), pacienteId, AcaoDeAcesso.CRIACAO);
        eventos.publishEvent(new TermoAssinado(t.getId(), t.getClinicaId(), pacienteId, modeloId, t
                .getAssinadoEm()));
        return t;
    }
}
