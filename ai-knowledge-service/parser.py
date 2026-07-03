"""Document parsing and chunking for the knowledge base."""
import logging
import re
from io import BytesIO

logger = logging.getLogger("parser")

CHUNK_SIZE = 500
CHUNK_OVERLAP = 80


def parse(file_bytes: bytes, file_name: str, file_type: str) -> str:
    """Parse file bytes into plain text by file type."""
    file_type = (file_type or "").lower().lstrip(".")
    if file_type in ("md", "markdown", "txt", "text"):
        return file_bytes.decode("utf-8", errors="ignore")
    if file_type == "pdf":
        try:
            from pypdf import PdfReader
        except ImportError as e:
            raise RuntimeError("pypdf not installed") from e
        reader = PdfReader(BytesIO(file_bytes))
        parts = []
        for page in reader.pages:
            parts.append(page.extract_text() or "")
        return "\n".join(parts)
    raise ValueError(f"Unsupported file type: {file_type}")


def _normalize(text: str) -> str:
    text = text.replace("\r\n", "\n").replace("\r", "\n")
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text.strip()


def _split_paragraphs(text: str) -> list[str]:
    return [p.strip() for p in re.split(r"\n{2,}", text) if p.strip()]


def chunk(text: str, chunk_size: int = CHUNK_SIZE, overlap: int = CHUNK_OVERLAP) -> list[str]:
    """Recursive paragraph-based chunker. Merges short paragraphs, splits long ones by sentences."""
    text = _normalize(text)
    if not text:
        return []

    paragraphs = _split_paragraphs(text)
    chunks: list[str] = []
    buf = ""

    def push(s: str):
        if s.strip():
            chunks.append(s.strip())

    for para in paragraphs:
        if len(para) > chunk_size:
            if buf:
                push(buf)
                buf = ""
            for piece in _split_long(para, chunk_size, overlap):
                push(piece)
            continue

        if len(buf) + len(para) + 1 > chunk_size:
            push(buf)
            buf = para
        else:
            buf = f"{buf}\n{para}" if buf else para

    if buf:
        push(buf)

    return chunks


def _split_long(text: str, size: int, overlap: int) -> list[str]:
    """Split a paragraph longer than chunk_size by sentence, then by length."""
    sentences = re.split(r"(?<=[。！？!?\.])\s+", text)
    out: list[str] = []
    buf = ""
    for s in sentences:
        if len(s) > size:
            if buf:
                out.append(buf.strip())
                buf = ""
            for i in range(0, len(s), size - overlap):
                out.append(s[i:i + size].strip())
            continue
        if len(buf) + len(s) + 1 > size:
            if buf:
                out.append(buf.strip())
            buf = s
        else:
            buf = f"{buf} {s}" if buf else s
    if buf:
        out.append(buf.strip())
    return [c for c in out if c]
