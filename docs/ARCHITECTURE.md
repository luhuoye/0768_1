# 技术架构

## 当前 1.0.0 实现范围
- PySide6 Windows UI
- SQLite 本地术语/语料/翻译库
- Hugging Face 模型下载
- llama.cpp OpenAI-compatible API 调用
- XML strings 资源导入和导出
- Unicode Yi syllable block 检查

## 模型部署
模型文件单独下载到 `%LOCALAPPDATA%/nuosuhxop AI/泸沽实验三班/models`。建议 8B Q4_K_M，约 5.03GB。推理服务需安装 llama.cpp；可通过 `winget install ggml.llamacpp` 安装。建议 16GB 以上内存，显卡可提升速度。

## 数据治理
每条术语需记录来源、类型、构词解释、置信度和状态。AI 自动生成词条直接写入 active，但必须标记 AI 来源。后续版本增加版本回滚、术语冲突检测、批量审查和审计报表。

## Android
Android 资源目录示例为 `values-b+ii+CN`，但实际集成必须按目标 AOSP 分支、APK 模块、locale 数据和资源 overlay 结构验证。导出 XML 不是刷机包，不会直接修改 Pixel 设备。
