package br.com.projeto.solicitacoes.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.gateway")
public record GatewaySecretProperties(String sharedSecret) { }
