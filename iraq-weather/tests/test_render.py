"""اختبار دخان للرسم: كل تبويب يُرسم بدون أخطاء والصورة ليست فارغة."""
import pytest

pytest.importorskip("PySide6.QtWidgets")
try:
    import main
    from PySide6.QtWidgets import QApplication
except ImportError as e:           # مكتبات النظام (libEGL) غير متوفرة
    pytest.skip(str(e), allow_module_level=True)


@pytest.fixture(scope="module")
def win():
    app = QApplication.instance() or QApplication([])
    main.load_fonts()
    w = main.Canvas(offline=True)
    w.resize(1193, 1318)
    w.show()
    w.t = 3.0
    yield w
    w.close()


def distinct_colors(img):
    step = 24
    return len({img.pixel(x, y) for x in range(0, img.width(), step) for y in range(0, img.height(), step)})


@pytest.mark.parametrize("tab", ["map", "forecast", "stats", "alerts", "radar"])
def test_every_tab_renders(win, tab):
    win.tab = tab
    if tab == "stats":
        win.want_history()
    if tab == "radar":
        win.want_radar()
    img = win.grab().toImage()
    assert (img.width(), img.height()) == (1193, 1318)
    assert distinct_colors(img) > 40


@pytest.mark.parametrize("layer", ["temp", "wind", "humidity", "rain", "dust"])
def test_every_layer_renders(win, layer):
    win.tab, win.layer = "map", layer
    assert distinct_colors(win.grab().toImage()) > 40


def test_hit_regions_and_settings_click(win):
    from PySide6.QtCore import QPointF
    win.tab, win.layer, win.show_settings = "map", "temp", False
    win.grab()

    def click(x, y):
        pos = QPointF(win.ox + x * win.s, win.oy + y * win.s)

        class E:
            def position(self_):
                return pos
        win.mousePressEvent(E())
    click(686, 108)                       # زر الإعدادات
    win.grab()
    assert win.show_settings
    click(50, 1000)                       # خارج اللوحة يغلق
    assert not win.show_settings
    win.grab()                            # التطبيق الحقيقي يعيد الرسم باستمرار فتتحدث مناطق اللمس
    click(450, 1045)                      # طبقة الرياح
    assert win.layer == "wind"
