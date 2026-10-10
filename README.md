# SupportPilot

SupportPilot is a customer support platform that automatically reads incoming support tickets, figures out what they're about (intent, priority, sentiment), and drafts a reply using AI — based on a company's own knowledge base — for a human agent to review before sending.

I built this to learn and practice working with microservices, Kafka, and GenAI/RAG together in one project.

## How it works

1. A customer submits a ticket through the API.
2. `ticket-service` saves it and announces it on Kafka.
3. `classifier-service` picks it up and labels it (intent, priority, sentiment) using a local LLM. If the LLM isn't available, it falls back to simple keyword rules so the ticket still gets processed.
4. `rag-service` also picks it up, searches the company's knowledge base, and drafts a reply using an LLM, grounded in the retrieved documents.
5. Everything gets saved back to the ticket in Postgres, and an agent can review it in the dashboard.

## Services

- **ticket-service** (Java, Spring Boot) — the main API: create tickets, list tickets, store results.
- **classifier-service** (Java, Spring Boot) — labels tickets using an LLM, with a rule-based fallback.
- **auth-service** (Java, Spring Boot) — login/signup, issues JWT tokens so each company only sees its own tickets.
- **rag-service** (Python, FastAPI, LangChain) — searches the knowledge base and drafts replies.
- **dashboard** (React) — simple UI to log in and see tickets update live.

## Tech I used

- **Apache Kafka** — services talk to each other through events instead of calling each other directly.
- **Spring Boot + Postgres** — REST APIs and data storage.
- **JWT auth** — each request is tied to a company (tenant), so one company can't see another's data.
- **LangChain + Chroma** — retrieval-augmented generation (RAG): finds relevant knowledge-base text and reranks it before generating an answer.
- **Redis** — caches answers to similar questions so the same question isn't processed twice.
- **MLflow** — logs how long retrieval/generation take and how confident the matches were.
- **Docker** — Kafka, Postgres, Redis, Prometheus, and Grafana all run in containers.
- **Prometheus + Grafana** — basic monitoring dashboards for each service.
- **GitHub Actions** — automatically builds and tests the code on every push.
- **Kubernetes manifests** — included to show how this could be deployed, though I'm running everything locally for now.

## A few things I made sure to handle

- If the LLM is down, the pipeline doesn't get stuck — it just uses simpler rules.
- Failed messages don't get silently dropped — they retry a few times, then go to a separate "dead letter" topic so nothing is lost.
- Each company's data (tickets, knowledge base, cached answers) is kept separate from every other company's.
- The AI is told to only answer from the retrieved documents, and I wrote a small script that checks whether retrieval actually finds the right information, to catch bad answers early.

## Running it locally

**You'll need:** Java 21, Maven, Python 3.12, Node.js, Docker Desktop, and optionally [Ollama](https://ollama.com) (`ollama pull llama3.2:3b`) for real AI responses — without it, the fallback rules still work.

**1. Start Kafka, Postgres, Redis, Prometheus, Grafana**
```bash
cd infra
docker compose up -d

export MSYS_NO_PATHCONV=1   # only needed on Git Bash / Windows
for t in ticket.created ticket.classified ticket.created.DLT ticket.reply.drafted; do
  docker exec kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server localhost:9092 --create --topic $t --partitions 3 --replication-factor 1
done
```

**2. Set a shared secret for login tokens**
```bash
export JWT_SECRET="$(openssl rand -base64 32)"
```

**3. Start each service** (one per terminal)
```bash
cd services/auth-service        && mvn spring-boot:run   # port 8083
cd services/ticket-service      && mvn spring-boot:run   # port 8081
cd services/classifier-service  && mvn spring-boot:run   # port 8082

cd services/rag-service
python -m venv venv && source venv/Scripts/activate
pip install -r requirements.txt
uvicorn main:app --port 8084
```

**4. Add some knowledge base content**
```bash
curl -X POST http://localhost:8084/ingest \
  -F "tenant_id=11111111-1111-1111-1111-111111111111" \
  -F "text=Refund policy: Customers may request a refund within 30 days of purchase."
```

**5. Sign up, create a ticket, and check the result**
```bash
curl -X POST http://localhost:8083/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"agent@demo.co","password":"password123","tenantId":"11111111-1111-1111-1111-111111111111","role":"agent"}'
# copy the token from the response

curl -X POST http://localhost:8081/api/tickets \
  -H "Content-Type: application/json" -H "Authorization: Bearer <token>" \
  -d '{"customerEmail":"a@b.com","subject":"Refund question","body":"How long do I have to request a refund?"}'

docker exec postgres psql -U support supportpilot \
  -c "select subject, status, intent, draft_reply from tickets order by created_at desc limit 1;"
```

**6. Optional: run the dashboard**
```bash
cd dashboard
npm install
npm run dev   # http://localhost:5173
```

## What I'd add next

- Deploy it somewhere real (right now everything runs locally to keep it free).
- Replace polling in the dashboard with real-time updates (WebSockets).
- Make the "save to database, then publish to Kafka" step fully crash-safe (outbox pattern).
