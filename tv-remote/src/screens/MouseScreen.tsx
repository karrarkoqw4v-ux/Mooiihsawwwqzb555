import React, { useEffect, useRef, useState } from 'react';
import { Linking, PanResponder, PermissionsAndroid, Platform, Pressable, ScrollView, View, useWindowDimensions } from 'react-native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Text } from '../components/Text';
import { useStore } from '../store';
import { useNav } from '../nav';
import { tv } from '../tv/manager';
import { Key } from '../tv/driver';
import { colors } from '../theme';
import { TOP } from './ui';
import { Mouse, Bonded } from '../../modules/hid-mouse';

// ===== الماوس =====
// وضعان:
//  1) ماوس حقيقي (بلوتوث): الجوال يظهر للتلفزيون كماوس فيطلع مؤشر ماوس على الشاشة ويتحرك مع إصبعك.
//  2) بدون بلوتوث: التحريك يتحول لأسهم سريعة والتمرير لـPage Up/Down والنقر لـ OK.
const SPEEDS = [0.8, 1.2, 1.8, 2.6, 3.6];

export default function MouseScreen() {
  const nav = useNav();
  const idx = useStore((s) => s.mouseSpeed);
  const set = useStore((s) => s.set);
  const { width } = useWindowDimensions();
  const pad = Math.min(width - 40, 340);
  const [real, setReal] = useState(!!Mouse?.isConnected());
  const [msg, setMsg] = useState('');
  const [setup, setSetup] = useState(false);
  const [bonded, setBonded] = useState<Bonded[]>([]);

  const speedRef = useRef(SPEEDS[idx]); speedRef.current = SPEEDS[idx] ?? 1.8;
  const realRef = useRef(real); realRef.current = real;
  useEffect(() => {
    const sub = Mouse?.addListener('state', () => setReal(!!Mouse?.isConnected()));
    return () => sub?.remove();
  }, []);

  // ---- إرسال الحركة: دفعة كل 16ms (60 مرة بالثانية) حتى تكون ناعمة بدون قطع ----
  const pend = useRef({ x: 0, y: 0 });
  const arrow = useRef({ x: 0, y: 0, scroll: 0 });
  useEffect(() => {
    const t = setInterval(() => {
      const p = pend.current;
      const ix = Math.trunc(p.x), iy = Math.trunc(p.y);
      if ((ix || iy) && realRef.current) { Mouse?.move(ix, iy); p.x -= ix; p.y -= iy; }
    }, 16);
    return () => clearInterval(t);
  }, []);

  const g = useRef({ lx: 0, ly: 0, moved: false, maxT: 1, t0: 0 });
  const panRef = useRef(PanResponder.create({
    onStartShouldSetPanResponder: () => true,
    onStartShouldSetPanResponderCapture: () => true,
    onMoveShouldSetPanResponderCapture: () => true,
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: (e) => { g.current = { lx: 0, ly: 0, moved: false, maxT: e.nativeEvent.touches.length, t0: Date.now() }; arrow.current = { x: 0, y: 0, scroll: 0 }; },
    onPanResponderMove: (e, gs) => {
      const s = g.current;
      const touches = e.nativeEvent.touches.length;
      s.maxT = Math.max(s.maxT, touches);
      const dx = gs.dx - s.lx, dy = gs.dy - s.ly;
      s.lx = gs.dx; s.ly = gs.dy;
      if (Math.hypot(gs.dx, gs.dy) > 8) s.moved = true;
      const sp = speedRef.current;
      if (s.maxT >= 2) {
        // تمرير بإصبعين: إصبعين للأعلى = الصفحة تنزل
        if (realRef.current) Mouse?.scroll(Math.round(dy / 5 * Math.min(2, sp)));
        else {
          arrow.current.scroll += dy;
          while (arrow.current.scroll <= -34) { tv.sendKey('pg_down'); arrow.current.scroll += 34; }
          while (arrow.current.scroll >= 34) { tv.sendKey('pg_up'); arrow.current.scroll -= 34; }
        }
        return;
      }
      if (realRef.current) {
        // تسارع المؤشر: الحركة السريعة تقطع مسافة أكبر
        const acc = 1 + Math.min(1.6, Math.hypot(dx, dy) / 14);
        pend.current.x += dx * sp * acc; pend.current.y += dy * sp * acc;
      } else {
        const step = 26 / sp, a = arrow.current;
        a.x += dx; a.y += dy;
        while (Math.abs(a.x) >= step || Math.abs(a.y) >= step) {
          const horiz = Math.abs(a.x) >= Math.abs(a.y);
          const k: Key = horiz ? (a.x > 0 ? 'right' : 'left') : (a.y > 0 ? 'down' : 'up');
          tv.sendKey(k);
          if (horiz) a.x -= Math.sign(a.x) * step; else a.y -= Math.sign(a.y) * step;
        }
      }
    },
    onPanResponderRelease: () => {
      const s = g.current;
      if (s.moved || Date.now() - s.t0 > 320) return;
      // ضغطة سريعة بدون تحريك: إصبع = نقر يسار، إصبعين = نقر يمين
      if (s.maxT >= 2) { if (realRef.current) Mouse?.click(2); else tv.sendKey('back'); }
      else { if (realRef.current) Mouse?.click(1); else tv.sendKey('ok'); }
    },
  })).current;

  // ---- إعداد الماوس الحقيقي (بلوتوث) ----
  const [found, setFound] = useState<Bonded[]>([]);
  const [scanning, setScanning] = useState(false);
  const tvName = useStore((st) => st.devices.find((d) => d.id === st.activeId)?.name ?? '');
  const perms = async () => {
    if (Platform.OS !== 'android') return false;
    const need = Number(Platform.Version) >= 31
      ? ['android.permission.BLUETOOTH_CONNECT', 'android.permission.BLUETOOTH_SCAN', 'android.permission.BLUETOOTH_ADVERTISE']
      : ['android.permission.ACCESS_FINE_LOCATION'];
    const r = await PermissionsAndroid.requestMultiple(need as any);
    return Object.values(r).every((v) => v === 'granted');
  };
  const prepare = async (): Promise<boolean> => {
    setMsg('');
    if (!Mouse || !Mouse.isSupported()) { setMsg('الماوس الحقيقي يحتاج أندرويد 9 أو أحدث وبلوتوث.'); return false; }
    if (!(await perms())) { setMsg('اسمح للتطبيق بصلاحيات البلوتوث ثم جرّب مرة ثانية.'); return false; }
    try { await Mouse.start(); return true; }
    catch (e: any) {
      const m = String(e?.message ?? e);
      setMsg(m.includes('bt_off') ? 'البلوتوث مطفي. شغّله ثم جرّب.' : m.includes('register_failed') ? 'ما قدر يسجل الجهاز كماوس. جرّب إيقاف وتشغيل البلوتوث.' : 'تعذر تفعيل الماوس: ' + m);
      return false;
    }
  };
  // الاتصال بجهاز مقترن: يطلب الاقتران إذا ما كان مقترناً (يظهر طلب موافقة على التلفزيون) ثم يوصل
  const pairAndConnect = async (b: Bonded) => {
    Mouse?.stopScan(); setScanning(false);
    setMsg(`جاري الاقتران مع ${b.name || b.address}… وافق على طلب الاقتران في التلفزيون.`);
    if (!Mouse?.bond(b.address)) { setMsg('تعذر طلب الاقتران.'); return; }
    for (let i = 0; i < 50; i++) {
      const st = Mouse.bondState(b.address);
      if (st === 12) { Mouse.connect(b.address); setMsg(`تم الاقتران. جاري توصيل الماوس بـ ${b.name || b.address}…`); setBonded(Mouse.bonded()); return; }
      if (st === 10 && i > 6) { setMsg('ما تم الاقتران (رُفض أو انتهت المهلة).'); return; }
      await new Promise((r) => setTimeout(r, 800));
    }
    setMsg('انتهت مهلة الاقتران.');
  };
  // «تفعيل»: يسجل الماوس، يظهر الجوال للبلوتوث، ويتصل تلقائياً بالتلفزيون المقترن (نفس اسم التلفزيون المختار)
  const enable = async () => {
    if (!(await prepare())) return;
    const list = Mouse!.bonded(); setBonded(list);
    const key = tvName.toLowerCase();
    const match = key ? list.find((x) => x.name.toLowerCase().includes(key) || key.includes(x.name.toLowerCase())) : undefined;
    if (match) { Mouse!.connect(match.address); setMsg(`جاري الاتصال بالتلفزيون المقترن (${match.name})…`); return; }
    setMsg('التلفزيون غير مقترن. اضغط «بحث عن التلفزيون» أو اقرن الجوال من إعدادات بلوتوث التلفزيون.');
    try { await Linking.sendIntent('android.bluetooth.adapter.action.REQUEST_DISCOVERABLE', [{ key: 'android.bluetooth.adapter.extra.DISCOVERABLE_DURATION', value: 300 }]); } catch {}
  };
  const scan = async () => {
    if (!(await prepare())) return;
    setFound([]); setScanning(true); setMsg('جاري البحث عن أجهزة بلوتوث قريبة… شغّل بلوتوث التلفزيون.');
    const sub = Mouse!.addListener('found', (e) => setFound((cur) => (cur.some((x) => x.address === e.address) ? cur : [...cur, e])));
    Mouse!.startScan();
    setTimeout(() => { sub.remove(); Mouse?.stopScan(); setScanning(false); }, 14000);
  };
  const connect = (b: Bonded) => {
    const ok = Mouse?.connect(b.address);
    setMsg(ok ? `جاري الاتصال بـ ${b.name}…` : 'تعذر الاتصال. تأكد أن التلفزيون مقترن وأن الماوس مفعّل.');
  };

  const btn = (label: string, icon: any, onPress: () => void) => (
    <Pressable onPress={onPress} style={({ pressed }) => ({ flex: 1, height: 52, borderRadius: 16, backgroundColor: pressed ? '#3a3a40' : '#232327', alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 8 })}>
      <Ionicons name={icon} size={20} color="#ddd" /><Text style={{ color: '#fff', fontSize: 15, fontWeight: '700' }}>{label}</Text>
    </Pressable>
  );

  return (
    <View style={{ flex: 1, backgroundColor: colors.bg }}>
      <View style={{ paddingTop: TOP + 12, paddingHorizontal: 18, paddingBottom: 6, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
        <Pressable onPress={nav.pop} hitSlop={14}><Ionicons name="close" size={30} color="#eee" /></Pressable>
        <Text style={{ color: '#fff', fontSize: 22, fontWeight: '800' }}>الماوس</Text>
        <View style={{ width: 30 }} />
      </View>
      <ScrollView contentContainerStyle={{ alignItems: 'center', paddingBottom: 30 }}>
        <Text style={{ color: real ? colors.green : '#f5a623', fontSize: 14, fontWeight: '700', marginTop: 6 }}>
          {real ? '● ماوس حقيقي متصل: يطلع مؤشر على التلفزيون' : '● وضع الأسهم (بدون مؤشر): فعّل الماوس الحقيقي من الأسفل'}
        </Text>
        {/* لوحة الماوس: مربعة بالنص */}
        <View {...panRef.panHandlers} style={{ width: pad, height: pad, marginTop: 14, borderRadius: 34, backgroundColor: '#1b1b1f', borderWidth: 2, borderColor: real ? '#3be8a0' : '#34343c', alignItems: 'center', justifyContent: 'center' }}>
          <MaterialCommunityIcons name="mouse" size={pad * 0.3} color="#2f2f36" />
          <Text style={{ color: '#6d6d76', fontSize: 13, marginTop: 8 }}>حرّك بإصبع · نقر بضغطة · تمرير بإصبعين</Text>
        </View>
        <View style={{ flexDirection: 'row', gap: 10, width: pad, marginTop: 12 }}>
          {btn('نقر يسار', 'radio-button-on', () => (real ? Mouse?.click(1) : tv.sendKey('ok')))}
          {btn(real ? 'نقر يمين' : 'رجوع', 'ellipse-outline', () => (real ? Mouse?.click(2) : tv.sendKey('back')))}
        </View>
        {/* السرعة */}
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12, marginTop: 18 }}>
          <Pressable onPress={() => set({ mouseSpeed: Math.max(0, idx - 1) })} hitSlop={10} style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: '#232327', alignItems: 'center', justifyContent: 'center' }}><Ionicons name="remove" size={24} color="#ddd" /></Pressable>
          <View style={{ alignItems: 'center', gap: 6 }}>
            <Text style={{ color: '#9a9aa2', fontSize: 13 }}>السرعة</Text>
            <View style={{ flexDirection: 'row', gap: 5 }}>
              {SPEEDS.map((_, i) => <View key={i} style={{ width: 22, height: 9, borderRadius: 5, backgroundColor: i <= idx ? '#5b4bd6' : '#2c2c33' }} />)}
            </View>
          </View>
          <Pressable onPress={() => set({ mouseSpeed: Math.min(SPEEDS.length - 1, idx + 1) })} hitSlop={10} style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: '#232327', alignItems: 'center', justifyContent: 'center' }}><Ionicons name="add" size={24} color="#ddd" /></Pressable>
        </View>
        {/* الماوس الحقيقي */}
        <Pressable onPress={() => setSetup(!setup)} style={{ marginTop: 22, paddingHorizontal: 18, paddingVertical: 10, borderRadius: 18, backgroundColor: '#5b4bd6' }}>
          <Text style={{ color: '#fff', fontSize: 15, fontWeight: '800' }}>{setup ? 'إخفاء' : 'إعداد الماوس الحقيقي (بلوتوث)'}</Text>
        </Pressable>
        {setup && (
          <View style={{ width: pad + 20, marginTop: 12, padding: 14, borderRadius: 18, backgroundColor: '#1b1b1f', gap: 8 }}>
            <Text style={{ color: '#d0d0d6', fontSize: 14, lineHeight: 24, textAlign: 'right' }}>
              1) اضغط «تفعيل»: يسجل الجوال كماوس ويتصل تلقائياً بالتلفزيون إذا كان مقترناً.{'\n'}
              2) إذا ما كان مقترناً: اضغط «بحث عن التلفزيون» واختره من القائمة ووافق على الطلب في التلفزيون.
            </Text>
            <Pressable onPress={enable} style={{ height: 46, borderRadius: 14, backgroundColor: '#2fbf71', alignItems: 'center', justifyContent: 'center' }}>
              <Text style={{ color: '#fff', fontSize: 16, fontWeight: '800' }}>تفعيل</Text>
            </Pressable>
            <Pressable onPress={scan} disabled={scanning} style={{ height: 46, borderRadius: 14, backgroundColor: scanning ? '#333' : '#2f6bff', alignItems: 'center', justifyContent: 'center' }}>
              <Text style={{ color: '#fff', fontSize: 16, fontWeight: '800' }}>{scanning ? 'جاري البحث…' : 'بحث عن التلفزيون'}</Text>
            </Pressable>
            {found.map((b) => (
              <Pressable key={'f' + b.address} onPress={() => pairAndConnect(b)} style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 12, height: 44, borderRadius: 12, backgroundColor: '#26262c' }}>
                <Text style={{ color: '#7fb0ff', fontSize: 14, fontWeight: '700' }}>اقتران واتصال</Text>
                <Text numberOfLines={1} style={{ color: '#fff', fontSize: 14, flexShrink: 1 }}>{b.name || b.address}</Text>
              </Pressable>
            ))}
            {bonded.length > 0 && <Text style={{ color: '#9a9aa2', fontSize: 13, textAlign: 'right', marginTop: 4 }}>الأجهزة المقترنة:</Text>}
            {bonded.map((b) => (
              <Pressable key={b.address} onPress={() => connect(b)} style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 12, height: 44, borderRadius: 12, backgroundColor: '#26262c' }}>
                <Text style={{ color: '#7fb0ff', fontSize: 14, fontWeight: '700' }}>اتصال</Text>
                <Text numberOfLines={1} style={{ color: '#fff', fontSize: 14, flexShrink: 1 }}>{b.name}</Text>
              </Pressable>
            ))}
          </View>
        )}
        {msg ? <Text style={{ color: '#f5a623', fontSize: 14, fontWeight: '700', textAlign: 'center', paddingHorizontal: 24, marginTop: 12 }}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
