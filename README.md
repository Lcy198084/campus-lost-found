# 基于大模型语义匹配的校园AI失物招领系统

毕业设计项目。核心能力是失物与寻物之间的语义匹配，采用多路召回与大模型精排的两阶段架构。面向用户的搜索统一走语义匹配，同时提供站内私聊用于线下核验与领取沟通。

## 模块结构

| 目录 | 说明 | 技术栈 | 端口 |
|---|---|---|---|
| backend/ | 业务后端 | SpringBoot 4 / Java 21 / Maven | 8080 |
| frontend/ | 前端界面 | Vue 3 / Vite / Pinia | 5173 |
| ai-service/ | AI 推理服务 | Flask / bge / FAISS / Qwen | 5000 |
| docs/ | 毕设材料（开题、中期、论文） | Markdown / docx / pptx | - |
| docker-compose.yml | MySQL 8 与 Redis 7 | Docker | 3307 / 6379 |

## 快速开始

```powershell
# 0. 一键启动全部服务（推荐，桌面快捷方式也指向该脚本）
powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1
powershell -ExecutionPolicy Bypass -File scripts\stop-all.ps1

# 冒烟测试（需服务已启动）
node scripts\smoke-test.mjs

# 1. 启动数据库与缓存
docker compose up -d

# 2. 业务后端（Maven 3.9.16 已装在 C:\Users\Administrator\tools\apache-maven-3.9.16）
cd backend; mvn spring-boot:run

# 3. 前端
cd frontend; npm install; npm run dev

# 4. AI 服务
cd ai-service; uv sync; uv run flask --app app run --port 5000

# 5. 演示数据（可选，答辩演示前执行，按 docs/数据 中的真实语料分布写入 4 个演示账号、
#    103 件失物、18 条寻物、5 条认领申请并触发匹配；加 --reset 先清空业务表再灌入）
cd ai-service; uv run python ../scripts/seed_demo.py --reset

# 6. 本地精排模型（可选，约 3GB，从 ModelScope 多线程下载 Qwen2.5-1.5B-Instruct，用于大模型精排对比）
cd ai-service; uv run python download_qwen.py
# 6.1 显卡加速（可选，NVIDIA 显卡且驱动支持 CUDA 13，安装后需在 ai-service/.env 设置 ENABLE_LOCAL_RERANK=1）
cd ai-service; uv pip install --index-url https://download.pytorch.org/whl/cu130 torch

# 7. 匹配效果离线评测（179 件失物、111 条查询，生成 docs/实验数据 下的对比报告与图表，配置本地权重后自动加入大模型精排对比）
cd ai-service; uv run python evaluate_matching.py
```

图片上传保存在 backend/uploads（已忽略），由后端 /uploads/** 提供访问；Vite 开发服务器已代理 /api 与 /uploads 到 8080。
接口安全：CORS 默认仅允许本机 5173 前端来源，可通过环境变量 APP_CORS_ORIGINS 覆盖；登录按用户名每分钟限制 10 次，语义搜索按 IP 每分钟限制 60 次，Redis 不可用时自动跳过限流。

默认账号：MySQL `127.0.0.1:3307`，`root / root123456`，数据库 `lost_found`（宿主机 3306 已被本机 MySQL80 服务占用，所以映射到 3307），Redis `localhost:6379` 无密码。

演示账号（密码均为 `demo1234`）：普通用户 `lin_zhixia`、`chen_yu`、`su_wanting`、`zhou_zhou`，管理员 `night_admin`（演示库已将其角色设为 ADMIN，重新初始化数据库后需执行 `UPDATE sys_user SET role='ADMIN' WHERE username='night_admin'`）。管理员登录后可从右上角菜单进入 `/admin` 管理后台，任何用户可访问 `/status` 工作台查看服务与任务状态。

## 语义匹配流程

寻物描述 -> 结构化抽取 -> 关键词属性精确召回 + 语义向量召回（bge + FAISS）-> 合并去重 -> 大模型精排（Qwen）-> 按匹配度排序返回候选列表。

## 主要功能入口

- 顶部导航为 首页、搜索、发布，右侧为 个人中心、私聊、通知
- 搜索页统一搜索失物和寻物启事，两种内容都走语义匹配，结果展示匹配分和匹配理由，原 /lost-items 与 /seek-posts 列表地址会重定向到搜索页
- 发布下拉提供 我捡到了东西（登记失物）和 我丢了东西（发布寻物）
- 失物详情、寻物详情可直接私信发布者，所有登录用户都能发起，会话按两人唯一建立，聊天页每 3 秒轮询新消息，支持未读角标、已读状态、2000 字实时提示
- 新用户注册后弹出一次新手指引，可从头像菜单重新打开
- 数据库在原有表基础上增加 conversation、message 两张表，认领通过后双方通过站内私聊联系，不再展示手机号
- 本地 Qwen 精排支持显卡加速，本机装有 CUDA 版 PyTorch 并在 ai-service/.env 设置 ENABLE_LOCAL_RERANK=1；没有显卡或未开启时自动走启发式打分，离线评测仍使用本地权重
- 运行时精排采用自适应路由：混合召回前两名归一化分差小于 0.1 时才调用 Qwen 精排，否则保持混合排序并用启发式生成分数与理由。离线 111 条查询上该策略 Top1 98.2%、Hit@5 100%、MRR 0.988，仅 5.4% 查询调用大模型；实测普通搜索约 25 到 40 毫秒，模糊查询约 2 到 3 秒
- 运行时精排默认取 5 条候选、最大输出 256 token，模型漏评的候选回落到启发式打分，理由会按候选真实字段校验，不采信编造或矛盾的颜色、地点、品牌描述
- 自适应路由开关与阈值可通过 ADAPTIVE_RERANK_ENABLED 与 ADAPTIVE_RERANK_MARGIN 调整
