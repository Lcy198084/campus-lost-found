# CLAUDE.md

## 项目

哈尔滨工业大学（威海）软件工程本科毕业设计：基于大模型语义匹配的校园AI失物招领系统。

## 技术栈

- backend：Java 21 + SpringBoot 3 + Maven + MyBatis-Plus 或 Spring Data JPA + MySQL 8 + Redis 7
- frontend：Vue 3 + Vite + Pinia + Vue Router + Element Plus（待定）
- ai-service：Python 3.11（uv 管理）+ Flask + sentence-transformers（bge-m3 或 bge-small-zh）+ faiss-cpu + Qwen（本地 Ollama 或云端 API）
- 存储：MySQL 8（业务数据，Docker 容器映射端口 3307，宿主机 3306 被本机 MySQL80 服务占用），Redis 7（端口 6379，缓存与匹配任务队列）

## 目录与端口

| 目录 | 内容 | 端口 |
|---|---|---|
| backend/ | SpringBoot 业务后端 | 8080 |
| frontend/ | Vue 前端 | 5173 |
| ai-service/ | Flask AI 推理服务 | 5000 |
| docs/ | 毕设材料 | - |

## 常用命令

```powershell
docker compose up -d                          # 启动 MySQL + Redis
cd backend; mvn spring-boot:run               # 业务后端（wrapper 下载不稳，直接用已装的 mvn，已配阿里云镜像）
cd backend; mvn test
cd frontend; npm run dev                      # 前端
cd frontend; npm run build
cd ai-service; uv sync                        # 安装 AI 依赖
cd ai-service; uv run flask --app app run --port 5000
cd ai-service; uv run pytest
```

## 架构约定

- Java 业务后端与 Python AI 后端通过 RESTful API 通信，AI 后端不直接写业务库
- AI 服务接口见 docs/api.md：POST /api/match 语义匹配，POST /api/index/items 同步失物到向量索引
- 匹配任务耗时较长，由 Redis 队列异步解耦，Java 端轮询或订阅结果
- AI 服务已装 ml 依赖（torch CPU、sentence-transformers、faiss-cpu），bge-small-zh-v1.5 已下载到本地缓存；精排后端优先级为 OpenAI 兼容接口(Qwen 云端或 Ollama) > 本地 transformers 权重(ai-service/models/，运行中服务需设置 ENABLE_LOCAL_RERANK=1 才启用，默认启发式) > 启发式降级；离线评测脚本 evaluate_matching.py 会自动使用本地权重
- 数据库结构在 db/schema.sql，已导入容器 MySQL 的 lost_found 库
- 已配置 MCP（用户级）：playwright 浏览器操作、context7 查文档、mysql 直连容器库（3307），Claude Code 重启后生效
- 常用命令权限白名单在 .claude/settings.json
- 统一响应格式 { code, message, data }，错误码全局约定
- 向量模型首次运行会从 Hugging Face 或 ModelScope 下载，可通过 HF_ENDPOINT=https://hf-mirror.com 加速

## 文档写作规范（毕设材料必须遵守）

- 不用引号（双引号、单引号等）
- 不用分号
- 不用破折号（——、—、–）
- 不用比喻或华丽说法，用平实表述
- 日期写成 2026年10月30日 格式，不用点分格式
- 开题与中期报告约 12 页，图文并茂

## 注意事项

- 不要提交 .env 和本地数据文件
- AI 服务的模型权重和向量索引缓存放在 ai-service/data/ 下（不提交）
- 修改接口时同步更新 docs/ 中的接口说明
