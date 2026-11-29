// بيانات النماذج. كل عنصر إعدادات يحمل مصدره: 'support' = ورد في دليل Apple الرسمي (عبر البحث)، 'mine' = من تصميمي أو معرفتي العامة وغير مؤكد.
window.DATA = {
  apps: [
    { n: 'المسلسلات', c: ['#ff375f', '#ff9f0a'], g: 'tv' },
    { n: 'الموسيقى', c: ['#ff2d55', '#ff6b81'], g: 'musical-notes' },
    { n: 'الصور', c: ['#30d158', '#0a84ff'], g: 'images' },
    { n: 'الألعاب', c: ['#5e5ce6', '#bf5af2'], g: 'game-controller' },
    { n: 'المتجر', c: ['#0a84ff', '#64d2ff'], g: 'storefront' },
    { n: 'الإعدادات', c: ['#8e8e93', '#48484a'], g: 'settings' },
    { n: 'يوتيوب', c: ['#ff3b30', '#b3150d'], g: 'logo-youtube' },
  ],
  profiles: [
    { n: 'كرّار', c: ['#0a84ff', '#5e5ce6'], g: 'person' }, { n: 'الضيف', c: ['#30d158', '#0fa66b'], g: 'happy' },
    { n: 'الأطفال', c: ['#ff9f0a', '#ff375f'], g: 'rocket' }, { n: 'غرفة النوم', c: ['#bf5af2', '#5e5ce6'], g: 'moon' },
  ],
  settings: [
    { id: 'general', n: 'عام', ic: 'settings', c: '#8e8e93', src: 'support' },
    { id: 'users', n: 'الملفات والحسابات', ic: 'person', c: '#0a84ff', src: 'support' },
    { id: 'video', n: 'الفيديو والصوت', ic: 'tv', c: '#5e5ce6', src: 'support' },
    { id: 'screensaver', n: 'شاشة التوقف', ic: 'moon', c: '#64d2ff', src: 'support' },
    { id: 'remotes', n: 'أجهزة التحكم والأجهزة', ic: 'radio-button-on', c: '#8e8e93', src: 'support' },
    { id: 'airplay', n: 'AirPlay و Apple Home', ic: 'albums', c: '#0a84ff', src: 'support' },
    { id: 'apps', n: 'التطبيقات', ic: 'apps', c: '#ff9f0a', src: 'support' },
    { id: 'network', n: 'الشبكة', ic: 'wifi', c: '#30d158', src: 'support' },
    { id: 'access', n: 'تسهيلات الاستخدام', ic: 'accessibility', c: '#0a84ff', src: 'support' },
    { id: 'notif', n: 'الإشعارات', ic: 'notifications', c: '#ff453a', src: 'support' },
  ],
  video: [
    { k: 'الصيغة', v: '4K ‏SDR ‏60 هرتز', src: 'support' },
    { k: 'مطابقة المحتوى', v: 'مطابقة النطاق الديناميكي · مطابقة معدل الإطارات', src: 'support' },
    { k: 'خرج HDMI', v: 'YCbCr', src: 'support' },
    { k: 'صيغة الصوت', v: 'تلقائي (Dolby Atmos)', src: 'support' },
    { k: 'مخرج الصوت', v: 'مكبّرات التلفزيون', src: 'support' },
    { k: 'المؤثرات الصوتية والموسيقى', v: 'تشغيل', t: 1, src: 'support' },
    { k: 'معايرة التلفزيون', v: '', src: 'support' },
  ],
  notif: [
    { n: 'المسلسلات', on: 1 }, { n: 'الموسيقى', on: 1 }, { n: 'الألعاب', on: 0 }, { n: 'المتجر', on: 1 }, { n: 'يوتيوب', on: 0 },
  ],
};
