import sys, json, csv
from pathlib import Path
from PySide6.QtWidgets import (
 QApplication, QMainWindow, QWidget, QVBoxLayout, QHBoxLayout, QLabel,
 QPushButton, QTabWidget, QTextEdit, QLineEdit, QTableWidget, QTableWidgetItem,
 QMessageBox, QFileDialog, QComboBox, QFormLayout, QProgressBar
)
from PySide6.QtCore import Qt, QThread, Signal
from PySide6.QtGui import QFontMetrics
from .database import Database
from .llm import LocalLLM, LLMError
from .resources import download_default_model, find_model
from .runtime import install_latest_cpu_runtime, find_llama_server, start_server
from .config import SETTINGS_PATH, LLAMA_BASE_URL, ensure_dirs
from .linguistics import validate_nuosu_text
from .android_xml import read_strings_xml, write_strings_xml

class Worker(QThread):
    done = Signal(object)
    failed = Signal(str)
    def __init__(self, fn):
        super().__init__()
        self.fn = fn
    def run(self):
        try: self.done.emit(self.fn())
        except Exception as e: self.failed.emit(str(e))

class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        ensure_dirs()
        self.db = Database()
        self.settings = self.load_settings()
        self.llm = LocalLLM(self.settings.get("base_url", LLAMA_BASE_URL))
        self.setWindowTitle("ꆈꌠꉙ AI 1.0.0")
        self.resize(1180, 780)
        tabs = QTabWidget()
        tabs.addTab(self.translation_tab(), "智能翻译")
        tabs.addTab(self.terms_tab(), "术语词库")
        tabs.addTab(self.corpus_tab(), "语料管理")
        tabs.addTab(self.android_tab(), "Android 17")
        tabs.addTab(self.settings_tab(), "模型与设置")
        self.setCentralWidget(tabs)
        self.statusBar().showMessage("就绪｜凉山规范彝文（诺苏语）")
        self.refresh_terms()

    def load_settings(self):
        try: return json.loads(SETTINGS_PATH.read_text("utf-8"))
        except Exception: return {"base_url": LLAMA_BASE_URL}

    def save_settings(self):
        self.settings["base_url"] = self.endpoint.text().strip()
        SETTINGS_PATH.write_text(json.dumps(self.settings, ensure_ascii=False, indent=2), "utf-8")
        self.llm = LocalLLM(self.settings["base_url"])
        QMessageBox.information(self, "设置", "设置已保存。")

    def translation_tab(self):
        w = QWidget(); lay = QVBoxLayout(w)
        lay.addWidget(QLabel("中文 / 彝文智能翻译"))
        self.direction = QComboBox(); self.direction.addItems(["中文 → 凉山规范彝文", "凉山规范彝文 → 中文"])
        lay.addWidget(self.direction)
        self.source = QTextEdit(); self.source.setPlaceholderText("输入中文或规范彝文……")
        lay.addWidget(self.source, 2)
        row = QHBoxLayout()
        self.translate_btn = QPushButton("AI 翻译并自动入库")
        self.translate_btn.clicked.connect(self.translate)
        row.addWidget(self.translate_btn)
        check = QPushButton("检查彝文 Unicode"); check.clicked.connect(self.check_unicode); row.addWidget(check)
        lay.addLayout(row)
        self.result = QTextEdit(); self.result.setReadOnly(True); self.result.setPlaceholderText("翻译结果、构词解释和词根依据")
        lay.addWidget(self.result, 2)
        return w

    def check_unicode(self):
        data = validate_nuosu_text(self.result.toPlainText())
        QMessageBox.information(self, "Unicode 检查", f"规范彝文字符数：{data['yi_count']}\n有效：{data['valid']}\n{data['note']}")

    def translate(self):
        text = self.source.toPlainText().strip()
        if not text:
            QMessageBox.warning(self, "提示", "请先输入需要翻译的内容。"); return
        direction = self.direction.currentText()
        prompt = f"翻译方向：{direction}\n输入内容：\n{text}\n请按系统 JSON 规范输出，并解释术语构词依据。"
        self.translate_btn.setEnabled(False); self.statusBar().showMessage("AI 正在处理……")
        self.worker = Worker(lambda: self.llm.generate(prompt))
        self.worker.done.connect(self.on_translation)
        self.worker.failed.connect(self.on_error)
        self.worker.finished.connect(lambda: self.translate_btn.setEnabled(True))
        self.worker.start()

    def on_translation(self, data):
        self.result.setPlainText(json.dumps(data, ensure_ascii=False, indent=2))
        direction = self.direction.currentText()
        self.db.add_translation(self.source.toPlainText(), data.get("translation",""), direction, data.get("explanation",""))
        # User-approved policy: AI-generated terms are inserted automatically, with provenance retained.
        for term in data.get("terms", []):
            if term.get("chinese") and term.get("nuosu"):
                term["source"] = "AI 自动生成；需后续语言学验证"
                term["status"] = "active"
                self.db.add_term(term)
        self.refresh_terms()
        self.statusBar().showMessage("翻译完成；候选术语已自动写入本地词库。")

    def on_error(self, message):
        QMessageBox.critical(self, "处理失败", message)
        self.statusBar().showMessage("处理失败")

    def terms_tab(self):
        w = QWidget(); lay = QVBoxLayout(w)
        row = QHBoxLayout()
        self.term_search = QLineEdit(); self.term_search.setPlaceholderText("搜索中文或彝文")
        btn = QPushButton("搜索"); btn.clicked.connect(self.refresh_terms)
        export = QPushButton("导出 CSV"); export.clicked.connect(self.export_terms)
        row.addWidget(self.term_search); row.addWidget(btn); row.addWidget(export); lay.addLayout(row)
        self.term_table = QTableWidget(0, 6)
        self.term_table.setHorizontalHeaderLabels(["中文", "彝文", "类型", "词根分析", "构词方法", "状态"])
        self.term_table.horizontalHeader().setStretchLastSection(True)
        lay.addWidget(self.term_table)
        return w

    def refresh_terms(self):
        if not hasattr(self, "term_table"): return
        rows = self.db.search_terms(self.term_search.text() if hasattr(self, "term_search") else "")
        self.term_table.setRowCount(len(rows))
        for r, row in enumerate(rows):
            vals = [row["chinese"], row["nuosu"], row["term_type"], row["root_analysis"], row["formation_method"], row["status"]]
            for c, val in enumerate(vals): self.term_table.setItem(r, c, QTableWidgetItem(str(val or "")))

    def export_terms(self):
        path, _ = QFileDialog.getSaveFileName(self, "导出术语", "nuosu_terms.csv", "CSV (*.csv)")
        if not path: return
        rows = self.db.search_terms("")
        with open(path, "w", encoding="utf-8-sig", newline="") as f:
            writer = csv.writer(f); writer.writerow(rows[0].keys() if rows else ["中文","彝文"])
            for row in rows: writer.writerow(list(row))
        QMessageBox.information(self, "导出", "术语 CSV 已导出。")

    def corpus_tab(self):
        w = QWidget(); lay = QVBoxLayout(w)
        lay.addWidget(QLabel("导入你已获得合法使用权的 UTF-8 TXT 文件。不同语料来源必须单独记录授权。"))
        self.corpus_info = QLabel("尚未导入本地语料。")
        btn = QPushButton("导入 TXT 语料"); btn.clicked.connect(self.import_corpus)
        lay.addWidget(btn); lay.addWidget(self.corpus_info); lay.addStretch()
        link = QLabel('<a href="https://github.com/NiceAsiv/nuosu-corpus">打开 Nuosu Corpus 语料项目</a>')
        link.setOpenExternalLinks(True); lay.addWidget(link)
        return w

    def import_corpus(self):
        path, _ = QFileDialog.getOpenFileName(self, "选择 UTF-8 TXT", "", "文本文件 (*.txt)")
        if not path: return
        text = Path(path).read_text("utf-8")
        self.db.add_corpus(Path(path).name, text, "nuosu_or_chinese", "用户导入；请确认授权")
        self.corpus_info.setText(f"已导入：{Path(path).name}，字符数：{len(text)}")

    def android_tab(self):
        w = QWidget(); lay = QVBoxLayout(w)
        lay.addWidget(QLabel("Android 17 strings.xml 翻译资源导入与导出"))
        row = QHBoxLayout()
        self.xml_path = QLineEdit(); self.xml_path.setPlaceholderText("选择 Android strings.xml")
        choose = QPushButton("浏览"); choose.clicked.connect(self.choose_xml)
        row.addWidget(self.xml_path); row.addWidget(choose); lay.addLayout(row)
        self.xml_table = QTableWidget(0, 3); self.xml_table.setHorizontalHeaderLabels(["资源名称","原文","彝文译文"])
        self.xml_table.horizontalHeader().setStretchLastSection(True); lay.addWidget(self.xml_table)
        btnrow = QHBoxLayout()
        load = QPushButton("导入 XML"); load.clicked.connect(self.load_xml)
        translate = QPushButton("批量 AI 翻译"); translate.clicked.connect(self.translate_xml)
        export = QPushButton("导出 values-b+ii+CN"); export.clicked.connect(self.export_xml)
        btnrow.addWidget(load); btnrow.addWidget(translate); btnrow.addWidget(export); lay.addLayout(btnrow)
        self.xml_items = []
        return w

    def choose_xml(self):
        path, _ = QFileDialog.getOpenFileName(self, "选择 strings.xml", "", "XML (*.xml)")
        if path: self.xml_path.setText(path)

    def load_xml(self):
        try:
            self.xml_items = read_strings_xml(self.xml_path.text())
            self.xml_table.setRowCount(len(self.xml_items))
            for i, item in enumerate(self.xml_items):
                self.xml_table.setItem(i,0,QTableWidgetItem(item["name"]))
                self.xml_table.setItem(i,1,QTableWidgetItem(item["text"]))
                self.xml_table.setItem(i,2,QTableWidgetItem(""))
        except Exception as e: QMessageBox.critical(self, "XML 错误", str(e))

    def translate_xml(self):
        if not self.xml_items: return
        self.statusBar().showMessage("批量翻译中……")
        self.xml_worker = Worker(self._translate_all_xml)
        self.xml_worker.done.connect(self._xml_done); self.xml_worker.failed.connect(self.on_error)
        self.xml_worker.start()

    def _translate_all_xml(self):
        output = []
        for item in self.xml_items:
            data = self.llm.generate(f"将以下 Android 系统字符串翻译为凉山规范彝文。资源名：{item['name']}；原文：{item['text']}。保留 %s、%d、%1$s 等占位符和格式标记。输出 JSON。")
            output.append({**item, "translation": data.get("translation","")})
        return output

    def _xml_done(self, items):
        self.xml_items = items
        for i, item in enumerate(items):
            self.xml_table.setItem(i,2,QTableWidgetItem(item["translation"]))
        self.statusBar().showMessage("批量翻译完成；请检查占位符和术语一致性后导出。")

    def export_xml(self):
        if not self.xml_items:
            QMessageBox.warning(self, "提示", "请先导入 XML。"); return
        folder = QFileDialog.getExistingDirectory(self, "选择导出目录")
        if not folder: return
        items = []
        for i, item in enumerate(self.xml_items):
            translation = self.xml_table.item(i,2)
            items.append({**item, "translation": translation.text() if translation else ""})
        output = Path(folder) / "values-b+ii+CN" / "strings.xml"
        write_strings_xml(items, output)
        QMessageBox.information(self, "导出完成", f"资源已生成：\n{output}\n注意：需按 AOSP 实际模块目录集成并编译测试。")

    def settings_tab(self):
        w = QWidget(); lay = QVBoxLayout(w)
        form = QFormLayout()
        self.endpoint = QLineEdit(self.settings.get("base_url", LLAMA_BASE_URL))
        form.addRow("本地模型 API 地址：", self.endpoint)
        lay.addLayout(form)
        save = QPushButton("保存设置"); save.clicked.connect(self.save_settings); lay.addWidget(save)
        self.model_label = QLabel("模型状态：" + ("已下载" if find_model() else "未下载"))
        lay.addWidget(self.model_label)
        download = QPushButton("下载 Qwen3-8B Q4_K_M 模型（约 5.03GB）")
        download.clicked.connect(self.download_model); lay.addWidget(download)
        self.progress = QProgressBar(); self.progress.setRange(0,0); self.progress.hide(); lay.addWidget(self.progress)
        self.runtime_note = QLabel("运行时状态：" + ("已安装" if find_llama_server() else "未安装"))
        self.runtime_note.setWordWrap(True); lay.addWidget(self.runtime_note)
        runtime_row = QHBoxLayout()
        install_runtime = QPushButton("下载并安装 llama.cpp CPU 运行时")
        install_runtime.clicked.connect(self.download_runtime)
        start_runtime = QPushButton("启动本地 AI 服务")
        start_runtime.clicked.connect(self.start_local_server)
        runtime_row.addWidget(install_runtime); runtime_row.addWidget(start_runtime)
        lay.addLayout(runtime_row)
        corpus = QLabel('<a href="https://github.com/NiceAsiv/nuosu-corpus">Nuosu Corpus：查看语料来源和许可</a>')
        corpus.setOpenExternalLinks(True); lay.addWidget(corpus)
        lay.addStretch()
        return w


    def download_runtime(self):
        self.progress.show()
        self.runtime_worker = Worker(install_latest_cpu_runtime)
        self.runtime_worker.done.connect(self.runtime_installed)
        self.runtime_worker.failed.connect(self.on_error)
        self.runtime_worker.finished.connect(self.progress.hide)
        self.runtime_worker.start()

    def runtime_installed(self, path):
        self.runtime_note.setText(f"运行时状态：已安装（{path}）")
        QMessageBox.information(self, "运行时安装", "llama.cpp Windows x64 CPU 运行时已下载并解压。")

    def start_local_server(self):
        model = find_model()
        if not model:
            QMessageBox.warning(self, "缺少模型", "请先下载 Qwen3-8B 模型。")
            return
        try:
            pid = start_server(model, 8080)
            QMessageBox.information(self, "AI 服务", f"本地模型服务已启动。进程 ID：{pid}\n地址：http://127.0.0.1:8080/v1")
        except Exception as exc:
            QMessageBox.critical(self, "启动失败", str(exc))

    def download_model(self):
        self.progress.show()
        self.worker = Worker(download_default_model)
        self.worker.done.connect(self.model_downloaded)
        self.worker.failed.connect(self.on_error)
        self.worker.finished.connect(self.progress.hide)
        self.worker.start()

    def model_downloaded(self, path):
        self.model_label.setText(f"模型状态：已下载（{path}）")
        QMessageBox.information(self, "模型下载", "模型已下载。请安装 llama.cpp 并启动本地服务后使用。")

def main():
    app = QApplication(sys.argv)
    app.setApplicationName("nuosuhxop AI")
    app.setOrganizationName("泸沽实验三班")
    app.setStyle("Fusion")
    # Use the requested Yi display name only when the current UI font can render it.
    metrics = QFontMetrics(app.font())
    yi_name = "ꆈꌠꉙ AI"
    display_name = yi_name if all(metrics.inFontUcs4(ord(ch)) for ch in yi_name) else "nuosuhxop AI"
    win = MainWindow()
    win.setWindowTitle(f"{display_name} 1.0.0")
    win.show()
    sys.exit(app.exec())

if __name__ == "__main__":
    main()
