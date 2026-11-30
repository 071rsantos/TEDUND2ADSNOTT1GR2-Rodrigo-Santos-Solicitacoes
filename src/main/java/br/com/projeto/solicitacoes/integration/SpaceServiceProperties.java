package br.com.projeto.solicitacoes.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.integrations.space")
public record SpaceServiceProperties(String baseUrl) { }
