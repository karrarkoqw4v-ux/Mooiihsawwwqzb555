"""المحافظات + جلب الطقس (Open-Meteo) + بيانات تجريبية احتياطية."""
import datetime as dt
import json
import urllib.request
from dataclasses import dataclass, field

DAYS_AR = ["الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"]
KIND_AR = {"clear": "صافٍ", "partly": "غائم جزئياً", "cloud": "غائم", "rain": "أمطار",
           "storm": "عواصف رعدية", "fog": "ضباب", "snow": "ثلوج"}


@dataclass
class City:
    key: str
    name: str
    lat: float
    lon: float
    # موضع الكتلة (الاسم+الدرجة) بالنسبة للنقطة: (dx, dy, الجهة 'L' أو 'R')
    dx: float = 16
    dy: float = 0
    side: str = "R"


CITIES = [
    City("duhok", "دهوك", 36.87, 42.99, -14, -14, "L"),
    City("erbil", "أربيل", 36.19, 44.01, 14, -22, "R"),
    City("mosul", "الموصل", 36.34, 43.13, -14, 24, "L"),
    City("kirkuk", "كركوك", 35.47, 44.39, -14, 20, "L"),
    City("sulaymaniyah", "السليمانية", 35.56, 45.43, 14, -14, "R"),
    City("halabja", "حلبجة", 35.18, 45.99, 14, 20, "R"),
    City("diyala", "ديالى", 33.90, 45.10, 14, -30, "R"),
    City("salahuddin", "صلاح الدين", 34.60, 43.68, -14, 10, "L"),
    City("baghdad", "بغداد", 33.31, 44.37, 16, -10, "R"),
    City("anbar", "الأنبار", 33.43, 40.70, 14, 0, "R"),
    City("karbala", "كربلاء", 32.62, 43.80, -14, -12, "L"),
    City("babil", "بابل", 32.48, 44.55, 14, -10, "R"),
    City("najaf", "النجف", 31.95, 44.05, -14, 14, "L"),
    City("diwaniyah", "الديوانية", 31.99, 44.93, 14, 20, "R"),
    City("kut", "الكوت", 32.51, 45.82, 30, -6, "R"),
    City("maysan", "ميسان", 31.84, 47.14, 14, -4, "R"),
    City("dhiqar", "التاصرية", 31.05, 46.26, 14, -8, "R"),
    City("muthanna", "المثنى", 30.60, 44.60, 14, 0, "R"),
    City("basra", "البصرة", 30.51, 47.78, -14, 8, "L"),
]


def code_to_kind(code):
    if code == 0 or code == 1:
        return "clear"
    if code == 2:
        return "partly"
    if code == 3:
        return "cloud"
    if code in (45, 48):
        return "fog"
    if code in (71, 73, 75, 77, 85, 86):
        return "snow"
    if code >= 95:
        return "storm"
    if code >= 51:
        return "rain"
    return "cloud"


KIND_CODE = {"clear": 0, "partly": 2, "cloud": 3, "rain": 61, "storm": 95, "fog": 45, "snow": 71}


@dataclass
class Weather:
    temp: float
    code: int
    is_day: bool
    hum: float
    wind: float          # كم/س
    wdir: float          # درجة (من أين تهب)
    pres: float
    rain: float          # احتمال %
    hourly: list = field(default_factory=list)   # (label, temp, code, is_day)
    daily: list = field(default_factory=list)    # (يوم, max, min, code)
    feels: float = None    # الحرارة المحسوسة
    uv: float = 0.0        # أعلى مؤشر UV اليوم
    mm: float = 0.0        # مجموع أمطار اليوم (مم)
    sunrise: str = ""
    sunset: str = ""
    pm10: float = None     # µg/m³
    pm25: float = None
    aqi: float = None      # US AQI
    hourly48: list = field(default_factory=list)  # (ساعة, حرارة, code, نهار, احتمال مطر, اسم اليوم عند منتصف الليل)
    rain7: list = field(default_factory=list)     # احتمال المطر لكل يوم %
    mm7: list = field(default_factory=list)       # مجموع المطر لكل يوم مم

    @property
    def kind(self):
        return code_to_kind(self.code)


UV_AR = [(3, "منخفض"), (6, "متوسط"), (8, "عالٍ"), (11, "عالٍ جداً"), (99, "شديد")]


def uv_level(v):
    return next(n for lim, n in UV_AR if v < lim)


def _day_label(i, date):
    if i == 0:
        return "اليوم"
    if i == 1:
        return "غداً"
    return DAYS_AR[date.weekday()]


def fetch_air(timeout=12):
    """{key: (pm10, pm2_5, us_aqi)} من Open-Meteo Air Quality (يشمل غبار الصحراء ضمن PM10)."""
    lat = ",".join(str(c.lat) for c in CITIES)
    lon = ",".join(str(c.lon) for c in CITIES)
    url = ("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%s&longitude=%s"
           "&current=pm10,pm2_5,us_aqi&timezone=Asia%%2FBaghdad" % (lat, lon))
    req = urllib.request.Request(url, headers={"User-Agent": "iraq-weather-app"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        raw = json.load(r)
    items = raw if isinstance(raw, list) else [raw]
    return {c.key: (d["current"].get("pm10"), d["current"].get("pm2_5"), d["current"].get("us_aqi"))
            for c, d in zip(CITIES, items)}


def aqi_ar(v):
    if v is None:
        return "—"
    for lim, n in ((50, "جيد"), (100, "متوسط"), (150, "غير صحي للحساسين"), (200, "غير صحي"), (300, "سيئ جداً")):
        if v <= lim:
            return n
    return "خطر"


def fetch_live(timeout=12):
    """يرجع {key: Weather} من Open-Meteo، أو يرمي استثناء إذا فشل."""
    lat = ",".join(str(c.lat) for c in CITIES)
    lon = ",".join(str(c.lon) for c in CITIES)
    url = ("https://api.open-meteo.com/v1/forecast?latitude=%s&longitude=%s"
           "&current=temperature_2m,relative_humidity_2m,surface_pressure,wind_speed_10m,"
           "wind_direction_10m,weather_code,is_day,apparent_temperature"
           "&hourly=temperature_2m,weather_code,is_day,precipitation_probability"
           "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,"
           "sunrise,sunset,uv_index_max,precipitation_sum"
           "&forecast_days=7&timezone=Asia%%2FBaghdad" % (lat, lon))
    req = urllib.request.Request(url, headers={"User-Agent": "iraq-weather-app"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        raw = json.load(r)
    items = raw if isinstance(raw, list) else [raw]
    out = {}
    for city, d in zip(CITIES, items):
        cur, hr, dy = d["current"], d["hourly"], d["daily"]
        now = dt.datetime.fromisoformat(cur["time"])
        times = [dt.datetime.fromisoformat(t) for t in hr["time"]]
        i0 = max(0, max((i for i, t in enumerate(times) if t <= now), default=0))
        hourly = []
        for n, step in enumerate((0, 3, 6, 9, 12)):
            i = min(i0 + step, len(times) - 1)
            hourly.append(("الآن" if n == 0 else "%02d:00" % times[i].hour,
                           hr["temperature_2m"][i], hr["weather_code"][i], bool(hr["is_day"][i])))
        h48 = []
        for i in range(i0, min(i0 + 48, len(times))):
            tm = times[i]
            h48.append((tm.hour, hr["temperature_2m"][i], hr["weather_code"][i], bool(hr["is_day"][i]),
                        (hr.get("precipitation_probability") or [0] * len(times))[i] or 0,
                        DAYS_AR[tm.weekday()] if tm.hour == 0 else ""))
        daily = []
        for i, t in enumerate(dy["time"][:7]):
            date = dt.date.fromisoformat(t)
            daily.append((_day_label(i, date), dy["temperature_2m_max"][i],
                          dy["temperature_2m_min"][i], dy["weather_code"][i]))
        rain = dy["precipitation_probability_max"][0] or 0
        out[city.key] = Weather(cur["temperature_2m"], cur["weather_code"], bool(cur["is_day"]),
                                cur["relative_humidity_2m"], cur["wind_speed_10m"],
                                cur["wind_direction_10m"], cur["surface_pressure"], rain,
                                hourly, daily, cur.get("apparent_temperature"),
                                dy["uv_index_max"][0] or 0.0, dy["precipitation_sum"][0] or 0.0,
                                dy["sunrise"][0][11:16], dy["sunset"][0][11:16])
        w = out[city.key]
        w.hourly48 = h48
        w.rain7 = [x or 0 for x in dy["precipitation_probability_max"][:7]]
        w.mm7 = [x or 0 for x in dy["precipitation_sum"][:7]]
    try:   # جودة الهواء اختيارية: فشلها لا يُسقط الطقس
        air = fetch_air(timeout)
        for k, (a, b, c) in air.items():
            out[k].pm10, out[k].pm25, out[k].aqi = a, b, c
    except Exception:
        pass
    return out


# ---------- تخزين آخر بيانات حقيقية ----------
import dataclasses
import os

CACHE_PATH = os.path.join(os.environ.get("XDG_CACHE_HOME", os.path.expanduser("~/.cache")),
                          "iraq-weather", "last.json")


def save_cache(weather, when, path=None):
    path = path or CACHE_PATH
    os.makedirs(os.path.dirname(path), exist_ok=True)
    blob = {"when": when.isoformat(), "data": {k: dataclasses.asdict(w) for k, w in weather.items()}}
    tmp = path + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(blob, f, ensure_ascii=False)
    os.replace(tmp, path)


def load_cache(path=None):
    """(weather, when) أو None إذا ماكو ملف سليم يغطي كل المحافظات."""
    try:
        with open(path or CACHE_PATH, encoding="utf-8") as f:
            blob = json.load(f)
        out = {}
        for k, d in blob["data"].items():
            d["hourly"] = [tuple(x) for x in d["hourly"]]
            d["daily"] = [tuple(x) for x in d["daily"]]
            out[k] = Weather(**d)
        if not all(c.key in out for c in CITIES):
            return None
        return out, dt.datetime.fromisoformat(blob["when"])
    except Exception:
        return None


def age_ar(when, now=None):
    m = int(((now or dt.datetime.now()) - when).total_seconds() // 60)
    if m < 1:
        return "الآن"
    if m < 60:
        return "قبل %d د" % m
    if m < 1440:
        return "قبل %d س" % (m // 60)
    return "قبل %d يوم" % (m // 1440)


# ---------- بيانات تجريبية (من التصميم المرجعي) ----------
_DEMO_NOW = {  # temp, kind, humidity, wind
    "duhok": (13, "cloud"), "erbil": (14, "partly"), "mosul": (15, "cloud"),
    "kirkuk": (16, "partly"), "sulaymaniyah": (12, "cloud"), "baghdad": (18, "partly"),
    "anbar": (17, "clear"), "karbala": (18, "partly"), "babil": (18, "partly"),
    "najaf": (19, "partly"), "diwaniyah": (19, "cloud"), "kut": (20, "clear"),
    "maysan": (22, "partly"), "dhiqar": (21, "clear"), "muthanna": (20, "rain"),
    "basra": (23, "clear"),
    "halabja": (12, "cloud"), "diyala": (18, "partly"), "salahuddin": (16, "partly"),
}
_DEMO_DAILY = [(20, 13, "partly"), (21, 12, "clear"), (19, 11, "cloud"), (18, 10, "rain"), (17, 9, "storm")]


_DEMO_RAIN = {"muthanna": 85, "dhiqar": 55, "najaf": 45, "basra": 38, "maysan": 30, "diwaniyah": 28,
              "duhok": 35, "mosul": 26}


_DEMO_DUST = {"anbar": 210, "najaf": 150, "karbala": 130, "muthanna": 170, "dhiqar": 120}


def demo_data():
    now = dt.datetime.now()
    today = now.date()
    out = {}
    for n, c in enumerate(CITIES):
        t, kind = _DEMO_NOW[c.key]
        is_day = 6 <= now.hour < 18
        hourly = []
        offs = [0, 1, 2, 1, -2]
        for k, step in enumerate((0, 3, 6, 9, 12)):
            h = (now.hour + step) % 24
            day = 6 <= h < 18
            kk = kind if k == 0 else ("partly" if k in (1, 3) else ("clear" if day else "partly"))
            hourly.append(("الآن" if k == 0 else "%02d:00" % h, t + offs[k], KIND_CODE[kk], day))
        daily = []
        for i, (mx, mn, kk) in enumerate(_DEMO_DAILY + _DEMO_DAILY[:2][::-1]):
            d = today + dt.timedelta(days=i)
            if i == 0:
                kk = kind
            daily.append((_day_label(i, d), mx + (t - 18), mn + (t - 18), KIND_CODE[kk]))
        import math as _m
        h48 = []
        for k in range(48):
            hh = (now.hour + k) % 24
            tm = now + dt.timedelta(hours=k)
            h48.append((hh, t + 4 * _m.sin((hh - 9) / 24 * 2 * _m.pi) - 1.5, KIND_CODE[kind if k < 6 else "partly"],
                        6 <= hh < 18, max(0, min(100, _DEMO_RAIN.get(c.key, 8) + 12 * _m.sin(k / 5 + n))),
                        DAYS_AR[tm.weekday()] if hh == 0 else ""))
        rain7 = [_DEMO_RAIN.get(c.key, 8), 10, 5, 60, 80, 20, 5]
        out[c.key] = Weather(t, KIND_CODE[kind], is_day, 62 - n % 5 * 4, 16 + n % 4 * 3,
                             300 + n * 7, 1016, _DEMO_RAIN.get(c.key, 6 + n % 3 * 4),
                             hourly, daily, t - 1, 3.0 if is_day else 0.0,
                             round(_DEMO_RAIN.get(c.key, 6) * 0.05, 1), "06:48", "17:03",
                             _DEMO_DUST.get(c.key, 40 + n * 6), 15 + n * 2, 60 + n * 4,
                             h48, rain7, [round(r * 0.06, 1) for r in rain7])
    return out
