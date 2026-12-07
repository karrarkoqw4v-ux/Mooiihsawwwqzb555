"""تطبيق الأحوال الجوية — خريطة العراق.
Python + PySide6 فقط (بدون HTML/CSS/JS). كل العناصر مرسومة بالكود.
التصميم يطابق الصورة المرجعية بفضاء إحداثيات 1193×1318 ويتكبّر مع النافذة.
"""
import datetime as dt
import math
import os
import random
import sys
import threading

from PySide6.QtCore import QElapsedTimer, QObject, QPointF, QRectF, Qt, QTimer, Signal
from PySide6.QtGui import (QBrush, QColor, QCursor, QFont, QFontDatabase, QFontMetricsF, QImage,
                           QLinearGradient, QPainter, QPainterPath, QPalette, QPen, QPixmap,
                           QRadialGradient)
from PySide6.QtWidgets import (QApplication, QDialog, QHBoxLayout, QLabel, QLineEdit, QListWidget,
                               QListWidgetItem, QPushButton, QVBoxLayout, QWidget)

import data
import i18n
from i18n import tr
import geo_iraq
import icons
import terrain
import theme
from theme import C

HERE = os.path.dirname(os.path.abspath(__file__))
REF_W, REF_H = 1193, 1318

# ---------- مواضع التصميم (فضاء الصورة المرجعية) ----------
BTN_BELL = QRectF(28, 78, 60, 60)
BTN_SEARCH = QRectF(104, 78, 60, 60)
BTN_SETTINGS = QRectF(656, 78, 60, 60)
BTN_LOCATE = QRectF(28, 198, 66, 66)
CARD_CUR = QRectF(763, 67, 420, 372)
CARD_HOUR = QRectF(763, 455, 420, 205)
CARD_DAY = QRectF(763, 675, 420, 400)
LAYER_BAR = QRectF(20, 1010, 704, 70)
LAYERS = [("dust", "الغبار", "dust", QRectF(20, 1010, 130, 70), 85),
          ("rain", "الأمطار", "rain", QRectF(150, 1010, 128, 70), 214),
          ("humidity", "الرطوبة", "drop", QRectF(278, 1010, 128, 70), 342),
          ("wind", "الرياح", "wind", QRectF(406, 1010, 128, 70), 470),
          ("temp", "درجة الحرارة", "thermo", QRectF(534, 1010, 190, 70), 629)]
NAV = QRectF(8, 1145, 1177, 130)
TABS = [("stats", "الإحصائيات", "bars", 1060), ("alerts", "التنبيهات", "doc", 827),
        ("map", "الخريطة", "house", 596), ("radar", "الرادار", "radar", 364),
        ("forecast", "التنبؤ", "calendar", 135)]

# ---------- إسقاط الخريطة ----------
K = 88.0
COSP = math.cos(math.radians(33.2))
LON0, LAT1 = 38.77, 37.38
MAP_RECT = QRectF(22, 212, (48.56 - LON0) * K * COSP, (LAT1 - 29.06) * K)
PROJ = (MAP_RECT.x(), MAP_RECT.y(), K, COSP, LON0, LAT1)


def project(lon, lat):
    return QPointF(MAP_RECT.x() + (lon - LON0) * K * COSP, MAP_RECT.y() + (LAT1 - lat) * K)


class Fetcher(QObject):
    done = Signal(object)

    def start(self):
        def run():
            try:
                self.done.emit(data.fetch_live())
            except Exception:
                self.done.emit(None)
        threading.Thread(target=run, daemon=True).start()


class PlacesFetcher(QObject):
    done = Signal(object, object)      # (القائمة المطلوبة, النتيجة أو None)

    def start(self, cities):
        def run():
            try:
                self.done.emit(cities, data.fetch_for(cities))
            except Exception:
                self.done.emit(cities, None)
        threading.Thread(target=run, daemon=True).start()


class SearchDialog(QDialog):
    """بحث عن مدينة/قضاء (محلياً بالمحافظات المحفوظة + عبر الإنترنت بكل العراق)."""
    found = Signal(int, object)

    def __init__(self, parent, saved, offline):
        super().__init__(parent)
        self.setWindowTitle(tr("بحث عن مدينة أو قضاء"))
        self.setLayoutDirection(Qt.RightToLeft)
        self.resize(540, 600)
        pal = QPalette()
        for role, col in ((QPalette.Window, C(8, 26, 50)), (QPalette.Base, C(12, 36, 66)),
                          (QPalette.AlternateBase, C(16, 44, 78)), (QPalette.Text, theme.TEXT),
                          (QPalette.WindowText, theme.TEXT), (QPalette.Button, C(24, 70, 120)),
                          (QPalette.ButtonText, theme.TEXT), (QPalette.Highlight, C(38, 120, 190)),
                          (QPalette.HighlightedText, C(255, 255, 255)),
                          (QPalette.PlaceholderText, theme.TEXT_DIM)):
            pal.setColor(role, col)
        self.setPalette(pal)
        self.setFont(QFont("Tajawal", 14))
        self.saved, self.offline, self.choice, self.seq = saved, offline, None, 0
        lay = QVBoxLayout(self)
        self.edit = QLineEdit()
        self.edit.setPlaceholderText(tr("اكتب اسم المدينة أو القضاء (مثال: سامراء، زاخو، الفاو)"))
        self.status = QLabel("")
        self.list = QListWidget()
        lay.addWidget(self.edit)
        lay.addWidget(self.status)
        lay.addWidget(self.list, 1)
        row = QHBoxLayout()
        self.btn_show = QPushButton("عرض")
        self.btn_del = QPushButton("حذف من المحفوظات")
        btn_close = QPushButton("إغلاق")
        for b in (self.btn_show, self.btn_del, btn_close):
            row.addWidget(b)
        lay.addLayout(row)
        self.timer = QTimer(self)
        self.timer.setSingleShot(True)
        self.timer.timeout.connect(self.search)
        self.edit.textChanged.connect(lambda _: self.timer.start(350))
        self.list.itemDoubleClicked.connect(lambda _: self.pick())
        self.btn_show.clicked.connect(self.pick)
        self.btn_del.clicked.connect(self.delete)
        btn_close.clicked.connect(self.reject)
        self.found.connect(self.on_found)
        self.fill_default()

    def add_item(self, text, payload):
        it = QListWidgetItem(text)
        it.setData(Qt.UserRole, payload)
        self.list.addItem(it)

    def fill_default(self):
        self.list.clear()
        for c in self.saved:
            self.add_item("★ %s  ·  محفوظ" % c.name, ("saved", c.key))
        for c in data.CITIES:
            self.add_item("%s  ·  محافظة" % c.name, ("gov", c.key))
        self.status.setText(tr("%d مكان محفوظ من %d" % (len(self.saved), data.MAX_PLACES)))

    def search(self):
        q = self.edit.text().strip()
        if not q:
            self.fill_default()
            return
        self.list.clear()
        for c in self.saved:
            if q in c.name:
                self.add_item("★ %s  ·  محفوظ" % c.name, ("saved", c.key))
        for c in data.CITIES:
            if q in c.name:
                self.add_item("%s  ·  محافظة" % c.name, ("gov", c.key))
        if self.offline:
            self.status.setText(tr("البحث على الإنترنت غير متاح الآن"))
            return
        self.seq += 1
        seq = self.seq
        self.status.setText(tr("جاري البحث…"))

        def run():
            try:
                self.found.emit(seq, data.geocode(q))
            except Exception:
                self.found.emit(seq, None)
        threading.Thread(target=run, daemon=True).start()

    def on_found(self, seq, res):
        if seq != self.seq:
            return
        if res is None:
            self.status.setText(tr("تعذّر البحث على الإنترنت (نعرض المحفوظ والمحافظات فقط)"))
            return
        have = {self.list.item(i).data(Qt.UserRole)[1] for i in range(self.list.count())}
        for d in res:
            if d["key"] not in have:
                self.add_item("%s%s" % (d["name"], "  ·  " + d["admin"] if d["admin"] else ""), ("place", d))
        self.status.setText(tr("%d نتيجة" % self.list.count()))

    def pick(self):
        it = self.list.currentItem()
        if it:
            self.choice = it.data(Qt.UserRole)
            self.accept()

    def delete(self):
        it = self.list.currentItem()
        if it and it.data(Qt.UserRole)[0] == "saved":
            self.choice = ("delete", it.data(Qt.UserRole)[1])
            self.accept()
        else:
            self.status.setText(tr("اختر مكاناً محفوظاً (★) لحذفه"))


class RadarFetcher(QObject):
    done = Signal(object)

    def start(self):
        def run():
            try:
                self.done.emit(data.fetch_radar())
            except Exception:
                self.done.emit(None)
        threading.Thread(target=run, daemon=True).start()


class HistFetcher(QObject):
    done = Signal(str, object)

    def start(self, city):
        def run():
            try:
                self.done.emit(city.key, data.fetch_history(city))
            except Exception:
                self.done.emit(city.key, None)
        threading.Thread(target=run, daemon=True).start()


class Canvas(QWidget):
    def __init__(self, offline=False):
        super().__init__()
        self.setWindowTitle("الأحوال الجوية — العراق")
        self.setMinimumSize(520, 574)
        self.resize(900, 994)
        self.setMouseTracking(True)
        self.setLayoutDirection(Qt.RightToLeft)
        self.t = 0.0
        self.clock = QElapsedTimer()
        self.clock.start()
        self.layer = "temp"
        self.tab = "map"
        self.sel = "baghdad"
        self.settings = dict(data.DEFAULT_SETTINGS) if offline else data.load_settings()
        self.unit = self.settings["unit"]
        i18n.set_lang(self.settings.get("lang", "ar"))
        self.show_settings = False
        self.weather = data.demo_data()
        self.extra = []       # أماكن أضافها المستخدم
        self.extra_w = {}
        self.pending_sel = None
        self.live = False
        self.updated = None
        self.cached = False
        self.toast = ("", 0.0)
        self.hits = []
        self.offline = offline

        # الخريطة
        self.border = QPainterPath()
        pts = [project(x, y) for x, y in geo_iraq.BORDER]
        self.border.moveTo(pts[0])
        for q in pts[1:]:
            self.border.lineTo(q)
        self.border.closeSubpath()
        rivers = [geo_iraq.TIGRIS, geo_iraq.EUPHRATES, geo_iraq.SHATT]
        self.rivers = [[project(*pt) for pt in r] for r in rivers]
        self.terrain, self.terrain_out = terrain.build(PROJ, MAP_RECT, self.border, rivers)
        self.cloudtex = terrain.build_clouds(MAP_RECT.width() * 1.5, MAP_RECT.height() * 1.2)
        self.cloudtex2 = terrain.build_clouds(MAP_RECT.width() * 1.5, MAP_RECT.height() * 1.2, seed=11)
        r2 = random.Random(9)
        self.drops = {c.key: [(r2.uniform(-1, 1), r2.uniform(-1, 1), r2.uniform(0.7, 1.3), r2.random(),
                               r2.uniform(9, 17)) for _ in range(70)] for c in data.CITIES}
        self.dots = {c.key: project(c.lon, c.lat) for c in data.CITIES}
        if not offline:
            for d in data.load_places():
                self.extra.append(data.place_to_city(d))
                self.dots[d["key"]] = project(d["lon"], d["lat"])
        rnd = random.Random(4)
        self.clouds = [(rnd.uniform(0, REF_W), rnd.uniform(60, 1000), rnd.uniform(90, 200),
                        rnd.uniform(4, 12), rnd.uniform(18, 40)) for _ in range(7)]
        self.towers = [(rnd.uniform(890, 1180), rnd.uniform(26, 96), rnd.uniform(14, 32)) for _ in range(16)]

        self.radar = None     # (radar, حالة, وقت)
        self.radar_busy = False
        self.radar_idx = 0
        self.radar_playing = True
        self.radar_last = 0.0
        self.radar_cache = {}
        self.rfetcher = RadarFetcher()
        self.rfetcher.done.connect(self.on_radar)
        self.hist = {}        # key -> (hist, حالة: live/cache/demo, وقت)
        self.hist_busy = set()
        self.hfetcher = HistFetcher()
        self.hfetcher.done.connect(self.on_hist)
        self.pfetcher = PlacesFetcher()
        self.pfetcher.done.connect(self.on_places)
        self.fetcher = Fetcher()
        self.fetcher.done.connect(self.on_data)
        if not offline:
            old = data.load_cache()
            if old:
                self.weather, self.updated = old
                self.cached = True
            self.refresh()
            self.refresh_timer = QTimer(self)
            self.refresh_timer.timeout.connect(self.refresh)
            self.apply_refresh()
        anim = QTimer(self)
        anim.timeout.connect(self.tick)
        anim.start(33)

    # ------------------------------ بيانات ------------------------------
    def apply_refresh(self):
        m = self.settings["refresh_min"]
        if m:
            self.refresh_timer.start(m * 60 * 1000)
        else:
            self.refresh_timer.stop()

    def wind_txt(self, kmh):
        return "%s %s" % data.fmt_wind(kmh, self.settings["wind"])

    def refresh(self):
        self.fetcher.start()
        self.fetch_extras()

    # ---------- الأماكن المضافة ----------
    def city(self, key):
        return next(c for c in data.CITIES + self.extra if c.key == key)

    def all_keys(self):
        return [c.key for c in data.CITIES + self.extra if c.key in self.weather]

    def merge_extras(self):
        self.weather = dict(self.weather)
        self.weather.update(self.extra_w)

    def fetch_extras(self, only=None):
        cities = only or list(self.extra)
        if cities and not self.offline:
            self.pfetcher.start(cities)

    def on_places(self, cities, result):
        if result:
            self.extra_w.update(result)
            self.merge_extras()
            if self.pending_sel in result:
                self.sel = self.pending_sel
                self.say("تمت إضافة " + self.city(self.sel).name)
        elif self.pending_sel and any(c.key == self.pending_sel for c in cities):
            self.say("تعذّر جلب طقس المكان — جرّب لاحقاً")
        self.pending_sel = None

    def add_place(self, d):
        for c in data.CITIES:      # قريب جداً من محافظة؟ نعرض المحافظة
            if abs(c.lat - d["lat"]) < 0.12 and abs(c.lon - d["lon"]) < 0.12:
                self.sel = c.key
                return
        if any(c.key == d["key"] for c in self.extra):
            self.sel = d["key"] if d["key"] in self.weather else self.sel
            return
        if len(self.extra) >= data.MAX_PLACES:
            self.say("الحد الأقصى %d أماكن — احذف مكاناً أولاً" % data.MAX_PLACES)
            return
        city = data.place_to_city(d)
        self.extra.append(city)
        self.dots[city.key] = project(city.lon, city.lat)
        self.persist_places()
        self.pending_sel = city.key
        self.say("جاري جلب طقس " + city.name + "…")
        self.fetch_extras([city])

    def remove_place(self, key):
        self.extra = [c for c in self.extra if c.key != key]
        self.extra_w.pop(key, None)
        self.weather = {k: v for k, v in self.weather.items() if k != key}
        if self.sel == key:
            self.sel = "baghdad"
        self.persist_places()
        self.say("تم الحذف من المحفوظات")

    def persist_places(self):
        try:
            data.save_places([{"key": c.key, "name": c.name, "lat": c.lat, "lon": c.lon} for c in self.extra])
        except OSError:
            pass

    def on_data(self, result):
        if result:
            self.weather, self.live, self.cached = result, True, False
            self.merge_extras()
            self.updated = dt.datetime.now()
            try:
                data.save_cache(result, self.updated)
            except OSError:
                pass
            self.say("تم تحديث الطقس")
        else:
            self.live = False
            if self.cached or self.updated:
                self.cached = True
                self.say("لا يوجد اتصال — آخر بيانات حقيقية (%s)" % data.age_ar(self.updated))
            else:
                self.say("لا يوجد اتصال — بيانات تجريبية")

    def want_history(self):
        key = self.sel
        if key in self.hist or key in self.hist_busy:
            return
        city = self.city(key)
        if self.offline:
            self.hist[key] = (data.demo_history(city), "demo", None)
            return
        fresh = data.load_history(key, max_age_h=12)
        if fresh:
            self.hist[key] = (fresh[0], "cache", fresh[1])
            return
        self.hist_busy.add(key)
        self.hfetcher.start(city)

    def on_hist(self, key, result):
        self.hist_busy.discard(key)
        if result:
            try:
                data.save_history(key, result)
            except OSError:
                pass
            self.hist[key] = (result, "live", dt.datetime.now())
            return
        old = data.load_history(key)
        if old:
            self.hist[key] = (old[0], "cache", old[1])
        else:
            city = self.city(key)
            self.hist[key] = (data.demo_history(city), "demo", None)

    def set_radar(self, radar, state, when):
        self.radar = (radar, state, when)
        self.radar_cache = {}
        self.radar_idx = radar["now"]

    def want_radar(self):
        if self.radar or self.radar_busy:
            return
        if self.offline:
            self.set_radar(data.demo_radar(), "demo", None)
            return
        fresh = data.load_radar(max_age_h=0.5)
        if fresh:
            self.set_radar(fresh[0], "cache", fresh[1])
            return
        self.radar_busy = True
        self.rfetcher.start()

    def on_radar(self, result):
        self.radar_busy = False
        if result:
            try:
                data.save_radar(result)
            except OSError:
                pass
            self.set_radar(result, "live", dt.datetime.now())
            return
        old = data.load_radar()
        if old:
            self.set_radar(old[0], "cache", old[1])
        else:
            self.set_radar(data.demo_radar(), "demo", None)

    def tick(self):
        self.t = self.clock.elapsed() / 1000.0
        if self.tab == "radar":
            self.want_radar()
            if self.radar and self.radar_playing and self.t - self.radar_last > 0.7:
                self.radar_last = self.t
                self.radar_idx = (self.radar_idx + 1) % len(self.radar[0]["times"])
        if self.tab == "stats":
            self.want_history()
        self.update()

    def say(self, msg):
        self.toast = (msg, self.t + 2.6)

    def fmt_t(self, c, deg=True):
        v = c if self.unit == "C" else c * 9 / 5 + 32
        return "%d%s" % (round(v), "°" if deg else "")

    def alerts(self):
        return [a["title"] + " — " + "، ".join(n for n, _ in a["cities"][:3])
                for a in data.compute_alerts(self.weather, self.settings["wind"])]

    # ------------------------------ أدوات رسم ------------------------------
    def font(self, px, bold=False):
        f = QFont("Tajawal")
        f.setPixelSize(int(px))
        f.setWeight(QFont.Bold if bold else QFont.Normal)
        return f

    def T(self, p, s, x, y, px, color=theme.TEXT, bold=False, al="r", shadow=False):
        """نص: (x,y)= نقطة الاتجاه (يمين/يسار/وسط) ومركز الارتفاع."""
        s = tr(s)
        f = self.font(px, bold)
        fm = QFontMetricsF(f)
        w, h = fm.horizontalAdvance(s) + 4, fm.height()
        left = x - w if al == "r" else (x if al == "l" else x - w / 2)
        rect = QRectF(left, y - h / 2, w, h)
        flags = Qt.AlignLeft | Qt.AlignAbsolute | Qt.AlignVCenter
        p.setFont(f)
        if shadow:
            p.setPen(C(0, 8, 20, 190))
            p.drawText(rect.translated(1.2, 1.6), flags, s)
        p.setPen(color)
        p.drawText(rect, flags, s)
        return rect

    def tw(self, s, px, bold=False):
        s = tr(s)
        return QFontMetricsF(self.font(px, bold)).horizontalAdvance(s)

    def glass(self, p, r, radius=26, tint=None):
        g = QLinearGradient(r.topLeft(), r.bottomLeft())
        g.setColorAt(0, tint or theme.CARD_TOP)
        g.setColorAt(1, theme.CARD_BOT)
        p.setPen(Qt.NoPen)
        p.setBrush(QBrush(g))
        p.drawRoundedRect(r, radius, radius)
        bg = QLinearGradient(r.topLeft(), r.bottomRight())
        bg.setColorAt(0, C(170, 225, 255, 120))
        bg.setColorAt(0.5, C(120, 190, 255, 38))
        bg.setColorAt(1, C(120, 190, 255, 70))
        p.setPen(QPen(QBrush(bg), 1.6))
        p.setBrush(Qt.NoBrush)
        p.drawRoundedRect(r, radius, radius)

    def button(self, p, rect, icon, action, active=False, badge=False):
        self.hits.append((rect, action))
        self.glass(p, rect, 20)
        if active:
            p.setPen(QPen(theme.ACCENT, 1.6))
            p.drawRoundedRect(rect, 20, 20)
        c = rect.center()
        icons.line_icon(p, icon, c.x(), c.y(), rect.width() * 0.5, theme.TEXT if not active else theme.ACCENT)
        if badge:
            p.setPen(QPen(C(10, 24, 44), 2))
            p.setBrush(theme.WARN)
            p.drawEllipse(QPointF(rect.right() - 14, rect.top() + 14), 6, 6)

    # ------------------------------ الرسم ------------------------------
    def paintEvent(self, _):
        p = QPainter(self)
        p.setRenderHints(QPainter.Antialiasing | QPainter.TextAntialiasing | QPainter.SmoothPixmapTransform)
        p.fillRect(self.rect(), C(3, 9, 18))
        s = min(self.width() / REF_W, self.height() / REF_H)
        self.s = s
        self.ox = (self.width() - REF_W * s) / 2
        self.oy = (self.height() - REF_H * s) / 2
        p.translate(self.ox, self.oy)
        p.scale(s, s)
        p.setClipRect(QRectF(0, 0, REF_W, REF_H))
        self.hits = []
        self.draw_background(p)
        self.draw_header(p)
        if self.tab == "forecast":
            self.draw_forecast(p)
        elif self.tab == "stats":
            self.draw_stats(p)
        elif self.tab == "alerts":
            self.draw_alerts(p)
        elif self.tab == "radar":
            self.draw_radar(p)
        else:
            self.draw_map(p)
            self.draw_layer_bar(p)
            self.draw_current(p)
            self.draw_hourly(p)
            self.draw_daily(p)
        self.draw_nav(p)
        self.draw_settings(p)
        self.draw_toast(p)
        p.end()

    def draw_background(self, p):
        g = QLinearGradient(0, 0, 0, REF_H)
        g.setColorAt(0, theme.BG_TOP)
        g.setColorAt(0.45, theme.BG_MID)
        g.setColorAt(1, theme.BG_BOT)
        p.fillRect(QRectF(0, 0, REF_W, REF_H), g)
        glow = QRadialGradient(QPointF(390, 590), 520)
        glow.setColorAt(0, C(40, 130, 200, 70))
        glow.setColorAt(1, C(40, 130, 200, 0))
        p.fillRect(QRectF(0, 0, REF_W, REF_H), glow)
        # غيوم بعيدة تمرّ ببطء
        for x0, y, r, sp, a in self.clouds:
            x = (x0 + self.t * sp) % (REF_W + 400) - 200
            for dx, dy, k in ((0, 0, 1), (-0.7, 0.1, 0.8), (0.75, 0.12, 0.85), (0.2, -0.3, 0.7)):
                rg = QRadialGradient(QPointF(x + dx * r, y + dy * r), r * k)
                rg.setColorAt(0, C(150, 180, 215, int(a)))
                rg.setColorAt(1, C(150, 180, 215, 0))
                p.setPen(Qt.NoPen)
                p.setBrush(QBrush(rg))
                p.drawEllipse(QPointF(x + dx * r, y + dy * r), r * k, r * k)

    def draw_header(self, p):
        self.button(p, BTN_BELL, "bell", ("bell",), badge=bool(self.alerts()))
        self.button(p, BTN_SEARCH, "search", ("search",))
        self.button(p, BTN_SETTINGS, "gear", ("settings",))
        icons.draw_weather(p, "partly", 508, 96, 78, self.t)
        self.T(p, "الأحوال الجوية", 462, 92, 42, theme.TEXT, True)
        self.T(p, "جمهورية العراق", 472, 152, 28, theme.TEXT_DIM)
        icons.line_icon(p, "pin", 496, 152, 26, theme.TEXT_DIM)

    # ---------- الخريطة ----------
    def draw_map(self, p):
        # توهج الحدود (خلف الأرض)
        for w, a in ((26, 16), (14, 30), (7, 60)):
            p.setPen(QPen(C(76, 201, 240, a), w, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
            p.setBrush(Qt.NoBrush)
            p.drawPath(self.border)
        p.setOpacity(0.5)
        p.drawPixmap(MAP_RECT, self.terrain_out, QRectF(self.terrain_out.rect()))
        p.setOpacity(1.0)
        p.drawPixmap(MAP_RECT, self.terrain, QRectF(self.terrain.rect()))
        p.save()
        p.setClipPath(self.border)
        # طبقة البيانات الملوّنة
        for c in data.CITIES:
            w = self.weather[c.key]
            col = self.layer_color(w)
            rg = QRadialGradient(self.dots[c.key], 120)
            col.setAlpha(78)
            rg.setColorAt(0, col)
            col.setAlpha(0)
            rg.setColorAt(1, col)
            p.setPen(Qt.NoPen)
            p.setBrush(QBrush(rg))
            p.drawEllipse(self.dots[c.key], 120, 120)
        self.draw_night_and_clouds(p)
        self.draw_rain(p)
        self.draw_dust(p)
        p.restore()
        self.draw_legend_and_compass(p)
        # الأنهار
        for i, line in enumerate(self.rivers):
            path = QPainterPath()
            path.moveTo(line[0])
            for q in line[1:]:
                path.lineTo(q)
            wd = 1.0 if i < 2 else 1.5
            for w, a in ((8 * wd, 30), (3.8 * wd, 80), (1.8 * wd, 230)):
                p.setPen(QPen(C(120, 205, 255, a), w, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
                p.setBrush(Qt.NoBrush)
                p.drawPath(path)
        # حد العراق المضيء
        p.setPen(QPen(C(160, 228, 255, 255), 2.4, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
        p.setBrush(Qt.NoBrush)
        p.drawPath(self.border)
        # المحافظات
        order = sorted(data.CITIES, key=lambda c: c.key == self.sel)
        for c in order:
            self.draw_city(p, c)
        for c in self.extra:
            if c.key in self.weather:
                self.draw_city(p, c)
        self.button(p, BTN_LOCATE, "locate", ("locate",))

    # ---------- طقس واقعي فوق الخريطة ----------
    def cover(self):
        v = [{"clear": 0.05, "partly": 0.4, "cloud": 0.8, "rain": 1.0, "storm": 1.0, "fog": 0.9, "snow": 0.8}[w.kind]
             for w in self.weather.values()]
        return sum(v) / len(v)

    def storm_flash(self):
        if not any(w.kind == "storm" for w in self.weather.values()):
            return 0.0
        ph = (self.t * 0.31) % 1.0
        if ph < 0.05:
            return 1.0 - ph / 0.05
        if 0.11 < ph < 0.15:
            return 0.6 * (1 - (ph - 0.11) / 0.04)
        return 0.0

    def draw_night_and_clouds(self, p):
        cov = self.cover()
        r = MAP_RECT
        p.setPen(Qt.NoPen)
        for tex, sp, op in ((self.cloudtex, 7.0, 0.5), (self.cloudtex2, -4.0, 0.38)):
            off = (self.t * sp) % (tex.width() - r.width())
            p.setOpacity(min(0.8, (0.12 + cov * 0.9) * op))
            p.drawPixmap(QPointF(r.x() - off, r.y() - (tex.height() - r.height()) / 2), tex)
        p.setOpacity(1.0)
        base = self.weather["baghdad"]
        if not base.is_day:
            p.fillRect(r, C(4, 12, 34, 120))
            for c in data.CITIES:  # أضواء المدن
                d = self.dots[c.key]
                rg = QRadialGradient(d, 20)
                rg.setColorAt(0, C(255, 210, 120, 150))
                rg.setColorAt(1, C(255, 190, 90, 0))
                p.setBrush(QBrush(rg))
                p.drawEllipse(d, 20, 20)
        fl = self.storm_flash()
        if fl:
            p.fillRect(r, C(210, 225, 255, int(70 * fl)))

    def rain_level(self, w):
        if self.layer == "rain":
            return w.rain / 100.0 if w.rain >= 22 else 0.0
        return {"storm": 0.95, "rain": 0.7}.get(w.kind, 0.0)

    def draw_rain(self, p):
        R = 108
        for c in data.CITIES:
            lv = self.rain_level(self.weather[c.key])
            if lv <= 0:
                continue
            d = self.dots[c.key]
            sh = QRadialGradient(d, R * 1.5)
            sh.setColorAt(0, C(10, 25, 60, int(120 * lv)))
            sh.setColorAt(1, C(10, 25, 60, 0))
            p.setPen(Qt.NoPen)
            p.setBrush(QBrush(sh))
            p.drawEllipse(d, R * 1.5, R * 1.5)
            n = int(14 + 56 * lv)
            pen = QPen(C(190, 225, 255, 200), 1.9, Qt.SolidLine, Qt.RoundCap)
            for i, (ox, oy, sp, ph, ln) in enumerate(self.drops[c.key][:n]):
                f = (ph + self.t * 0.9 * sp) % 1.0
                x = d.x() + ox * R - f * 14
                y = d.y() - R + f * R * 2.3 + oy * 0
                dist = math.hypot(x - d.x(), y - d.y())
                if dist > R:
                    continue
                a = int(255 * (1 - dist / R) ** 0.5 * min(1, f * 6))
                pen.setColor(C(190, 225, 255, a))
                p.setPen(pen)
                p.drawLine(QPointF(x, y), QPointF(x - ln * 0.4, y + ln * 1.5))
                if i % 2 == 0:   # تموّج عند السقوط
                    g = (ph * 3 + self.t * 0.7 * sp) % 1.0
                    rx = d.x() + ox * R * 0.9
                    ry = d.y() + oy * R * 0.9
                    if math.hypot(rx - d.x(), ry - d.y()) < R * 0.9:
                        p.setPen(QPen(C(190, 225, 255, int(150 * (1 - g))), 1.1))
                        p.setBrush(Qt.NoBrush)
                        p.drawEllipse(QPointF(rx, ry), 2 + g * 9, (2 + g * 9) * 0.45)

    def draw_dust(self, p):
        if self.layer != "dust":
            return
        for c in data.CITIES:
            pm = self.weather[c.key].pm10 or 0
            if pm < 80:
                continue
            lv = min(1.0, pm / 350)
            d = self.dots[c.key]
            col = theme.ramp(theme.DUST_RAMP, pm)
            n = int(12 + 50 * lv)
            p.setPen(Qt.NoPen)
            for i, (ox, oy, sp, ph, ln) in enumerate(self.drops[c.key][:n]):
                f = (ph + self.t * 0.08 * sp) % 1.0
                x = d.x() - 110 + f * 220
                y = d.y() + oy * 80 + math.sin(self.t * sp + ph * 6.28) * 6
                a = int(190 * math.sin(f * math.pi) * (1 - abs(oy) * 0.5))
                col.setAlpha(max(0, a))
                p.setBrush(col)
                p.drawEllipse(QPointF(x, y), 1.4 + ln * 0.08, 1.4 + ln * 0.08)

    def draw_legend_and_compass(self, p):
        stops = {"temp": (theme.TEMP_RAMP, 0, 42, "°"), "wind": (theme.WIND_RAMP, 0, 50, " " + data.WIND_UNITS[self.settings["wind"]][1]),
                 "humidity": (theme.HUM_RAMP, 0, 100, "%"), "rain": (theme.RAIN_RAMP, 0, 100, "%"),
                 "dust": (theme.DUST_RAMP, 0, 400, " µg")}[self.layer]
        ramp, lo, hi, u = stops
        x0, y0, w, h = 44, 962, 210, 9
        g = QLinearGradient(x0, 0, x0 + w, 0)
        for i in range(9):
            g.setColorAt(i / 8, theme.ramp(ramp, lo + (hi - lo) * i / 8))
        p.setPen(QPen(C(255, 255, 255, 60), 1))
        p.setBrush(QBrush(g))
        p.drawRoundedRect(QRectF(x0, y0, w, h), 4.5, 4.5)
        lv = (lambda v: self.fmt_t(v) if self.layer == "temp" else "%d%s" % (v, u))
        self.T(p, lv(lo), x0, y0 + 24, 16, theme.TEXT_DIM, False, "l")
        self.T(p, lv(hi), x0 + w, y0 + 24, 16, theme.TEXT_DIM, False, "r")
        # بوصلة
        cx, cy = 700, 262
        p.setPen(QPen(C(160, 215, 255, 120), 1.2))
        p.setBrush(C(6, 20, 40, 150))
        p.drawEllipse(QPointF(cx, cy), 24, 24)
        a = QPainterPath()
        a.moveTo(cx, cy - 19)
        a.lineTo(cx + 6, cy + 4)
        a.lineTo(cx, cy)
        a.lineTo(cx - 6, cy + 4)
        a.closeSubpath()
        p.setPen(Qt.NoPen)
        p.setBrush(theme.ACCENT)
        p.drawPath(a)
        self.T(p, "N", cx, cy - 36, 15, theme.TEXT_DIM, True, "c")

    def layer_color(self, w):
        if self.layer == "temp":
            return theme.ramp(theme.TEMP_RAMP, w.temp)
        if self.layer == "wind":
            return theme.ramp(theme.WIND_RAMP, w.wind)
        if self.layer == "humidity":
            return theme.ramp(theme.HUM_RAMP, w.hum)
        if self.layer == "dust":
            return theme.ramp(theme.DUST_RAMP, w.pm10 or 0)
        return theme.ramp(theme.RAIN_RAMP, w.rain)

    def draw_city(self, p, c):
        w = self.weather[c.key]
        dot = self.dots[c.key]
        sel = c.key == self.sel
        big = 1.18 if sel else 1.0
        # القيمة حسب الطبقة
        if self.layer == "temp":
            val, unit = self.fmt_t(w.temp), ""
        elif self.layer == "wind":
            val, unit = data.fmt_wind(w.wind, self.settings["wind"])[0], " " + data.WIND_UNITS[self.settings["wind"]][1]
        elif self.layer == "humidity":
            val, unit = "%d%%" % round(w.hum), ""
        elif self.layer == "dust":
            val, unit = ("%d" % round(w.pm10) if w.pm10 is not None else "—"), " µg"
        else:
            val, unit = "%d%%" % round(w.rain), ""
        npx, vpx, ipx = 21 * big, 30 * big, 46 * big
        vw = self.tw(val, vpx, True) + (self.tw(unit, 15) if unit else 0)
        nw = self.tw(c.name, npx, True)
        bx = dot.x() + c.dx
        by = dot.y() + c.dy
        if c.side == "R":
            nx, vx, ax = bx, bx, "l"
            icx = bx + vw + 8 + ipx * 0.5
            rect = QRectF(bx, by - 30 * big, max(nw, vw + ipx + 8), 62 * big)
        else:
            nx, vx, ax = bx, bx, "r"
            icx = bx - vw - 8 - ipx * 0.5
            rect = QRectF(bx - max(nw, vw + ipx + 8), by - 30 * big, max(nw, vw + ipx + 8), 62 * big)
        self.hits.append((rect.united(QRectF(dot.x() - 18, dot.y() - 18, 36, 36)), ("city", c.key)))
        # نقطة الموقع
        if sel:
            pulse = (self.t * 0.9) % 1.0
            p.setPen(QPen(C(76, 201, 240, int(200 * (1 - pulse))), 2))
            p.setBrush(Qt.NoBrush)
            p.drawEllipse(dot, 14 + pulse * 22, 14 + pulse * 22)
            rg = QRadialGradient(dot, 26)
            rg.setColorAt(0, C(76, 201, 240, 150))
            rg.setColorAt(1, C(76, 201, 240, 0))
            p.setPen(Qt.NoPen)
            p.setBrush(QBrush(rg))
            p.drawEllipse(dot, 26, 26)
            p.setPen(QPen(theme.ACCENT, 3.2))
            p.setBrush(C(6, 22, 44))
            p.drawEllipse(dot, 11, 11)
            p.setPen(Qt.NoPen)
            p.setBrush(C(255, 255, 255))
            p.drawEllipse(dot, 4.6, 4.6)
        else:
            p.setPen(QPen(C(0, 10, 24, 150), 1.5))
            p.setBrush(C(235, 247, 255, 230))
            p.drawEllipse(dot, 3.6, 3.6)
        # الاسم والقيمة
        self.T(p, c.name, nx, by - 15 * big, npx, theme.TEXT, True, ax, shadow=True)
        vr = self.T(p, val, vx, by + 14 * big, vpx, theme.TEXT, True, ax, shadow=True)
        if unit:
            ux = vr.right() if ax == "l" else vr.left()
            self.T(p, unit, ux + 2 if ax == "l" else ux - 2, by + 20 * big, 15, theme.TEXT_DIM, False, ax, shadow=True)
        # الأيقونة
        if self.layer in ("temp", "rain"):
            kind = w.kind if self.layer == "temp" else ("rain" if w.rain >= 40 else w.kind)
            icons.draw_weather(p, kind, icx, by + 6 * big, ipx, self.t, not w.is_day)
        elif self.layer == "wind":
            p.save()
            p.translate(icx, by + 8 * big)
            p.rotate(w.wdir + 180 - 270)
            icons.line_icon(p, "arrow_left", 0, 0, ipx * 0.7, theme.ramp(theme.WIND_RAMP, w.wind + 10), 3.4)
            p.restore()
        elif self.layer == "dust":
            icons.line_icon(p, "dust", icx, by + 8 * big, ipx * 0.7, theme.ramp(theme.DUST_RAMP, (w.pm10 or 0) + 20), 3.4)
        else:
            icons.line_icon(p, "drop", icx, by + 6 * big, ipx * 0.62, C(120, 200, 255), 3.2)

    def draw_layer_bar(self, p):
        self.glass(p, LAYER_BAR, 35)
        for key, label, icon, hit, cx in LAYERS:
            self.hits.append((hit, ("layer", key)))
            on = key == self.layer
            if on:
                pill = QRectF(hit.x() + 2, hit.y() + 5, hit.width() - 4, hit.height() - 10)
                g = QLinearGradient(pill.topLeft(), pill.bottomRight())
                g.setColorAt(0, C(38, 120, 190, 235))
                g.setColorAt(1, C(24, 74, 140, 235))
                p.setPen(QPen(C(120, 215, 255, 230), 1.8))
                p.setBrush(QBrush(g))
                p.drawRoundedRect(pill, 30, 30)
            col = theme.TEXT if on else theme.TEXT_DIM
            tw = self.tw(label, 22, on)
            total = tw + 8 + 28
            x0 = cx - total / 2
            self.T(p, label, x0, hit.center().y(), 22, col, on, "l")
            icons.line_icon(p, icon, x0 + tw + 8 + 14, hit.center().y(), 30, theme.ACCENT if on else col, 2.6)

    # ---------- البطاقات ----------
    def draw_current(self, p):
        c = self.city(self.sel)
        w = self.weather[c.key]
        r = CARD_CUR
        p.save()
        path = QPainterPath()
        path.addRoundedRect(r, 28, 28)
        p.setClipPath(path)
        base = QLinearGradient(r.topLeft(), r.bottomLeft())
        base.setColorAt(0, C(16, 44, 78))
        base.setColorAt(1, C(10, 30, 58))
        p.fillRect(r, base)
        self.skyline(p, r, w)
        fade = QLinearGradient(870, 0, 1060, 0)
        fade.setColorAt(0, C(14, 40, 70, 255))
        fade.setColorAt(1, C(14, 40, 70, 0))
        p.fillRect(QRectF(r.x(), r.y(), 520 + 0, 280), QBrush(fade))
        p.fillRect(QRectF(r.x(), r.y(), 107 + 0, 280), C(14, 40, 70, 255))
        p.restore()
        self.glass(p, r, 28, C(40, 90, 140, 40))

        icons.line_icon(p, "pin", 889, 101, 28, theme.TEXT)
        self.T(p, c.name, 868, 101, 32, theme.TEXT, True)
        feels = w.temp if w.feels is None else w.feels
        self.T(p, "الآن · تُحسّ كـ " + self.fmt_t(feels), 800, 146, 23, theme.TEXT_DIM, False, "l")
        self.T(p, self.fmt_t(w.temp), 798, 222, 100, theme.TEXT, True, "l")
        tw_ = self.tw(self.fmt_t(w.temp), 100, True)
        icons.draw_weather(p, w.kind, 798 + tw_ + 62, 218, 118, self.t, not w.is_day)
        self.T(p, data.KIND_AR[w.kind], 808, 292, 29, theme.TEXT, True, "l")
        # شارة مباشر/تجريبي
        label = "مباشر" if self.live else ("محفوظ " + data.age_ar(self.updated) if self.cached else "تجريبي")
        cw = self.tw(label, 17, True) + 44
        chip = QRectF(1164 - cw, 84, cw, 28)
        p.setPen(Qt.NoPen)
        p.setBrush(C(6, 20, 40, 170))
        p.drawRoundedRect(chip, 14, 14)
        col = theme.OK if self.live else (theme.ACCENT if self.cached else theme.GOLD)
        p.setBrush(col)
        p.drawEllipse(QPointF(chip.right() - 15, chip.center().y()), 4.5, 4.5)
        self.T(p, label, chip.right() - 26, chip.center().y(), 17, theme.TEXT, True)
        if w.sunrise:
            self.T(p, "شروق %s  ·  غروب %s  ·  أمطار %.1f مم" % (w.sunrise, w.sunset, w.mm), 808, 326, 18,
                   theme.TEXT_DIM, False, "l", shadow=True)
        # الإحصائيات
        p.setPen(QPen(C(160, 210, 255, 45), 1))
        p.drawLine(QPointF(790, 345), QPointF(1158, 345))
        stats = [("drop", "الرطوبة", "%d%%" % round(w.hum), 830),
                 ("wind", "الرياح", data.fmt_wind(w.wind, self.settings["wind"])[0], 920),
                 ("gauge", "الضغط", "%d" % round(w.pres), 1010),
                 ("sun", "UV", "%d %s" % (round(w.uv), data.uv_level(w.uv)), 1108)]
        for icon, lab, val, cx in stats:
            lw = self.tw(lab, 19)
            x0 = cx - (lw + 8 + 22) / 2
            self.T(p, lab, x0, 372, 19, theme.TEXT_DIM, False, "l")
            icons.line_icon(p, icon, x0 + lw + 8 + 11, 372, 22, theme.TEXT_DIM, 2.0)
            if icon == "wind":
                nw_ = self.tw(val, 26, True)
                uw_ = self.tw(data.WIND_UNITS[self.settings["wind"]][1], 20)
                x0_ = cx - (nw_ + 8 + uw_) / 2
                self.T(p, val, x0_, 408, 26, theme.TEXT, True, "l")
                self.T(p, data.WIND_UNITS[self.settings["wind"]][1], x0_ + nw_ + 8, 410, 20, theme.TEXT_DIM, False, "l")
            else:
                self.T(p, val, cx, 408, 24 if icon != "sun" else 20, theme.TEXT, True, "c")

    def skyline(self, p, r, w):
        sky = QRectF(880, r.y(), r.right() - 880, 270)
        p.save()
        p.setClipRect(sky)
        g = QLinearGradient(sky.topLeft(), sky.bottomLeft())
        if w.is_day:
            g.setColorAt(0, C(52, 86, 130))
            g.setColorAt(0.6, C(110, 150, 190))
            g.setColorAt(1, C(180, 200, 214))
        else:
            g.setColorAt(0, C(14, 26, 50))
            g.setColorAt(0.65, C(32, 56, 92))
            g.setColorAt(1, C(84, 100, 128))
        p.fillRect(sky, g)
        cover = {"clear": 0.12, "partly": 0.5, "cloud": 0.9, "rain": 1.0, "storm": 1.0, "fog": 0.9, "snow": 0.9}[w.kind]
        dark = 1.0 if w.kind in ("rain", "storm") else 0.55
        for i in range(9):
            x = (i * 90 + self.t * (5 + i % 3 * 2)) % 420 + 800
            y = 100 + (i * 37) % 130
            a = int(120 * cover * (0.5 + (i % 3) * 0.25))
            for dx, dy, rr in ((0, 0, 60), (-45, 10, 42), (48, 14, 46)):
                rg = QRadialGradient(QPointF(x + dx, y + dy), rr)
                cc = C(int(200 - 90 * dark), int(210 - 85 * dark), int(228 - 70 * dark), a)
                rg.setColorAt(0, cc)
                cc.setAlpha(0)
                rg.setColorAt(1, cc)
                p.setPen(Qt.NoPen)
                p.setBrush(QBrush(rg))
                p.drawEllipse(QPointF(x + dx, y + dy), rr, rr)
        ground = 335
        # مباني
        for i, (x, h, wd) in enumerate(self.towers):
            p.setPen(Qt.NoPen)
            p.setBrush(C(24, 38, 58) if w.is_day else C(14, 24, 42))
            p.drawRect(QRectF(x, ground - h, wd, h))
            if not w.is_day:
                p.setBrush(C(255, 214, 130, 150))
                for yy in range(int(ground - h + 6), int(ground - 4), 9):
                    for xx in range(int(x + 3), int(x + wd - 3), 6):
                        if (xx * 7 + yy * 13 + i) % 5 == 0:
                            p.drawRect(QRectF(xx, yy, 2.4, 3))
        # برج بغداد
        tx = 1128
        body = QPainterPath()
        body.moveTo(tx - 9, ground)
        body.lineTo(tx - 4, 215)
        body.lineTo(tx - 2.2, 150)
        body.lineTo(tx, 112)
        body.lineTo(tx + 2.2, 150)
        body.lineTo(tx + 4, 215)
        body.lineTo(tx + 9, ground)
        body.closeSubpath()
        p.setBrush(C(22, 34, 52))
        p.setPen(Qt.NoPen)
        p.drawPath(body)
        for cy_, rx, ry in ((228, 31, 10), (202, 17, 6.5)):
            rg = QLinearGradient(tx - rx, 0, tx + rx, 0)
            rg.setColorAt(0, C(18, 28, 44))
            rg.setColorAt(0.7, C(40, 58, 84))
            rg.setColorAt(1, C(120, 150, 185))
            p.setBrush(QBrush(rg))
            p.drawEllipse(QPointF(tx, cy_), rx, ry)
            p.setBrush(C(255, 220, 150, 200 if not w.is_day else 90))
            for k in range(-3, 4):
                p.drawRect(QRectF(tx + k * rx / 4.2 - 1, cy_ - 2, 2.2, 2.6))
        p.setBrush(C(255, 120, 90, 230))
        p.drawEllipse(QPointF(tx, 112), 2.2, 2.2)
        # مطر وصواعق فوق بغداد
        if w.kind in ("rain", "storm"):
            pen = QPen(C(200, 225, 255, 150), 1.2, Qt.SolidLine, Qt.RoundCap)
            p.setPen(pen)
            nn = 70 if w.kind == "rain" else 110
            for i in range(nn):
                f = (i * 0.6180339 + self.t * (0.9 + (i % 5) * 0.12)) % 1.0
                x = sky.x() + ((i * 37) % 100) / 100 * (sky.width() + 40) - f * 26
                y = sky.y() - 20 + f * (ground - sky.y() + 30)
                p.drawLine(QPointF(x, y), QPointF(x - 5, y + 16))
        if w.kind == "storm":
            ph = (self.t * 0.31) % 1.0
            if ph < 0.05 or 0.11 < ph < 0.15:
                k = 1.0 if ph < 0.05 else 0.6
                p.fillRect(sky, C(220, 232, 255, int(110 * k)))
                bolt = QPainterPath()
                bx, by = 1010, sky.y()
                bolt.moveTo(bx, by)
                for j, (ddx, ddy) in enumerate(((-14, 40), (12, 30), (-18, 42), (10, 34), (-8, 40), (14, 30))):
                    bx += ddx
                    by += ddy
                    bolt.lineTo(bx, by)
                p.setPen(QPen(C(255, 255, 240, int(255 * k)), 2.4, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
                p.setBrush(Qt.NoBrush)
                p.drawPath(bolt)
        # ضباب الأفق
        hg = QLinearGradient(0, ground - 60, 0, ground + 6)
        hg.setColorAt(0, C(160, 190, 220, 0))
        hg.setColorAt(1, C(160, 190, 220, 90))
        p.fillRect(QRectF(sky.x(), ground - 60, sky.width(), 66), hg)
        p.restore()

    def draw_hourly(self, p):
        r = CARD_HOUR
        w = self.weather[self.sel]
        self.glass(p, r, 28)
        self.T(p, "التنبؤ خلال الساعات القادمة", 1162, 486, 26, theme.TEXT, True)
        icons.line_icon(p, "arrow_left", 793, 486, 26, theme.TEXT, 2.6)
        p.setPen(QPen(C(160, 210, 255, 40), 1))
        p.drawLine(QPointF(786, 520), QPointF(1160, 520))
        xs = [1138, 1058, 977, 896, 815]
        for x, (lab, t_, code, day) in zip(xs, w.hourly):
            on = lab == "الآن"
            if on:
                p.setPen(Qt.NoPen)
                p.setBrush(C(76, 201, 240, 34))
                p.drawRoundedRect(QRectF(x - 36, 530, 72, 124), 22, 22)
            self.T(p, lab, x, 548, 19, theme.TEXT if on else theme.TEXT_DIM, on, "c")
            icons.draw_weather(p, data.code_to_kind(code), x, 592, 52, self.t, not day)
            self.T(p, self.fmt_t(t_), x, 632, 26, theme.TEXT, True, "c")

    def draw_daily(self, p):
        r = CARD_DAY
        w = self.weather[self.sel]
        self.glass(p, r, 28)
        self.T(p, "التنبؤ لخمسة أيام", 1162, 705, 26, theme.TEXT, True)
        icons.line_icon(p, "arrow_left", 793, 705, 26, theme.TEXT, 2.6)
        ys = [775, 836, 897, 958, 1019]
        lo = min(d[2] for d in w.daily[:5])
        hi = max(d[1] for d in w.daily[:5])
        for i, (y, (day, mx, mn, code)) in enumerate(zip(ys, w.daily)):
            if i:
                p.setPen(QPen(C(160, 210, 255, 34), 1))
                p.drawLine(QPointF(790, y - 30), QPointF(1158, y - 30))
            self.T(p, day, 1162, y, 27, theme.TEXT, True)
            icons.draw_weather(p, data.code_to_kind(code), 985, y, 56, self.t)
            # شريط المدى
            span = max(1, hi - lo)
            bx0, bw = 800, 120
            a = bx0 + (mn - lo) / span * bw * 0.6
            b = bx0 + bw * 0.4 + (mx - lo) / span * bw * 0.6
            p.setPen(Qt.NoPen)
            p.setBrush(C(255, 255, 255, 22))
            p.drawRoundedRect(QRectF(bx0, y + 20, bw, 5), 2.5, 2.5)
            gr = QLinearGradient(a, 0, b, 0)
            gr.setColorAt(0, theme.ramp(theme.TEMP_RAMP, mn))
            gr.setColorAt(1, theme.ramp(theme.TEMP_RAMP, mx))
            p.setBrush(QBrush(gr))
            p.drawRoundedRect(QRectF(a, y + 20, max(8, b - a), 5), 2.5, 2.5)
            self.T(p, "\u202d%s / %s\u202c" % (self.fmt_t(mx), self.fmt_t(mn)), 796, y - 6, 26, theme.TEXT, True, "l")

    # ---------- الشريط السفلي ----------
    # ---------- تبويب التنبؤ ----------
    def draw_forecast(self, p):
        city = self.city(self.sel)
        w = self.weather[self.sel]
        self.T(p, "التنبؤ التفصيلي — " + city.name, 1160, 215, 34, theme.TEXT, True)
        self.button(p, QRectF(28, 190, 56, 56), "arrow_left", ("shift", 1))
        self.button(p, QRectF(96, 190, 56, 56), "arrow_right", ("shift", -1))
        # ---- مخطط 48 ساعة ----
        card = QRectF(20, 262, 1153, 400)
        self.glass(p, card, 28)
        self.T(p, "درجة الحرارة خلال 48 ساعة", 1150, 292, 24, theme.TEXT, True)
        h = w.hourly48
        if len(h) >= 2:
            x1, x0 = 1120.0, 70.0          # الآن على اليمين (اتجاه العربية)
            yt, yb = 372.0, 560.0
            temps = [e[1] for e in h]
            lo, hi = min(temps) - 2, max(temps) + 2
            X = lambda i: x1 - i / (len(h) - 1) * (x1 - x0)
            Y = lambda v: yb - (v - lo) / (hi - lo) * (yb - yt)
            step = (x1 - x0) / (len(h) - 1)
            p.setPen(Qt.NoPen)
            for i, e in enumerate(h):          # ظلال الليل
                if not e[3]:
                    p.setBrush(C(2, 10, 30, 70))
                    p.drawRect(QRectF(X(i) - step / 2, yt - 24, step, yb - yt + 90))
            p.setPen(QPen(C(160, 210, 255, 26), 1))
            for k in range(5):                 # خطوط شبكة
                y = yt + (yb - yt) * k / 4
                p.drawLine(QPointF(x0, y), QPointF(x1, y))
                self.T(p, "%d°" % round((hi - (hi - lo) * k / 4) if self.unit == "C" else (hi - (hi - lo) * k / 4) * 9 / 5 + 32),
                       x0 - 14, y, 17, theme.TEXT_DIM, False, "r")
            path = QPainterPath()
            path.moveTo(X(0), Y(h[0][1]))
            for i in range(1, len(h)):
                mx = (X(i - 1) + X(i)) / 2
                path.cubicTo(mx, Y(h[i - 1][1]), mx, Y(h[i][1]), X(i), Y(h[i][1]))
            area = QPainterPath(path)
            area.lineTo(X(len(h) - 1), yb)
            area.lineTo(X(0), yb)
            ag = QLinearGradient(0, yt, 0, yb)
            ag.setColorAt(0, C(76, 201, 240, 110))
            ag.setColorAt(1, C(76, 201, 240, 0))
            p.setPen(Qt.NoPen)
            p.setBrush(QBrush(ag))
            p.drawPath(area)
            p.setBrush(Qt.NoBrush)
            p.setPen(QPen(C(120, 215, 255, 60), 9, Qt.SolidLine, Qt.RoundCap))
            p.drawPath(path)
            lg = QLinearGradient(0, yt, 0, yb)
            lg.setColorAt(0, theme.ramp(theme.TEMP_RAMP, hi))
            lg.setColorAt(1, theme.ramp(theme.TEMP_RAMP, lo))
            p.setPen(QPen(QBrush(lg), 3.4, Qt.SolidLine, Qt.RoundCap))
            p.drawPath(path)
            for i, e in enumerate(h):
                if i % 6 == 0:                 # قيمة + أيقونة كل 6 ساعات
                    p.setPen(QPen(C(255, 255, 255, 90), 1))
                    p.setBrush(theme.TEXT)
                    p.drawEllipse(QPointF(X(i), Y(e[1])), 4.5, 4.5)
                    icons.draw_weather(p, data.code_to_kind(e[2]), X(i), Y(e[1]) - 46, 44, self.t, not e[3])
                    self.T(p, self.fmt_t(e[1]), X(i), Y(e[1]) + 22, 20, theme.TEXT, True, "c", shadow=True)
                if i % 3 == 0 or i == len(h) - 1:
                    lab = "الآن" if i == 0 else "%02d" % e[0]
                    self.T(p, lab, X(i), yb + 20, 17, theme.TEXT if i == 0 else theme.TEXT_DIM, i == 0, "c")
                if e[5] and i > 0:             # فاصل اليوم
                    p.setPen(QPen(C(160, 210, 255, 70), 1, Qt.DashLine))
                    p.drawLine(QPointF(X(i), yt - 24), QPointF(X(i), yb + 80))
                    self.T(p, e[5], X(i) - 6, yt - 14, 17, theme.ACCENT, True, "r")
                # أعمدة احتمال المطر
                bh = e[4] / 100 * 36
                if bh > 1:
                    p.setPen(Qt.NoPen)
                    p.setBrush(C(110, 170, 255, 170))
                    p.drawRoundedRect(QRectF(X(i) - step * 0.3, yb + 78 - bh, step * 0.6, bh), 2, 2)
            self.T(p, "احتمال المطر", 1150, yb + 52, 17, theme.RAIN, False, "r")
        # ---- 7 أيام ----
        card = QRectF(20, 682, 1153, 430)
        self.glass(p, card, 28)
        self.T(p, "التنبؤ لسبعة أيام", 1150, 712, 24, theme.TEXT, True)
        days = w.daily[:7]
        lo = min(d[2] for d in days)
        hi = max(d[1] for d in days)
        for i, (day, mx_, mn_, code) in enumerate(days):
            y = 760 + i * 49
            if i:
                p.setPen(QPen(C(160, 210, 255, 30), 1))
                p.drawLine(QPointF(40, y - 25), QPointF(1153, y - 25))
            self.T(p, day, 1150, y, 24, theme.TEXT, True)
            icons.draw_weather(p, data.code_to_kind(code), 930, y, 44, self.t)
            rn = w.rain7[i] if i < len(w.rain7) else 0
            mm = w.mm7[i] if i < len(w.mm7) else 0
            self.T(p, "%d%%" % round(rn), 830, y, 20, theme.RAIN if rn >= 30 else theme.TEXT_DIM, rn >= 30, "c")
            self.T(p, "%.1f مم" % mm, 740, y, 18, theme.TEXT_DIM, False, "c")
            bx0, bw = 140, 440
            span = max(1, hi - lo)
            a = bx0 + (mn_ - lo) / span * bw
            b = bx0 + (mx_ - lo) / span * bw
            p.setPen(Qt.NoPen)
            p.setBrush(C(255, 255, 255, 22))
            p.drawRoundedRect(QRectF(bx0, y - 3, bw, 6), 3, 3)
            gr = QLinearGradient(a, 0, max(a + 8, b), 0)
            gr.setColorAt(0, theme.ramp(theme.TEMP_RAMP, mn_))
            gr.setColorAt(1, theme.ramp(theme.TEMP_RAMP, mx_))
            p.setBrush(QBrush(gr))
            p.drawRoundedRect(QRectF(a, y - 3, max(8, b - a), 6), 3, 3)
            self.T(p, self.fmt_t(mn_), bx0 - 14, y, 22, theme.TEXT_DIM, False, "r")
            self.T(p, self.fmt_t(mx_), bx0 + bw + 14, y, 22, theme.TEXT, True, "l")

    # ---------- تبويب الرادار ----------
    def radar_pixmap(self, idx):
        if idx in self.radar_cache:
            return self.radar_cache[idx]
        radar = self.radar[0]
        n = data.GRID_N
        img = QImage(n, n, QImage.Format_ARGB32)
        for r_ in range(n):
            for c_ in range(n):
                pr = radar["precip"][idx][r_][c_]
                cl = radar["cloud"][idx][r_][c_]
                if pr >= 0.1:
                    col = theme.ramp(theme.RADAR_RAMP, pr)
                    col.setAlpha(int(min(235, 110 + pr * 28)))
                else:
                    col = QColor(232, 240, 250, int(max(0, cl - 15) / 85 * 150))
                img.setPixelColor(c_, r_, col)
        pm = QPixmap.fromImage(img.scaled(380, 386, Qt.IgnoreAspectRatio, Qt.SmoothTransformation))
        self.radar_cache[idx] = pm
        return pm

    def draw_radar(self, p):
        self.want_radar()
        # الخريطة (أساس)
        for w_, a in ((26, 16), (14, 30), (7, 60)):
            p.setPen(QPen(C(76, 201, 240, a), w_, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
            p.setBrush(Qt.NoBrush)
            p.drawPath(self.border)
        p.setOpacity(0.5)
        p.drawPixmap(MAP_RECT, self.terrain_out, QRectF(self.terrain_out.rect()))
        p.setOpacity(1.0)
        p.drawPixmap(MAP_RECT, self.terrain, QRectF(self.terrain.rect()))
        p.fillRect(MAP_RECT, C(2, 8, 24, 70))
        if not self.radar:
            self.T(p, "جاري تحميل بيانات الرادار…", 380, 560, 28, theme.TEXT_DIM, True, "c")
            return
        radar, state, when = self.radar
        n = len(radar["times"])
        idx = min(self.radar_idx, n - 1)
        # صورة الإطار فوق العراق (نقاط الشبكة = مراكز الخلايا)
        dlon = (data.RADAR_LONS[-1] - data.RADAR_LONS[0]) / (data.GRID_N - 1)
        dlat = (data.RADAR_LATS[0] - data.RADAR_LATS[-1]) / (data.GRID_N - 1)
        tl = project(data.RADAR_LONS[0] - dlon / 2, data.RADAR_LATS[0] + dlat / 2)
        br = project(data.RADAR_LONS[-1] + dlon / 2, data.RADAR_LATS[-1] - dlat / 2)
        p.save()
        p.setClipPath(self.border)
        p.drawPixmap(QRectF(tl, br), self.radar_pixmap(idx), QRectF(self.radar_pixmap(idx).rect()))
        p.restore()
        for line in self.rivers[:2]:
            path = QPainterPath()
            path.moveTo(line[0])
            for q in line[1:]:
                path.lineTo(q)
            p.setPen(QPen(C(120, 205, 255, 70), 1.4))
            p.setBrush(Qt.NoBrush)
            p.drawPath(path)
        p.setPen(QPen(C(160, 228, 255, 255), 2.4, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
        p.drawPath(self.border)
        for c in data.CITIES:
            d = self.dots[c.key]
            p.setPen(QPen(C(0, 10, 24, 150), 1.2))
            p.setBrush(C(235, 247, 255, 230))
            p.drawEllipse(d, 3.2, 3.2)
            self.T(p, c.name, d.x(), d.y() - 14, 16, theme.TEXT, False, "c", shadow=True)
        # ---- بطاقة المعلومات ----
        card = QRectF(763, 190, 420, 360)
        self.glass(p, card, 28)
        self.T(p, "الرادار الجوي", 1160, 228, 32, theme.TEXT, True)
        label = {"live": "مباشر", "cache": "محفوظ " + (data.age_ar(when) if when else ""), "demo": "تجريبي"}[state]
        col = {"live": theme.OK, "cache": theme.ACCENT, "demo": theme.GOLD}[state]
        cw = self.tw(label, 17, True) + 44
        chip = QRectF(790, 212, cw, 30)
        p.setPen(Qt.NoPen)
        p.setBrush(C(6, 20, 40, 170))
        p.drawRoundedRect(chip, 15, 15)
        p.setBrush(col)
        p.drawEllipse(QPointF(chip.right() - 16, chip.center().y()), 4.5, 4.5)
        self.T(p, label, chip.right() - 28, chip.center().y(), 17, theme.TEXT, True)
        tm = radar["times"][idx][11:16]
        delta = idx - radar["now"]
        rel = "الآن" if delta == 0 else ("بعد %d س" % delta if delta > 0 else "قبل %d س" % -delta)
        self.T(p, tm, 1160, 310, 70, theme.TEXT, True)
        self.T(p, rel, 1160, 372, 26, theme.ACCENT if delta == 0 else theme.TEXT_DIM, True)
        st = data.radar_stats(radar, idx)
        rows = [("أعلى هطول", "%.1f مم/س" % st["max"]), ("مساحة الأمطار", "%d%%" % round(st["wet"])),
                ("معدل الغيوم", "%d%%" % round(st["cloud"]))]
        for i, (k, v) in enumerate(rows):
            y = 428 + i * 38
            self.T(p, k, 1160, y, 21, theme.TEXT_DIM)
            self.T(p, v, 790, y, 22, theme.TEXT, True, "l")
        # ---- التحكم والخط الزمني ----
        card2 = QRectF(763, 570, 420, 250)
        self.glass(p, card2, 28)
        pb = QRectF(1090, 590, 70, 70)
        self.hits.append((pb, ("radar_play",)))
        p.setPen(QPen(C(120, 215, 255, 230), 1.8))
        p.setBrush(C(30, 100, 170, 220))
        p.drawEllipse(pb)
        if self.radar_playing:
            p.setPen(Qt.NoPen)
            p.setBrush(theme.TEXT)
            p.drawRoundedRect(QRectF(pb.center().x() - 13, pb.center().y() - 15, 9, 30), 3, 3)
            p.drawRoundedRect(QRectF(pb.center().x() + 4, pb.center().y() - 15, 9, 30), 3, 3)
        else:
            tri = QPainterPath()
            cx_, cy_ = pb.center().x(), pb.center().y()
            tri.moveTo(cx_ - 9, cy_ - 16)
            tri.lineTo(cx_ + 17, cy_)
            tri.lineTo(cx_ - 9, cy_ + 16)
            tri.closeSubpath()
            p.setPen(Qt.NoPen)
            p.setBrush(theme.TEXT)
            p.drawPath(tri)
        self.button(p, QRectF(1012, 597, 56, 56), "arrow_right", ("radar_step", -1))
        self.button(p, QRectF(940, 597, 56, 56), "arrow_left", ("radar_step", 1))
        self.T(p, "الأقدم يميناً — الأحدث يساراً", 1160, 676, 15, theme.TEXT_DIM, False, "r")
        bx1, bx0, by = 1150.0, 790.0, 712.0
        step = (bx1 - bx0) / (n - 1)
        p.setPen(Qt.NoPen)
        p.setBrush(C(255, 255, 255, 26))
        p.drawRoundedRect(QRectF(bx0, by - 3, bx1 - bx0, 6), 3, 3)
        for i in range(n):
            x = bx1 - i * step
            self.hits.append((QRectF(x - step / 2, by - 26, step, 52), ("radar_seek", i)))
            wet = max(max(row) for row in radar["precip"][i])
            p.setBrush(theme.ramp(theme.RADAR_RAMP, wet) if wet >= 0.1 else C(160, 190, 220, 90))
            p.drawRoundedRect(QRectF(x - 2.5, by - (6 + min(wet, 6) * 3), 5, 6 + min(wet, 6) * 3 + 6), 2, 2)
            if i == radar["now"]:
                self.T(p, "الآن", x, by + 32, 15, theme.ACCENT, True, "c")
        mx = bx1 - idx * step
        p.setPen(QPen(theme.TEXT, 2))
        p.setBrush(theme.ACCENT)
        p.drawEllipse(QPointF(mx, by), 8, 8)
        # مفتاح الألوان
        g = QLinearGradient(1150, 0, 790, 0)
        for i in range(5):
            g.setColorAt(i / 4, theme.ramp(theme.RADAR_RAMP, 0.1 + 8 * i / 4))
        p.setPen(Qt.NoPen)
        p.setBrush(QBrush(g))
        p.drawRoundedRect(QRectF(790, 770, 360, 9), 4.5, 4.5)
        self.T(p, "خفيف", 1150, 796, 15, theme.TEXT_DIM, False, "r")
        self.T(p, "غزير 8+ مم/س", 790, 796, 15, theme.TEXT_DIM, False, "l")
        # ملاحظة المصدر
        self.T(p, "المصدر: نموذج جوي من Open-Meteo", 1160, 850, 17, theme.TEXT_DIM)
        self.T(p, "شبكة تقريبية وليس رادار أمطار فعلياً", 1160, 876, 17, theme.TEXT_DIM)

    # ---------- تبويب التنبيهات ----------
    ALERT_ICON = {"storm": ("w", "storm"), "flood": ("w", "rain"), "heat": ("w", "clear"), "cold": ("w", "snow"),
                  "fog": ("w", "fog"), "wind": ("l", "wind"), "dust": ("l", "dust"), "air": ("l", "dust"),
                  "uv": ("l", "sun")}

    def draw_alerts(self, p):
        al = data.compute_alerts(self.weather, self.settings["wind"])
        self.T(p, "التنبيهات", 1160, 215, 34, theme.TEXT, True)
        label = "%d تنبيه نشط" % len(al) if al else "لا توجد تنبيهات"
        self.T(p, label, 1160 - self.tw("التنبيهات", 34, True) - 24, 218, 22,
               theme.WARN if al else theme.OK, True)
        src = "مباشر" if self.live else ("محفوظ " + data.age_ar(self.updated) if self.cached else "تجريبي")
        self.T(p, "المصدر: " + src, 40, 218, 19, theme.TEXT_DIM, False, "l")
        if not al:
            self.glass(p, QRectF(20, 262, 1153, 300), 28)
            icons.draw_weather(p, "clear", 596, 380, 120, self.t, not self.weather["baghdad"].is_day)
            self.T(p, "الأجواء مستقرة بكل المحافظات", 596, 480, 32, theme.TEXT, True, "c")
            self.T(p, "نراقب العواصف والأمطار الغزيرة والحرّ والغبار والرياح", 596, 524, 20, theme.TEXT_DIM, False, "c")
            return
        sev_col = {3: theme.WARN, 2: C(255, 160, 60), 1: theme.GOLD}
        y = 262
        for a in al[:6]:
            r = QRectF(20, y, 1153, 120)
            self.glass(p, r, 24)
            col = sev_col[a["sev"]]
            p.setPen(Qt.NoPen)
            p.setBrush(col)
            p.drawRoundedRect(QRectF(r.right() - 9, r.y() + 18, 5, r.height() - 36), 2.5, 2.5)
            kind, name = self.ALERT_ICON[a["kind"]]
            if kind == "w":
                icons.draw_weather(p, name, 1062, y + 60, 84, self.t)
            else:
                icons.line_icon(p, name, 1062, y + 60, 62, col, 4)
            self.T(p, a["title"], 1000, y + 34, 30, theme.TEXT, True)
            bw = self.tw(a["sev_ar"], 18, True) + 26
            br = QRectF(1000 - self.tw(a["title"], 30, True) - bw - 16, y + 18, bw, 32)
            p.setBrush(QColor(col.red(), col.green(), col.blue(), 60))
            p.setPen(QPen(col, 1.4))
            p.drawRoundedRect(br, 16, 16)
            self.T(p, a["sev_ar"], br.center().x(), br.center().y(), 18, col, True, "c")
            names = [n if not d else "%s (%s)" % (n, d) for n, d in a["cities"]]
            txt = "، ".join(names[:5]) + (" و%d أخرى" % (len(names) - 5) if len(names) > 5 else "")
            self.T(p, txt, 1000, y + 76, 21, theme.TEXT_DIM, False)
            self.T(p, a["window"], r.x() + 30, y + 34, 20, theme.ACCENT, True, "l")
            y += 134
        if len(al) > 6:
            self.T(p, "و%d تنبيهات أخرى" % (len(al) - 6), REF_W / 2, y + 12, 20, theme.TEXT_DIM, False, "c")

    # ---------- تبويب الإحصائيات ----------
    def draw_stats(self, p):
        city = self.city(self.sel)
        self.T(p, "الإحصائيات — " + city.name, 1160, 215, 34, theme.TEXT, True)
        self.button(p, QRectF(28, 190, 56, 56), "arrow_left", ("shift", 1))
        self.button(p, QRectF(96, 190, 56, 56), "arrow_right", ("shift", -1))
        entry = self.hist.get(self.sel)
        if not entry:
            self.glass(p, QRectF(20, 262, 1153, 400), 28)
            self.T(p, "جاري تحميل البيانات التاريخية…", REF_W / 2, 460, 28, theme.TEXT_DIM, True, "c")
            return
        h, state, when = entry
        S = data.history_summary(h)
        label = {"live": "مباشر", "cache": "محفوظ " + (data.age_ar(when) if when else ""), "demo": "تجريبي"}[state]
        col = {"live": theme.OK, "cache": theme.ACCENT, "demo": theme.GOLD}[state]
        cw = self.tw(label, 17, True) + 44
        chip = QRectF(560 - cw / 2 - 0, 196, cw, 30)
        p.setPen(Qt.NoPen)
        p.setBrush(C(6, 20, 40, 170))
        p.drawRoundedRect(chip, 15, 15)
        p.setBrush(col)
        p.drawEllipse(QPointF(chip.right() - 16, chip.center().y()), 4.5, 4.5)
        self.T(p, label, chip.right() - 28, chip.center().y(), 17, theme.TEXT, True)
        if not S:
            return
        # ---- بطاقات الملخص ----
        tiles = [("أعلى درجة خلال سنة", self.fmt_t(S["hot"][0]), S["hot"][1], C(255, 140, 50)),
                 ("أدنى درجة خلال سنة", self.fmt_t(S["cold"][0]), S["cold"][1], C(90, 190, 255)),
                 ("مجموع الأمطار (سنة)", "%d مم" % round(S["rain_total"]), "%d شهراً" % len(S["months"]), theme.RAIN)]
        for r, (ttl, val, sub_, colr) in zip((QRectF(808, 262, 365, 120), QRectF(414, 262, 365, 120), QRectF(20, 262, 365, 120)), tiles):
            self.glass(p, r, 24)
            p.setPen(Qt.NoPen)
            p.setBrush(colr)
            p.drawRoundedRect(QRectF(r.right() - 8, r.y() + 22, 4, r.height() - 44), 2, 2)
            self.T(p, ttl, r.right() - 24, r.y() + 30, 20, theme.TEXT_DIM, False)
            self.T(p, val, r.right() - 24, r.y() + 72, 42, theme.TEXT, True)
            self.T(p, sub_, r.x() + 24, r.y() + 96, 17, theme.TEXT_DIM, False, "l")
        # ---- مخطط آخر 30 يوماً ----
        card = QRectF(20, 400, 1153, 330)
        self.glass(p, card, 28)
        self.T(p, "العظمى والصغرى — آخر 30 يوماً", 1150, 430, 24, theme.TEXT, True)
        mx, mn = h["tmax"][-30:], h["tmin"][-30:]
        n = len(mx)
        if n >= 2:
            x1, x0, yt, yb = 1120.0, 80.0, 480.0, 670.0
            lo, hi = min(mn) - 2, max(mx) + 2
            X = lambda i: x1 - (n - 1 - i) / (n - 1) * (x1 - x0)
            Y = lambda v: yb - (v - lo) / (hi - lo) * (yb - yt)
            p.setPen(QPen(C(160, 210, 255, 26), 1))
            for k in range(5):
                y = yt + (yb - yt) * k / 4
                p.drawLine(QPointF(x0, y), QPointF(x1, y))
                v = hi - (hi - lo) * k / 4
                self.T(p, "%d°" % round(v if self.unit == "C" else v * 9 / 5 + 32), x0 - 14, y, 17, theme.TEXT_DIM, False, "r")
            band = QPainterPath()
            band.moveTo(X(0), Y(mx[0]))
            for i in range(1, n):
                band.lineTo(X(i), Y(mx[i]))
            for i in range(n - 1, -1, -1):
                band.lineTo(X(i), Y(mn[i]))
            band.closeSubpath()
            bg = QLinearGradient(0, yt, 0, yb)
            bg.setColorAt(0, C(255, 150, 70, 70))
            bg.setColorAt(1, C(80, 180, 255, 70))
            p.setPen(Qt.NoPen)
            p.setBrush(QBrush(bg))
            p.drawPath(band)
            for series, cc in ((mx, C(255, 160, 80)), (mn, C(100, 200, 255))):
                path = QPainterPath()
                path.moveTo(X(0), Y(series[0]))
                for i in range(1, n):
                    path.lineTo(X(i), Y(series[i]))
                p.setBrush(Qt.NoBrush)
                p.setPen(QPen(cc, 2.8, Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
                p.drawPath(path)
            for i, d in enumerate(h["dates"][-30:]):
                if i % 5 == (n - 1) % 5:
                    self.T(p, d[8:10] + "/" + d[5:7], X(i), yb + 20, 16, theme.TEXT_DIM, False, "c")
        # ---- أمطار شهرية ----
        card = QRectF(20, 750, 1153, 362)
        self.glass(p, card, 28)
        self.T(p, "الأمطار الشهرية (مم)", 1150, 780, 24, theme.TEXT, True)
        ms = S["months"]
        top = max(5.0, max(v for _, _, v in ms))
        bw = 1060 / 12
        for k, (y_, m_, v) in enumerate(reversed(ms)):   # الأحدث على اليمين
            cx = 1140 - bw * (k + 0.5)
            bh = v / top * 190
            r = QRectF(cx - bw * 0.3, 1030 - bh, bw * 0.6, max(2, bh))
            g = QLinearGradient(0, r.top(), 0, r.bottom())
            g.setColorAt(0, C(150, 200, 255, 230))
            g.setColorAt(1, C(60, 110, 230, 230))
            p.setPen(Qt.NoPen)
            p.setBrush(QBrush(g))
            p.drawRoundedRect(r, 5, 5)
            self.T(p, "%d" % round(v), cx, r.top() - 14, 17, theme.TEXT, True, "c")
            self.T(p, data.MONTHS_AR[m_ - 1], cx, 1058, 14, theme.TEXT_DIM, False, "c")
            self.T(p, str(y_), cx, 1080, 13, theme.TEXT_DIM, False, "c")

    def draw_nav(self, p):
        self.glass(p, NAV, 44, C(18, 46, 84, 190))
        for key, label, icon, cx in TABS:
            on = key == self.tab
            self.hits.append((QRectF(cx - 100, NAV.y(), 200, NAV.height()), ("tab", key)))
            if on:
                bump = QPainterPath()
                bump.addRoundedRect(QRectF(cx - 118, NAV.y() - 4, 236, NAV.height() - 6), 52, 52)
                g = QLinearGradient(0, NAV.y(), 0, NAV.bottom())
                g.setColorAt(0, C(40, 130, 200, 120))
                g.setColorAt(1, C(14, 40, 78, 60))
                p.setPen(QPen(C(130, 215, 255, 150), 1.6))
                p.setBrush(QBrush(g))
                p.drawPath(bump)
                lg = QLinearGradient(cx - 90, 0, cx + 90, 0)
                lg.setColorAt(0, C(76, 201, 240, 0))
                lg.setColorAt(0.5, C(160, 230, 255, 255))
                lg.setColorAt(1, C(76, 201, 240, 0))
                p.setPen(QPen(QBrush(lg), 3))
                p.drawLine(QPointF(cx - 90, NAV.y() - 3), QPointF(cx + 90, NAV.y() - 3))
            col = theme.ACCENT if on else theme.TEXT_DIM
            icons.line_icon(p, icon, cx, 1197, 52 if on else 48, col, 3.2)
            self.T(p, label, cx, 1240, 26, theme.TEXT if on else theme.TEXT_DIM, on, "c")

    def draw_settings(self, p):
        if not self.show_settings:
            return
        p.fillRect(QRectF(0, 0, REF_W, REF_H), C(2, 8, 20, 170))
        self.hits.append((QRectF(0, 0, REF_W, REF_H), ("settings_close",)))
        panel = QRectF(220, 300, 750, 570)
        self.hits.append((panel, ("noop",)))
        p.setPen(Qt.NoPen)
        p.setBrush(C(9, 26, 50))
        p.drawRoundedRect(panel, 32, 32)
        self.glass(p, panel, 32, C(24, 62, 104, 235))
        self.T(p, "الإعدادات", panel.right() - 36, panel.y() + 52, 36, theme.TEXT, True)
        rows = [("درجة الحرارة", "unit", [("C", "°C مئوية"), ("F", "°F فهرنهايت")]),
                ("سرعة الرياح", "wind", [(k, v[1]) for k, v in data.WIND_UNITS.items()]),
                ("التحديث التلقائي", "refresh_min", [(15, "15 د"), (30, "30 د"), (60, "ساعة"), (0, "يدوي")]),
                ("اللغة", "lang", [("ar", "العربية"), ("en", "English")])]
        for i, (title, key, opts) in enumerate(rows):
            y = panel.y() + 130 + i * 90
            self.T(p, title, panel.right() - 36, y, 24, theme.TEXT_DIM, False)
            area_w = 400.0
            ow = area_w / len(opts)
            for j, (val, lab) in enumerate(opts):
                r = QRectF(panel.x() + 36 + j * ow, y - 24, ow - 8, 48)
                on = self.settings[key] == val
                self.hits.append((r, ("set", key, val)))
                p.setPen(QPen(C(120, 215, 255, 230) if on else C(160, 210, 255, 50), 1.6))
                p.setBrush(C(38, 120, 190, 220) if on else C(255, 255, 255, 14))
                p.drawRoundedRect(r, 24, 24)
                self.T(p, lab, r.center().x(), r.center().y(), 20, theme.TEXT if on else theme.TEXT_DIM, on, "c")
        self.T(p, "تُحفظ الإعدادات تلقائياً وتُطبَّق فوراً", panel.center().x(), panel.bottom() - 70, 18, theme.TEXT_DIM, False, "c")
        close = QRectF(panel.center().x() - 70, panel.bottom() - 52, 140, 40)
        self.hits.append((close, ("settings_close",)))
        p.setPen(QPen(theme.ACCENT, 1.4))
        p.setBrush(C(255, 255, 255, 14))
        p.drawRoundedRect(close, 20, 20)
        self.T(p, "إغلاق", close.center().x(), close.center().y(), 20, theme.TEXT, True, "c")

    def draw_toast(self, p):
        msg, until = self.toast
        left = until - self.t
        if left <= 0 or not msg:
            return
        a = min(1.0, left / 0.4)
        w = self.tw(msg, 24, True) + 56
        r = QRectF(REF_W / 2 - w / 2, 1088, w, 46)
        p.setPen(QPen(C(130, 215, 255, int(140 * a)), 1.4))
        p.setBrush(C(8, 26, 50, int(235 * a)))
        p.drawRoundedRect(r, 23, 23)
        self.T(p, msg, REF_W / 2, r.center().y(), 24, C(240, 247, 255, int(255 * a)), True, "c")

    # ------------------------------ تفاعل ------------------------------
    def to_ref(self, pos):
        return QPointF((pos.x() - self.ox) / self.s, (pos.y() - self.oy) / self.s)

    def hit(self, pos):
        q = self.to_ref(pos)
        for rect, action in reversed(self.hits):
            if rect.contains(q):
                return action
        return None

    def mouseMoveEvent(self, e):
        self.setCursor(Qt.PointingHandCursor if self.hit(e.position()) else Qt.ArrowCursor)

    def mousePressEvent(self, e):
        a = self.hit(e.position())
        if not a:
            return
        kind = a[0]
        if kind == "city":
            self.sel = a[1]
        elif kind == "radar_play":
            self.radar_playing = not self.radar_playing
        elif kind == "radar_step" and self.radar:
            self.radar_playing = False
            self.radar_idx = (self.radar_idx + a[1]) % len(self.radar[0]["times"])
        elif kind == "radar_seek":
            self.radar_playing = False
            self.radar_idx = a[1]
        elif kind == "shift":
            keys = self.all_keys()
            self.sel = keys[(keys.index(self.sel) + a[1]) % len(keys)]
        elif kind == "layer":
            self.layer = a[1]
        elif kind == "locate":
            self.sel = "baghdad"
            self.say("تم تحديد بغداد وتحديث الطقس")
            if not self.offline:
                self.refresh()
        elif kind == "settings":
            self.show_settings = not self.show_settings
        elif kind == "settings_close":
            self.show_settings = False
        elif kind == "set":
            self.settings[a[1]] = a[2]
            self.unit = self.settings["unit"]
            i18n.set_lang(self.settings.get("lang", "ar"))
            if a[1] == "refresh_min" and not self.offline:
                self.apply_refresh()
            if not self.offline:
                try:
                    data.save_settings(self.settings)
                except OSError:
                    self.say("تعذّر حفظ الإعدادات")
        elif kind == "bell":
            al = self.alerts()
            self.say(al[0] + (" (+%d)" % (len(al) - 1) if len(al) > 1 else "") if al else "لا توجد تنبيهات حالياً")
        elif kind == "search":
            dlg = SearchDialog(self, self.extra, self.offline)
            if dlg.exec() and dlg.choice:
                kind2, val = dlg.choice
                if kind2 in ("gov", "saved"):
                    if val in self.weather:
                        self.sel = val
                    else:
                        self.say("لا توجد بيانات لهذا المكان بعد")
                elif kind2 == "place":
                    self.add_place(val)
                elif kind2 == "delete":
                    self.remove_place(val)
        elif kind == "tab":
            if a[1] in ("map", "forecast", "stats", "alerts", "radar"):
                self.tab = a[1]
            else:
                self.say("قسم «%s» قيد التطوير" % next(t[1] for t in TABS if t[0] == a[1]))


def load_fonts():
    d = os.path.join(HERE, "assets", "fonts")
    for f in sorted(os.listdir(d)):
        if f.endswith(".ttf"):
            QFontDatabase.addApplicationFont(os.path.join(d, f))


def main():
    shot = None
    if "--screenshot" in sys.argv:
        shot = sys.argv[sys.argv.index("--screenshot") + 1]
        os.environ.setdefault("QT_QPA_PLATFORM", "offscreen")
    app = QApplication(sys.argv)
    app.setLayoutDirection(Qt.RightToLeft)
    load_fonts()
    w = Canvas(offline=bool(shot))
    if shot:
        w.resize(1193, 1318)
        w.show()
        for arg, attr in (("--layer", "layer"), ("--city", "sel")):
            if arg in sys.argv:
                setattr(w, attr, sys.argv[sys.argv.index(arg) + 1])
        w.t = 3.0
        w.grab().save(shot)
        return
    w.show()
    sys.exit(app.exec())


if __name__ == "__main__":
    main()
