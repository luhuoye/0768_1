# PyInstaller spec: Windows x64 onedir build
from PyInstaller.utils.hooks import collect_submodules
hiddenimports = collect_submodules("huggingface_hub")
a = Analysis(
    ["src/nuosuhxop_ai/__main__.py"],
    pathex=["."],
    binaries=[],
    datas=[("version_info.txt", ".")],
    hiddenimports=hiddenimports,
    hookspath=[],
    hooksconfig={},
    runtime_hooks=[],
    excludes=["tkinter"],
    noarchive=False,
)
pyz = PYZ(a.pure)
exe = EXE(
    pyz, a.scripts, [], exclude_binaries=True,
    name="nuosuhxop-ai",
    debug=False, bootloader_ignore_signals=False,
    strip=False, upx=False, console=False,
    version="version_info.txt",
    uac_admin=False,
)
coll = COLLECT(exe, a.binaries, a.datas, strip=False, upx=False, name="nuosuhxop-ai")
