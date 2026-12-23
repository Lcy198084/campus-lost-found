"""守夜人招领处 · 演示数据脚本

基于 docs/数据/小窝失物招领_脱敏语料.json 中的真实校园分布，
通过后端 HTTP 接口写入演示数据：注册账号、登记失物、发布寻物、
等待异步匹配，并构造待审核、已通过、已拒绝三种认领申请。

用法（需要后端与 AI 服务处于启动状态）：
    cd ai-service; uv run python ../scripts/seed_demo.py
    cd ai-service; uv run python ../scripts/seed_demo.py --reset    # 先清空业务表再灌入
"""

import argparse
import json
import random
import subprocess
import time
from datetime import datetime
from pathlib import Path

import requests

ROOT = Path(__file__).resolve().parents[1]
CORPUS_PATH = ROOT / "docs" / "数据" / "小窝失物招领_脱敏语料.json"
BASE = "http://127.0.0.1:8080"
PASSWORD = "demo1234"
TIMEOUT = 20

CATEGORY_IDS = {
    "证件卡片": 1, "电子设备": 2, "钥匙": 3, "水杯餐具": 4,
    "雨伞": 5, "书籍文具": 6, "衣物包袋": 7, "其他": 8,
}
USERS = [("lin_zhixia", "林知夏", "13800010001"), ("chen_yu", "陈屿", "13800010002"),
         ("su_wanting", "苏晚晴", "13800010003"), ("zhou_zhou", "周周", "13800010004")]

# 悬赏取自语料中的寻物帖，优先挑选与招领帖存在明显对应的条目
SEEK_CORPUS_IDS = [47, 22, 186, 161, 115, 192, 134, 132, 122, 35, 77, 49, 101, 102, 84, 32, 74, 87]
APPROVE_SEEK_IDS = [47, 84]
PENDING_SEEK_IDS = [161, 192]
REJECT_SEEK_IDS = [122]


def api(method: str, path: str, token: str | None = None, body: dict | None = None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    resp = requests.request(method, f"{BASE}{path}", headers=headers, json=body, timeout=TIMEOUT)
    data = resp.json()
    if data.get("code") != 0:
        raise RuntimeError(f"{method} {path} failed: {data}")
    return data.get("data")


def mysql_exec(sql: str) -> bool:
    """通过本地 Docker 容器执行 SQL，失败时返回 False 由调用方降级处理。"""
    try:
        subprocess.run(
            ["docker", "exec", "lostfound-mysql", "mysql", "-uroot", "-proot123456", "lost_found", "-e", sql],
            check=True, capture_output=True, timeout=30,
        )
        return True
    except Exception as exc:  # noqa: BLE001
        print(f"!! 直接操作数据库失败（{exc}），如需清理请手动执行")
        return False


def reset_business_tables():
    print("== 清空业务表（保留用户与类别）…")
    mysql_exec(
        "SET FOREIGN_KEY_CHECKS=0;"
        "TRUNCATE TABLE message; TRUNCATE TABLE conversation;"
        "TRUNCATE TABLE match_record; TRUNCATE TABLE claim; TRUNCATE TABLE notification;"
        "TRUNCATE TABLE lost_item; TRUNCATE TABLE seek_post;"
        "SET FOREIGN_KEY_CHECKS=1;"
    )


def ensure_user(username: str, nickname: str, phone: str) -> str:
    try:
        api("POST", "/api/auth/register", body={
            "username": username, "password": PASSWORD, "nickname": nickname, "phone": phone,
        })
    except RuntimeError:
        pass  # 已存在则直接登录
    login = api("POST", "/api/auth/login", body={"username": username, "password": PASSWORD})
    return login["token"]


def to_iso(date: str, hour: int, minute: int) -> str:
    return f"{date}T{hour:02d}:{minute:02d}:00"


def build_lost_items(posts: list[dict], publishers: list[str]) -> list[tuple[str, dict]]:
    found = [p for p in posts if p["kind"] == "found"]
    rng = random.Random(42)
    items = []
    for i, p in enumerate(found):
        token = publishers[i % len(publishers)]
        location = p["location"] if p["location"] and p["location"] != "未填写" else None
        body = {
            "title": p["title"],
            "categoryId": CATEGORY_IDS.get(p["category"], 8),
            "foundTime": to_iso(p["date"], rng.randint(8, 20), rng.choice([0, 10, 20, 30, 40, 50])),
            "description": p["description"],
        }
        if p.get("color"):
            body["color"] = p["color"]
        if location:
            body["location"] = location
        items.append((token, body))
    return items


def build_seek_posts(posts: list[dict], publishers: list[str]) -> list[tuple[int, str, dict]]:
    by_id = {p["id"]: p for p in posts}
    rng = random.Random(7)
    result = []
    for i, cid in enumerate(SEEK_CORPUS_IDS):
        p = by_id[cid]
        token = publishers[(i + 2) % len(publishers)]
        body = {
            "title": f"寻找{p['title']}",
            "description": p["description"],
            "lostTime": to_iso(p["date"], rng.randint(8, 20), rng.choice([0, 15, 30, 45])),
        }
        if p["location"] and p["location"] != "未填写":
            body["locationHint"] = p["location"]
        result.append((cid, token, body))
    return result


def wait_for_matches(seek_ids: list[int], timeout: int = 120) -> None:
    print(f"== 等待异步匹配（{len(seek_ids)} 条寻物）…")
    deadline = time.time() + timeout
    pending = set(seek_ids)
    while pending and time.time() < deadline:
        time.sleep(3)
        for sid in list(pending):
            try:
                matches = api("GET", f"/api/seek-posts/{sid}/matches")
                if matches:
                    pending.discard(sid)
            except RuntimeError:
                pass
    if pending:
        print(f"!! 仍有 {len(pending)} 条寻物暂无匹配结果：{sorted(pending)}")
    else:
        print("== 异步匹配完成")


def create_claim(seek_id: int, applicant_token: str, proof: str, approve: bool | None) -> str | None:
    """认领寻物帖匹配到的第一条可认领失物，并按需审核。返回申请状态。"""
    matches = api("GET", f"/api/seek-posts/{seek_id}/matches")
    for m in matches:
        item_id = m["lostItemId"]
        item = api("GET", f"/api/lost-items/{item_id}")
        if item["status"] != "OPEN":
            continue
        me = api("GET", "/api/auth/me", token=applicant_token)
        if item["publisherId"] == me["id"]:
            continue
        claim = api("POST", "/api/claims", token=applicant_token, body={
            "lostItemId": item_id, "seekPostId": seek_id, "proof": proof,
        })
        if approve is not None:
            publisher_token = TOKENS_BY_USER_ID[item["publisherId"]]
            status = "APPROVED" if approve else "REJECTED"
            handled = api("PATCH", f"/api/claims/{claim['id']}/status", token=publisher_token,
                          body={"status": status})
            return handled["status"]
        return claim["status"]
    return None


TOKENS_BY_USER_ID: dict[int, str] = {}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--reset", action="store_true", help="先清空失物、寻物、匹配、认领与通知表再灌入")
    args = parser.parse_args()

    if args.reset:
        reset_business_tables()
    else:
        total = api("GET", "/api/lost-items?page=1&size=1")["total"]
        if total >= 50:
            print(f"== 数据库已有 {total} 件失物，疑似已灌入演示数据，跳过（如需重新灌入请加 --reset）")
            return
        if total > 0:
            print(f"!! 数据库已有 {total} 件失物，为避免与旧演示数据混杂，请加 --reset 后重试")
            return

    tokens = {name: ensure_user(name, nick, phone) for name, nick, phone in USERS}
    ensure_user("night_admin", "守夜人管理员", "13800010000")
    mysql_exec("UPDATE sys_user SET role='ADMIN' WHERE username='night_admin';")
    for name, token in tokens.items():
        me = api("GET", "/api/auth/me", token=token)
        TOKENS_BY_USER_ID[me["id"]] = token

    posts = json.loads(CORPUS_PATH.read_text(encoding="utf-8"))["posts"]
    publishers = [tokens[u[0]] for u in USERS]

    lost_items = build_lost_items(posts, publishers)
    seek_posts = build_seek_posts(posts, publishers)
    print(f"== 语料 {len(posts)} 条，准备写入失物 {len(lost_items)} 件、寻物 {len(seek_posts)} 条")

    for i, (token, body) in enumerate(lost_items, 1):
        api("POST", "/api/lost-items", token=token, body=body)
        if i % 20 == 0 or i == len(lost_items):
            print(f"   失物 {i}/{len(lost_items)}")

    seek_ids: dict[int, int] = {}
    for cid, token, body in seek_posts:
        created = api("POST", "/api/seek-posts", token=token, body=body)
        seek_ids[cid] = created["id"]
    print(f"== 寻物已写入 {len(seek_ids)} 条")

    wait_for_matches(list(seek_ids.values()))

    proofs = {
        47: "平板背面贴有一张蓝色卡通贴纸，锁屏壁纸是自己拍的校园夜景，可出示购买记录。",
        84: "U盘外壳有磨损，里面存有课程作业文件夹，可说出文件夹命名方式。",
        161: "校园卡卡套是透明磨砂的，背面贴了一张课程表小贴纸。",
        192: "水杯是蓝色盖子的，杯底有一圈胶印，可以描述杯身上的图案。",
        122: "雨伞是蓝色三折款，伞柄处系了一根深色挂绳。",
    }
    approve_handled = []
    # 认领流程按语料 id 逐一执行
    seek_owner_tokens = {cid: token for cid, token, _ in seek_posts}
    for cid in APPROVE_SEEK_IDS:
        status = create_claim(seek_ids[cid], seek_owner_tokens[cid], proofs.get(cid, "可描述物品细节特征"), True)
        print(f"   认领（通过）语料 L{cid} -> {status}")
        approve_handled.append(status)
    for cid in PENDING_SEEK_IDS:
        status = create_claim(seek_ids[cid], seek_owner_tokens[cid], proofs.get(cid, "可描述物品细节特征"), None)
        print(f"   认领（待审核）语料 L{cid} -> {status}")
    for cid in REJECT_SEEK_IDS:
        status = create_claim(seek_ids[cid], seek_owner_tokens[cid], proofs.get(cid, "可描述物品细节特征"), False)
        print(f"   认领（拒绝）语料 L{cid} -> {status}")

    print("== 演示数据灌入完成")
    print("   演示账号：lin_zhixia / chen_yu / su_wanting / zhou_zhou，管理员：night_admin，密码均为 demo1234")


if __name__ == "__main__":
    main()
