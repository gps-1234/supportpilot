import asyncio
import json
import logging
import threading
import time

import mlflow
from kafka import KafkaConsumer, KafkaProducer
from prometheus_client import Counter, Histogram

from config import KAFKA_BOOTSTRAP
from retrieval import retrieve
from generation import generate_reply
from cache import get_cached_reply, store_reply

TICKETS_PROCESSED = Counter("rag_tickets_processed_total", "Tickets processed")
CACHE_HITS = Counter("rag_cache_hits_total", "Semantic cache hits")
RETRIEVAL_LATENCY = Histogram("rag_retrieval_latency_seconds", "Retrieval latency")
GENERATION_LATENCY = Histogram("rag_generation_latency_seconds", "Generation latency")

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
log = logging.getLogger("rag-kafka")

_producer = KafkaProducer(
    bootstrap_servers=KAFKA_BOOTSTRAP,
    value_serializer=lambda v: json.dumps(v).encode(),
)


def _handle(evt: dict):
    TICKETS_PROCESSED.inc()
    ticket_id, tenant_id = evt["ticketId"], evt["tenantId"]
    text = f"{evt['subject']}\n{evt['body']}"

    with mlflow.start_run(run_name=f"ticket-{ticket_id}"):
        cached = get_cached_reply(tenant_id, text)
        mlflow.log_metric("cache_hit", 1 if cached else 0)

        if cached:
            CACHE_HITS.inc()
            reply, sources = cached["draftReply"], cached["sources"]
        else:
            t0 = time.time()
            chunks = retrieve(tenant_id, text)
            RETRIEVAL_LATENCY.observe(time.time() - t0)
            mlflow.log_metric("retrieve_latency_ms", (time.time() - t0) * 1000)
            mlflow.log_metric("chunks_found", len(chunks))
            if chunks:
                mlflow.log_metric("top_rerank_score", chunks[0]["score"])

            t1 = time.time()
            if chunks:
                reply = asyncio.run(generate_reply(text, chunks))
            else:
                reply = "Thanks for reaching out — an agent will review your request shortly."
            GENERATION_LATENCY.observe(time.time() - t1)
            mlflow.log_metric("generate_latency_ms", (time.time() - t1) * 1000)

            sources = [c["source"] for c in chunks]
            store_reply(tenant_id, text, reply, sources)

    out = {
        "ticketId": ticket_id,
        "tenantId": tenant_id,
        "draftReply": reply,
        "sources": sources,
    }
    _producer.send("ticket.reply.drafted", value=out)
    _producer.flush()
    log.info("drafted reply for %s using %d source(s)", ticket_id, len(sources))


def _consume_loop():
    consumer = KafkaConsumer(
        "ticket.created",
        bootstrap_servers=KAFKA_BOOTSTRAP,
        group_id="rag-service",
        auto_offset_reset="earliest",
        value_deserializer=lambda v: json.loads(v.decode()),
    )
    log.info("rag-service kafka consumer started")
    for msg in consumer:
        try:
            _handle(msg.value)
        except Exception:
            log.exception("failed to process ticket %s", msg.value.get("ticketId"))


def start_consumer_thread():
    threading.Thread(target=_consume_loop, daemon=True).start()