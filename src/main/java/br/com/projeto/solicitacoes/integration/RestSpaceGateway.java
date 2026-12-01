package br.com.projeto.solicitacoes.integration;

import java.util.UUID;

import br.com.projeto.solicitacoes.shared.BusinessException;
import br.com.projeto.solicitacoes.security.InternalKeyProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class RestSpaceGateway implements SpaceGateway {
    private final SpaceServiceProperties properties;
    private final InternalKeyProperties internalKey;
    private final RestTemplate client;
    public RestSpaceGateway(SpaceServiceProperties properties, InternalKeyProperties internalKey, RestTemplateBuilder builder) {
        this.properties = properties; this.internalKey = internalKey; this.client = builder.build();
    }
    @Override
    public SpaceContext get(UUID id) {
        if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "SPACE_SERVICE_BASE_URL não está configurada.");
        }
        try {
            var response = client.exchange(properties.baseUrl().replaceAll("/$", "") + "/interno/espacos/" + id,
                    HttpMethod.GET, authenticatedEntity(), SpaceServiceResponse.class).getBody();
            if (response == null) throw new BusinessException(HttpStatus.BAD_GATEWAY,
                    "Resposta vazia do serviço de espaços.");
            return new SpaceContext(response.id(), response.nome(), response.tipo(), response.centroAcademicoId(),
                    response.sigla(), response.ativo(), true, true);
        } catch (HttpClientErrorException.NotFound exception) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Espaço não encontrado.");
        } catch (RestClientException exception) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar o serviço de espaços.");
        }
    }
    private HttpEntity<Void> authenticatedEntity() {
        var headers = new HttpHeaders();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) headers.setBearerAuth(jwt.getTokenValue());
        if (internalKey.key() != null && !internalKey.key().isBlank()) headers.set("X-Internal-Key", internalKey.key());
        return new HttpEntity<>(headers);
    }
}
