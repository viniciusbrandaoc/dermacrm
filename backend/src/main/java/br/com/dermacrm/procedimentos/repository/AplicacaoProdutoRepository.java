package br.com.dermacrm.procedimentos.repository;

import br.com.dermacrm.procedimentos.domain.AplicacaoProduto;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AplicacaoProdutoRepository extends JpaRepository<AplicacaoProduto, UUID> {

    @Query("select a from AplicacaoProduto a where a.pacienteId = :pacienteId order by a.aplicadoEm desc")
    List<AplicacaoProduto> doPaciente(UUID pacienteId);
}
