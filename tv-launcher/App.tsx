import Splash from './src/Splash';
import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BackHandler, Image, Platform, Pressable, ScrollView, Text as RNText, TextInput, TextProps, View, useWindowDimensions } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { useFonts, Cairo_400Regular, Cairo_700Bold } from '@expo-google-fonts/cairo';
import Wallpaper from './src/Wallpaper';
import { C, WALLPAPERS } from './src/theme';
import { CATALOG, Cat, Item, Ns } from './src/catalog';
import { App as AppT, Mode } from './src/native';
import { canWrite, getApps, getCurrentMode, getDensity, getHdr, getIcon, getInfo, getModes, getSetting, launch, previewGlyph, putSetting, setMode } from './src/data';
import { Sys } from './src/native';

// ===== TV Raymond System — واجهة تلفزيون بنمط Android TV (Material You) =====
// كل شي هنا حقيقي: التطبيقات وأيقوناتها الرسمية من الجهاز، والإعدادات تُكتب مباشرة في نظام أندرويد.

const T = ({ style, ...p }: TextProps) => <RNText {...p} style={[{ fontFamily: 'Cairo_400Regular', color: C.text }, style]} />;
const B = ({ style, ...p }: TextProps) => <RNText {...p} style={[{ fontFamily: 'Cairo_700Bold', color: C.text }, style]} />;
type Route = 'home' | 'apps' | 'settings' | 'system';
const q = (k: string) => { try { return Platform.OS === 'web' ? new URLSearchParams((globalThis as any).location?.search ?? '').get(k) : null; } catch { return null; } };

// بطاقة قابلة للتركيز (D-pad): تكبر وتتوهج عند التركيز وتنضغط عند الضغط
function Focusable({ children, style, onPress, onLongPress, focused, radius = 28 }: any) {
  const [f, setF] = useState(false);
  const [p, setP] = useState(false);
  const on = f || focused;
  return (
    <Pressable
      focusable onFocus={() => setF(true)} onBlur={() => setF(false)} onPress={onPress} onLongPress={onLongPress}
      onPressIn={() => setP(true)} onPressOut={() => setP(false)}
      style={[style, { borderRadius: radius, borderWidth: on ? 4 : 0, borderColor: C.primary, transform: [{ scale: p ? 0.96 : on ? 1.05 : 1 }], ...(on ? ({ boxShadow: '0 0 50px rgba(214,227,255,0.35)' } as any) : {}) }]}
    >
      {children}
    </Pressable>
  );
}

// ---------- التطبيقات (حقيقية) ----------
const GRADS: [string, string][] = [['#e53935', '#b71c1c'], ['#1d9bf0', '#0b5a9a'], ['#2fbf71', '#16703f'], ['#b66dff', '#5a2a9f'], ['#f5a623', '#a86a0a'], ['#2f8af5', '#164a8f'], ['#ff7a45', '#b33a12'], ['#4a5068', '#262a3a']];
function AppIcon({ a, size }: { a: AppT; size: number }) {
  const [uri, setUri] = useState<string | null>(null);
  useEffect(() => { let on = true; getIcon(a.pkg).then((r) => on && setUri(r)); return () => { on = false; }; }, [a.pkg]);
  const g = GRADS[(a.label.charCodeAt(0) || 0) % GRADS.length];
  if (uri) return <Image source={{ uri: 'data:image/png;base64,' + uri }} style={{ width: size, height: size * 0.92, borderRadius: size * 0.22 }} resizeMode="contain" />;
  return (
    <LinearGradient colors={g} start={{ x: 0.1, y: 0 }} end={{ x: 0.9, y: 1 }} style={{ width: size, height: size * 0.92, borderRadius: size * 0.24, alignItems: 'center', justifyContent: 'center' }}>
      {a.pkg.startsWith('preview.') ? <Ionicons name={previewGlyph(a.pkg) as any} size={size * 0.46} color="#fff" /> : <B style={{ fontSize: size * 0.4, color: '#fff' }}>{a.label.slice(0, 1).toUpperCase()}</B>}
    </LinearGradient>
  );
}
function AppTile({ a, size = 190, focused, onPress, onLongPress }: any) {
  return (
    <Focusable focused={focused} onPress={onPress} onLongPress={onLongPress} style={{ width: size, alignItems: 'center' }} radius={size * 0.24}>
      <AppIcon a={a} size={size} />
      <B numberOfLines={1} style={{ fontSize: 22, marginTop: 10, maxWidth: size }}>{a.label}</B>
    </Focusable>
  );
}
function useApps() {
  const [apps, setApps] = useState<AppT[]>([]);
  const [loading, setLoading] = useState(true);
  const load = useCallback(() => { setLoading(true); getApps().then(setApps).catch(() => setApps([])).finally(() => setLoading(false)); }, []);
  useEffect(load, []);
  return { apps, loading, reload: load };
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
  const info = getInfo();
  return (
    <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 18, paddingHorizontal: 64, paddingTop: 34, height: 118 }}>
      <View style={{ flexDirection: 'row-reverse', gap: 8 }}>
        {tabs.map(([r, n]) => (
          <Pressable key={r} focusable onPress={() => setRoute(r)} style={{ paddingHorizontal: 28, height: 52, borderRadius: 26, justifyContent: 'center', backgroundColor: route === r ? C.primary : 'transparent' }}>
            <B style={{ fontSize: 24, color: route === r ? C.onPrimary : C.sub }}>{n}</B>
          </Pressable>
        ))}
      </View>
      <View style={{ marginRight: 'auto', flexDirection: 'row', alignItems: 'center', gap: 20 }}>
        <Clock />
        <Ionicons name="wifi" size={30} color={C.text} />
        {info.ssid ? <T style={{ fontSize: 20, color: C.sub }}>{info.ssid}</T> : null}
      </View>
    </View>
  );
}

// ---------- الإعدادات: محرك ----------
const NO_PERM = 'تحتاج صلاحية تعديل الإعدادات. من تطبيق الريموت: ربط التلفزيون ← «تفعيل صلاحيات الواجهة».';
function useSetting(ns: Ns, key: string) {
  const [v, setV] = useState<string | null>(() => getSetting(ns, key));
  const [msg, setMsg] = useState('');
  const set = (val: string) => {
    const r = putSetting(ns, key, val);
    if (r === 'ok') { setV(getSetting(ns, key) ?? val); setMsg(''); }
    else setMsg(r === 'NO_PERMISSION' ? NO_PERM : 'تعذر التطبيق على هذا الجهاز');
  };
  return { v, set, msg };
}
const Card = ({ children, style }: any) => <View style={[{ padding: 26, borderRadius: 28, backgroundColor: C.surface, marginBottom: 14 }, style]}>{children}</View>;
const Note = ({ t, c = C.warn }: { t: string; c?: string }) => (t ? <T style={{ fontSize: 20, color: c, textAlign: 'right', marginTop: 8 }}>{t}</T> : null);
function Switch2({ on }: { on: boolean }) {
  return (
    <View style={{ width: 96, height: 54, borderRadius: 27, backgroundColor: on ? C.primary : '#3a3f55', justifyContent: 'center' }}>
      <View style={{ position: 'absolute', top: 7, [on ? 'left' : 'right']: 7, width: 40, height: 40, borderRadius: 20, backgroundColor: on ? C.onPrimary : '#8a90a8' } as any} />
    </View>
  );
}
const Chip = ({ t, on, onPress }: { t: string; on?: boolean; onPress?: () => void }) => (
  <Focusable onPress={onPress} style={{ paddingHorizontal: 28, height: 60, justifyContent: 'center', backgroundColor: on ? C.primary : C.surface2 }} radius={30}><B style={{ fontSize: 25, color: on ? C.onPrimary : C.text }}>{t}</B></Focusable>
);
const Title = ({ t, d }: { t: string; d?: string }) => (
  <View style={{ flex: 1 }}>
    <B style={{ fontSize: 29, textAlign: 'right' }}>{t}</B>
    {d ? <T style={{ fontSize: 21, color: C.sub, textAlign: 'right', marginTop: 3 }}>{d}</T> : null}
  </View>
);

const fmtB = (n: number) => (n >= 1e9 ? (n / 1e9).toFixed(1) + ' GB' : (n / 1e6).toFixed(0) + ' MB');
const HDR: Record<number, string> = { 1: 'Dolby Vision', 2: 'HDR10', 3: 'HLG', 4: 'HDR10+' };

function InfoRow({ item }: { item: Extract<Item, { kind: 'info' }> }) {
  const i = getInfo();
  const m = getCurrentMode();
  const val: Record<string, string> = {
    ssid: i.ssid || 'غير متصل', ip: i.ip || '—', link: i.linkMbps ? i.linkMbps + ' Mbps' : '—', rssi: i.rssi ? i.rssi + ' dBm' : '—',
    curmode: m ? `${m.w}×${m.h} · ${Math.round(m.fps)} Hz` : '—', density: getDensity() + ' dpi', hdr: getHdr().map((x) => HDR[x] ?? 'HDR').join(' · ') || 'غير مدعوم',
    storage: i.storageTotal ? `${fmtB(i.storageFree)} متاحة من ${fmtB(i.storageTotal)}` : '—', ram: i.ramTotal ? `${fmtB(i.ramFree)} متاحة من ${fmtB(i.ramTotal)}` : '—',
    model: i.model ?? '—', brand: i.brand ?? '—', android: `${i.android ?? '—'} (SDK ${i.sdk ?? '—'})`, patch: i.patch || '—', build: i.build ?? '—',
    perm: canWrite() ? 'ممنوحة ✓' : 'غير ممنوحة',
  };
  return (
    <Card><View style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between' }}>
      <Title t={item.title} d={item.desc} /><B style={{ fontSize: 26, color: C.accent }}>{val[item.field] ?? '—'}</B>
    </View></Card>
  );
}
function ToggleRow({ item }: { item: Extract<Item, { kind: 'toggle' }> }) {
  const { v, set, msg } = useSetting(item.ns, item.key);
  const on = v === (item.on ?? '1');
  return (
    <View>
      <Focusable onPress={() => set(on ? item.off ?? '0' : item.on ?? '1')} style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', padding: 26, backgroundColor: C.surface, marginBottom: 14 }} radius={28}>
        <Title t={item.title} d={item.desc} /><Switch2 on={on} />
      </Focusable>
      {msg ? <Note t={msg} /> : null}
    </View>
  );
}
function ChoiceRow({ item }: { item: Extract<Item, { kind: 'choice' }> }) {
  const { v, set, msg } = useSetting(item.ns, item.key);
  const same = (a: string | null, b: string) => a !== null && (a === b || (!isNaN(parseFloat(a)) && parseFloat(a) === parseFloat(b)));
  return (
    <Card>
      <Title t={item.title} d={item.desc} />
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 12, marginTop: 14 }}>
        {item.choices.map((c) => <Chip key={c.value} t={c.label} on={same(v, c.value)} onPress={() => set(c.value)} />)}
      </View>
      <Note t={msg} />
    </Card>
  );
}
function PresetRow({ item }: { item: Extract<Item, { kind: 'preset' }> }) {
  const [, force] = useState(0);
  const [msg, setMsg] = useState('');
  const isOn = (o: typeof item.options[number]) => o.puts.every(([ns, k, v]) => getSetting(ns, k) === v);
  const apply = (o: typeof item.options[number]) => {
    for (const [ns, k, v] of o.puts) { const r = putSetting(ns, k, v); if (r !== 'ok') { setMsg(r === 'NO_PERMISSION' ? NO_PERM : 'تعذر التطبيق'); return; } }
    setMsg(''); force((x) => x + 1);
  };
  return (
    <Card>
      <Title t={item.title} d={item.desc} />
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 12, marginTop: 14 }}>
        {item.options.map((o) => <Chip key={o.label} t={o.label} on={isOn(o)} onPress={() => apply(o)} />)}
      </View>
      <Note t={msg} />
    </Card>
  );
}
function ModesRow() {
  const modes = getModes();
  const [cur, setCur] = useState<Mode | null>(getCurrentMode());
  const [msg, setMsg] = useState('');
  const pick = (m: Mode) => { setMode(m.id); setCur(m); setMsg('طُبّق الوضع على شاشة التلفزيون أثناء عمل الواجهة. بعض التلفزيونات تتجاهل الطلب.'); };
  const uniq = modes.filter((m, i) => modes.findIndex((x) => x.w === m.w && x.h === m.h && Math.round(x.fps) === Math.round(m.fps)) === i);
  return (
    <Card>
      <Title t="الدقة ومعدل التحديث (هيرتز)" d="الأوضاع التي تدعمها شاشتك فعلاً (من النظام)" />
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 12, marginTop: 14 }}>
        {uniq.map((m) => <Chip key={m.id} t={`${m.h >= 2160 ? '4K' : m.h + 'p'} · ${Math.round(m.fps)} Hz`} on={cur?.id === m.id} onPress={() => pick(m)} />)}
        {uniq.length === 0 ? <T style={{ fontSize: 22, color: C.sub }}>لا توجد أوضاع متاحة</T> : null}
      </View>
      <Note t={msg} c={C.sub} />
    </Card>
  );
}
function AppsSummary() {
  const { apps } = useApps();
  return <Card><View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between' }}><Title t="التطبيقات المثبتة" d={`${apps.filter((a) => a.tv).length} للتلفزيون · ${apps.filter((a) => !a.tv).length} للجوال`} /><B style={{ fontSize: 34, color: C.accent }}>{apps.length}</B></View></Card>;
}
function Wallpapers({ wp, setWp }: { wp: string; setWp: (id: string) => void }) {
  return (
    <View style={{ flexDirection: 'row-reverse', gap: 22, marginBottom: 14 }}>
      {WALLPAPERS.map((w) => (
        <Focusable key={w.id} focused={wp === w.id} onPress={() => setWp(w.id)} style={{ width: 300, height: 180, overflow: 'hidden' }} radius={30}>
          <LinearGradient colors={[...w.colors] as any} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, borderRadius: 26, justifyContent: 'flex-end', padding: 18 }}>
            <B style={{ fontSize: 26 }}>{w.name}</B>
          </LinearGradient>
        </Focusable>
      ))}
    </View>
  );
}
// إعدادات مخصصة: أي مفتاح نظام (Global/Secure/System) تقرؤه وتكتبه مباشرة
type Custom = { ns: Ns; key: string };
function CustomSettings() {
  const [list, setList] = useState<Custom[]>([]);
  const [ns, setNs] = useState<Ns>('global');
  const [key, setKey] = useState('');
  const [val, setVal] = useState('');
  const [msg, setMsg] = useState('');
  useEffect(() => { AsyncStorage.getItem('custom_settings').then((s) => s && setList(JSON.parse(s))).catch(() => {}); }, []);
  const save = (l: Custom[]) => { setList(l); AsyncStorage.setItem('custom_settings', JSON.stringify(l)).catch(() => {}); };
  const add = () => { if (!key.trim()) return; const k = key.trim(); const r = val !== '' ? putSetting(ns, k, val) : 'ok'; setMsg(r === 'ok' ? '' : r === 'NO_PERMISSION' ? NO_PERM : 'تعذر الكتابة'); if (!list.some((x) => x.ns === ns && x.key === k)) save([...list, { ns, key: k }]); setKey(''); setVal(''); };
  const input = { color: '#fff', fontSize: 24, backgroundColor: 'rgba(255,255,255,0.1)', borderRadius: 18, paddingHorizontal: 20, height: 60, minWidth: 320, textAlign: 'right' } as any;
  return (
    <Card>
      <Title t="إعدادات مخصصة" d="أضف أي مفتاح نظام وعدّل قيمته مباشرة (للمتقدمين)" />
      <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 14 }}>
        {(['global', 'secure', 'system'] as Ns[]).map((n) => <Chip key={n} t={n} on={ns === n} onPress={() => setNs(n)} />)}
      </View>
      <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 14, flexWrap: 'wrap' }}>
        <TextInput value={key} onChangeText={setKey} placeholder="اسم المفتاح" placeholderTextColor={C.sub} autoCapitalize="none" style={input} />
        <TextInput value={val} onChangeText={setVal} placeholder="القيمة (اختياري)" placeholderTextColor={C.sub} autoCapitalize="none" style={input} />
        <Chip t="إضافة / تطبيق" on onPress={add} />
      </View>
      <Note t={msg} />
      {list.map((c) => <CustomRow key={c.ns + c.key} c={c} onRemove={() => save(list.filter((x) => x !== c))} />)}
    </Card>
  );
}
function CustomRow({ c, onRemove }: { c: Custom; onRemove: () => void }) {
  const { v, set, msg } = useSetting(c.ns, c.key);
  const [edit, setEdit] = useState<string | null>(null);
  return (
    <View style={{ marginTop: 14, padding: 18, borderRadius: 20, backgroundColor: 'rgba(255,255,255,0.06)' }}>
      <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'center' }}>
        <B style={{ fontSize: 24 }}>{c.ns}.{c.key}</B>
        <Focusable onPress={onRemove} style={{ padding: 8 }} radius={20}><Ionicons name="trash" size={26} color={C.bad} /></Focusable>
      </View>
      <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 10, alignItems: 'center' }}>
        <TextInput value={edit ?? v ?? ''} onChangeText={setEdit} placeholder="غير مضبوط" placeholderTextColor={C.sub} autoCapitalize="none" style={{ color: '#fff', fontSize: 24, backgroundColor: 'rgba(255,255,255,0.1)', borderRadius: 16, paddingHorizontal: 18, height: 54, minWidth: 360, textAlign: 'right' } as any} />
        <Chip t="تطبيق" onPress={() => { if (edit !== null) set(edit); setEdit(null); }} />
      </View>
      <Note t={msg} />
    </View>
  );
}

function ItemView({ item, wp, setWp }: { item: Item; wp: string; setWp: (id: string) => void }) {
  switch (item.kind) {
    case 'toggle': return <ToggleRow item={item} />;
    case 'choice': return <ChoiceRow item={item} />;
    case 'preset': return <PresetRow item={item} />;
    case 'info': return <InfoRow item={item} />;
    case 'modes': return <ModesRow />;
    case 'apps-summary': return <AppsSummary />;
    case 'wallpapers': return <Wallpapers wp={wp} setWp={setWp} />;
    case 'custom': return <CustomSettings />;
  }
}

function Settings({ cat, setCat, wp, setWp }: { cat: number; setCat: (n: number) => void; wp: string; setWp: (id: string) => void }) {
  const c: Cat = CATALOG[cat] ?? CATALOG[0];
  return (
    <View style={{ flexDirection: 'row-reverse', paddingHorizontal: 64, gap: 40, flex: 1 }}>
      <ScrollView style={{ width: 520, flexGrow: 0, flexShrink: 0 }} contentContainerStyle={{ paddingBottom: 40 }}>
        {CATALOG.map((x, i) => (
          <Focusable key={x.id} onPress={() => setCat(i)} focused={false} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 18, height: 74, paddingHorizontal: 26, backgroundColor: i === cat ? C.primary : 'transparent' }} radius={37}>
            <Ionicons name={x.icon as any} size={30} color={i === cat ? C.onPrimary : C.sub} />
            <B style={{ fontSize: 26, color: i === cat ? C.onPrimary : C.text }}>{x.title}</B>
          </Focusable>
        ))}
      </ScrollView>
      <ScrollView style={{ flex: 1, minWidth: 0 }} contentContainerStyle={{ paddingBottom: 60 }}>
        <B style={{ fontSize: 44, textAlign: 'right', marginBottom: 18 }}>{c.title}</B>
        {!canWrite() && c.id !== 'about' && c.id !== 'storage' ? <Card style={{ backgroundColor: 'rgba(255,179,92,0.15)' }}><T style={{ fontSize: 22, color: C.warn, textAlign: 'right' }}>{NO_PERM}</T></Card> : null}
        {c.items.map((it) => <ItemView key={c.id + it.id} item={it} wp={wp} setWp={setWp} />)}
      </ScrollView>
    </View>
  );
}

// ---------- الرئيسية ----------
function Home({ setRoute, setCat, goSettings }: { setRoute: (r: Route) => void; setCat: (n: number) => void; goSettings: (id: string) => void }) {
  const { apps } = useApps();
  const tvApps = apps.filter((a) => a.tv);
  const row = (tvApps.length ? tvApps : apps).slice(0, 8);
  const dns = useSetting('global', 'private_dns_mode');
  const dev = useSetting('global', 'development_settings_enabled');
  const quick: [string, any, boolean, () => void][] = [
    ['حجب الإعلانات (DNS)', 'shield-checkmark', dns.v === 'hostname', () => { putSetting('global', 'private_dns_mode', dns.v === 'hostname' ? 'opportunistic' : 'hostname'); if (dns.v !== 'hostname') putSetting('global', 'private_dns_specifier', 'dns.adguard-dns.com'); dns.set(dns.v === 'hostname' ? 'opportunistic' : 'hostname'); }],
    ['الدقة والهيرتز', 'tv', false, () => goSettings('display')],
    ['خيارات المطور', 'terminal', dev.v === '1', () => dev.set(dev.v === '1' ? '0' : '1')],
    ['الشبكة', 'wifi', false, () => goSettings('net')],
    ['الخلفيات والمظهر', 'color-palette', false, () => goSettings('look')],
  ];
  return (
    <View style={{ paddingHorizontal: 64 }}>
      <Focusable focused onPress={() => setRoute('system')} style={{ height: 300, marginTop: 8, overflow: 'hidden' }} radius={40}>
        <LinearGradient colors={['#1b2a6b', '#6a2f8f', '#d9586a']} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, borderRadius: 36, padding: 52, justifyContent: 'center' }}>
          <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 14 }}>
            <View style={{ width: 70, height: 70, borderRadius: 24, backgroundColor: 'rgba(255,255,255,0.2)', alignItems: 'center', justifyContent: 'center' }}><Ionicons name="sparkles" size={40} color="#fff" /></View>
            <B style={{ fontSize: 60 }}>تطبيق النظام</B>
          </View>
          <T style={{ fontSize: 28, color: '#e6e8f5', marginTop: 12, textAlign: 'right' }}>تشغيل تطبيقات الجوال على التلفزيون وضبط إعدادات العرض لها.</T>
        </LinearGradient>
      </Focusable>
      <B style={{ fontSize: 34, marginTop: 30, marginBottom: 14, textAlign: 'right' }}>إعدادات سريعة</B>
      <View style={{ flexDirection: 'row-reverse', gap: 22 }}>
        {quick.map(([n, ic, on, fn]) => (
          <Focusable key={n} onPress={fn} style={{ width: 300, height: 124, backgroundColor: on ? C.primary : C.surface, padding: 22, justifyContent: 'space-between' }} radius={30}>
            <Ionicons name={ic} size={34} color={on ? C.onPrimary : C.text} />
            <B style={{ fontSize: 25, color: on ? C.onPrimary : C.text, textAlign: 'right' }}>{n}</B>
          </Focusable>
        ))}
      </View>
      <B style={{ fontSize: 34, marginTop: 30, marginBottom: 14, textAlign: 'right' }}>تطبيقاتي</B>
      <View style={{ flexDirection: 'row-reverse', gap: 26 }}>
        {row.map((a) => <AppTile key={a.pkg} a={a} size={166} onPress={() => launch(a.pkg)} />)}
      </View>
    </View>
  );
}

// ---------- التطبيقات ----------
function Apps() {
  const { apps, loading, reload } = useApps();
  const [filter, setFilter] = useState<'all' | 'tv' | 'phone'>('all');
  const [sel, setSel] = useState<AppT | null>(null);
  const list = apps.filter((a) => (filter === 'all' ? true : filter === 'tv' ? a.tv : !a.tv));
  const F: ['all' | 'tv' | 'phone', string][] = [['all', 'الكل'], ['tv', 'تطبيقات التلفزيون'], ['phone', 'تطبيقات الجوال']];
  return (
    <View style={{ paddingHorizontal: 64, flex: 1 }}>
      <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
        <B style={{ fontSize: 40 }}>كل التطبيقات {loading ? '…' : `(${list.length})`}</B>
        <View style={{ flexDirection: 'row-reverse', gap: 12 }}>{F.map(([k, n]) => <Chip key={k} t={n} on={filter === k} onPress={() => setFilter(k)} />)}</View>
      </View>
      <ScrollView contentContainerStyle={{ paddingBottom: 60 }}>
        <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 34, paddingTop: 10 }}>
          {list.map((a, i) => (
            <View key={a.pkg}>
              <AppTile a={a} size={190} focused={i === 0 && false} onPress={() => launch(a.pkg)} onLongPress={() => setSel(a)} />
              {!a.tv && <View style={{ position: 'absolute', top: -8, left: 6, backgroundColor: C.warn, borderRadius: 14, paddingHorizontal: 12, height: 28, justifyContent: 'center' }}><B style={{ fontSize: 14, color: '#2a1700' }}>تطبيق جوال</B></View>}
            </View>
          ))}
        </View>
      </ScrollView>
      {sel && (
        <View style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0, backgroundColor: 'rgba(5,6,10,0.8)', alignItems: 'center', justifyContent: 'center' }}>
          <View style={{ width: 760, padding: 36, borderRadius: 40, backgroundColor: '#161a2a' }}>
            <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 22, marginBottom: 24 }}><AppIcon a={sel} size={110} /><View><B style={{ fontSize: 40, textAlign: 'right' }}>{sel.label}</B><T style={{ fontSize: 20, color: C.sub, textAlign: 'right' }}>{sel.pkg}</T></View></View>
            <View style={{ gap: 12 }}>
              <Chip t="فتح" on onPress={() => { launch(sel.pkg); setSel(null); }} />
              <Chip t="معلومات التطبيق" onPress={() => { Sys?.appDetails(sel.pkg); setSel(null); }} />
              {!sel.system && <Chip t="إلغاء التثبيت" onPress={() => { Sys?.uninstall(sel.pkg); setSel(null); setTimeout(reload, 4000); }} />}
              <Chip t="إغلاق" onPress={() => setSel(null)} />
            </View>
          </View>
        </View>
      )}
    </View>
  );
}

// ---------- تطبيق النظام (حقيقي) ----------
function SystemApp() {
  const { apps } = useApps();
  const phone = apps.filter((a) => !a.tv);
  const res = useSetting('global', 'force_resizable_activities');
  const auto = useSetting('system', 'accelerometer_rotation');
  const rot = useSetting('system', 'user_rotation');
  const msg = res.msg || auto.msg || rot.msg;
  return (
    <View style={{ paddingHorizontal: 64, flex: 1 }}>
      <View style={{ height: 220, borderRadius: 40, overflow: 'hidden' }}>
        <LinearGradient colors={['#1b2a6b', '#6a2f8f', '#d9586a']} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, padding: 40, justifyContent: 'center' }}>
          <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 16 }}><Ionicons name="sparkles" size={52} color="#fff" /><B style={{ fontSize: 52 }}>تطبيق النظام</B></View>
          <T style={{ fontSize: 25, color: '#e6e8f5', textAlign: 'right', marginTop: 6 }}>هذه تطبيقات الجوال المثبتة على تلفزيونك. فعّل الخيارات لتشتغل بحجم الشاشة، وشغّلها من هنا.</T>
        </LinearGradient>
      </View>
      <View style={{ flexDirection: 'row-reverse', gap: 24, marginTop: 22, flex: 1 }}>
        <ScrollView style={{ flex: 1 }} contentContainerStyle={{ paddingBottom: 40 }}>
          <B style={{ fontSize: 30, textAlign: 'right', marginBottom: 12 }}>تطبيقات الجوال ({phone.length})</B>
          {phone.length === 0 ? <Card><T style={{ fontSize: 22, color: C.sub, textAlign: 'right' }}>ما في تطبيقات جوال مثبتة. ثبّت تطبيقاً (ملف APK) ثم يظهر هنا.</T></Card> : null}
          <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 26 }}>{phone.map((a) => <AppTile key={a.pkg} a={a} size={150} onPress={() => launch(a.pkg)} />)}</View>
        </ScrollView>
        <ScrollView style={{ width: 640 }} contentContainerStyle={{ paddingBottom: 40 }}>
          <B style={{ fontSize: 30, textAlign: 'right', marginBottom: 12 }}>خيارات التشغيل</B>
          {([['فرض تغيير حجم النوافذ', 'تطبيقات الجوال تتمدد لحجم الشاشة', res, '1', '0'], ['إيقاف التدوير التلقائي', 'تثبيت اتجاه الشاشة', auto, '0', '1']] as const).map(([t, d, s, on, off]) => (
            <Focusable key={t} onPress={() => s.set(s.v === on ? off : on)} style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', padding: 24, backgroundColor: C.surface, marginBottom: 12 }} radius={26}>
              <Title t={t} d={d} /><Switch2 on={s.v === on} />
            </Focusable>
          ))}
          <Card><Title t="اتجاه الشاشة" /><View style={{ flexDirection: 'row-reverse', gap: 10, marginTop: 12, flexWrap: 'wrap' }}>{[['أفقي', '1'], ['عمودي', '0'], ['أفقي معكوس', '3']].map(([l, v]) => <Chip key={v} t={l} on={rot.v === v} onPress={() => rot.set(v)} />)}</View></Card>
          <Note t={msg} />
        </ScrollView>
      </View>
    </View>
  );
}

export default function App() {
  useFonts({ Cairo_400Regular, Cairo_700Bold });
  const [route, setRoute] = useState<Route>((q('route') as Route) || 'home');
  const [cat, setCat] = useState(Number(q('cat') ?? 0));
  const [wp, setWpState] = useState(q('wp') || 'aurora');
  const [booting, setBooting] = useState(!q('route'));
  const { width, height } = useWindowDimensions();
  const u = Math.min(width / 1920, height / 1080);
  useEffect(() => { AsyncStorage.getItem('wallpaper').then((s) => s && !q('wp') && setWpState(s)).catch(() => {}); }, []);
  const setWp = (id: string) => { setWpState(id); AsyncStorage.setItem('wallpaper', id).catch(() => {}); };
  useEffect(() => {
    const h = BackHandler.addEventListener('hardwareBackPress', () => { if (route !== 'home') { setRoute('home'); return true; } return true; });
    return () => h.remove();
  }, [route]);
  const goSettings = (id: string) => { const i = CATALOG.findIndex((c) => c.id === id); setCat(i < 0 ? 0 : i); setRoute('settings'); };
  return (
    <View style={{ flex: 1, backgroundColor: C.bg, direction: 'ltr', alignItems: 'center', justifyContent: 'center', overflow: 'hidden' }}>
      <Wallpaper id={wp} />
      <View style={{ width: 1920, height: 1080, transform: [{ scale: u }] }}>
        <TopBar route={route} setRoute={setRoute} />
        <View style={{ flex: 1 }}>
          {route === 'home' ? <Home setRoute={setRoute} setCat={setCat} goSettings={goSettings} /> : route === 'apps' ? <Apps /> : route === 'settings' ? <Settings cat={cat} setCat={setCat} wp={wp} setWp={setWp} /> : <SystemApp />}
        </View>
      </View>
      {booting && <Splash onDone={() => setBooting(false)} />}
    </View>
  );
}
