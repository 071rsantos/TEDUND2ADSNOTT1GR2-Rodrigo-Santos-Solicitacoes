package br.com.projeto.solicitacoes.security;

import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentActor {
    public UUID id() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) throw new AccessDeniedException("Usuário autenticado não encontrado.");
        try {
            var subject = authentication.getPrincipal() instanceof Jwt jwt ? jwt.getSubject() : authentication.getName();
            return UUID.fromString(subject);
        } catch (RuntimeException exception) { throw new AccessDeniedException("Token sem identificador de usuário válido."); }
    }
}
