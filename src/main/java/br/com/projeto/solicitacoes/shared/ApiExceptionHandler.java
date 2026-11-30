package br.com.projeto.solicitacoes.shared;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    ResponseEntity<?> business(BusinessException e) { return response(e.status(), e.getMessage()); }
    @ExceptionHandler({AccessDeniedException.class, InvalidBearerTokenException.class})
    ResponseEntity<?> security(RuntimeException e) { return response(e instanceof AccessDeniedException ? HttpStatus.FORBIDDEN : HttpStatus.UNAUTHORIZED,
            e instanceof AccessDeniedException ? "Acesso negado." : "Token inválido."); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException e) {
        var fields = e.getBindingResult().getFieldErrors().stream().collect(Collectors.toMap(x -> x.getField(), x -> x.getDefaultMessage(), (a,b) -> a));
        return ResponseEntity.badRequest().body(Map.of("timestamp", Instant.now(), "status", 400, "error", "Bad Request", "message", "Dados inválidos.", "fields", fields));
    }
    @ExceptionHandler({ConstraintViolationException.class, DataIntegrityViolationException.class})
    ResponseEntity<?> conflict(RuntimeException e) { return response(HttpStatus.CONFLICT, "A operação viola uma restrição de dados."); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> generic(Exception e) { return response(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível concluir a operação."); }
    private ResponseEntity<?> response(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("timestamp", Instant.now(), "status", status.value(), "error", status.getReasonPhrase(), "message", message));
    }
}
