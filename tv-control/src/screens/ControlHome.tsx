import React, { useEffect, useRef, useState } from 'react';
import { Animated, Easing, Modal, Platform, Pressable, ScrollView, StatusBar, StyleProp, TextInput, View, ViewStyle } from 'react-native';
import * as Haptics from 'expo-haptics';
import { BlurView } from 'expo-blur';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import Svg, { Defs, Ellipse, LinearGradient as SvgGrad, Circle, Stop } from 'react-native-svg';
import * as Network from 'expo-network';
import { Text } from '../components/Text';
import { AppLogo } from '../components/AppsRow';
import { useStore } from '../store';
import { useNav } from '../nav';
import { scanNetwork } from '../tv/scan';
import { tv } from '../tv/manager';
import { TvDevice } from '../tv/driver';

// ===== شاشة "التحكم المباشر": تدخل مباشرة بدون تسجيل أو حساب، وتبحث عن الجهاز تلقائياً =====
export const L = {
  top: '#cfe6fb', bottom: '#f4f8fd', card: '#ffffff', ink: '#14213d', sub: '#6b7a90', blue: '#3f86f6', line: '#e6eef8',
  green: ['#58c8ad', '#86d8c8'] as [string, string], cast: ['#5b9cf8', '#84b8fb'] as [string, string],
};
const TOP = Platform.OS === 'android' ? (StatusBar.currentHeight ?? 28) : 50;

const native = Platform.OS !== 'web';
const buzz = (strong = false) => { if (Platform.OS !== 'web' && useStore.getState().haptics) Haptics.impactAsync(strong ? Haptics.ImpactFeedbackStyle.Medium : Haptics.ImpactFeedbackStyle.Light).catch(() => {}); };

// زر بتأثير ضغط حقيقي: ينكمش بنعومة (spring)، يخفت قليلاً، ويهتز الجوال اهتزازة خفيفة
export function Press({ children, onPress, style, scale = 0.93, strong = false, disabled }: { children: React.ReactNode; onPress?: () => void; style?: StyleProp<ViewStyle>; scale?: number; strong?: boolean; disabled?: boolean }) {
  const v = useRef(new Animated.Value(0)).current;
  const to = (x: number) => Animated.spring(v, { toValue: x, useNativeDriver: native, speed: 40, bounciness: x ? 0 : 10 }).start();
  return (
    <Pressable disabled={disabled} onPressIn={() => { to(1); buzz(strong); }} onPressOut={() => to(0)} onPress={onPress}>
      <Animated.View style={[style, { opacity: v.interpolate({ inputRange: [0, 1], outputRange: [1, 0.86] }), transform: [{ scale: v.interpolate({ inputRange: [0, 1], outputRange: [1, scale] }) }] }]}>
        {children}
      </Animated.View>
    </Pressable>
  );
}

// ظهور متدرج للبطاقات عند فتح الشاشة
function Reveal({ i, children, style }: { i: number; children: React.ReactNode; style?: StyleProp<ViewStyle> }) {
  const v = useRef(new Animated.Value(0)).current;
  useEffect(() => { Animated.timing(v, { toValue: 1, duration: 520, delay: 90 * i, easing: Easing.out(Easing.cubic), useNativeDriver: native }).start(); }, []);
  return <Animated.View style={[style, { opacity: v, transform: [{ translateY: v.interpolate({ inputRange: [0, 1], outputRange: [26, 0] }) }] }]}>{children}</Animated.View>;
}

// الشعار: يطفو بهدوء، وعند البحث تنتشر حوله موجات (مثل رادار)
function LiveMark({ scanning, connected }: { scanning: boolean; connected: boolean }) {
  const f = useRef(new Animated.Value(0)).current;
  const r = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    const a = Animated.loop(Animated.sequence([
      Animated.timing(f, { toValue: 1, duration: 2200, easing: Easing.inOut(Easing.sin), useNativeDriver: native }),
      Animated.timing(f, { toValue: 0, duration: 2200, easing: Easing.inOut(Easing.sin), useNativeDriver: native }),
    ]));
    a.start(); return () => a.stop();
  }, []);
  useEffect(() => {
    r.setValue(0);
    if (!scanning) return;
    const a = Animated.loop(Animated.timing(r, { toValue: 1, duration: 1800, easing: Easing.out(Easing.quad), useNativeDriver: native }));
    a.start(); return () => a.stop();
  }, [scanning]);
  const ring = (d: number) => {
    const p = Animated.modulo(Animated.add(r, d), 1);
    return (
      <Animated.View pointerEvents="none" style={{ position: 'absolute', left: 8, top: 8, width: 88, height: 88, borderRadius: 44, borderWidth: 2, borderColor: L.blue,
        opacity: scanning ? p.interpolate({ inputRange: [0, 1], outputRange: [0.55, 0] }) : 0,
        transform: [{ scale: p.interpolate({ inputRange: [0, 1], outputRange: [0.7, 2.1] }) }] }} />
    );
  };
  return (
    <View style={{ width: 104, height: 92 }}>
      {ring(0)}{ring(0.33)}{ring(0.66)}
      <Animated.View style={{ transform: [{ translateY: f.interpolate({ inputRange: [0, 1], outputRange: [0, -6] }) }, { rotate: f.interpolate({ inputRange: [0, 1], outputRange: ['-4deg', '4deg'] }) }] }}>
        <Mark size={104} />
      </Animated.View>
      {connected && <View style={{ position: 'absolute', right: 4, top: 2, width: 20, height: 20, borderRadius: 10, backgroundColor: '#2bbf6a', borderWidth: 3, borderColor: '#fff' }} />}
    </View>
  );
}

// شعار ثلاثي الأبعاد تقريباً: حلقتان متقاطعتان + كرة صغيرة
function Mark({ size = 120 }: { size?: number }) {
  return (
    <Svg width={size} height={size} viewBox="0 0 120 120">
      <Defs>
        <SvgGrad id="a" x1="0" y1="0" x2="1" y2="1"><Stop offset="0" stopColor="#8ad0ff" /><Stop offset="1" stopColor="#2f6fe8" /></SvgGrad>
        <SvgGrad id="b" x1="1" y1="0" x2="0" y2="1"><Stop offset="0" stopColor="#bfe6ff" /><Stop offset="1" stopColor="#4a8cf2" /></SvgGrad>
      </Defs>
      <Ellipse cx="60" cy="62" rx="46" ry="19" stroke="url(#a)" strokeWidth="11" fill="none" transform="rotate(-24 60 62)" />
      <Ellipse cx="60" cy="62" rx="46" ry="19" stroke="url(#b)" strokeWidth="9" fill="none" transform="rotate(32 60 62)" opacity="0.92" />
      <Circle cx="92" cy="26" r="7" fill="#7cc4ff" />
      <Circle cx="89.5" cy="23.5" r="2.4" fill="#fff" opacity="0.8" />
    </Svg>
  );
}

const Soon = ({ msg }: { msg: string }) => (
  <View pointerEvents="none" style={{ position: 'absolute', left: 0, right: 0, bottom: 112, alignItems: 'center' }}>
    <View style={{ backgroundColor: 'rgba(20,33,61,0.92)', paddingHorizontal: 18, paddingVertical: 10, borderRadius: 22 }}>
      <Text style={{ color: '#fff', fontSize: 14, fontWeight: '700' }}>{msg}</Text>
    </View>
  </View>
);

type Item = { id: string; label: string; icon: any; c: [string, string]; go?: string; soon?: boolean };
const GRID: Item[] = [
  { id: 'video', label: 'فيديو', icon: 'videocam', c: ['#4b6bf5', '#7b93fa'], soon: true },
  { id: 'photo', label: 'صورة', icon: 'image', c: ['#3ab4c6', '#7bd3de'], soon: true },
  { id: 'cam', label: 'كاميرا', icon: 'camera', c: ['#f59a3a', '#f7c26a'], soon: true },
  { id: 'shot', label: 'لقطة الشاشة', icon: 'scan', c: ['#ee7a62', '#f5a08c'], soon: true },
  { id: 'apps', label: 'تطبيقات', icon: 'apps', c: ['#3fa9bd', '#7fd0dc'], go: 'cApps' },
  { id: 'gest', label: 'إيماءة', icon: 'finger-print', c: ['#4aa8f0', '#8ccaf8'], go: 'mouse' },
  { id: 'pad', label: 'يد التحكم', icon: 'game-controller', c: ['#4586f2', '#86b0f8'], go: 'gamepad' },
  { id: 'kb', label: 'لوحة المفاتيح', icon: 'keypad', c: ['#7a6cf0', '#a89ff6'], go: 'keyboard' },
  { id: 'pc', label: 'ملفات الكمبيوتر', icon: 'swap-horizontal', c: ['#27b58a', '#6fd6b5'], go: 'pcShare' },
  { id: 'ui', label: 'واجهة التلفزيون', icon: 'color-palette', c: ['#e0709a', '#f0a0bd'], go: 'tvLauncher' },
];


// ===== زجاج شفاف بنمط iOS (ضبابية + طبقة لمعان + حد أبيض رفيع) =====
export function Glass({ children, style, radius = 26, tint = 0.5 }: { children?: React.ReactNode; style?: StyleProp<ViewStyle>; radius?: number; tint?: number }) {
  return (
    <View style={[{ borderRadius: radius, overflow: 'hidden', borderWidth: 1, borderColor: 'rgba(255,255,255,0.85)', shadowColor: '#5f8fd0', shadowOpacity: 0.22, shadowRadius: 22, shadowOffset: { width: 0, height: 10 }, elevation: 4 }, style]}>
      <BlurView intensity={55} tint="light" experimentalBlurMethod="dimezisBlurView" style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
      <LinearGradient colors={[`rgba(255,255,255,${tint + 0.25})`, `rgba(255,255,255,${tint - 0.25})`]} start={{ x: 0.2, y: 0 }} end={{ x: 0.8, y: 1 }} style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
      {children}
    </View>
  );
}

// لمعان "الماء": قبة بيضاء شفافة أعلى الزر + خط لمعان سفلي خفيف
export function Gloss({ r = 20 }: { r?: number }) {
  return (
    <>
      <LinearGradient colors={['rgba(255,255,255,0.65)', 'rgba(255,255,255,0.04)']} style={{ position: 'absolute', left: 3, right: 3, top: 2, height: '52%', borderTopLeftRadius: r, borderTopRightRadius: r, borderBottomLeftRadius: r * 1.6, borderBottomRightRadius: r * 1.6 }} pointerEvents="none" />
      <View pointerEvents="none" style={{ position: 'absolute', left: r * 0.6, right: r * 0.6, bottom: 3, height: 2, borderRadius: 2, backgroundColor: 'rgba(255,255,255,0.45)' }} />
    </>
  );
}

// خلفية ملونة ناعمة كي يظهر الزجاج (كتل لونية هادئة تتحرك ببطء)
function Backdrop() {
  const v = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    const a = Animated.loop(Animated.sequence([
      Animated.timing(v, { toValue: 1, duration: 9000, easing: Easing.inOut(Easing.sin), useNativeDriver: native }),
      Animated.timing(v, { toValue: 0, duration: 9000, easing: Easing.inOut(Easing.sin), useNativeDriver: native }),
    ]));
    a.start(); return () => a.stop();
  }, []);
  const blob = (c: string, size: number, x: number, y: number, dx: number, dy: number) => (
    <Animated.View pointerEvents="none" style={{ position: 'absolute', left: x, top: y, width: size, height: size, borderRadius: size / 2, backgroundColor: c, opacity: 0.55,
      transform: [{ translateX: v.interpolate({ inputRange: [0, 1], outputRange: [0, dx] }) }, { translateY: v.interpolate({ inputRange: [0, 1], outputRange: [0, dy] }) }] }} />
  );
  return (
    <View pointerEvents="none" style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0, overflow: 'hidden' }}>
      <LinearGradient colors={['#bfe0fb', '#e9f2fc', '#f6efff']} style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
      {blob('#7fb8ff', 280, -80, 60, 60, 40)}
      {blob('#8fe3cf', 240, 220, 330, -50, 60)}
      {blob('#c6b2ff', 260, -60, 640, 70, -40)}
      {blob('#ffc9a6', 200, 230, 40, -40, 50)}
    </View>
  );
}

// موقع "قطرة الماء" يُحفظ بين الشاشات: كل شاشة لها شريطها، فتبدأ القطرة من مكان التبويب السابق وتسيل للجديد
const TAB_IDS = ['home', 'remote', 'cApps', 'settings'] as const;
const dropPos = new Animated.Value(0);
let dropIdx = 0;

export function TabBar({ active }: { active: 'home' | 'remote' | 'cApps' | 'settings' }) {
  const nav = useNav();
  const [W, setW] = useState(0);
  const str = useRef(new Animated.Value(0)).current;       // تمدد القطرة أثناء الحركة (مثل سائل)
  const bounce = useRef(new Animated.Value(0)).current;    // قفزة أيقونة التبويب النشط
  const idx = TAB_IDS.indexOf(active);
  const tabs: { id: any; icon: any; label: string }[] = [
    { id: 'home', icon: 'home', label: 'الرئيسية' },
    { id: 'remote', icon: 'radio-button-on', label: 'الريموت' },
    { id: 'cApps', icon: 'apps', label: 'التطبيقات' },
    { id: 'settings', icon: 'settings', label: 'الإعدادات' },
  ];
  useEffect(() => {
    if (idx === dropIdx) { dropPos.setValue(idx); return; }
    dropIdx = idx;
    Animated.parallel([
      Animated.spring(dropPos, { toValue: idx, useNativeDriver: false, speed: 9, bounciness: 14 }),
      Animated.sequence([
        Animated.timing(str, { toValue: 1, duration: 150, easing: Easing.out(Easing.quad), useNativeDriver: false }),
        Animated.spring(str, { toValue: 0, useNativeDriver: false, speed: 7, bounciness: 16 }),
      ]),
      Animated.sequence([
        Animated.delay(120),
        Animated.spring(bounce, { toValue: 1, useNativeDriver: false, speed: 30, bounciness: 18 }),
      ]),
    ]).start(() => bounce.setValue(0));
  }, [idx]);
  const cell = W / 4;
  const DW = 58;
  // الأول (الرئيسية) على اليمين: x = W - (i+1)*cell
  const left = dropPos.interpolate({ inputRange: [0, 1, 2, 3], outputRange: [3, 2, 1, 0].map((k) => k * cell + (cell - DW) / 2) });
  return (
    <Glass radius={34} tint={0.55} style={{ position: 'absolute', left: 14, right: 14, bottom: Platform.OS === 'android' ? 14 : 24, paddingVertical: 8 }}>
      <View onLayout={(e) => setW(e.nativeEvent.layout.width)} style={{ flexDirection: 'row-reverse' }}>
        {W > 0 && (
          <Animated.View pointerEvents="none" style={{
            position: 'absolute', top: 0, height: 42, width: Animated.add(DW, Animated.multiply(str, 34)),
            left: Animated.subtract(left, Animated.multiply(str, 17)),
            transform: [{ scaleY: str.interpolate({ inputRange: [0, 1], outputRange: [1, 0.86] }) }],
            borderRadius: 21, overflow: 'hidden', borderWidth: 1, borderColor: 'rgba(255,255,255,0.95)',
          }}>
            <LinearGradient colors={['rgba(95,160,255,0.38)', 'rgba(63,134,246,0.22)']} style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
            <Gloss r={20} />
          </Animated.View>
        )}
        {tabs.map((t) => {
          const on = t.id === active;
          return (
            <Press key={t.id} scale={0.86} onPress={() => { if (!on) { if (t.id === 'home') nav.pop(); else if (active === 'home') nav.push(t.id); else nav.replace(t.id); } }} style={{ alignItems: 'center', width: cell || 74 }}>
              <View style={{ height: 42, alignItems: 'center', justifyContent: 'center' }}>
                <Animated.View style={on ? { transform: [{ scale: bounce.interpolate({ inputRange: [0, 1], outputRange: [1, 1.18] }) }] } : undefined}>
                  <Ionicons name={t.icon} size={24} color={on ? L.blue : '#9aa7b8'} />
                </Animated.View>
              </View>
              <Text style={{ fontSize: 11.5, fontWeight: '700', color: on ? L.blue : '#9aa7b8' }}>{t.label}</Text>
            </Press>
          );
        })}
      </View>
    </Glass>
  );
}

export default function ControlHome() {
  const nav = useNav();
  const devices = useStore((s) => s.devices);
  const activeId = useStore((s) => s.activeId);
  const conn = useStore((s) => s.conn);
  const addDevice = useStore((s) => s.addDevice);
  const pairingFor = useStore((s) => s.pairingFor);
  const apps = useStore((s) => s.apps);
  const active = devices.find((d) => d.id === activeId);
  const [scanning, setScanning] = useState(false);
  const [ip, setIp] = useState('');
  const [found, setFound] = useState<TvDevice[]>([]);
  const [manual, setManual] = useState(false);
  const [host, setHost] = useState('');
  const [toast, setToast] = useState('');
  const tt = useRef<any>(null);
  const say = (m: string) => { setToast(m); clearTimeout(tt.current); tt.current = setTimeout(() => setToast(''), 2200); };

  const search = () => {
    if (scanning) return;
    setScanning(true); setFound([]);
    scanNetwork((d) => {
      addDevice(d); useStore.getState().updateDevice(d.id, { name: d.name, address: d.address, host: d.host });
      setFound((f) => (f.some((x) => x.id === d.id) ? f : [...f, d]));
    }, () => false).catch(() => say('تأكد أن الجوال متصل بشبكة Wi-Fi')).finally(() => setScanning(false));
  };
  useEffect(() => {
    Network.getIpAddressAsync().then(setIp).catch(() => {});
    if (!(activeId && conn === 'connected')) search();          // يبحث تلقائياً عند الدخول (بدون أي تسجيل)
  }, []);
  useEffect(() => { if (pairingFor) nav.push('pair'); }, [pairingFor]);

  const connect = (d: TvDevice) => tv.connect(d);
  const addManual = () => {
    const h = host.trim();
    if (!/^\d{1,3}(\.\d{1,3}){3}$/.test(h)) { say('اكتب عنوان IP صحيح مثل 192.168.1.20'); return; }
    const d: TvDevice = { id: h, host: h, brand: 'androidtv', name: 'التلفزيون ' + h, address: h };
    addDevice(d); setManual(false); setHost(''); connect(d);
  };

  const connected = conn === 'connected' && !!active;
  const title = connected ? active!.name : conn === 'connecting' ? 'جاري الاتصال…' : scanning ? 'البحث عن الجهاز...' : found.length || devices.length ? 'اختر جهازك' : 'لا يوجد جهاز';
  const list = found.length ? found : devices;

  return (
    <View style={{ flex: 1, direction: 'ltr' }}>
      <Backdrop />
      <ScrollView contentContainerStyle={{ paddingTop: TOP + 6, paddingHorizontal: 16, paddingBottom: 130 }} showsVerticalScrollIndicator={false}>
        {/* بطاقة البحث عن الجهاز */}
        <Reveal i={0}>
          <Glass radius={30} style={{ padding: 18 }}>
            <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <View style={{ marginTop: -10, marginRight: -8 }}><LiveMark scanning={scanning && !connected} connected={connected} /></View>
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6, backgroundColor: 'rgba(63,134,246,0.14)', borderWidth: 1, borderColor: 'rgba(255,255,255,0.9)', borderRadius: 14, paddingHorizontal: 12, height: 38 }}>
                <Ionicons name="wifi" size={18} color={L.blue} />
                <Text style={{ color: L.blue, fontSize: 13, fontWeight: '800' }}>{ip && ip !== '0.0.0.0' ? ip : 'Wi-Fi'}</Text>
              </View>
            </View>
            <Pressable onPress={() => (connected ? nav.push('devices') : search())}>
              <Text style={{ color: L.ink, fontSize: 28, fontWeight: '800', textAlign: 'right', marginTop: -14 }} numberOfLines={1}>{title}</Text>
              {connected && <Text style={{ color: '#22a05a', fontSize: 13, fontWeight: '700', textAlign: 'right' }}>● متصل ويمكنك التحكم</Text>}
              {!connected && !scanning && conn !== 'connecting' && <Text style={{ color: L.sub, fontSize: 12.5, textAlign: 'right' }}>اضغط للبحث من جديد</Text>}
            </Pressable>
            {!connected && list.length > 0 && (
              <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ flexDirection: 'row-reverse', gap: 8, paddingTop: 10 }}>
                {list.map((d) => (
                  <Press key={d.id} onPress={() => connect(d)} scale={0.94} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 6, backgroundColor: 'rgba(63,134,246,0.14)', borderWidth: 1, borderColor: 'rgba(255,255,255,0.9)', paddingHorizontal: 14, height: 38, borderRadius: 19 }}>
                    <Ionicons name="tv" size={16} color={L.blue} />
                    <Text style={{ color: L.blue, fontSize: 13.5, fontWeight: '800' }}>{d.name}</Text>
                  </Press>
                ))}
              </ScrollView>
            )}
            {connected && (
              <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', marginTop: 12 }}>
                {([['power', 'power', '#e5484d'], ['vol_down', 'volume-low', L.blue], ['vol_up', 'volume-high', L.blue], ['mute', 'volume-mute', L.blue], ['back', 'arrow-undo', L.blue], ['home', 'home', L.blue]] as const).map(([k, ic, c]) => (
                  <Press key={k} scale={0.86} strong onPress={() => tv.sendKey(k as any)} style={{ width: 46, height: 46, borderRadius: 16, backgroundColor: k === 'power' ? 'rgba(229,72,77,0.14)' : 'rgba(63,134,246,0.14)', borderWidth: 1, borderColor: 'rgba(255,255,255,0.9)', alignItems: 'center', justifyContent: 'center' }}>
                    <Ionicons name={ic as any} size={22} color={c} />
                  </Press>
                ))}
              </View>
            )}
            <View style={{ height: 1, backgroundColor: L.line, marginTop: 14 }} />
            <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-around', paddingTop: 12 }}>
              {[
                { i: 'scan', t: 'بحث', f: search },
                { i: 'keypad', t: 'عنوان IP', f: () => setManual(true) },
                { i: 'tv', t: 'أجهزتي', f: () => nav.push('devices') },
                { i: 'construct', t: 'أدوات', f: () => nav.push('tvTools') },
              ].map((b) => (
                <Press key={b.t} onPress={b.f} scale={0.88} style={{ alignItems: 'center', width: 70 }}>
                  <Ionicons name={b.i as any} size={25} color={L.blue} />
                  <Text style={{ color: L.sub, fontSize: 11.5, marginTop: 2, fontWeight: '700' }}>{b.t}</Text>
                </Press>
              ))}
            </View>
          </Glass>
        </Reveal>

        {/* البث + ريموت */}
        <Reveal i={1} style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 14 }}>
          <View style={{ flex: 1 }}>
            <Press scale={0.95} strong onPress={() => say('البث: قريباً')}>
              <LinearGradient colors={['rgba(80,150,250,0.92)', 'rgba(130,185,252,0.78)']} start={{ x: 1, y: 0 }} end={{ x: 0, y: 1 }} style={{ height: 100, borderRadius: 26, padding: 16, overflow: 'hidden', borderWidth: 1, borderColor: 'rgba(255,255,255,0.75)' }}><Gloss r={26} />
                <Text style={{ color: '#fff', fontSize: 25, fontWeight: '800', textAlign: 'right' }}>البث</Text>
                <Ionicons name="tv" size={64} color="rgba(255,255,255,0.35)" style={{ position: 'absolute', left: 14, bottom: 6 }} />
                <Ionicons name="phone-portrait" size={40} color="rgba(255,255,255,0.45)" style={{ position: 'absolute', left: 6, bottom: 4 }} />
                <View style={{ position: 'absolute', left: 14, top: 12, backgroundColor: 'rgba(255,255,255,0.28)', borderRadius: 10, paddingHorizontal: 8 }}><Text style={{ color: '#fff', fontSize: 11, fontWeight: '800' }}>قريباً</Text></View>
              </LinearGradient>
            </Press>
          </View>
          <View style={{ flex: 1 }}>
            <Press scale={0.95} strong onPress={() => nav.push('remote')}>
              <LinearGradient colors={['rgba(70,200,170,0.92)', 'rgba(130,216,200,0.78)']} start={{ x: 1, y: 0 }} end={{ x: 0, y: 1 }} style={{ height: 100, borderRadius: 26, padding: 16, overflow: 'hidden', borderWidth: 1, borderColor: 'rgba(255,255,255,0.75)' }}><Gloss r={26} />
                <Text style={{ color: '#fff', fontSize: 25, fontWeight: '800', textAlign: 'right' }}>ريموت</Text>
                <Ionicons name="navigate-circle" size={74} color="rgba(255,255,255,0.4)" style={{ position: 'absolute', left: 10, bottom: 2 }} />
              </LinearGradient>
            </Press>
          </View>
        </Reveal>

        {/* تطبيقات سريعة */}
        <Reveal i={2} style={{ marginTop: 14 }}>
          <Glass radius={26} style={{ paddingVertical: 12 }}>
            <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', paddingHorizontal: 16, marginBottom: 8 }}>
              <Text style={{ color: L.ink, fontSize: 16, fontWeight: '800' }}>تطبيقات سريعة</Text>
              <Pressable onPress={() => nav.push('cApps')}><Text style={{ color: L.blue, fontSize: 13, fontWeight: '800' }}>عرض الكل</Text></Pressable>
            </View>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ flexDirection: 'row-reverse', gap: 12, paddingHorizontal: 14 }}>
              {apps.slice(0, 10).map((a) => (
                <Press key={a.id} scale={0.88} strong onPress={() => (connected ? tv.launchApp(a.id) : say('اتصل بتلفزيون أولاً'))} style={{ alignItems: 'center', width: 62 }}>
                  <AppLogo app={a} size={52} />
                  <Text numberOfLines={1} style={{ color: L.sub, fontSize: 10.5, fontWeight: '700', marginTop: 4 }}>{a.name}</Text>
                </Press>
              ))}
            </ScrollView>
          </Glass>
        </Reveal>

        {/* شبكة الأدوات */}
        <Reveal i={3}>
          <Glass radius={30} style={{ paddingVertical: 6, marginTop: 14, flexDirection: 'row-reverse', flexWrap: 'wrap' }}>
            {GRID.map((g) => (
              <View key={g.id} style={{ width: '33.33%', alignItems: 'center' }}>
                <Press scale={0.9} strong onPress={() => (g.soon ? say(g.label + ': قريباً') : nav.push(g.go as any))} style={{ alignItems: 'center', paddingVertical: 9 }}>
                  <LinearGradient colors={g.c} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ width: 58, height: 58, borderRadius: 20, alignItems: 'center', justifyContent: 'center', opacity: g.soon ? 0.78 : 1, overflow: 'hidden', borderWidth: 1, borderColor: 'rgba(255,255,255,0.75)' }}><Gloss r={20} />
                    <Ionicons name={g.icon} size={28} color="#fff" />
                  </LinearGradient>
                  <Text numberOfLines={1} style={{ color: L.ink, fontSize: 13.5, fontWeight: '700', marginTop: 6, maxWidth: 100 }}>{g.label}</Text>
                  {g.soon && <Text style={{ color: L.sub, fontSize: 10.5, fontWeight: '700' }}>قريباً</Text>}
                </Press>
              </View>
            ))}
          </Glass>
        </Reveal>
      </ScrollView>

      {toast ? <Soon msg={toast} /> : null}
      <TabBar active="home" />

      <Modal visible={manual} transparent animationType="fade" onRequestClose={() => setManual(false)}>
        <Pressable onPress={() => setManual(false)} style={{ flex: 1, backgroundColor: 'rgba(10,20,40,0.45)', justifyContent: 'center', padding: 24 }}>
          <Pressable style={{ backgroundColor: '#fff', borderRadius: 24, padding: 20 }}>
            <Text style={{ color: L.ink, fontSize: 20, fontWeight: '800', textAlign: 'right' }}>اتصال بعنوان IP</Text>
            <Text style={{ color: L.sub, fontSize: 13, textAlign: 'right', marginTop: 4 }}>اكتب عنوان التلفزيون (الإعدادات ← الشبكة)</Text>
            <TextInput value={host} onChangeText={setHost} placeholder="192.168.1.20" placeholderTextColor="#aab6c6" keyboardType="numbers-and-punctuation" autoFocus
              style={{ marginTop: 14, height: 50, borderRadius: 14, backgroundColor: '#f1f6fc', paddingHorizontal: 16, fontSize: 18, color: L.ink, textAlign: 'center' }} />
            <Pressable onPress={addManual} style={{ marginTop: 14, height: 48, borderRadius: 14, backgroundColor: L.blue, alignItems: 'center', justifyContent: 'center' }}>
              <Text style={{ color: '#fff', fontSize: 17, fontWeight: '800' }}>اتصال</Text>
            </Pressable>
          </Pressable>
        </Pressable>
      </Modal>
    </View>
  );
}

// ===== شاشة التطبيقات: شبكة تطبيقات التلفزيون، الضغط يشغّل التطبيق على التلفزيون =====
export function ControlApps() {
  const nav = useNav();
  const apps = useStore((s) => s.apps);
  const conn = useStore((s) => s.conn);
  const [toast, setToast] = useState('');
  return (
    <View style={{ flex: 1, direction: 'ltr' }}>
      <Backdrop />
      <View style={{ paddingTop: TOP + 14, paddingHorizontal: 20, paddingBottom: 8, flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between' }}>
        <Text style={{ color: L.ink, fontSize: 28, fontWeight: '800' }}>تطبيقات التلفزيون</Text>
        <Pressable onPress={() => nav.push('addApp')} style={{ width: 42, height: 42, borderRadius: 14, backgroundColor: '#fff', alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="add" size={26} color={L.blue} />
        </Pressable>
      </View>
      {conn !== 'connected' && <Text style={{ color: '#c0562a', textAlign: 'right', paddingHorizontal: 22, fontSize: 13, fontWeight: '700' }}>غير متصل بتلفزيون. ارجع للرئيسية واختر جهازك.</Text>}
      <ScrollView contentContainerStyle={{ paddingHorizontal: 12, paddingTop: 10, paddingBottom: 130, flexDirection: 'row-reverse', flexWrap: 'wrap' }}>
        {apps.map((a) => (
          <View key={a.id} style={{ width: '25%', alignItems: 'center' }}><Press scale={0.88} strong onPress={() => { if (conn === 'connected') tv.launchApp(a.id); else { setToast('اتصل بتلفزيون أولاً'); setTimeout(() => setToast(''), 1800); } }} style={{ alignItems: 'center', paddingVertical: 12 }}>
            <AppLogo app={a} size={62} />
            <Text numberOfLines={1} style={{ color: L.ink, fontSize: 12.5, fontWeight: '700', marginTop: 6, maxWidth: 80, textAlign: 'center' }}>{a.name}</Text>
          </Press></View>
        ))}
      </ScrollView>
      {toast ? <Soon msg={toast} /> : null}
      <TabBar active="cApps" />
    </View>
  );
}
