package br.com.dermacrm.compartilhado.auditoria.service;

import br.com.dermacrm.compartilhado.auditoria.AcaoDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.RegistroDeAcesso;
import br.com.dermacrm.compartilhado.auditoria.repository.LogAcessoRepository;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.FiltroCorrelacao;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
class RegistroDeAcessoJpa implements RegistroDeAcesso {

    private final LogAcessoRepository repositorio;
    private final FabricaDeLogAcesso fabrica = new FabricaDeLogAcesso();

    RegistroDeAcessoJpa(LogAcessoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String recurso, UUID recursoId, UUID pacienteId, AcaoDeAcesso acao) {
        UsuarioAtual u = UsuarioAtual.obrigatorio();
        String ip = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a
                ? a.getRequest().getRemoteAddr()
                : null;
        repositorio.save(fabrica.criar(u.id(), pacienteId, recurso, recursoId, acao, ip, FiltroCorrelacao.atual()));
    }
}
