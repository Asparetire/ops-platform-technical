"""FastAPI app exposing knowledge base endpoints."""
import logging
import os
from typing import Optional

from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel

import config
from document_store import add_document, delete_document, list_documents, query
from parser import parse as parse_doc
from parser import chunk as chunk_doc

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
logger = logging.getLogger("main")

app = FastAPI(title="AI Knowledge Service", version="0.1.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


class AskRequest(BaseModel):
    question: str
    context: Optional[str] = None
    top_k: int = 5


@app.get("/health")
def health():
    return {"status": "ok", "llm_provider": config.LLM_PROVIDER, "llm_configured": config.llm_configured()}


@app.post("/api/knowledge/documents")
async def upload_document(file: UploadFile = File(...)):
    if not file.filename:
        raise HTTPException(status_code=400, detail="文件名为空")
    ext = os.path.splitext(file.filename)[1].lstrip(".").lower()
    if ext not in ("pdf", "md", "markdown", "txt"):
        raise HTTPException(status_code=400, detail=f"不支持的文件类型: {ext}")
    file_bytes = await file.read()
    try:
        text = parse_doc(file_bytes, file.filename, ext)
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))
    chunks = chunk_doc(text)
    if not chunks:
        raise HTTPException(status_code=400, detail="文档解析后无可用文本")
    title = os.path.splitext(file.filename)[0]
    doc_meta = add_document(title=title, file_name=file.filename, file_type=ext, chunks=chunks)
    return doc_meta


@app.get("/api/knowledge/documents")
def list_docs():
    return list_documents()


@app.delete("/api/knowledge/documents/{doc_id}")
def delete_doc(doc_id: str):
    if not delete_document(doc_id):
        raise HTTPException(status_code=404, detail="文档不存在")
    return {"deleted": doc_id}


@app.post("/api/knowledge/ask")
def ask(req: AskRequest):
    if not req.question.strip():
        raise HTTPException(status_code=400, detail="问题不能为空")

    citations = query(req.question, top_k=req.top_k)
    if not citations:
        return {"answer": "知识库为空,请先上传文档。", "citations": [], "provider": None}

    context_block = "\n\n".join(
        f"[{i + 1}] {c['doc_title']}\n{c['chunk_text']}" for i, c in enumerate(citations)
    )
    user_prompt = build_user_prompt(req.question, req.context, context_block)

    if not config.llm_configured():
        logger.warning("LLM not configured, returning retrieved chunks without generation")
        return {
            "answer": "LLM 未配置,以下为检索到的相关片段:\n\n" + context_block,
            "citations": citations,
            "provider": None,
        }

    try:
        provider = config.get_provider()
        answer = provider.chat(SYSTEM_PROMPT, user_prompt)
    except Exception as e:
        logger.exception("LLM call failed: %s", e)
        return {
            "answer": f"LLM 调用失败: {e}\n\n以下是检索到的相关片段:\n\n{context_block}",
            "citations": citations,
            "provider": config.LLM_PROVIDER,
        }

    return {"answer": answer, "citations": citations, "provider": provider.name}


SYSTEM_PROMPT = (
    "你是一名资深运维工程师,根据知识库中的内容回答用户的问题。"
    "要求:1) 只依据提供的参考片段作答,不要编造;2) 回答简洁、可操作,给出具体处理步骤;3) "
    "在答案末尾用 [片段编号] 标注引用的来源,如 [1][3]。"
)


def build_user_prompt(question: str, context: Optional[str], context_block: str) -> str:
    parts = [f"### 参考片段\n{context_block}"]
    if context:
        parts.append(f"### 当前告警/设备上下文\n{context}")
    parts.append(f"### 问题\n{question}")
    return "\n\n".join(parts)


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8001)
