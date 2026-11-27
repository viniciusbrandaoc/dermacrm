package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.Equipamento;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipamentoRepository extends JpaRepository<Equipamento, UUID> {

    List<Equipamento> findAllByOrderByNome();

    List<Equipamento> findByUnidadeIdOrderByNome(UUID unidadeId);
}
