# SupportPilot

SupportPilot is a customer support platform that automatically processes incoming support tickets, identifies their intent, priority, and sentiment, and drafts AI-powered replies using a company's own knowledge base. A human support agent reviews the generated reply before sending it.

I built this project to learn and practice working with microservices, Kafka, and Generative AI/RAG together in one application.

## How it works

1. A customer submits a ticket through the API.
2. `ticket-service` saves it and publishes an event to Kafka.
3. `classifier-service` consumes the event and identifies the ticket's intent, priority, and sentiment using an LLM. If the LLM is unavailable, it falls back to keyword-based rules.
4. `rag-service` also consumes the event, searches the company's knowledge base, and drafts a reply using an LLM based on the retrieved documents.
5. The classification results and generated reply are saved back to the ticket in PostgreSQL for an agent to review.

## Services

- **ticket-service** (Java, Spring Boot) — Main API for creating tickets, retrieving tickets, and storing processing results.
- **classifier-service** (Java, Spring Boot) — Classifies tickets using an LLM with a rule-based fallback.
- **auth-service** (Java, Spring Boot) — Handles registration and authentication, issuing JWT tokens to ensure tenant-level access control.
- **rag-service** (Python, FastAPI, LangChain) — Retrieves relevant knowledge-base content and generates contextual replies.
- **dashboard** (React) — UI for agents to log in and view tickets.

## Tech Stack

- **Java + Spring Boot** — REST APIs and microservice development.
- **Apache Kafka** — Event-driven communication between services.
- **PostgreSQL** — Persistent storage for tickets and application data.
- **JWT Authentication** — Secures APIs and enforces tenant-level access.
- **LangChain + ChromaDB** — Implements retrieval-augmented generation (RAG) using vector search.
- **Redis** — Caches responses to similar queries.
- **MLflow** — Tracks retrieval and generation experiments.
- **Ollama** — Runs local LLMs for classification and reply generation.
- **Prometheus + Grafana** — Collects and visualizes service metrics.
- **Docker Compose** — Runs infrastructure dependencies locally.
- **GitHub Actions** — Automates build and code validation on pushes and pull requests.

## Key Implementation Details

- **Fallback handling:** If the LLM is unavailable, the classifier can use keyword-based rules to continue processing tickets.
- **Kafka failure handling:** Failed messages are retried and can be routed to a dead-letter topic.
- **Tenant isolation:** Ticket data, knowledge-base documents, and cached responses are separated by tenant.
- **RAG pipeline:** Retrieves relevant documents, reranks them, and uses the retrieved context to generate replies.
- **Monitoring:** Exposes application metrics through Prometheus endpoints for monitoring service behavior.

## Running Locally

### Prerequisites

- Java 21
- Maven
- Python 3.12
- Node.js (optional, for the dashboard)
- Docker Desktop (for the infrastructure services)
- Ollama (optional, for local LLM inference)

To use the local LLM:

```bash
ollama pull llama3.2:3b
```

### 1. Start Infrastructure Services

```bash
cd infra
docker compose up -d kafka postgres redis prometheus
```

To start Grafana as well:

```bash
docker compose up -d grafana
```

Create the required Kafka topics:

```bash
export MSYS_NO_PATHCONV=1

for t in ticket.created ticket.classified ticket.created.DLT ticket.reply.drafted; do
  docker exec kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server localhost:9092 \
    --create --topic "$t" --partitions 3 --replication-factor 1
done
```

### 2. Configure JWT Secret

Generate a shared Base64-encoded secret for the authentication and ticket services:

```bash
export JWT_SECRET="$(openssl rand -base64 32)"
```

Use the same secret in both services.

### 3. Start Application Services

Run each service in a separate terminal.

**Auth Service**

```bash
cd services/auth-service
mvn spring-boot:run
```

**Ticket Service**

```bash
cd services/ticket-service
mvn spring-boot:run
```

**Classifier Service**

```bash
cd services/classifier-service
mvn spring-boot:run
```

**RAG Service**

```bash
cd services/rag-service
python -m venv venv
source venv/Scripts/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8084
```

### 4. Add Knowledge-Base Content

```bash
curl -X POST http://localhost:8084/ingest \
  -F "tenant_id=11111111-1111-1111-1111-111111111111" \
  -F "text=Refund policy: Customers may request a refund within 30 days of purchase."
```

### 5. Register an Agent and Create a Ticket

Register an agent:

```bash
curl -X POST http://localhost:8083/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"agent@demo.co","password":"password123","tenantId":"11111111-1111-1111-1111-111111111111","role":"agent"}'
```

Copy the JWT token from the response.

Create a ticket:

```bash
curl -X POST http://localhost:8081/api/tickets \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"customerEmail":"a@b.com","subject":"Refund question","body":"How long do I have to request a refund?"}'
```

Check the stored result:

```bash
docker exec postgres psql -U support supportpilot \
  -c "SELECT subject, status, intent, draft_reply FROM tickets ORDER BY created_at DESC LIMIT 1;"
```

### 6. API Documentation and Monitoring

- **Ticket Service Swagger UI:** `http://localhost:8081/swagger-ui.html` (after adding Springdoc).
- **Auth Service Swagger UI:** `http://localhost:8083/swagger-ui.html` (after adding Springdoc).
- **RAG Service API Docs:** `http://localhost:8084/docs`
- **Prometheus:** `http://localhost:9090`
- **Grafana:** `http://localhost:3000`

### 7. Optional: Run the Dashboard

```bash
cd dashboard
npm install
npm run dev
```

Dashboard URL: `http://localhost:5173`

## Future Improvements

- Deploy the application to a cloud environment.
- Replace dashboard polling with WebSockets for real-time updates.
- Implement the transactional outbox pattern to make database writes and Kafka publishing more reliable.
- Expand automated integration testing across services.
