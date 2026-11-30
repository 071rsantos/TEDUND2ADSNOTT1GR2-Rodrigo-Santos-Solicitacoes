package br.com.projeto.solicitacoes.integration;

import java.util.Set;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.AcademicType;

public record UserContext(UUID id, String fullName, boolean active, AcademicType academicType,
                          UUID academicCenterId, Set<String> profiles) {
    public boolean hasProfile(String profile) { return profiles != null && profiles.contains(profile); }
}
