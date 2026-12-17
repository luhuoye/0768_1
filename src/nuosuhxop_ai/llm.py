import json
import requests
from .config import LLAMA_BASE_URL
from .prompts import SYSTEM_PROMPT

class LLMError(RuntimeError):
    pass

class LocalLLM:
    def __init__(self, base_url=LLAMA_BASE_URL, model="Qwen3-8B"):
        self.base_url = base_url.rstrip("/")
        self.model = model

    def health(self):
        try:
            r = requests.get(self.base_url.rsplit("/v1", 1)[0] + "/health", timeout=3)
            return r.ok
        except requests.RequestException:
            return False

    def generate(self, user_text, temperature=0.2):
        payload = {
            "model": self.model,
            "messages": [
                {"role": "system", "content": SYSTEM_PROMPT},
                {"role": "user", "content": user_text}
            ],
            "temperature": temperature,
            "max_tokens": 1800,
            "response_format": {"type": "json_object"}
        }
        try:
            response = requests.post(
                self.base_url + "/chat/completions",
                json=payload, timeout=300
            )
            response.raise_for_status()
            content = response.json()["choices"][0]["message"]["content"]
            content = content.strip()
            if content.startswith("```"):
                content = content.split("\n", 1)[1].rsplit("```", 1)[0]
            return json.loads(content)
        except requests.RequestException as exc:
            raise LLMError(f"无法连接本地模型服务：{exc}") from exc
        except (KeyError, ValueError, json.JSONDecodeError) as exc:
            raise LLMError(f"模型返回内容不是有效 JSON：{exc}") from exc
