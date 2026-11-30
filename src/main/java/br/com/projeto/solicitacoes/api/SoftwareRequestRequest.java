package br.com.projeto.solicitacoes.api;

import java.util.List;
import java.util.UUID;
import br.com.projeto.solicitacoes.domain.SoftwareLicenseType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SoftwareRequestRequest(@NotNull UUID espacoId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Item> softwares) {
    public record Item(@NotBlank @Size(max = 200) String nome,
            @NotBlank @Size(max = 2048) @Pattern(regexp = "https?://.+", message = "A URL deve usar HTTP ou HTTPS.") String urlDownload,
            @NotNull SoftwareLicenseType tipoLicenca,
            @NotBlank @Size(max = 2000) String objetivoPedagogico) { }
}
