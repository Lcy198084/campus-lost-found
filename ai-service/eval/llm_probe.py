"""单条查询试跑本地 Qwen 精排：验证权重可加载、JSON 可解析并测量单次耗时。"""

import copy
import json
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

import config  # noqa: E402
from services.embedder import Embedder  # noqa: E402
from services.reranker import Reranker  # noqa: E402
from services.store import ItemStore  # noqa: E402


def main():
    data = json.loads((ROOT / "eval" / "dataset.json").read_text(encoding="utf-8"))
    items, queries = data["items"], data["queries"]
    embedder = Embedder(config.EMBED_MODEL)
    store = ItemStore()
    store.upsert(items, embedder)
    reranker = Reranker(config.QWEN_BASE_URL, config.QWEN_API_KEY, config.QWEN_MODEL, config.QWEN_TIMEOUT,
                        local_model_path=config.LOCAL_QWEN_PATH)
    print("status:", reranker.status(), "local_path:", config.LOCAL_QWEN_PATH)

    q = next(x for x in queries if x["id"] == "q51")
    kw = {int(i): float(s) for i, s in store.keyword_recall(q["query"], config.KEYWORD_TOP_K)}
    sem = {}
    qvec = embedder.encode([q["query"]], is_query=True)
    if qvec is not None and store.semantic_ready():
        for item_id, sim in store.vector_search(qvec[0], config.SEMANTIC_TOP_K):
            sem[int(item_id)] = float(sim)
    merged = sorted(set(kw) | set(sem), key=lambda i: sem.get(i, 0.0) + kw.get(i, 0.0), reverse=True)
    candidates = []
    for item_id in merged[: config.RERANK_TOP_K]:
        candidates.append({"id": item_id, "item": store.get(item_id), "semantic_score": sem.get(item_id),
                           "keyword_score": kw.get(item_id, 0.0), "sources": []})
    print("query:", q["query"], "relevant:", q["relevant"], "candidates:", [c["id"] for c in candidates])
    t0 = time.perf_counter()
    out = reranker.rerank(q["query"], copy.deepcopy(candidates))
    elapsed = time.perf_counter() - t0
    out.sort(key=lambda c: c["score"], reverse=True)
    print(f"elapsed={elapsed:.1f}s backend={reranker.last_backend}")
    for c in out[:5]:
        print(" ", c["id"], c["score"], str(c.get("reason"))[:40])


if __name__ == "__main__":
    main()
