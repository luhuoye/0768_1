"""Optional local AI backend via Ollama HTTP API.

Does NOT ship model weights. User installs Ollama + a small model separately.
All AI output is forced to status=候选.
"""

from __future__ import annotations

import json
import urllib.error
import urllib.request
from dataclasses import dataclass
from typing import Optional


DEFAULT_ENDPOINT = "http://127.0.0.1:11434/api/generate"
DEFAULT_MODEL = "qwen2.5:1.5b"  # small; user may change


SYSTEM_PROMPT = """你是凉山规范彝文（诺苏，iii）翻译助手。
规则：
1. 输出最多3个候选，全部标记「候选」，禁止写「已批准」。
2. 优先借普通话音用规范音节；无法可靠翻译则保留原文并说明。
3. 保留 %s %d %1$s 等占位符，可调整位置不得改编号。
4. 不翻译 Wi-Fi GPS 5G USB NFC APK OTA VPN HTML 等缩写与品牌。
5. SOV；修饰后置。
6. 用简体中文说明策略与风险。
若无把握，明确写「待母语者确认」。
"""


@dataclass
class AIResult:
    ok: bool
    text: str
    model: str = ""
    error: str = ""


def ollama_available(endpoint: str = DEFAULT_ENDPOINT, timeout: float = 1.5) -> bool:
    try:
        # /api/tags is lighter
        url = endpoint.replace("/api/generate", "/api/tags")
        req = urllib.request.Request(url, method="GET")
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status == 200
    except Exception:
        return False


def generate_candidate(
    source: str,
    context: str = "",
    model: str = DEFAULT_MODEL,
    endpoint: str = DEFAULT_ENDPOINT,
    timeout: float = 60.0,
) -> AIResult:
    prompt = (
        f"{SYSTEM_PROMPT}\n\n"
        f"源文：{source}\n语境：{context or '（未指定）'}\n"
        f"请给出候选译法与策略说明。"
    )
    body = json.dumps(
        {
            "model": model,
            "prompt": prompt,
            "stream": False,
            "options": {"temperature": 0.3},
        }
    ).encode("utf-8")
    req = urllib.request.Request(
        endpoint,
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            text = data.get("response") or data.get("message", {}).get("content") or ""
            return AIResult(ok=True, text=text.strip(), model=model)
    except urllib.error.URLError as e:
        return AIResult(ok=False, text="", error=f"Ollama 不可用: {e}")
    except Exception as e:
        return AIResult(ok=False, text="", error=str(e))
