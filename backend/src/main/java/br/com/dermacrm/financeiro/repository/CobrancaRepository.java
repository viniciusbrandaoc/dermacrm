package br.com.dermacrm.financeiro.repository;

import br.com.dermacrm.financeiro.domain.Cobranca;
import br.com.dermacrm.financeiro.domain.StatusCobranca;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CobrancaRepository extends JpaRepository<Cobranca, UUID> {

    @Query("select c from Cobranca c order by c.criadoEm desc")
    List<Cobranca> todas();

    @Query("select c from Cobranca c where c.pacienteId = :pacienteId order by c.criadoEm desc")
    List<Cobranca> doPaciente(UUID pacienteId);

    @Query("select count(c) > 0 from Cobranca c where c.orcamentoId = :orcamentoId and c.status in :status")
    boolean existeDoOrcamento(UUID orcamentoId, java.util.Collection<StatusCobranca> status);

    /** Busca pelo identificador do gateway. No webhook roda com acesso de sistema, sem clínica. */
    Optional<Cobranca> findByIdExterno(String idExterno);

    @Query("select c from Cobranca c where c.status = :status and c.pagoEm >= :de and c.pagoEm < :ate order by c.pagoEm")
    List<Cobranca> pagasNoPeriodo(StatusCobranca status, Instant de, Instant ate);

    /**
     * Registra o evento do gateway como processado. Devolve 0 se o id já existia: o evento repetido
     * não tem efeito. O ON CONFLICT resolve a corrida entre duas entregas simultâneas.
     */
    @Modifying
    @Query(value = "insert into evento_pagamento_processado (id_evento, clinica_id, cobranca_id, tipo, processado_em) "
            + "values (:idEvento, :clinicaId, :cobrancaId, :tipo, :quando) on conflict (id_evento) do nothing", nativeQuery = true)
    int registrarEvento(String idEvento, UUID clinicaId, UUID cobrancaId, String tipo, Instant quando);
}
