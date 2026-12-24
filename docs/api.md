# 接口说明

AI 服务默认地址 http://127.0.0.1:5000 ，统一响应格式 { code, message, data }，code 为 0 表示成功。

## GET /health

返回服务状态。

```json
{"code":0,"message":"ok","data":{"status":"ok","indexed_items":3,"semantic_ready":true,"embedder":"ready","reranker":"heuristic"}}
```

embedder 取值 ready、not_loaded 或 unavailable。reranker 取值 qwen（OpenAI 兼容接口，Qwen 云端或 Ollama）、qwen-local（本地 transformers 权重，有 CUDA 显卡时自动用 GPU 推理）或 heuristic（未配置大模型，走降级打分）。开启本地精排需设置 ENABLE_LOCAL_RERANK=1，服务启动时会预热模型；运行时采用自适应路由，混合召回前二分差小于 ADAPTIVE_RERANK_MARGIN（默认 0.1）时才调用大模型，其余查询保持混合排序，单次大模型调用约 1 到 3 秒；模型漏评的候选会回落到启发式打分，匹配理由会按候选真实字段过滤掉无依据的描述。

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
        "reason": "颜色相符，地点相符，描述相似，提到相同的关键词",
        "source": "hybrid",
        "semantic_score": 0.7696,
        "keyword_score": 0.6636
      }
    ],
    "recall": {"semantic": 3, "keyword": 1, "merged": 3, "reranked": 3}
  }
}
```

## 寻物索引与寻物语义匹配

AI 服务额外维护寻物启事索引，Java 后端在寻物发布、修改、状态变化时同步，删除时移除。

- POST /api/index/seeks：请求体与 /api/index/items 相同，索引寻物启事，字段含 id、title、description、location、status
- DELETE /api/index/seeks/{id}：移除寻物索引
- POST /api/match/seeks：请求和返回格式与 /api/match 相同，在寻物索引中做两阶段语义匹配

失物索引数据也带 status 字段，/api/match 与 /api/match/seeks 的 filters 支持 status 单个状态或 statuses 状态数组过滤。健康检查新增 indexed_seeks 字段表示寻物索引数量。

# Java 业务后端接口

基础地址 http://127.0.0.1:8080 ，统一响应格式 { code, message, data }，code 为 0 表示成功。

## 通用约定

- 认证：登录接口返回 token，后续请求带请求头 Authorization: Bearer <token>，默认有效期 72 小时（配置项 app.jwt.expire-hours）
- 错误码：400 参数或业务校验失败，401 未登录或登录凭证无效，403 无权操作该资源，404 资源不存在，500 服务器内部错误
- 限流：同一用户名每分钟最多登录尝试 10 次，同一 IP 每分钟最多语义搜索 60 次，超过返回 400 提示稍后再试；Redis 不可用时自动跳过限流
- CORS：默认仅允许 http://localhost:5173 与 http://127.0.0.1:5173，可通过配置项 app.cors.allowed-origins 覆盖
- 分页请求参数 page 从 1 开始，size 默认 10，最大 50
- 分页响应 data 结构：{ "list": [...], "total": 0, "page": 1, "size": 10 }
- 时间字段使用 ISO 格式，例如 2026-12-24T12:30:00
- 无需登录的接口：注册、登录、GET /api/categories、GET /api/lost-items、GET /api/lost-items/{id}、GET /api/seek-posts、GET /api/seek-posts/{id}、GET /api/seek-posts/{id}/matches

## 认证 /api/auth

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/auth/register | 注册，body: { username, password, nickname, phone }，username 为 3 到 20 位字母数字下划线，password 为 6 到 32 位 |
| POST | /api/auth/login | 登录，body: { username, password }，返回 { token, user } |
| GET | /api/auth/me | 当前登录用户信息 |
| PUT | /api/auth/me | 修改个人资料（需登录），body: { nickname, phone } |

## 图片上传 /api/files

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/files/upload | 上传图片（需登录），multipart/form-data 字段名 file，仅支持 JPG、PNG、WEBP、GIF，不超过 5MB，返回 { url: "/uploads/xxxx.png" } |

上传后的图片通过 GET /uploads/{文件名} 访问（无需登录）。文件保存在后端配置项 app.upload.dir 指定的目录（默认 backend/uploads，已加入 .gitignore）。前端开发服务器已代理 /uploads 到后端，生产环境需要由网关或反向代理把 /api 和 /uploads 一并转发到后端。

## 类别 /api/categories

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/categories | 类别列表，按 sort 升序 |

## 失物 /api/lost-items

失物由拾到者发布，核心字段为 title、categoryId、color、brand、location、foundTime、description、imageUrl（可选，图片地址来自上传接口返回值）。状态取值 OPEN 待认领，CLAIMING 认领中，CLAIMED 已认领，CLOSED 已下架。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/lost-items | 发布失物（需登录），发布后同步到 AI 索引并触发寻找中的寻物帖重新匹配 |
| GET | /api/lost-items | 列表，支持 status、categoryId、keyword、page、size |
| GET | /api/lost-items/{id} | 详情 |
| GET | /api/lost-items/mine | 我发布的失物（需登录） |
| PUT | /api/lost-items/{id} | 修改失物（发布者或管理员） |
| PATCH | /api/lost-items/{id}/status | 修改状态，body: { status }（发布者或管理员） |
| DELETE | /api/lost-items/{id} | 删除失物，同时从 AI 索引移除（发布者或管理员） |

返回字段除发布信息外，附带 publisherName 与 categoryName 便于前端展示。

## 寻物 /api/seek-posts

寻物由失主发布，核心字段为 title、description、imageUrl（可选）、locationHint、lostTime。状态取值 SEARCHING 寻找中，FOUND 已找回，CLOSED 已关闭。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/seek-posts | 发布寻物（需登录），发布后进入 Redis 匹配队列异步匹配 |
| GET | /api/seek-posts | 列表，支持 status、keyword、page、size |
| GET | /api/seek-posts/{id} | 详情 |
| PUT | /api/seek-posts/{id} | 修改寻物启事（发布者或管理员），寻找中的启事修改后会重新进入匹配队列 |
| GET | /api/seek-posts/mine | 我发布的寻物（需登录） |
| GET | /api/seek-posts/{id}/matches | 匹配结果列表，按 score 降序，返回字段包含 feedback（USEFUL 或 NOT_USEFUL，可为空） |
| POST | /api/seek-posts/{id}/matches/{matchId}/feedback | 失主对匹配线索反馈，body: { feedback: USEFUL 或 NOT_USEFUL }，返回更新后的匹配记录 |
| POST | /api/seek-posts/{id}/rematch | 重新匹配（发布者，仅 SEARCHING 状态） |
| PATCH | /api/seek-posts/{id}/status | 修改状态，body: { status }（发布者或管理员） |
| DELETE | /api/seek-posts/{id} | 删除（发布者或管理员） |

匹配结果字段：id、seekPostId、lostItemId、itemTitle、itemLocation、itemStatus、score、reason、source、createdAt。

## 认领 /api/claims

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/claims | 提交认领申请（需登录），body: { lostItemId, seekPostId, proof }，不能认领自己发布的失物，提交后失物状态变为 CLAIMING 并通知发布者 |
| GET | /api/claims/mine | 我提交的认领申请（需登录） |
| GET | /api/claims/received | 我发布的失物收到的认领申请（需登录） |
| PATCH | /api/claims/{id}/status | 审核申请（失物发布者或管理员），body: { status: APPROVED 或 REJECTED } |

审核通过后：申请置为 APPROVED，失物置为 CLAIMED 并移出 AI 索引，同一失物其余待审核申请自动置为 REJECTED，关联寻物帖置为 FOUND，结果通知所有相关申请人。
审核拒绝后：若该失物没有其他待审核申请且状态为 CLAIMING，则恢复为 OPEN。

## 通知 /api/notifications

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/notifications | 我的通知分页列表（需登录） |
| GET | /api/notifications/unread-count | 未读数量（需登录） |
| PATCH | /api/notifications/{id}/read | 标记单条已读（需登录） |
| PATCH | /api/notifications/read-all | 全部标记已读（需登录） |

通知类型：MATCH 匹配通知（relatedId 为匹配到的失物 id），CLAIM 认领通知（relatedId 为认领申请 id），SYSTEM 系统通知。

## 管理员接口 /api/admin

以下接口需要登录且角色为 ADMIN，普通用户访问返回 403，未登录返回 401。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /api/admin/overview | 数据统计概览：用户数、失物数、寻物数、认领数、匹配记录数、通知数、找回率、平均匹配分、高匹配线索数、线索反馈有用数/无用数/总数/有用率、失物/寻物/认领状态分布、失物类别分布、近 7 日新增失物与寻物趋势、死信队列长度 |
| GET | /api/admin/match-feedback/summary | 匹配线索反馈统计：useful、notUseful、total、usefulRate |
| GET | /api/admin/claims | 全部认领申请分页，支持 status 筛选 |
| GET | /api/admin/users | 用户分页列表，支持 keyword 搜索用户名或昵称 |
| PATCH | /api/admin/users/{id}/role | 修改用户角色，body: { role: USER 或 ADMIN }，不能修改自己的角色 |
| GET | /api/admin/tasks/dead | 查看匹配任务死信队列，支持 limit 参数，返回 { count, items } |
| POST | /api/admin/tasks/dead/requeue | 将死信任务重置重试次数后全部重新入队，返回重新入队数量 |

失物、寻物、认领的日常管理复用业务接口：管理员可对任意失物修改状态或删除、对任意寻物修改状态或删除、对任意认领申请调用审核接口。

## 统一语义搜索 /api/search

面向用户的所有搜索统一走语义匹配，GET 请求无需登录。

| 参数 | 说明 |
|---|---|
| type | lost 搜索失物，seek 搜索寻物启事，默认 lost |
| query | 必填，自然语言描述，最长 200 字 |
| categoryId | 仅 type=lost，类别筛选 |
| status | 状态筛选，失物为 OPEN、CLAIMING、CLAIMED、CLOSED，寻物为 SEARCHING、FOUND、CLOSED |
| size | 返回条数，默认 20，最大 50 |

返回 data 结构为 { list, total, fallback }。list 每一项为 { item, score, reason, source, semanticScore, keywordScore }，item 为失物或寻物详情，按匹配分降序，score 低于 app.match.min-score（默认 30）的候选会被过滤。AI 服务不可用时 fallback 为 true，结果降级为关键词匹配，score 与 reason 为 null。

## 私信 /api/conversations

所有接口需要登录，会话按两个用户唯一建立，任何登录用户都可以从失物详情或寻物详情直接发起私聊，不依赖认领审核。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/conversations | 发起或获取与 targetUserId 的会话，body: { targetUserId }，同一对用户幂等，不能给自己发起 |
| GET | /api/conversations | 我的会话列表，含对方 id 与昵称、最后一条消息与时间、未读数 |
| GET | /api/conversations/unread-count | 我的私信未读总数，返回 { count } |
| GET | /api/conversations/{id}/messages | 消息列表，默认返回最近 100 条按时间正序并带 hasMore；afterId 取更新的消息，beforeId 取更早的消息，单页 50 条 |
| POST | /api/conversations/{id}/messages | 发送消息，body: { content }，去首尾空白后 1 到 2000 字符，按 Unicode 字符计数 |
| PATCH | /api/conversations/{id}/read | 将对方发给我的消息标记为已读 |

消息字段：id、conversationId、senderId、content、isRead、createdAt。非会话参与方访问返回 403，未登录返回 401。同一用户每分钟最多发送 20 条消息，超过返回 400 提示发送太频繁。私信不展示也不返回手机号。

## 异步匹配说明

1. 发布寻物或重新匹配时，Java 后端把任务 seek:<seekPostId> 写入 Redis 列表 lostfound:match:queue
2. 定时任务每 1.5 秒消费队列，调用 AI 服务 POST /api/match，score 不低于 30 的候选写入 match_record
3. 新出现的候选且 score 不低于 60 的前 3 条给失主发送 MATCH 通知，重复匹配不重复通知
4. 新增、修改、恢复失物时，所有 SEARCHING 寻物帖会重新入队匹配
5. AI 服务不可用时任务跳过，不影响失物和寻物的发布，已有匹配结果保留
6. 失物索引保留全部状态数据，匹配任务通过 statuses 过滤器只取 OPEN 和 CLAIMING；审核通过的失物会在索引中更新为 CLAIMED
7. 认领审核通过后，申请人收到认领通过通知，发布者收到认领申请已通过通知，双方可在个人中心或失物、寻物详情页直接私信对方约定领取，不再交换手机号

