package br.com.projeto.solicitacoes.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.integrations.user")
public record UserServiceProperties(String baseUrl) { }
