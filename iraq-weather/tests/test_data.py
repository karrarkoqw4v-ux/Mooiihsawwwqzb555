import copy
import datetime as dt

import pytest

import data
from conftest import forecast_item


# ---------- جلب الطقس ----------
def test_fetch_live_parses_all_governorates(net):
    net([forecast_item() for _ in data.CITIES])
    w = data.fetch_live()
    assert set(w) == {c.key for c in data.CITIES}
    b = w["baghdad"]
    assert b.temp == 17.5 and b.kind == "partly" and b.is_day
    assert b.feels == pytest.approx(15.9) and b.uv == 2.6 and b.mm == 1.2
    assert (b.sunrise, b.sunset) == ("06:40", "17:05")
    assert len(b.hourly) == 5 and b.hourly[0][0] == "الآن"
    assert len(b.hourly48) == 48 and len(b.daily) == 7 and len(b.rain7) == 7
    assert b.rain == 0                       # None في الرد → 0 وليس خطأ


def test_fetch_live_rejects_wrong_size(net):
    net([forecast_item()])                   # مدينة وحدة فقط
    with pytest.raises(ValueError):
        data.fetch_live()


def test_fetch_air_failure_does_not_drop_weather(net, monkeypatch):
    net([forecast_item() for _ in data.CITIES])
    monkeypatch.setattr(data, "fetch_air", lambda *a, **k: (_ for _ in ()).throw(OSError("down")))
    w = data.fetch_live()
    assert w["basra"].pm10 is None           # الهواء اختياري


def test_fetch_air_values(net):
    net([{"current": {"pm10": 100.0 + i, "pm2_5": 30.0, "us_aqi": 90}} for i in range(len(data.CITIES))])
    a = data.fetch_air()
    assert a["duhok"] == (100.0, 30.0, 90) and len(a) == len(data.CITIES)


def test_code_to_kind():
    assert [data.code_to_kind(c) for c in (0, 2, 3, 45, 61, 82, 75, 95)] == \
        ["clear", "partly", "cloud", "fog", "rain", "rain", "snow", "storm"]


# ---------- الكاش ----------
def test_cache_roundtrip_and_corruption(tmp_path):
    w = data.demo_data()
    when = dt.datetime.now() - dt.timedelta(hours=3)
    p = str(tmp_path / "c.json")
    data.save_cache(w, when, p)
    got, t = data.load_cache(p)
    assert got["baghdad"] == w["baghdad"] and t == when
    open(p, "w").write("{bad")
    assert data.load_cache(p) is None
    assert data.load_cache(str(tmp_path / "missing.json")) is None


def test_age_ar():
    now = dt.datetime(2026, 1, 1, 12, 0)
    assert data.age_ar(now - dt.timedelta(seconds=20), now) == "الآن"
    assert data.age_ar(now - dt.timedelta(minutes=5), now) == "قبل 5 د"
    assert data.age_ar(now - dt.timedelta(hours=3), now) == "قبل 3 س"
    assert data.age_ar(now - dt.timedelta(days=2), now) == "قبل 2 يوم"


def test_demo_data_complete():
    w = data.demo_data()
    assert set(w) == {c.key for c in data.CITIES}
    assert all(len(x.hourly48) == 48 and len(x.daily) == 7 for x in w.values())


# ---------- التنبيهات ----------
def quiet():
    w = copy.deepcopy(data.demo_data())
    for x in w.values():
        x.pm10, x.aqi, x.mm7, x.wind, x.code, x.uv = 20, 40, [0] * 7, 10, 0, 1
        x.hourly48 = [(0, 20, 0, True, 0, "")] * 48
        x.daily = [("اليوم", 25, 12, 0)] * 7
    return w


def test_alerts_quiet_is_empty():
    assert data.compute_alerts(quiet()) == []


def test_alerts_rules_and_severity():
    w = quiet()
    b = w["basra"]
    b.daily[1] = ("غداً", 47, -1, 95)
    b.mm7[:3] = [35, 0, 0]
    b.wind, b.pm10, b.aqi, b.uv = 65, 520, 210, 12
    sev = {a["kind"]: a["sev"] for a in data.compute_alerts(w)}
    assert sev == {"storm": 2, "flood": 3, "heat": 3, "cold": 3, "wind": 3, "dust": 3, "air": 3, "uv": 2}


def test_alerts_thresholds_edges():
    w = quiet()
    w["anbar"].pm10 = 149
    assert data.compute_alerts(w) == []
    w["anbar"].pm10 = 150
    assert [(a["kind"], a["sev"]) for a in data.compute_alerts(w)] == [("dust", 1)]
    w["anbar"].pm10 = 300
    assert data.compute_alerts(w)[0]["sev"] == 2


def test_alerts_sorted_most_severe_first_and_wind_unit():
    w = quiet()
    w["basra"].wind = 65
    w["kut"].pm10 = 160
    al = data.compute_alerts(w, "ms")
    assert al[0]["kind"] == "wind" and al[0]["cities"][0][1].endswith("م/ث")


# ---------- إعدادات ----------
def test_settings_defaults_roundtrip_and_validation():
    assert data.load_settings() == data.DEFAULT_SETTINGS
    s = dict(data.DEFAULT_SETTINGS, unit="F", wind="ms", refresh_min=0)
    data.save_settings(s)
    assert data.load_settings() == s
    open(data._settings_path(), "w").write('{"unit":"K","wind":"ms","refresh_min":"x"}')
    got = data.load_settings()
    assert got["unit"] == "C" and got["wind"] == "ms" and got["refresh_min"] == 15


def test_fmt_wind():
    assert data.fmt_wind(36) == ("36", "كم/س")
    assert data.fmt_wind(36, "ms") == ("10.0", "م/ث")
    assert data.fmt_wind(36, "mph") == ("22", "ميل/س")


# ---------- بحث وأماكن ----------
def test_geocode_filters_non_iraq_and_duplicates(net):
    net({"results": [
        {"name": "سامراء", "admin1": "صلاح الدين", "latitude": 34.19, "longitude": 43.87, "country_code": "IQ"},
        {"name": "سامراء", "admin1": "صلاح الدين", "latitude": 34.1901, "longitude": 43.8699, "country_code": "IQ"},
        {"name": "Samara", "latitude": 53.2, "longitude": 50.1, "country_code": "RU"}]})
    r = data.geocode("سام")
    assert [x["name"] for x in r] == ["سامراء"]
    net({})
    assert data.geocode("xyz") == []


def test_places_persistence_and_garbage():
    assert data.load_places() == []
    ps = [{"key": "x_1_2", "name": "أ", "lat": 1.0, "lon": 2.0}]
    data.save_places(ps)
    assert data.load_places() == ps
    open(data._places_path(), "w").write('[{"bad":1}]')
    assert data.load_places() == []


def test_fetch_for_single_place(net):
    c = data.place_to_city({"key": "x_1_1", "name": "قضاء", "lat": 34.1, "lon": 43.8})
    net(forecast_item(temp=9.0))             # رد مكان واحد = كائن وليس قائمة
    assert data.fetch_for([c])["x_1_1"].temp == 9.0


# ---------- التاريخ والرادار ----------
def history_payload(n=366, last_none=True):
    end = dt.date.today() - dt.timedelta(days=6)
    dates = [(end - dt.timedelta(days=n - 1 - i)).isoformat() for i in range(n)]
    tail = [None] if last_none else []
    k = n - len(tail)
    return {"daily": {"time": dates, "temperature_2m_max": [30.0 + i % 7 for i in range(k)] + tail,
                      "temperature_2m_min": [15.0 + i % 5 for i in range(k)] + tail,
                      "precipitation_sum": [0.0 if i % 9 else 4.2 for i in range(k)] + tail}}


def test_history_fetch_summary_and_cache(net):
    net(history_payload())
    h = data.fetch_history(data.CITIES[0])
    assert len(h["dates"]) == 365            # اليوم الناقص (None) أُسقط
    s = data.history_summary(h)
    assert s["hot"][0] == 36.0 and s["cold"][0] == 15.0 and len(s["months"]) == 12
    data.save_history("x", h)
    assert data.load_history("x", 12)[0] == h
    assert data.load_history("x", 0) is None  # أقدم من الحد المسموح


def test_radar_fetch_stats_and_validation(net):
    n = data.GRID_N
    now = dt.datetime.now().replace(minute=0, second=0, microsecond=0)
    times = [(now + dt.timedelta(hours=k - 12)).strftime("%Y-%m-%dT%H:%M") for k in range(24)]
    items = [{"hourly": {"time": times, "precipitation": [2.5 if (k + i) % 5 == 0 else None for k in range(24)],
                         "cloud_cover": [50] * 24}} for i in range(n * n)]
    net(items)
    r = data.fetch_radar()
    assert len(r["times"]) == 24 and r["now"] == 12
    st = data.radar_stats(r, 12)
    assert st["max"] == 2.5 and 0 < st["wet"] < 100 and st["cloud"] == 50
    net(items[:-1])
    with pytest.raises(ValueError):
        data.fetch_radar()


def test_demo_radar_and_history_shapes():
    r = data.demo_radar()
    assert len(r["precip"]) == 24 and len(r["precip"][0]) == data.GRID_N
    h = data.demo_history(data.CITIES[0])
    assert len(h["dates"]) >= 360 and data.history_summary(h)["rain_total"] > 0


def test_english_translation():
    import i18n
    i18n.set_lang("en")
    try:
        assert i18n.tr("بغداد") == "Baghdad"
        assert i18n.tr("%d مكان محفوظ من %d" % (3, 20)) == "3 saved of 20"
        assert i18n.tr("shape 123") == "shape 123"
    finally:
        i18n.set_lang("ar")
