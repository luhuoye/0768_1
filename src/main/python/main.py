import sys, json, zipfile
from pathlib import Path
from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QApplication,QMainWindow,QWidget,QHBoxLayout,QVBoxLayout,
    QListWidget,QLabel,QLineEdit,QPushButton,QComboBox,QMessageBox,QFileDialog,QGroupBox)
from canvas import DrawingCanvas

class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        self.setWindowTitle("ꏀꁱꂷ")
        self.resize(1400,900)
        self.project = None
        root = QWidget(); self.setCentralWidget(root)
        layout = QHBoxLayout(root)
        left = QVBoxLayout()
        left.addWidget(QLabel("古彝文字符列表"))
        self.search = QLineEdit(); self.search.setPlaceholderText("搜索 Unicode 码位 / 字形名")
        left.addWidget(self.search)
        self.glyphs = QListWidget(); left.addWidget(self.glyphs)
        for cp in list(range(0xE000,0xE100))+list(range(0xF000,0xF100)):
            self.glyphs.addItem(f"U+{cp:04X}")
        self.glyphs.currentTextChanged.connect(self.select_glyph)
        layout.addLayout(left,1)
        center = QVBoxLayout()
        tools = QHBoxLayout()
        for name,tool in [("铅笔","pencil"),("直线","line"),("矩形","rect"),("椭圆","ellipse")]:
            b=QPushButton(name); b.clicked.connect(lambda checked=False,t=tool:self.canvas.set_tool(t)); tools.addWidget(b)
        center.addLayout(tools)
        self.canvas = DrawingCanvas(); center.addWidget(self.canvas,1)
        actions=QHBoxLayout()
        for name,fn in [("撤销",self.canvas_undo),("重做",self.canvas_redo),("清空",self.canvas_clear),
                        ("导入参考图",self.reference),("保存当前字",self.save_glyph)]:
            b=QPushButton(name); b.clicked.connect(fn); actions.addWidget(b)
        center.addLayout(actions)
        layout.addLayout(center,4)
        right=QVBoxLayout(); right.addWidget(QLabel("字形属性"))
        self.code=QLabel("码位：未选择"); right.addWidget(self.code)
        self.glyph_name=QLineEdit(); self.glyph_name.setPlaceholderText("字形名称"); right.addWidget(self.glyph_name)
        self.status=QComboBox(); self.status.addItems(["empty","draft","done"]); right.addWidget(self.status)
        self.note=QLineEdit(); self.note.setPlaceholderText("备注"); right.addWidget(self.note)
        for title,fn in [("新建工程",self.new_project),("打开工程",self.open_project),
                         ("保存工程",self.save_project),("导出 TTF",self.export_ttf)]:
            b=QPushButton(title); b.clicked.connect(fn); right.addWidget(b)
        right.addStretch(1); layout.addLayout(right,1)
        self.current_cp=None
        self.search.textChanged.connect(self.filter_glyphs)
        self.statusBar().showMessage("UPM=1024 · 字面率=88% · 基线Y=122 · Ctrl+滚轮缩放")
        self._bind_shortcuts()

    def _bind_shortcuts(self):
        from PySide6.QtGui import QShortcut,QKeySequence
        QShortcut(QKeySequence("Ctrl+Z"),self,activated=self.canvas.undo)
        QShortcut(QKeySequence("Ctrl+Y"),self,activated=self.canvas.redo)
        QShortcut(QKeySequence("Ctrl+S"),self,activated=self.save_project)
        QShortcut(QKeySequence("F7"),self,activated=lambda:setattr(self.canvas,"show_grid",not self.canvas.show_grid) or self.canvas.update())
        QShortcut(QKeySequence("F8"),self,activated=lambda:setattr(self.canvas,"orthogonal",not self.canvas.orthogonal))

    def filter_glyphs(self,text):
        for i in range(self.glyphs.count()):
            item=self.glyphs.item(i); item.setHidden(text.lower() not in item.text().lower())

    def select_glyph(self,text):
        if not text:return
        self.current_cp=int(text.replace("U+",""),16); self.code.setText("码位："+text)
        self.load_glyph()

    def glyph_path(self):
        return self.project/"glyphs"/f"{self.current_cp:04X}.json" if self.project and self.current_cp else None

    def load_glyph(self):
        path=self.glyph_path()
        if path and path.exists():
            d=json.loads(path.read_text(encoding="utf-8")); self.canvas.from_dict(d)
            self.glyph_name.setText(d.get("glyphName","")); self.note.setText(d.get("note",""))
            self.status.setCurrentText(d.get("status","draft"))
        else:self.canvas.from_dict({"shapes":[]})

    def save_glyph(self):
        if not self.current_cp:
            QMessageBox.information(self,"提示","请先选择一个字符。"); return
        if not self.project:
            QMessageBox.information(self,"提示","请先新建或打开工程。"); return
        d=self.canvas.to_dict(); d.update({"codepoint":self.current_cp,
            "block":"PUA-A" if self.current_cp<0xF000 else "PUA-B",
            "glyphName":self.glyph_name.text(),"status":self.status.currentText(),
            "note":self.note.text(),"baselineY":122,"scale":1})
        self.glyph_path().parent.mkdir(parents=True,exist_ok=True)
        self.glyph_path().write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding="utf-8")
        self.statusBar().showMessage("当前字已保存",3000)

    def new_project(self):
        folder=QFileDialog.getExistingDirectory(self,"选择工程目录")
        if not folder:return
        self.project=Path(folder); (self.project/"glyphs").mkdir(exist_ok=True)
        (self.project/"project.json").write_text(json.dumps({"name":self.project.name,"version":"1.0.0","upm":1024},ensure_ascii=False,indent=2),encoding="utf-8")
        QMessageBox.information(self,"完成","工程已创建。")

    def open_project(self):
        folder=QFileDialog.getExistingDirectory(self,"选择工程目录")
        if folder:self.project=Path(folder); QMessageBox.information(self,"完成","工程已打开。")

    def save_project(self):
        if self.current_cp:self.save_glyph()
        if self.project:self.statusBar().showMessage("工程保存完成",3000)

    def reference(self):
        path,_=QFileDialog.getOpenFileName(self,"导入参考图","","图片 (*.png *.jpg *.jpeg *.bmp)")
        if path:self.canvas.load_reference_image(path)

    def canvas_undo(self):self.canvas.undo()
    def canvas_redo(self):self.canvas.redo()
    def canvas_clear(self):self.canvas.clear()

    def export_ttf(self):
        if not self.project:
            QMessageBox.information(self,"提示","请先打开工程。");return
        try:
            from fontTools.fontBuilder import FontBuilder
            from fontTools.pens.ttGlyphPen import TTGlyphPen
            from fontTools.pens.transformPen import TransformPen
            from fontTools.ttLib import TTFont
            glyph_files=list((self.project/"glyphs").glob("*.json"))
            if not glyph_files: raise ValueError("工程中没有已保存字形。")
            cps=[]; glyph_order=[".notdef"]; glyphs={}; metrics={}
            for f in glyph_files:
                d=json.loads(f.read_text(encoding="utf-8")); cp=int(d["codepoint"])
                name=f"uni{cp:04X}"; glyph_order.append(name); cps.append((cp,name))
                pen=TTGlyphPen(None)
                for shape in d.get("shapes",[]):
                    pts=shape.get("points",[])
                    if len(pts)<2:continue
                    # 以描绘路径生成可用的线性轮廓；曲线平滑和描边轮廓将在后续字体引擎阶段完善。
                    pen.moveTo((int(pts[0][0]*2),int(pts[0][1]*2)))
                    for x,y in pts[1:]:pen.lineTo((int(x*2),int(y*2)))
                    pen.closePath()
                glyphs[name]=pen.glyph(); metrics[name]=(1024,0)
            pen=TTGlyphPen(None); glyphs[".notdef"]=pen.glyph(); metrics[".notdef"]=(1024,0)
            fb=FontBuilder(1024,isTTF=True); fb.setupGlyphOrder(glyph_order); fb.setupCharacterMap(dict(cps))
            fb.setupGlyf(glyphs); fb.setupHorizontalMetrics(metrics)
            fb.setupHorizontalHeader(ascent=900,descent=-124); fb.setupNameTable({"familyName":"shytbburma","styleName":"Regular","uniqueFontIdentifier":"shytbburma-1.0.0","fullName":"shytbburma","psName":"shytbburma"})
            fb.setupOS2(sTypoAscender=900,sTypoDescender=-124,usWinAscent=900,usWinDescent=124)
            fb.setupPost(); fb.setupMaxp()
            out,_=QFileDialog.getSaveFileName(self,"导出 TTF","shytbburma.ttf","字体 (*.ttf)")
            if out:fb.save(out);QMessageBox.information(self,"完成","TTF 已导出。")
        except Exception as e:QMessageBox.critical(self,"导出失败",str(e))

if __name__=="__main__":
    app=QApplication(sys.argv); w=MainWindow(); w.show(); sys.exit(app.exec())
