# RecoIA

Personalised book recommendations for university students, plus Biblio, a library chatbot.
Module: Ingénierie Web module (M2 ISII).

## Architecture
![Architecture](recoia-backend/docs/architecture.png)

## Contents
- [`recoia-backend/`](recoia-backend/README.md): Spring Boot microservices (REST, GraphQL, gRPC) + Ollama AI
- [`recoia-frontend/`](recoia-frontend/README.md): Angular app

## Quick start
1. Install Java 17+, Node 22.22+ or 24 LTS, PostgreSQL, and Ollama
2. Backend: follow [recoia-backend/README.md](recoia-backend/README.md)
3. Frontend: follow [recoia-frontend/README.md](recoia-frontend/README.md)
4. Open http://localhost:4200

## Test accounts
- Admin: `admin@recoia.edu` / `admin123`
- Students: 35 random students, password `student123`