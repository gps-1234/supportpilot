"""
Standalone evaluation script: does retrieval actually surface the chunk that
contains the answer? Run this after ingesting the demo knowledge base, and
again any time you change chunking, the embedding model, or reranker — this
is the kind of check that belongs in CI before shipping a RAG change.
"""
from retrieval import retrieve

TENANT_ID = "11111111-1111-1111-1111-111111111111"

TEST_CASES = [
    {"query": "How long do I have to request a refund?", "must_contain": "30 days"},
    {"query": "Do you ship internationally?", "must_contain": "international"},
]


def run():
    passed = 0
    for case in TEST_CASES:
        results = retrieve(TENANT_ID, case["query"])
        combined = " ".join(r["text"].lower() for r in results)
        ok = case["must_contain"].lower() in combined
        print(f"[{'PASS' if ok else 'FAIL'}] {case['query']!r} -> expected {case['must_contain']!r}")
        passed += ok
    print(f"\n{passed}/{len(TEST_CASES)} passed")


if __name__ == "__main__":
    run()
