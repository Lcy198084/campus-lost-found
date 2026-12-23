import os

from dotenv import load_dotenv

load_dotenv()

# 模型下载加速，.env 中可覆盖
os.environ.setdefault("HF_ENDPOINT", "https://hf-mirror.com")

# 语义向量模型
EMBED_MODEL = os.getenv("EMBED_MODEL", "BAAI/bge-small-zh-v1.5")

# 大模型精排，OpenAI 兼容接口。本地 Ollama 填 http://localhost:11434/v1
QWEN_BASE_URL = os.getenv("QWEN_BASE_URL", "")
QWEN_API_KEY = os.getenv("QWEN_API_KEY", "")
QWEN_MODEL = os.getenv("QWEN_MODEL", "qwen-plus")
QWEN_TIMEOUT = int(os.getenv("QWEN_TIMEOUT", "30"))

# 两阶段参数
SEMANTIC_TOP_K = int(os.getenv("SEMANTIC_TOP_K", "20"))
KEYWORD_TOP_K = int(os.getenv("KEYWORD_TOP_K", "20"))
RERANK_TOP_K = int(os.getenv("RERANK_TOP_K", "10"))
