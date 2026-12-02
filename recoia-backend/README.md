# RecoIA — backend

Personalised recommendations of the **university library's books** for students, plus **Biblio**, a library chatbot.
Spring Boot microservices + Spring Cloud + REST / GraphQL / gRPC + a local AI (Ollama).

![Architecture](docs/architecture.png)

## Services

| Service | Type | Port | Role | Web services |
|---|---|---|---|---|
| config-service | technical | 8888 | Central configuration (Spring Cloud Config, native) | – |
| discovery-service | technical | 8761 | Eureka registry | – |
| gateway-service | technical | 8080 | Single entry point, routing, JWT check, CORS | – |
| user-service | business | 8081 | Register, login (JWT), student profile | REST |
| catalog-service | business | 8082 (+ gRPC 9092) | Books CRUD, CSV import, cover images, search | REST, **GraphQL**, **gRPC server** |
| activity-service | business | 8083 (+ gRPC 9093) | Views, ratings, favorites, feedback, stats | REST, **gRPC server** |
| recommendation-service | business | 8084 | AI recommendations + Biblio chatbot (Ollama, local) | REST, **gRPC client**, Feign |

Each business service has its **own PostgreSQL database**: `user_db`, `catalog_db`, `activity_db`, `recommendation_db`.

```mermaid
flowchart LR
  A[Angular :4200] -- REST / GraphQL --> G[gateway-service :8080]
  G --> U[user-service :8081]
  G --> C[catalog-service :8082]
  G --> AC[activity-service :8083]
  G --> R[recommendation-service :8084]
  R -- OpenFeign REST --> U
  R -- gRPC :9092 --> C
  R -- gRPC :9093 --> AC
  R -- HTTP --> OLL[(Ollama, local AI :11434)]
  CFG[config-service :8888] -.-> G & U & C & AC & R
  EU[discovery-service :8761] -.-> G & U & C & AC & R
```

## Requirements

- Java 17 or more, Maven (IntelliJ includes Maven)
- **PostgreSQL**: create the 4 databases once by running `docs/init-db.sql`
    (e.g. `psql -U postgres -f docs/init-db.sql`). Default login: `postgres` / `postgres`,
    or set the `DB_PASSWORD` environment variable.
- **Ollama** (the AI, runs locally, no internet needed): install it from ollama.com, then run once:
  `ollama pull nomic-embed-text` (vectors) and `ollama pull llama3.2` (Biblio chatbot)

## Run (in this order)

1. `config-service`
2. `discovery-service` → check http://localhost:8761
3. `user-service`, `catalog-service`, `activity-service`
4. `recommendation-service` (Ollama must be running)
5. `gateway-service`

In IntelliJ: open the `recoia-backend` folder, wait for Maven to import, run **Maven → Lifecycle → compile** once
(it generates the gRPC classes from the `.proto` files), then run each `*Application` class.

From a terminal: `mvn -q compile` at the root, then `mvn spring-boot:run` inside each service folder.

## Test accounts (created automatically)

- Admin: `admin@recoia.edu` / `admin123`
- Students: 35 random students, password `student123` (3 example emails are printed in the user-service console)

## Main endpoints (through the gateway, http://localhost:8080)

| Method | URL | Who |
|---|---|---|
| POST | /api/auth/register · /api/auth/login | public |
| GET | /api/auth/interests | public |
| GET / PUT | /api/users/me | student |
| POST | /graphql (`books`, `book`, `genres`) | student |
| GET | /api/books, /api/books/{id} | student |
| POST / PUT / DELETE | /api/books... · POST /api/books/import · POST /api/books/{id}/image | admin |
| GET | /api/books/{id}/image | public |
| POST | /api/activity/views · /favorites · /feedback | student |
| PUT | /api/activity/ratings | student |
| GET | /api/activity/books/{id} · /ratings/me · /favorites/me | student |
| GET | /api/recommendations/me?limit=10 | student |
| POST | /api/chat/ask `{"message": "..."}` (Biblio: search by description) | student |
| GET | /api/chat/why/{bookId} (Biblio: why this book?) | student |
| GET | /api/activity/stats · /api/recommendations/stats | admin |
| POST | /api/recommendations/admin/sync | admin |

Every request except the public ones needs the header `Authorization: Bearer <token>` (token returned by login).

### Quick test with curl

```bash
# login
curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
     -d '{"email":"admin@recoia.edu","password":"admin123"}'

# GraphQL search (replace TOKEN)
curl -s -X POST http://localhost:8080/graphql -H "Authorization: Bearer TOKEN" -H "Content-Type: application/json" \
     -d '{"query":"{ books(search:\"algorithms\") { content { id title author imageUrl } totalPages } }"}'
```

Useful pages: Eureka http://localhost:8761 · GraphiQL http://localhost:8082/graphiql ·


More details: [docs/EXPLANATION.md](docs/EXPLANATION.md)
