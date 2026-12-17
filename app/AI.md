# 本地 AI 接入说明

本软件**不内置大模型权重**（体积与许可原因）。

## 推荐方式：Ollama

1. 安装 [Ollama](https://ollama.com)（Windows 有安装包）
2. 拉取小模型，例如：
   ```
   ollama pull qwen2.5:1.5b
   ```
   或 `qwen2.5:3b` / `llama3.2:1b` 等轻量模型
3. 保持 Ollama 服务运行（默认 http://127.0.0.1:11434）
4. CLI：
   ```
   python app/cli.py 设置 --context Settings --ai
   ```
5. 所有 AI 输出在报告中标记为**候选**，必须经母语者审核

## 为何不默认打包 GGUF

- 7B 模型通常 >4GB，不适合默认 GitHub 发行包
- 模型许可证与本仓库 MIT 需分别遵守
- 用户可自行将 GGUF 放到 `models/`（已在 .gitignore）并扩展 `ai_backend.py`

## 无 AI 时

规则引擎 + 术语库 + 核心词汇仍完全离线可用。
