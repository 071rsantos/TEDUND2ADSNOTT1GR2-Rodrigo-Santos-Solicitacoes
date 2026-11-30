# solicitacoes-service

Microsserviço independente de reservas de espaços acadêmicos e solicitações de software. Foi extraído conceitualmente do módulo `modules/solicitacoes` do monólito, sem copiar dependências internas e sem alterar o projeto original.

## Tecnologias

Java 21, Spring Boot 3.5.16, Spring MVC, Spring Security Resource Server, Spring Data JPA/Hibernate, PostgreSQL, Bean Validation, OpenAPI, JUnit 5/Mockito e Docker Compose.

## Execução

Configure `JWT_SECRET_BASE64` com pelo menos 32 bytes em Base64, o mesmo segredo e emissor do `user-service`, além de `USER_SERVICE_BASE_URL` e `SPACE_SERVICE_BASE_URL`.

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

O PostgreSQL local usa a porta `5434` e o serviço HTTP a porta `8083`.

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

## Dependências de integração

O serviço precisa dos contratos internos de usuário e espaço descritos em `ARQUITETURA.md`. Ele não consulta tabelas do monólito nem emite JWT.

## Limitações conhecidas

- Backfill dos dados existentes ainda é uma etapa de implantação.
- A API interna de contexto de espaços precisa ser publicada pelo serviço de espaços/monólito.
- O lock local não substitui uma coordenação distribuída caso existam múltiplos escritores externos.

# TEDUND2ADSNOTT1GR2-Rodrigo-Santos-Solicitacoes
