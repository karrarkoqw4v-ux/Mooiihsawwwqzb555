import React, { useEffect, useRef, useState } from 'react';
import { Animated, Easing, Platform, Pressable, ScrollView, Text as RNText, TextProps, View, useWindowDimensions } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { useFonts, Cairo_400Regular, Cairo_700Bold } from '@expo-google-fonts/cairo';
import Wallpaper from './src/Wallpaper';
import { C, WALLPAPERS } from './src/theme';

// ===== TV Raymond System — واجهة تلفزيون بنمط Android TV (Material You) =====
// كل الأيقونات من خط أيقونات النظام (Ionicons) وليست إيموجي.

const T = ({ style, ...p }: TextProps) => <RNText {...p} style={[{ fontFamily: 'Cairo_400Regular', color: C.text }, style]} />;
const B = ({ style, ...p }: TextProps) => <RNText {...p} style={[{ fontFamily: 'Cairo_700Bold', color: C.text }, style]} />;

type Route = 'home' | 'apps' | 'settings' | 'system';
const q = (k: string) => { try { return Platform.OS === 'web' ? new URLSearchParams((globalThis as any).location?.search ?? '').get(k) : null; } catch { return null; } };

// بطاقة قابلة للتركيز (D-pad): تكبر وتتوهج عند التركيز وتنضغط عند الضغط
function Focusable({ children, style, onPress, focused, radius = 28 }: any) {
  const [f, setF] = useState(false);
  const [p, setP] = useState(false);
  const on = f || focused;
  return (
    <Pressable
      focusable onFocus={() => setF(true)} onBlur={() => setF(false)} onPress={onPress}
      onPressIn={() => setP(true)} onPressOut={() => setP(false)}
      style={[style, {
        borderRadius: radius, borderWidth: on ? 4 : 0, borderColor: C.primary,
        transform: [{ scale: p ? 0.96 : on ? 1.06 : 1 }],
        ...(on ? ({ boxShadow: '0 0 50px rgba(214,227,255,0.35)' } as any) : {}),
      }]}
    >
      {children}
    </Pressable>
  );
}

const APPS: { name: string; icon: any; c: [string, string]; tv?: boolean }[] = [
  { name: 'يوتيوب', icon: 'logo-youtube', c: ['#e53935', '#b71c1c'], tv: true },
  { name: 'نتفلكس', icon: 'film', c: ['#e50914', '#7a0008'], tv: true },
  { name: 'برايم', icon: 'play-circle', c: ['#1b6ac9', '#0d3b7a'], tv: true },
  { name: 'تويتر', icon: 'logo-twitter', c: ['#1d9bf0', '#0b5a9a'] },
  { name: 'إنستغرام', icon: 'logo-instagram', c: ['#f58529', '#8134af'] },
  { name: 'تيك توك', icon: 'logo-tiktok', c: ['#25f4ee', '#fe2c55'] },
  { name: 'سناب شات', icon: 'logo-snapchat', c: ['#ffe94d', '#e0b800'] },
  { name: 'واتساب', icon: 'logo-whatsapp', c: ['#25d366', '#0e7a3a'] },
  { name: 'ديسكورد', icon: 'logo-discord', c: ['#7289da', '#3b4a8f'] },
  { name: 'تويتش', icon: 'logo-twitch', c: ['#9146ff', '#4a2799'] },
  { name: 'ألعاب', icon: 'game-controller', c: ['#2fbf71', '#16703f'], tv: true },
  { name: 'موسيقى', icon: 'musical-notes', c: ['#ff7a45', '#b33a12'], tv: true },
  { name: 'المتصفح', icon: 'globe', c: ['#2f8af5', '#164a8f'] },
  { name: 'الملفات', icon: 'folder', c: ['#f5a623', '#a86a0a'], tv: true },
  { name: 'المعرض', icon: 'images', c: ['#b66dff', '#5a2a9f'] },
  { name: 'الكاميرا', icon: 'camera', c: ['#4a5068', '#262a3a'] },
];

function AppTile({ a, focused, size = 190 }: any) {
  return (
    <Focusable focused={focused} style={{ width: size, alignItems: 'center' }} radius={size * 0.24}>
      <LinearGradient colors={a.c} start={{ x: 0.1, y: 0 }} end={{ x: 0.9, y: 1 }} style={{ width: size, height: size * 0.92, borderRadius: size * 0.24, alignItems: 'center', justifyContent: 'center' }}>
        <Ionicons name={a.icon} size={size * 0.46} color="#fff" />
      </LinearGradient>
      <B style={{ fontSize: 22, marginTop: 10 }}>{a.name}</B>
    </Focusable>
  );
}

// ---------- الشريط العلوي ----------
function Clock() {
  const [t, setT] = useState(new Date());
  useEffect(() => { const i = setInterval(() => setT(new Date()), 15000); return () => clearInterval(i); }, []);
  const h = t.getHours() % 12 || 12, m = String(t.getMinutes()).padStart(2, '0');
  return <B style={{ fontSize: 34 }}>{h}:{m} {t.getHours() >= 12 ? 'م' : 'ص'}</B>;
}
function TopBar({ route, setRoute }: { route: Route; setRoute: (r: Route) => void }) {
  const tabs: [Route, string][] = [['home', 'الرئيسية'], ['apps', 'التطبيقات'], ['system', 'تطبيق النظام'], ['settings', 'الإعدادات']];
  return (
    <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 18, paddingHorizontal: 64, paddingTop: 34, height: 118 }}>
      <View style={{ width: 58, height: 58, borderRadius: 29, backgroundColor: C.surface2, alignItems: 'center', justifyContent: 'center' }}><Ionicons name="person" size={30} color={C.text} /></View>
      <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 12, height: 58, borderRadius: 29, paddingHorizontal: 26, backgroundColor: C.surface }}>
        <Ionicons name="search" size={26} color={C.sub} /><T style={{ fontSize: 24, color: C.sub }}>ابحث في التلفزيون</T>
      </View>
      <View style={{ flexDirection: 'row-reverse', gap: 8, marginRight: 22 }}>
        {tabs.map(([r, n]) => (
          <Pressable key={r} focusable onPress={() => setRoute(r)} style={{ paddingHorizontal: 28, height: 52, borderRadius: 26, justifyContent: 'center', backgroundColor: route === r ? C.primary : 'transparent' }}>
            <B style={{ fontSize: 24, color: route === r ? C.onPrimary : C.sub }}>{n}</B>
          </Pressable>
        ))}
      </View>
      <View style={{ marginRight: 'auto', flexDirection: 'row', alignItems: 'center', gap: 22 }}>
        <Clock />
        <Ionicons name="wifi" size={30} color={C.text} /><Ionicons name="bluetooth" size={28} color={C.text} /><Ionicons name="notifications" size={28} color={C.text} />
      </View>
    </View>
  );
}

// ---------- الرئيسية ----------
function Home({ setRoute }: { setRoute: (r: Route) => void }) {
  const quick: [string, any, boolean][] = [['الواي فاي', 'wifi', true], ['البلوتوث', 'bluetooth', true], ['الدقة والهيرتز', 'tv', false], ['حجب الإعلانات', 'shield-checkmark', true], ['وضع الألعاب', 'game-controller', false]];
  return (
    <View style={{ paddingHorizontal: 64 }}>
      <Focusable focused style={{ height: 330, marginTop: 8, overflow: 'hidden' }} radius={40} onPress={() => setRoute('system')}>
        <LinearGradient colors={['#1b2a6b', '#6a2f8f', '#d9586a']} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, borderRadius: 36, padding: 52, justifyContent: 'center' }}>
          <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 14 }}>
            <View style={{ width: 70, height: 70, borderRadius: 24, backgroundColor: 'rgba(255,255,255,0.2)', alignItems: 'center', justifyContent: 'center' }}><Ionicons name="sparkles" size={40} color="#fff" /></View>
            <B style={{ fontSize: 60 }}>تطبيق النظام</B>
          </View>
          <T style={{ fontSize: 28, color: '#e6e8f5', marginTop: 12, textAlign: 'right' }}>شغّل تطبيقات الجوال على التلفزيون: تويتر، إنستغرام، تيك توك وغيرها.</T>
        </LinearGradient>
      </Focusable>
      <B style={{ fontSize: 34, marginTop: 34, marginBottom: 16, textAlign: 'right' }}>إعدادات سريعة</B>
      <View style={{ flexDirection: 'row-reverse', gap: 22 }}>
        {quick.map(([n, ic, on]) => (
          <Focusable key={n} style={{ width: 300, height: 130, backgroundColor: on ? C.primary : C.surface, padding: 22, justifyContent: 'space-between' }} radius={30}>
            <Ionicons name={ic} size={36} color={on ? C.onPrimary : C.text} />
            <B style={{ fontSize: 26, color: on ? C.onPrimary : C.text, textAlign: 'right' }}>{n}</B>
          </Focusable>
        ))}
      </View>
      <B style={{ fontSize: 34, marginTop: 34, marginBottom: 16, textAlign: 'right' }}>تطبيقاتي</B>
      <View style={{ flexDirection: 'row-reverse', gap: 26 }}>
        {APPS.slice(0, 7).map((a, i) => <AppTile key={a.name} a={a} size={170} focused={false} />)}
      </View>
    </View>
  );
}

// ---------- التطبيقات ----------
function Apps() {
  return (
    <View style={{ paddingHorizontal: 64 }}>
      <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
        <B style={{ fontSize: 40 }}>كل التطبيقات</B>
        <View style={{ flexDirection: 'row-reverse', gap: 12 }}>
          {['الكل', 'تطبيقات التلفزيون', 'تطبيقات الجوال'].map((n, i) => (
            <View key={n} style={{ paddingHorizontal: 22, height: 46, borderRadius: 23, justifyContent: 'center', backgroundColor: i === 0 ? C.primary : C.surface }}><B style={{ fontSize: 21, color: i === 0 ? C.onPrimary : C.text }}>{n}</B></View>
          ))}
        </View>
      </View>
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 34, justifyContent: 'flex-start' }}>
        {APPS.map((a, i) => (
          <View key={a.name}>
            <AppTile a={a} size={196} focused={i === 4} />
            {!a.tv && <View style={{ position: 'absolute', top: -8, left: 6, backgroundColor: C.warn, borderRadius: 14, paddingHorizontal: 12, height: 28, justifyContent: 'center' }}><B style={{ fontSize: 14, color: '#2a1700' }}>تطبيق جوال</B></View>}
          </View>
        ))}
      </View>
    </View>
  );
}

// ---------- الإعدادات ----------
const CATS: [string, any][] = [['الشبكة والإنترنت', 'wifi'], ['الشاشة والدقة', 'desktop'], ['الصوت', 'volume-high'], ['التطبيقات', 'apps'], ['الخصوصية والإعلانات', 'shield-checkmark'], ['الخلفيات والمظهر', 'color-palette'], ['التخزين', 'server'], ['النظام', 'settings'], ['حول التلفزيون', 'information-circle']];

function Switch2({ on }: { on: boolean }) {
  return (
    <View style={{ width: 96, height: 54, borderRadius: 27, backgroundColor: on ? C.primary : '#3a3f55', justifyContent: 'center' }}>
      <View style={{ position: 'absolute', top: 7, [on ? 'left' : 'right']: 7, width: 40, height: 40, borderRadius: 20, backgroundColor: on ? C.onPrimary : '#8a90a8' } as any} />
    </View>
  );
}
const Line = ({ t, d, on, right }: { t: string; d?: string; on?: boolean; right?: React.ReactNode }) => (
  <Focusable style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', padding: 26, backgroundColor: C.surface, marginBottom: 14 }} radius={28}>
    <View style={{ flex: 1 }}>
      <B style={{ fontSize: 30, textAlign: 'right' }}>{t}</B>
      {d ? <T style={{ fontSize: 22, color: C.sub, textAlign: 'right', marginTop: 4 }}>{d}</T> : null}
    </View>
    {right ?? (on !== undefined ? <Switch2 on={on} /> : <Ionicons name="chevron-back" size={30} color={C.sub} />)}
  </Focusable>
);
const Chip = ({ t, on }: { t: string; on?: boolean }) => (
  <Focusable focused={false} style={{ paddingHorizontal: 30, height: 64, justifyContent: 'center', backgroundColor: on ? C.primary : C.surface2 }} radius={32}><B style={{ fontSize: 26, color: on ? C.onPrimary : C.text }}>{t}</B></Focusable>
);

function Settings({ cat }: { cat: number }) {
  return (
    <View style={{ flexDirection: 'row-reverse', paddingHorizontal: 64, gap: 40 }}>
      <View style={{ width: 520 }}>
        {CATS.map(([n, ic], i) => (
          <Focusable key={n} focused={false} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 18, height: 76, paddingHorizontal: 26, backgroundColor: i === cat ? C.primary : 'transparent' }} radius={38}>
            <Ionicons name={ic} size={30} color={i === cat ? C.onPrimary : C.sub} />
            <B style={{ fontSize: 27, color: i === cat ? C.onPrimary : C.text }}>{n}</B>
          </Focusable>
        ))}
      </View>
      <ScrollView style={{ flex: 1 }} contentContainerStyle={{ paddingBottom: 40 }}>
        {cat === 1 ? (
          <>
            <B style={{ fontSize: 46, textAlign: 'right', marginBottom: 20 }}>الشاشة والدقة</B>
            <Line t="الدقة الحالية" d="3840 × 2160 (4K UHD) · كثافة 320 dpi" right={<B style={{ fontSize: 26, color: C.accent }}>4K</B>} />
            <View style={{ padding: 26, borderRadius: 28, backgroundColor: C.surface, marginBottom: 14 }}>
              <B style={{ fontSize: 30, textAlign: 'right' }}>معدل التحديث (هيرتز)</B>
              <T style={{ fontSize: 21, color: C.sub, textAlign: 'right', marginTop: 4, marginBottom: 16 }}>القيم المتاحة حسب شاشتك وكيبل HDMI</T>
              <View style={{ flexDirection: 'row-reverse', gap: 14, flexWrap: 'wrap' }}>
                {['24 Hz', '30 Hz', '50 Hz', '60 Hz', '120 Hz'].map((h) => <Chip key={h} t={h} on={h === '60 Hz'} />)}
              </View>
            </View>
            <Line t="وضع الدقة" d="1080p · 1440p · 2160p حسب الأوضاع المدعومة" />
            <Line t="HDR" d="HDR10 · HLG · Dolby Vision (إن كانت مدعومة)" on />
            <Line t="مطابقة معدل الإطارات تلقائياً" d="يغيّر الهيرتز حسب الفيديو (24p للأفلام)" on />
            <Line t="حجم عناصر الواجهة (Density)" d="320 dpi" />
            <Line t="ضبط الحواف (Overscan)" d="تصحيح قص الصورة على الأطراف" />
            <Line t="+ إضافة إعداد جديد" d="أضف أي صفحة إعدادات نظام تريدها هنا" right={<Ionicons name="add-circle" size={40} color={C.primary} />} />
          </>
        ) : cat === 5 ? (
          <>
            <B style={{ fontSize: 46, textAlign: 'right', marginBottom: 20 }}>الخلفيات والمظهر</B>
            <View style={{ flexDirection: 'row-reverse', gap: 22, marginBottom: 20 }}>
              {WALLPAPERS.map((w, i) => (
                <Focusable key={w.id} focused={i === 0} style={{ width: 300, height: 190, overflow: 'hidden' }} radius={30}>
                  <LinearGradient colors={[...w.colors] as any} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, borderRadius: 26, justifyContent: 'flex-end', padding: 18 }}>
                    <B style={{ fontSize: 26 }}>{w.name}</B>
                  </LinearGradient>
                </Focusable>
              ))}
            </View>
            <Line t="خلفية متحركة" d="حركة هادئة بالخلفية في كل الشاشات" on />
            <Line t="الوضع الداكن" d="تلقائي حسب الوقت" on />
            <Line t="تأثيرات الضغط والتركيز" d="تكبير وتوهج عند التنقل" on />
            <Line t="سرعة الحركات" d="عادية" />
          </>
        ) : (
          <>
            <B style={{ fontSize: 46, textAlign: 'right', marginBottom: 20 }}>{CATS[cat][0]}</B>
            <Line t="الواي فاي" d="Home-5G · إشارة قوية" right={<Ionicons name="wifi" size={34} color={C.good} />} />
            <Line t="شبكة سلكية (Ethernet)" d="غير متصلة" />
            <Line t="DNS خاص" d="dns.adguard-dns.com (حجب الإعلانات)" on />
            <Line t="مشاركة الشاشة (Cast)" on />
          </>
        )}
      </ScrollView>
    </View>
  );
}

// ---------- تطبيق النظام ----------
function SystemApp() {
  const supported: [string, any, string, string][] = [
    ['تويتر (X)', 'logo-twitter', 'يعمل بوضع الماوس', C.good], ['إنستغرام', 'logo-instagram', 'يعمل بوضع الماوس', C.good],
    ['تيك توك', 'logo-tiktok', 'يعمل بوضع الماوس', C.good], ['سناب شات', 'logo-snapchat', 'قد لا يعمل', C.warn],
    ['واتساب', 'logo-whatsapp', 'يعمل بوضع الماوس', C.good], ['ديسكورد', 'logo-discord', 'يعمل بوضع الماوس', C.good],
  ];
  return (
    <View style={{ paddingHorizontal: 64 }}>
      <View style={{ height: 250, borderRadius: 40, overflow: 'hidden' }}>
        <LinearGradient colors={['#1b2a6b', '#6a2f8f', '#d9586a']} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, padding: 44, justifyContent: 'center' }}>
          <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 16 }}>
            <Ionicons name="sparkles" size={56} color="#fff" /><B style={{ fontSize: 56 }}>تطبيق النظام</B>
          </View>
          <T style={{ fontSize: 26, color: '#e6e8f5', textAlign: 'right', marginTop: 8 }}>يشغّل تطبيقات الجوال على التلفزيون بحجم الشاشة، ويتحكم بها بالماوس.</T>
        </LinearGradient>
      </View>
      <View style={{ flexDirection: 'row-reverse', gap: 22, marginTop: 24 }}>
        <View style={{ flex: 1 }}>
          <B style={{ fontSize: 32, textAlign: 'right', marginBottom: 12 }}>تطبيقات التواصل</B>
          {supported.map(([n, ic, s, col]) => (
            <Focusable key={n} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 18, height: 84, paddingHorizontal: 24, backgroundColor: C.surface, marginBottom: 10 }} radius={26}>
              <Ionicons name={ic} size={34} color={C.text} /><B style={{ fontSize: 26, flex: 1, textAlign: 'right' }}>{n}</B>
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}><T style={{ fontSize: 20, color: col }}>{s}</T><View style={{ width: 12, height: 12, borderRadius: 6, backgroundColor: col }} /></View>
            </Focusable>
          ))}
        </View>
        <View style={{ width: 640 }}>
          <B style={{ fontSize: 32, textAlign: 'right', marginBottom: 12 }}>خيارات التشغيل</B>
          <Line t="تدوير الشاشة لأفقي" d="يجبر تطبيقات الجوال على العرض الأفقي" on />
          <Line t="تكبير حسب حجم الشاشة" d="يضبط الكثافة للتطبيق" on />
          <Line t="وضع الماوس" d="مؤشر على الشاشة يتحرك من التطبيق" on />
          <Line t="تثبيت تطبيق من ملف APK" d="اختر الملف من جوالك" right={<Ionicons name="download" size={34} color={C.primary} />} />
        </View>
      </View>
    </View>
  );
}

export default function App() {
  useFonts({ Cairo_400Regular, Cairo_700Bold });
  const [route, setRoute] = useState<Route>((q('route') as Route) || 'home');
  const cat = Number(q('cat') ?? 1);
  const { width, height } = useWindowDimensions();
  const u = Math.min(width / 1920, height / 1080);
  return (
    <View style={{ flex: 1, backgroundColor: C.bg, direction: 'ltr', alignItems: 'center', justifyContent: 'center', overflow: 'hidden' }}>
      <Wallpaper id={q('wp') || 'aurora'} />
      {/* التصميم مرسوم على لوحة 1920×1080 ويُصغَّر/يُكبَّر حسب الشاشة */}
      <View style={{ width: 1920, height: 1080, transform: [{ scale: u }] }}>
        <TopBar route={route} setRoute={setRoute} />
        <View style={{ flex: 1 }}>
          {route === 'home' ? <Home setRoute={setRoute} /> : route === 'apps' ? <Apps /> : route === 'settings' ? <Settings cat={cat} /> : <SystemApp />}
        </View>
      </View>
    </View>
  );
}
