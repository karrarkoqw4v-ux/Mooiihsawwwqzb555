import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BackHandler, Image, Platform, Pressable, ScrollView, View, useWindowDimensions } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { useFonts, Cairo_400Regular, Cairo_700Bold } from '@expo-google-fonts/cairo';
import Splash from './src/Splash';
import Wallpaper from './src/Wallpaper';
import Keyboard from './src/Keyboard';
import { B, Chip, Focusable, Glass, NoticeHost, Spinner, T, Toggle, notify } from './src/ui';
import { C, WALLPAPERS } from './src/theme';
import { CATALOG, Cat, Item, Ns } from './src/catalog';
import { App as AppT, Mode, Sys } from './src/native';
import { canWrite, getApps, getCurrentMode, getDensity, getHdr, getIcon, getInfo, getModes, getSetting, launch, previewGlyph, putSetting, setMode } from './src/data';

// ===== TV Raymond System — واجهة تلفزيون بنمط Apple TV (تصميم مستقل، لا يستخدم أصول Apple) =====
// كل شيء حقيقي: التطبيقات وأيقوناتها الرسمية من الجهاز، والإعدادات تُكتب مباشرة في نظام أندرويد.
type Route = 'home' | 'apps' | 'search' | 'system' | 'settings';
const q = (k: string) => { try { return Platform.OS === 'web' ? new URLSearchParams((globalThis as any).location?.search ?? '').get(k) : null; } catch { return null; } };

// ---------- التطبيقات (حقيقية) ----------
const GRADS: [string, string][] = [['#ff375f', '#ff9f0a'], ['#0a84ff', '#64d2ff'], ['#30d158', '#0fa66b'], ['#bf5af2', '#5e5ce6'], ['#ff9f0a', '#ff6b00'], ['#5e5ce6', '#0a84ff'], ['#ff453a', '#b3150d'], ['#8e8e93', '#48484a']];
function AppIcon({ a, size }: { a: AppT; size: number }) {
  const [uri, setUri] = useState<string | null>(null);
  useEffect(() => { let on = true; getIcon(a.pkg).then((r) => on && setUri(r)); return () => { on = false; }; }, [a.pkg]);
  const g = GRADS[(a.label.charCodeAt(0) || 0) % GRADS.length];
  const box = { width: size * 1.5, height: size * 0.84, borderRadius: size * 0.2, overflow: 'hidden' as const, alignItems: 'center' as const, justifyContent: 'center' as const };
  return (
    <LinearGradient colors={g} start={{ x: 0.1, y: 0 }} end={{ x: 0.9, y: 1 }} style={box}>
      <LinearGradient colors={['rgba(255,255,255,0.32)', 'rgba(255,255,255,0)']} style={{ position: 'absolute', left: 0, right: 0, top: 0, height: '50%' }} />
      {uri ? <Image source={{ uri: 'data:image/png;base64,' + uri }} style={{ width: size * 0.66, height: size * 0.66 }} resizeMode="contain" />
        : a.pkg.startsWith('preview.') ? <Ionicons name={previewGlyph(a.pkg) as any} size={size * 0.46} color="#fff" /> : <B style={{ fontSize: size * 0.4, color: '#fff' }}>{a.label.slice(0, 1).toUpperCase()}</B>}
    </LinearGradient>
  );
}
function AppTile({ a, size = 190, onPress, onLongPress }: any) {
  const [on, setOn] = useState(false);
  return (
    <View style={{ width: size * 1.5, alignItems: 'center' }} onTouchStart={() => {}}>
      <Focusable onPress={onPress} onLongPress={onLongPress} radius={size * 0.2} style={{ width: size * 1.5, height: size * 0.84 }}>
        <AppIcon a={a} size={size} />
      </Focusable>
      <T numberOfLines={1} style={{ fontSize: 24, marginTop: 14, maxWidth: size * 1.5, color: C.sub }}>{a.label}</T>
    </View>
  );
}
function useApps() {
  const [apps, setApps] = useState<AppT[]>([]);
  const [loading, setLoading] = useState(true);
  const load = useCallback(() => { setLoading(true); getApps().then(setApps).catch(() => setApps([])).finally(() => setLoading(false)); }, []);
  useEffect(load, []);
  return { apps, loading, reload: load };
}

// ---------- الشريط العلوي (Apple tab bar) ----------
function Clock() {
  const [t, setT] = useState(new Date());
  useEffect(() => { const i = setInterval(() => setT(new Date()), 15000); return () => clearInterval(i); }, []);
  const h = t.getHours() % 12 || 12, m = String(t.getMinutes()).padStart(2, '0');
  return <B style={{ fontSize: 34, color: C.sub }}>{h}:{m} {t.getHours() >= 12 ? 'م' : 'ص'}</B>;
}
function TopBar({ route, setRoute, onCC }: { route: Route; setRoute: (r: Route) => void; onCC: () => void }) {
  const tabs: [Route, string][] = [['home', 'الرئيسية'], ['apps', 'التطبيقات'], ['search', 'البحث'], ['system', 'تطبيق النظام'], ['settings', 'الإعدادات']];
  const info = getInfo();
  return (
    <View style={{ flexDirection: 'row-reverse', alignItems: 'center', paddingHorizontal: 80, height: 130, paddingTop: 46 }}>
      <Glass style={{ flexDirection: 'row-reverse', padding: 6, borderRadius: 42, gap: 6 }}>
        {tabs.map(([r, n]) => (
          <Focusable key={r} variant="row" radius={34} onPress={() => setRoute(r)} style={{ paddingHorizontal: 34, height: 60, justifyContent: 'center', backgroundColor: route === r ? 'rgba(255,255,255,0.9)' : 'transparent' }}>
            <B style={{ fontSize: 28, color: route === r ? '#000' : C.sub }}>{n}</B>
          </Focusable>
        ))}
      </Glass>
      <View style={{ marginRight: 'auto', flexDirection: 'row', alignItems: 'center', gap: 22 }}>
        <Focusable variant="row" radius={32} onPress={onCC} style={{ width: 64, height: 64, alignItems: 'center', justifyContent: 'center', backgroundColor: 'rgba(255,255,255,0.12)' }}><Ionicons name="options" size={32} color="#fff" /></Focusable>
        <Clock />
        <Ionicons name="wifi" size={32} color={C.sub} />
        {info.ssid ? <T style={{ fontSize: 22, color: C.sub }}>{info.ssid}</T> : null}
      </View>
    </View>
  );
}

// ---------- الإعدادات: محرك حقيقي بتصميم Apple ----------
const NO_PERM = 'تحتاج صلاحية تعديل الإعدادات. من تطبيق التثبيت: ربط التلفزيون ثم التثبيت (يمنحها تلقائياً).';
function useSetting(ns: Ns, key: string) {
  const [v, setV] = useState<string | null>(() => getSetting(ns, key));
  const [msg, setMsg] = useState('');
  const set = (val: string) => {
    const r = putSetting(ns, key, val);
    if (r === 'ok') { setV(getSetting(ns, key) ?? val); setMsg(''); notify('checkmark-circle', 'تم التطبيق', `${key} = ${val}`, C.good); }
    else { setMsg(r === 'NO_PERMISSION' ? NO_PERM : 'تعذر التطبيق على هذا الجهاز'); notify('alert-circle', 'لم يُطبَّق', r === 'NO_PERMISSION' ? 'الصلاحية ناقصة' : 'غير مدعوم في هذا الجهاز', C.warn); }
  };
  return { v, set, msg };
}
const Section = ({ children, style }: any) => <View style={[{ borderRadius: 28, backgroundColor: C.surface, marginBottom: 12, padding: 24 }, style]}>{children}</View>;
const Note = ({ t, c = C.warn }: { t: string; c?: string }) => (t ? <T style={{ fontSize: 22, color: c, textAlign: 'right', marginTop: 8 }}>{t}</T> : null);
const Title = ({ t, d }: { t: string; d?: string }) => (
  <View style={{ flex: 1 }}>
    <B style={{ fontSize: 31, textAlign: 'right' }}>{t}</B>
    {d ? <T style={{ fontSize: 23, color: C.sub, textAlign: 'right', marginTop: 2 }}>{d}</T> : null}
  </View>
);
const fmtB = (n: number) => (n >= 1e9 ? (n / 1e9).toFixed(1) + ' GB' : (n / 1e6).toFixed(0) + ' MB');
const HDR: Record<number, string> = { 1: 'Dolby Vision', 2: 'HDR10', 3: 'HLG', 4: 'HDR10+' };

function InfoRow({ item }: { item: Extract<Item, { kind: 'info' }> }) {
  const i = getInfo(); const m = getCurrentMode();
  const val: Record<string, string> = {
    ssid: i.ssid || 'غير متصل', ip: i.ip || '—', link: i.linkMbps ? i.linkMbps + ' Mbps' : '—', rssi: i.rssi ? i.rssi + ' dBm' : '—',
    curmode: m ? `${m.w}×${m.h} · ${Math.round(m.fps)} Hz` : '—', density: getDensity() + ' dpi', hdr: getHdr().map((x) => HDR[x] ?? 'HDR').join(' · ') || 'غير مدعوم',
    storage: i.storageTotal ? `${fmtB(i.storageFree)} متاحة من ${fmtB(i.storageTotal)}` : '—', ram: i.ramTotal ? `${fmtB(i.ramFree)} متاحة من ${fmtB(i.ramTotal)}` : '—',
    model: i.model ?? '—', brand: i.brand ?? '—', android: `${i.android ?? '—'} (SDK ${i.sdk ?? '—'})`, patch: i.patch || '—', build: i.build ?? '—',
    perm: canWrite() ? 'ممنوحة' : 'غير ممنوحة',
  };
  return <Section><View style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between' }}><Title t={item.title} d={item.desc} /><B style={{ fontSize: 28, color: C.accent }}>{val[item.field] ?? '—'}</B></View></Section>;
}
function ToggleRow({ item }: { item: Extract<Item, { kind: 'toggle' }> }) {
  const { v, set, msg } = useSetting(item.ns, item.key);
  const on = v === (item.on ?? '1');
  return (
    <View>
      <Focusable variant="row" radius={28} onPress={() => set(on ? item.off ?? '0' : item.on ?? '1')} style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', padding: 24, backgroundColor: C.surface, marginBottom: 12 }}>
        <Title t={item.title} d={item.desc} /><Toggle on={on} />
      </Focusable>
      {msg ? <Note t={msg} /> : null}
    </View>
  );
}
function ChoiceRow({ item }: { item: Extract<Item, { kind: 'choice' }> }) {
  const { v, set, msg } = useSetting(item.ns, item.key);
  const same = (a: string | null, b: string) => a !== null && (a === b || (!isNaN(parseFloat(a)) && parseFloat(a) === parseFloat(b)));
  return (
    <Section>
      <Title t={item.title} d={item.desc} />
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 12, marginTop: 14 }}>
        {item.choices.map((c) => <Chip key={c.value} t={c.label} on={same(v, c.value)} onPress={() => set(c.value)} />)}
      </View>
      <Note t={msg} />
    </Section>
  );
}
function PresetRow({ item }: { item: Extract<Item, { kind: 'preset' }> }) {
  const [, force] = useState(0);
  const [msg, setMsg] = useState('');
  const isOn = (o: typeof item.options[number]) => o.puts.every(([ns, k, v]) => getSetting(ns, k) === v);
  const apply = (o: typeof item.options[number]) => {
    for (const [ns, k, v] of o.puts) { const r = putSetting(ns, k, v); if (r !== 'ok') { setMsg(r === 'NO_PERMISSION' ? NO_PERM : 'تعذر التطبيق'); notify('alert-circle', 'لم يُطبَّق', 'الصلاحية ناقصة', C.warn); return; } }
    setMsg(''); force((x) => x + 1); notify('checkmark-circle', 'تم التطبيق', o.label, C.good);
  };
  return (
    <Section>
      <Title t={item.title} d={item.desc} />
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 12, marginTop: 14 }}>
        {item.options.map((o) => <Chip key={o.label} t={o.label} on={isOn(o)} onPress={() => apply(o)} />)}
      </View>
      <Note t={msg} />
    </Section>
  );
}
function ModesRow() {
  const modes = getModes();
  const [cur, setCur] = useState<Mode | null>(getCurrentMode());
  const [msg, setMsg] = useState('');
  const pick = (m: Mode) => { setMode(m.id); setCur(m); setMsg('طُبّق الوضع على شاشة التلفزيون أثناء عمل الواجهة. بعض التلفزيونات تتجاهل الطلب.'); };
  const uniq = modes.filter((m, i) => modes.findIndex((x) => x.w === m.w && x.h === m.h && Math.round(x.fps) === Math.round(m.fps)) === i);
  return (
    <Section>
      <Title t="الدقة ومعدل التحديث (هيرتز)" d="الأوضاع التي تدعمها شاشتك فعلاً (من النظام)" />
      <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 12, marginTop: 14 }}>
        {uniq.map((m) => <Chip key={m.id} t={`${m.h >= 2160 ? '4K' : m.h + 'p'} · ${Math.round(m.fps)} Hz`} on={cur?.id === m.id} onPress={() => pick(m)} />)}
        {uniq.length === 0 ? <T style={{ fontSize: 24, color: C.sub }}>لا توجد أوضاع متاحة</T> : null}
      </View>
      <Note t={msg} c={C.sub} />
    </Section>
  );
}
function AppsSummary() {
  const { apps } = useApps();
  return <Section><View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between' }}><Title t="التطبيقات المثبتة" d={`${apps.filter((a) => a.tv).length} للتلفزيون · ${apps.filter((a) => !a.tv).length} للجوال`} /><B style={{ fontSize: 40, color: C.accent }}>{apps.length}</B></View></Section>;
}
function Wallpapers({ wp, setWp }: { wp: string; setWp: (id: string) => void }) {
  return (
    <View style={{ flexDirection: 'row-reverse', gap: 24, marginBottom: 14 }}>
      {WALLPAPERS.map((w) => (
        <Focusable key={w.id} focused={wp === w.id} onPress={() => setWp(w.id)} style={{ width: 300, height: 180, overflow: 'hidden' }} radius={30}>
          <LinearGradient colors={[...w.colors] as any} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ flex: 1, borderRadius: 30, justifyContent: 'flex-end', padding: 18 }}><B style={{ fontSize: 28 }}>{w.name}</B></LinearGradient>
        </Focusable>
      ))}
    </View>
  );
}

// إعدادات مخصصة: أي مفتاح نظام (Global/Secure/System). الكتابة بلوحة مفاتيح Apple الكاملة.
type Custom = { ns: Ns; key: string };
function Field({ label, value, onOpen }: { label: string; value: string; onOpen: () => void }) {
  return (
    <Focusable variant="row" radius={24} onPress={onOpen} style={{ minWidth: 360, height: 70, paddingHorizontal: 24, justifyContent: 'center', backgroundColor: 'rgba(255,255,255,0.1)' }}>
      <T style={{ fontSize: 26, textAlign: 'right', color: value ? C.text : C.sub }}>{value || label}</T>
    </Focusable>
  );
}
function CustomSettings({ openKb }: { openKb: (title: string, v: string, set: (s: string) => void) => void }) {
  const [list, setList] = useState<Custom[]>([]);
  const [ns, setNs] = useState<Ns>('global');
  const [key, setKey] = useState('');
  const [val, setVal] = useState('');
  const [msg, setMsg] = useState('');
  useEffect(() => { AsyncStorage.getItem('custom_settings').then((s) => s && setList(JSON.parse(s))).catch(() => {}); }, []);
  const save = (l: Custom[]) => { setList(l); AsyncStorage.setItem('custom_settings', JSON.stringify(l)).catch(() => {}); };
  const add = () => { if (!key.trim()) return; const k = key.trim(); const r = val !== '' ? putSetting(ns, k, val) : 'ok'; setMsg(r === 'ok' ? '' : r === 'NO_PERMISSION' ? NO_PERM : 'تعذر الكتابة'); if (r === 'ok' && val !== '') notify('checkmark-circle', 'تم التطبيق', `${k} = ${val}`, C.good); if (!list.some((x) => x.ns === ns && x.key === k)) save([...list, { ns, key: k }]); setKey(''); setVal(''); };
  return (
    <Section>
      <Title t="إعدادات مخصصة" d="أضف أي مفتاح نظام وعدّل قيمته مباشرة (للمتقدمين)" />
      <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 14 }}>{(['global', 'secure', 'system'] as Ns[]).map((n) => <Chip key={n} t={n} on={ns === n} onPress={() => setNs(n)} />)}</View>
      <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 14, flexWrap: 'wrap' }}>
        <Field label="اسم المفتاح" value={key} onOpen={() => openKb('اسم المفتاح', key, setKey)} />
        <Field label="القيمة (اختياري)" value={val} onOpen={() => openKb('القيمة', val, setVal)} />
        <Chip t="إضافة / تطبيق" on onPress={add} />
      </View>
      <Note t={msg} />
      {list.map((c) => <CustomRow key={c.ns + c.key} c={c} openKb={openKb} onRemove={() => save(list.filter((x) => x !== c))} />)}
    </Section>
  );
}
function CustomRow({ c, onRemove, openKb }: { c: Custom; onRemove: () => void; openKb: any }) {
  const { v, set, msg } = useSetting(c.ns, c.key);
  const [edit, setEdit] = useState<string | null>(null);
  return (
    <View style={{ marginTop: 14, padding: 18, borderRadius: 22, backgroundColor: 'rgba(255,255,255,0.06)' }}>
      <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'center' }}>
        <B style={{ fontSize: 26 }}>{c.ns}.{c.key}</B>
        <Focusable variant="row" radius={24} onPress={onRemove} style={{ padding: 10 }}><Ionicons name="trash" size={28} color={C.bad} /></Focusable>
      </View>
      <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 10, alignItems: 'center' }}>
        <Field label="غير مضبوط" value={edit ?? v ?? ''} onOpen={() => openKb(c.key, edit ?? v ?? '', (s: string) => setEdit(s))} />
        <Chip t="تطبيق" onPress={() => { if (edit !== null) set(edit); setEdit(null); }} />
      </View>
      <Note t={msg} />
    </View>
  );
}

function ItemView({ item, wp, setWp, openKb }: { item: Item; wp: string; setWp: (id: string) => void; openKb: any }) {
  switch (item.kind) {
    case 'toggle': return <ToggleRow item={item} />;
    case 'choice': return <ChoiceRow item={item} />;
    case 'preset': return <PresetRow item={item} />;
    case 'info': return <InfoRow item={item} />;
    case 'modes': return <ModesRow />;
    case 'apps-summary': return <AppsSummary />;
    case 'wallpapers': return <Wallpapers wp={wp} setWp={setWp} />;
    case 'custom': return <CustomSettings openKb={openKb} />;
  }
}
const CAT_COLORS = ['#30d158', '#5e5ce6', '#ff9f0a', '#ff9f0a', '#0a84ff', '#ff375f', '#30d158', '#8e8e93', '#8e8e93', '#8e8e93', '#0a84ff'];
function Settings({ cat, setCat, wp, setWp, openKb }: { cat: number; setCat: (n: number) => void; wp: string; setWp: (id: string) => void; openKb: any }) {
  const c: Cat = CATALOG[cat] ?? CATALOG[0];
  return (
    <View style={{ flexDirection: 'row-reverse', paddingHorizontal: 80, gap: 44, flex: 1 }}>
      <ScrollView style={{ width: 560, flexGrow: 0, flexShrink: 0 }} contentContainerStyle={{ paddingBottom: 40, gap: 6 }}>
        {CATALOG.map((x, i) => (
          <Focusable key={x.id} variant="row" radius={24} onPress={() => setCat(i)} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 20, height: 82, paddingHorizontal: 24, backgroundColor: i === cat ? 'rgba(255,255,255,0.2)' : 'rgba(255,255,255,0.07)' }}>
            <View style={{ width: 56, height: 56, borderRadius: 15, backgroundColor: CAT_COLORS[i % CAT_COLORS.length], alignItems: 'center', justifyContent: 'center' }}><Ionicons name={x.icon as any} size={32} color="#fff" /></View>
            <B style={{ fontSize: 31 }}>{x.title}</B>
          </Focusable>
        ))}
      </ScrollView>
      <ScrollView style={{ flex: 1, minWidth: 0 }} contentContainerStyle={{ paddingBottom: 70 }}>
        <B style={{ fontSize: 50, textAlign: 'right', marginBottom: 18 }}>{c.title}</B>
        {!canWrite() && c.id !== 'about' && c.id !== 'storage' ? <Section style={{ backgroundColor: 'rgba(255,159,10,0.16)' }}><T style={{ fontSize: 24, color: C.warn, textAlign: 'right' }}>{NO_PERM}</T></Section> : null}
        {c.items.map((it) => <ItemView key={c.id + it.id} item={it} wp={wp} setWp={setWp} openKb={openKb} />)}
      </ScrollView>
    </View>
  );
}

// ---------- مركز التحكم ----------
function ControlCenter({ onClose, goSettings }: { onClose: () => void; goSettings: (id: string) => void }) {
  const dns = useSetting('global', 'private_dns_mode');
  const dev = useSetting('global', 'development_settings_enabled');
  const adb = useSetting('global', 'adb_enabled');
  const dark = useSetting('secure', 'ui_night_mode');
  const tiles: [string, string, boolean, () => void][] = [
    ['حجب الإعلانات', 'shield-checkmark', dns.v === 'hostname', () => { const on = dns.v !== 'hostname'; putSetting('global', 'private_dns_specifier', 'dns.adguard-dns.com'); dns.set(on ? 'hostname' : 'opportunistic'); }],
    ['خيارات المطوّر', 'terminal', dev.v === '1', () => dev.set(dev.v === '1' ? '0' : '1')],
    ['تصحيح USB', 'bug', adb.v === '1', () => adb.set(adb.v === '1' ? '0' : '1')],
    ['الوضع الداكن', 'moon', dark.v === '2', () => dark.set(dark.v === '2' ? '1' : '2')],
    ['الشبكة', 'wifi', false, () => { onClose(); goSettings('net'); }],
    ['الشاشة والدقة', 'tv', false, () => { onClose(); goSettings('display'); }],
    ['الصوت', 'volume-high', false, () => { onClose(); goSettings('sound'); }],
    ['البحث', 'search', false, () => { onClose(); goSettings('look'); }],
    ['إغلاق', 'close', false, onClose],
  ];
  return (
    <View style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0, backgroundColor: 'rgba(3,5,10,0.72)', alignItems: 'center', justifyContent: 'center', zIndex: 40 }}>
      <Glass style={{ width: 1500, padding: 50, borderRadius: 64, backgroundColor: 'rgba(28,28,42,0.96)' }}>
        <B style={{ fontSize: 44, textAlign: 'center', marginBottom: 30, color: C.sub }}>مركز التحكم</B>
        <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 26, justifyContent: 'center' }}>
          {tiles.map(([n, ic, on, fn]) => (
            <Focusable key={n} variant="row" radius={34} onPress={fn} style={{ width: 440, height: 150, flexDirection: 'row-reverse', alignItems: 'center', gap: 22, paddingHorizontal: 34, backgroundColor: on ? C.accent : 'rgba(255,255,255,0.14)' }}>
              <Ionicons name={ic as any} size={46} color="#fff" /><B style={{ fontSize: 31 }}>{n}</B>
            </Focusable>
          ))}
        </View>
      </Glass>
    </View>
  );
}

// ---------- الرئيسية (Top Shelf + صفّا تطبيقات) ----------
function Home({ setRoute, goSettings }: { setRoute: (r: Route) => void; goSettings: (id: string) => void }) {
  const { apps, loading } = useApps();
  const tv = apps.filter((a) => a.tv);
  const main = (tv.length ? tv : apps).slice(0, 5);
  const rest = apps.filter((a) => !main.includes(a)).slice(0, 6);
  return (
    <View style={{ paddingHorizontal: 80, flex: 1 }}>
      <View style={{ alignItems: 'flex-end', marginTop: 18 }}>
        <View style={{ paddingHorizontal: 20, paddingVertical: 4, borderRadius: 22, backgroundColor: 'rgba(255,255,255,0.14)', marginBottom: 14 }}><T style={{ fontSize: 24 }}>TV Raymond System</T></View>
        <B style={{ fontSize: 84, lineHeight: 100 }}>أهلاً بك</B>
        <T style={{ fontSize: 36, color: C.sub, marginTop: 6 }}>{apps.length ? `${apps.length} تطبيقاً مثبتاً` : loading ? 'جارٍ التحميل…' : 'لا توجد تطبيقات'}</T>
        <View style={{ flexDirection: 'row-reverse', gap: 18, marginTop: 30 }}>
          <Focusable variant="row" radius={44} onPress={() => setRoute('apps')} style={{ height: 88, paddingHorizontal: 58, justifyContent: 'center', backgroundColor: 'rgba(255,255,255,0.9)' }}><B style={{ fontSize: 34, color: '#000' }}>كل التطبيقات</B></Focusable>
          <Focusable variant="row" radius={44} onPress={() => goSettings('dev')} style={{ height: 88, paddingHorizontal: 50, justifyContent: 'center', backgroundColor: 'rgba(255,255,255,0.18)' }}><B style={{ fontSize: 32 }}>الإعدادات</B></Focusable>
        </View>
      </View>
      <View style={{ position: 'absolute', right: 80, top: 440 }}>
        {loading ? <Spinner size={90} /> : (
          <>
            <View style={{ flexDirection: 'row-reverse', gap: 34 }}>{main.map((a) => <AppTile key={a.pkg} a={a} size={200} onPress={() => launch(a.pkg)} />)}</View>
            <View style={{ flexDirection: 'row-reverse', gap: 30, marginTop: 40, opacity: 0.95 }}>{rest.map((a) => <AppTile key={a.pkg} a={a} size={150} onPress={() => launch(a.pkg)} />)}</View>
          </>
        )}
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
    <View style={{ paddingHorizontal: 80, flex: 1 }}>
      <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <B style={{ fontSize: 50 }}>كل التطبيقات {loading ? '' : `(${list.length})`}</B>
        <View style={{ flexDirection: 'row-reverse', gap: 12 }}>{F.map(([k, n]) => <Chip key={k} t={n} on={filter === k} onPress={() => setFilter(k)} />)}</View>
      </View>
      {loading ? <View style={{ alignItems: 'center', marginTop: 120 }}><Spinner size={100} /></View> : (
        <ScrollView contentContainerStyle={{ paddingBottom: 80 }}>
          <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 38, paddingTop: 16 }}>
            {list.map((a) => (
              <View key={a.pkg}>
                <AppTile a={a} size={170} onPress={() => launch(a.pkg)} onLongPress={() => setSel(a)} />
                {!a.tv && <View style={{ position: 'absolute', top: -10, left: 10, backgroundColor: C.warn, borderRadius: 14, paddingHorizontal: 12, height: 30, justifyContent: 'center' }}><B style={{ fontSize: 15, color: '#2a1700' }}>جوال</B></View>}
              </View>
            ))}
          </View>
        </ScrollView>
      )}
      {sel && (
        <View style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0, backgroundColor: 'rgba(3,5,10,0.78)', alignItems: 'center', justifyContent: 'center' }}>
          <Glass style={{ width: 820, padding: 40, borderRadius: 54 }}>
            <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 26, marginBottom: 26 }}><AppIcon a={sel} size={110} /><View style={{ flex: 1 }}><B style={{ fontSize: 44, textAlign: 'right' }}>{sel.label}</B><T style={{ fontSize: 22, color: C.sub, textAlign: 'right' }}>{sel.pkg}</T></View></View>
            <View style={{ gap: 12 }}>
              <Chip t="فتح" on onPress={() => { launch(sel.pkg); setSel(null); }} />
              <Chip t="معلومات التطبيق" onPress={() => { Sys?.appDetails(sel.pkg); setSel(null); }} />
              {!sel.system && <Chip t="إلغاء التثبيت" onPress={() => { Sys?.uninstall(sel.pkg); setSel(null); setTimeout(reload, 4000); }} />}
              <Chip t="إغلاق" onPress={() => setSel(null)} />
            </View>
          </Glass>
        </View>
      )}
    </View>
  );
}

// ---------- البحث: لوحة المفاتيح + نتائج حقيقية (تطبيقات + إعدادات) ----------
function SearchScreen({ goSettings }: { goSettings: (id: string, item?: string) => void }) {
  const { apps } = useApps();
  const [text, setText] = useState('');
  const [kb, setKb] = useState(true);
  const n = text.trim().toLowerCase();
  const ra = n ? apps.filter((a) => a.label.toLowerCase().includes(n)) : apps.slice(0, 8);
  const rs = n ? CATALOG.flatMap((c) => c.items.filter((i) => i.title.toLowerCase().includes(n)).map((i) => ({ c, i }))).slice(0, 8) : [];
  return (
    <View style={{ paddingHorizontal: 80, flex: 1 }}>
      <Focusable variant="row" radius={48} onPress={() => setKb(true)} style={{ height: 96, paddingHorizontal: 40, flexDirection: 'row-reverse', alignItems: 'center', gap: 20, backgroundColor: 'rgba(255,255,255,0.12)' }}>
        <Ionicons name="search" size={42} color={C.sub} /><B style={{ fontSize: 42, flex: 1, textAlign: 'right' }}>{text || 'ابحث عن تطبيق أو إعداد…'}</B>
      </Focusable>
      <ScrollView contentContainerStyle={{ paddingBottom: 80 }}>
        <B style={{ fontSize: 38, textAlign: 'right', marginTop: 26, marginBottom: 12, color: C.sub }}>{n ? 'التطبيقات' : 'تطبيقات'}</B>
        <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 34 }}>{ra.map((a) => <AppTile key={a.pkg} a={a} size={150} onPress={() => launch(a.pkg)} />)}</View>
        {rs.length > 0 && <><B style={{ fontSize: 38, textAlign: 'right', marginTop: 30, marginBottom: 12, color: C.sub }}>الإعدادات</B>
          {rs.map(({ c, i }) => <Focusable key={c.id + i.id} variant="row" radius={24} onPress={() => goSettings(c.id)} style={{ height: 82, paddingHorizontal: 28, flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', backgroundColor: C.surface, marginBottom: 8 }}><B style={{ fontSize: 31 }}>{i.title}</B><T style={{ fontSize: 24, color: C.sub }}>{c.title}</T></Focusable>)}</>}
      </ScrollView>
      {kb && <Keyboard title="بحث" value={text} onChange={setText} onDone={() => setKb(false)} onCancel={() => setKb(false)} />}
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
    <View style={{ paddingHorizontal: 80, flex: 1 }}>
      <Glass style={{ height: 200, padding: 40, justifyContent: 'center' }}>
        <B style={{ fontSize: 56, textAlign: 'right' }}>تطبيق النظام</B>
        <T style={{ fontSize: 26, color: C.sub, textAlign: 'right' }}>تطبيقات الجوال المثبتة على تلفزيونك. فعّل الخيارات لتشتغل بحجم الشاشة، وشغّلها من هنا.</T>
      </Glass>
      <View style={{ flexDirection: 'row-reverse', gap: 28, marginTop: 24, flex: 1 }}>
        <ScrollView style={{ flex: 1 }} contentContainerStyle={{ paddingBottom: 60 }}>
          <B style={{ fontSize: 34, textAlign: 'right', marginBottom: 12 }}>تطبيقات الجوال ({phone.length})</B>
          {phone.length === 0 ? <Section><T style={{ fontSize: 24, color: C.sub, textAlign: 'right' }}>لا توجد تطبيقات جوال مثبتة. ثبّت تطبيقاً (APK) ثم يظهر هنا.</T></Section> : null}
          <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 30 }}>{phone.map((a) => <AppTile key={a.pkg} a={a} size={130} onPress={() => launch(a.pkg)} />)}</View>
        </ScrollView>
        <ScrollView style={{ width: 680 }} contentContainerStyle={{ paddingBottom: 60 }}>
          <B style={{ fontSize: 34, textAlign: 'right', marginBottom: 12 }}>خيارات التشغيل</B>
          {([['فرض تغيير حجم النوافذ', 'تطبيقات الجوال تتمدد لحجم الشاشة', res, '1', '0'], ['إيقاف التدوير التلقائي', 'تثبيت اتجاه الشاشة', auto, '0', '1']] as const).map(([t, d, s, on, off]) => (
            <Focusable key={t} variant="row" radius={26} onPress={() => s.set(s.v === on ? off : on)} style={{ flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between', padding: 24, backgroundColor: C.surface, marginBottom: 12 }}><Title t={t} d={d} /><Toggle on={s.v === on} /></Focusable>
          ))}
          <Section><Title t="اتجاه الشاشة" /><View style={{ flexDirection: 'row-reverse', gap: 10, marginTop: 12, flexWrap: 'wrap' }}>{[['أفقي', '1'], ['عمودي', '0'], ['أفقي معكوس', '3']].map(([l, v]) => <Chip key={v} t={l} on={rot.v === v} onPress={() => rot.set(v)} />)}</View></Section>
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
  const [cc, setCC] = useState(q('cc') === '1');
  const [kb, setKb] = useState<{ title: string; v: string; set: (s: string) => void } | null>(null);
  const { width, height } = useWindowDimensions();
  const u = Math.min(width / 1920, height / 1080);
  useEffect(() => { AsyncStorage.getItem('wallpaper').then((s) => s && !q('wp') && setWpState(s)).catch(() => {}); }, []);
  const setWp = (id: string) => { setWpState(id); AsyncStorage.setItem('wallpaper', id).catch(() => {}); };
  useEffect(() => {
    const h = BackHandler.addEventListener('hardwareBackPress', () => { if (kb) { setKb(null); return true; } if (cc) { setCC(false); return true; } if (route !== 'home') { setRoute('home'); return true; } return true; });
    return () => h.remove();
  }, [route, cc, kb]);
  const goSettings = (id: string) => { const i = CATALOG.findIndex((c) => c.id === id); setCat(i < 0 ? 0 : i); setRoute('settings'); };
  const openKb = (title: string, v: string, set: (s: string) => void) => setKb({ title, v, set });
  return (
    <View style={{ flex: 1, backgroundColor: C.bg, direction: 'ltr', alignItems: 'center', justifyContent: 'center', overflow: 'hidden' }}>
      <Wallpaper id={wp} />
      <View style={{ width: 1920, height: 1080, transform: [{ scale: u }] }}>
        <TopBar route={route} setRoute={setRoute} onCC={() => setCC(true)} />
        <View style={{ flex: 1 }}>
          {route === 'home' ? <Home setRoute={setRoute} goSettings={goSettings} /> : route === 'apps' ? <Apps /> : route === 'search' ? <SearchScreen goSettings={goSettings} /> : route === 'settings' ? <Settings cat={cat} setCat={setCat} wp={wp} setWp={setWp} openKb={openKb} /> : <SystemApp />}
        </View>
        {cc && <ControlCenter onClose={() => setCC(false)} goSettings={goSettings} />}
        {kb && <Keyboard title={kb.title} value={kb.v} onChange={(s) => { kb.set(s); setKb({ ...kb, v: s }); }} onDone={() => setKb(null)} onCancel={() => setKb(null)} />}
        <NoticeHost />
      </View>
      {booting && <Splash onDone={() => setBooting(false)} />}
    </View>
  );
}
