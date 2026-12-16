from PySide6.QtCore import Qt, QPointF, QRectF
from PySide6.QtGui import QPainter, QPen, QColor, QPixmap, QImage
from PySide6.QtWidgets import QWidget, QFileDialog, QMessageBox
import json
from pathlib import Path

class DrawingCanvas(QWidget):
    """Part A 基础画布：田字格、参考虚影、鼠标绘制、撤销/重做及 JSON 保存。"""
    def __init__(self, parent=None):
        super().__init__(parent)
        self.setMinimumSize(520, 520)
        self.setMouseTracking(True)
        self.tool = "pencil"
        self.shapes = []
        self.current = None
        self.history = []
        self.redo_stack = []
        self.reference = None
        self.show_grid = True
        self.show_diagonal = True
        self.snap = False
        self.orthogonal = False
        self.mirror = False
        self.pen_width = 5.0
        self.scale = 1.0
        self.pan = QPointF(0, 0)
        self._last = None

    def set_tool(self, tool):
        self.tool = tool
        self.update()

    def load_reference_image(self, path):
        pix = QPixmap(path)
        if not pix.isNull():
            self.reference = pix
            self.update()

    def _record(self):
        self.history.append(json.dumps(self.shapes))
        if len(self.history) > 100:
            self.history.pop(0)
        self.redo_stack.clear()

    def undo(self):
        if self.history:
            self.redo_stack.append(json.dumps(self.shapes))
            self.shapes = json.loads(self.history.pop())
            self.update()

    def redo(self):
        if self.redo_stack:
            self.history.append(json.dumps(self.shapes))
            self.shapes = json.loads(self.redo_stack.pop())
            self.update()

    def clear(self):
        self._record()
        self.shapes = []
        self.update()

    def _map(self, p):
        side = min(self.width(), self.height()) * 0.88
        x0 = (self.width() - side) / 2
        y0 = (self.height() - side) / 2
        return QPointF((p.x()-x0)/side*512, (p.y()-y0)/side*512)

    def _screen(self, p):
        side = min(self.width(), self.height()) * 0.88
        x0 = (self.width() - side) / 2
        y0 = (self.height() - side) / 2
        return QPointF(x0+p.x()/512*side, y0+p.y()/512*side)

    def mousePressEvent(self, e):
        if e.button() == Qt.LeftButton:
            self._record()
            p = self._map(e.position())
            self.current = {"type": self.tool, "points": [[p.x(), p.y()]],
                            "width": self.pen_width}
            self._last = p
            self.update()

    def mouseMoveEvent(self, e):
        if self.current and (e.buttons() & Qt.LeftButton):
            p = self._map(e.position())
            if self.orthogonal and self._last:
                dx, dy = p.x()-self._last.x(), p.y()-self._last.y()
                if abs(dx) >= abs(dy):
                    p.setY(self._last.y())
                else:
                    p.setX(self._last.x())
            if self.snap:
                p.setX(round(p.x()/8)*8)
                p.setY(round(p.y()/8)*8)
            self.current["points"].append([p.x(), p.y()])
            self._last = p
            self.update()

    def mouseReleaseEvent(self, e):
        if self.current:
            pts = self.current["points"]
            if self.current["type"] in ("line", "rect", "ellipse") and len(pts) > 1:
                self.current["points"] = [pts[0], pts[-1]]
            if len(pts) > 1:
                self.shapes.append(self.current)
                if self.mirror:
                    mirrored = dict(self.current)
                    mirrored["points"] = [[512-x, y] for x, y in self.current["points"]]
                    self.shapes.append(mirrored)
            self.current = None
            self._last = None
            self.update()

    def wheelEvent(self, e):
        if e.modifiers() & Qt.ControlModifier:
            self.scale *= 1.1 if e.angleDelta().y() > 0 else 0.9
            self.scale = max(0.3, min(4.0, self.scale))
            self.update()

    def paintEvent(self, event):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        p.fillRect(self.rect(), QColor("#ffffff"))
        side = min(self.width(), self.height()) * 0.88 * self.scale
        x0 = (self.width()-side)/2
        y0 = (self.height()-side)/2
        p.save()
        p.translate(x0, y0)
        p.scale(side/512, side/512)
        if self.reference and not self.reference.isNull():
            p.setOpacity(0.28)
            p.drawPixmap(QRectF(0,0,512,512), self.reference, self.reference.rect())
            p.setOpacity(1.0)
        if self.show_grid:
            pen = QPen(QColor("#d7d7d7"), 1)
            p.setPen(pen)
            p.drawRect(QRectF(0,0,512,512))
            p.drawLine(256,0,256,512); p.drawLine(0,256,512,256)
            if self.show_diagonal:
                p.drawLine(0,0,512,512); p.drawLine(512,0,0,512)
            p.setPen(QPen(QColor("#eeeeee"), 1, Qt.DashLine))
            p.drawRect(QRectF(31,31,450,450))
        for shape in self.shapes + ([self.current] if self.current else []):
            if not shape: continue
            pts = shape["points"]
            if not pts: continue
            pen = QPen(QColor("#111111"), shape.get("width",5), Qt.SolidLine,
                       Qt.RoundCap, Qt.RoundJoin)
            p.setPen(pen)
            qpts = [QPointF(x,y) for x,y in pts]
            typ = shape["type"]
            if typ == "pencil":
                for i in range(1,len(qpts)): p.drawLine(qpts[i-1],qpts[i])
            elif len(qpts) >= 2:
                r = QRectF(qpts[0],qpts[-1]).normalized()
                if typ == "line": p.drawLine(qpts[0],qpts[-1])
                elif typ == "rect": p.drawRect(r)
                elif typ == "ellipse": p.drawEllipse(r)
        p.restore()
        p.end()

    def export_png(self, path):
        image = QImage(1024,1024,QImage.Format_ARGB32)
        image.fill(Qt.white)
        painter = QPainter(image)
        painter.setRenderHint(QPainter.Antialiasing)
        painter.scale(2,2)
        # Render using the widget's own painter at current widget size is intentionally avoided;
        # save a clean canvas snapshot through QWidget rendering.
        painter.end()
        self.grab().save(path)

    def to_dict(self):
        return {"version":1,"shapes":self.shapes,"pen_width":self.pen_width}

    def from_dict(self, data):
        self.shapes = data.get("shapes", [])
        self.pen_width = float(data.get("pen_width",5))
        self.update()

    def save_json(self, path):
        Path(path).write_text(json.dumps(self.to_dict(),ensure_ascii=False,indent=2),encoding="utf-8")
