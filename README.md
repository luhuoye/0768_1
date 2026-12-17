# ꆈꌠꉙ AI / nuosuhxop AI 1.0.0

从 Android 17 开始，建设现代彝语技术语言体系。

发布者：泸沽实验三班  
产品名称：nuosuhxop AI  
版本：1.0.0  
目标平台：Windows 10/11 x64

## 重要说明

这是可构建的 Windows 桌面软件源代码项目。GitHub Actions 在 Windows runner 上编译并生成安装程序。Python、PySide6、HTTP、数据库等应用运行依赖由 PyInstaller 打包；大语言模型约 5GB，不能合理地塞进 GitHub 源代码 ZIP，因此通过软件内的“下载模型”功能下载到本地。模型下载后可以离线使用（需要本地 llama.cpp 推理服务）。

本版本提供：
- Windows 桌面工作台（翻译、术语、语料、Android XML 导出）
- SQLite 本地术语库
- Qwen3-8B GGUF 模型下载管理
- llama.cpp 本地 OpenAI 兼容接口
- 彝文 Unicode 字符范围检查
- Android strings.xml 批量导入、翻译、导出
- GitHub Actions 自动构建 Windows EXE 和安装程序

**语言质量声明：** Qwen3 是通用基础模型，并非已经训练完成的诺苏语专用模型。首次使用必须用真实诺苏语词典、语料和语言专家验证。自动生成的新词会自动写入本地词库，同时记录“AI 自动生成”来源和构词说明；自动入库不代表已获得语言学认证。

## 快速开始（开发者）

1. 安装 Windows 10/11 x64 和 Python 3.11。
2. 双击 `scripts\dev_setup.bat`。
3. 双击 `scripts\run_dev.bat`。
4. 在“模型与设置”页下载 Qwen3-8B Q4_K_M（约 5.03GB）。
5. 在“模型与设置”中点击“下载并安装 llama.cpp CPU 运行时”（从官方 GitHub Releases 获取 Windows x64 包）
6. 启动本地服务（软件内也可启动）：
   `llama-server.exe -m "<模型路径>" --host 127.0.0.1 --port 8080`
7. 在软件中选择本地模型服务并开始翻译。

如果 winget 包 ID 在目标电脑不可用，请从 llama.cpp 官方发布渠道安装 Windows 版本，并将 `llama-server.exe` 放入 PATH。

## 模型资源

默认模型：
- 仓库：`Qwen/Qwen3-8B-GGUF`
- 文件：`Qwen3-8B-Q4_K_M.gguf`
- 量化文件约 5.03GB
- 许可：Apache-2.0（以模型仓库随附许可证为准）

下载地址和 SHA-256 由模型仓库维护；软件使用 Hugging Face Hub 下载并支持断点缓存。模型文件不提交到 Git。

## 语料资源政策

软件内置规范彝文 Unicode 范围校验和资源来源目录。可研究：
- https://github.com/NiceAsiv/nuosu-corpus

该语料项目对不同来源标注了不同许可和用途；部分词典标注为私人研究/许可未核实，部分 benchmark 仅用于评测。**本软件不会未经许可自动抓取或训练所有语料**。请逐项核实数据许可、来源、方言、文字编码和训练用途。可在“语料管理”中导入已获合法使用权的 UTF-8 TXT/CSV/JSONL 文件。

## GitHub Actions

推送 tag `v1.0.0` 或在 Actions 页面手动运行 `Build Windows`，会生成：
- `nuosuhxop-ai-windows-x64.zip`
- `nuosuhxop-ai-setup-1.0.0.exe`

构建产物在 Actions 的 Artifacts 中下载。GitHub Actions 只负责 Windows 构建，不会自动把约 5GB 模型塞入安装包。

## Windows 文件详细信息

EXE 版本资源设置：
- 文件说明：从Android 17开始，建设现代彝语技术语言体系。
- 文件版本：1.0.0
- 产品名称：nuosuhxop AI
- 产品版本：1.0.0
- 版权：泸沽实验三班
- 公司/发布者字段：泸沽实验三班
- 语言：简体中文（中文-中国，语言资源标识 2052）

Windows“详细信息”页中的“发布者”通常由数字签名证书显示。版本资源的 CompanyName/LegalCopyright 显示“泸沽实验三班”，但未提供代码签名证书，因此 Windows 可能仍显示“未知发布者”。若要显示受信任发布者，需要购买或申请代码签名证书并签署安装程序。

## 许可与第三方资源

本项目代码版权归泸沽实验三班。第三方模型、语料和运行时遵循各自许可证；详见 `THIRD_PARTY_NOTICES.md`。不要将未获授权的语料、字体或模型重新分发。
