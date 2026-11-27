package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Evolucao;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvolucaoRepository extends JpaRepository<Evolucao, UUID> {

    List<Evolucao> findByPacienteIdOrderByCriadoEmDesc(UUID pacienteId);
}
