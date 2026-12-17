from pathlib import Path
from huggingface_hub import hf_hub_download
from .config import MODEL_DIR, MODEL_REPO, MODEL_FILE, ensure_dirs

def download_default_model(progress_callback=None):
    ensure_dirs()
    path = hf_hub_download(
        repo_id=MODEL_REPO,
        filename=MODEL_FILE,
        local_dir=str(MODEL_DIR),
        resume_download=True
    )
    if progress_callback:
        progress_callback(f"模型已下载：{path}")
    return Path(path)

def find_model():
    p = MODEL_DIR / MODEL_FILE
    return p if p.exists() else None
