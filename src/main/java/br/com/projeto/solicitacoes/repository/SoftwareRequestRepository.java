package br.com.projeto.solicitacoes.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.projeto.solicitacoes.domain.SoftwareRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SoftwareRequestRepository extends JpaRepository<SoftwareRequest, UUID>, JpaSpecificationExecutor<SoftwareRequest> {
    List<SoftwareRequest> findBySpaceCenterIdAndResultadoDecisaoIsNotNullOrderByDecidedAtAsc(UUID spaceCenterId);
    List<SoftwareRequest> findByRequesterIdOrderByRequestedAtAsc(UUID requesterId);
    interface References { UUID getRequesterId(); UUID getSpaceId(); }
    @Query("select s.requesterId as requesterId, s.spaceId as spaceId from SoftwareRequest s where s.id = :id")
    Optional<References> references(@Param("id") UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SoftwareRequest s where s.id = :id")
    Optional<SoftwareRequest> findByIdForUpdate(@Param("id") UUID id);
}
