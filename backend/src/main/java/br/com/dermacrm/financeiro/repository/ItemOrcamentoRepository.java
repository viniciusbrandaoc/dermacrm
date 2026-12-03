package br.com.dermacrm.financeiro.repository;

import br.com.dermacrm.financeiro.domain.ItemOrcamento;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemOrcamentoRepository extends JpaRepository<ItemOrcamento, UUID> {

    List<ItemOrcamento> findByOrcamentoIdIn(Collection<UUID> orcamentoIds);

    List<ItemOrcamento> findByOrcamentoId(UUID orcamentoId);

    void deleteByOrcamentoId(UUID orcamentoId);
}
