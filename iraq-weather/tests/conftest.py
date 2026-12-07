"""أدوات مشتركة للاختبارات: ردود Open-Meteo وهمية بنفس شكل الرد الحقيقي + مجلد كاش مؤقت."""
import datetime as dt
import io
import json
import os
import sys

import pytest

os.environ.setdefault("QT_QPA_PLATFORM", "offscreen")
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

import data  # noqa: E402


class FakeResp(io.BytesIO):
    def __enter__(self):
        return self

    def __exit__(self, *a):
        pass


@pytest.fixture
def net(monkeypatch):
    """net(obj) يجعل urlopen يرجع obj كـ JSON؛ net(exc) يرمي الاستثناء."""
    def install(payload):
        def fake(req, timeout=0):
            if isinstance(payload, Exception):
                raise payload
            return FakeResp(json.dumps(payload).encode())
        monkeypatch.setattr(data.urllib.request, "urlopen", fake)
    return install


@pytest.fixture(autouse=True)
def tmp_cache(tmp_path, monkeypatch):
    monkeypatch.setattr(data, "CACHE_PATH", str(tmp_path / "iraq-weather" / "last.json"))


def forecast_item(temp=17.5, code=2, uv=2.6, mm=1.2, rain=10):
    now = dt.datetime.now().replace(minute=0, second=0, microsecond=0)
    start = now - dt.timedelta(hours=now.hour)
    times = [(start + dt.timedelta(hours=i)).strftime("%Y-%m-%dT%H:%M") for i in range(7 * 24)]
    days = [(now.date() + dt.timedelta(days=i)).isoformat() for i in range(7)]
    n = len(times)
    return {
        "current": {"time": now.strftime("%Y-%m-%dT%H:%M"), "temperature_2m": temp, "apparent_temperature": temp - 1.6,
                    "relative_humidity_2m": 55, "surface_pressure": 1011.2, "wind_speed_10m": 12.3,
                    "wind_direction_10m": 200, "weather_code": code, "is_day": 1},
        "hourly": {"time": times, "temperature_2m": [15.0] * n, "weather_code": [3] * n, "is_day": [1] * n,
                   "precipitation_probability": [rain] * n},
        "daily": {"time": days, "weather_code": [0, 1, 61, 95, 3, 0, 0], "temperature_2m_max": [20] * 7,
                  "temperature_2m_min": [10] * 7, "precipitation_probability_max": [None, 5, 5, 5, 5, 5, 5],
                  "sunrise": [d + "T06:40" for d in days], "sunset": [d + "T17:05" for d in days],
                  "uv_index_max": [uv] * 7, "precipitation_sum": [mm] * 7},
    }
