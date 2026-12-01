package br.com.projeto.solicitacoes.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

public class GatewaySecretFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Gateway-Secret";
    private final GatewaySecretProperties properties;

    public GatewaySecretFilter(GatewaySecretProperties properties) { this.properties = properties; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        var path = request.getRequestURI();
        var context = request.getContextPath();
        if (context != null && !context.isEmpty()) path = path.substring(context.length());
        return (!path.startsWith("/api/") && !path.equals("/interno") && !path.startsWith("/interno/"))
                || path.equals("/api/internal") || path.startsWith("/api/internal/")
                || path.equals("/interno") || path.startsWith("/interno/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!matches(properties.sharedSecret(), request.getHeader(HEADER))) {
            response.sendError(HttpStatus.FORBIDDEN.value(), "Gateway secret inválido.");
            return;
        }
        filterChain.doFilter(request, response);
    }

    static boolean matches(String expected, String received) {
        if (expected == null || expected.isBlank() || received == null || received.isBlank()) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), received.getBytes(StandardCharsets.UTF_8));
    }
}
