package br.com.projeto.solicitacoes.api;

import java.time.Instant;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.*;

public record ReservationResponse(UUID id, UUID espacoId, UUID centroEspacoId, UUID solicitanteId,
        UUID centroSolicitanteId, AcademicType tipoSolicitante, Instant inicio, Instant fim,
        Instant solicitadoEm, ReservationPurpose finalidade, String justificativa, ReservationState estado,
        DecisionResult resultadoDecisao, UUID decididoPor, Instant decididoEm, String justificativaDecisao,
        UUID canceladoPor, Instant canceladoEm, Instant liberadoEm, String solicitanteNome, String espacoNome,
        String centroSolicitanteNome) {
    public static ReservationResponse from(Reservation r) {
        return new ReservationResponse(r.getId(), r.getSpaceId(), r.getSpaceCenterId(), r.getRequesterId(),
                r.getRequesterCenterId(), r.getRequesterType(), r.getInicio(), r.getFim(), r.getRequestedAt(),
                r.getPurpose(), r.getJustification(), r.getEstado(), r.getResultadoDecisao(), r.getDecidedBy(),
                r.getDecidedAt(), r.getDecisionJustification(), r.getCancelledBy(), r.getCancelledAt(), r.getReleasedAt(),
                r.getRequesterName(), r.getSpaceName(), r.getSpaceCenterName());
    }
}
