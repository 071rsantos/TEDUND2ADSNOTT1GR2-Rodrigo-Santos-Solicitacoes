package br.com.projeto.solicitacoes.api;

import java.net.URI;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.ReservationState;
import br.com.projeto.solicitacoes.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservas")
public class ReservationController {
    private final ReservationService service;
    public ReservationController(ReservationService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request) {
        var response = service.create(request); return ResponseEntity.created(URI.create("/api/reservas/" + response.id())).body(response);
    }
    @PutMapping("/{id}") public ReservationResponse update(@PathVariable UUID id, @Valid @RequestBody ReservationRequest request) { return service.update(id, request); }
    @GetMapping("/{id}") public ReservationResponse find(@PathVariable UUID id) { return service.find(id); }
    @PatchMapping("/{id}/decisao") public ReservationResponse decide(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) { return service.decide(id, request); }
    @PatchMapping("/{id}/liberacao") public ReservationResponse release(@PathVariable UUID id) { return service.release(id); }
    @PatchMapping("/{id}/cancelamento") public ReservationResponse cancel(@PathVariable UUID id) { return service.cancel(id); }
    @GetMapping public PageResponse<ReservationResponse> list(@RequestParam(required = false) ReservationState estado,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) { return service.list(estado, pagina, tamanho); }
}
