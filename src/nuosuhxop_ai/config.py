from pathlib import Path
from platformdirs import user_data_dir

APP_NAME = "nuosuhxop AI"
APP_AUTHOR = "泸沽实验三班"
DATA_DIR = Path(user_data_dir(APP_NAME, APP_AUTHOR))
MODEL_DIR = DATA_DIR / "models"
CORPUS_DIR = DATA_DIR / "corpus"
DB_PATH = DATA_DIR / "nuosu_terms.sqlite3"
SETTINGS_PATH = DATA_DIR / "settings.json"
MODEL_REPO = "Qwen/Qwen3-8B-GGUF"
MODEL_FILE = "Qwen3-8B-Q4_K_M.gguf"
MODEL_URL = f"https://huggingface.co/{MODEL_REPO}/resolve/main/{MODEL_FILE}"
LLAMA_BASE_URL = "http://127.0.0.1:8080/v1"
LOCALE = "ii-CN"
UNICODE_START = 0xA000
UNICODE_END = 0xA48F

def ensure_dirs():
    for path in (DATA_DIR, MODEL_DIR, CORPUS_DIR):
        path.mkdir(parents=True, exist_ok=True)
