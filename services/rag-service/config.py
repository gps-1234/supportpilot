import os

CHROMA_PATH = os.getenv("CHROMA_PATH", "./chroma_data")
EMBEDDING_MODEL = os.getenv("EMBEDDING_MODEL", "all-MiniLM-L6-v2")
RERANKER_MODEL = os.getenv("RERANKER_MODEL", "cross-encoder/ms-marco-MiniLM-L-6-v2")
KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP", "localhost:9092")
OLLAMA_URL = os.getenv("OLLAMA_URL", "http://localhost:11434")
OLLAMA_MODEL = os.getenv("OLLAMA_MODEL", "llama3.2:3b")
MLFLOW_TRACKING_URI = os.getenv("MLFLOW_TRACKING_URI", "file:./mlruns")

TOP_K_RETRIEVE = 8   # stage 1: cheap vector search, cast a wide net
TOP_K_RERANK = 3     # stage 2: expensive but accurate, keep only the best few

# Ingest-time confidentiality filter (your "Data Security and Governance" touch):
# any chunk containing these phrases is tagged confidential and excluded from
# normal retrieval unless explicitly requested.
CONFIDENTIAL_KEYWORDS = ["internal only", "confidential", "do not share"]

REDIS_HOST = os.getenv("REDIS_HOST", "localhost")
REDIS_PORT = int(os.getenv("REDIS_PORT", "6379"))
# Chroma's default distance is cosine distance (0 = identical). Lower = stricter match.
CACHE_SIMILARITY_THRESHOLD = float(os.getenv("CACHE_SIMILARITY_THRESHOLD", "0.15"))

