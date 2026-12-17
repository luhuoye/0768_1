# Windows 构建与发布

1. 将整个项目上传到 GitHub 仓库。
2. 打开 Actions。
3. 运行 Build Windows。
4. 下载 Artifacts 中的 portable ZIP 和 Setup EXE。

也可推送 tag：
`git tag v1.0.0`
`git push origin v1.0.0`

Windows 文件属性由 `version_info.txt` 写入 EXE 版本资源。CompanyName 和 LegalCopyright 为“泸沽实验三班”。Windows 的“数字签名/发布者”信任状态需要真实代码签名证书；版本资源不能替代数字签名。

## 模型
应用启动后在“模型与设置”中下载 Qwen3-8B Q4_K_M。下载约 5.03GB，请预留至少 8GB 空间。模型许可和 SHA 信息以 Qwen 上游仓库为准。

## 安装器
GitHub Actions 使用 Inno Setup 生成中文安装器。安装包不包含 5GB 模型文件；模型在用户选择后下载。
