"""توليد تضاريس واقعية لخريطة العراق (جبال، صحراء، أودية الأنهار، أهوار) بدون صور جاهزة."""
import math

import numpy as np
from PySide6.QtCore import QRectF, Qt
from PySide6.QtGui import QColor, QImage, QPainter, QPixmap, QRadialGradient


def _noise(h, w, cells, rng):
    g = rng.random((cells + 2, cells + 2))
    ys = np.linspace(0, cells, h, endpoint=False)
    xs = np.linspace(0, cells, w, endpoint=False)
    y0, x0 = ys.astype(int), xs.astype(int)
    fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a, b = g[y0][:, x0], g[y0][:, x0 + 1]
    c, d = g[y0 + 1][:, x0], g[y0 + 1][:, x0 + 1]
    top = a + (b - a) * fx[None, :]
    bot = c + (d - c) * fx[None, :]
    return top + (bot - top) * fy[:, None]


def _fbm(h, w, rng, base=4, octaves=6):
    out, amp, tot = np.zeros((h, w)), 1.0, 0.0
    for o in range(octaves):
        out += amp * _noise(h, w, base * 2 ** o, rng)
        tot += amp
        amp *= 0.5
    return out / tot


def _smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def _lerp(c0, c1, t):
    return np.array(c0, float)[None, None, :] * (1 - t[..., None]) + np.array(c1, float)[None, None, :] * t[..., None]


def build(proj, rect, border_path, rivers, scale=1.5, step=2):
    """proj=(ox,oy,k,cosφ,lon0,lat1) ← QPixmap بحجم rect*scale، مقصوص على حدود العراق."""
    ox, oy, k, c, lon0, lat1 = proj
    rng = np.random.default_rng(7)
    H, W = int(rect.height() / step), int(rect.width() / step)
    px = rect.x() + (np.arange(W) + 0.5) * step
    py = rect.y() + (np.arange(H) + 0.5) * step
    lon = lon0 + (px[None, :] - ox) / (k * c) + np.zeros((H, 1))
    lat = lat1 - (py[:, None] - oy) / k + np.zeros((1, W))

    mx = _smooth(41.8, 45.8, lon)
    my = _smooth(33.6, 36.9, lat)
    mount = (mx * my) ** 0.55
    mount += 0.6 * _smooth(36.2, 37.2, lat) * _smooth(41.4, 44.0, lon)
    plateau = 0.2 * _smooth(0, 1, (42.4 - lon) / 3.4) * _smooth(30.0, 32.6, lat)
    n1 = _fbm(H, W, rng, 3, 7)
    n2 = _fbm(H, W, rng, 9, 4)
    ridge = 1 - np.abs(2 * _fbm(H, W, rng, 6, 5) - 1)
    elev = np.clip(0.5 * mount + plateau + 0.8 * (0.2 + 0.8 * np.clip(mount, 0, 1)) * (0.45 * n1 + 0.55 * ridge)
                   + 0.04 * n2, 0, 1)

    # بعد كل نقطة عن الأنهار (بالدرجات)
    pts = []
    for line in rivers:
        for (x0, y0), (x1, y1) in zip(line, line[1:]):
            m = max(2, int(math.hypot(x1 - x0, y1 - y0) / 0.04))
            pts += [(x0 + (x1 - x0) * i / m, y0 + (y1 - y0) * i / m) for i in range(m + 1)]
    pts = np.array(pts)
    dist = np.full((H, W), 9.0)
    for i in range(0, len(pts), 40):
        ch = pts[i:i + 40]
        dd = np.hypot((lon[..., None] - ch[:, 0]) * c, lat[..., None] - ch[:, 1]).min(axis=2)
        dist = np.minimum(dist, dd)

    veg = np.exp(-(dist / 0.075) ** 2) * (0.7 + 0.3 * n2)
    veg += 0.28 * _smooth(0.15, 0.4, elev) * (1 - _smooth(0.55, 0.8, elev)) * (0.5 + n1)
    marsh = np.exp(-(((lon - 47.1) * c / 0.5) ** 2 + ((lat - 31.0) / 0.42) ** 2))
    veg = np.clip(veg, 0, 1)

    sand = _lerp((78, 66, 46), (96, 82, 58), np.clip(n1 * 1.4 - 0.2, 0, 1))
    rock = _lerp((74, 80, 78), (118, 126, 130), _smooth(0.55, 0.95, elev))
    col = _lerp(sand, rock, _smooth(0.22, 0.6, elev))
    col = col * (1 - 0.8 * veg[..., None]) + np.array((38, 84, 54))[None, None, :] * (0.8 * veg[..., None])
    col = col * (1 - 0.85 * marsh[..., None]) + np.array((26, 78, 80))[None, None, :] * (0.85 * marsh[..., None])

    gy, gx = np.gradient(elev * 120)
    shade = np.clip(1.0 + (-(gx * 0.7) - (gy * 0.7)) * 0.9, 0.5, 1.7)
    col = col * shade[..., None] * 0.78
    col += (rng.random((H, W)) - 0.5)[..., None] * 9
    # توهّج داخلي خفيف قرب الحدود يعطي عمق (يُكمَّل بالرسم)
    img = np.zeros((H, W, 4), np.uint8)
    img[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
    img[..., 3] = 255
    qimg = QImage(img.data, W, H, W * 4, QImage.Format_RGBA8888).copy()

    pm = QPixmap(int(rect.width() * scale), int(rect.height() * scale))
    pm.fill(Qt.transparent)
    p = QPainter(pm)
    p.setRenderHints(QPainter.Antialiasing | QPainter.SmoothPixmapTransform)
    p.scale(scale, scale)
    p.translate(-rect.x(), -rect.y())
    p.setClipPath(border_path)
    p.drawImage(QRectF(rect), qimg)
    p.end()

    # الأرض خارج الحدود (دول الجوار) خافتة وتتلاشى عند الأطراف
    out = QPixmap(pm.size())
    out.fill(Qt.transparent)
    q = QPainter(out)
    q.setRenderHints(QPainter.Antialiasing | QPainter.SmoothPixmapTransform)
    q.drawImage(QRectF(0, 0, out.width(), out.height()), qimg)
    q.setCompositionMode(QPainter.CompositionMode_DestinationIn)
    rg = QRadialGradient(out.width() / 2, out.height() / 2, out.width() * 0.62)
    rg.setColorAt(0, QColor(0, 0, 0, 255))
    rg.setColorAt(0.7, QColor(0, 0, 0, 150))
    rg.setColorAt(1, QColor(0, 0, 0, 0))
    q.fillRect(out.rect(), rg)
    q.end()
    return pm, out


def build_clouds(w, h, seed=3, step=3):
    """نسيج غيوم ناعمة (ألفا) للمرور فوق الخريطة."""
    rng = np.random.default_rng(seed)
    W, H = int(w / step), int(h / step)
    n = _fbm(H, W, rng, 3, 6)
    a = _smooth(0.5, 0.78, n)
    img = np.zeros((H, W, 4), np.uint8)
    img[..., 0], img[..., 1], img[..., 2] = 228, 238, 250
    img[..., 3] = (a * 215).astype(np.uint8)
    qimg = QImage(img.data, W, H, W * 4, QImage.Format_RGBA8888).copy()
    return QPixmap.fromImage(qimg.scaled(int(w), int(h), Qt.IgnoreAspectRatio, Qt.SmoothTransformation))
