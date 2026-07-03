import json
import logging
import os
import uuid
from datetime import datetime

import chromadb

import config
from embedding import embed

logger = logging.getLogger("document_store")

_COLLECTION_NAME = "knowledge_chunks"


def _meta_path() -> str:
    os.makedirs(config.DOCS_PATH, exist_ok=True)
    return os.path.join(config.DOCS_PATH, "documents.json")


def _load_meta() -> dict:
    path = _meta_path()
    if not os.path.exists(path):
        return {}
    with open(path, "r", encoding="utf-8") as f:
        return json.load(f)


def _save_meta(meta: dict) -> None:
    path = _meta_path()
    with open(path, "w", encoding="utf-8") as f:
        json.dump(meta, f, ensure_ascii=False, indent=2)


def _collection():
    client = chromadb.PersistentClient(path=config.CHROMA_PATH)
    return client.get_or_create_collection(
        name=_COLLECTION_NAME,
        metadata={"hnsw:space": "cosine"},
    )


def add_document(title: str, file_name: str, file_type: str, chunks: list[str]) -> dict:
    """Embed and store all chunks for a document. Returns document metadata."""
    doc_id = str(uuid.uuid4())
    chunk_count = len(chunks)
    if chunk_count == 0:
        raise ValueError("文档解析后无可用文本")

    logger.info("Embedding %d chunks for doc %s", chunk_count, doc_id)
    vectors = embed(chunks)
    ids = [f"{doc_id}_{i}" for i in range(chunk_count)]
    metadatas = [
        {
            "doc_id": doc_id,
            "title": title,
            "file_type": file_type,
            "chunk_index": i,
        }
        for i in range(chunk_count)
    ]

    col = _collection()
    col.add(ids=ids, embeddings=vectors, documents=chunks, metadatas=metadatas)

    doc_meta = {
        "doc_id": doc_id,
        "title": title,
        "file_name": file_name,
        "file_type": file_type,
        "chunk_count": chunk_count,
        "created_at": datetime.now().isoformat(timespec="seconds"),
    }
    meta = _load_meta()
    meta[doc_id] = doc_meta
    _save_meta(meta)
    logger.info("Stored document %s (%s, %d chunks)", doc_id, title, chunk_count)
    return doc_meta


def list_documents() -> list[dict]:
    meta = _load_meta()
    return sorted(meta.values(), key=lambda d: d.get("created_at", ""), reverse=True)


def delete_document(doc_id: str) -> bool:
    meta = _load_meta()
    if doc_id not in meta:
        return False
    col = _collection()
    col.delete(where={"doc_id": doc_id})
    del meta[doc_id]
    _save_meta(meta)
    logger.info("Deleted document %s", doc_id)
    return True


def query(question: str, top_k: int = 5) -> list[dict]:
    """Retrieve top-k relevant chunks for a question. Returns list with doc_title, chunk_text, score."""
    from embedding import embed_query

    qvec = embed_query(question)
    col = _collection()
    result = col.query(query_embeddings=[qvec], n_results=min(top_k, _chunk_count(col)))
    if not result["ids"][0]:
        return []

    out = []
    for i, cid in enumerate(result["ids"][0]):
        meta = result["metadatas"][0][i]
        distance = result["distances"][0][i]
        # cosine distance -> similarity score
        score = round(1 - distance, 4) if distance is not None else 0
        out.append(
            {
                "doc_title": meta.get("title", ""),
                "chunk_text": result["documents"][0][i],
                "score": score,
            }
        )
    return out


def _chunk_count(col) -> int:
    try:
        return col.count()
    except Exception:
        return 100
