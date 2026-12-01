package br.com.projeto.solicitacoes.integration;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.solicitacoes.api.ReservationResponse;
import br.com.projeto.solicitacoes.api.SoftwareRequestResponse;
import br.com.projeto.solicitacoes.domain.ReservationState;
import br.com.projeto.solicitacoes.repository.ReservationRepository;
import br.com.projeto.solicitacoes.repository.SoftwareRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/interno")
public class InternalSolicitacoesReportsController {
    private final ReservationRepository reservations;
    private final SoftwareRequestRepository softwareRequests;

    public InternalSolicitacoesReportsController(ReservationRepository reservations,
                                                 SoftwareRequestRepository softwareRequests) {
        this.reservations = reservations;
        this.softwareRequests = softwareRequests;
    }

    @GetMapping("/relatorios/espacos")
    @Transactional(readOnly = true)
    public SpaceDecisionsResponse spaceDecisions(@RequestParam UUID centroAcademicoId) {
        return new SpaceDecisionsResponse(
                reservations.findBySpaceCenterIdAndResultadoDecisaoIsNotNullOrderByDecidedAtAsc(centroAcademicoId)
                        .stream().map(ReservationResponse::from).toList(),
                softwareRequests.findBySpaceCenterIdAndResultadoDecisaoIsNotNullOrderByDecidedAtAsc(centroAcademicoId)
                        .stream().map(SoftwareRequestResponse::from).toList());
    }

    @GetMapping("/relatorios/minhas-solicitacoes")
    @Transactional(readOnly = true)
    public MyRequestsResponse myRequests(@RequestParam UUID solicitanteId) {
        return new MyRequestsResponse(
                reservations.findByRequesterIdOrderByRequestedAtAsc(solicitanteId)
                        .stream().map(ReservationResponse::from).toList(),
                softwareRequests.findByRequesterIdOrderByRequestedAtAsc(solicitanteId)
                        .stream().map(SoftwareRequestResponse::from).toList());
    }

    @GetMapping("/reservas/espacos-bloqueados")
    @Transactional(readOnly = true)
    public Set<UUID> blockedSpaces(@RequestParam Instant inicio, @RequestParam Instant fim) {
        if (!fim.isAfter(inicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fim deve ser posterior a inicio.");
        }
        return reservations.findBlockedSpaceIds(ReservationRepository.OPEN_STATES, inicio, fim);
    }

    public record SpaceDecisionsResponse(List<ReservationResponse> decisoesReservas,
                                          List<SoftwareRequestResponse> decisoesSoftware) { }

    public record MyRequestsResponse(List<ReservationResponse> reservas,
                                     List<SoftwareRequestResponse> solicitacoesSoftware) { }
}
