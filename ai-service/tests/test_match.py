import pytest

from app import create_app

ITEMS = [
    {
        "id": 1,
        "title": "蓝色不锈钢保温杯",
        "category_name": "水杯餐具",
        "color": "蓝色",
        "brand": "",
        "location": "二食堂",
        "description": "蓝色不锈钢保温杯，杯盖有卡通贴纸，今天上午在二食堂捡到",
    },
    {
        "id": 2,
        "title": "黑色雨伞",
        "category_name": "雨伞",
        "color": "黑色",
        "location": "图书馆一楼",
        "description": "黑色折叠伞，伞柄略弯，遗落在图书馆一楼门口",
    },
    {
        "id": 3,
        "title": "校园卡",
        "category_name": "证件卡片",
        "color": "白色",
        "location": "一教",
        "description": "白色校园卡，姓名部分被遮挡，在一教三楼教室捡到",
    },
]


class FakeEmbedder:
    """固定向量的假向量器，用于验证语义召回分支，不依赖真实模型。"""

    def __init__(self, vectors):
        self.vectors = vectors
        self.status_name = "ready"

    def status(self):
        return self.status_name

    def encode(self, texts, is_query=False):
        if is_query:
            return [self.vectors["__query__"]]
        out = []
        for t in texts:
            if "保温杯" in t:
                out.append(self.vectors["cup"])
            elif "雨伞" in t:
                out.append(self.vectors["umbrella"])
            else:
                out.append(self.vectors["card"])
        return out


@pytest.fixture()
def client():
    app = create_app()
    app.extensions["embedder"]._failed = True  # 测试环境不加载真实模型
    return app.test_client()


def test_health(client):
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.get_json()
    assert body["code"] == 0
    assert body["data"]["indexed_items"] == 0


def test_match_requires_query(client):
    resp = client.post("/api/match", json={})
    assert resp.status_code == 400
    assert resp.get_json()["code"] == 1


def test_match_without_items(client):
    resp = client.post("/api/match", json={"query": "丢了一个保温杯"})
    assert resp.status_code == 200
    assert resp.get_json()["data"]["candidates"] == []


def test_upsert_and_keyword_match(client):
    resp = client.post("/api/index/items", json={"items": ITEMS})
    assert resp.status_code == 200
    assert resp.get_json()["data"]["upserted"] == 3

    resp = client.post("/api/match", json={"query": "蓝色的不锈钢保温杯今天上午在二食堂丢了"})
    body = resp.get_json()
    assert body["code"] == 0
    candidates = body["data"]["candidates"]
    assert candidates, "should recall at least one candidate"
    assert candidates[0]["item_id"] == 1
    assert candidates[0]["score"] > 0
    assert candidates[0]["reason"]


def test_filters(client):
    client.post("/api/index/items", json={"items": ITEMS})
    resp = client.post(
        "/api/match", json={"query": "蓝色的保温杯在二食堂", "filters": {"category_name": "雨伞"}}
    )
    candidates = resp.get_json()["data"]["candidates"]
    assert all(c["item_id"] == 2 for c in candidates) if candidates else True

    resp = client.post("/api/match", json={"query": "黑色的雨伞", "filters": {"color": "黑色"}})
    candidates = resp.get_json()["data"]["candidates"]
    assert candidates and candidates[0]["item_id"] == 2


def test_delete_item(client):
    client.post("/api/index/items", json={"items": ITEMS})
    resp = client.delete("/api/index/items/2")
    assert resp.status_code == 200
    resp = client.delete("/api/index/items/2")
    assert resp.status_code == 404


def test_status_filter(client):
    items = [dict(it, status="OPEN" if it["id"] != 2 else "CLAIMED") for it in ITEMS]
    client.post("/api/index/items", json={"items": items})
    resp = client.post(
        "/api/match", json={"query": "黑色的雨伞", "filters": {"statuses": ["OPEN", "CLAIMING"]}}
    )
    candidates = resp.get_json()["data"]["candidates"]
    assert all(c["item_id"] != 2 for c in candidates)

    resp = client.post(
        "/api/match", json={"query": "黑色的雨伞", "filters": {"statuses": ["CLAIMED"]}}
    )
    candidates = resp.get_json()["data"]["candidates"]
    assert candidates and candidates[0]["item_id"] == 2


def test_seek_index_and_match(client):
    seeks = [
        {
            "id": 101,
            "title": "寻找白色蓝牙耳机",
            "description": "昨天下午在M105上课，白色入耳式蓝牙耳机落在第六排靠过道位置",
            "location": "M105教室",
            "status": "SEARCHING",
        },
        {
            "id": 102,
            "title": "寻找校园卡",
            "description": "在学子餐厅丢了一张校园卡",
            "location": "学子餐厅",
            "status": "FOUND",
        },
    ]
    resp = client.post("/api/index/seeks", json={"items": seeks})
    assert resp.status_code == 200
    assert resp.get_json()["data"]["total"] == 2

    resp = client.post("/api/match/seeks", json={"query": "M105 捡到一只白色蓝牙耳机"})
    candidates = resp.get_json()["data"]["candidates"]
    assert candidates and candidates[0]["item_id"] == 101

    resp = client.post(
        "/api/match/seeks", json={"query": "校园卡", "filters": {"status": "SEARCHING"}}
    )
    candidates = resp.get_json()["data"]["candidates"]
    assert all(c["item_id"] != 102 for c in candidates)

    resp = client.delete("/api/index/seeks/101")
    assert resp.status_code == 200
    assert client.get("/health").get_json()["data"]["indexed_seeks"] == 1


def test_seek_prompt_uses_seek_template():
    from services.reranker import Reranker

    reranker = Reranker("", "", "qwen")
    candidates = [{"id": 1, "item": {"title": "寻找白色耳机"}}]
    assert "候选寻物启事" in reranker._build_prompt("M105 白色耳机", candidates, target="seek")
    assert "候选失物" in reranker._build_prompt("M105 白色耳机", candidates)


def test_semantic_recall_branch():
    """模拟向量相似度命中，验证两路召回合并去重与来源标记。"""
    app = create_app()
    fake = FakeEmbedder(
        {
            "__query__": [0.95, 0.05, 0.0],
            "cup": [0.9, 0.1, 0.0],
            "umbrella": [0.1, 0.9, 0.0],
            "card": [0.0, 0.1, 0.9],
        }
    )
    app.extensions["embedder"] = fake
    client = app.test_client()
    client.post("/api/index/items", json={"items": ITEMS})

    resp = client.post("/api/match", json={"query": "蓝色的不锈钢保温杯在二食堂丢了"})
    data = resp.get_json()["data"]
    assert data["recall"]["semantic"] == 3
    assert data["recall"]["keyword"] >= 1
    top = data["candidates"][0]
    assert top["item_id"] == 1
    assert top["source"] == "hybrid"
    assert top["semantic_score"] is not None
