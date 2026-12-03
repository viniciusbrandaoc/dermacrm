package br.com.dermacrm.lgpd.repository;

import br.com.dermacrm.lgpd.domain.PedidoDoTitular;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoDoTitularRepository extends JpaRepository<PedidoDoTitular, UUID> {

    List<PedidoDoTitular> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);
}
