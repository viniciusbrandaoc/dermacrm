package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Evolucao;
import br.com.dermacrm.prontuario.domain.StatusEvolucao;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvolucaoRepository extends JpaRepository<Evolucao, UUID> {

    List<Evolucao> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);

    List<Evolucao> findByPacienteIdAndStatusOrderByAssinadaEmDesc(UUID pacienteId, StatusEvolucao status);
}
