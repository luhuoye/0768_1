import io
import os
import subprocess
import zipfile
from pathlib import Path
import requests
from .config import DATA_DIR, ensure_dirs

REPO_API = "https://api.github.com/repos/ggml-org/llama.cpp/releases/latest"

def install_latest_cpu_runtime():
    ensure_dirs()
    response = requests.get(REPO_API, timeout=30, headers={"Accept":"application/vnd.github+json"})
    response.raise_for_status()
    release = response.json()
    assets = release.get("assets", [])
    candidates = [
        a for a in assets
        if a.get("name", "").lower().endswith(".zip")
        and "win" in a.get("name", "").lower()
        and "x64" in a.get("name", "").lower()
        and "cpu" in a.get("name", "").lower()
    ]
    if not candidates:
        candidates = [
            a for a in assets
            if a.get("name", "").lower().endswith(".zip")
            and "win" in a.get("name", "").lower()
            and "x64" in a.get("name", "").lower()
            and "cuda" not in a.get("name", "").lower()
        ]
    if not candidates:
        raise RuntimeError("未能在 llama.cpp 最新发布中找到 Windows x64 CPU 压缩包。请从官方发布页手动下载。")
    asset = sorted(candidates, key=lambda x: ("cpu" not in x["name"].lower(), -x.get("size", 0)))[0]
    target = DATA_DIR / "runtime" / "llama.cpp"
    target.mkdir(parents=True, exist_ok=True)
    r = requests.get(asset["browser_download_url"], stream=True, timeout=(30, 600))
    r.raise_for_status()
    buffer = io.BytesIO()
    for chunk in r.iter_content(chunk_size=1024 * 1024):
        if chunk:
            buffer.write(chunk)
    buffer.seek(0)
    with zipfile.ZipFile(buffer) as archive:
        archive.extractall(target)
    server = find_llama_server()
    if not server:
        raise RuntimeError("运行时已解压，但没有找到 llama-server.exe。请检查官方发布包结构。")
    return server

def find_llama_server():
    base = DATA_DIR / "runtime" / "llama.cpp"
    if not base.exists():
        return None
    matches = list(base.rglob("llama-server.exe"))
    return matches[0] if matches else None

def start_server(model_path, port=8080):
    server = find_llama_server()
    if not server:
        raise RuntimeError("尚未安装 llama.cpp 运行时。")
    if not Path(model_path).exists():
        raise RuntimeError("尚未下载 Qwen 模型。")
    creationflags = getattr(subprocess, "CREATE_NO_WINDOW", 0)
    log_path = DATA_DIR / "llama-server.log"
    log = open(log_path, "ab")
    process = subprocess.Popen(
        [str(server), "-m", str(model_path), "--host", "127.0.0.1",
         "--port", str(port), "--ctx-size", "8192", "--n-gpu-layers", "0"],
        cwd=str(server.parent), stdout=log, stderr=subprocess.STDOUT,
        creationflags=creationflags
    )
    return process.pid
