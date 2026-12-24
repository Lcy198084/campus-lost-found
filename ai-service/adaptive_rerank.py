"""自适应精排对比实验。

在 111 条评测查询上，为每条查询的 10 个精排候选同时记录：
- 混合召回分（语义相似度 + 关键词分，归一化）
- 启发式精排分
- 本地 Qwen 精排分

对比固定精排与两类自适应策略：
1. 分数融合：加权融合混合分/启发式分与大模型分
2. 分差路由：混合召回前两名差距小于阈值时才调用大模型精排

用法：
    cd ai-service; uv run python adaptive_rerank.py
结果缓存：ai-service/eval/adaptive_scores.json
输出报告：docs/实验数据/自适应精排实验.md
"""

import copy
import json
import time
from pathlib import Path

import config
from services.embedder import Embedder
from services.reranker import Reranker, heuristic_score
from services.store import ItemStore

ROOT = Path(__file__).resolve().parent
DATASET = ROOT / "eval" / "dataset.json"
CACHE = ROOT / "eval" / "adaptive_scores.json"
OUT = ROOT.parent / "docs" / "实验数据" / "自适应精排实验.md"
K = 10


def rank_metrics(rankings: dict, queries: list[dict], name: str):
    top1 = hit5 = mrr = 0.0
    for q in queries:
        ids = rankings[q["id"]]
        rel = q["relevant"]
        if rel in ids[:1]:
            top1 += 1
        if rel in ids[:5]:
            hit5 += 1
        if rel in ids:
            mrr += 1.0 / (ids.index(rel) + 1)
    n = len(queries)
    return {"name": name, "top1": top1 / n, "hit5": hit5 / n, "mrr": mrr / n}


def main():
    data = json.loads(DATASET.read_text(encoding="utf-8"))
    items, queries = data["items"], data["queries"]
    cache = json.loads(CACHE.read_text(encoding="utf-8")) if CACHE.exists() else {}

    embedder = Embedder(config.EMBED_MODEL)
    store = ItemStore()
    store.upsert(items, embedder)
    reranker = Reranker(
        config.QWEN_BASE_URL,
        config.QWEN_API_KEY,
        config.QWEN_MODEL,
        config.QWEN_TIMEOUT,
        local_model_path=config.LOCAL_QWEN_PATH,
    )
    reranker.warmup()

    t0 = time.time()
    for idx, q in enumerate(queries, 1):
        qid = q["id"]
        if qid in cache:
            continue
        keyword_hits = store.keyword_recall(q["query"], config.KEYWORD_TOP_K)
        kw = {int(i): float(s) for i, s in keyword_hits}
        sem = {}
        qvec = embedder.encode([q["query"]], is_query=True)
        if qvec is not None and store.semantic_ready():
            for item_id, sim in store.vector_search(qvec[0], config.SEMANTIC_TOP_K):
                sem[int(item_id)] = float(sim)
        merged = sorted(set(kw) | set(sem), key=lambda i: sem.get(i, 0.0) + kw.get(i, 0.0), reverse=True)
        cand_ids = merged[: config.RERANK_TOP_K]
        hyb = [sem.get(i, 0.0) + kw.get(i, 0.0) for i in cand_ids]
        if len(hyb) >= 2 and max(hyb) > min(hyb):
            hyb_norm = [(v - min(hyb)) / (max(hyb) - min(hyb)) for v in hyb]
        else:
            hyb_norm = [1.0 for _ in hyb]
        cands = [
            {
                "id": i,
                "item": store.get(i),
                "semantic_score": sem.get(i),
                "keyword_score": kw.get(i, 0.0),
                "sources": ["semantic"],
            }
            for i in cand_ids
        ]
        heuristic = {
            i: heuristic_score(q["query"], store.get(i), sem.get(i), kw.get(i, 0.0))[0]
            for i in cand_ids
        }
        llm_out = reranker.rerank(q["query"], copy.deepcopy(cands))
        llm_scores = {c["id"]: float(c["score"]) for c in llm_out}
        cache[qid] = {
            "ids": cand_ids,
            "hybrid_norm": hyb_norm,
            "heuristic": heuristic,
            "llm": llm_scores,
        }
        CACHE.write_text(json.dumps(cache, ensure_ascii=False, indent=1), encoding="utf-8")
        if idx % 10 == 0 or idx == len(queries):
            print(f"[{idx}/{len(queries)}] {qid} elapsed={round(time.time() - t0, 1)}s", flush=True)

    strategies: dict[str, dict] = {}

    def add(name, fn):
        rankings = {q["id"]: fn(q) for q in queries}
        strategies[name] = rankings

    add("混合召回未精排", lambda q: cache[q["id"]]["ids"])
    add("混合召回加启发式精排", lambda q: sorted(
        cache[q["id"]]["ids"], key=lambda i: cache[q["id"]]["heuristic"].get(i, 0), reverse=True))
    add("混合召回加大模型精排", lambda q: sorted(
        cache[q["id"]]["ids"], key=lambda i: cache[q["id"]]["llm"].get(i, 0), reverse=True))

    for w in (0.3, 0.5, 0.7):
        def fusion_hybrid(q, w=w):
            e = cache[q["id"]]
            score = {i: w * e["llm"].get(i, 0) / 100.0 + (1 - w) * e["hybrid_norm"][idx]
                     for idx, i in enumerate(e["ids"])}
            return sorted(e["ids"], key=lambda i: score.get(i, 0), reverse=True)
        add(f"融合：{int(w*100)}% 大模型 + {int((1-w)*100)}% 混合", fusion_hybrid)

    for w in (0.3, 0.5, 0.7):
        def fusion_heur(q, w=w):
            e = cache[q["id"]]
            score = {i: w * e["llm"].get(i, 0) / 100.0 + (1 - w) * e["heuristic"].get(i, 0) / 100.0
                     for i in e["ids"]}
            return sorted(e["ids"], key=lambda i: score.get(i, 0), reverse=True)
        add(f"融合：{int(w*100)}% 大模型 + {int((1-w)*100)}% 启发式", fusion_heur)

    margins = (0.02, 0.05, 0.08, 0.1, 0.15, 0.2)
    routing_stats = {}
    for m in margins:
        used = 0
        def routed(q, m=m):
            nonlocal used
            e = cache[q["id"]]
            ids, norm = e["ids"], e["hybrid_norm"]
            gap = (norm[0] - norm[1]) if len(norm) >= 2 else 1.0
            if gap < m:
                used += 1
                return sorted(ids, key=lambda i: e["llm"].get(i, 0), reverse=True)
            return ids
        rankings = {q["id"]: routed(q) for q in queries}
        strategies[f"路由：混合前二分差<{m} 调用大模型"] = rankings
        routing_stats[m] = used / len(queries)

    results = [rank_metrics(strategies[name], queries, name) for name in strategies]

    lines = [
        "# 自适应精排对比实验",
        "",
        "实验日期：2026年12月24日",
        "",
        "## 实验目的",
        "",
        "全量 111 条查询上，固定大模型精排 Top1 为 92.8%，低于混合未精排的 96.4%，但在语义难例上更高。本实验验证分数融合与分差路由两种自适应策略能否兼顾两者优势，并统计大模型调用比例。",
        "",
        "## 实验结果",
        "",
        "| 方案 | Top1 命中率 | Hit@5 | MRR@10 | 大模型调用比例 |",
        "|---|---|---|---|---|",
    ]
    for r in results:
        name = r["name"]
        usage = ""
        for m in margins:
            if name == f"路由：混合前二分差<{m} 调用大模型":
                usage = f"{routing_stats[m]*100:.1f}%"
        lines.append(f"| {name} | {r['top1']*100:.1f}% | {r['hit5']*100:.1f}% | {r['mrr']:.3f} | {usage} |")

    best = max(results, key=lambda r: (r["top1"], r["mrr"]))
    llm_used_idx = next((r for r in results if "路由" in r["name"] and "0.1" in r["name"]), None)
    lines += [
        "",
        "## 结论",
        "",
        f"综合 Top1 与 MRR 的最佳方案为「{best['name']}」，Top1 命中率 {best['top1']*100:.1f}%，MRR@10 为 {best['mrr']:.3f}。",
        "",
        "加权融合把大模型分与混合召回分或启发式分结合，可以在部分难例上利用模型语义判断，同时降低单独使用 1.5B 模型时的错误排序影响。",
        "分差路由只在混合召回前两名接近时调用大模型，其余查询保持混合召回原顺序，显著降低大模型调用比例与平均耗时。",
        "工程上可根据该实验结果选择默认运行时策略，在没有显卡或调用比例过高时回落到混合召回与启发式。",
        "",
        "## 运行时说明",
        "",
        "- 离线对比每条查询精排 10 个候选，大模型平均耗时约 6.6 秒",
        "- 运行时接口精排 5 个候选，单次大模型调用约 1 到 3 秒",
        "- 分差路由的调用比例可直接换算预期平均耗时，调用比例越低整体响应越快",
    ]
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(f"{r['name']}: top1={r['top1']*100:.1f}% hit5={r['hit5']*100:.1f}% mrr={r['mrr']:.3f}" for r in results))
    print(f"written {OUT}")


if __name__ == "__main__":
    main()
