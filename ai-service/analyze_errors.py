"""基于离线评测原始结果生成误差分析报告。

用法（先运行 evaluate_matching.py --full 或 evaluate_matching.py）：
    cd ai-service; uv run python analyze_errors.py
输出：docs/实验数据/误差分析.md
"""

import json
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent
DATASET = ROOT / "eval" / "dataset.json"
RAW = ROOT.parent / "docs" / "实验数据" / "匹配效果对比原始数据.json"
OUT = ROOT.parent / "docs" / "实验数据" / "误差分析.md"

BASE = "混合召回（未精排）"
LLM = "混合召回 + 大模型精排"
COLOR_WORDS = ("白色", "黑色", "蓝色", "绿色", "黄色", "粉色", "紫色", "灰色", "棕色", "米色", "橙色", "银色", "金色")


def classify(query: dict, item: dict) -> str:
    q = query["query"]
    reasons = []
    mentions_color = any(c in q for c in COLOR_WORDS)
    if mentions_color and not item.get("color"):
        reasons.append("相关物品缺少颜色字段")
    if mentions_color and item.get("color") and item["color"] not in q:
        reasons.append("颜色描述不一致")
    if item.get("location") and item["location"] not in q:
        reasons.append("地点表述不一致")
    if query["type"] == "语义难例":
        reasons.append("语义难例与干扰项相似")
    if not reasons:
        reasons.append("名称或描述写法差异")
    return "、".join(reasons[:2])


def rank_of(ids: list[int], relevant: int):
    return ids.index(relevant) + 1 if relevant in ids else None


def main():
    dataset = json.loads(DATASET.read_text(encoding="utf-8"))
    raw = json.loads(RAW.read_text(encoding="utf-8"))
    items = {it["id"]: it for it in dataset["items"]}
    queries = dataset["queries"]
    rankings = raw["rankings"]
    methods = raw["methods"]

    lines = [
        "# 匹配误差分析",
        "",
        "数据来源：docs/实验数据/匹配效果对比原始数据.json（全量 111 条查询）。",
        "",
        "## 各方案指标",
        "",
        "| 方案 | Top1 命中率 | Hit@5 | MRR@10 |",
        "|---|---|---|---|",
    ]
    for m in methods:
        mr = raw["full_metrics"].get(m) or raw["subset_metrics"].get(m)
        if not mr:
            continue
        lines.append(f"| {m} | {mr['top1']*100:.1f}% | {mr['hit5']*100:.1f}% | {mr['mrr']:.3f} |")

    for method in (BASE, LLM):
        if method not in rankings:
            continue
        misses = []
        for q in queries:
            ids = rankings[method].get(q["id"]) or []
            rk = rank_of(ids, q["relevant"])
            if rk != 1:
                item = items.get(q["relevant"], {})
                misses.append((q, item, rk))

        lines += [
            "",
            f"## {method} 未命中 Top1 的查询（共 {len(misses)} 条）",
            "",
        ]
        if not misses:
            lines.append("全部查询首位命中相关失物。")
            continue
        categories = Counter(classify(q, item) for q, item, _ in misses)
        lines += ["| 查询 | 类型 | 相关失物 | 实际排名 | 相关物品字段 | 归因 |", "|---|---|---|---|---|---|"]
        for q, item, rk in misses:
            fields = f"颜色={item.get('color') or '空'} 地点={item.get('location') or '空'}"
            lines.append(
                f"| {q['query']} | {q['type']} | {item.get('title', '')} | {rk if rk else '未进前10'} | {fields} | {classify(q, item)} |"
            )
        lines += ["", "归因统计：" + "，".join(f"{k} {v} 条" for k, v in categories.most_common())]

    lines += [
        "",
        "## 误差来源归纳",
        "",
        "1. 结构化属性缺失：语料中绝大多数失物没有填写颜色和品牌，查询提到颜色时只能依赖标题和描述文本，关键词属性加分无法发挥作用。",
        "2. 相似干扰项：同类别物品数量多且描述相近，例如多个耳机和多个水杯，模型需要在短文本中区分细节特征。",
        "3. 小参数模型稳定性：1.5B 模型在部分难例上给出并列分数或漏评候选，当前通过漏评回落启发式和理由字段校验缓解，但无法完全消除。",
        "4. 评测标注粒度：评测集每条查询只标注 1 个标准相关失物，实际场景中可能存在多件相似物品都可提供线索，指标会偏保守。",
        "",
        "## 改进方向",
        "",
        "1. 在发布和导入阶段自动抽取颜色、品牌、地点等结构化属性，补齐关键词召回依据。",
        "2. 结合失主对线索的有用与不相关反馈持续评估在线精排质量。",
        "3. 探索更大规模或量化模型以及更细的特征匹配提示词。",
    ]
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"written {OUT}")


if __name__ == "__main__":
    main()
