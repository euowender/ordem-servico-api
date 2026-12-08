# Ordem de Serviço API

API REST completa para gestão de **ordens de serviço de uma assistência técnica de TI**: clientes (PF/PJ com validação de CPF/CNPJ), equipamentos, orçamento com peças e estoque, máquina de estados auditável, SLA por prioridade, atribuição de técnicos com limite simultâneo e relatórios operacionais e financeiros.

Projeto de portfólio em **Java 21 + Spring Boot 4**, construído com testes automatizados (unitários e de integração) e documentação OpenAPI.

## Stack

- **Java 21** (Temurin) · **Spring Boot 4.0.10** · Maven Wrapper
- Spring Web MVC · Spring Data JPA (Hibernate) · Spring Security + JWT (HS256) · Bean Validation
- **Flyway** (migrações versionadas) · **H2** no perfil dev/testes · **PostgreSQL** no perfil prod
- springdoc-openapi (Swagger UI) · Actuator (health) · JUnit 5/6 + Mockito + MockMvc + AssertJ
- Docker multi-stage + docker-compose (app + PostgreSQL)

## Arquitetura

```
HTTP ──► controle/   (controllers REST, @PreAuthorize por papel)
          │
          ▼
        servico/     (regras de negócio, transações, máquina de estados)
          │
          ▼
        repositorio/ (Spring Data JPA, consultas agregadas)
          │
          ▼
        dominio/     (entidades JPA, enums, @Version p/ optimistic locking)

transversais: seguranca/ (JWT, filtro, SecurityConfig) · excecao/ (ProblemDetail RFC 7807)
              validacao/ (CPF/CNPJ) · dto/ (records de entrada/saída) · config/ (OpenAPI, seed)
```

Decisões técnicas relevantes:

- **Erros padronizados** em `application/problem+json` (RFC 7807): 400 com mapa de campos, 401/403 de segurança, 404, 409 para conflitos de regra/estado/concorrência.
- **Dinheiro em `BigDecimal`** (nunca `float`/`double`), total do orçamento calculado no servidor a partir dos itens.
- **Estoque com reserva**: item de peça baixa o estoque ao entrar no orçamento; remover o item ou cancelar a ordem devolve o estoque. Estoque nunca fica negativo (regra no serviço + `CHECK` no banco).
- **Máquina de estados rigorosa** (`StatusOrdem`): transições fora do mapa retornam 409 com os próximos estados permitidos. Guardas adicionais: aguardar aprovação exige orçamento com itens; reparar exige aprovação registrada; voltar ao diagnóstico limpa a aprovação.
- **Histórico auditável**: toda transição (e a abertura/aprovação/atribuição) grava quem fez, quando, de→para e observação.
- **Concorrência**: `@Version` nas entidades críticas → conflito de escrita simultânea vira 409, não dado corrompido.
- **SLA por prioridade**: CRÍTICA 8h · ALTA 24h · MÉDIA 72h · BAIXA 120h corridas da abertura; relatório de vencidas ordenado pelo maior atraso.
- **Segurança**: senhas com BCrypt, JWT stateless com expiração, autorização por papel (`ADMIN`, `TECNICO`, `ATENDENTE`) nos endpoints, login com resposta única para credencial inválida (não revela se o e-mail existe).

## Como rodar

### Local (perfil dev, H2 em memória, com dados de demonstração)

```bash
./mvnw spring-boot:run
# API em http://localhost:8080 · Swagger em http://localhost:8080/swagger-ui.html
```

Usuários de demonstração (senha de todos: `ordem123`):

| E-mail | Papel |
|---|---|
| `admin@assistencia.local` | ADMIN |
| `tecnico@assistencia.local` | TECNICO |
| `atendente@assistencia.local` | ATENDENTE |

### Docker Compose (app + PostgreSQL)

```bash
docker compose up --build
```

### Produção (PostgreSQL externo)

Defina as variáveis de `.env.example` (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` com 32+ caracteres, `SPRING_PROFILES_ACTIVE=prod`) e rode o jar:

```bash
./mvnw package -DskipTests
java -jar target/ordem-servico-api-0.0.1-SNAPSHOT.jar
```

## Fluxo principal (exemplo com curl)

```bash
# 1) login
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"atendente@assistencia.local","senha":"ordem123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")

# 2) abrir ordem (cliente/equipamento do seed: ids 1 e 1)
curl -s -X POST localhost:8080/api/ordens -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"clienteId":1,"equipamentoId":1,"prioridade":"ALTA","descricaoProblema":"Notebook lento"}'
```

O ciclo completo: `ABERTA → EM_DIAGNOSTICO → AGUARDANDO_APROVACAO → EM_REPARO → PRONTA → ENTREGUE`, com `POST /api/ordens/{id}/itens`, `POST /api/ordens/{id}/aprovar-orcamento` e `POST /api/ordens/{id}/transicoes`. Todos os endpoints estão documentados no Swagger.

## Endpoints (resumo)

| Recurso | Rotas | Papéis de escrita |
|---|---|---|
| Autenticação | `POST /api/auth/login` | público |
| Usuários | `POST/GET /api/usuarios`, `GET /api/usuarios/tecnicos`, `PATCH /api/usuarios/{id}/ativo` | ADMIN |
| Clientes | `POST/PUT/GET /api/clientes` (filtros + paginação) | ADMIN, ATENDENTE |
| Equipamentos | `POST/GET /api/equipamentos`, `GET /api/equipamentos/cliente/{id}` | ADMIN, ATENDENTE |
| Peças | `POST/PUT/GET /api/pecas` | ADMIN |
| Ordens | `POST/GET /api/ordens`, `POST /{id}/transicoes`, `POST /{id}/aprovar-orcamento`, `PUT /{id}/tecnico`, `POST/DELETE /{id}/itens` | conforme operação |
| Relatórios | `GET /api/relatorios/ordens-por-status`, `/tempo-medio-reparo`, `/faturamento`, `/pecas-mais-usadas`, `/sla-vencidas` | qualquer autenticado |
| Operação | `GET /actuator/health` | público |

## Testes

```bash
./mvnw verify
```

A suíte cobre: validação de CPF/CNPJ por dígitos verificadores; a matriz completa de transições válidas/inválidas da máquina de estados; guardas de negócio (orçamento vazio, reparo sem aprovação, estoque insuficiente, limite do técnico, estorno no cancelamento); segurança por papel (401/403) e login; fluxo completo ponta a ponta via MockMvc com baixa de estoque e faturamento; relatórios agregados; consultas JPA customizadas; e o formato ProblemDetail dos erros.

## Limitações honestas

- **Docker não foi executado no ambiente de desenvolvimento** (indisponível na máquina de build): o `Dockerfile`/`docker-compose.yml` estão escritos e revisados, e o healthcheck usa `/actuator/health`, verificado com a aplicação rodando fora do Docker. Rode `docker compose up --build` para validar no seu ambiente.
- **Testes de integração usam H2** (mesmas migrações Flyway do PostgreSQL, SQL portável). Testcontainers com PostgreSQL real é o próximo passo natural quando houver Docker no CI.
- Autenticação é JWT de acesso único (sem refresh token nem revogação); para produção, adicione refresh rotativo e lista de revogação.
- O seed de demonstração só roda com `SEED_ENABLED=true` (padrão no perfil dev; desligado no prod) e usa dados fictícios.
- SLA em horas corridas (não usa calendário de dias úteis/feriados).

## Roadmap

- [ ] Testcontainers (PostgreSQL) nos testes de integração
- [ ] Refresh token rotativo + revogação
- [ ] Notificações ao cliente (e-mail/WhatsApp) nas mudanças de status
- [ ] SLA em horas úteis com calendário de feriados
- [ ] Anexos/fotos do equipamento na abertura da ordem
- [ ] Métricas de negócio no Actuator (Micrometer/Prometheus)

## Licença

MIT — veja [LICENSE](LICENSE).
