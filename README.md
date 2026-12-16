# ꏀꁱꂷ (shytbburma) 1.0.0

标准古彝文前版本书写软件

## 软件模块
- Part A：共用绘画内核（田字格、参考虚影、铅笔、直线、矩形、椭圆、撤销/重做、JSON保存）。
- Part B：古彝文整字描摹、工程管理与基础TTF导出；Part C：后续扩展AI笔画候选拆分和组装。


## 构建与运行

- 目标：Windows x64。
- 开发环境：Python 3.11+、PySide6。
- 本地开发：`pip install -r requirements.txt`，然后运行 `python src/main/python/main.py`。
- Windows 打包：运行 `build.bat`。
- GitHub：推送代码后，在 Actions 中运行 Windows 构建并下载 Artifact。
- 最终 EXE 使用 PyInstaller `--onefile --windowed`，Python 运行时及依赖随 EXE 打包。

注意：Part A 已提供可运行的基础画布实现；高级贝塞尔节点编辑、完整对象捕捉、极轴、自动平滑、字体轮廓修复和完整练习素材库属于后续迭代。Windows 7 与 Python 3.11/PySide6 的兼容性不能保证；本版本默认以 Windows 10/11 为主构建目标，Win7 需要单独的旧运行时适配构建。


## Windows 版本资源信息
- FileDescription: 标准古彝文前版本书写软件
- FileVersion: 1.0.0
- ProductName: shytbburma
- ProductVersion: 1.0.0
- LegalCopyright: 泸沽实验三班
- Language: 简体中文


## 古彝文字体分卷文件存放位置

字体分卷统一放在 `assets/fonts/engenu_parts/`：
- `engenu.zip.00`
- `engenu.zip.01`
- `engenu.zip.02`

该目录及以上三个文件名不会被 `.gitignore` 排除。请把真实分卷文件放入目录后再提交 GitHub。当前源码包仅包含目录和说明文件，不包含未提供的分卷本体。
