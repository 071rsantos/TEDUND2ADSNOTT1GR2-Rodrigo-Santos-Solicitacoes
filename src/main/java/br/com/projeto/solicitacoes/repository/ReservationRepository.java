package br.com.projeto.solicitacoes.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

import br.com.projeto.solicitacoes.domain.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, UUID>, JpaSpecificationExecutor<Reservation> {
    Collection<ReservationState> OPEN_STATES = java.util.List.of(ReservationState.PENDENTE, ReservationState.APROVADA);
    boolean existsBySpaceIdAndEstadoAndInicioLessThanAndFimGreaterThan(UUID spaceId, ReservationState state, Instant end, Instant start);
    boolean existsBySpaceIdAndEstadoAndInicioLessThanEqualAndFimGreaterThan(UUID spaceId, ReservationState state, Instant instant, Instant sameInstant);
    long countByRequesterIdAndEstadoIn(UUID requesterId, Collection<ReservationState> states);
    boolean existsByRequesterIdAndSpaceIdAndEstadoInAndInicioLessThanAndFimGreaterThan(UUID requesterId, UUID spaceId,
            Collection<ReservationState> states, Instant end, Instant start);
    boolean existsByRequesterIdAndSpaceIdAndEstadoInAndInicioLessThanAndFimGreaterThanAndIdNot(UUID requesterId, UUID spaceId,
            Collection<ReservationState> states, Instant end, Instant start, UUID id);
    List<Reservation> findBySpaceCenterIdAndResultadoDecisaoIsNotNullOrderByDecidedAtAsc(UUID spaceCenterId);
    List<Reservation> findByRequesterIdOrderByRequestedAtAsc(UUID requesterId);
    @Query("select r.spaceId from Reservation r where r.estado in :states and r.inicio < :fim and r.fim > :inicio")
    Set<UUID> findBlockedSpaceIds(@Param("states") Collection<ReservationState> states,
                                  @Param("inicio") Instant inicio, @Param("fim") Instant fim);
    interface References { UUID getRequesterId(); UUID getSpaceId(); }
    @Query("select r.requesterId as requesterId, r.spaceId as spaceId from Reservation r where r.id = :id")
    Optional<References> references(@Param("id") UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") UUID id);
    @Query("select (count(r) > 0) from Reservation r where r.spaceId = :spaceId and r.estado = :state "
            + "and r.requesterType = :type and r.purpose = :purpose and r.inicio < :end and r.fim > :start")
    boolean existsPriority(@Param("spaceId") UUID spaceId, @Param("state") ReservationState state,
            @Param("type") AcademicType type, @Param("purpose") ReservationPurpose purpose,
            @Param("start") Instant start, @Param("end") Instant end);
}
