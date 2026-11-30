# Análise do módulo de solicitações

## Escopo

Esta análise foi realizada sobre o monólito `TEDUND1ADSNOTT1GR2_BACK`. Nenhum arquivo do monólito foi alterado. O novo projeto fica em `C:\workspaceRS7\arquitetura_sistemas\solicitacoes-service`.

## Componentes encontrados

| Responsabilidade | Origem no monólito | Extração |
|---|---|---|
| Reservas | `modules/solicitacoes/entities/Reserva.java` | `domain/Reservation.java` |
| Solicitações de software | `modules/solicitacoes/entities/SolicitacaoSoftware.java` | `domain/SoftwareRequest.java` |
| Itens de software | `SoftwareSolicitado.java` | `SoftwareItem.java` |
| Estados e decisões | `EstadoReserva`, `EstadoSolicitacaoSoftware`, `ResultadoDecisao`, `FinalidadeReserva` | Enums de domínio |
| API de reservas | `ReservaController` | `ReservationController` |
| API de software | `SolicitacaoSoftwareController` | `SoftwareRequestController` |
| Casos de uso | `ReservaService`, `SolicitacaoSoftwareService` | Services independentes |
| Consultas e locks | `ReservaRepository`, `SolicitacaoSoftwareRepository` | Repositories JPA próprios |

## Contratos preservados

### Reservas

- `POST /api/reservas`
- `PUT /api/reservas/{id}`
- `GET /api/reservas/{id}`
- `GET /api/reservas?estado=&pagina=&tamanho=`
- `PATCH /api/reservas/{id}/decisao`
- `PATCH /api/reservas/{id}/liberacao`
- `PATCH /api/reservas/{id}/cancelamento`

### Solicitações de software

- `POST /api/solicitacoes-software`
- `PUT /api/solicitacoes-software/{id}`
- `GET /api/solicitacoes-software/{id}`
- `GET /api/solicitacoes-software?estado=&pagina=&tamanho=`
- `PATCH /api/solicitacoes-software/{id}/decisao`
- `PATCH /api/solicitacoes-software/{id}/cancelamento`

Os nomes e caminhos públicos permanecem em português para reduzir impacto nos consumidores atuais. O serviço não implementa login: autenticação continua sendo responsabilidade do `user-service`; este serviço apenas valida os mesmos JWTs.

## Modelo de dados extraído

### `reservas`

O agregado contém período, finalidade, justificativa, estado, decisão, cancelamento e liberação. Em vez de relacionamentos JPA externos, armazena:

- `espaco_id`, `espaco_nome`, `centro_espaco_id`, `centro_espaco_nome`;
- `solicitante_id`, `solicitante_nome`, `centro_solicitante_id`, `tipo_solicitante`;
- timestamps e UUIDs de autores de decisão/cancelamento.

Os nomes são snapshots para que o histórico não mude quando outro serviço alterar um cadastro.

### `solicitacoes_software` e `softwares_solicitados`

Mantêm os mesmos snapshots de usuário/espaço/centro e uma coleção ordenada de itens com nome, URL de download, tipo de licença e objetivo pedagógico.

### `solicitacoes_locks`

Tabela local de locks pessimistas para chaves `USER:{uuid}` e `SPACE:{uuid}`. Ela não replica entidades externas; apenas serializa operações concorrentes que alteram limites, períodos e estados.

## Regras de negócio identificadas e preservadas

### Reserva

1. Apenas usuários ativos com perfil `USUARIO`, tipo acadêmico e centro podem solicitar.
2. A antecedência mínima é de 12 horas.
3. O término deve ser posterior ao início no mesmo dia.
4. `AULA_REGULAMENTAR` é exclusiva de professores.
5. Alunos mantêm no máximo três reservas pendentes ou aprovadas.
6. Não há sobreposição de reservas aprovadas no mesmo espaço.
7. O mesmo solicitante não pode manter duplicidade aberta para espaço/período.
8. Somente o solicitante edita a própria reserva pendente.
9. Colaborador do centro avalia; não pode avaliar a própria solicitação.
10. Reprovação exige justificativa.
11. Aprovação exige espaço, centro, instituição e solicitante ativos; respeita prioridade de aula docente sobre evento de aluno.
12. Liberação só ocorre pelo solicitante a partir do início da reserva.
13. Cancelamento próprio é permitido até o início, sem janela adicional de duas horas; administrador pode cancelar a qualquer momento permitido pelo estado.
14. Listagem respeita escopo: administrador vê tudo, colaborador vê próprio centro e usuário vê próprios pedidos.

### Software

1. Somente docentes ativos com perfil `USUARIO` solicitam software.
2. O espaço deve ser laboratório de informática ativo e o centro/instituição devem estar ativos.
3. O laboratório precisa estar liberado no instante da solicitação/decisão.
4. Edição e cancelamento próprios são permitidos somente enquanto pendente.
5. Administrador pode cancelar solicitação pendente.
6. Colaborador do centro decide, não decide a própria solicitação e precisa justificar reprovação.

## Dependências externas

O monólito possui relacionamentos JPA diretos com:

- `Usuario` e `TipoAcademico`;
- `EspacoAcademico`, `TipoEspaco`;
- `CentroAcademico` e estado da instituição;
- `UsuarioAtual` e `EscopoInstitucional`.

No microsserviço, essas dependências viraram duas portas:

- `UserGateway`: `GET /api/internal/usuarios/{id}/contexto`, retornando identidade, perfis, tipo, centro e situação;
- `SpaceGateway`: `GET /api/internal/espacos/{id}/contexto-reserva`, retornando espaço, tipo, centro e estados de atividade.

As chamadas propagam o Bearer JWT original. Falha de integração retorna `502`; URL ausente retorna `503`; recurso inexistente retorna `404`.

## Problemas arquiteturais observados

- Reservas e software dependiam do mesmo grafo JPA de usuários, espaços e centros.
- Locks pessimistas eram obtidos diretamente em entidades de outros módulos.
- Relatórios consumiam entidades/DTOs de solicitações diretamente.
- A validação de centro ativo dependia de navegação JPA até a instituição.
- O banco compartilhado impedia evolução independente do módulo.

## Estratégia de extração

1. Criar banco PostgreSQL próprio e esquema gerenciado exclusivamente por JPA/Hibernate (`ddl-auto=update`), sem Flyway/Liquibase/scripts SQL.
2. Persistir apenas reservas, solicitações, itens e locks locais.
3. Manter snapshots imutáveis dos dados externos necessários à leitura histórica.
4. Consumir usuário e espaço por APIs internas autenticadas.
5. Trocar os consumidores de relatórios por contratos REST/eventos.
6. Migrar dados existentes por backfill/reconciliação em etapa de implantação; esta entrega não lê nem escreve o banco do monólito.

## Decisões pendentes

- Publicar os dois contratos internos de contexto nos serviços de usuários e espaços.
- Definir se a coordenação de locks entre múltiplas réplicas será apenas local ou apoiada por uma solução distribuída.
- Definir idempotência por chave de requisição para reenvios de criação.
- Definir eventos de reserva aprovada/liberada para atualizar disponibilidade e relatórios.
