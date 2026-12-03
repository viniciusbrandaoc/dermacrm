package br.com.dermacrm.prontuario.repository;

import br.com.dermacrm.prontuario.domain.Receita;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceitaRepository extends JpaRepository<Receita, UUID> {

    List<Receita> findByPacienteIdOrderByEmitidaEmDesc(UUID pacienteId);
}
