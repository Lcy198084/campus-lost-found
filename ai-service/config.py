import os
from pathlib import Path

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

# 本地 transformers 方式运行的 Qwen 权重目录，存在时自动启用，优先于启发式降级
LOCAL_QWEN_PATH = os.getenv(
    "LOCAL_QWEN_PATH", str(Path(__file__).resolve().parent / "models" / "qwen2.5-1.5b-instruct")
)

# 是否在运行中的 AI 服务里启用本地 Qwen 精排（有 CUDA 显卡时约 1 到 3 秒，纯 CPU 很慢默认关闭走启发式；
# 离线评测脚本会直接使用 models 下的本地权重）
ENABLE_LOCAL_RERANK = os.getenv("ENABLE_LOCAL_RERANK", "0") == "1"

# 两阶段参数
SEMANTIC_TOP_K = int(os.getenv("SEMANTIC_TOP_K", "20"))
KEYWORD_TOP_K = int(os.getenv("KEYWORD_TOP_K", "20"))
RERANK_TOP_K = int(os.getenv("RERANK_TOP_K", "10"))
# 运行时接口精排候选数与最大输出 token，控制在 5 条和 192 以内可把显卡单次耗时压到 3 秒左右
RUNTIME_RERANK_TOP_K = int(os.getenv("RUNTIME_RERANK_TOP_K", "5"))
RERANK_MAX_NEW_TOKENS = int(os.getenv("RERANK_MAX_NEW_TOKENS", "256"))
# 自适应精排：混合召回前两名归一化分差小于阈值时才调用大模型，否则保持混合排序
ADAPTIVE_RERANK_ENABLED = os.getenv("ADAPTIVE_RERANK_ENABLED", "1") == "1"
ADAPTIVE_RERANK_MARGIN = float(os.getenv("ADAPTIVE_RERANK_MARGIN", "0.1"))
