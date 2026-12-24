"""匹配方案离线对比实验

在 ai-service/eval/dataset.json 标注评测集上，对比以下方案：
  1. 仅关键词召回
  2. 仅语义召回（bge-small-zh-v1.5 向量检索）
  3. 混合召回（语义 + 关键词分数相加，未精排）
  4. 混合召回 + 启发式精排
  5. 混合召回 + 大模型精排（配置了 Qwen 云端/本地权重时）

说明：评测集在前期 76 件失物、63 条查询的基础上，补充了小窝频道真实语料中的
103 件招领记录，并反向构造了 48 条查询（关键词友好、语义改写、语义难例各若干），
共 179 件失物、111 条查询。本地 CPU 运行 Qwen2.5-1.5B-Instruct 精排速度较慢
（每条查询约数十秒），大模型精排选取 34 条代表性子集评测：q01 至 q11、全部原有
语义难例 q51 至 q63，以及新增真实语料难例 q97 至 q106。其余方案在全量查询上评测，
同时脚本会额外输出同子集下所有方案的对比表。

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
CACHE_FILE = ROOT / "eval" / "llm_rerank_cache.json"
OUT_DIR = ROOT.parent / "docs" / "实验数据"
LLM_VARIANT = "混合召回 + 大模型精排"
LLM_SUBSET_IDS = (
    [f"q{i:02d}" for i in range(1, 12)]
    + [f"q{i:02d}" for i in range(51, 64)]
    + [f"q{i:02d}" for i in range(97, 107)]
)


def load_llm_cache():
    if not CACHE_FILE.exists():
        return {}
    try:
        raw = json.loads(CACHE_FILE.read_text(encoding="utf-8"))
    except Exception:
        return {}
    cache = {}
    for qid, val in raw.items():
        if isinstance(val, list):
            cache[qid] = {"ranking": val, "ms": None, "used": 1}
        elif isinstance(val, dict) and "ranking" in val:
            cache[qid] = val
    return cache


def save_llm_cache(cache):
    CACHE_FILE.write_text(json.dumps(cache, ensure_ascii=False, indent=1), encoding="utf-8")


def build_variant_rankings(store, embedder, reranker, query, qid, timings, llm_cache, use_llm):
    """返回 {方案名: [按相关性从高到低排序的 item_id]}，并记录精排耗时。"""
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
    timings["heuristic_ms"].append((time.perf_counter() - t0) * 1000)

    if use_llm:
        entry = llm_cache.get(qid)
        if entry is not None:
            cached_ids = list(entry.get("ranking") or [])
            missing = [c["id"] for c in rerank_candidates if c["id"] not in cached_ids]
            full_ids = (cached_ids + missing)[:K]
            variants[LLM_VARIANT] = full_ids
            if len(full_ids) != len(cached_ids):
                entry["ranking"] = full_ids
                llm_cache[qid] = entry
                save_llm_cache(llm_cache)
            ms = entry.get("ms")
            timings["llm_ms"].append(float(ms) if ms else 0.0)
            timings["llm_used"].append(int(entry.get("used", 1)))
            timings["llm_cached"].append(1)
        else:
            t1 = time.perf_counter()
            llm_candidates = reranker.rerank(query, copy.deepcopy(rerank_candidates))
            llm_candidates.sort(key=lambda c: c["score"], reverse=True)
            ids = [c["id"] for c in llm_candidates][:K]
            variants[LLM_VARIANT] = ids
            elapsed_ms = (time.perf_counter() - t1) * 1000
            used_val = 1 if reranker.last_backend == reranker.status() else 0
            llm_cache[qid] = {"ranking": ids, "ms": round(elapsed_ms, 1), "used": used_val}
            save_llm_cache(llm_cache)
            timings["llm_ms"].append(elapsed_ms)
            timings["llm_used"].append(used_val)
            timings["llm_cached"].append(0)

    return variants


def compute_metrics(all_rankings, method, queries):
    subset = [q for q in queries if q["id"] in all_rankings[method]]
    n = len(subset)
    top1 = hit5 = mrr = 0.0
    for q in subset:
        ids = all_rankings[method][q["id"]]
        relevant = q["relevant"]
        if relevant in ids[:1]:
            top1 += 1
        if relevant in ids[:5]:
            hit5 += 1
        if relevant in ids:
            mrr += 1.0 / (ids.index(relevant) + 1)
    return {"n": n, "top1": top1 / n, "hit5": hit5 / n, "mrr": mrr / n}


def rank_of(ids, relevant):
    return ids.index(relevant) + 1 if relevant in ids else None


def render_svg(methods, metrics, path, title):
    width, height = 860, 440
    panel_w = width / 2
    colors = ["#8b97b2", "#4d6bfe", "#ffb454", "#2ec4a6", "#ff6fa5"]
    parts = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}">',
        f'<rect width="{width}" height="{height}" fill="#ffffff"/>',
        f'<text x="{width/2}" y="34" text-anchor="middle" font-size="20" font-weight="700" fill="#1b2236" font-family="Microsoft YaHei, PingFang SC, sans-serif">{title}</text>',
    ]
    panels = [("top1", "Top1 命中率"), ("mrr", "MRR@10")]
    bar_w = 48 if len(methods) >= 5 else 54
    for pi, (metric_key, ptitle) in enumerate(panels):
        ox = pi * panel_w
        base_y, top_y = 370, 90
        plot_h = base_y - top_y
        parts.append(
            f'<text x="{ox + panel_w/2}" y="72" text-anchor="middle" font-size="15" font-weight="600" fill="#333b4d" font-family="Microsoft YaHei, sans-serif">{ptitle}</text>'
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
            label_value = f"{value*100:.1f}%" if metric_key == "top1" else f"{value:.3f}"
            parts.append(
                f'<text x="{x+bar_w/2:.1f}" y="{y-8:.1f}" text-anchor="middle" font-size="13" font-weight="700" fill="#1b2236" font-family="Microsoft YaHei, sans-serif">{label_value}</text>'
            )
            label = (
                m.replace("混合召回", "混合")
                .replace("（未精排）", "")
                .replace("启发式精排", "启发式")
                .replace("大模型精排", "大模型")
            )
            parts.append(
                f'<text x="{x+bar_w/2:.1f}" y="{base_y+22}" text-anchor="middle" font-size="12" fill="#4b5568" font-family="Microsoft YaHei, sans-serif">{label}</text>'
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
    llm_available = reranker.status() != "heuristic"

    timings = {"heuristic_ms": [], "llm_ms": [], "llm_used": [], "llm_cached": []}
    llm_cache = load_llm_cache()
    all_rankings = {}
    methods = []
    total_q = len(queries)
    subset_ids = [q["id"] for q in queries] if "--full" in sys.argv else list(LLM_SUBSET_IDS)
    llm_total = len(subset_ids)
    llm_done = 0
    for qi, q in enumerate(queries, 1):
        use_llm = llm_available and q["id"] in subset_ids
        variants = build_variant_rankings(store, embedder, reranker, q["query"], q["id"], timings, llm_cache, use_llm)
        for name, ids in variants.items():
            if name not in all_rankings:
                all_rankings[name] = {}
                methods.append(name)
            all_rankings[name][q["id"]] = ids
        if use_llm:
            llm_done += 1
            last_ms = timings["llm_ms"][-1] if timings["llm_ms"] else 0.0
            used = timings["llm_used"][-1] if timings["llm_used"] else 0
            cached = "（缓存）" if timings["llm_cached"] and timings["llm_cached"][-1] else ""
            print(f"[LLM {llm_done}/{llm_total}] {q['id']} llm_used={used} {last_ms/1000:.1f}s{cached}", flush=True)

    baseline_methods = [m for m in methods if m != LLM_VARIANT]
    full_metrics = {m: compute_metrics(all_rankings, m, queries) for m in baseline_methods}
    subset = [q for q in queries if q["id"] in subset_ids]
    subset_metrics = {m: compute_metrics(all_rankings, m, subset) for m in methods}

    print(f"\n评测集：{len(items)} 件失物，{total_q} 条查询；向量模型：{config.EMBED_MODEL}；精排：{reranker.status()}")
    print("全量结果（基线方案）：")
    print(f"{'方案':<22}{'Top1命中率':>12}{'Hit@5':>10}{'MRR@10':>10}")
    for m in baseline_methods:
        r = full_metrics[m]
        print(f"{m:<22}{r['top1']*100:>10.1f}%{r['hit5']*100:>9.1f}%{r['mrr']:>10.3f}")
    if llm_available:
        print(f"\n同子集结果（{len(subset)} 条查询，含全部语义难例）：")
        print(f"{'方案':<22}{'Top1命中率':>12}{'Hit@5':>10}{'MRR@10':>10}")
        for m in methods:
            r = subset_metrics[m]
            print(f"{m:<22}{r['top1']*100:>10.1f}%{r['hit5']*100:>9.1f}%{r['mrr']:>10.3f}")

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    lines = [
        "# 匹配方案效果对比实验",
        "",
        "实验日期：2026年12月24日",
        "",
        "## 实验设置",
        "",
        f"- 数据集：{len(items)} 件失物，{total_q} 条寻物描述，每条描述标注 1 个真实相关失物（见 ai-service/eval/dataset.json）",
        "- 查询类型：关键词友好型（描述与失物标题、属性词汇重合较多）、语义改写型（丢失陈述与失物登记用词不同但仍有部分线索）与语义难例（口语化、同义替换且与干扰项高度相似，几乎不共享字面词汇）",
        f"- 语义模型：{config.EMBED_MODEL}，向量检索返回前 {config.SEMANTIC_TOP_K} 条，关键词召回返回前 {config.KEYWORD_TOP_K} 条，精排候选取前 {config.RERANK_TOP_K} 条，统一取前 {K} 条计算指标",
        f"- 精排配置：本次运行为 {reranker.status()}",
        "- 指标：Top1 命中率（第一条即相关失物）、Hit@5（前五条包含相关失物）、MRR@10（相关失物排名的倒数均值）",
    ]
    if llm_available:
        if len(subset) == total_q:
            lines.append(
                f"- 大模型精排范围：全部 {total_q} 条查询均由大模型实际完成重排，与其余基线方案在同一全量集合上对比"
            )
        else:
            lines.append(
                f"- 大模型精排评测子集：受本地大模型推理速度限制，大模型精排在全部 {total_q} 条查询中选取 {len(subset)} 条子集评测，"
                "其余四种基线方案在全量查询上评测，同时给出同一子集上所有方案的对比"
            )

    lines += [
        "",
        "## 实验结果（全量查询，基线方案）",
        "",
        "| 方案 | Top1 命中率 | Hit@5 | MRR@10 |",
        "|---|---|---|---|",
    ]
    for m in baseline_methods:
        r = full_metrics[m]
        lines.append(f"| {m} | {r['top1']*100:.1f}% | {r['hit5']*100:.1f}% | {r['mrr']:.3f} |")

    if llm_available:
        lines += [
            "",
            f"## 大模型精排对比（同一子集 {len(subset)} 条查询）",
            "",
            "| 方案 | Top1 命中率 | Hit@5 | MRR@10 |",
            "|---|---|---|---|",
        ]
        for m in methods:
            r = subset_metrics[m]
            lines.append(f"| {m} | {r['top1']*100:.1f}% | {r['hit5']*100:.1f}% | {r['mrr']:.3f} |")

    lines += ["", "## 分查询类型的 Top1 命中率（全量查询）", ""]
    query_types = sorted({q["type"] for q in queries})
    lines.append("| 查询类型 | 查询数 | " + " | ".join(baseline_methods) + " |")
    lines.append("|---|---|" + "---|" * len(baseline_methods))
    for qtype in query_types:
        type_queries = [q for q in queries if q["type"] == qtype]
        cells = []
        for m in baseline_methods:
            hit = sum(1 for q in type_queries if q["relevant"] in all_rankings[m][q["id"]][:1])
            cells.append(f"{hit / len(type_queries) * 100:.1f}%")
        lines.append(f"| {qtype} | {len(type_queries)} | " + " | ".join(cells) + " |")

    best = max(baseline_methods, key=lambda m: full_metrics[m]["mrr"])
    lines += [
        "",
        "## 结果分析",
        "",
        f"- 全量查询上最佳基线方案为「{best}」：Top1 命中率 {full_metrics[best]['top1']*100:.1f}%，MRR@10 为 {full_metrics[best]['mrr']:.3f}。",
    ]
    if "仅关键词召回" in full_metrics and "仅语义召回" in full_metrics:
        kwm, sem = full_metrics["仅关键词召回"], full_metrics["仅语义召回"]
        lines.append(
            f"- 语义召回相对关键词召回：Top1 命中率 {kwm['top1']*100:.1f}% → {sem['top1']*100:.1f}%，"
            f"MRR@10 {kwm['mrr']:.3f} → {sem['mrr']:.3f}，说明基于 bge 向量模型的语义匹配能更好处理用词不一致的寻物描述。"
        )
    if "混合召回（未精排）" in full_metrics and "仅关键词召回" in full_metrics and "仅语义召回" in full_metrics:
        hyb = full_metrics["混合召回（未精排）"]
        lines.append(
            f"- 混合召回 Top1 命中率 {hyb['top1']*100:.1f}%、MRR@10 {hyb['mrr']:.3f}，"
            "融合两路分数后能够兼顾关键词精确命中和语义相近的候选。"
        )
    if "混合召回 + 启发式精排" in full_metrics and "混合召回（未精排）" in full_metrics:
        pre, post = full_metrics["混合召回（未精排）"], full_metrics["混合召回 + 启发式精排"]
        if post["top1"] >= pre["top1"] and post["mrr"] >= pre["mrr"]:
            lines.append(
                f"- 启发式精排相比未精排混合召回：Top1 命中率 {pre['top1']*100:.1f}% → {post['top1']*100:.1f}%，"
                f"MRR@10 {pre['mrr']:.3f} → {post['mrr']:.3f}，说明结合颜色、品牌、地点等属性加权和语义相似度的综合打分能进一步优化排序。"
            )
        else:
            lines.append(
                f"- 启发式精排相比未精排混合召回：Top1 命中率 {pre['top1']*100:.1f}% → {post['top1']*100:.1f}%，"
                f"MRR@10 {pre['mrr']:.3f} → {post['mrr']:.3f}。在扩充后的评测集上，未精排混合召回已经取得较好的排序，"
                "启发式属性加权在部分样本上反而把正确候选排到后面，说明固定权重的启发式规则面对真实语料中大量相似干扰项时存在噪声，"
                "精排阶段需要更强的语义判别能力。"
            )
        if "仅语义召回" in full_metrics:
            semr = full_metrics["仅语义召回"]
            if pre["hit5"] < semr["hit5"]:
                lines.append(
                    f"- 需要注意的是，未精排的混合召回 Hit@5 为 {pre['hit5']*100:.1f}%，略低于纯语义召回的 {semr['hit5']*100:.1f}%，"
                    f"MRR@10 为 {pre['mrr']:.3f}，纯语义召回为 {semr['mrr']:.3f}，说明简单分数相加会把少量关键词噪声带进排序。"
                )
            else:
                lines.append(
                    f"- 混合召回在 Hit@5（{pre['hit5']*100:.1f}%）与 MRR@10（{pre['mrr']:.3f}）上均不低于纯语义召回的 "
                    f"{semr['hit5']*100:.1f}% 与 {semr['mrr']:.3f}，关键词精确命中与语义相近候选的融合带来稳定收益。"
                )
    if llm_available and LLM_VARIANT in subset_metrics and "混合召回 + 启发式精排" in subset_metrics:
        llm, heu = subset_metrics[LLM_VARIANT], subset_metrics["混合召回 + 启发式精排"]
        lines.append(
            f"- 在 {len(subset)} 条同子集上对比精排后端：启发式精排 Top1 命中率 {heu['top1']*100:.1f}%、MRR@10 {heu['mrr']:.3f}；"
            f"Qwen2.5-1.5B-Instruct 大模型精排 Top1 命中率 {llm['top1']*100:.1f}%、MRR@10 {llm['mrr']:.3f}。"
        )
        if llm["mrr"] > heu["mrr"]:
            lines.append("- 大模型精排整体优于启发式精排，尤其在需要综合理解特征对应关系的难例上体现出语言模型的语义判断能力。")
        elif llm["mrr"] < heu["mrr"]:
            lines.append(
                "- 本次本地 1.5B 规模模型精排未超过启发式打分，说明小参数模型在短文本细粒度属性判别上的稳定性仍有不足，"
                "后续可换用更大规模 Qwen 模型或云端接口验证。"
            )
        else:
            lines.append("- 两者整体指标持平，差异主要体现在个别难例的排序上。")

    if timings["llm_used"]:
        valid = [t for t in timings["llm_ms"] if t > 0]
        used = sum(timings["llm_used"])
        avg_heur = sum(timings["heuristic_ms"]) / max(len(timings["heuristic_ms"]), 1)
        if valid:
            avg_llm = sum(valid) / len(valid)
            fallback = len(subset) - used
            tail = (
                f"子集 {len(subset)} 条查询全部由大模型实际完成重排，未发生解析失败或超时降级。"
                if fallback == 0 and used == len(subset)
                else f"子集 {len(subset)} 条查询中有 {used} 条由大模型实际完成重排，其余 {fallback} 条为输出无法解析或超时后的启发式降级。"
            )
            lines.append(
                f"- 耗时方面：本地大模型精排环境下 Qwen2.5-1.5B-Instruct 平均每条查询耗时约 {avg_llm / 1000:.1f} 秒"
                f"（{len(valid)} 条样本，每条精排 10 个候选），启发式精排平均约 {avg_heur:.1f} 毫秒；" + tail
            )

    hard = [q for q in queries if q["type"] == "语义难例"]
    if hard and "仅关键词召回" in full_metrics and "仅语义召回" in full_metrics:
        def hard_subset(method):
            return [q for q in hard if q["id"] in all_rankings[method]]

        def hard_top1(method):
            hs = hard_subset(method)
            hit = sum(1 for q in hs if q["relevant"] in all_rankings[method][q["id"]][:1])
            return hit / max(len(hs), 1) * 100

        lines.append(
            f"- 困难查询上差距最明显：全部 {len(hard)} 条语义难例中，仅关键词召回 Top1 命中率 {hard_top1('仅关键词召回'):.1f}%，"
            f"仅语义召回 {hard_top1('仅语义召回'):.1f}%，最佳基线方案 {hard_top1(best):.1f}%"
            + (
                f"，大模型精排在所评测的 {len(hard_subset(LLM_VARIANT))} 条难例子集上为 {hard_top1(LLM_VARIANT):.1f}%"
                if llm_available and LLM_VARIANT in all_rankings
                else ""
            )
            + "，说明向量语义召回和大模型精排对口语化、同义改写描述的价值。"
        )

    misses = [q for q in queries if rank_of(all_rankings[best][q["id"]], q["relevant"]) != 1]
    item_title = {it["id"]: it["title"] for it in items}
    lines += ["", "## 未命中 Top1 的查询（全量最佳基线方案）", ""]
    if misses:
        lines += ["| 查询 | 相关失物 | 实际排名 |", "|---|---|---|"]
        for q in misses:
            rk = rank_of(all_rankings[best][q["id"]], q["relevant"])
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
    for q in queries:
        cells = []
        for m in methods:
            ids = all_rankings[m].get(q["id"])
            if ids is None:
                cells.append("-")
            else:
                rk = rank_of(ids, q["relevant"])
                cells.append(str(rk) if rk else "-")
        lines.append(f"| {q['query']} | {q['type']} | {item_title[q['relevant']]} | " + " | ".join(cells) + " |")

    md_path = OUT_DIR / "匹配效果对比实验.md"
    md_path.write_text("\n".join(lines) + "\n", encoding="utf-8")
    svg1_path = OUT_DIR / "图6-1_匹配方案效果对比.svg"
    render_svg(baseline_methods, full_metrics, svg1_path, f"不同匹配方案效果对比（{total_q} 条标注查询）")
    if llm_available:
        svg2_path = OUT_DIR / "图6-2_大模型精排子集对比.svg"
        render_svg(methods, subset_metrics, svg2_path, f"大模型精排对比（同一子集 {len(subset)} 条查询）")
    raw_path = OUT_DIR / "匹配效果对比原始数据.json"
    raw_path.write_text(
        json.dumps(
            {
                "methods": methods,
                "full_metrics": full_metrics,
                "subset_metrics": subset_metrics,
                "llm_subset_ids": subset_ids,
                "rankings": all_rankings,
                "timings_ms": {
                    "heuristic_avg": round(sum(timings["heuristic_ms"]) / max(len(timings["heuristic_ms"]), 1), 2),
                    "llm_online_avg": round(
                        sum(t for t in timings["llm_ms"] if t > 0)
                        / max(len([t for t in timings["llm_ms"] if t > 0]), 1),
                        2,
                    ),
                    "llm_used": sum(timings["llm_used"]),
                },
            },
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )
    print(f"\n报告已写入：{md_path}")
    print(f"图表已写入：{svg1_path}" + (f"、{svg2_path if llm_available else ''}"))


if __name__ == "__main__":
    main()
