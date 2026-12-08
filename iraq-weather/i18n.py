"""ترجمة الواجهة إلى English: جدول عبارات يُطبَّق مركزياً عند رسم النص (بدون تغيير منطق التطبيق)."""
import re

LANG = "ar"

_T = {
    # تبويبات وطبقات
    "الغبار": "Dust", "الأمطار": "Rain", "الرطوبة": "Humidity", "الرياح": "Wind", "درجة الحرارة": "Temperature",
    "الإحصائيات": "Statistics", "التنبيهات": "Alerts", "الخريطة": "Map", "الرادار": "Radar", "التنبؤ": "Forecast",
    "الأحوال الجوية — العراق": "Iraq Weather", "الأحوال الجوية": "Weather", "جمهورية العراق": "Republic of Iraq",
    # بحث
    "بحث عن مدينة أو قضاء": "Search city or district", "عرض": "Show", "حذف من المحفوظات": "Remove from saved", "إغلاق": "Close",
    "اكتب اسم المدينة أو القضاء (مثال: سامراء، زاخو، الفاو)": "Type a city or district (e.g. Samarra, Zakho, Faw)",
    "بحث عن مدينة/قضاء (محلياً بالمحافظات المحفوظة + عبر الإنترنت بكل العراق).": "Search a city/district (saved governorates + online across Iraq).",
    "★ %s  ·  محفوظ": "★ %s  ·  saved", "%s  ·  محافظة": "%s  ·  governorate", "%d مكان محفوظ من %d": "%d saved of %d",
    "البحث على الإنترنت غير متاح الآن": "Online search unavailable now", "جاري البحث…": "Searching…",
    "تعذّر البحث على الإنترنت (نعرض المحفوظ والمحافظات فقط)": "Online search failed (showing saved and governorates only)",
    "%d نتيجة": "%d results", "اختر مكاناً محفوظاً (★) لحذفه": "Pick a saved place (★) to remove it",
    "تمت إضافة ": "Added ", "تعذّر جلب طقس المكان — جرّب لاحقاً": "Could not fetch weather — try later",
    "الحد الأقصى %d أماكن — احذف مكاناً أولاً": "Maximum %d places — remove one first", "جاري جلب طقس ": "Fetching weather ",
    "تم الحذف من المحفوظات": "Removed from saved", "تم تحديث الطقس": "Weather updated",
    "لا يوجد اتصال — آخر بيانات حقيقية (%s)": "Offline — last real data (%s)", "لا يوجد اتصال — بيانات تجريبية": "Offline — demo data",
    # حالة
    "الآن · تُحسّ كـ ": "Now · feels like ", "مباشر": "LIVE", "محفوظ ": "CACHED ", "تجريبي": "DEMO",
    "شروق %s  ·  غروب %s  ·  أمطار %.1f مم": "Sunrise %s  ·  Sunset %s  ·  Rain %.1f mm",
    "الضغط": "Pressure", "التنبؤ خلال الساعات القادمة": "Next hours", "الآن": "Now", "التنبؤ لخمسة أيام": "5-day forecast",
    "التنبؤ التفصيلي — ": "Detailed forecast — ", "درجة الحرارة خلال 48 ساعة": "Temperature over 48 hours",
    "احتمال المطر": "Rain chance", "التنبؤ لسبعة أيام": "7-day forecast", "%.1f مم": "%.1f mm",
    # رادار
    "جاري تحميل بيانات الرادار…": "Loading radar data…", "تعذّر تحميل بيانات الرادار": "Could not load radar data", "الرادار الجوي": "Weather radar", "بعد %d س": "in %d h", "قبل %d س": "%d h ago",
    "أعلى هطول": "Peak rain", "%.1f مم/س": "%.1f mm/h", "مساحة الأمطار": "Rain area", "معدل الغيوم": "Cloud cover",
    "الأقدم يميناً — الأحدث يساراً": "Oldest right — newest left", "خفيف": "Light", "غزير 8+ مم/س": "Heavy 8+ mm/h",
    "المصدر: نموذج جوي من Open-Meteo": "Source: Open-Meteo weather model",
    "شبكة تقريبية وليس رادار أمطار فعلياً": "Approximate grid, not a real rain radar",
    # تنبيهات
    "%d تنبيه نشط": "%d active alerts", "لا توجد تنبيهات": "No alerts", "المصدر: ": "Source: ",
    "الأجواء مستقرة بكل المحافظات": "Conditions are calm in all governorates",
    "نراقب العواصف والأمطار الغزيرة والحرّ والغبار والرياح": "Monitoring storms, heavy rain, heat, dust and wind",
    " و%d أخرى": " and %d more", "و%d تنبيهات أخرى": "and %d more alerts",
    "لا توجد تنبيهات حالياً": "No alerts right now",
    # إحصائيات
    "الإحصائيات — ": "Statistics — ", "جاري تحميل البيانات التاريخية…": "Loading historical data…",
    "أعلى درجة خلال سنة": "Highest in a year", "أدنى درجة خلال سنة": "Lowest in a year", "مجموع الأمطار (سنة)": "Total rain (year)",
    "%d مم": "%d mm", "%d شهراً": "%d months", "العظمى والصغرى — آخر 30 يوماً": "High & low — last 30 days",
    "الأمطار الشهرية (مم)": "Monthly rain (mm)", "لا توجد بيانات لهذا المكان بعد": "No data for this place yet",
    # إعدادات
    "الإعدادات": "Settings", "°C مئوية": "°C Celsius", "°F فهرنهايت": "°F Fahrenheit", "سرعة الرياح": "Wind speed",
    "التحديث التلقائي": "Auto refresh", "15 د": "15 min", "30 د": "30 min", "ساعة": "1 h", "يدوي": "Manual",
    "تُحفظ الإعدادات تلقائياً وتُطبَّق فوراً": "Settings save automatically and apply instantly",
    "تم تحديد بغداد وتحديث الطقس": "Baghdad selected, weather updated", "تعذّر حفظ الإعدادات": "Could not save settings",
    "قسم «%s» قيد التطوير": "Section «%s» is under development", "اللغة": "Language",
    # أيام وحالات
    "الاثنين": "Mon", "الثلاثاء": "Tue", "الأربعاء": "Wed", "الخميس": "Thu", "الجمعة": "Fri", "السبت": "Sat", "الأحد": "Sun",
    "صافٍ": "Clear", "غائم جزئياً": "Partly cloudy", "غائم": "Cloudy", "أمطار": "Rain", "عواصف رعدية": "Thunderstorms",
    "ضباب": "Fog", "ثلوج": "Snow", "اليوم": "Today", "غداً": "Tomorrow",
    # مدن
    "دهوك": "Duhok", "أربيل": "Erbil", "الموصل": "Mosul", "نينوى": "Nineveh", "كركوك": "Kirkuk", "السليمانية": "Sulaymaniyah",
    "حلبجة": "Halabja", "ديالى": "Diyala", "صلاح الدين": "Salahuddin", "بغداد": "Baghdad", "الأنبار": "Anbar",
    "كربلاء": "Karbala", "بابل": "Babil", "النجف": "Najaf", "الديوانية": "Diwaniyah", "الكوت": "Kut", "ميسان": "Maysan",
    "الناصرية": "Nasiriyah", "المثنى": "Muthanna", "البصرة": "Basra",
    # مستويات
    "منخفض": "Low", "متوسط": "Moderate", "عالٍ جداً": "Very high", "عالٍ": "High", "شديد": "Extreme",
    "جيد": "Good", "غير صحي للحساسين": "Unhealthy for sensitive", "غير صحي": "Unhealthy", "سيئ جداً": "Very poor", "خطر": "Danger",
    "قبل %d د": "%d min ago", "قبل %d يوم": "%d d ago", "كم/س": "km/h", "م/ث": "m/s", "ميل/س": "mph",
    "تحذير": "Warning", "تنبيه": "Notice", "خلال 48 ساعة": "within 48 h", "خلال 3 أيام": "within 3 days",
    "أمطار غزيرة واحتمال سيول": "Heavy rain, flash-flood risk", "موجة حر": "Heat wave", "برد وصقيع": "Cold & frost",
    "رياح قوية": "Strong winds", "غبار وعواصف ترابية": "Dust & sandstorms", "جودة هواء سيئة": "Poor air quality",
    "أشعة فوق بنفسجية شديدة": "Extreme UV",
    "كانون الثاني": "Jan", "شباط": "Feb", "آذار": "Mar", "نيسان": "Apr", "أيار": "May", "حزيران": "Jun", "تموز": "Jul",
    "آب": "Aug", "أيلول": "Sep", "تشرين الأول": "Oct", "تشرين الثاني": "Nov", "كانون الأول": "Dec",
    "،  ": ", ", " أو ": " or ",
}

_exact = dict(_T)
_pat = []
for k, v in sorted(_T.items(), key=lambda kv: -len(kv[0])):
    if "%" in k:
        rx = re.escape(k)
        rx = rx.replace(r"%s", r"(.+?)").replace(r"%d", r"(-?\d+)").replace(r"%\.1f", r"(-?\d+\.\d)")
        sub = v.replace("%s", "{}").replace("%d", "{}").replace("%.1f", "{}")
        _pat.append((re.compile("^" + rx + "$"), sub))
_words = sorted((k for k in _T if "%" not in k), key=len, reverse=True)
_ARABIC = re.compile("[؀-ۿ]")


def set_lang(lang):
    global LANG
    LANG = "en" if lang == "en" else "ar"


def tr(s):
    """يترجم النص المعروض عند LANG=en؛ ما لا يُعرف يبقى كما هو."""
    if LANG != "en" or not s or not _ARABIC.search(s):
        return s
    if s in _exact:
        return _exact[s]
    for rx, sub in _pat:
        m = rx.match(s)
        if m:
            return sub.format(*[tr(g) for g in m.groups()])
    for k in _words:
        if k in s:
            s = s.replace(k, _exact[k])
            if not _ARABIC.search(s):
                break
    return s
