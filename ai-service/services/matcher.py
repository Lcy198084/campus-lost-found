from config import KEYWORD_TOP_K, RERANK_TOP_K, SEMANTIC_TOP_K

from .store import ItemStore


def match(
    query: str,
    store: ItemStore,
    embedder,
    reranker,
    filters: dict | None = None,
    top_k: int = 10,
    target: str = "item",
    rerank_top_k: int | None = None,
) -> dict:
    """两阶段语义匹配：多路召回 + 大模型精排。

    filters 支持 category_name、color、location 等字段的精确过滤。
    target 为 item 时匹配失物，为 seek 时匹配寻物启事，用于选择精排提示词。
    rerank_top_k 为进入精排的候选数量，未指定时使用配置的 RERANK_TOP_K。
    """
    query = (query or "").strip()
    if not query:
        return {"candidates": [], "recall": {"semantic": 0, "keyword": 0, "merged": 0}}

    # 1. 多路召回，记录每条候选的来源与各路分数
    recall: dict[int, dict] = {}

    keyword_hits = store.keyword_recall(query, KEYWORD_TOP_K)
    for item_id, score in keyword_hits:
        recall.setdefault(item_id, {"sources": set()})
        recall[item_id]["keyword_score"] = score
        recall[item_id]["sources"].add("keyword")

    semantic_count = 0
    query_vec = embedder.encode([query], is_query=True)
    if query_vec is not None and store.semantic_ready():
        for item_id, sim in store.vector_search(query_vec[0], SEMANTIC_TOP_K):
            recall.setdefault(item_id, {"sources": set()})
            recall[item_id]["semantic_score"] = sim
            recall[item_id]["sources"].add("semantic")
            semantic_count += 1

    def keep(item: dict) -> bool:
        for key, value in (filters or {}).items():
            if value in (None, ""):
                continue
            if key == "category_id":
                if str(item.get("category_id")) != str(value):
                    return False
            elif key == "category_name":
                if item.get("category_name") != value:
                    return False
            elif key in ("color", "brand", "location"):
                if value not in (item.get(key) or ""):
                    return False
            elif key == "status":
                if str(item.get("status") or "") != str(value):
                    return False
            elif key == "statuses":
                allowed = value if isinstance(value, (list, tuple, set)) else [value]
                if str(item.get("status") or "") not in {str(v) for v in allowed}:
                    return False
        return True

    candidates = []
    for item_id, meta in recall.items():
        item = store.get(item_id)
        if item is None or not keep(item):
            continue
        candidates.append(
            {
                "id": item_id,
                "item": item,
                "semantic_score": meta.get("semantic_score"),
                "keyword_score": meta.get("keyword_score", 0.0),
                "sources": sorted(meta["sources"]),
            }
        )

    # 2. 合并去重后取前 RERANK_TOP_K 进入精排
    candidates.sort(
        key=lambda c: (c["semantic_score"] or 0.0) + c["keyword_score"], reverse=True
    )
    candidates = candidates[: (rerank_top_k or RERANK_TOP_K)]

    # 3. 大模型精排
    reranked = reranker.rerank(query, candidates, target=target)
    reranked.sort(key=lambda c: c["score"], reverse=True)

    result = []
    for c in reranked[:top_k]:
        item = c["item"]
        result.append(
            {
                "item_id": c["id"],
                "title": item.get("title"),
                "category_name": item.get("category_name"),
                "color": item.get("color"),
                "location": item.get("location"),
                "description": item.get("description"),
                "score": c["score"],
                "reason": c["reason"],
                "semantic_score": round(c["semantic_score"], 4) if c["semantic_score"] is not None else None,
                "keyword_score": round(c["keyword_score"], 4),
                "source": "hybrid" if len(c["sources"]) > 1 else c["sources"][0],
            }
        )

    return {
        "candidates": result,
        "recall": {
            "semantic": semantic_count,
            "keyword": len(keyword_hits),
            "merged": len(recall),
            "reranked": len(reranked),
        },
    }
