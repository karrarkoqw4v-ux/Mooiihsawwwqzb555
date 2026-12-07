"""أيقونات الطقس (ملوّنة) وأيقونات الأزرار (خطّية) — كلها مرسومة بالكود."""
import math

from PySide6.QtCore import QPointF, QRectF, Qt
from PySide6.QtGui import (QBrush, QColor, QLinearGradient, QPainterPath, QPen,
                           QPolygonF, QRadialGradient)

from theme import C


# ------------------------- أيقونات الطقس -------------------------
def cloud_path(cx, cy, w):
    h = w * 0.62
    p = QPainterPath()
    p.setFillRule(Qt.WindingFill)
    p.addRoundedRect(QRectF(cx - w / 2, cy + h * 0.02, w, h * 0.46), h * 0.23, h * 0.23)
    p.addEllipse(QPointF(cx - 0.24 * w, cy + 0.07 * h), 0.17 * w, 0.17 * w)
    p.addEllipse(QPointF(cx + 0.02 * w, cy - 0.02 * h), 0.27 * w, 0.27 * w)
    p.addEllipse(QPointF(cx + 0.29 * w, cy + 0.10 * h), 0.18 * w, 0.18 * w)
    return p.simplified()


def draw_cloud(p, cx, cy, w, dark=0.0, alpha=255):
    path = cloud_path(cx, cy, w)
    g = QLinearGradient(cx, cy - 0.28 * w, cx, cy + 0.32 * w)
    top = (int(250 - 45 * dark), int(252 - 38 * dark), int(255 - 25 * dark))
    bot = (int(172 - 70 * dark), int(194 - 72 * dark), int(228 - 78 * dark))
    g.setColorAt(0, C(*top, alpha))
    g.setColorAt(1, C(*bot, alpha))
    p.setPen(Qt.NoPen)
    p.setBrush(C(0, 10, 30, int(60 * alpha / 255)))     # ظل ناعم
    p.drawPath(path.translated(0, w * 0.035))
    p.setBrush(QBrush(g))
    p.drawPath(path)
    p.setPen(QPen(C(255, 255, 255, int(70 * alpha / 255)), max(0.6, w * 0.012)))
    p.setBrush(Qt.NoBrush)
    p.drawPath(path)


def draw_sun(p, cx, cy, r, t=0.0, rays=True):
    glow = QRadialGradient(QPointF(cx, cy), r * 2.6)
    glow.setColorAt(0, C(255, 205, 70, 120))
    glow.setColorAt(1, C(255, 190, 40, 0))
    p.setPen(Qt.NoPen)
    p.setBrush(QBrush(glow))
    p.drawEllipse(QPointF(cx, cy), r * 2.6, r * 2.6)
    if rays:
        pen = QPen(C(255, 196, 52), max(1.2, r * 0.17))
        pen.setCapStyle(Qt.RoundCap)
        p.setPen(pen)
        for i in range(12):
            a = t * 0.35 + i * math.pi / 6
            ca, sa = math.cos(a), math.sin(a)
            r1, r2 = r * (1.38 if i % 2 else 1.34), r * (1.78 if i % 2 else 1.62)
            p.drawLine(QPointF(cx + ca * r1, cy + sa * r1), QPointF(cx + ca * r2, cy + sa * r2))
    g = QRadialGradient(QPointF(cx, cy), r, QPointF(cx - r * 0.3, cy - r * 0.3))
    g.setColorAt(0, C(255, 249, 180))
    g.setColorAt(0.55, C(255, 204, 48))
    g.setColorAt(1, C(255, 148, 0))
    p.setPen(Qt.NoPen)
    p.setBrush(QBrush(g))
    p.drawEllipse(QPointF(cx, cy), r, r)


def draw_moon(p, cx, cy, r):
    glow = QRadialGradient(QPointF(cx, cy), r * 2.2)
    glow.setColorAt(0, C(190, 215, 255, 80))
    glow.setColorAt(1, C(190, 215, 255, 0))
    p.setPen(Qt.NoPen)
    p.setBrush(QBrush(glow))
    p.drawEllipse(QPointF(cx, cy), r * 2.2, r * 2.2)
    a = QPainterPath()
    a.addEllipse(QPointF(cx, cy), r, r)
    b = QPainterPath()
    b.addEllipse(QPointF(cx + r * 0.5, cy - r * 0.28), r * 0.86, r * 0.86)
    g = QLinearGradient(cx - r, cy - r, cx + r, cy + r)
    g.setColorAt(0, C(255, 250, 220))
    g.setColorAt(1, C(200, 215, 245))
    p.setBrush(QBrush(g))
    p.drawPath(a.subtracted(b))


def _drops(p, cx, y0, w, t, n=5, col=None):
    pen = QPen(col or C(120, 190, 255), max(1.2, w * 0.035))
    pen.setCapStyle(Qt.RoundCap)
    p.setPen(pen)
    for i in range(n):
        ph = (t * 0.9 + i / n) % 1.0
        x = cx + (i - (n - 1) / 2) * w * 0.16 - ph * w * 0.03
        y = y0 + ph * w * 0.2
        pen.setColor(C(120, 190, 255, int(255 * min(1, (1 - ph) * 2.2))))
        p.setPen(pen)
        p.drawLine(QPointF(x, y), QPointF(x - w * 0.045, y + w * 0.13))


def _bolt(p, cx, cy, s):
    pts = [(0.10, -0.50), (-0.30, 0.10), (-0.04, 0.10), (-0.16, 0.55), (0.32, -0.12), (0.04, -0.12), (0.22, -0.50)]
    poly = QPolygonF([QPointF(cx + x * s, cy + y * s) for x, y in pts])
    g = QLinearGradient(cx, cy - s * 0.5, cx, cy + s * 0.55)
    g.setColorAt(0, C(255, 244, 150))
    g.setColorAt(1, C(255, 170, 20))
    p.setPen(Qt.NoPen)
    p.setBrush(QBrush(g))
    p.drawPolygon(poly)


def draw_weather(p, kind, cx, cy, s, t=0.0, night=False):
    """s = عرض الأيقونة التقريبي."""
    p.save()
    if kind == "clear":
        if night:
            draw_moon(p, cx, cy, s * 0.28)
        else:
            draw_sun(p, cx, cy, s * 0.24, t)
    elif kind == "partly":
        if night:
            draw_moon(p, cx - s * 0.12, cy - s * 0.14, s * 0.2)
        else:
            draw_sun(p, cx + s * 0.16, cy - s * 0.16, s * 0.2, t)
        draw_cloud(p, cx - s * 0.04, cy + s * 0.1, s * 0.8)
    elif kind == "cloud":
        draw_cloud(p, cx + s * 0.2, cy - s * 0.14, s * 0.5, dark=0.45, alpha=235)
        draw_cloud(p, cx - s * 0.03, cy + s * 0.06, s * 0.82)
    elif kind == "rain":
        draw_cloud(p, cx, cy - s * 0.12, s * 0.82, dark=0.55)
        _drops(p, cx, cy + s * 0.2, s, t)
    elif kind == "storm":
        draw_cloud(p, cx, cy - s * 0.14, s * 0.84, dark=0.8)
        _drops(p, cx - s * 0.22, cy + s * 0.22, s * 0.8, t, 2)
        _bolt(p, cx + s * 0.04, cy + s * 0.24, s * 0.38)
    elif kind == "fog":
        draw_cloud(p, cx, cy - s * 0.1, s * 0.8, dark=0.25)
        pen = QPen(C(200, 215, 240, 210), s * 0.045)
        pen.setCapStyle(Qt.RoundCap)
        p.setPen(pen)
        for i, w in enumerate((0.62, 0.5, 0.36)):
            y = cy + s * (0.24 + i * 0.1)
            p.drawLine(QPointF(cx - s * w / 2, y), QPointF(cx + s * w / 2, y))
    else:  # snow
        draw_cloud(p, cx, cy - s * 0.12, s * 0.82, dark=0.3)
        p.setPen(Qt.NoPen)
        p.setBrush(C(240, 248, 255))
        for i in range(3):
            ph = (t * 0.5 + i / 3) % 1.0
            p.drawEllipse(QPointF(cx + (i - 1) * s * 0.2, cy + s * 0.2 + ph * s * 0.16), s * 0.032, s * 0.032)
    p.restore()


# ------------------------- أيقونات الأزرار (خطّية) -------------------------
def _pen(color, w):
    pen = QPen(color, w)
    pen.setCapStyle(Qt.RoundCap)
    pen.setJoinStyle(Qt.RoundJoin)
    return pen


def line_icon(p, name, cx, cy, s, color, width=None):
    """أيقونة خطية داخل مربع s×s (إحداثيات داخلية -0.5..0.5)."""
    p.save()
    p.translate(cx, cy)
    p.scale(s, s)
    p.setPen(_pen(color, (width or s * 0.075) / s))
    p.setBrush(Qt.NoBrush)
    L = lambda x1, y1, x2, y2: p.drawLine(QPointF(x1, y1), QPointF(x2, y2))
    path = QPainterPath()
    if name == "bell":
        path.moveTo(-.28, .2)
        path.cubicTo(-.2, .12, -.24, -.02, -.24, -.1)
        path.cubicTo(-.24, -.3, .24, -.3, .24, -.1)
        path.cubicTo(.24, -.02, .2, .12, .28, .2)
        path.closeSubpath()
        p.drawPath(path)
        p.drawArc(QRectF(-.09, .2, .18, .14), 180 * 16, 180 * 16)
        L(0, -.34, 0, -.28)
    elif name == "search":
        p.drawEllipse(QPointF(-.08, -.08), .24, .24)
        L(.1, .1, .3, .3)
    elif name == "gear":
        p.drawEllipse(QPointF(0, 0), .2, .2)
        p.drawEllipse(QPointF(0, 0), .075, .075)
        for i in range(8):
            a = i * math.pi / 4
            L(math.cos(a) * .28, math.sin(a) * .28, math.cos(a) * .38, math.sin(a) * .38)
    elif name == "locate":
        path.moveTo(.32, -.32)
        path.lineTo(-.28, -.04)
        path.lineTo(-.02, .04)
        path.lineTo(.06, .3)
        path.closeSubpath()
        p.drawPath(path)
    elif name == "pin":
        path.moveTo(0, .34)
        path.cubicTo(-.36, -.02, -.24, -.32, 0, -.32)
        path.cubicTo(.24, -.32, .36, -.02, 0, .34)
        p.drawPath(path)
        p.drawEllipse(QPointF(0, -.1), .08, .08)
    elif name == "drop":
        path.moveTo(0, -.34)
        path.cubicTo(.08, -.16, .26, -.02, .26, .12)
        path.cubicTo(.26, .34, -.26, .34, -.26, .12)
        path.cubicTo(-.26, -.02, -.08, -.16, 0, -.34)
        p.drawPath(path)
    elif name == "wind":
        for y, x2, r in ((-.16, .16, -.12), (0.0, .26, -.12), (.16, .1, .12)):
            path = QPainterPath()
            path.moveTo(-.34, y)
            path.lineTo(x2, y)
            path.cubicTo(x2 + .16, y, x2 + .16, y + r * 1.4, x2, y + r * 1.4)
            p.drawPath(path)
    elif name == "gauge":
        p.drawEllipse(QPointF(0, 0), .3, .3)
        L(0, 0, .14, -.14)
        p.drawEllipse(QPointF(0, 0), .03, .03)
        p.drawArc(QRectF(-.18, -.18, .36, .36), 200 * 16, 140 * 16)
    elif name == "thermo":
        p.drawRoundedRect(QRectF(-.08, -.36, .16, .5), .08, .08)
        p.drawEllipse(QPointF(0, .22), .14, .14)
        L(0, -.14, 0, .2)
    elif name == "rain":
        draw_cloud_outline(p)
        L(-.14, .18, -.2, .32)
        L(0, .18, -.06, .32)
        L(.14, .18, .08, .32)
    elif name == "calendar":
        p.drawRoundedRect(QRectF(-.32, -.26, .64, .6), .08, .08)
        L(-.32, -.08, .32, -.08)
        L(-.16, -.36, -.16, -.2)
        L(.16, -.36, .16, -.2)
        p.setPen(_pen(color, .1))
        for x in (-.16, 0, .16):
            for y in (.06, .2):
                p.drawPoint(QPointF(x, y))
    elif name == "radar":
        p.drawArc(QRectF(-.34, -.18, .48, .48), 190 * 16, 190 * 16)
        L(-.1, .05, .08, .34)
        L(-.2, .34, .12, .34)
        p.drawArc(QRectF(.0, -.36, .34, .34), 270 * 16, 90 * 16)
        p.drawArc(QRectF(-.08, -.44, .52, .52), 270 * 16, 90 * 16)
    elif name == "house":
        path.moveTo(-.36, 0)
        path.lineTo(0, -.34)
        path.lineTo(.36, 0)
        p.drawPath(path)
        path = QPainterPath()
        path.moveTo(-.26, -.1)
        path.lineTo(-.26, .32)
        path.lineTo(.26, .32)
        path.lineTo(.26, -.1)
        p.drawPath(path)
        p.drawRoundedRect(QRectF(-.08, .1, .16, .22), .08, .04)
    elif name == "doc":
        p.drawRoundedRect(QRectF(-.28, -.34, .56, .68), .08, .08)
        L(-.14, -.12, .14, -.12)
        L(-.14, .02, .14, .02)
        L(-.14, .16, .04, .16)
    elif name == "bars":
        p.drawRoundedRect(QRectF(-.32, 0, .16, .32), .04, .04)
        p.drawRoundedRect(QRectF(-.08, -.32, .16, .64), .04, .04)
        p.drawRoundedRect(QRectF(.16, -.14, .16, .46), .04, .04)
    elif name == "sun":
        p.drawEllipse(QPointF(0, 0), .14, .14)
        for i in range(8):
            a = i * math.pi / 4
            L(math.cos(a) * .24, math.sin(a) * .24, math.cos(a) * .38, math.sin(a) * .38)
    elif name == "dust":
        p.setPen(_pen(color, .11))
        for x, y in ((-.28, -.2), (-.05, -.28), (.2, -.16), (-.18, 0), (.08, .02), (.3, .08), (-.3, .22), (-.02, .26), (.22, .28)):
            p.drawPoint(QPointF(x, y))
    elif name == "arrow_right":
        L(-.3, 0, .3, 0)
        L(.3, 0, .12, -.18)
        L(.3, 0, .12, .18)
    elif name == "arrow_left":
        L(.3, 0, -.3, 0)
        L(-.3, 0, -.12, -.18)
        L(-.3, 0, -.12, .18)
    p.restore()


def draw_cloud_outline(p):
    path = cloud_path(0, -0.08, 0.78)
    p.drawPath(path)
