import hashlib
import json

import chromadb
import redis

from config import REDIS_HOST, REDIS_PORT, CACHE_SIMILARITY_THRESHOLD, CHROMA_PATH
from ingestion import _embeddings

_redis = redis.Redis(host=REDIS_HOST, port=REDIS_PORT, decode_responses=True)
_cache_client = chromadb.PersistentClient(path=f"{CHROMA_PATH}_cache")
_cache_collection = _cache_client.get_or_create_collection(name="qa_cache")


def _redis_key(tenant_id: str, query_id: str) -> str:
    return f"reply:{tenant_id}:{query_id}"


def get_cached_reply(tenant_id: str, query: str) -> dict | None:
    """Semantic cache lookup: has a near-duplicate question been answered
    before for this tenant? Returns {'draftReply', 'sources'} or None."""
    query_embedding = _embeddings.embed_query(query)
    results = _cache_collection.query(
        query_embeddings=[query_embedding], n_results=1, where={"tenant_id": tenant_id}
    )
    if not results["ids"] or not results["ids"][0]:
        return None
    if results["distances"][0][0] > CACHE_SIMILARITY_THRESHOLD:
        return None
    query_id = results["metadatas"][0][0]["query_id"]
    cached = _redis.get(_redis_key(tenant_id, query_id))
    return json.loads(cached) if cached else None


def store_reply(tenant_id: str, query: str, reply: str, sources: list[str]) -> None:
    query_id = hashlib.sha256(f"{tenant_id}:{query}".encode()).hexdigest()[:16]
    _cache_collection.add(
        ids=[query_id],
        embeddings=[_embeddings.embed_query(query)],
        metadatas=[{"tenant_id": tenant_id, "query_id": query_id}],
        documents=[query],
    )
    _redis.set(
        _redis_key(tenant_id, query_id),
        json.dumps({"draftReply": reply, "sources": sources}),
        ex=60 * 60 * 24,
    )
