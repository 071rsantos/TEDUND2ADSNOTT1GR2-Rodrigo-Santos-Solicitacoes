package br.com.projeto.solicitacoes.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.solicitacoes.api.ReservationRequest;
import br.com.projeto.solicitacoes.domain.AcademicType;
import br.com.projeto.solicitacoes.domain.ReservationPurpose;
import br.com.projeto.solicitacoes.domain.ReservationState;
import br.com.projeto.solicitacoes.integration.SpaceContext;
import br.com.projeto.solicitacoes.integration.SpaceGateway;
import br.com.projeto.solicitacoes.integration.UserContext;
import br.com.projeto.solicitacoes.integration.UserGateway;
import br.com.projeto.solicitacoes.repository.ReservationRepository;
import br.com.projeto.solicitacoes.security.CurrentActor;
import br.com.projeto.solicitacoes.shared.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {
    @Mock ReservationRepository reservations;
    @Mock UserGateway users;
    @Mock SpaceGateway spaces;
    @Mock CurrentActor actor;
    @Mock ResourceLockService resourceLocks;
    ReservationService service;
    final UUID userId = UUID.randomUUID();
    final UUID centerId = UUID.randomUUID();
    final UUID spaceId = UUID.randomUUID();
    final Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneId.of("America/Bahia"));

    @BeforeEach
    void setUp() {
        service = new ReservationService(reservations, users, spaces, actor, resourceLocks, clock);
        when(actor.id()).thenReturn(userId);
        lenient().when(users.get(userId)).thenReturn(new UserContext(userId, "Professor", true, AcademicType.PROFESSOR, centerId, Set.of("USUARIO")));
        lenient().when(spaces.get(spaceId)).thenReturn(new SpaceContext(spaceId, "Sala", br.com.projeto.solicitacoes.domain.SpaceType.SALA_AULA, centerId, "Centro", true, true, true));
        lenient().when(reservations.existsBySpaceIdAndEstadoAndInicioLessThanAndFimGreaterThan(any(), any(), any(), any())).thenReturn(false);
        lenient().when(reservations.existsByRequesterIdAndSpaceIdAndEstadoInAndInicioLessThanAndFimGreaterThan(any(), any(), any(), any(), any())).thenReturn(false);
        lenient().when(reservations.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsReservationAfterMinimumLeadTime() {
        var request = new ReservationRequest(spaceId, LocalDate.of(2026, 1, 2), LocalTime.of(10, 0), LocalTime.of(12, 0), ReservationPurpose.EVENTO, "Evento");
        var response = service.create(request);
        assertThat(response.estado()).isEqualTo(ReservationState.PENDENTE);
        verify(resourceLocks).lockInOrder(userId, spaceId);
    }

    @Test
    void rejectsReservationWithLessThanTwelveHours() {
        var request = new ReservationRequest(spaceId, LocalDate.of(2026, 1, 1), LocalTime.of(12, 0), LocalTime.of(14, 0), ReservationPurpose.EVENTO, "Evento");
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).status()).isEqualTo(HttpStatus.CONFLICT));
        verify(reservations, never()).saveAndFlush(any());
    }

    @Test
    void rejectsRegulatedClassForStudent() {
        when(users.get(userId)).thenReturn(new UserContext(userId, "Aluno", true, AcademicType.ALUNO, centerId, Set.of("USUARIO")));
        var request = new ReservationRequest(spaceId, LocalDate.of(2026, 1, 2), LocalTime.of(10, 0), LocalTime.of(12, 0), ReservationPurpose.AULA_REGULAMENTAR, "Aula");
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(BusinessException.class)
                .satisfies(error -> assertThat(((BusinessException) error).status()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
