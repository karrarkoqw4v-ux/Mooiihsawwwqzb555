import React, { useEffect, useRef, useState } from 'react';
import { Modal, Platform, Pressable, ScrollView, StatusBar, TextInput, View } from 'react-native';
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
];

export function TabBar({ active }: { active: 'home' | 'remote' | 'cApps' | 'settings' }) {
  const nav = useNav();
  const tabs: { id: any; icon: any; label: string }[] = [
    { id: 'home', icon: 'home', label: 'الرئيسية' },
    { id: 'remote', icon: 'radio-button-on', label: 'الريموت' },
    { id: 'cApps', icon: 'apps', label: 'التطبيقات' },
    { id: 'settings', icon: 'settings', label: 'الإعدادات' },
  ];
  return (
    <View style={{ position: 'absolute', left: 0, right: 0, bottom: 0, paddingBottom: Platform.OS === 'android' ? 10 : 22, paddingTop: 10, backgroundColor: 'rgba(255,255,255,0.94)', borderTopWidth: 1, borderTopColor: L.line, flexDirection: 'row-reverse', justifyContent: 'space-around' }}>
      {tabs.map((t) => {
        const on = t.id === active;
        return (
          <Pressable key={t.id} onPress={() => { if (!on) { if (t.id === 'home') nav.pop(); else if (active === 'home') nav.push(t.id); else nav.replace(t.id); } }} style={{ alignItems: 'center', width: 74 }}>
            <View style={{ width: 48, height: 40, borderRadius: 14, backgroundColor: on ? '#e3efff' : 'transparent', alignItems: 'center', justifyContent: 'center' }}>
              <Ionicons name={t.icon} size={24} color={on ? L.blue : '#9aa7b8'} />
            </View>
            <Text style={{ fontSize: 11.5, fontWeight: '700', color: on ? L.blue : '#9aa7b8' }}>{t.label}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

export default function ControlHome() {
  const nav = useNav();
  const devices = useStore((s) => s.devices);
  const activeId = useStore((s) => s.activeId);
  const conn = useStore((s) => s.conn);
  const addDevice = useStore((s) => s.addDevice);
  const pairingFor = useStore((s) => s.pairingFor);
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
      <LinearGradient colors={[L.top, L.bottom]} style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
      <ScrollView contentContainerStyle={{ paddingTop: TOP + 6, paddingHorizontal: 16, paddingBottom: 130 }} showsVerticalScrollIndicator={false}>
        {/* بطاقة البحث عن الجهاز */}
        <View style={{ backgroundColor: L.card, borderRadius: 28, padding: 18, overflow: 'hidden', shadowColor: '#7aa7dd', shadowOpacity: 0.25, shadowRadius: 18, shadowOffset: { width: 0, height: 8 }, elevation: 4 }}>
          <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <View style={{ marginTop: -10, marginRight: -8, height: 92 }}><Mark size={104} /></View>
            <View style={{ flexDirection: 'row', alignItems: 'center', gap: 6, backgroundColor: '#eaf3ff', borderRadius: 14, paddingHorizontal: 12, height: 38 }}>
              <Ionicons name="wifi" size={18} color={L.blue} />
              <Text style={{ color: L.blue, fontSize: 13, fontWeight: '800' }}>{ip && ip !== '0.0.0.0' ? ip : 'Wi-Fi'}</Text>
            </View>
          </View>
          <Pressable onPress={() => (connected ? nav.push('devices') : search())}>
            <Text style={{ color: L.ink, fontSize: 28, fontWeight: '800', textAlign: 'right', marginTop: -14 }} numberOfLines={1}>{title}</Text>
            {connected && <Text style={{ color: '#22a05a', fontSize: 13, fontWeight: '700', textAlign: 'right' }}>● متصل ويمكنك التحكم</Text>}
          </Pressable>
          {!connected && list.length > 0 && (
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ flexDirection: 'row-reverse', gap: 8, paddingTop: 10 }}>
              {list.map((d) => (
                <Pressable key={d.id} onPress={() => connect(d)} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 6, backgroundColor: '#eaf3ff', paddingHorizontal: 14, height: 38, borderRadius: 19 }}>
                  <Ionicons name="tv-outline" size={16} color={L.blue} />
                  <Text style={{ color: L.blue, fontSize: 13.5, fontWeight: '800' }}>{d.name}</Text>
                </Pressable>
              ))}
            </ScrollView>
          )}
          <View style={{ height: 1, backgroundColor: L.line, marginTop: 14 }} />
          <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-around', paddingTop: 12 }}>
            {[
              { i: 'scan-outline', t: 'بحث', f: search },
              { i: 'keypad-outline', t: 'عنوان IP', f: () => setManual(true) },
              { i: 'tv-outline', t: 'أجهزتي', f: () => nav.push('devices') },
              { i: 'construct-outline', t: 'أدوات', f: () => nav.push('tvTools') },
            ].map((b) => (
              <Pressable key={b.t} onPress={b.f} style={{ alignItems: 'center', width: 70 }}>
                <Ionicons name={b.i as any} size={25} color={L.blue} />
                <Text style={{ color: L.sub, fontSize: 11.5, marginTop: 2, fontWeight: '700' }}>{b.t}</Text>
              </Pressable>
            ))}
          </View>
        </View>

        {/* البث + ريموت */}
        <View style={{ flexDirection: 'row-reverse', gap: 12, marginTop: 14 }}>
          <Pressable onPress={() => say('البث: قريباً')} style={{ flex: 1 }}>
            <LinearGradient colors={L.cast} start={{ x: 1, y: 0 }} end={{ x: 0, y: 1 }} style={{ height: 100, borderRadius: 24, padding: 16, overflow: 'hidden' }}>
              <Text style={{ color: '#fff', fontSize: 25, fontWeight: '800', textAlign: 'right' }}>البث</Text>
              <Ionicons name="tv" size={64} color="rgba(255,255,255,0.35)" style={{ position: 'absolute', left: 14, bottom: 6 }} />
              <Ionicons name="phone-portrait" size={40} color="rgba(255,255,255,0.45)" style={{ position: 'absolute', left: 6, bottom: 4 }} />
              <View style={{ position: 'absolute', left: 14, top: 12, backgroundColor: 'rgba(255,255,255,0.28)', borderRadius: 10, paddingHorizontal: 8 }}><Text style={{ color: '#fff', fontSize: 11, fontWeight: '800' }}>قريباً</Text></View>
            </LinearGradient>
          </Pressable>
          <Pressable onPress={() => nav.push('remote')} style={{ flex: 1 }}>
            <LinearGradient colors={L.green} start={{ x: 1, y: 0 }} end={{ x: 0, y: 1 }} style={{ height: 100, borderRadius: 24, padding: 16, overflow: 'hidden' }}>
              <Text style={{ color: '#fff', fontSize: 25, fontWeight: '800', textAlign: 'right' }}>ريموت</Text>
              <Ionicons name="navigate-circle" size={74} color="rgba(255,255,255,0.4)" style={{ position: 'absolute', left: 10, bottom: 2 }} />
            </LinearGradient>
          </Pressable>
        </View>

        {/* شبكة الأدوات */}
        <View style={{ backgroundColor: L.card, borderRadius: 28, paddingVertical: 6, marginTop: 14, flexDirection: 'row-reverse', flexWrap: 'wrap', shadowColor: '#7aa7dd', shadowOpacity: 0.18, shadowRadius: 14, shadowOffset: { width: 0, height: 6 }, elevation: 3 }}>
          {GRID.map((g) => (
            <Pressable key={g.id} onPress={() => (g.soon ? say(g.label + ': قريباً') : nav.push(g.go as any))} style={{ width: '33.33%', alignItems: 'center', paddingVertical: 9 }}>
              <LinearGradient colors={g.c} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={{ width: 56, height: 56, borderRadius: 18, alignItems: 'center', justifyContent: 'center', opacity: g.soon ? 0.78 : 1 }}>
                <Ionicons name={g.icon} size={30} color="#fff" />
              </LinearGradient>
              <Text style={{ color: L.ink, fontSize: 15, fontWeight: '700', marginTop: 8 }}>{g.label}</Text>
              {g.soon && <Text style={{ color: L.sub, fontSize: 10.5, fontWeight: '700' }}>قريباً</Text>}
            </Pressable>
          ))}
        </View>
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
      <LinearGradient colors={[L.top, L.bottom]} style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
      <View style={{ paddingTop: TOP + 14, paddingHorizontal: 20, paddingBottom: 8, flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'space-between' }}>
        <Text style={{ color: L.ink, fontSize: 28, fontWeight: '800' }}>تطبيقات التلفزيون</Text>
        <Pressable onPress={() => nav.push('addApp')} style={{ width: 42, height: 42, borderRadius: 14, backgroundColor: '#fff', alignItems: 'center', justifyContent: 'center' }}>
          <Ionicons name="add" size={26} color={L.blue} />
        </Pressable>
      </View>
      {conn !== 'connected' && <Text style={{ color: '#c0562a', textAlign: 'right', paddingHorizontal: 22, fontSize: 13, fontWeight: '700' }}>غير متصل بتلفزيون. ارجع للرئيسية واختر جهازك.</Text>}
      <ScrollView contentContainerStyle={{ paddingHorizontal: 12, paddingTop: 10, paddingBottom: 130, flexDirection: 'row-reverse', flexWrap: 'wrap' }}>
        {apps.map((a) => (
          <Pressable key={a.id} onPress={() => { if (conn === 'connected') tv.launchApp(a.id); else { setToast('اتصل بتلفزيون أولاً'); setTimeout(() => setToast(''), 1800); } }} style={{ width: '25%', alignItems: 'center', paddingVertical: 12 }}>
            <AppLogo app={a} size={62} />
            <Text numberOfLines={1} style={{ color: L.ink, fontSize: 12.5, fontWeight: '700', marginTop: 6, maxWidth: 80, textAlign: 'center' }}>{a.name}</Text>
          </Pressable>
        ))}
      </ScrollView>
      {toast ? <Soon msg={toast} /> : null}
      <TabBar active="cApps" />
    </View>
  );
}
