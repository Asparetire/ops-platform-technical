import logging
from functools import lru_cache

import config

logger = logging.getLogger("embedding")


@lru_cache(maxsize=1)
def _model():
    from sentence_transformers import SentenceTransformer

    logger.info("Loading embedding model %s", config.EMBEDDING_MODEL)
    return SentenceTransformer(config.EMBEDDING_MODEL)


def embed(texts):
    """Encode a list of texts into dense vectors. Returns list of float lists."""
    if isinstance(texts, str):
        texts = [texts]
    model = _model()
    # bge models should use normalized embeddings for cosine similarity
    return model.encode(texts, normalize_embeddings=True, convert_to_numpy=True).tolist()


def embed_query(text: str):
    """Encode a single query string."""
    return embed([text])[0]
