package br.com.dermacrm.financeiro.repository;

import br.com.dermacrm.financeiro.domain.Orcamento;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrcamentoRepository extends JpaRepository<Orcamento, UUID> {

    @Query("select o from Orcamento o where o.excluidoEm is null order by o.criadoEm desc")
    List<Orcamento> ativos();

    @Query("select o from Orcamento o where o.excluidoEm is null and o.pacienteId = :pacienteId order by o.criadoEm desc")
    List<Orcamento> doPaciente(UUID pacienteId);
}
