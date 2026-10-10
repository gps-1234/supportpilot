import torch
import mlflow
from contextlib import asynccontextmanager
from fastapi import FastAPI, UploadFile, Form
from typing import Optional

from config import MLFLOW_TRACKING_URI
from ingestion import ingest_document
from retrieval import retrieve
from kafka_io import start_consumer_thread
from prometheus_client import make_asgi_app


@asynccontextmanager
async def lifespan(app: FastAPI):
    mlflow.set_tracking_uri(MLFLOW_TRACKING_URI)
    mlflow.set_experiment("supportpilot-rag")
    start_consumer_thread()
    yield


app = FastAPI(title="SupportPilot RAG Service", lifespan=lifespan)
app.mount("/metrics", make_asgi_app())


@app.get("/healthz")
async def healthz():
    return {"status": "ok"}


@app.post("/ingest")
async def ingest(tenant_id: str = Form(...), file: Optional[UploadFile] = None, text: Optional[str] = Form(None)):
    if file is not None:
        content = (await file.read()).decode("utf-8", errors="ignore")
        source_name = file.filename
    elif text is not None:
        content, source_name = text, "manual-entry"
    else:
        return {"error": "provide either a file or text"}
    count = ingest_document(tenant_id, source_name, content)
    return {"chunks_stored": count, "source": source_name}


@app.get("/query")
async def query(tenant_id: str, q: str):
    return {"results": retrieve(tenant_id, q)}
