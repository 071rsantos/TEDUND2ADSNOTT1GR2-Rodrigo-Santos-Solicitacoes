package br.com.projeto.solicitacoes.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.projeto.solicitacoes.api.SoftwareRequestRequest;
import br.com.projeto.solicitacoes.domain.AcademicType;
import br.com.projeto.solicitacoes.domain.SpaceType;
import br.com.projeto.solicitacoes.integration.SpaceContext;
import br.com.projeto.solicitacoes.integration.SpaceGateway;
import br.com.projeto.solicitacoes.integration.UserContext;
import br.com.projeto.solicitacoes.integration.UserGateway;
import br.com.projeto.solicitacoes.repository.ReservationRepository;
import br.com.projeto.solicitacoes.repository.SoftwareRequestRepository;
import br.com.projeto.solicitacoes.security.CurrentActor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.com.projeto.solicitacoes.shared.BusinessException;

@ExtendWith(MockitoExtension.class)
class SoftwareRequestServiceTest {
    @Mock SoftwareRequestRepository requests;
    @Mock ReservationRepository reservations;
    @Mock UserGateway users;
    @Mock SpaceGateway spaces;
    @Mock CurrentActor actor;
    @Mock ResourceLockService locks;

    @Test
    void onlyProfessorsCanCreateSoftwareRequests() {
        var id = UUID.randomUUID();
        when(actor.id()).thenReturn(id);
        when(users.get(id)).thenReturn(new UserContext(id, "Aluno", true, AcademicType.ALUNO, UUID.randomUUID(), Set.of("USUARIO")));
        var service = new SoftwareRequestService(requests, reservations, users, spaces, actor, locks,
                Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC));
        var request = new SoftwareRequestRequest(UUID.randomUUID(), List.of(new SoftwareRequestRequest.Item("IDE", "https://example.test/ide", br.com.projeto.solicitacoes.domain.SoftwareLicenseType.LIVRE, "Aula")));
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        org.mockito.Mockito.verify(requests, never()).saveAndFlush(any());
    }
}
