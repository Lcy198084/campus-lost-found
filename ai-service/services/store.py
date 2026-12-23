import re

from config import KEYWORD_TOP_K

# 关键词召回时用于属性加分的字段
ATTR_FIELDS = ("color", "brand", "location")

# 无意义的高频字，构造二元组时忽略
STOP_CHARS = set("的了是在我你他她它们这那一个有和与及或")


def item_text(item: dict) -> str:
    """把失物结构化字段拼成一段用于向量化和关键词匹配的文本。"""
    parts = [
        item.get("title", ""),
        item.get("category_name", ""),
        item.get("color", ""),
        item.get("brand", ""),
        item.get("location", ""),
        item.get("description", ""),
    ]
    return " ".join(p for p in parts if p)


def _bigrams(text: str) -> set[str]:
    chars = [c for c in re.sub(r"\s+", "", text.lower()) if c not in STOP_CHARS and c.isalnum()]
    if len(chars) < 2:
        return set(chars)
    return {chars[i] + chars[i + 1] for i in range(len(chars) - 1)}


class ItemStore:
    """失物数据的内存存储与向量索引。

    Java 业务后端通过 POST /api/index/items 推送失物数据，这里维护向量索引。
    有 faiss 时用 FAISS IndexFlatIP 检索，没有时退化为 numpy 内积。
    """

    def __init__(self):
        self._items: dict[int, dict] = {}
        self._vectors: dict[int, list[float]] = {}
        self._faiss_index = None
        self._faiss_ids: list[int] = []

    def __len__(self) -> int:
        return len(self._items)

    def get(self, item_id: int) -> dict | None:
        return self._items.get(item_id)

    def all_items(self) -> list[dict]:
        return list(self._items.values())

    def upsert(self, items: list[dict], embedder=None) -> int:
        for item in items:
            item_id = int(item["id"])
            self._items[item_id] = item
        if embedder is not None:
            new_items = [it for it in items if int(it["id"]) in self._items]
            vectors = embedder.encode([item_text(it) for it in new_items])
            if vectors is not None:
                for it, vec in zip(new_items, vectors):
                    self._vectors[int(it["id"])] = vec
                self._rebuild_index()
        return len(items)

    def remove(self, item_id: int) -> bool:
        if item_id not in self._items:
            return False
        del self._items[item_id]
        self._vectors.pop(item_id, None)
        self._rebuild_index()
        return True

    def semantic_ready(self) -> bool:
        return bool(self._vectors)

    def _rebuild_index(self):
        ids = [i for i in self._vectors if i in self._items]
        if not ids:
            self._faiss_index = None
            self._faiss_ids = []
            return
        try:
            import faiss
            import numpy as np

            matrix = np.array([self._vectors[i] for i in ids], dtype="float32")
            index = faiss.IndexFlatIP(matrix.shape[1])
            index.add(matrix)
            self._faiss_index = index
            self._faiss_ids = ids
        except Exception:
            # 没有 faiss 时保留 _vectors，检索走 numpy 分支
            self._faiss_index = None
            self._faiss_ids = ids

    def vector_search(self, query_vec: list[float], top_k: int) -> list[tuple[int, float]]:
        """返回 (item_id, 相似度) 列表，相似度是归一化向量的内积即余弦相似度。"""
        if not self._vectors:
            return []
        if self._faiss_index is not None:
            import numpy as np

            q = np.array([query_vec], dtype="float32")
            scores, idx = self._faiss_index.search(q, min(top_k, len(self._faiss_ids)))
            return [
                (self._faiss_ids[i], float(s))
                for s, i in zip(scores[0], idx[0])
                if i >= 0
            ]
        import numpy as np

        ids = [i for i in self._vectors if i in self._items]
        matrix = np.array([self._vectors[i] for i in ids], dtype="float32")
        sims = matrix @ np.array(query_vec, dtype="float32")
        order = sims.argsort()[::-1][:top_k]
        return [(ids[i], float(sims[i])) for i in order]

    def keyword_recall(self, query: str, top_k: int = KEYWORD_TOP_K) -> list[tuple[int, float]]:
        """关键词与属性精确召回，返回 (item_id, 分数 0-1)。"""
        if not query.strip() or not self._items:
            return []
        q = query.lower()
        q_grams = _bigrams(q)
        results = []
        for item_id, item in self._items.items():
            text = item_text(item).lower()
            grams = _bigrams(text)
            overlap = len(q_grams & grams) / max(len(q_grams), 1)
            attr_bonus = 0.0
            for field in ATTR_FIELDS:
                value = (item.get(field) or "").lower()
                if value and value in q:
                    attr_bonus += 0.15
            title = (item.get("title") or "").lower()
            if title and title in q:
                attr_bonus += 0.2
            score = min(1.0, overlap + attr_bonus)
            # 只有标题或属性命中、二元组完全不重合时也算弱命中
            if score > 0.05:
                results.append((item_id, score))
        results.sort(key=lambda x: x[1], reverse=True)
        return results[:top_k]
