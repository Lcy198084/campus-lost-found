"""更新 docs/progress.json 中的工作进度，供前端 /status 工作台实时展示。

用法：
    python scripts/update_progress.py --current "正在运行大模型精排 5/24"
    python scripts/update_progress.py --task "运行大模型精排对比实验" --status doing --note "5/24"
"""

import argparse
import json
from datetime import datetime
from pathlib import Path

PROGRESS = Path(__file__).resolve().parent.parent / "docs" / "progress.json"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--current")
    parser.add_argument("--phase")
    parser.add_argument("--task")
    parser.add_argument("--status", choices=["done", "doing", "todo"])
    parser.add_argument("--note")
    parser.add_argument("--exp-current")
    parser.add_argument("--exp-best")
    args = parser.parse_args()

    data = json.loads(PROGRESS.read_text(encoding="utf-8"))
    data["updatedAt"] = datetime.now().strftime("%Y-%m-%dT%H:%M:%S")
    if args.current is not None:
        data["current"] = args.current
    if args.phase is not None:
        data["phase"] = args.phase
    if args.exp_current is not None:
        data.setdefault("experiment", {})["current"] = args.exp_current
    if args.exp_best is not None:
        data.setdefault("experiment", {})["best"] = args.exp_best
    if args.task:
        for task in data.setdefault("tasks", []):
            if task.get("name") == args.task:
                if args.status:
                    task["status"] = args.status
                if args.note is not None:
                    task["note"] = args.note
                break
        else:
            data["tasks"].append({"name": args.task, "status": args.status or "doing", "note": args.note or ""})
    PROGRESS.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    print("progress updated:", data.get("updatedAt"), data.get("current"))


if __name__ == "__main__":
    main()
