package br.com.projeto.solicitacoes.service;

import java.util.UUID;
import br.com.projeto.solicitacoes.domain.ResourceLock;
import br.com.projeto.solicitacoes.repository.ResourceLockRepository;
import org.springframework.stereotype.Service;

@Service
public class ResourceLockService {
    private final ResourceLockRepository locks;
    public ResourceLockService(ResourceLockRepository locks) { this.locks = locks; }

    /** Local lock rows serialize competing requests for the same external user/space. */
    public void lock(String type, UUID id) {
        var key = type + ":" + id;
        if (locks.findByKeyForUpdate(key).isEmpty()) {
            locks.saveAndFlush(new ResourceLock(key, type, id));
        }
        locks.findByKeyForUpdate(key);
    }
    public void lockInOrder(UUID userId, UUID spaceId) {
        lockResources(userId, spaceId);
    }
    public void lockResources(UUID userId, UUID... spaceIds) {
        var keys = new java.util.ArrayList<String>();
        keys.add("USER:" + userId);
        for (var spaceId : spaceIds) keys.add("SPACE:" + spaceId);
        keys.sort(String::compareTo);
        for (var key : keys) {
            var parts = key.split(":", 2);
            lock(parts[0], UUID.fromString(parts[1]));
        }
    }
}
