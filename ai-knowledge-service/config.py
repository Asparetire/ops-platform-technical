import os
from providers.base import LLMProvider
from providers.openai_provider import OpenAIProvider
from providers.claude_provider import ClaudeProvider

LLM_PROVIDER = os.getenv("LLM_PROVIDER", "openai").lower()
OPENAI_API_KEY = os.getenv("OPENAI_API_KEY", "")
OPENAI_BASE_URL = os.getenv("OPENAI_BASE_URL", "https://api.openai.com/v1")
OPENAI_MODEL = os.getenv("OPENAI_MODEL", "gpt-4o-mini")
CLAUDE_API_KEY = os.getenv("CLAUDE_API_KEY", "")
CLAUDE_MODEL = os.getenv("CLAUDE_MODEL", "claude-sonnet-4-6")

CHROMA_PATH = os.getenv("CHROMA_PATH", "/app/data/chroma")
DOCS_PATH = os.getenv("DOCS_PATH", "/app/docs")
EMBEDDING_MODEL = os.getenv("EMBEDDING_MODEL", "BAAI/bge-small-zh-v1.5")


def get_provider() -> LLMProvider:
    if LLM_PROVIDER == "claude":
        if not CLAUDE_API_KEY:
            raise RuntimeError("LLM_PROVIDER=claude but CLAUDE_API_KEY is not set")
        return ClaudeProvider(CLAUDE_API_KEY, CLAUDE_MODEL)
    if LLM_PROVIDER == "openai":
        if not OPENAI_API_KEY:
            raise RuntimeError("LLM_PROVIDER=openai but OPENAI_API_KEY is not set")
        return OpenAIProvider(OPENAI_API_KEY, OPENAI_BASE_URL, OPENAI_MODEL)
    raise RuntimeError(f"Unknown LLM_PROVIDER: {LLM_PROVIDER}")


def llm_configured() -> bool:
    if LLM_PROVIDER == "claude":
        return bool(CLAUDE_API_KEY)
    return bool(OPENAI_API_KEY)
