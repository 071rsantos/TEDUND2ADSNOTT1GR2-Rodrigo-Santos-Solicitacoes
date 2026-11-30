package br.com.projeto.solicitacoes.domain;

import java.time.Instant;
import java.util.UUID;

import br.com.projeto.solicitacoes.integration.SpaceContext;
import br.com.projeto.solicitacoes.integration.UserContext;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "reservas", indexes = {
        @Index(name = "idx_reserva_periodo", columnList = "espaco_id,estado,inicio,fim"),
        @Index(name = "idx_reserva_solicitante", columnList = "solicitante_id,estado")})
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "espaco_id", nullable = false, updatable = false) private UUID spaceId;
    @Column(name = "espaco_nome", nullable = false, updatable = false, length = 200) private String spaceName;
    @Column(name = "centro_espaco_id", nullable = false, updatable = false) private UUID spaceCenterId;
    @Column(name = "centro_espaco_nome", nullable = false, updatable = false, length = 200) private String spaceCenterName;
    @Column(name = "solicitante_id", nullable = false, updatable = false) private UUID requesterId;
    @Column(name = "solicitante_nome", nullable = false, updatable = false, length = 200) private String requesterName;
    @Column(name = "centro_solicitante_id", nullable = false, updatable = false) private UUID requesterCenterId;
    @Enumerated(EnumType.STRING) @Column(name = "tipo_solicitante", nullable = false, updatable = false, length = 20) private AcademicType requesterType;
    @Column(name = "solicitado_em", nullable = false, updatable = false) private Instant requestedAt;
    @Column(nullable = false, length = 2000) private String justification;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ReservationPurpose purpose;
    @Column(nullable = false) private Instant inicio;
    @Column(nullable = false) private Instant fim;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ReservationState estado;
    @Enumerated(EnumType.STRING) @Column(length = 20) private DecisionResult resultadoDecisao;
    @Column(name = "decidido_por") private UUID decidedBy;
    @Column(name = "decidido_em") private Instant decidedAt;
    @Column(name = "justificativa_decisao", length = 2000) private String decisionJustification;
    @Column(name = "cancelado_por") private UUID cancelledBy;
    @Column(name = "cancelado_em") private Instant cancelledAt;
    @Column(name = "liberado_em") private Instant releasedAt;
    @Version private long version;

    protected Reservation() { }
    public Reservation(SpaceContext space, UserContext requester, Instant start, Instant end,
                       ReservationPurpose purpose, String justification, Instant requestedAt) {
        this.spaceId = space.id(); this.spaceName = space.name(); this.spaceCenterId = space.centerId(); this.spaceCenterName = space.centerName();
        this.requesterId = requester.id(); this.requesterName = requester.fullName(); this.requesterCenterId = requester.academicCenterId();
        this.requesterType = requester.academicType(); this.inicio = start; this.fim = end; this.estado = ReservationState.PENDENTE;
        this.purpose = purpose; this.justification = justification; this.requestedAt = requestedAt;
    }
    public void update(SpaceContext space, Instant start, Instant end, ReservationPurpose purpose, String justification) {
        if (estado != ReservationState.PENDENTE) throw new IllegalStateException("A reserva não está pendente.");
        this.spaceId = space.id(); this.spaceName = space.name(); this.spaceCenterId = space.centerId(); this.spaceCenterName = space.centerName();
        this.inicio = start; this.fim = end; this.purpose = purpose; this.justification = justification;
    }
    public void decide(DecisionResult result, UUID author, String justification, Instant when) {
        if (estado != ReservationState.PENDENTE) throw new IllegalStateException("A reserva não está pendente.");
        this.resultadoDecisao = result; this.decidedBy = author; this.decidedAt = when; this.decisionJustification = justification;
        this.estado = result == DecisionResult.APROVADA ? ReservationState.APROVADA : ReservationState.REPROVADA;
    }
    public void cancel(UUID author, Instant when) { estado = ReservationState.CANCELADA; cancelledBy = author; cancelledAt = when; }
    public void release(Instant when) { estado = ReservationState.LIBERADA; releasedAt = when; }
    public UUID getId() { return id; }
    public UUID getSpaceId() { return spaceId; }
    public String getSpaceName() { return spaceName; }
    public UUID getSpaceCenterId() { return spaceCenterId; }
    public String getSpaceCenterName() { return spaceCenterName; }
    public UUID getRequesterId() { return requesterId; }
    public String getRequesterName() { return requesterName; }
    public UUID getRequesterCenterId() { return requesterCenterId; }
    public AcademicType getRequesterType() { return requesterType; }
    public Instant getRequestedAt() { return requestedAt; }
    public String getJustification() { return justification; }
    public ReservationPurpose getPurpose() { return purpose; }
    public Instant getInicio() { return inicio; }
    public Instant getFim() { return fim; }
    public ReservationState getEstado() { return estado; }
    public DecisionResult getResultadoDecisao() { return resultadoDecisao; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionJustification() { return decisionJustification; }
    public UUID getCancelledBy() { return cancelledBy; }
    public Instant getCancelledAt() { return cancelledAt; }
    public Instant getReleasedAt() { return releasedAt; }
}
