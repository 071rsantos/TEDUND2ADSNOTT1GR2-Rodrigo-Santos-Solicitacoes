package br.com.projeto.solicitacoes.integration;

import java.util.UUID;
import br.com.projeto.solicitacoes.domain.SpaceType;

public record SpaceContext(UUID id, String name, SpaceType type, UUID centerId, String centerName,
                           boolean active, boolean centerActive, boolean institutionActive) { }
