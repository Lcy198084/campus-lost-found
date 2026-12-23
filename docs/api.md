# 接口说明

AI 服务默认地址 http://127.0.0.1:5000 ，统一响应格式 { code, message, data }，code 为 0 表示成功。

## GET /health

返回服务状态。

```json
{"code":0,"message":"ok","data":{"status":"ok","indexed_items":3,"semantic_ready":true,"embedder":"ready","reranker":"heuristic"}}
```

embedder 取值 ready、not_loaded 或 unavailable。reranker 取值 qwen（OpenAI 兼容接口，Qwen 云端或 Ollama）、qwen-local（本地 transformers 权重）或 heuristic（未配置大模型，走降级打分）。

## POST /api/index/items

Java 业务后端把新增或修改的失物推送给 AI 服务，建立向量索引。item 至少包含 id 与 title，可带 category_id、category_name、color、brand、location、description。

```json
{
  "items": [
    {
      "id": 1,
      "title": "蓝色不锈钢保温杯",
      "category_name": "水杯餐具",
      "color": "蓝色",
      "location": "二食堂",
      "description": "蓝色不锈钢保温杯，杯盖有卡通贴纸"
    }
  ]
}
```

## DELETE /api/index/items/{id}

失物下架或删除时调用，从索引中移除。

## POST /api/match

两阶段语义匹配。请求字段：query 必填，filters 可选（category_id、category_name、color、brand、location），top_k 可选，默认 10。

```json
{"query": "蓝色金属水杯昨天在二食堂丢了", "filters": {"category_name": "水杯餐具"}, "top_k": 5}
```

返回候选列表，按 score 降序。score 为 0 到 100 的综合匹配分，reason 为匹配理由，source 表示召回来源（semantic、keyword 或 hybrid），另外附 semantic_score 与 keyword_score 供调优和对比实验使用。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "candidates": [
      {
        "item_id": 1,
        "title": "蓝色不锈钢保温杯",
        "score": 76.1,
        "reason": "颜色一致，地点一致，语义描述接近，关键词重合",
        "source": "hybrid",
        "semantic_score": 0.7696,
        "keyword_score": 0.6636
      }
    ],
    "recall": {"semantic": 3, "keyword": 1, "merged": 3, "reranked": 3}
  }
}
```
