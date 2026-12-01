# solicitacoes-service

Microsserviço independente de reservas de espaços acadêmicos e solicitações de software. Foi extraído conceitualmente do módulo `modules/solicitacoes` do monólito, sem copiar dependências internas e sem alterar o projeto original.

## Tecnologias

Java 21, Spring Boot 3.5.16, Spring MVC, Spring Security Resource Server, Spring Data JPA/Hibernate, PostgreSQL, Bean Validation, OpenAPI, JUnit 5/Mockito e Docker Compose.

## Execução

Configure `JWT_SECRET_BASE64` com pelo menos 32 bytes em Base64, `JWT_ISSUER=urn:espacos-academicos`,
`GATEWAY_SHARED_SECRET`, `INTERNAL_SYNC_KEY`, além de `USER_SERVICE_BASE_URL` e `SPACE_SERVICE_BASE_URL`.

```powershell
mvnw.cmd clean verify
mvnw.cmd spring-boot:run
```

O serviço escuta em `http://localhost:8083`; Swagger em `http://localhost:8083/swagger-ui.html`.

## Docker

Copie `.env.example` para `.env`, substitua o segredo e execute:

```powershell
docker compose up --build
```

No Docker integrado, o PostgreSQL e o serviço HTTP ficam disponíveis somente na rede Compose (`expose`);
o gateway deve ser o único componente publicado externamente.

## APIs

| Método | Endpoint | Escopo |
|---|---|---|
| POST | `/api/reservas` | usuário acadêmico ativo |
| GET | `/api/reservas` e `/api/reservas/{id}` | próprio escopo |
| PUT | `/api/reservas/{id}` | solicitante, enquanto pendente |
| PATCH | `/api/reservas/{id}/decisao` | colaborador do centro |
| PATCH | `/api/reservas/{id}/liberacao` | solicitante, a partir do início |
| PATCH | `/api/reservas/{id}/cancelamento` | solicitante ou administrador |
| POST | `/api/solicitacoes-software` | professor ativo |
| GET | `/api/solicitacoes-software` e `/api/solicitacoes-software/{id}` | próprio escopo |
| PUT | `/api/solicitacoes-software/{id}` | solicitante, enquanto pendente |
| PATCH | `/api/solicitacoes-software/{id}/decisao` | colaborador do centro |
| PATCH | `/api/solicitacoes-software/{id}/cancelamento` | solicitante ou administrador |
| GET | `/interno/relatorios/espacos?centroAcademicoId={uuid}` | `X-Internal-Key`; decisões por centro |
| GET | `/interno/relatorios/minhas-solicitacoes?solicitanteId={uuid}` | `X-Internal-Key`; solicitações do usuário |
| GET | `/interno/reservas/espacos-bloqueados?inicio={instant}&fim={instant}` | `X-Internal-Key` ou `X-Chave-Interna` |

## Dependências de integração

O serviço precisa dos contratos internos de usuário e espaço descritos em `ARQUITETURA.md`. Ele não consulta tabelas do monólito nem emite JWT.

Todas as rotas `/api/**` exigem `X-Gateway-Secret`; chamadas internas usam `X-Internal-Key` (ou
`X-Chave-Interna` em `/interno/**`). Os endpoints
`GET /actuator/health/**` e `GET /actuator/info` são liberados para health checks. CORS é desabilitado
quando `CORS_ALLOWED_ORIGINS` estiver vazio.

## Limitações conhecidas

- Backfill dos dados existentes ainda é uma etapa de implantação.
- A API interna de contexto de espaços precisa ser publicada pelo serviço de espaços/monólito.
- O lock local não substitui uma coordenação distribuída caso existam múltiplos escritores externos.

# TEDUND2ADSNOTT1GR2-Rodrigo-Santos-Solicitacoes
