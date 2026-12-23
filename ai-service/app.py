import logging

from flask import Flask, jsonify, request

import config
from services.embedder import Embedder
from services.matcher import match
from services.reranker import Reranker
from services.store import ItemStore

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

FILTER_KEYS = ("category_id", "category_name", "color", "brand", "location")


def ok(data=None, message="ok"):
    return jsonify({"code": 0, "message": message, "data": data})


def fail(message, code=1, status=400):
    return jsonify({"code": code, "message": message, "data": None}), status


def create_app():
    app = Flask(__name__)
    app.json.ensure_ascii = False

    store = ItemStore()
    embedder = Embedder(config.EMBED_MODEL)
    reranker = Reranker(
        config.QWEN_BASE_URL,
        config.QWEN_API_KEY,
        config.QWEN_MODEL,
        config.QWEN_TIMEOUT,
        local_model_path=config.LOCAL_QWEN_PATH if config.ENABLE_LOCAL_RERANK else None,
    )
    app.extensions["store"] = store
    app.extensions["embedder"] = embedder
    app.extensions["reranker"] = reranker

    @app.get("/health")
    def health():
        ext = app.extensions
        return ok(
            {
                "status": "ok",
                "indexed_items": len(ext["store"]),
                "semantic_ready": ext["store"].semantic_ready(),
                "embedder": ext["embedder"].status(),
                "reranker": ext["reranker"].status(),
            }
        )

    @app.post("/api/index/items")
    def upsert_items():
        body = request.get_json(silent=True)
        if body is None:
            return fail("request body must be json")
        items = body.get("items") if isinstance(body, dict) else body
        if not isinstance(items, list) or not items:
            return fail("items must be a non-empty list")
        for it in items:
            if not isinstance(it, dict) or "id" not in it or not it.get("title"):
                return fail("each item requires id and title")
        count = store.upsert(items, app.extensions["embedder"])
        return ok({"upserted": count, "total": len(store)}, "indexed")

    @app.delete("/api/index/items/<int:item_id>")
    def delete_item(item_id: int):
        if not store.remove(item_id):
            return fail("item not found", status=404)
        return ok({"deleted": item_id})

    @app.get("/api/index/items")
    def list_items():
        return ok({"total": len(store), "items": store.all_items()})

    @app.post("/api/match")
    def match_endpoint():
        body = request.get_json(silent=True) or {}
        query = body.get("query", "")
        if not isinstance(query, str) or not query.strip():
            return fail("query is required")
        filters = body.get("filters") or {k: body[k] for k in FILTER_KEYS if body.get(k)}
        try:
            top_k = int(body.get("top_k", 10))
        except (TypeError, ValueError):
            return fail("top_k must be integer")
        top_k = max(1, min(top_k, 50))

        if len(store) == 0:
            return ok({"candidates": [], "recall": {"semantic": 0, "keyword": 0, "merged": 0, "reranked": 0}})

        data = match(
            query,
            store,
            app.extensions["embedder"],
            app.extensions["reranker"],
            filters=filters,
            top_k=top_k,
        )
        return ok(data)

    return app


app = create_app()


if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000, debug=True)
