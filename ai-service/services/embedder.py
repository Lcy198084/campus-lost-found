import logging

logger = logging.getLogger(__name__)

# bge 系列模型检索时的查询指令
BGE_QUERY_INSTRUCTION = "为这个句子生成表示以用于检索相关文章："


class Embedder:
    """语义向量化，懒加载 sentence-transformers 模型。

    未安装 ml 依赖或模型下载失败时 encode 返回 None，调用方自动降级为仅关键词召回。
    """

    def __init__(self, model_name: str):
        self.model_name = model_name
        self._model = None
        self._failed = False

    def status(self) -> str:
        if self._model is not None:
            return "ready"
        if self._failed:
            return "unavailable"
        return "not_loaded"

    def _load(self) -> bool:
        if self._model is not None:
            return True
        if self._failed:
            return False
        try:
            from sentence_transformers import SentenceTransformer

            logger.info("loading embedding model %s", self.model_name)
            self._model = SentenceTransformer(self.model_name)
            return True
        except Exception as exc:
            logger.warning("embedding model unavailable, fallback to keyword only: %s", exc)
            self._failed = True
            return False

    def encode(self, texts: list[str], is_query: bool = False) -> list[list[float]] | None:
        if not texts:
            return []
        if not self._load():
            return None
        if is_query and "bge" in self.model_name.lower():
            texts = [BGE_QUERY_INSTRUCTION + t for t in texts]
        vectors = self._model.encode(texts, normalize_embeddings=True)
        return [v.tolist() for v in vectors]
