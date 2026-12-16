from pathlib import Path
import sys

PARTS = ["engenu.zip.00", "engenu.zip.01", "engenu.zip.02"]

def main():
    folder = Path(__file__).resolve().parents[1] / "assets" / "fonts" / "engenu_parts"
    missing = [name for name in PARTS if not (folder / name).is_file()]
    if missing:
        print("缺少字体分卷：" + "、".join(missing))
        print("请将三个原始分卷放入：" + str(folder))
        return 2
    output = folder / "engenu.zip"
    with output.open("wb") as out:
        for name in PARTS:
            with (folder / name).open("rb") as part:
                while True:
                    block = part.read(1024 * 1024)
                    if not block:
                        break
                    out.write(block)
    print("已合并为：" + str(output))
    print("原始分卷未删除或修改。")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
