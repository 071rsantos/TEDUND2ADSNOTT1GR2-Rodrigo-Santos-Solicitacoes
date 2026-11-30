package br.com.projeto.solicitacoes.api;

import br.com.projeto.solicitacoes.domain.DecisionResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionRequest(@NotNull DecisionResult resultado, @Size(max = 2000) String justificativa) { }
