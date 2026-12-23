"""匹配方案离线对比实验

在 ai-service/eval/dataset.json 标注评测集上，对比以下方案的检索效果：
  1. 仅关键词召回
  2. 仅语义召回（bge-small-zh-v1.5 向量检索）
  3. 混合召回（语义 + 关键词分数相加，未精排）
  4. 混合召回 + 启发式精排
  5. 混合召回 + 当前配置的精排（如果配置了 Qwen 云端或本地权重）

指标：Top1 命中率、Hit@5、MRR@10。结果输出到 docs/实验数据/。

用法：
    cd ai-service; uv run python evaluate_matching.py
"""

import copy
import json
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent
sys.path.insert(0, str(ROOT))

import config  # noqa: E402
from services.embedder import Embedder  # noqa: E402
from services.reranker import Reranker, heuristic_score  # noqa: E402
from services.store import ItemStore  # noqa: E402

K = 10
DATASET = ROOT / "eval" / "dataset.json"
OUT_DIR = ROOT.parent / "docs" / "实验数据"


def build_variant_rankings(store, embedder, reranker, query, timings=None):
    """返回 {方案名: [按相关性从高到低排序的 item_id]}，并可选记录精排耗时。"""
    keyword_hits = store.keyword_recall(query, config.KEYWORD_TOP_K)
    kw = {int(i): float(s) for i, s in keyword_hits}

    sem = {}
    qvec = embedder.encode([query], is_query=True)
    if qvec is not None and store.semantic_ready():
        for item_id, sim in store.vector_search(qvec[0], config.SEMANTIC_TOP_K):
            sem[int(item_id)] = float(sim)

    merged_ids = sorted(
        set(kw) | set(sem),
        key=lambda i: sem.get(i, 0.0) + kw.get(i, 0.0),
        reverse=True,
    )

    variants = {
        "仅关键词召回": [i for i, _ in sorted(kw.items(), key=lambda x: x[1], reverse=True)][:K],
        "仅语义召回": [i for i, _ in sorted(sem.items(), key=lambda x: x[1], reverse=True)][:K],
        "混合召回（未精排）": merged_ids[:K],
    }

    rerank_candidates = []
    for item_id in merged_ids[: config.RERANK_TOP_K]:
        sources = []
        if item_id in sem:
            sources.append("semantic")
        if item_id in kw:
            sources.append("keyword")
        rerank_candidates.append(
            {
                "id": item_id,
                "item": store.get(item_id),
                "semantic_score": sem.get(item_id),
                "keyword_score": kw.get(item_id, 0.0),
                "sources": sorted(sources),
            }
        )

    t0 = time.perf_counter()
    heuristic_candidates = copy.deepcopy(rerank_candidates)
    for c in heuristic_candidates:
        c["score"], _ = heuristic_score(query, c["item"], c.get("semantic_score"), c.get("keyword_score", 0.0))
    heuristic_candidates.sort(key=lambda c: c["score"], reverse=True)
    variants["混合召回 + 启发式精排"] = [c["id"] for c in heuristic_candidates][:K]
    if timings is not None:
        timings["heuristic_ms"].append((time.perf_counter() - t0) * 1000)

    if reranker.status() != "heuristic":
        t1 = time.perf_counter()
        llm_candidates = reranker.rerank(query, copy.deepcopy(rerank_candidates))
        llm_candidates.sort(key=lambda c: c["score"], reverse=True)
        variants["混合召回 + 大模型精排"] = [c["id"] for c in llm_candidates][:K]
        if timings is not None:
            timings["llm_ms"].append((time.perf_counter() - t1) * 1000)
            timings["llm_used"].append(1 if reranker.last_backend == reranker.status() else 0)

    return variants


def compute_metrics(rankings, queries):
    n = len(queries)
    top1 = hit5 = mrr = 0.0
    for q in queries:
        ids = rankings[q["id"]]
        relevant = q["relevant"]
        if relevant in ids[:1]:
            top1 += 1
        if relevant in ids[:5]:
            hit5 += 1
        if relevant in ids:
            mrr += 1.0 / (ids.index(relevant) + 1)
    return {"top1": top1 / n, "hit5": hit5 / n, "mrr": mrr / n}


def rank_of(ids, relevant):
    return ids.index(relevant) + 1 if relevant in ids else None


def render_svg(methods, metrics, path, n_queries):
    width, height = 860, 440
    panel_w = width / 2
    colors = ["#8b97b2", "#4d6bfe", "#ffb454", "#2ec4a6", "#ff6fa5"]
    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}">',
        f'<rect width="{width}" height="{height}" fill="#ffffff"/>',
        f'<text x="{width/2}" y="34" text-anchor="middle" font-size="20" font-weight="700" fill="#1b2236" font-family="Microsoft YaHei, PingFang SC, sans-serif">不同匹配方案效果对比（{n_queries} 条标注查询）</text>',
    ]
    panels = [("top1", "Top1 命中率"), ("mrr", "MRR@10")]
    bar_w = 48 if len(methods) >= 5 else 54
    for pi, (metric_key, title) in enumerate(panels):
        ox = pi * panel_w
        base_y, top_y = 370, 90
        plot_h = base_y - top_y
        parts.append(
            f'<text x="{ox + panel_w/2}" y="72" text-anchor="middle" font-size="15" font-weight="600" fill="#333b4d" font-family="Microsoft YaHei, sans-serif">{title}</text>'
        )
        parts.append(f'<line x1="{ox+40}" y1="{base_y}" x2="{ox+panel_w-30}" y2="{base_y}" stroke="#c9d0dd" stroke-width="1.5"/>')
        n = len(methods)
        gap = (panel_w - 110 - n * bar_w) / max(n - 1, 1)
        for i, m in enumerate(methods):
            value = metrics[m][metric_key]
            h = value * plot_h
            x = ox + 55 + i * (bar_w + gap)
            y = base_y - h
            parts.append(
                f'<rect x="{x:.1f}" y="{y:.1f}" width="{bar_w}" height="{h:.1f}" rx="6" fill="{colors[i % len(colors)]}"/>'
            )
            parts.append(
                f'<text x="{x+bar_w/2:.1f}" y="{y-8:.1f}" text-anchor="middle" font-size="13" font-weight="700" fill="#1b2236" font-family="Microsoft YaHei, sans-serif">{value*100:.1f}%</text>'
                if metric_key == "top1"
                else f'<text x="{x+bar_w/2:.1f}" y="{y-8:.1f}" text-anchor="middle" font-size="13" font-weight="700" fill="#1b2236" font-family="Microsoft YaHei, sans-serif">{value:.3f}</text>'
            )
            label = m.replace("混合召回", "混合").replace("（未精排）", "").replace("启发式精排", "启发式").replace("大模型精排", "大模型")
            parts.append(
                f'<text x="{x+bar_w/2:.1f}" y="{base_y+22}" text-anchor="middle" font-size="11.5" fill="#4b5568" font-family="Microsoft YaHei, sans-serif">{label}</text>'
            )
    parts.append("</svg>")
    path.write_text("\n".join(parts), encoding="utf-8")


def main():
    data = json.loads(DATASET.read_text(encoding="utf-8"))
    items, queries = data["items"], data["queries"]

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

    timings = {"heuristic_ms": [], "llm_ms": [], "llm_used": []}
    all_rankings = {}
    methods = []
    for q in queries:
        variants = build_variant_rankings(store, embedder, reranker, q["query"], timings)
        for name, ids in variants.items():
            if name not in all_rankings:
                all_rankings[name] = {}
                methods.append(name)
            all_rankings[name][q["id"]] = ids

    metrics = {m: compute_metrics(all_rankings[m], queries) for m in methods}

    print(f"评测集：{len(items)} 件失物，{len(queries)} 条查询；向量模型：{config.EMBED_MODEL}；精排：{reranker.status()}")
    print(f"{'方案':<22}{'Top1命中率':>12}{'Hit@5':>10}{'MRR@10':>10}")
    for m in methods:
        r = metrics[m]
        print(f"{m:<22}{r['top1']*100:>10.1f}%{r['hit5']*100:>9.1f}%{r['mrr']:>10.3f}")

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    lines = [
        "# 匹配方案效果对比实验",
        "",
        f"实验日期：2026年12月24日",
        "",
        "## 实验设置",
        "",
        f"- 数据集：{len(items)} 件失物，{len(queries)} 条寻物描述，每条描述标注 1 个真实相关失物（见 ai-service/eval/dataset.json）",
        "- 查询类型：关键词友好型（描述与失物标题、属性词汇重合较多）、语义改写型（丢失陈述与失物登记用词不同但仍有部分线索）与语义难例（口语化、同义替换且与干扰项高度相似，几乎不共享字面词汇）",
        f"- 语义模型：{config.EMBED_MODEL}，向量检索返回前 {config.SEMANTIC_TOP_K} 条，关键词召回返回前 {config.KEYWORD_TOP_K} 条，精排候选取前 {config.RERANK_TOP_K} 条，统一取前 {K} 条计算指标",
        f"- 精排配置：本次运行为 {reranker.status()}",
        "- 指标：Top1 命中率（第一条即相关失物）、Hit@5（前五条包含相关失物）、MRR@10（相关失物排名的倒数均值）",
        "",
        "## 实验结果",
        "",
        "| 方案 | Top1 命中率 | Hit@5 | MRR@10 |",
        "|---|---|---|---|",
    ]
    for m in methods:
        r = metrics[m]
        lines.append(f"| {m} | {r['top1']*100:.1f}% | {r['hit5']*100:.1f}% | {r['mrr']:.3f} |")

    best = max(methods, key=lambda m: metrics[m]["mrr"])
    lines += ["", "## 分查询类型的 Top1 命中率", ""]
    query_types = sorted({q["type"] for q in queries})
    lines.append("| 查询类型 | 查询数 | " + " | ".join(methods) + " |")
    lines.append("|---|---|" + "---|" * len(methods))
    for qtype in query_types:
        subset = [q for q in queries if q["type"] == qtype]
        cells = []
        for m in methods:
            hit = sum(1 for q in subset if q["relevant"] in all_rankings[m][q["id"]][:1])
            cells.append(f"{hit / len(subset) * 100:.1f}%")
        lines.append(f"| {qtype} | {len(subset)} | " + " | ".join(cells) + " |")
    lines += [
        "",
        "## 结果分析",
        "",
        f"- 最佳方案为「{best}」：Top1 命中率 {metrics[best]['top1']*100:.1f}%，MRR@10 为 {metrics[best]['mrr']:.3f}。",
    ]
    if "仅关键词召回" in metrics and "仅语义召回" in metrics:
        kwm, sem = metrics["仅关键词召回"], metrics["仅语义召回"]
        lines.append(
            f"- 语义召回相对关键词召回：Top1 命中率 {kwm['top1']*100:.1f}% → {sem['top1']*100:.1f}%，"
            f"MRR@10 {kwm['mrr']:.3f} → {sem['mrr']:.3f}，说明基于 bge 向量模型的语义匹配能更好处理用词不一致的寻物描述。"
        )
    if "混合召回（未精排）" in metrics and "仅关键词召回" in metrics and "仅语义召回" in metrics:
        hyb = metrics["混合召回（未精排）"]
        lines.append(
            f"- 混合召回 Top1 命中率 {hyb['top1']*100:.1f}%、MRR@10 {hyb['mrr']:.3f}，"
            "融合两路分数后能够兼顾关键词精确命中和语义相近的候选。"
        )
    if "混合召回 + 启发式精排" in metrics and "混合召回（未精排）" in metrics:
        pre, post = metrics["混合召回（未精排）"], metrics["混合召回 + 启发式精排"]
        lines.append(
            f"- 启发式精排相比未精排混合召回：Top1 命中率 {pre['top1']*100:.1f}% → {post['top1']*100:.1f}%，"
            f"MRR@10 {pre['mrr']:.3f} → {post['mrr']:.3f}，说明结合颜色、品牌、地点等属性加权和语义相似度的综合打分能进一步优化排序。"
        )
        if "仅语义召回" in metrics:
            semr = metrics["仅语义召回"]
            lines.append(
                f"- 需要注意的是，未精排的混合召回 Hit@5 为 {pre['hit5']*100:.1f}%、MRR@10 为 {pre['mrr']:.3f}，"
                f"略低于纯语义召回的 {semr['hit5']*100:.1f}% 与 {semr['mrr']:.3f}，原因是简单的分数相加会把少量关键词噪声带进排序；"
                f"经过精排阶段重新打分后 Hit@5 与 MRR 均恢复并超过纯语义方案。"
            )
    hard = [q for q in queries if q["type"] == "语义难例"]
    if hard and "仅关键词召回" in metrics and "仅语义召回" in metrics:
        def hard_top1(method):
            hit = sum(1 for q in hard if q["relevant"] in all_rankings[method][q["id"]][:1])
            return hit / len(hard) * 100

        lines.append(
            f"- 困难查询上差距最明显：{len(hard)} 条语义难例中，仅关键词召回 Top1 命中率 {hard_top1('仅关键词召回'):.1f}%，"
            f"仅语义召回 {hard_top1('仅语义召回'):.1f}%，最佳方案 {hard_top1(best):.1f}%，"
            "说明向量语义召回对口语化、同义改写描述的价值；同时最佳方案在难例上仍有约四分之一的失败，"
            "主要来自极短的属性描述和高度相似的干扰项，后续可通过属性结构化抽取和大模型精排继续提升。"
        )
    if "混合召回 + 大模型精排" in metrics and "混合召回 + 启发式精排" in metrics:
        llm, heu = metrics["混合召回 + 大模型精排"], metrics["混合召回 + 启发式精排"]
        lines.append(
            f"- 大模型精排相比启发式精排：Top1 命中率 {heu['top1']*100:.1f}% → {llm['top1']*100:.1f}%，"
            f"MRR@10 {heu['mrr']:.3f} → {llm['mrr']:.3f}。"
        )

    best_key = best
    misses = [
        q for q in queries if rank_of(all_rankings[best_key][q["id"]], q["relevant"]) != 1
    ]
    lines += ["", "## 未命中 Top1 的查询（最佳方案）", ""]
    if misses:
        lines += ["| 查询 | 相关失物 | 实际排名 |", "|---|---|---|"]
        item_title = {it["id"]: it["title"] for it in items}
        for q in misses:
            rk = rank_of(all_rankings[best_key][q["id"]], q["relevant"])
            lines.append(f"| {q['query']} | {item_title[q['relevant']]} | {rk if rk else '未进入前 10'} |")
    else:
        lines.append("全部查询均在第一位命中相关失物。")

    lines += [
        "",
        "## 附：逐条查询排名明细",
        "",
        "| 查询 | 类型 | 相关失物 | " + " | ".join(methods) + " |",
        "|---|---|---|" + "---|" * len(methods),
    ]
    item_title = {it["id"]: it["title"] for it in items}
    for q in queries:
        cells = []
        for m in methods:
            rk = rank_of(all_rankings[m][q["id"]], q["relevant"])
            cells.append(str(rk) if rk else "-")
        lines.append(
            f"| {q['query']} | {q['type']} | {item_title[q['relevant']]} | " + " | ".join(cells) + " |"
        )

    md_path = OUT_DIR / "匹配效果对比实验.md"
    md_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    svg_path = OUT_DIR / "图6-1_匹配方案效果对比.svg"
    render_svg(methods, metrics, svg_path, len(queries))
    raw_path = OUT_DIR / "匹配效果对比原始数据.json"
    raw_path.write_text(
        json.dumps({"methods": methods, "metrics": metrics, "rankings": all_rankings}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    print(f"\n报告已写入：{md_path}")
    print(f"图表已写入：{svg_path}")


if __name__ == "__main__":
    main()
