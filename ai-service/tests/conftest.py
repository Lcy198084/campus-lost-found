import os

# 测试统一走轻量路径，不加载本地大模型
os.environ["ENABLE_LOCAL_RERANK"] = "0"
