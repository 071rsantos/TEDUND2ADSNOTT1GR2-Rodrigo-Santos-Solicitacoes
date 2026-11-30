package br.com.projeto.solicitacoes.domain;

import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitacoes_locks")
public class ResourceLock {
    @Id @Column(name = "recurso_chave", length = 100) private String key;
    @Column(name = "recurso_id", nullable = false) private UUID resourceId;
    @Column(name = "tipo_recurso", nullable = false, length = 20) private String resourceType;
    protected ResourceLock() { }
    public ResourceLock(String key, String resourceType, UUID resourceId) { this.key = key; this.resourceType = resourceType; this.resourceId = resourceId; }
}
