"""下载本地精排模型 Qwen/Qwen2.5-1.5B-Instruct 到 models/qwen2.5-1.5b-instruct。

国内网络从 hf-mirror 单连接下载大文件速度很慢，这里改用 ModelScope 镜像，
对大文件 model.safetensors 采用多线程分块断点续传下载，最后合并为完整权重。

用法：
    cd ai-service
    uv run python download_qwen.py
"""

import shutil
import sys
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import requests

MODEL_ID = "Qwen/Qwen2.5-1.5B-Instruct"
TARGET = Path(__file__).resolve().parent / "models" / "qwen2.5-1.5b-instruct"
BASE = "https://modelscope.cn"
FILE_LIST_API = f"{BASE}/api/v1/models/{MODEL_ID}/repo/files?Revision=master&Root="
RESOLVE_URL = f"{BASE}/models/{MODEL_ID}/resolve/master/"
SMALL_FILES = ["config.json", "generation_config.json", "tokenizer.json", "tokenizer_config.json", "vocab.json", "merges.txt"]
BIG_FILE = "model.safetensors"
CHUNK_SIZE = 64 * 1024 * 1024
WORKERS = 16

_print_lock = threading.Lock()


def log(msg: str):
    with _print_lock:
        print(f"[{time.strftime('%H:%M:%S')}] {msg}", flush=True)


def fetch_remote_sizes() -> dict[str, int]:
    resp = requests.get(FILE_LIST_API, timeout=20)
    resp.raise_for_status()
    files = resp.json()["Data"]["Files"]
    return {f["Path"]: int(f["Size"]) for f in files}


def download_small(name: str, size: int):
    path = TARGET / name
    if path.exists() and path.stat().st_size == size:
        return
    url = RESOLVE_URL + name
    for attempt in range(3):
        try:
            resp = requests.get(url, timeout=60)
            resp.raise_for_status()
            path.write_bytes(resp.content)
            log(f"小文件完成 {name} ({size} B)")
            return
        except Exception as exc:  # noqa: BLE001
            log(f"小文件 {name} 第 {attempt + 1} 次失败: {exc}")
            time.sleep(2)
    raise RuntimeError(f"下载小文件失败: {name}")


def download_chunk(url: str, part_path: Path, start: int, end: int):
    expect = end - start + 1
    if part_path.exists() and part_path.stat().st_size == expect:
        return part_path
    headers = {"Range": f"bytes={start}-{end}"}
    for attempt in range(4):
        try:
            with requests.get(url, headers=headers, stream=True, timeout=60) as resp:
                resp.raise_for_status()
                tmp = part_path.with_suffix(".tmp")
                with open(tmp, "wb") as f:
                    for block in resp.iter_content(1024 * 1024):
                        if block:
                            f.write(block)
                got = tmp.stat().st_size
                if got != expect:
                    raise IOError(f"chunk size {got} != {expect}")
                tmp.replace(part_path)
                return part_path
        except Exception as exc:  # noqa: BLE001
            log(f"分块 {part_path.name} 第 {attempt + 1} 次失败: {exc}")
            time.sleep(2)
    raise RuntimeError(f"分块下载失败: {part_path.name}")


def download_big(total_size: int):
    final_path = TARGET / BIG_FILE
    if final_path.exists() and final_path.stat().st_size == total_size:
        log("model.safetensors 已存在且大小正确，跳过下载")
        return
    # 清理旧的无效文件
    for stale in TARGET.glob("*.incomplete"):
        stale.unlink(missing_ok=True)
    lock = TARGET / "model.safetensors.lock"
    if lock.exists():
        lock.unlink(missing_ok=True)

    parts_dir = TARGET / ".parts"
    parts_dir.mkdir(exist_ok=True)
    url = RESOLVE_URL + BIG_FILE
    chunks = []
    idx = 0
    start = 0
    while start < total_size:
        end = min(start + CHUNK_SIZE - 1, total_size - 1)
        chunks.append((idx, start, end))
        idx += 1
        start = end + 1
    log(f"开始下载 {BIG_FILE}，共 {total_size / 1024 / 1024:.0f} MB，分 {len(chunks)} 块，{WORKERS} 线程")

    done = 0
    begin = time.time()
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        futures = {
            pool.submit(download_chunk, url, parts_dir / f"chunk_{i:04d}.part", s, e): i
            for i, s, e in chunks
        }
        for fut in as_completed(futures):
            fut.result()
            done += 1
            downloaded = sum(p.stat().st_size for p in parts_dir.glob("chunk_*.part"))
            elapsed = max(time.time() - begin, 0.001)
            log(
                f"进度 {done}/{len(chunks)} 块，已完成 {downloaded / 1024 / 1024:.0f} MB，"
                f"平均 {downloaded / 1024 / 1024 / elapsed:.1f} MB/s"
            )

    # 合并分块
    log("下载完成，开始合并分块…")
    with open(final_path, "wb") as out:
        for i, _, _ in chunks:
            with open(parts_dir / f"chunk_{i:04d}.part", "rb") as src:
                shutil.copyfileobj(src, out, length=8 * 1024 * 1024)
    shutil.rmtree(parts_dir, ignore_errors=True)
    assert final_path.stat().st_size == total_size
    log(f"合并完成：{final_path} ({total_size / 1024 / 1024:.0f} MB)")


def main():
    TARGET.mkdir(parents=True, exist_ok=True)
    sizes = fetch_remote_sizes()
    if BIG_FILE not in sizes:
        raise RuntimeError("模型仓库中没有找到 model.safetensors")
    for name in SMALL_FILES:
        if name in sizes:
            download_small(name, sizes[name])
    download_big(sizes[BIG_FILE])
    log("Qwen2.5-1.5B-Instruct 本地权重下载完成")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:  # noqa: BLE001
        print("DOWNLOAD FAILED:", exc, file=sys.stderr)
        sys.exit(1)
