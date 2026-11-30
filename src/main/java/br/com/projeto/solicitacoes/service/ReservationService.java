package br.com.projeto.solicitacoes.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import br.com.projeto.solicitacoes.api.DecisionRequest;
import br.com.projeto.solicitacoes.api.PageResponse;
import br.com.projeto.solicitacoes.api.ReservationRequest;
import br.com.projeto.solicitacoes.api.ReservationResponse;
import br.com.projeto.solicitacoes.domain.*;
import br.com.projeto.solicitacoes.integration.SpaceContext;
import br.com.projeto.solicitacoes.integration.SpaceGateway;
import br.com.projeto.solicitacoes.integration.UserContext;
import br.com.projeto.solicitacoes.integration.UserGateway;
import br.com.projeto.solicitacoes.repository.ReservationRepository;
import br.com.projeto.solicitacoes.security.CurrentActor;
import br.com.projeto.solicitacoes.shared.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReservationService {
    private static final List<ReservationState> OPEN = List.of(ReservationState.PENDENTE, ReservationState.APROVADA);
    private final ReservationRepository reservations;
    private final UserGateway users;
    private final SpaceGateway spaces;
    private final CurrentActor actor;
    private final ResourceLockService resourceLocks;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, UserGateway users, SpaceGateway spaces, CurrentActor actor,
                              ResourceLockService resourceLocks, Clock clock) {
        this.reservations = reservations; this.users = users; this.spaces = spaces; this.actor = actor;
        this.resourceLocks = resourceLocks; this.clock = clock;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public ReservationResponse create(ReservationRequest request) {
        var requester = requireRequester(actor.id());
        var space = requireActiveSpace(request.espacoId());
        var period = validatePeriod(request.data(), request.horaInicio(), request.horaFim(), request.finalidade(), requester);
        resourceLocks.lockInOrder(requester.id(), space.id());
        if (requester.academicType() == AcademicType.ALUNO && reservations.countByRequesterIdAndEstadoIn(requester.id(), OPEN) >= 3)
            conflict("Alunos podem manter no máximo três reservas pendentes ou aprovadas.");
        if (reservations.existsBySpaceIdAndEstadoAndInicioLessThanAndFimGreaterThan(space.id(), ReservationState.APROVADA, period.end(), period.start()))
            conflict("O espaço já está reservado nesse período.");
        if (reservations.existsByRequesterIdAndSpaceIdAndEstadoInAndInicioLessThanAndFimGreaterThan(requester.id(), space.id(), OPEN, period.end(), period.start()))
            conflict("Já existe solicitação sua em aberto para esse espaço e período.");
        return ReservationResponse.from(reservations.saveAndFlush(new Reservation(space, requester, period.start(), period.end(), request.finalidade(), request.justificativa(), clock.instant())));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public ReservationResponse update(UUID id, ReservationRequest request) {
        var references = reservations.references(id).orElseThrow(ReservationService::notFound);
        if (!actor.id().equals(references.getRequesterId())) throw new AccessDeniedException("Somente o solicitante edita a solicitação.");
        var requester = requireRequester(references.getRequesterId());
        var newSpace = requireActiveSpace(request.espacoId());
        resourceLocks.lockResources(requester.id(), references.getSpaceId(), newSpace.id());
        var reservation = reservations.findByIdForUpdate(id).orElseThrow(ReservationService::notFound);
        if (reservation.getEstado() != ReservationState.PENDENTE) conflict("Somente solicitações pendentes podem ser editadas.");
        var period = validatePeriod(request.data(), request.horaInicio(), request.horaFim(), request.finalidade(), requester);
        if (reservations.existsBySpaceIdAndEstadoAndInicioLessThanAndFimGreaterThan(newSpace.id(), ReservationState.APROVADA, period.end(), period.start()))
            conflict("O espaço já está reservado nesse período.");
        if (reservations.existsByRequesterIdAndSpaceIdAndEstadoInAndInicioLessThanAndFimGreaterThanAndIdNot(requester.id(), newSpace.id(), OPEN, period.end(), period.start(), id))
            conflict("Já existe solicitação sua em aberto para esse espaço e período.");
        reservation.update(newSpace, period.start(), period.end(), request.finalidade(), request.justificativa());
        reservations.flush(); return ReservationResponse.from(reservation);
    }

    public ReservationResponse decide(UUID id, DecisionRequest request) {
        var reservation = reservations.findByIdForUpdate(id).orElseThrow(ReservationService::notFound);
        var collaborator = requireCollaborator(actor.id());
        if (!collaborator.academicCenterId().equals(reservation.getSpaceCenterId()))
            throw new AccessDeniedException("Operação restrita ao centro acadêmico do colaborador.");
        if (reservation.getRequesterId().equals(collaborator.id())) throw new AccessDeniedException("O colaborador não avalia a própria solicitação.");
        if (reservation.getEstado() != ReservationState.PENDENTE) conflict("Somente solicitações pendentes podem ser avaliadas.");
        if (request.resultado() == DecisionResult.REPROVADA) {
            if (request.justificativa() == null || request.justificativa().isBlank())
                throw new BusinessException(HttpStatus.BAD_REQUEST, "A reprovação exige justificativa.");
        } else {
            requireActiveSpace(reservation.getSpaceId());
            var requester = users.get(reservation.getRequesterId());
            if (!requester.active()) conflict("O solicitante está inativo.");
            if (!clock.instant().isBefore(reservation.getInicio())) conflict("O período da reserva já começou.");
            resourceLocks.lockInOrder(reservation.getRequesterId(), reservation.getSpaceId());
            if (reservations.existsBySpaceIdAndEstadoAndInicioLessThanAndFimGreaterThan(reservation.getSpaceId(), ReservationState.APROVADA, reservation.getFim(), reservation.getInicio()))
                conflict("Há uma reserva aprovada sobreposta ao período.");
            if (reservation.getRequesterType() == AcademicType.ALUNO && reservation.getPurpose() == ReservationPurpose.EVENTO
                    && reservations.existsPriority(reservation.getSpaceId(), ReservationState.PENDENTE, AcademicType.PROFESSOR,
                    ReservationPurpose.AULA_REGULAMENTAR, reservation.getInicio(), reservation.getFim()))
                conflict("Avalie primeiro a solicitação docente de aula regulamentar concorrente.");
        }
        reservation.decide(request.resultado(), collaborator.id(), request.justificativa(), clock.instant());
        reservations.flush(); return ReservationResponse.from(reservation);
    }

    public ReservationResponse release(UUID id) {
        var reservation = reservations.findByIdForUpdate(id).orElseThrow(ReservationService::notFound);
        if (!actor.id().equals(reservation.getRequesterId())) throw new AccessDeniedException("Somente o solicitante confirma o fim do uso.");
        if (reservation.getEstado() != ReservationState.APROVADA) conflict("Somente reservas aprovadas podem ser liberadas.");
        if (clock.instant().isBefore(reservation.getInicio())) conflict("A liberação somente pode ocorrer a partir do início da reserva.");
        reservation.release(clock.instant()); reservations.flush(); return ReservationResponse.from(reservation);
    }

    public ReservationResponse cancel(UUID id) {
        var reservation = reservations.findByIdForUpdate(id).orElseThrow(ReservationService::notFound);
        var current = users.get(actor.id());
        boolean administrator = current.hasProfile("ADMINISTRADOR");
        if (!administrator && !actor.id().equals(reservation.getRequesterId())) throw new AccessDeniedException("Somente o solicitante ou administrador cancela a reserva.");
        if (reservation.getEstado() != ReservationState.PENDENTE && reservation.getEstado() != ReservationState.APROVADA) conflict("A reserva não está pendente ou aprovada.");
        if (!administrator && clock.instant().isAfter(reservation.getInicio())) conflict("O cancelamento próprio é permitido até o início da reserva.");
        reservation.cancel(current.id(), clock.instant()); reservations.flush(); return ReservationResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public ReservationResponse find(UUID id) {
        var reservation = reservations.findById(id).orElseThrow(ReservationService::notFound);
        var current = users.get(actor.id());
        if (!current.hasProfile("ADMINISTRADOR") && !actor.id().equals(reservation.getRequesterId())
                && (!current.hasProfile("COLABORADOR") || !current.academicCenterId().equals(reservation.getSpaceCenterId())))
            throw new AccessDeniedException("A consulta não pertence ao escopo do usuário.");
        return ReservationResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> list(ReservationState state, int page, int size) {
        validatePagination(page, size);
        var current = users.get(actor.id());
        Specification<Reservation> specification = (root, query, cb) -> {
            var scope = current.hasProfile("ADMINISTRADOR") ? cb.conjunction()
                    : current.hasProfile("COLABORADOR") ? cb.or(cb.equal(root.get("requesterId"), current.id()), cb.equal(root.get("spaceCenterId"), current.academicCenterId()))
                    : cb.equal(root.get("requesterId"), current.id());
            return state == null ? scope : cb.and(scope, cb.equal(root.get("estado"), state));
        };
        return PageResponse.from(reservations.findAll(specification, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "requestedAt", "id"))).map(ReservationResponse::from));
    }

    private UserContext requireRequester(UUID id) {
        var user = users.get(id);
        if (!user.active() || !user.hasProfile("USUARIO") || user.academicType() == null || user.academicCenterId() == null)
            throw new AccessDeniedException("Operação restrita a alunos e professores vinculados a um centro ativo.");
        return user;
    }
    private UserContext requireCollaborator(UUID id) {
        var user = users.get(id);
        if (!user.active() || !user.hasProfile("COLABORADOR") || user.academicCenterId() == null)
            throw new AccessDeniedException("Operação restrita a colaboradores vinculados.");
        return user;
    }
    private SpaceContext requireActiveSpace(UUID id) {
        var space = spaces.get(id);
        if (!space.active() || !space.centerActive() || !space.institutionActive()) conflict("O espaço, centro ou instituição está inativo.");
        return space;
    }
    private record Period(Instant start, Instant end) { }
    private Period validatePeriod(LocalDate date, LocalTime start, LocalTime end, ReservationPurpose purpose, UserContext user) {
        if (!end.isAfter(start)) throw new BusinessException(HttpStatus.BAD_REQUEST, "O término deve ser posterior ao início no mesmo dia.");
        var beginning = date.atTime(start).atZone(clock.getZone()).toInstant(); var finish = date.atTime(end).atZone(clock.getZone()).toInstant();
        if (beginning.isBefore(clock.instant().plus(Duration.ofHours(12)))) conflict("A antecedência mínima é de 12 horas.");
        if (purpose == ReservationPurpose.AULA_REGULAMENTAR && user.academicType() != AcademicType.PROFESSOR)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Aula regulamentar é uma finalidade exclusiva de docentes.");
        return new Period(beginning, finish);
    }
    private static void validatePagination(int page, int size) { if (page < 0 || size < 1 || size > 100) throw new BusinessException(HttpStatus.BAD_REQUEST, "Paginação inválida: tamanho deve estar entre 1 e 100."); }
    private static void conflict(String message) { throw new BusinessException(HttpStatus.CONFLICT, message); }
    private static BusinessException notFound() { return new BusinessException(HttpStatus.NOT_FOUND, "Reserva não encontrada."); }
}
