package br.com.projeto.solicitacoes.security;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class, GatewaySecretProperties.class,
        InternalKeyProperties.class,
        br.com.projeto.solicitacoes.integration.UserServiceProperties.class,
        br.com.projeto.solicitacoes.integration.SpaceServiceProperties.class})
public class SecurityConfiguration {
    @Bean
    GatewaySecretFilter gatewaySecretFilter(GatewaySecretProperties properties) {
        return new GatewaySecretFilter(properties);
    }

    @Bean
    InternalKeyFilter internalKeyFilter(InternalKeyProperties properties) {
        return new InternalKeyFilter(properties);
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties, java.time.Clock clock) {
        var decoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(Base64.getDecoder().decode(properties.secretBase64()), "HmacSHA256"))
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
        var timestamp = new JwtTimestampValidator(Duration.ZERO); timestamp.setClock(clock);
        OAuth2TokenValidator<Jwt> claims = jwt -> {
            if (jwt.getSubject() == null || jwt.getIssuedAt() == null || jwt.getExpiresAt() == null
                    || !jwt.getExpiresAt().isAfter(jwt.getIssuedAt()) || "REFRESH".equals(jwt.getClaimAsString("token_type")))
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestamp, new JwtIssuerValidator(properties.issuer()), claims));
        return decoder;
    }
    @Bean
    BearerTokenResolver bearerTokenResolver() {
        var resolver = new DefaultBearerTokenResolver();
        return request -> {
            var token = resolver.resolve(request);
            if (token != null) return token;
            if (request.getCookies() != null) for (var cookie : request.getCookies())
                if ("access_token".equals(cookie.getName()) && !cookie.getValue().isBlank()) return cookie.getValue();
            return null;
        };
    }
    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        var configuration = new CorsConfiguration(); configuration.setAllowedOrigins(properties.origins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-XSRF-TOKEN",
                "X-Gateway-Secret", "X-Internal-Key"));
        configuration.setExposedHeaders(List.of("Location")); configuration.setAllowCredentials(false);
        var source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**", configuration); return source;
    }
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, BearerTokenResolver resolver,
                                            GatewaySecretFilter gatewaySecretFilter, InternalKeyFilter internalKeyFilter,
                                            CorsProperties corsProperties) throws Exception {
        if (corsProperties.origins().isEmpty()) http.cors(cors -> cors.disable());
        else http.cors(cors -> { });
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/internal/**", "/interno/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.bearerTokenResolver(resolver).jwt(jwt -> { }))
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, exception) -> response.sendError(401)))
                .addFilterBefore(gatewaySecretFilter, BearerTokenAuthenticationFilter.class)
                .addFilterBefore(internalKeyFilter, BearerTokenAuthenticationFilter.class);
        return http.build();
    }
}
