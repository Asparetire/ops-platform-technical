from abc import ABC, abstractmethod


class LLMProvider(ABC):
    """LLM chat provider abstraction. Embedding is handled separately by the local model."""

    @abstractmethod
    def chat(self, system_prompt: str, user_prompt: str) -> str:
        """Generate a chat completion. Returns the assistant's text reply."""
        ...

    @property
    @abstractmethod
    def name(self) -> str:
        ...
