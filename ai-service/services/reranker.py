import json
import logging
import re
import threading

import requests

logger = logging.getLogger(__name__)

PROMPT = """你是校园失物招领系统的匹配助手。
给定一条寻物描述和多条候选失物信息，判断每条候选失物与寻物描述的匹配程度。
重点考虑物品类别与名称是否一致，颜色品牌等属性是否一致，地点时间是否吻合，描述中的特征是否对应。
对每条候选给出 0 到 100 的匹配分数，80 以上表示很可能是同一件物品，50 到 80 表示部分特征吻合，50 以下表示不相关。
同时用不超过 12 个字写一句匹配理由。
只输出结果行，不要输出解释、标题或其他内容，每行一个候选，格式为：
候选id|分数|理由

寻物描述：{query}
候选失物：
{candidates}
"""

SEEK_PROMPT = """你是校园失物招领系统的匹配助手，需要根据查询描述给候选寻物启事打分并排序。
评分标准：
- 90 到 100：对方要找的物品与查询描述高度一致
- 70 到 89：物品名称或类别相同，部分特征吻合
- 50 到 69：只有地点、颜色等少量特征相关
- 0 到 49：物品不同或没有相关性
要求：
1. 必须按相关度从高到低给分，候选之间要拉开差距，不能都给同一个分数
2. 理由只能写候选信息里真实存在且与查询描述相符的内容，从 名称相符、颜色相符、地点相符、描述相似、特征有重合 中选择，候选没有填写的颜色、品牌、时间禁止提及
3. 理由不超过 12 个字
4. 只输出每行 候选id|分数|理由，不要输出解释或标题

查询描述：{query}
候选寻物启事：
{candidates}
"""


def _compact(text: str) -> str:
    return re.sub(r"\s+", "", (text or "").lower())


def _bigrams(text: str) -> set[str]:
    compact = _compact(text)
    if len(compact) < 2:
        return {compact} if compact else set()
    return {compact[i:i + 2] for i in range(len(compact) - 1)}


def _shares(text: str, query: str) -> bool:
    if not text:
        return False
    a, q = _compact(text), _compact(query)
    if a in q or q in a:
        return True
    return bool(_bigrams(a) & _bigrams(q))


def ground_reason(query: str, item: dict, reason: str, semantic: float | None, keyword: float) -> str:
    """校验大模型给出的理由，去掉与候选实际字段矛盾或没有依据的描述。"""
    parts = [p.strip() for p in re.split(r"[、，,;；]", reason or "") if p.strip()]
    q = (query or "").lower()
    kept = []
    for part in parts:
        negative = any(word in part for word in ("不符", "不一致", "不同", "不吻合", "无关"))
        if "颜色" in part:
            color = (item.get("color") or "").lower()
            hit = bool(color) and (color in q or color.rstrip("色") in q)
        elif "品牌" in part:
            brand = (item.get("brand") or "").lower()
            hit = bool(brand) and brand in q
        elif "地点" in part:
            hit = _shares(item.get("location") or "", query)
        elif "名称" in part or "类别" in part or "同类" in part:
            hit = _shares(item.get("title") or "", query) or _shares(item.get("category_name") or "", query)
        elif "时间" in part:
            hit = False
        else:
            kept.append(part)
            continue
        if hit == (not negative):
            kept.append(part)
    if kept:
        return "，".join(kept)[:30]
    return heuristic_score(query, item, semantic, keyword)[1]


def heuristic_score(query: str, item: dict, semantic: float | None, keyword: float) -> tuple[float, str]:
    """没有大模型时的降级打分，返回 0-100 的分数和匹配理由。"""
    q = query.lower()
    reasons = []
    score = 0.0
    if semantic is not None:
        # 余弦相似度大致落在 0.3-0.9，映射到 0-60 分
        sim = max(0.0, min(1.0, semantic))
        score += sim * 60
        if sim >= 0.6:
            reasons.append("描述相似")
    score += keyword * 30
    if keyword >= 0.3:
        reasons.append("提到相同的关键词")
    attr_hits = []
    text = " ".join(str(item.get(f) or "") for f in ("title", "color", "brand", "location")).lower()
    for label, value in (
        ("颜色", item.get("color")),
        ("地点", item.get("location")),
        ("品牌", item.get("brand")),
    ):
        if value and value.lower() in q:
            score += 5
            attr_hits.append(f"{label}相符")
    if item.get("title") and item["title"].lower() in q:
        score += 10
        attr_hits.append("名称相符")
    reasons = attr_hits + reasons or ["特征有重合"]
    if not text:
        score = min(score, 40)
    return round(min(100.0, score), 1), "，".join(reasons)


class Reranker:
    """大模型精排，支持三种后端，优先级：OpenAI 兼容接口（Qwen 云端或 Ollama）> 本地 transformers 权重 > 启发式打分。

    未配置时自动降级为启发式打分，保证接口始终可用。
    """

    def __init__(
        self,
        base_url: str,
        api_key: str,
        model: str,
        timeout: int = 30,
        local_model_path: str | None = None,
        max_new_tokens: int = 384,
    ):
        self.base_url = (base_url or "").rstrip("/")
        self.api_key = api_key or ""
        self.model = model
        self.timeout = timeout
        self.local_model_path = local_model_path
        self.max_new_tokens = max_new_tokens
        self._tokenizer = None
        self._local_model = None
        self._local_device = None
        self._local_failed = False
        self._local_lock = threading.Lock()
        self.last_backend = None

    def enabled(self) -> bool:
        if self.base_url:
            # 本地 Ollama 可不填 key，云端接口需要 key
            if self.api_key:
                return True
            if "localhost" in self.base_url or "127.0.0.1" in self.base_url:
                return True
        return self._local_available()

    def _local_available(self) -> bool:
        if self._local_failed or not self.local_model_path:
            return False
        import os

        return os.path.isdir(self.local_model_path) and any(
            f.endswith(".safetensors") for f in os.listdir(self.local_model_path)
        )

    def status(self) -> str:
        if self.base_url and (self.api_key or "localhost" in self.base_url or "127.0.0.1" in self.base_url):
            return "qwen"
        if self._local_available():
            return "qwen-local"
        return "heuristic"

    def rerank(self, query: str, candidates: list[dict], target: str = "item") -> list[dict]:
        """candidates 每项需含 id 与 item，原样返回并补充 score(0-100) 与 reason。

        target 为 item 时按失物匹配提示词精排，为 seek 时按寻物启事提示词精排。
        """
        if not candidates:
            return []
        result = None
        if self.status() == "qwen":
            result = self._llm_rerank(query, candidates, target)
        elif self.status() == "qwen-local":
            result = self._local_rerank(query, candidates, target)
        if result is not None:
            self.last_backend = self.status()
            return result
        self.last_backend = "heuristic"
        for c in candidates:
            c["score"], c["reason"] = heuristic_score(
                query, c["item"], c.get("semantic_score"), c.get("keyword_score", 0.0)
            )
        return candidates

    def _build_prompt(self, query: str, candidates: list[dict], target: str = "item") -> str:
        lines = []
        for c in candidates:
            it = c["item"]
            lines.append(
                f"id={c['id']} 名称={it.get('title', '')} 类别={it.get('category_name', '')} "
                f"颜色={it.get('color', '')} 品牌={it.get('brand', '')} "
                f"地点={it.get('location', '')} 描述={it.get('description', '')}"
            )
        template = SEEK_PROMPT if target == "seek" else PROMPT
        return template.format(query=query, candidates="\n".join(lines))

    def _apply_llm_output(self, content: str, candidates: list[dict], query: str = "",
                          target: str = "item") -> list[dict] | None:
        ids = {int(c["id"]) for c in candidates}
        parsed: dict[int, dict] = {}
        for line in content.splitlines():
            m = re.match(
                r"^\s*(?:id\s*[=＝:：]?\s*)?(\d+)\s*[|｜,，:：]\s*(\d+(?:\.\d+)?)\s*[|｜,，:：]\s*(.*?)\s*$",
                line,
            )
            if m and int(m.group(1)) in ids:
                parsed[int(m.group(1))] = {"score": float(m.group(2)), "reason": m.group(3)}
        if not parsed:
            data = _parse_json_array(content)
            if data is not None:
                for d in data:
                    if isinstance(d, dict) and "id" in d:
                        try:
                            parsed[int(d["id"])] = {
                                "score": float(d.get("score", 0)),
                                "reason": str(d.get("reason", "")),
                            }
                        except (TypeError, ValueError):
                            continue
        if not parsed:
            logger.warning("rerank output not parsable: %s", content[:200])
            return None
        out = []
        for c in candidates:
            d = parsed.get(int(c["id"]))
            if d is None:
                # 大模型漏掉的候选回落到启发式打分，避免正确候选被 0 分埋掉
                if query:
                    c["score"], c["reason"] = heuristic_score(
                        query, c["item"], c.get("semantic_score"), c.get("keyword_score", 0.0)
                    )
                else:
                    c["score"] = 0.0
                    c["reason"] = "模型未给出评分"
                out.append(c)
                continue
            score = max(0.0, min(100.0, float(d["score"])))
            raw_reason = str(d.get("reason") or "描述特征相近")
            if query:
                reason = ground_reason(
                    query, c["item"], raw_reason, c.get("semantic_score"), c.get("keyword_score", 0.0)
                )
            else:
                reason = raw_reason[:30]
            if target == "seek" and "名称不符" in reason and ("颜色不符" in reason or "地点不符" in reason):
                score = min(score, 25.0)
            c["score"] = round(score, 1)
            c["reason"] = reason
            out.append(c)
        return out or None

    def _llm_rerank(self, query: str, candidates: list[dict], target: str = "item") -> list[dict] | None:
        prompt = self._build_prompt(query, candidates, target)
        headers = {"Content-Type": "application/json"}
        if self.api_key:
            headers["Authorization"] = f"Bearer {self.api_key}"
        payload = {
            "model": self.model,
            "messages": [{"role": "user", "content": prompt}],
            "temperature": 0.1,
        }
        try:
            resp = requests.post(
                f"{self.base_url}/chat/completions",
                headers=headers,
                json=payload,
                timeout=self.timeout,
            )
            resp.raise_for_status()
            content = resp.json()["choices"][0]["message"]["content"]
            return self._apply_llm_output(content, candidates, query, target)
        except Exception as exc:
            logger.warning("qwen rerank failed, fallback to heuristic: %s", exc)
            return None

    def warmup(self) -> bool:
        """提前加载本地权重，避免第一次请求承担模型加载耗时。"""
        if self.status() != "qwen-local":
            return False
        try:
            self._ensure_local_model()
            return True
        except Exception as exc:
            logger.warning("local qwen warmup failed: %s", exc)
            self._local_failed = True
            return False

    def _ensure_local_model(self):
        if self._local_model is not None:
            return
        with self._local_lock:
            if self._local_model is not None:
                return
            import torch
            from transformers import AutoModelForCausalLM, AutoTokenizer

            device = "cuda" if torch.cuda.is_available() else "cpu"
            logger.info("loading local qwen from %s on %s", self.local_model_path, device)
            self._tokenizer = AutoTokenizer.from_pretrained(self.local_model_path)
            self._local_model = AutoModelForCausalLM.from_pretrained(
                self.local_model_path, dtype="auto"
            )
            self._local_model.to(device)
            self._local_model.eval()
            self._local_device = device
            logger.info("local qwen ready on %s", device)

    def _local_rerank(self, query: str, candidates: list[dict], target: str = "item") -> list[dict] | None:
        try:
            import torch

            self._ensure_local_model()
            prompt = self._build_prompt(query, candidates, target)
            messages = [{"role": "user", "content": prompt}]
            # 显卡显存有限，多线程请求串行推理，避免并发 generate 抢显存或报错
            with self._local_lock:
                text = self._tokenizer.apply_chat_template(messages, tokenize=False, add_generation_prompt=True)
                inputs = self._tokenizer(text, return_tensors="pt").to(self._local_model.device)
                with torch.inference_mode():
                    out_ids = self._local_model.generate(
                        **inputs,
                        max_new_tokens=self.max_new_tokens,
                        do_sample=False,
                        pad_token_id=self._tokenizer.eos_token_id,
                    )
                content = self._tokenizer.decode(
                    out_ids[0][inputs["input_ids"].shape[1]:], skip_special_tokens=True
                )
            return self._apply_llm_output(content, candidates, query, target)
        except Exception as exc:
            logger.warning("local qwen rerank failed, fallback to heuristic: %s", exc)
            self._local_failed = True
            return None


def _parse_json_array(content: str) -> list[dict] | None:
    content = content.strip()
    if content.startswith("```"):
        content = re.sub(r"^```[a-zA-Z]*\s*", "", content)
        content = re.sub(r"\s*```$", "", content)
    try:
        data = json.loads(content)
        return data if isinstance(data, list) else None
    except json.JSONDecodeError:
        match = re.search(r"\[.*\]", content, re.S)
        if not match:
            return None
        try:
            data = json.loads(match.group(0))
            return data if isinstance(data, list) else None
        except json.JSONDecodeError:
            return None
