import data
import geo_iraq


def inside(pt, poly):
    x, y = pt
    c = False
    for (x1, y1), (x2, y2) in zip(poly, poly[1:] + poly[:1]):
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            c = not c
    return c


def test_border_bounds():
    xs = [p[0] for p in geo_iraq.BORDER]
    ys = [p[1] for p in geo_iraq.BORDER]
    assert 38.7 < min(xs) < 38.9 and 48.4 < max(xs) < 48.7
    assert 29.0 < min(ys) < 29.2 and 37.2 < max(ys) < 37.5
    assert len(geo_iraq.BORDER) > 100


def test_all_governorate_coordinates_are_inside_iraq():
    out = [c.key for c in data.CITIES if not inside((c.lon, c.lat), geo_iraq.BORDER)]
    assert out == []


def test_cities_unique_and_19_governorates():
    keys = [c.key for c in data.CITIES]
    assert len(keys) == len(set(keys)) == 19


def test_rivers_end_at_shatt_al_arab():
    assert geo_iraq.TIGRIS[-1] == geo_iraq.EUPHRATES[-1] == geo_iraq.SHATT[0]
