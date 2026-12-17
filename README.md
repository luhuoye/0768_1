# nuosu-aosp-i18n

**凉山规范彝文（诺苏，Nuosu，ISO 639-3: `iii`）AOSP 术语底座 + 受控翻译桌面工具**

本仓库同时提供：

1. **语言底座**：语法规范、校验规则、术语种子、纠错台账、版权口径
2. **Windows 可用桌面软件**：离线术语检索 + 受控翻译报告（不自动批准、不凭空造彝文）
3. **GitHub CI**：术语冲突与占位符/字符检查

> AI 与规则引擎输出一律为**候选**。正式进入 AOSP / 发行资源前必须经母语者与专业人员审核。

---

## 快速开始（Windows）

```bat
git clone <本仓库URL> nuosu-aosp-i18n
cd nuosu-aosp-i18n
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
python app/main.py
```

CLI：

```bat
python app/cli.py 设置 --context "Settings app title"
python app/cli.py Wi-Fi
python app/cli.py 权限 --search
```

运行测试：

```bat
python app/tests/test_kb.py
python validation/check_term_consistency.py
```

---

## 仓库结构

```
nuosu-aosp-i18n/
├── grammar/                 # 语法与 UI 规范
├── lexicon/                 # 音节表种子
├── terminology/             # 术语候选 CSV
├── validation/              # 校验脚本
├── prompts/                 # 翻译系统提示词
├── assets/nuosu_kb/         # 可内置离线知识库
├── assets/raw/              # 仅本地参考（不进发行包）
├── app/                     # 桌面软件 (Python + customtkinter)
│   ├── main.py              # GUI 入口
│   ├── cli.py
│   ├── core/                # KB + 受控翻译引擎
│   ├── ui/
│   └── tests/
├── .github/workflows/       # CI
├── errors.tsv
├── sources_manifest.tsv
├── LICENSES.md
└── requirements.txt
```

---

## 软件行为说明（重要）

| 行为 | 说明 |
|------|------|
| 术语命中已批准且有 target | 直接采用 |
| 无批准译法 | **不生成彝文字形**，输出待母语者提供 + 策略建议 |
| Wi-Fi / GPS 等 | 保留原文 |
| 占位符 | 检查一致性，禁止增删改编号 |
| 状态 | 引擎**永不**把新词标为已批准 |

这是刻意设计，符合任务书「AI 生成是候选方案，不是规范词」。

---

## 内置知识库与版权

- **可内置**：结构化 TSV/YAML、自整理术语、语法规则、Unicode 范围事实、纠错表
- **不可内置发行**：有版权语法书整本 PDF、网盘包、未审核翻译器结果
- 详见 `LICENSES.md` 与 `sources_manifest.tsv`

可选本地大模型（未默认依赖）：可在 translator 中扩展 Ollama / llama.cpp；任何模型输出仍必须标「候选」。

---

## AOSP 接入提示

- 语言码：`iii`；资源目录建议 `values-b+iii`
- 字体：Noto Sans Yi + fonts.xml fallback
- 仅将**已批准**术语写入正式 `strings.xml`

---

## 贡献与审核流

1. 在 `terminology/*.csv` 增补候选（status=候选）
2. 母语者审核 → 改为「已批准」并填写 target_term、strategy、context
3. CI 检查冲突与占位符
4. 版本号递增，写变更说明

---

## 许可证

- 本仓库原创代码与自整理结构化数据：MIT（见 LICENSE）
- Unicode 数据：遵循 Unicode License
- 第三方语法书：仅借鉴规则，不随软件再分发原文

**版本**：底座 + 软件骨架 v0.1（2026-12-17）


## 本地 AI

见 `app/AI.md`。使用 `python app/cli.py 词 --ai` 在 Ollama 可用时附加候选。
