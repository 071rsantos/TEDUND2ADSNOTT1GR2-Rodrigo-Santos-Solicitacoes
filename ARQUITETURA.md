# Arquitetura do solicitacoes-service

## Visão

```text
JWT do user-service
        |
Controllers REST + validação
        |
ReservationService / SoftwareRequestService
        |
Agregados JPA + ResourceLockService
        |
PostgreSQL próprio
        |
UserGateway / SpaceGateway (HTTP)
```

O serviço não possui dependência Java, JPA ou banco do monólito. Identificadores externos são UUIDs e os dados exibidos em histórico são snapshots.

## Camadas

- `api`: controllers, requests, responses e paginação.
- `service`: regras de negócio, autorização contextual e transações.
- `domain`: agregados, estados e objetos de valor embutidos.
- `repository`: Spring Data JPA e consultas de sobreposição/prioridade.
- `integration`: portas e adaptadores HTTP para usuários e espaços.
- `security`: validação JWT compatível com o emissor do `user-service`.
- `shared`: erros padronizados e locks.

## Concorrência

Criação e atualização usam transação serializável. O `ResourceLockService` mantém locks pessimistas locais para usuário e espaço e adquire-os em ordem determinística. Consultas de sobreposição usam a predicação `inicio < fimPedido AND fim > inicioPedido`.

Esse lock protege concorrência entre instâncias que usam o mesmo banco do microsserviço. Se outro serviço também puder gravar reservas, a escrita deverá ser centralizada neste serviço ou coordenada por um mecanismo distribuído.

## Segurança

- JWT HS256 com `JWT_ISSUER=urn:espacos-academicos` e `JWT_SECRET_BASE64` do serviço de identidade.
- Refresh tokens são rejeitados como Bearer tokens.
- O JWT identifica o ator; perfis e vínculos são consultados no `UserGateway`, evitando autoridades obsoletas no token.
- O serviço não emite tokens nem armazena senhas.

## Persistência

Persistência exclusivamente Spring Data JPA/Hibernate com PostgreSQL. A configuração utiliza `ddl-auto=update`, conforme a decisão do projeto, sem Flyway, Liquibase, scripts SQL ou JDBC manual.

## Integrações

### Usuários

```http
GET /api/internal/usuarios/{id}/contexto
X-Internal-Key: <INTERNAL_SYNC_KEY>
```

```json
{
  "id": "uuid",
  "fullName": "Nome",
  "active": true,
  "academicType": "PROFESSOR",
  "academicCenterId": "uuid",
  "profiles": ["USUARIO", "COLABORADOR"]
}
```

### Espaços

```http
GET /interno/espacos/{id}
X-Internal-Key: <INTERNAL_SYNC_KEY>
```

```json
{
  "id": "uuid",
  "centroAcademicoId": "uuid",
  "sigla": "LAB1",
  "nome": "Laboratório 1",
  "tipo": "LABORATORIO_INFORMATICA",
  "capacidade": 40,
  "ativo": true
}
```

O contrato de espaços retorna `{ id, centroAcademicoId, sigla, nome, tipo, capacidade, ativo }`.
O serviço mantém `sigla` como identificador textual do centro no snapshot legado quando o contrato
não fornece o nome do centro.

O terceiro contrato interno usado pelo ecossistema é consumido pelo `user-service`:

```http
GET /interno/centros-academicos/{id}/status
X-Internal-Key: <INTERNAL_SYNC_KEY>
```

Os três contratos usam JSON estável e identificadores UUID; respostas `404` representam recurso
inexistente e falhas de comunicação são convertidas em `502`. O serviço possui Eureka Client
(Spring Cloud `2025.0.3`) e Actuator, com apenas `GET /actuator/health/**` e `GET /actuator/info`
liberados sem autenticação.

Também são expostos, com `X-Internal-Key`, os relatórios `GET /interno/relatorios/espacos`,
`GET /interno/relatorios/minhas-solicitacoes` e a disponibilidade
`GET /interno/reservas/espacos-bloqueados`. A disponibilidade considera reservas pendentes e aprovadas
com sobreposição de intervalo.

## Evolução

O monólito deve migrar para consumir os endpoints deste serviço ou eventos de domínio. A remoção das tabelas compartilhadas só deve ocorrer depois de backfill, reconciliação dos estados e troca dos relatórios/consultas dependentes.
