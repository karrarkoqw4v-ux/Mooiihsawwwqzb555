// كتالوج الإعدادات: كل بند مرتبط بمفتاح حقيقي في Settings.Global / Secure / System.
// (المفتاح غير المدعوم في تلفزيون معين يُقرأ كـ«غير مضبوط» والكتابة عليه لا تؤذي).
export type Ns = 'global' | 'secure' | 'system';
export type Choice = { label: string; value: string };
type Base = { id: string; title: string; desc?: string };
export type Item =
  | (Base & { kind: 'toggle'; ns: Ns; key: string; on?: string; off?: string })
  | (Base & { kind: 'choice'; ns: Ns; key: string; choices: Choice[] })
  | (Base & { kind: 'preset'; options: { label: string; puts: [Ns, string, string][] }[] })
  | (Base & { kind: 'info'; field: string })
  | (Base & { kind: 'modes' | 'apps-summary' | 'custom' | 'wallpapers' });
export type Cat = { id: string; title: string; icon: string; items: Item[] };

const C = (label: string, value: string): Choice => ({ label, value });
const SCALES = [C('بدون', '0'), C('0.5×', '0.5'), C('1×', '1'), C('1.5×', '1.5'), C('2×', '2'), C('5×', '5'), C('10×', '10')];
const t = (id: string, title: string, ns: Ns, key: string, desc?: string, on = '1', off = '0'): Item => ({ id, title, desc, kind: 'toggle', ns, key, on, off });
const ch = (id: string, title: string, ns: Ns, key: string, choices: Choice[], desc?: string): Item => ({ id, title, desc, kind: 'choice', ns, key, choices });
const info = (id: string, title: string, field: string, desc?: string): Item => ({ id, title, desc, kind: 'info', field });

export const CATALOG: Cat[] = [
  { id: 'net', title: 'الشبكة والإنترنت', icon: 'wifi', items: [
    info('ssid', 'الشبكة الحالية', 'ssid'), info('ip', 'عنوان IP', 'ip'), info('link', 'سرعة الاتصال', 'link'), info('rssi', 'قوة الإشارة', 'rssi'),
    { id: 'dns', title: 'DNS خاص (حجب الإعلانات)', desc: 'يحجب نطاقات الإعلانات والتتبع لكل التطبيقات', kind: 'preset', options: [
      { label: 'إيقاف', puts: [['global', 'private_dns_mode', 'off']] },
      { label: 'تلقائي', puts: [['global', 'private_dns_mode', 'opportunistic']] },
      { label: 'AdGuard', puts: [['global', 'private_dns_mode', 'hostname'], ['global', 'private_dns_specifier', 'dns.adguard-dns.com']] },
      { label: 'Cloudflare', puts: [['global', 'private_dns_mode', 'hostname'], ['global', 'private_dns_specifier', 'one.one.one.one']] },
      { label: 'Google', puts: [['global', 'private_dns_mode', 'hostname'], ['global', 'private_dns_specifier', 'dns.google']] },
    ] },
    ch('captive', 'بوابات تسجيل الدخول للشبكة', 'global', 'captive_portal_mode', [C('تجاهل', '0'), C('اسأل', '1'), C('تجنّب', '2')]),
    t('wscan', 'البحث عن الواي فاي دائماً', 'global', 'wifi_scan_always_enabled', 'حتى مع إيقاف الواي فاي'),
    t('bscan', 'البحث عن البلوتوث دائماً', 'global', 'ble_scan_always_enabled'),
    t('badwifi', 'تجنّب الشبكات الضعيفة', 'global', 'network_avoid_bad_wifi', undefined, '1', '0'),
    t('wnotif', 'إشعار الشبكات المتاحة', 'global', 'wifi_networks_available_notification_on'),
  ] },
  { id: 'display', title: 'الشاشة والدقة', icon: 'desktop', items: [
    { id: 'modes', title: 'الدقة ومعدل التحديث (هيرتز)', kind: 'modes' },
    info('curmode', 'الوضع الحالي', 'curmode'), info('density', 'كثافة العرض (DPI)', 'density'), info('hdr', 'HDR المدعوم', 'hdr'),
    ch('font', 'حجم الخط', 'system', 'font_scale', [C('0.85×', '0.85'), C('عادي', '1.0'), C('1.15×', '1.15'), C('1.3×', '1.3'), C('1.5×', '1.5')]),
    ch('peak', 'أعلى معدل تحديث', 'system', 'peak_refresh_rate', [C('24', '24.0'), C('30', '30.0'), C('50', '50.0'), C('60', '60.0'), C('90', '90.0'), C('120', '120.0')], 'يعتمد على دعم جهازك'),
    ch('min', 'أدنى معدل تحديث', 'system', 'min_refresh_rate', [C('24', '24.0'), C('30', '30.0'), C('50', '50.0'), C('60', '60.0')]),
    ch('sleep', 'إطفاء الشاشة بعد', 'system', 'screen_off_timeout', [C('15 ث', '15000'), C('30 ث', '30000'), C('دقيقة', '60000'), C('5 د', '300000'), C('10 د', '600000'), C('30 د', '1800000')]),
    t('hdmi', 'التحكم عبر HDMI-CEC', 'global', 'hdmi_control_enabled', 'تشغيل الأجهزة المتصلة بالريموت'),
    t('hdmiwake', 'تشغيل تلقائي عند HDMI', 'global', 'hdmi_control_auto_wakeup_enabled'),
    t('hdmioff', 'إطفاء الأجهزة تلقائياً', 'global', 'hdmi_control_auto_device_off_enabled'),
    t('ss', 'شاشة التوقف', 'secure', 'screensaver_enabled'),
    t('ssleep', 'تشغيل شاشة التوقف عند السكون', 'secure', 'screensaver_activate_on_sleep'),
  ] },
  { id: 'sound', title: 'الصوت والتنبيهات', icon: 'volume-high', items: [
    t('sfx', 'أصوات النظام', 'system', 'sound_effects_enabled', 'أصوات التنقل والضغط'),
    t('haptic', 'الاهتزاز عند اللمس', 'system', 'haptic_feedback_enabled'),
    t('headsup', 'الإشعارات المنبثقة', 'global', 'heads_up_notifications_enabled'),
    t('capt', 'الترجمة النصية (Captions)', 'secure', 'accessibility_captioning_enabled'),
  ] },
  { id: 'apps', title: 'التطبيقات', icon: 'apps', items: [
    { id: 'appsum', title: 'التطبيقات المثبتة', kind: 'apps-summary' },
    t('resizable', 'فرض تغيير حجم النوافذ', 'global', 'force_resizable_activities', 'يساعد تطبيقات الجوال على التلفزيون'),
    t('finish', 'إنهاء الأنشطة فور الخروج', 'global', 'always_finish_activities'),
    t('verifyadb', 'فحص التطبيقات عبر ADB', 'global', 'verifier_verify_adb_installs'),
    t('pkgverify', 'فحص أمان التثبيت', 'global', 'package_verifier_enable'),
    t('nonmarket', 'مصادر غير معروفة (قديم)', 'secure', 'install_non_market_apps'),
  ] },
  { id: 'privacy', title: 'الخصوصية والأمان', icon: 'shield-checkmark', items: [
    ch('loc', 'الموقع', 'secure', 'location_mode', [C('متوقف', '0'), C('دقة عالية', '3')]),
    t('invert', 'قلب الألوان', 'secure', 'accessibility_display_inversion_enabled'),
    t('contrast', 'نص عالي التباين', 'secure', 'high_text_contrast_enabled'),
    ch('longpress', 'مدة الضغط المطوّل', 'secure', 'long_press_timeout', [C('250', '250'), C('400', '400'), C('500', '500'), C('1000', '1000')], 'بالملّي ثانية'),
  ] },
  { id: 'look', title: 'الخلفيات والمظهر', icon: 'color-palette', items: [
    { id: 'wp', title: 'خلفية الواجهة المتحركة', kind: 'wallpapers' },
    ch('night', 'الوضع الداكن للنظام', 'secure', 'ui_night_mode', [C('داكن', '2'), C('فاتح', '1'), C('تلقائي', '0')]),
    ch('wanim', 'حركة النوافذ', 'global', 'window_animation_scale', SCALES),
    ch('tanim', 'حركة الانتقالات', 'global', 'transition_animation_scale', SCALES),
    ch('aanim', 'مدة الحركات', 'global', 'animator_duration_scale', SCALES),
  ] },
  { id: 'dev', title: 'خيارات المطوّر', icon: 'terminal', items: [
    t('devon', 'خيارات المطوّر', 'global', 'development_settings_enabled'),
    t('adb', 'تصحيح أخطاء USB (ADB)', 'global', 'adb_enabled'),
    t('adbwifi', 'التصحيح اللاسلكي', 'global', 'adb_wifi_enabled', 'أندرويد 11 وأحدث'),
    t('waitdbg', 'انتظار مصحّح الأخطاء', 'global', 'wait_for_debugger'),
    t('verifyadb2', 'التحقق من التطبيقات عبر ADB', 'global', 'verifier_verify_adb_installs'),
    ch('stay', 'إبقاء الشاشة مفتوحة أثناء الشحن', 'global', 'stay_on_while_plugged_in', [C('متوقف', '0'), C('AC', '1'), C('USB', '2'), C('AC+USB', '3'), C('الكل', '7')]),
    t('touches', 'إظهار اللمسات', 'system', 'show_touches'),
    t('pointer', 'موقع المؤشر', 'system', 'pointer_location'),
    t('viewattr', 'تصحيح سمات العرض', 'global', 'debug_view_attributes'),
    ch('dwanim', 'مقياس حركة النوافذ', 'global', 'window_animation_scale', SCALES),
    ch('dtanim', 'مقياس حركة الانتقال', 'global', 'transition_animation_scale', SCALES),
    ch('daanim', 'مقياس مدة الرسوم', 'global', 'animator_duration_scale', SCALES),
    t('dfinish', 'عدم الاحتفاظ بالأنشطة', 'global', 'always_finish_activities'),
    t('anr', 'إظهار أخطاء ANR للخلفية', 'secure', 'anr_show_background'),
    t('dresize', 'فرض تغيير حجم الأنشطة', 'global', 'force_resizable_activities'),
    t('freeform', 'النوافذ الحرة', 'global', 'enable_freeform_support'),
    t('mdata', 'البيانات الخلوية دائماً', 'global', 'mobile_data_always_on'),
    ch('rot', 'اتجاه الشاشة', 'system', 'user_rotation', [C('0°', '0'), C('90°', '1'), C('180°', '2'), C('270°', '3')], 'مع إيقاف التدوير التلقائي'),
    t('autorot', 'تدوير تلقائي', 'system', 'accelerometer_rotation'),
    { id: 'custom', title: 'إعدادات مخصصة', desc: 'أضف أي مفتاح إعدادات نظام تريده وعدّل قيمته مباشرة', kind: 'custom' },
  ] },
  { id: 'input', title: 'التحكم والإدخال', icon: 'game-controller', items: [
    ch('ptrspeed', 'سرعة المؤشر', 'system', 'pointer_speed', [C('بطيء', '-4'), C('متوسط', '0'), C('سريع', '4'), C('أسرع', '7')]),
    ch('lp2', 'مدة الضغط المطوّل', 'secure', 'long_press_timeout', [C('250', '250'), C('400', '400'), C('500', '500'), C('1000', '1000')], 'بالملّي ثانية'),
    ch('mp', 'مدة الضغط المتعدد', 'secure', 'multi_press_timeout', [C('200', '200'), C('300', '300'), C('400', '400'), C('600', '600')]),
    t('touchsnd', 'أصوات اللمس', 'system', 'sound_effects_enabled'),
    t('stylus', 'اهتزاز لوحة المفاتيح', 'system', 'haptic_feedback_enabled'),
  ] },
  { id: 'time', title: 'التاريخ والوقت', icon: 'time', items: [
    t('autotime', 'الوقت التلقائي', 'global', 'auto_time'),
    t('autotz', 'المنطقة الزمنية التلقائية', 'global', 'auto_time_zone'),
    ch('h24', 'تنسيق الساعة', 'system', 'time_12_24', [C('12 ساعة', '12'), C('24 ساعة', '24')]),
  ] },
  { id: 'storage', title: 'التخزين والذاكرة', icon: 'server', items: [
    info('st', 'مساحة التخزين', 'storage'), info('ram', 'الذاكرة العشوائية', 'ram'),
  ] },
  { id: 'about', title: 'حول التلفزيون', icon: 'information-circle', items: [
    info('model', 'الطراز', 'model'), info('brand', 'الشركة', 'brand'), info('android', 'نسخة أندرويد', 'android'), info('patch', 'تحديث الأمان', 'patch'),
    info('build', 'رقم البناء', 'build'), info('perm', 'صلاحية تعديل الإعدادات', 'perm', 'تُمنح من تطبيق الريموت (ربط التلفزيون)'),
  ] },
];
