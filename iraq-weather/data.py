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
    City("dhiqar", "الناصرية", 31.05, 46.26, 14, -8, "R"),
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


def fetch_air(timeout=12, cities=None):
    """{key: (pm10, pm2_5, us_aqi)} من Open-Meteo Air Quality (يشمل غبار الصحراء ضمن PM10)."""
    cities = cities or CITIES
    lat = ",".join(str(c.lat) for c in cities)
    lon = ",".join(str(c.lon) for c in cities)
    url = ("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%s&longitude=%s"
           "&current=pm10,pm2_5,us_aqi&timezone=Asia%%2FBaghdad" % (lat, lon))
    req = urllib.request.Request(url, headers={"User-Agent": "iraq-weather-app"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        raw = json.load(r)
    items = raw if isinstance(raw, list) else [raw]
    return {c.key: (d["current"].get("pm10"), d["current"].get("pm2_5"), d["current"].get("us_aqi"))
            for c, d in zip(cities, items)}


def aqi_ar(v):
    if v is None:
        return "—"
    for lim, n in ((50, "جيد"), (100, "متوسط"), (150, "غير صحي للحساسين"), (200, "غير صحي"), (300, "سيئ جداً")):
        if v <= lim:
            return n
    return "خطر"


def fetch_live(timeout=12):
    """طقس المحافظات الـ19."""
    return fetch_for(CITIES, timeout)


def fetch_for(cities, timeout=12):
    """يرجع {key: Weather} من Open-Meteo لأي قائمة مدن، أو يرمي استثناء إذا فشل."""
    lat = ",".join(str(c.lat) for c in cities)
    lon = ",".join(str(c.lon) for c in cities)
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
    if len(items) != len(cities):
        raise ValueError("unexpected response size")
    for city, d in zip(cities, items):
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
        air = fetch_air(timeout, cities)
        for k, (a, b, c) in air.items():
            out[k].pm10, out[k].pm25, out[k].aqi = a, b, c
    except Exception:
        pass
    return out


# ---------- بحث المدن والأقضية (Open-Meteo Geocoding) + الأماكن المحفوظة ----------
MAX_PLACES = 8


def place_key(lat, lon):
    return "x_%d_%d" % (round(lat * 100), round(lon * 100))


def geocode(query, timeout=10):
    """مدن وأقضية العراق بالاسم (عربي أو إنكليزي). يرجع [{key,name,admin,lat,lon}]."""
    import urllib.parse
    url = ("https://geocoding-api.open-meteo.com/v1/search?name=%s&count=10&language=ar&format=json&countryCode=IQ"
           % urllib.parse.quote(query.strip()))
    req = urllib.request.Request(url, headers={"User-Agent": "iraq-weather-app"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        raw = json.load(r)
    out, seen = [], set()
    for x in raw.get("results") or []:
        if x.get("country_code", "IQ") != "IQ":
            continue
        k = place_key(x["latitude"], x["longitude"])
        if k in seen:
            continue
        seen.add(k)
        out.append({"key": k, "name": x.get("name", ""), "admin": x.get("admin1", "") or "",
                    "lat": x["latitude"], "lon": x["longitude"]})
    return out


def _places_path():
    return os.path.join(os.path.dirname(CACHE_PATH), "places.json")


def load_places():
    try:
        with open(_places_path(), encoding="utf-8") as f:
            return [p for p in json.load(f) if {"key", "name", "lat", "lon"} <= set(p)][:MAX_PLACES]
    except Exception:
        return []


def save_places(places):
    p = _places_path()
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p + ".tmp", "w", encoding="utf-8") as f:
        json.dump(places, f, ensure_ascii=False)
    os.replace(p + ".tmp", p)


def place_to_city(d):
    return City(d["key"], d["name"], d["lat"], d["lon"], 14, -10, "R")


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
            d["hourly48"] = [tuple(x) for x in d.get("hourly48", [])]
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


# ---------- الإعدادات (تُحفظ على القرص) ----------
WIND_UNITS = {"kmh": (1.0, "كم/س"), "ms": (1 / 3.6, "م/ث"), "mph": (0.621371, "ميل/س")}
SETTING_CHOICES = {"unit": ("C", "F"), "wind": tuple(WIND_UNITS), "refresh_min": (15, 30, 60, 0), "lang": ("ar", "en")}
DEFAULT_SETTINGS = {"unit": "C", "wind": "kmh", "refresh_min": 15, "lang": "ar"}


def _settings_path():
    return os.path.join(os.path.dirname(CACHE_PATH), "settings.json")


def load_settings():
    s = dict(DEFAULT_SETTINGS)
    try:
        with open(_settings_path(), encoding="utf-8") as f:
            raw = json.load(f)
        for k, ok in SETTING_CHOICES.items():
            if raw.get(k) in ok:
                s[k] = raw[k]
    except Exception:
        pass
    return s


def save_settings(s):
    p = _settings_path()
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p + ".tmp", "w", encoding="utf-8") as f:
        json.dump(s, f)
    os.replace(p + ".tmp", p)


def fmt_wind(kmh, unit="kmh"):
    f, label = WIND_UNITS[unit]
    v = kmh * f
    return ("%.1f" % v if unit == "ms" else "%d" % round(v)), label


# ---------- التنبيهات (قواعد على بيانات حقيقية) ----------
SEV_AR = {3: "خطر", 2: "تحذير", 1: "تنبيه"}
ALERT_KINDS = {
    "storm": ("عواصف رعدية", "خلال 48 ساعة"),
    "flood": ("أمطار غزيرة واحتمال سيول", "خلال 3 أيام"),
    "heat": ("موجة حر", "خلال 3 أيام"),
    "cold": ("برد وصقيع", "خلال 3 أيام"),
    "wind": ("رياح قوية", "الآن"),
    "dust": ("غبار وعواصف ترابية", "الآن"),
    "air": ("جودة هواء سيئة", "الآن"),
    "uv": ("أشعة فوق بنفسجية شديدة", "اليوم"),
    "fog": ("ضباب", "الآن"),
}


def compute_alerts(weather, wind_unit="kmh"):
    """قائمة تنبيهات مجمّعة حسب النوع، الأخطر أولاً.
    كل عنصر: {kind,title,window,sev,sev_ar,cities:[(اسم, تفصيل)]}."""
    groups = {}

    def add(kind, sev, city, note):
        g = groups.setdefault(kind, {"kind": kind, "sev": sev, "cities": []})
        g["sev"] = max(g["sev"], sev)
        g["cities"].append((city.name, note, sev))

    for city in CITIES:
        w = weather.get(city.key)
        if not w:
            continue
        days = w.daily[:3]
        if any(h[2] >= 95 for h in w.hourly48[:48]) or w.kind == "storm":
            add("storm", 3, city, "")
        elif any(d[3] >= 95 for d in w.daily[:2]):
            add("storm", 2, city, "")
        mm = max(w.mm7[:3] or [0])
        if mm >= 30:
            add("flood", 3, city, "%d مم" % round(mm))
        elif mm >= 15:
            add("flood", 2, city, "%d مم" % round(mm))
        if days:
            mx = max(d[1] for d in days)
            mn = min(d[2] for d in days)
            if mx >= 46:
                add("heat", 3, city, "%d°" % round(mx))
            elif mx >= 43:
                add("heat", 2, city, "%d°" % round(mx))
            if mn <= 0:
                add("cold", 3, city, "%d°" % round(mn))
            elif mn <= 3:
                add("cold", 2, city, "%d°" % round(mn))
        if w.wind >= 60:
            add("wind", 3, city, "%s %s" % fmt_wind(w.wind, wind_unit))
        elif w.wind >= 40:
            add("wind", 2, city, "%s %s" % fmt_wind(w.wind, wind_unit))
        pm = w.pm10 or 0
        if pm >= 500:
            add("dust", 3, city, "PM10 %d" % round(pm))
        elif pm >= 300:
            add("dust", 2, city, "PM10 %d" % round(pm))
        elif pm >= 150:
            add("dust", 1, city, "PM10 %d" % round(pm))
        if (w.aqi or 0) >= 200:
            add("air", 3, city, "AQI %d" % round(w.aqi))
        elif (w.aqi or 0) >= 150:
            add("air", 2, city, "AQI %d" % round(w.aqi))
        if w.uv >= 11:
            add("uv", 2, city, "UV %d" % round(w.uv))
        elif w.uv >= 8:
            add("uv", 1, city, "UV %d" % round(w.uv))
        if w.code in (45, 48):
            add("fog", 1, city, "")
    out = []
    for kind, g in groups.items():
        title, window = ALERT_KINDS[kind]
        cities = sorted(g["cities"], key=lambda c: -c[2])
        out.append({"kind": kind, "title": title, "window": window, "sev": g["sev"],
                    "sev_ar": SEV_AR[g["sev"]], "cities": [(n, d) for n, d, _ in cities]})
    return sorted(out, key=lambda a: (-a["sev"], -len(a["cities"])))


# ---------- الرادار (شبكة نموذج Open-Meteo: هطول وغيوم) ----------
GRID_N = 13
RADAR_LONS = [38.8 + i * (48.6 - 38.8) / (GRID_N - 1) for i in range(GRID_N)]
RADAR_LATS = [37.4 - j * (37.4 - 29.1) / (GRID_N - 1) for j in range(GRID_N)]   # الصف 0 = الشمال


def _radar_path():
    return os.path.join(os.path.dirname(CACHE_PATH), "radar.json")


def fetch_radar(timeout=25):
    """إطارات ساعية: 12 ساعة ماضية + 12 قادمة على شبكة 13×13 فوق العراق.
    هذا ناتج نموذج جوي (ليس رادار فعلياً) ولذلك يُعرض بتسمية صريحة."""
    pts = [(la, lo) for la in RADAR_LATS for lo in RADAR_LONS]
    url = ("https://api.open-meteo.com/v1/forecast?latitude=%s&longitude=%s&hourly=precipitation,cloud_cover"
           "&past_hours=12&forecast_hours=12&timezone=Asia%%2FBaghdad"
           % (",".join("%.3f" % a for a, _ in pts), ",".join("%.3f" % b for _, b in pts)))
    req = urllib.request.Request(url, headers={"User-Agent": "iraq-weather-app"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        raw = json.load(r)
    items = raw if isinstance(raw, list) else [raw]
    if len(items) != GRID_N * GRID_N:
        raise ValueError("unexpected grid size")
    times = items[0]["hourly"]["time"]
    nt = len(times)
    precip = [[[0.0] * GRID_N for _ in range(GRID_N)] for _ in range(nt)]
    cloud = [[[0.0] * GRID_N for _ in range(GRID_N)] for _ in range(nt)]
    for k, it in enumerate(items):
        r_, c_ = divmod(k, GRID_N)
        pr, cl = it["hourly"]["precipitation"], it["hourly"]["cloud_cover"]
        for t in range(nt):
            precip[t][r_][c_] = pr[t] or 0.0
            cloud[t][r_][c_] = cl[t] or 0.0
    now = dt.datetime.now().replace(minute=0, second=0, microsecond=0)
    ts = [dt.datetime.fromisoformat(x) for x in times]
    idx = max([i for i, x in enumerate(ts) if x <= now] or [0])
    return {"times": times, "precip": precip, "cloud": cloud, "now": idx}


def save_radar(radar):
    p = _radar_path()
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p + ".tmp", "w", encoding="utf-8") as f:
        json.dump({"when": dt.datetime.now().isoformat(), "data": radar}, f)
    os.replace(p + ".tmp", p)


def load_radar(max_age_h=None):
    try:
        with open(_radar_path(), encoding="utf-8") as f:
            blob = json.load(f)
        when = dt.datetime.fromisoformat(blob["when"])
        if max_age_h is not None and (dt.datetime.now() - when).total_seconds() > max_age_h * 3600:
            return None
        return blob["data"], when
    except Exception:
        return None


def radar_stats(radar, idx):
    pr = [v for row in radar["precip"][idx] for v in row]
    cl = [v for row in radar["cloud"][idx] for v in row]
    return {"max": max(pr), "wet": 100.0 * sum(1 for v in pr if v >= 0.1) / len(pr), "cloud": sum(cl) / len(cl)}


def demo_radar():
    """حزام أمطار يتحرك شرقاً — بديل تجريبي فقط."""
    import math
    now = dt.datetime.now().replace(minute=0, second=0, microsecond=0)
    times, precip, cloud = [], [], []
    for k in range(24):
        times.append((now + dt.timedelta(hours=k - 12)).strftime("%Y-%m-%dT%H:%M"))
        cx = 39.0 + 0.4 * k
        pr = [[0.0] * GRID_N for _ in range(GRID_N)]
        cl = [[0.0] * GRID_N for _ in range(GRID_N)]
        for r_, la in enumerate(RADAR_LATS):
            for c_, lo in enumerate(RADAR_LONS):
                band = math.exp(-(((lo - cx - (la - 33) * 0.3) / 1.1) ** 2 + ((la - 32.5) / 2.2) ** 2))
                pr[r_][c_] = round(max(0.0, 5.5 * band - 0.4), 2)
                cl[r_][c_] = round(min(100.0, 15 + 85 * band + 12 * math.sin(r_ + c_ * 0.7 + k * 0.3)), 1)
        precip.append(pr)
        cloud.append(cl)
    return {"times": times, "precip": precip, "cloud": cloud, "now": 12}


# ---------- إحصائيات تاريخية (Open-Meteo Archive) ----------
MONTHS_AR = ["كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول",
             "تشرين الأول", "تشرين الثاني", "كانون الأول"]


def _hist_path(key):
    return os.path.join(os.path.dirname(CACHE_PATH), "hist_%s.json" % key)


def _clean_history(dates, tmax, tmin, rain):
    rows = [(d, a, b, r or 0.0) for d, a, b, r in zip(dates, tmax, tmin, rain) if a is not None and b is not None]
    return {"dates": [r[0] for r in rows], "tmax": [r[1] for r in rows], "tmin": [r[2] for r in rows],
            "rain": [r[3] for r in rows]}


def fetch_history(city, days=365, timeout=20):
    """آخر سنة يومياً (الأرشيف متأخر ~5 أيام)."""
    end = dt.date.today() - dt.timedelta(days=6)
    start = end - dt.timedelta(days=days)
    url = ("https://archive-api.open-meteo.com/v1/archive?latitude=%s&longitude=%s&start_date=%s&end_date=%s"
           "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum&timezone=Asia%%2FBaghdad"
           % (city.lat, city.lon, start, end))
    req = urllib.request.Request(url, headers={"User-Agent": "iraq-weather-app"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        d = json.load(r)["daily"]
    return _clean_history(d["time"], d["temperature_2m_max"], d["temperature_2m_min"], d["precipitation_sum"])


def load_history(key, max_age_h=None):
    """(بيانات, وقت الحفظ) أو None. max_age_h يرفض الأقدم."""
    try:
        with open(_hist_path(key), encoding="utf-8") as f:
            blob = json.load(f)
        when = dt.datetime.fromisoformat(blob["when"])
        if max_age_h is not None and (dt.datetime.now() - when).total_seconds() > max_age_h * 3600:
            return None
        return blob["data"], when
    except Exception:
        return None


def save_history(key, hist):
    p = _hist_path(key)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p + ".tmp", "w", encoding="utf-8") as f:
        json.dump({"when": dt.datetime.now().isoformat(), "data": hist}, f)
    os.replace(p + ".tmp", p)


def history_summary(h):
    """أعلى/أدنى درجة، مجموع المطر، ومجاميع شهرية مرتبة زمنياً [(سنة, شهر, مم)]."""
    if not h["dates"]:
        return None
    i_hot = max(range(len(h["tmax"])), key=lambda i: h["tmax"][i])
    i_cold = min(range(len(h["tmin"])), key=lambda i: h["tmin"][i])
    months = {}
    for d, r in zip(h["dates"], h["rain"]):
        y, m = int(d[:4]), int(d[5:7])
        months[(y, m)] = months.get((y, m), 0.0) + r
    ms = sorted(months.items())[-12:]
    return {"hot": (h["tmax"][i_hot], h["dates"][i_hot]), "cold": (h["tmin"][i_cold], h["dates"][i_cold]),
            "rain_total": sum(h["rain"]), "months": [(y, m, v) for (y, m), v in ms]}


def demo_history(city):
    """موسمية تقريبية — تُعرض فقط كبديل مع شارة «تجريبي»."""
    import math
    end = dt.date.today() - dt.timedelta(days=6)
    base = 23 - (city.lat - 31) * 0.8
    dates, tmax, tmin, rain = [], [], [], []
    for i in range(365, -1, -1):
        d = end - dt.timedelta(days=i)
        s = math.sin((d.timetuple().tm_yday - 105) / 365 * 2 * math.pi)
        dates.append(d.isoformat())
        tmax.append(round(base + 15 * s + 3 * math.sin(i * 1.7), 1))
        tmin.append(round(base - 9 + 13 * s + 2 * math.sin(i * 2.3), 1))
        wet = d.month in (11, 12, 1, 2, 3, 4) and math.sin(i * 3.1) > 0.7
        rain.append(round(6 * math.sin(i * 3.1), 1) if wet else 0.0)
    return _clean_history(dates, tmax, tmin, rain)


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
