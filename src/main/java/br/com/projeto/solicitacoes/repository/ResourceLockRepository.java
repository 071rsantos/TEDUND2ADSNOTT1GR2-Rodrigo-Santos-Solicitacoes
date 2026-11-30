package br.com.projeto.solicitacoes.repository;

import java.util.Optional;
import br.com.projeto.solicitacoes.domain.ResourceLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResourceLockRepository extends JpaRepository<ResourceLock, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from ResourceLock l where l.key = :key")
    Optional<ResourceLock> findByKeyForUpdate(@Param("key") String key);
}
