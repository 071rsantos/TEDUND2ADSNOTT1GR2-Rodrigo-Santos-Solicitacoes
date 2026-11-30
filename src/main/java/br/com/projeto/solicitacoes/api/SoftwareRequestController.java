package br.com.projeto.solicitacoes.api;

import java.net.URI;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.SoftwareRequestState;
import br.com.projeto.solicitacoes.service.SoftwareRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/solicitacoes-software")
public class SoftwareRequestController {
    private final SoftwareRequestService service;
    public SoftwareRequestController(SoftwareRequestService service) { this.service = service; }
    @PostMapping
    public ResponseEntity<SoftwareRequestResponse> create(@Valid @RequestBody SoftwareRequestRequest request) {
        var response = service.create(request); return ResponseEntity.created(URI.create("/api/solicitacoes-software/" + response.id())).body(response);
    }
    @PutMapping("/{id}") public SoftwareRequestResponse update(@PathVariable UUID id, @Valid @RequestBody SoftwareRequestRequest request) { return service.update(id, request); }
    @PatchMapping("/{id}/cancelamento") public SoftwareRequestResponse cancel(@PathVariable UUID id) { return service.cancel(id); }
    @GetMapping("/{id}") public SoftwareRequestResponse find(@PathVariable UUID id) { return service.find(id); }
    @GetMapping public PageResponse<SoftwareRequestResponse> list(@RequestParam(required = false) SoftwareRequestState estado,
            @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) { return service.list(estado, pagina, tamanho); }
    @PatchMapping("/{id}/decisao") public SoftwareRequestResponse decide(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) { return service.decide(id, request); }
}
