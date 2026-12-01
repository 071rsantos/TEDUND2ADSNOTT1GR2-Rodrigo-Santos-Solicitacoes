package br.com.projeto.solicitacoes.integration;

import java.util.UUID;

import br.com.projeto.solicitacoes.domain.SpaceType;

/** Contrato interno publicado pelo ted-espacos. */
public record SpaceServiceResponse(UUID id, UUID centroAcademicoId, String sigla, String nome,
                                   SpaceType tipo, Integer capacidade, boolean ativo) { }
