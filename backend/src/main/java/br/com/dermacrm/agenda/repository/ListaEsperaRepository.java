package br.com.dermacrm.agenda.repository;

import br.com.dermacrm.agenda.domain.ListaEspera;
import br.com.dermacrm.agenda.domain.StatusListaEspera;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ListaEsperaRepository extends JpaRepository<ListaEspera, UUID> {

    @Query("select e from ListaEspera e where e.status = :status order by e.aPartirDe, e.criadoEm")
    List<ListaEspera> porStatus(StatusListaEspera status);

    /** Entradas ativas do paciente para o profissional (ou, se nulo, as sem preferência). */
    @Query("""
            select e from ListaEspera e
            where e.status = br.com.dermacrm.agenda.domain.StatusListaEspera.ATIVA
              and e.pacienteId = :pacienteId
              and ((:profissionalId is null and e.profissionalId is null) or e.profissionalId = :profissionalId)
            """)
    List<ListaEspera> ativasDoPacienteParaProfissional(UUID pacienteId, UUID profissionalId);

    /** Todas as ativas do paciente, de qualquer profissional. */
    @Query("""
            select e from ListaEspera e
            where e.status = br.com.dermacrm.agenda.domain.StatusListaEspera.ATIVA and e.pacienteId = :pacienteId
            """)
    List<ListaEspera> ativasDoPaciente(UUID pacienteId);

    /** Ativas e já na data. Profissional e período quem confere é o domínio. */
    @Query("""
            select e from ListaEspera e
            where e.status = br.com.dermacrm.agenda.domain.StatusListaEspera.ATIVA and e.aPartirDe <= :dia
            order by e.criadoEm
            """)
    List<ListaEspera> ativasAte(LocalDate dia);
}
