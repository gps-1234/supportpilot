import uuid
from langchain_chroma import Chroma
from langchain_huggingface import HuggingFaceEmbeddings
from langchain_core.documents import Document
from langchain_text_splitters import RecursiveCharacterTextSplitter

from config import CHROMA_PATH, EMBEDDING_MODEL, CONFIDENTIAL_KEYWORDS

_embeddings = HuggingFaceEmbeddings(model_name=EMBEDDING_MODEL)
_splitter = RecursiveCharacterTextSplitter(chunk_size=800, chunk_overlap=100)

_vectorstore = Chroma(
    collection_name="knowledge_base",
    embedding_function=_embeddings,
    persist_directory=CHROMA_PATH,
)


def is_confidential(text: str) -> bool:
    lower = text.lower()
    return any(keyword in lower for keyword in CONFIDENTIAL_KEYWORDS)


def ingest_document(tenant_id: str, source_name: str, text: str) -> int:
    """Split, tag confidentiality, embed via LangChain's Chroma wrapper, and store.
    Every chunk carries tenant_id so retrieval can never cross tenant boundaries."""
    chunks = _splitter.split_text(text)
    docs = [
        Document(
            page_content=chunk,
            metadata={
                "tenant_id": tenant_id,
                "source": source_name,
                "chunk_index": i,
                "confidential": is_confidential(chunk),
            },
        )
        for i, chunk in enumerate(chunks)
    ]
    ids = [str(uuid.uuid4()) for _ in docs]
    _vectorstore.add_documents(docs, ids=ids)
    return len(docs)


def get_vectorstore() -> Chroma:
    return _vectorstore
