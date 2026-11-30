package br.com.projeto.solicitacoes.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import br.com.projeto.solicitacoes.integration.SpaceContext;
import br.com.projeto.solicitacoes.integration.UserContext;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "solicitacoes_software", indexes = @Index(name = "idx_software_solicitante", columnList = "solicitante_id,estado"))
public class SoftwareRequest {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "espaco_id", nullable = false, updatable = false) private UUID spaceId;
    @Column(name = "espaco_nome", nullable = false, updatable = false, length = 200) private String spaceName;
    @Column(name = "centro_espaco_id", nullable = false, updatable = false) private UUID spaceCenterId;
    @Column(name = "centro_espaco_nome", nullable = false, updatable = false, length = 200) private String spaceCenterName;
    @Column(name = "solicitante_id", nullable = false, updatable = false) private UUID requesterId;
    @Column(name = "solicitante_nome", nullable = false, updatable = false, length = 200) private String requesterName;
    @Column(name = "centro_solicitante_id", nullable = false, updatable = false) private UUID requesterCenterId;
    @Column(name = "solicitado_em", nullable = false, updatable = false) private Instant requestedAt;
    @ElementCollection @CollectionTable(name = "softwares_solicitados", joinColumns = @JoinColumn(name = "solicitacao_id"))
    @OrderColumn(name = "ordem") private List<SoftwareItem> items = new ArrayList<>();
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private SoftwareRequestState estado = SoftwareRequestState.PENDENTE;
    @Enumerated(EnumType.STRING) @Column(length = 20) private DecisionResult resultadoDecisao;
    @Column(name = "decidido_por") private UUID decidedBy;
    @Column(name = "decidido_em") private Instant decidedAt;
    @Column(name = "justificativa_decisao", length = 2000) private String decisionJustification;
    @Column(name = "cancelado_por") private UUID cancelledBy;
    @Column(name = "cancelado_em") private Instant cancelledAt;
    @Version private long version;

    protected SoftwareRequest() { }
    public SoftwareRequest(SpaceContext space, UserContext requester, List<SoftwareItem> items, Instant requestedAt) {
        this.spaceId = space.id(); this.spaceName = space.name(); this.spaceCenterId = space.centerId(); this.spaceCenterName = space.centerName();
        this.requesterId = requester.id(); this.requesterName = requester.fullName(); this.requesterCenterId = requester.academicCenterId();
        this.items.addAll(items); this.requestedAt = requestedAt;
    }
    public void update(SpaceContext space, List<SoftwareItem> items) {
        if (estado != SoftwareRequestState.PENDENTE) throw new IllegalStateException("A solicitação não está pendente.");
        this.spaceId = space.id(); this.spaceName = space.name(); this.spaceCenterId = space.centerId(); this.spaceCenterName = space.centerName();
        this.items.clear(); this.items.addAll(items);
    }
    public void decide(DecisionResult result, UUID author, String justification, Instant when) {
        if (estado != SoftwareRequestState.PENDENTE) throw new IllegalStateException("A solicitação não está pendente.");
        this.resultadoDecisao = result; this.decidedBy = author; this.decidedAt = when; this.decisionJustification = justification;
        this.estado = result == DecisionResult.APROVADA ? SoftwareRequestState.APROVADA : SoftwareRequestState.REPROVADA;
    }
    public void cancel(UUID author, Instant when) { estado = SoftwareRequestState.CANCELADA; cancelledBy = author; cancelledAt = when; }
    public UUID getId() { return id; }
    public UUID getSpaceId() { return spaceId; }
    public String getSpaceName() { return spaceName; }
    public UUID getSpaceCenterId() { return spaceCenterId; }
    public String getSpaceCenterName() { return spaceCenterName; }
    public UUID getRequesterId() { return requesterId; }
    public String getRequesterName() { return requesterName; }
    public UUID getRequesterCenterId() { return requesterCenterId; }
    public Instant getRequestedAt() { return requestedAt; }
    public List<SoftwareItem> getItems() { return List.copyOf(items); }
    public SoftwareRequestState getEstado() { return estado; }
    public DecisionResult getResultadoDecisao() { return resultadoDecisao; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionJustification() { return decisionJustification; }
    public UUID getCancelledBy() { return cancelledBy; }
    public Instant getCancelledAt() { return cancelledAt; }
}
