"""Desktop UI for Nuosu AOSP controlled translator (customtkinter)."""

from __future__ import annotations

import sys
from pathlib import Path

# Ensure project root on path
ROOT = Path(__file__).resolve().parents[2]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

try:
    import customtkinter as ctk
except ImportError:
    print("请先安装: pip install customtkinter")
    raise

from app.core import load_kb, ControlledTranslator


class App(ctk.CTk):
    def __init__(self) -> None:
        super().__init__()
        self.title("凉山规范彝文 AOSP 受控翻译工具 v0.1")
        self.geometry("960x720")
        ctk.set_appearance_mode("System")
        ctk.set_default_color_theme("blue")

        self.kb = load_kb(ROOT)
        self.translator = ControlledTranslator(self.kb)

        self._build()

    def _build(self) -> None:
        header = ctk.CTkLabel(
            self,
            text="Nuosu (iii) · 术语优先 · 禁止自动批准 · 离线知识库",
            font=ctk.CTkFont(size=16, weight="bold"),
        )
        header.pack(pady=(12, 4))

        info = ctk.CTkLabel(
            self,
            text=f"已加载术语 {len(self.kb.terms)} 条 | 规则与纠错库已就绪",
            font=ctk.CTkFont(size=12),
        )
        info.pack(pady=(0, 8))

        form = ctk.CTkFrame(self)
        form.pack(fill="x", padx=16, pady=4)

        ctk.CTkLabel(form, text="源文（中文/英文）").grid(row=0, column=0, sticky="w", padx=8, pady=4)
        self.source_entry = ctk.CTkEntry(form, width=700)
        self.source_entry.grid(row=0, column=1, padx=8, pady=4)

        ctk.CTkLabel(form, text="语境 context").grid(row=1, column=0, sticky="w", padx=8, pady=4)
        self.context_entry = ctk.CTkEntry(form, width=700)
        self.context_entry.grid(row=1, column=1, padx=8, pady=4)

        ctk.CTkLabel(form, text="资源路径").grid(row=2, column=0, sticky="w", padx=8, pady=4)
        self.path_entry = ctk.CTkEntry(form, width=700)
        self.path_entry.grid(row=2, column=1, padx=8, pady=4)

        btn_row = ctk.CTkFrame(self)
        btn_row.pack(fill="x", padx=16, pady=8)
        ctk.CTkButton(btn_row, text="受控翻译", command=self.on_translate).pack(side="left", padx=4)
        ctk.CTkButton(btn_row, text="术语搜索", command=self.on_search).pack(side="left", padx=4)
        ctk.CTkButton(btn_row, text="清空", command=self.on_clear).pack(side="left", padx=4)

        ctk.CTkLabel(self, text="输出报告（可复制）").pack(anchor="w", padx=16)
        self.output = ctk.CTkTextbox(self, width=920, height=420, font=ctk.CTkFont(family="Consolas", size=13))
        self.output.pack(fill="both", expand=True, padx=16, pady=(4, 16))

        footer = ctk.CTkLabel(
            self,
            text="AI/规则输出均为候选。正式资源仅允许「已批准」术语。详见 LICENSES.md 与任务书。",
            font=ctk.CTkFont(size=11),
            text_color="gray",
        )
        footer.pack(pady=(0, 8))

    def on_translate(self) -> None:
        source = self.source_entry.get().strip()
        if not source:
            self._set_output("请输入源文。")
            return
        result = self.translator.translate(
            source=source,
            context=self.context_entry.get().strip(),
            resource_path=self.path_entry.get().strip(),
        )
        report = result.format_report()
        if result.notes:
            report += f"\n\n引擎说明：{result.notes}"
        self._set_output(report)

    def on_search(self) -> None:
        q = self.source_entry.get().strip() or self.context_entry.get().strip()
        if not q:
            self._set_output("请输入关键词进行术语搜索。")
            return
        hits = self.kb.search(q, limit=30)
        if not hits:
            self._set_output(f"未找到与「{q}」相关的术语。")
            return
        lines = [f"搜索「{q}」共 {len(hits)} 条：\n"]
        for t in hits:
            lines.append(
                f"[{t.term_id}] {t.source_term} → {t.target_term or '（空）'} | "
                f"{t.status} | domain={t.domain} | ctx={t.context}"
            )
        self._set_output("\n".join(lines))

    def on_clear(self) -> None:
        self.source_entry.delete(0, "end")
        self.context_entry.delete(0, "end")
        self.path_entry.delete(0, "end")
        self._set_output("")

    def _set_output(self, text: str) -> None:
        self.output.delete("1.0", "end")
        self.output.insert("1.0", text)


def run() -> None:
    app = App()
    app.mainloop()


if __name__ == "__main__":
    run()
