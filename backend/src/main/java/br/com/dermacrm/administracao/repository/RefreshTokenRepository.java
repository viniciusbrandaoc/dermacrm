package br.com.dermacrm.administracao.repository;

import br.com.dermacrm.administracao.domain.RefreshToken;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    /** Trava a linha: dois usos simultâneos do mesmo token não geram dois resultados. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByHash(String hash);

    @Modifying
    @Query("update RefreshToken r set r.revogadoEm = :agora where r.familiaId = :familia and r.revogadoEm is null")
    int revogarFamilia(UUID familia, Instant agora);

    @Modifying
    @Query("update RefreshToken r set r.revogadoEm = :agora where r.usuarioId = :usuario and r.revogadoEm is null")
    int revogarDoUsuario(UUID usuario, Instant agora);
}
