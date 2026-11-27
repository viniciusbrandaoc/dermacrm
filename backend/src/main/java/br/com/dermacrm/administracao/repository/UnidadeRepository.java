package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.Unidade;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnidadeRepository extends JpaRepository<Unidade, UUID> {

    List<Unidade> findAllByOrderByNome();

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, UUID id);
}
