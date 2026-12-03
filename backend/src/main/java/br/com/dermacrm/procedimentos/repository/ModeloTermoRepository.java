package br.com.dermacrm.procedimentos.repository;

import br.com.dermacrm.procedimentos.domain.ModeloTermo;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ModeloTermoRepository extends JpaRepository<ModeloTermo, UUID> {

    @Query("select m from ModeloTermo m where m.ativo = true or :inativos = true order by m.titulo")
    List<ModeloTermo> listar(boolean inativos);
}
