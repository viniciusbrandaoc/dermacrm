package br.com.dermacrm.lgpd.service;

import br.com.dermacrm.compartilhado.log.Mascara;
import br.com.dermacrm.compartilhado.seguranca.Cifrador;
import br.com.dermacrm.compartilhado.seguranca.UsuarioAtual;
import br.com.dermacrm.compartilhado.web.Erros;
import br.com.dermacrm.lgpd.domain.CampoCadastral;
import br.com.dermacrm.lgpd.domain.PedidoDoTitular;
import br.com.dermacrm.lgpd.repository.PedidoDoTitularRepository;
import br.com.dermacrm.pacientes.PacientesApi;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pedidos de correção cadastral do titular. A recepção aplica a mudança pela tela de edição do paciente e só
 * então marca o pedido: este serviço não altera o cadastro. O CPF pedido é guardado cifrado e só sai mascarado.
 */
@Service
@Transactional
public class PedidosDoTitularService {

    private final PedidoDoTitularRepository pedidos;
    private final PacientesApi pacientes;
    private final Cifrador cifrador;

    PedidosDoTitularService(PedidoDoTitularRepository pedidos, PacientesApi pacientes, Cifrador cifrador) {
        this.pedidos = pedidos;
        this.pacientes = pacientes;
        this.cifrador = cifrador;
    }

    /** O valor do pedido para mostrar: CPF mascarado, os demais campos como o titular escreveu. */
    public String valorParaExibir(PedidoDoTitular pedido) {
        if (pedido.getCampo() == CampoCadastral.CPF) {
            return Mascara.cpf(cifrador.decifrar(pedido.getValorPedido()));
        }
        return pedido.getValorPedido();
    }

    @Transactional(readOnly = true)
    public List<PedidoDoTitular> doPaciente(UUID pacienteId) {
        exigirPaciente(pacienteId);
        return pedidos.findByPacienteIdOrderByCriadoEmDesc(pacienteId);
    }

    public PedidoDoTitular registrar(UUID pacienteId, CampoCadastral campo, String valorPedido) {
        exigirPaciente(pacienteId);
        String guardado = campo == CampoCadastral.CPF ? cifrador.cifrar(valorPedido.trim()) : valorPedido;
        return pedidos.save(new PedidoDoTitular(pacienteId, campo, guardado, UsuarioAtual.obrigatorio().id()));
    }

    public PedidoDoTitular atender(UUID pacienteId, UUID pedidoId) {
        return encerrar(pacienteId, pedidoId, p -> p.atender(UsuarioAtual.obrigatorio().id()));
    }

    public PedidoDoTitular recusar(UUID pacienteId, UUID pedidoId, String motivo) {
        return encerrar(pacienteId, pedidoId, p -> p.recusar(UsuarioAtual.obrigatorio().id(), motivo));
    }

    private PedidoDoTitular encerrar(UUID pacienteId, UUID pedidoId, Consumer<PedidoDoTitular> acao) {
        PedidoDoTitular p = pedidos.findById(pedidoId).filter(x -> x.getPacienteId().equals(pacienteId)).orElseThrow(
                () -> new Erros.NaoEncontrado("Pedido do titular"));
        try {
            acao.accept(p);
        } catch (IllegalStateException e) {
            throw new Erros.Conflito("pedido-encerrado", "Este pedido já foi encerrado.");
        } catch (IllegalArgumentException e) {
            throw new Erros.RegraViolada("pedido-invalido", e.getMessage() + ".");
        }
        return p;
    }

    private void exigirPaciente(UUID pacienteId) {
        pacientes.resumo(pacienteId).orElseThrow(() -> new Erros.NaoEncontrado("Paciente"));
    }
}
