# SupportPilot

A multi-tenant customer support platform, built service-by-service to explore
real distributed-systems trade-offs rather than just wiring frameworks
together. `ticket-service` is the first piece: it owns ticket ingestion,
tenant isolation, and the event contract the rest of the system builds on.

## Architecture (current)

**Status: `ticket-service` only.** The service that consumes `ticket.created`
and produces `ticket.classified` (the actual AI classification step) doesn't
exist in this repo yet -- `ClassifiedListener` is written and ready to
consume that topic, but nothing publishes to it right now. That's the next
piece being built, not an oversight in what's here.

## What's built

**REST API** (`TicketController`)
- `POST /api/tickets` -- creates a ticket, returns `202 Accepted` with the
  generated `ticketId`. Tenant is passed via an `X-Tenant-Id` header.
- `GET /api/tickets` -- lists tickets for the calling tenant.
- An unrecognized `X-Tenant-Id` (one with no matching row in `tenants`)
  surfaces as `404`, not a raw SQL error -- enforced by a foreign key
  constraint at the DB layer and translated in `TicketController`'s
  exception handler, not by an application-level tenant check.

**Ticket creation** (`TicketService`)
- Inserts the ticket and publishes a `ticket.created` Kafka event inside the
  same `@Transactional` method. The Kafka send is synchronous
  (`kafka.send(...).join()`) -- if the broker doesn't ack, the exception
  propagates and the DB insert rolls back.

**Classification intake** (`ClassifiedListener`)
- Listens on `ticket.classified`, and applies the result (`intent`,
  `priority`, `sentiment`, `classifiedBy`) onto the ticket row.

**Schema** (`db/migration`)
- `tenants(id, name)`, `tickets(id, tenant_id FK, customer_email, subject,
  body, status, intent, priority, sentiment, classified_by, created_at)`,
  plus an index on `(tenant_id, created_at DESC)` for the list endpoint.
- Classification fields live directly on `tickets` rather than a separate
  table -- simpler to read, at the cost of losing history if a ticket is
  ever reclassified. Acceptable for now; would revisit if reclassification
  becomes a real requirement.

## Design decisions worth knowing about

- **`X-Tenant-Id` header instead of a JWT claim.** This is a deliberate
  Phase 1 placeholder (see the comment in `TicketController`) -- multi-tenancy
  is enforced today by the header + DB foreign key, not by auth. Phase 2
  replaces this with a tenant claim extracted from a verified JWT.
- **Synchronous Kafka publish, coupled to the DB transaction.** Blocking on
  `.join()` inside `create()` means a Kafka outage fails ticket creation
  outright, rather than the ticket landing in Postgres while the event
  publish is decoupled/retried separately (e.g. via an outbox table). This
  trades resilience-during-Kafka-outages for a simpler guarantee: if a
  ticket exists, an event for it was also durably published. Revisiting this
  with an outbox pattern is a reasonable next step if Kafka availability
  becomes a real concern.
- **DB-level tenant enforcement, not application-level.** Relying on the
  foreign key constraint (rather than checking tenant existence in code
  first) means there's one source of truth for "does this tenant exist,"
  and it's impossible for the check to drift out of sync with the schema.

## Running locally

```bash
# from repo root
docker compose -f infra/docker-compose.yml up -d   # Postgres + Kafka
cd services/ticket-service
mvn spring-boot:run
```

Service runs on `localhost:8081`. Example request:

```bash
curl -X POST localhost:8081/api/tickets \
  -H "Content-Type: application/json" \
  -H "X-Tenant-Id: 11111111-1111-1111-1111-111111111111" \
  -d '{"customerEmail":"a@b.com","subject":"Help","body":"My order is late"}'
```

(The demo tenant above is seeded by `V2__seed_demo_tenant.sql`.)

## Roadmap

- [ ] Classifier service: consume `ticket.created`, call an LLM/classification
      model, publish `ticket.classified`
- [ ] Replace `X-Tenant-Id` header with JWT-based tenant resolution
- [ ] Revisit synchronous Kafka publish if an outbox pattern becomes
      necessary
- [ ] Add integration tests around the Kafka publish/consume flow
