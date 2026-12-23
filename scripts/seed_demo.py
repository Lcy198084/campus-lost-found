"""守夜人招领处 · 演示数据脚本

通过后端 HTTP 接口写入一批演示数据（注册用户、登记失物、发悬赏），
由后端自动同步索引并触发匹配，适合答辩或演示前执行。

用法（需要后端为启动状态）：
    cd ai-service; uv run python ../scripts/seed_demo.py
"""

import sys
from datetime import datetime, timedelta

import requests

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8080"
PASSWORD = "demo1234"
TIMEOUT = 20


def now_str(hours_ago: int) -> str:
    t = datetime.now() - timedelta(hours=hours_ago)
    return t.strftime("%Y-%m-%dT%H:%M:00")


def api(method: str, path: str, token: str | None = None, body: dict | None = None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    resp = requests.request(method, f"{BASE}{path}", headers=headers, json=body, timeout=TIMEOUT)
    data = resp.json()
    if data.get("code") != 0:
        raise RuntimeError(f"{method} {path} failed: {data}")
    return data.get("data")


def ensure_user(username: str, nickname: str, phone: str) -> str:
    try:
        api("POST", "/api/auth/register", body={
            "username": username, "password": PASSWORD, "nickname": nickname, "phone": phone,
        })
    except RuntimeError:
        pass  # 已存在则直接登录
    login = api("POST", "/api/auth/login", body={"username": username, "password": PASSWORD})
    return login["token"]


def ensure_lost_item(token: str, item: dict) -> int:
    found = api("GET", "/api/lost-items?page=1&size=1&keyword=" + requests.utils.quote(item["title"]))
    if found["total"] > 0:
        return found["list"][0]["id"]
    created = api("POST", "/api/lost-items", token=token, body=item)
    return created["id"]


def ensure_seek_post(token: str, post: dict) -> int:
    found = api("GET", "/api/seek-posts?page=1&size=1&keyword=" + requests.utils.quote(post["title"]))
    if found["total"] > 0:
        return found["list"][0]["id"]
    created = api("POST", "/api/seek-posts", token=token, body=post)
    return created["id"]


def main():
    lin = ensure_user("lin_zhixia", "林知夏", "13800010001")
    chen = ensure_user("chen_yu", "陈屿", "13800010002")
    su = ensure_user("su_wanting", "苏晚晴", "13800010003")
    zhou = ensure_user("zhou_zhou", "周周", "13800010004")
    ensure_user("night_admin", "守夜人管理员", "13800010000")
    print("== 管理员账号 night_admin（密码 demo1234），若角色不是 ADMIN 请执行：UPDATE sys_user SET role='ADMIN' WHERE username='night_admin'")

    lost_items = [
        (lin, {
            "title": "蓝色不锈钢保温杯", "categoryId": 4, "color": "蓝色", "brand": "膳魔师",
            "location": "二食堂二楼", "foundTime": now_str(5),
            "description": "蓝色不锈钢保温杯，杯盖上有卡通贴纸，杯身有轻微划痕，在二食堂二楼餐桌上捡到。",
        }),
        (chen, {
            "title": "白色无线蓝牙耳机", "categoryId": 2, "color": "白色", "brand": "漫步者",
            "location": "图书馆三楼", "foundTime": now_str(9),
            "description": "白色无线蓝牙耳机，带充电盒，盒子边缘贴了一小块蓝色胶带，在图书馆三楼靠窗座位捡到。",
        }),
        (lin, {
            "title": "校园卡", "categoryId": 1, "color": "白色",
            "location": "一教一楼大厅", "foundTime": now_str(20),
            "description": "白色校园卡，姓名部分被遮挡，卡套是透明磨砂的，在一教一楼自动贩卖机旁边捡到。",
        }),
        (chen, {
            "title": "黑色折叠雨伞", "categoryId": 5, "color": "黑色",
            "location": "体育馆门口", "foundTime": now_str(7),
            "description": "黑色三折自动折叠伞，伞柄略弯，伞面有一个小小的米色补丁，体育课后落在体育馆门口。",
        }),
        (lin, {
            "title": "钥匙串带小熊挂件", "categoryId": 3, "color": "银色",
            "location": "三食堂一楼", "foundTime": now_str(12),
            "description": "一串金属钥匙，三四把钥匙挂在一起，带一个棕色小熊挂件，掉在三食堂一楼洗手台附近。",
        }),
        (chen, {
            "title": "高等数学教材", "categoryId": 6, "color": "黄色",
            "location": "教八楼 302", "foundTime": now_str(30),
            "description": "同济版高等数学第七版上册，黄色封面，书里有红笔写的笔记和一张便签，落在教八楼 302 教室。",
        }),
        (lin, {
            "title": "米色帆布包", "categoryId": 7, "color": "米色",
            "location": "校园咖啡厅", "foundTime": now_str(16),
            "description": "米色帆布单肩包，包上别着一个笑脸徽章，内层有一本笔记本和一支黑笔，落在校园咖啡厅靠墙的座位。",
        }),
        (chen, {
            "title": "黑色鸭舌帽", "categoryId": 8, "color": "黑色", "brand": "NIKE",
            "location": "操场看台", "foundTime": now_str(40),
            "description": "黑色鸭舌帽，帽檐有一点磨白，侧面有白色耐克标志，傍晚看完球落在操场西侧看台。",
        }),
    ]

    seek_posts = [
        (su, {
            "title": "寻找蓝色保温杯（二食堂）",
            "description": "昨天中午在二食堂吃饭时丢了一个蓝色的不锈钢水杯，杯盖上有卡通贴纸，杯身有点划痕，是膳魔师的。",
            "locationHint": "二食堂", "lostTime": now_str(26),
        }),
        (zhou, {
            "title": "丢了一副白色蓝牙耳机",
            "description": "上午在图书馆自习，走的时候忘拿了白色无线蓝牙耳机，连着的充电盒上有一小块蓝色胶带。",
            "locationHint": "图书馆三楼", "lostTime": now_str(11),
        }),
        (su, {
            "title": "找一把黑色折叠伞",
            "description": "体育课后把一把黑色三折折叠伞落在体育馆门口了，伞柄有点弯，伞面上有个小米色补丁。",
            "locationHint": "体育馆", "lostTime": now_str(9),
        }),
    ]

    print("== 用户已就绪：lin_zhixia / chen_yu / su_wanting / zhou_zhou（密码 demo1234）")
    for token, item in lost_items:
        item_id = ensure_lost_item(token, item)
        print(f"== 失物：{item['title']} -> id={item_id}")
    for token, post in seek_posts:
        post_id = ensure_seek_post(token, post)
        print(f"== 悬赏：{post['title']} -> id={post_id}")

    print("等待异步匹配（约 4 秒）…")
    import time

    time.sleep(4)
    for _, post in seek_posts:
        found = api("GET", "/api/seek-posts?page=1&size=1&keyword=" + requests.utils.quote(post["title"]))
        post_id = found["list"][0]["id"]
        matches = api("GET", f"/api/seek-posts/{post_id}/matches")
        brief = "；".join(f"{m['itemTitle']} {m['score']}分" for m in matches)
        print(f"== 线索：{post['title']} -> {len(matches)} 条 [{brief}]")


if __name__ == "__main__":
    main()
