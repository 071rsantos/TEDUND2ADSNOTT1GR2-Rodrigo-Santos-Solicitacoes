package br.com.projeto.solicitacoes.service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import br.com.projeto.solicitacoes.api.*;
import br.com.projeto.solicitacoes.domain.*;
import br.com.projeto.solicitacoes.integration.*;
import br.com.projeto.solicitacoes.repository.ReservationRepository;
import br.com.projeto.solicitacoes.repository.SoftwareRequestRepository;
import br.com.projeto.solicitacoes.security.CurrentActor;
import br.com.projeto.solicitacoes.shared.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SoftwareRequestService {
    private final SoftwareRequestRepository requests;
    private final ReservationRepository reservations;
    private final UserGateway users;
    private final SpaceGateway spaces;
    private final CurrentActor actor;
    private final ResourceLockService resourceLocks;
    private final Clock clock;

    public SoftwareRequestService(SoftwareRequestRepository requests, ReservationRepository reservations, UserGateway users,
                                  SpaceGateway spaces, CurrentActor actor, ResourceLockService resourceLocks, Clock clock) {
        this.requests = requests; this.reservations = reservations; this.users = users; this.spaces = spaces;
        this.actor = actor; this.resourceLocks = resourceLocks; this.clock = clock;
    }

    public SoftwareRequestResponse create(SoftwareRequestRequest request) {
        var requester = requireProfessor(actor.id());
        var space = requireAvailableLaboratory(request.espacoId());
        resourceLocks.lockInOrder(requester.id(), space.id());
        return SoftwareRequestResponse.from(requests.saveAndFlush(new SoftwareRequest(space, requester, items(request), clock.instant())));
    }

    public SoftwareRequestResponse update(UUID id, SoftwareRequestRequest request) {
        var refs = requests.references(id).orElseThrow(SoftwareRequestService::notFound);
        if (!actor.id().equals(refs.getRequesterId())) throw new AccessDeniedException("Somente o solicitante edita a solicitação.");
        var requester = requireProfessor(refs.getRequesterId()); var space = requireAvailableLaboratory(request.espacoId());
        resourceLocks.lockResources(requester.id(), refs.getSpaceId(), space.id());
        var entity = requests.findByIdForUpdate(id).orElseThrow(SoftwareRequestService::notFound);
        if (entity.getEstado() != SoftwareRequestState.PENDENTE) conflict("Somente solicitações pendentes podem ser editadas.");
        entity.update(space, items(request)); requests.flush(); return SoftwareRequestResponse.from(entity);
    }

    public SoftwareRequestResponse cancel(UUID id) {
        var refs = requests.references(id).orElseThrow(SoftwareRequestService::notFound);
        resourceLocks.lockInOrder(refs.getRequesterId(), refs.getSpaceId());
        var entity = requests.findByIdForUpdate(id).orElseThrow(SoftwareRequestService::notFound);
        var current = users.get(actor.id());
        if (!current.hasProfile("ADMINISTRADOR") && !actor.id().equals(entity.getRequesterId()))
            throw new AccessDeniedException("Somente o solicitante ou administrador inativa a solicitação.");
        if (entity.getEstado() != SoftwareRequestState.PENDENTE) conflict("Somente solicitações pendentes podem ser inativadas.");
        entity.cancel(current.id(), clock.instant()); requests.flush(); return SoftwareRequestResponse.from(entity);
    }

    public SoftwareRequestResponse decide(UUID id, DecisionRequest request) {
        var refs = requests.references(id).orElseThrow(SoftwareRequestService::notFound);
        resourceLocks.lockInOrder(refs.getRequesterId(), refs.getSpaceId());
        var entity = requests.findByIdForUpdate(id).orElseThrow(SoftwareRequestService::notFound);
        var collaborator = requireCollaborator(actor.id());
        if (!collaborator.academicCenterId().equals(entity.getSpaceCenterId())) throw new AccessDeniedException("Operação restrita ao centro acadêmico do colaborador.");
        if (entity.getRequesterId().equals(actor.id())) throw new AccessDeniedException("O colaborador não avalia a própria solicitação.");
        if (entity.getEstado() != SoftwareRequestState.PENDENTE) conflict("Somente solicitações pendentes podem ser avaliadas.");
        if (request.resultado() == DecisionResult.REPROVADA) {
            if (request.justificativa() == null || request.justificativa().isBlank()) throw new BusinessException(HttpStatus.BAD_REQUEST, "A reprovação exige justificativa.");
        } else {
            requireAvailableLaboratory(entity.getSpaceId());
            if (!users.get(entity.getRequesterId()).active()) conflict("O solicitante está inativo.");
        }
        entity.decide(request.resultado(), actor.id(), request.justificativa(), clock.instant()); requests.flush(); return SoftwareRequestResponse.from(entity);
    }

    @Transactional(readOnly = true)
    public SoftwareRequestResponse find(UUID id) {
        var entity = requests.findById(id).orElseThrow(SoftwareRequestService::notFound); var current = users.get(actor.id());
        if (!current.hasProfile("ADMINISTRADOR") && !actor.id().equals(entity.getRequesterId())
                && (!current.hasProfile("COLABORADOR") || !current.academicCenterId().equals(entity.getSpaceCenterId())))
            throw new AccessDeniedException("A consulta não pertence ao escopo do usuário.");
        return SoftwareRequestResponse.from(entity);
    }

    @Transactional(readOnly = true)
    public PageResponse<SoftwareRequestResponse> list(SoftwareRequestState state, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new BusinessException(HttpStatus.BAD_REQUEST, "Paginação inválida: tamanho deve estar entre 1 e 100.");
        var current = users.get(actor.id());
        Specification<SoftwareRequest> specification = (root, query, cb) -> {
            var scope = current.hasProfile("ADMINISTRADOR") ? cb.conjunction()
                    : current.hasProfile("COLABORADOR") ? cb.or(cb.equal(root.get("requesterId"), current.id()), cb.equal(root.get("spaceCenterId"), current.academicCenterId()))
                    : cb.equal(root.get("requesterId"), current.id());
            return state == null ? scope : cb.and(scope, cb.equal(root.get("estado"), state));
        };
        return PageResponse.from(requests.findAll(specification, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "requestedAt", "id"))).map(SoftwareRequestResponse::from));
    }

    private UserContext requireProfessor(UUID id) {
        var user = users.get(id);
        if (!user.active() || !user.hasProfile("USUARIO") || user.academicType() != AcademicType.PROFESSOR || user.academicCenterId() == null)
            throw new AccessDeniedException("Somente docentes ativos podem solicitar software.");
        return user;
    }
    private UserContext requireCollaborator(UUID id) {
        var user = users.get(id);
        if (!user.active() || !user.hasProfile("COLABORADOR") || user.academicCenterId() == null) throw new AccessDeniedException("Operação restrita a colaboradores vinculados.");
        return user;
    }
    private SpaceContext requireAvailableLaboratory(UUID id) {
        var space = spaces.get(id);
        if (!space.active() || !space.centerActive() || !space.institutionActive() || space.type() != SpaceType.LABORATORIO_INFORMATICA)
            conflict("É necessário um laboratório ativo.");
        var now = clock.instant();
        if (reservations.existsBySpaceIdAndEstadoAndInicioLessThanEqualAndFimGreaterThan(space.id(), ReservationState.APROVADA, now, now))
            conflict("O laboratório não está liberado neste momento.");
        return space;
    }
    private static List<SoftwareItem> items(SoftwareRequestRequest request) {
        return request.softwares().stream().map(i -> new SoftwareItem(i.nome(), i.urlDownload(), i.tipoLicenca(), i.objetivoPedagogico())).toList();
    }
    private static void conflict(String message) { throw new BusinessException(HttpStatus.CONFLICT, message); }
    private static BusinessException notFound() { return new BusinessException(HttpStatus.NOT_FOUND, "Solicitação de software não encontrada."); }
}
