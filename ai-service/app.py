import logging

from flask import Flask, jsonify, request

import config
from services.embedder import Embedder
from services.matcher import match
from services.reranker import Reranker
from services.store import ItemStore

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

FILTER_KEYS = ("category_id", "category_name", "color", "brand", "location", "status", "statuses")


def ok(data=None, message="ok"):
    return jsonify({"code": 0, "message": message, "data": data})


def fail(message, code=1, status=400):
    return jsonify({"code": code, "message": message, "data": None}), status


def _validate_items(items):
    if not isinstance(items, list) or not items:
        return "items must be a non-empty list"
    for it in items:
        if not isinstance(it, dict) or "id" not in it or not it.get("title"):
            return "each item requires id and title"
    return None


def create_app():
    app = Flask(__name__)
    app.json.ensure_ascii = False

    store = ItemStore()
    seek_store = ItemStore()
    embedder = Embedder(config.EMBED_MODEL)
    reranker = Reranker(
        config.QWEN_BASE_URL,
        config.QWEN_API_KEY,
        config.QWEN_MODEL,
        config.QWEN_TIMEOUT,
        local_model_path=config.LOCAL_QWEN_PATH if config.ENABLE_LOCAL_RERANK else None,
        max_new_tokens=config.RERANK_MAX_NEW_TOKENS,
    )
    if config.ENABLE_LOCAL_RERANK:
        reranker.warmup()
    app.extensions["store"] = store
    app.extensions["seek_store"] = seek_store
    app.extensions["embedder"] = embedder
    app.extensions["reranker"] = reranker

    @app.get("/health")
    def health():
        ext = app.extensions
        return ok(
            {
                "status": "ok",
                "indexed_items": len(ext["store"]),
                "indexed_seeks": len(ext["seek_store"]),
                "semantic_ready": ext["store"].semantic_ready() or ext["seek_store"].semantic_ready(),
                "embedder": ext["embedder"].status(),
                "reranker": ext["reranker"].status(),
            }
        )

    def register_index_routes(prefix, key, target_store, label):
        @app.post(f"/api/index/{prefix}", endpoint=f"{prefix}_upsert")
        def upsert():
            body = request.get_json(silent=True)
            if body is None:
                return fail("request body must be json")
            items = body.get("items") if isinstance(body, dict) else body
            error = _validate_items(items)
            if error:
                return fail(error)
            count = target_store.upsert(items, app.extensions["embedder"])
            return ok({"upserted": count, "total": len(target_store)}, "indexed")

        @app.delete(f"/api/index/{prefix}/<int:item_id>", endpoint=f"{prefix}_delete")
        def delete(item_id: int):
            if not target_store.remove(item_id):
                return fail(f"{label} not found", status=404)
            return ok({"deleted": item_id})

        @app.get(f"/api/index/{prefix}", endpoint=f"{prefix}_list")
        def list_items():
            return ok({"total": len(target_store), "items": target_store.all_items()})

        return upsert, delete, list_items

    register_index_routes("items", "items", store, "item")
    register_index_routes("seeks", "seeks", seek_store, "seek")

    def run_match(target_store, body, target="item"):
        query = body.get("query", "")
        if not isinstance(query, str) or not query.strip():
            return fail("query is required")
        filters = body.get("filters") or {k: body[k] for k in FILTER_KEYS if body.get(k)}
        try:
            top_k = int(body.get("top_k", 10))
        except (TypeError, ValueError):
            return fail("top_k must be integer")
        top_k = max(1, min(top_k, 50))

        if len(target_store) == 0:
            return ok({"candidates": [], "recall": {"semantic": 0, "keyword": 0, "merged": 0, "reranked": 0}})

        data = match(
            query,
            target_store,
            app.extensions["embedder"],
            app.extensions["reranker"],
            filters=filters,
            top_k=top_k,
            target=target,
            rerank_top_k=config.RUNTIME_RERANK_TOP_K,
        )
        return ok(data)

    @app.post("/api/match")
    def match_endpoint():
        return run_match(store, request.get_json(silent=True) or {}, target="item")

    @app.post("/api/match/seeks")
    def match_seeks_endpoint():
        return run_match(seek_store, request.get_json(silent=True) or {}, target="seek")

    return app


app = create_app()


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=True)
