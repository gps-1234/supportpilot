from sentence_transformers import CrossEncoder

from ingestion import get_vectorstore
from config import TOP_K_RETRIEVE, TOP_K_RERANK, RERANKER_MODEL


_scorer = CrossEncoder(RERANKER_MODEL)


def retrieve(
    tenant_id: str,
    query: str,
    include_confidential: bool = False
) -> list[dict]:
    """
    Two-stage retrieval:
    1. Retrieve top-K documents from the vector store.
    2. Rerank them using a cross-encoder.
    """

    where = (
        {"tenant_id": tenant_id}
        if include_confidential
        else {
            "$and": [
                {"tenant_id": tenant_id},
                {"confidential": False}
            ]
        }
    )

    # Stage 1: vector similarity search
    vectorstore = get_vectorstore()

    docs = vectorstore.similarity_search(
        query,
        k=TOP_K_RETRIEVE,
        filter=where
    )

    if not docs:
        return []

    # Stage 2: cross-encoder reranking
    pairs = [
        [query, doc.page_content]
        for doc in docs
    ]

    scores = _scorer.predict(pairs)

    ranked = sorted(
        zip(docs, scores),
        key=lambda x: float(x[1]),
        reverse=True
    )

    ranked = ranked[:TOP_K_RERANK]

    return [
        {
            "text": doc.page_content,
            "source": doc.metadata.get("source", "unknown"),
            "score": float(score)
        }
        for doc, score in ranked
    ]
