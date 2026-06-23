# Sistema de Gerenciamento de Portfólio de Projetos

API REST para gerenciar o ciclo de vida completo de projetos de uma empresa: análise de viabilidade, orçamento, equipe, classificação de risco e finalização — com relatório consolidado do portfólio.

> Projeto inicial (scaffold) gerado para o desafio técnico. Compila e roda de ponta a ponta; os testes de regra de negócio são unitários e não exigem banco.

---

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.1.0 (Spring Framework 7, Spring Security 7.1) |
| Persistência | Spring Data JPA + Hibernate |
| Banco | PostgreSQL 16 |
| Documentação | springdoc-openapi 3.0.x (Swagger UI) |
| Build | Gradle 8.14.3 (Kotlin DSL) + wrapper |
| Testes | JUnit 5 + Mockito + AssertJ |
| Cobertura | JaCoCo (mínimo 70% nas regras de negócio) |

---

## Arquitetura

Organização em camadas (MVC), com separação explícita entre `controller`, `service` e `repository`, DTOs de entrada/saída e mapeadores dedicados.

```
controller/   -> camada web (REST), recebe/retorna DTOs, sem regra de negócio
service/      -> regras de negócio (status, risco, alocação, relatório)
repository/   -> acesso a dados (Spring Data JPA + Specifications)
domain/       -> entidades JPA (Project, Member) e enums (ProjectStatus, RiskLevel)
dto/          -> records de request/response por contexto (project, member, report)
mapper/       -> conversão entidade <-> DTO
port/         -> MemberProvider (porta de inversão de dependência)
exception/    -> exceções de negócio + tratamento global (@RestControllerAdvice)
config/       -> Security, OpenAPI e seed de dados
```

### A API de membros "externa (mockada)" e a porta `MemberProvider`

O desafio pede que o cadastro de membros **não** seja feito diretamente, e sim por uma API REST externa mockada para criar e consultar membros. A modelagem adotada:

- `Member` é uma **entidade JPA local** — isso satisfaz tanto o requisito de relacionamento (gerente e membros alocados) quanto o uso de JPA/Hibernate.
- O `MemberController` (`/api/v1/members`) é a **API mockada** de criação e consulta de membros.
- O domínio de projetos **não** depende do `MemberService` diretamente: depende da porta `MemberProvider` (Inversão de Dependência, o "D" de SOLID). Hoje o `MemberService` implementa essa porta em processo; trocar por um cliente HTTP de um serviço de membros realmente externo seria uma alteração isolada nesse único ponto de costura, sem tocar no `ProjectService`.

---

## Regras de negócio implementadas

**Classificação de risco** (calculada dinamicamente, nunca persistida — `RiskClassificationService`):

| Risco | Critério |
|---|---|
| BAIXO | orçamento ≤ R$ 100.000 **e** prazo ≤ 3 meses |
| MÉDIO | orçamento entre R$ 100.001 e R$ 500.000 **ou** prazo entre 3 e 6 meses |
| ALTO | orçamento > R$ 500.000 **ou** prazo > 6 meses |

Como as faixas se sobrepõem, o cálculo é resolvido **do maior risco para o menor**. O prazo é o número de meses completos entre início e previsão de término (`ChronoUnit.MONTHS`).

**Fluxo de status** (fixo, sem cadastro, sem pular etapas — `ProjectStatus`):

```
EM_ANALISE → ANALISE_REALIZADA → ANALISE_APROVADA → INICIADO → PLANEJADO → EM_ANDAMENTO → ENCERRADO
```

`CANCELADO` pode ser aplicado a partir de qualquer estado **não terminal**. De um estado terminal (`ENCERRADO`/`CANCELADO`) não se sai, e não é permitido retroceder. Ao mover para `ENCERRADO`, a data real de término é registrada automaticamente.

**Exclusão:** bloqueada quando o status é `INICIADO`, `EM_ANDAMENTO` ou `ENCERRADO`.

**Alocação de membros:**
- de 1 a 10 membros por projeto;
- apenas membros com atribuição `funcionario` (comparação tolerante a acento/caixa);
- um membro não pode estar em mais de 3 projetos com status ativo (diferente de `ENCERRADO`/`CANCELADO`) ao mesmo tempo.

**Relatório do portfólio** (`/api/v1/reports/portfolio`): quantidade de projetos por status, total orçado por status, média de duração dos projetos encerrados e total de membros únicos alocados.

---

## Como rodar

### 1. Banco de dados (PostgreSQL via Docker)

```bash
docker compose up -d
```

Sobe um PostgreSQL 16 em `localhost:5432` (db `code_group`, usuário `portfolio`, senha `portfolio`) — exatamente o que o `application.yml` espera por padrão. Variáveis de ambiente (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`) podem sobrescrever esses valores.

### 2. Aplicação

```bash
./gradlew bootRun
```

A aplicação sobe em `http://localhost:8080`. Na primeira execução, um conjunto de membros de exemplo é semeado automaticamente (perfil diferente de `test`).

### 3. Documentação (Swagger UI)

```
http://localhost:8080/swagger-ui.html
```

Use o botão **Authorize** para informar as credenciais HTTP Basic.

---

## Segurança

Spring Security com HTTP Basic e usuários **em memória** (`SecurityConfig`):

| Usuário | Senha | Papel |
|---|---|---|
| `admin` | `admin123` | ROLE_ADMIN |
| `user` | `user123` | ROLE_USER |

As rotas do Swagger/OpenAPI são liberadas para facilitar a avaliação; o restante exige autenticação. Sessão `STATELESS`, CSRF desabilitado (API stateless).

---

## Endpoints principais

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/v1/projects` | cria projeto (status inicial `EM_ANALISE`) |
| GET | `/api/v1/projects` | lista paginada com filtros (nome, status, gerente, faixa de orçamento) |
| GET | `/api/v1/projects/{id}` | detalhe (inclui risco calculado) |
| PUT | `/api/v1/projects/{id}` | atualiza dados do projeto |
| DELETE | `/api/v1/projects/{id}` | exclui (respeitando a regra de status) |
| PATCH | `/api/v1/projects/{id}/status` | transição de status |
| POST | `/api/v1/projects/{id}/members` | aloca o conjunto de membros |
| POST | `/api/v1/members` | cria membro (API mockada) |
| GET | `/api/v1/members` | lista membros |
| GET | `/api/v1/members/{id}` | detalhe do membro |
| GET | `/api/v1/reports/portfolio` | relatório consolidado |

---

## Testes e cobertura

```bash
./gradlew test            # executa os testes
./gradlew check           # testes + verificação de cobertura (>= 70%)
```

Relatório HTML do JaCoCo: `build/reports/jacoco/test/html/index.html`.

Os testes de regra de negócio são **unitários e baseados em Mockito**, sem contexto Spring e sem banco — portanto rodam em qualquer ambiente, sem Docker. A verificação de cobertura (`jacocoTestCoverageVerification`) é focada nas classes que concentram regra de negócio (`service/**` e a máquina de estados em `domain/enums/**`), conforme o critério "70% nas regras de negócio".

Suites incluídas:
- `ProjectStatusTest` — transições, bloqueio de exclusão, estados terminais;
- `RiskClassificationServiceTest` — todas as fronteiras de risco;
- `ProjectServiceTest` — criação, exclusão, transição de status e alocação (funcionário, máx. 3 ativos, 1–10);
- `PortfolioReportServiceTest` — agregação por status e média de duração;
- `MemberServiceTest` e `MemberTest` — provedor de membros e regra `funcionario`.

---

## Premissas e decisões de projeto

- **Membro = entidade JPA local; API "externa" = `MemberController`**, consumida via porta `MemberProvider` (implementação em processo por padrão; ponto único para trocar por um cliente HTTP real).
- **Gerente** precisa ser um membro existente, mas **não** precisa ter atribuição `funcionario`; a restrição de `funcionario` vale apenas para os membros **alocados** ao projeto.
- **Alocação tem semântica de substituição**: cada chamada define o conjunto completo de membros do projeto, validando 1–10, `funcionario` e o limite de 3 alocações ativas.
- **Risco** é sempre calculado dinamicamente (nunca persistido), resolvido do maior para o menor.
- **Duração** para o cálculo de risco usa meses completos (`ChronoUnit.MONTHS`); a média de duração de projetos encerrados no relatório é expressa em **dias**.
- Sem Lombok e sem MapStruct: mapeadores manuais e `record`s para DTOs, mantendo o build simples e previsível.

---

## Roteiro de verificação rápida (smoke test via curl)

Sequência que exercita as principais regras de negócio de ponta a ponta. Assume a
aplicação em `http://localhost:8080`, credenciais HTTP Basic `admin:admin123`, e os
membros de exemplo já semeados (ids 1–4: Ana e Bruno são `funcionario`, Carla é
`gerente`, Diego é `terceirizado`).

### 1. Criar projeto — risco BAIXO (orçamento ≤ 100k e prazo ≤ 3 meses)

```bash
curl -u admin:admin123 -X POST http://localhost:8080/api/v1/projects \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Projeto Alpha",
    "startDate": "2026-01-01",
    "expectedEndDate": "2026-02-15",
    "totalBudget": 80000,
    "description": "Teste de risco baixo",
    "managerId": 1
  }'
```

Resposta (`201 Created`):

```json
{"id":1,"name":"Projeto Alpha","startDate":"2026-01-01","expectedEndDate":"2026-02-15",
 "actualEndDate":null,"totalBudget":80000,"description":"Teste de risco baixo",
 "status":"EM_ANALISE","riskLevel":"BAIXO",
 "manager":{"id":1,"name":"Ana Souza","attribution":"funcionario"},"members":[]}
```

### 2. Criar projeto — risco ALTO (orçamento > 500k)

```bash
curl -u admin:admin123 -X POST http://localhost:8080/api/v1/projects \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Projeto Beta",
    "startDate": "2026-01-01",
    "expectedEndDate": "2026-03-01",
    "totalBudget": 600000,
    "managerId": 1
  }'
```

Resposta (`201 Created`):

```json
{"id":2,"name":"Projeto Beta","startDate":"2026-01-01","expectedEndDate":"2026-03-01",
 "actualEndDate":null,"totalBudget":600000,"description":null,
 "status":"EM_ANALISE","riskLevel":"ALTO",
 "manager":{"id":1,"name":"Ana Souza","attribution":"funcionario"},"members":[]}
```

### 3. Alocar membro não-funcionário — recusado

```bash
curl -u admin:admin123 -X POST http://localhost:8080/api/v1/projects/2/members \
  -H "Content-Type: application/json" \
  -d '{"memberIds":[3]}'
```

Resposta (`422 Unprocessable Entity`):

```json
{"timestamp":"...","status":422,"error":"Unprocessable Entity",
 "message":"Membro 3 (Carla Dias) nao tem atribuicao 'funcionario' e nao pode ser alocado.",
 "path":"/api/v1/projects/2/members","fieldErrors":[]}
```

### 4. Alocar funcionários — aceito

```bash
curl -u admin:admin123 -X POST http://localhost:8080/api/v1/projects/2/members \
  -H "Content-Type: application/json" \
  -d '{"memberIds":[1,2]}'
```

Resposta (`200 OK`):

```json
{"id":2,"name":"Projeto Beta","status":"EM_ANALISE","riskLevel":"ALTO",
 "manager":{"id":1,"name":"Ana Souza","attribution":"funcionario"},
 "members":[{"id":1,"name":"Ana Souza","attribution":"funcionario"},
            {"id":2,"name":"Bruno Lima","attribution":"funcionario"}]}
```

### 5. Transição de status — válida (respeita a sequência)

```bash
curl -u admin:admin123 -X PATCH http://localhost:8080/api/v1/projects/2/status \
  -H "Content-Type: application/json" \
  -d '{"status":"ANALISE_REALIZADA"}'
```

Resposta (`200 OK`):

```json
{"id":2,"name":"Projeto Beta","status":"ANALISE_REALIZADA","riskLevel":"ALTO",
 "manager":{"id":1,"name":"Ana Souza","attribution":"funcionario"},
 "members":[{"id":1,"name":"Ana Souza","attribution":"funcionario"},
            {"id":2,"name":"Bruno Lima","attribution":"funcionario"}]}
```

### 6. Transição de status — inválida (pula etapa)

```bash
curl -u admin:admin123 -X PATCH http://localhost:8080/api/v1/projects/2/status \
  -H "Content-Type: application/json" \
  -d '{"status":"EM_ANDAMENTO"}'
```

Resposta (`422 Unprocessable Entity`):

```json
{"timestamp":"...","status":422,"error":"Unprocessable Entity",
 "message":"Transicao de status invalida: de ANALISE_REALIZADA para EM_ANDAMENTO. A sequencia logica nao pode ser violada.",
 "path":"/api/v1/projects/2/status","fieldErrors":[]}
```

### 7. Listagem paginada com filtros

```bash
# por status
curl -u admin:admin123 "http://localhost:8080/api/v1/projects?status=ANALISE_REALIZADA"

# por faixa de orçamento, com paginação e ordenação
curl -u admin:admin123 "http://localhost:8080/api/v1/projects?minBudget=100000&page=0&size=10&sort=totalBudget,desc"
```

Resposta (`200 OK`) — envelope de paginação do Spring Data:

```json
{"content":[ ... ],"totalElements":1,"totalPages":1,"number":0,"size":10,
 "pageable":{"pageNumber":0,"pageSize":10,"paged":true}, "first":true,"last":true,"empty":false}
```

### 8. Relatório consolidado do portfólio

```bash
curl -u admin:admin123 http://localhost:8080/api/v1/reports/portfolio
```

Resposta (`200 OK`):

```json
{"summaryByStatus":[{"status":"ANALISE_REALIZADA","projectCount":1,"totalBudget":600000.00}],
 "averageClosedDurationDays":0.0,"uniqueAllocatedMembers":2}
```

### 9. Exclusão bloqueada por status

Leve um projeto até `INICIADO` (passo a passo) e tente excluí-lo — deve ser recusado:

```bash
curl -u admin:admin123 -X PATCH http://localhost:8080/api/v1/projects/2/status \
  -H "Content-Type: application/json" -d '{"status":"ANALISE_APROVADA"}'
curl -u admin:admin123 -X PATCH http://localhost:8080/api/v1/projects/2/status \
  -H "Content-Type: application/json" -d '{"status":"INICIADO"}'

curl -u admin:admin123 -X DELETE http://localhost:8080/api/v1/projects/2
```

Resposta do DELETE (`422 Unprocessable Entity`):

```json
{"timestamp":"...","status":422,"error":"Unprocessable Entity",
 "message":"Projeto com status INICIADO nao pode ser excluido.",
 "path":"/api/v1/projects/2","fieldErrors":[]}
```