package br.com.projeto.solicitacoes.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.internal")
public record InternalKeyProperties(String key) { }
