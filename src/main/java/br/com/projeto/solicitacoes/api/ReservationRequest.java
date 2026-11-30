package br.com.projeto.solicitacoes.api;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.ReservationPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservationRequest(@NotNull UUID espacoId, @NotNull LocalDate data,
        @NotNull LocalTime horaInicio, @NotNull LocalTime horaFim, @NotNull ReservationPurpose finalidade,
        @NotBlank @Size(max = 2000) String justificativa) { }
