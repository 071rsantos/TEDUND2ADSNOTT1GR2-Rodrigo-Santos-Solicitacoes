package br.com.projeto.solicitacoes.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.*;

public record SoftwareRequestResponse(UUID id, UUID espacoId, UUID centroEspacoId, UUID solicitanteId,
        UUID centroSolicitanteId, Instant solicitadoEm, List<Item> softwares, SoftwareRequestState estado,
        DecisionResult resultadoDecisao, UUID decididoPor, Instant decididoEm, String justificativaDecisao,
        String solicitanteNome, String espacoNome, String centroSolicitanteNome, UUID canceladoPor, Instant canceladoEm) {
    public record Item(String nome, String urlDownload, SoftwareLicenseType tipoLicenca, String objetivoPedagogico) { }
    public static SoftwareRequestResponse from(SoftwareRequest s) {
        return new SoftwareRequestResponse(s.getId(), s.getSpaceId(), s.getSpaceCenterId(), s.getRequesterId(), s.getRequesterCenterId(),
                s.getRequestedAt(), s.getItems().stream().map(i -> new Item(i.getName(), i.getDownloadUrl(), i.getLicenseType(), i.getPedagogicalObjective())).toList(),
                s.getEstado(), s.getResultadoDecisao(), s.getDecidedBy(), s.getDecidedAt(), s.getDecisionJustification(),
                s.getRequesterName(), s.getSpaceName(), s.getSpaceCenterName(), s.getCancelledBy(), s.getCancelledAt());
    }
}
