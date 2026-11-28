import React, { useEffect, useState } from 'react';
import { ActivityIndicator, Pressable, ScrollView, Switch, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Text } from '../components/Text';
import { colors } from '../theme';
import { useNav } from '../nav';
import { Screen, SectionTitle } from './ui';
import { tv } from '../tv/manager';
import {
  AD_DNS, Pkg, adbAvailable, adbConnect, adbEnsure, adbHost, disablePkg, dnsOff, dnsOn, dnsStatus, enablePkg,
  listLaunchers, scanPackages, setLauncher, useAdb,
} from '../tv/adb';

// ===== إدارة التلفزيون: منع الإعلانات / تغيير الواجهة / الاتصال المباشر =====
// كل شي يمر عبر اتصال ADB مباشر بين الجوال والتلفزيون (نفس الشبكة). ما في سيرفر وسيط.

const Card = ({ icon, title, desc, onPress }: { icon: any; title: string; desc: string; onPress: () => void }) => (
  <Pressable onPress={onPress} style={({ pressed }) => ({ marginHorizontal: 18, marginTop: 12, padding: 16, borderRadius: 18, backgroundColor: pressed ? '#2a2a30' : colors.surface, flexDirection: 'row-reverse', gap: 14, alignItems: 'center' })}>
    <View style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: '#5b4bd62a', alignItems: 'center', justifyContent: 'center' }}><Ionicons name={icon} size={24} color="#8f84ff" /></View>
    <View style={{ flex: 1 }}>
      <Text style={{ color: '#fff', fontSize: 19, fontWeight: '800', textAlign: 'right' }}>{title}</Text>
      <Text style={{ color: '#b4b4bc', fontSize: 14, textAlign: 'right', marginTop: 3, lineHeight: 21 }}>{desc}</Text>
    </View>
    <Ionicons name="chevron-back" size={20} color={colors.sub} />
  </Pressable>
);

const Btn = ({ label, onPress, color = '#5b4bd6', disabled }: { label: string; onPress: () => void; color?: string; disabled?: boolean }) => (
  <Pressable disabled={disabled} onPress={onPress} style={({ pressed }) => ({ paddingHorizontal: 18, height: 44, borderRadius: 14, backgroundColor: disabled ? '#333' : color, opacity: pressed ? 0.8 : 1, alignItems: 'center', justifyContent: 'center' })}>
    <Text style={{ color: '#fff', fontSize: 16, fontWeight: '800' }}>{label}</Text>
  </Pressable>
);

const Note = ({ children, c = '#b4b4bc' }: { children: string; c?: string }) => (
  <Text style={{ color: c, fontSize: 14.5, lineHeight: 23, textAlign: 'right', paddingHorizontal: 22, marginTop: 8 }}>{children}</Text>
);

export function TvToolsHome() {
  const nav = useNav();
  return (
    <Screen title="منع الإعلانات وإدارة التلفزيون">
      <Note>هذي الأدوات تتحكم بإعدادات التلفزيون نفسه عبر اتصال مباشر (ADB) بنفس شبكة الواي فاي. تحتاج تفعيل «تصحيح الأخطاء» من خيارات المطور في التلفزيون.</Note>
      <Card icon="shield-checkmark" title="إعلانات التلفزيون" desc="حجب الإعلانات بـDNS، وتعطيل تطبيقات الإعلانات والتوصيات." onPress={() => nav.push('tvAds')} />
      <Card icon="color-palette" title="تغيير تصميم واجهة التلفزيون" desc="اختيار واجهة (Launcher) ثانية للشاشة الرئيسية في التلفزيون." onPress={() => nav.push('tvLauncher')} />
      <Card icon="link" title="ربط التلفزيون (اتصال مباشر)" desc="معلومات الشاشة، وحالة الاتصال، وخطوات التفعيل." onPress={() => nav.push('tvLink')} />
    </Screen>
  );
}

// ---------- الاتصال المباشر ----------
export function TvLinkScreen() {
  const { status, error, info } = useAdb();
  const host = adbHost();
  return (
    <Screen title="ربط التلفزيون">
      <SectionTitle>الحالة</SectionTitle>
      <View style={{ marginHorizontal: 18, padding: 16, borderRadius: 18, backgroundColor: colors.surface, gap: 6 }}>
        <Text style={{ color: status === 'ready' ? colors.green : '#f5a623', fontSize: 18, fontWeight: '800', textAlign: 'right' }}>
          {status === 'ready' ? '● متصل مباشرة' : status === 'connecting' ? '● جاري الاتصال… (وافق على التلفزيون)' : status === 'error' ? '● تعذر الاتصال' : '● غير متصل'}
        </Text>
        <Text style={{ color: '#d0d0d6', fontSize: 15, textAlign: 'right' }}>العنوان: {host || 'لا يوجد تلفزيون مختار'}</Text>
        {info && <Text style={{ color: '#d0d0d6', fontSize: 15, textAlign: 'right' }}>الجهاز: {info.brand} {info.model} · أندرويد {info.android}</Text>}
        {status === 'error' && <Text style={{ color: '#ff8a80', fontSize: 14, textAlign: 'right', lineHeight: 22 }}>{error}</Text>}
        {status === 'connecting' && <ActivityIndicator color="#fff" style={{ marginTop: 6 }} />}
      </View>
      <View style={{ marginHorizontal: 18, marginTop: 12, flexDirection: 'row-reverse', gap: 10 }}>
        <Btn label={status === 'ready' ? 'إعادة الاتصال' : 'اتصال'} onPress={adbConnect} disabled={!adbAvailable || status === 'connecting'} />
      </View>
      <SectionTitle>طريقة التفعيل على التلفزيون</SectionTitle>
      <Note>{'1) الإعدادات ← حول (About) ← اضغط على «رقم البناء» 7 مرات لتفعيل خيارات المطور.\n2) خيارات المطور ← فعّل «تصحيح أخطاء USB» (أو «تصحيح الشبكة / ADB»).\n3) اضغط «اتصال» هنا، وعلى التلفزيون اضغط «السماح» (ويفضّل «السماح دائماً» حتى ما يسألك مرة ثانية).'}</Note>
      <SectionTitle>عن «الكلاود»</SectionTitle>
      <Note c="#f5c26b">{'الاتصال مباشر بين جوالك والتلفزيون داخل نفس الشبكة. ما في سيرفر كلاود وسيط، ولا يقدر أي مساعد خارجي (مثل Claude) يصل للتلفزيون من بعيد. إذا تبي تتحكم وانت خارج البيت، يحتاج سيرفر وسيط تستضيفه أنت، وهذا مو موجود بالتطبيق حالياً.'}</Note>
    </Screen>
  );
}

// ---------- منع الإعلانات ----------
export function TvAdsScreen() {
  const { status } = useAdb();
  const [dns, setDns] = useState<boolean | null>(null);
  const [busy, setBusy] = useState('');
  const [msg, setMsg] = useState('');
  const [pk, setPk] = useState<Pkg[] | null>(null);
  const run = async (label: string, f: () => Promise<void>) => {
    setBusy(label); setMsg('');
    try { if (!(await adbEnsure())) { setMsg('ما اتصل بالتلفزيون. افتح «ربط التلفزيون» وتأكد من التفعيل.'); return; } await f(); }
    catch (e: any) { setMsg('صار خطأ: ' + String(e?.message ?? e)); }
    finally { setBusy(''); }
  };
  useEffect(() => { if (status === 'ready') dnsStatus().then((s) => setDns(s.on)).catch(() => {}); }, [status]);

  const toggleDns = (on: boolean) => run('dns', async () => {
    await (on ? dnsOn() : dnsOff());
    const s = await dnsStatus(); setDns(s.on);
    setMsg(on ? 'تم تفعيل حجب الإعلانات (DNS). ممكن تحتاج تعيد تشغيل التطبيقات.' : 'تم إيقاف حجب DNS.');
  });
  const scan = () => run('scan', async () => { setPk(await scanPackages()); });
  const flip = (p: Pkg) => run('pkg:' + p.name, async () => {
    const out = await (p.disabled ? enablePkg(p.name) : disablePkg(p.name));
    setPk((cur) => cur && cur.map((x) => (x.name === p.name ? { ...x, disabled: !p.disabled } : x)));
    setMsg(out.trim() || 'تم');
  });

  return (
    <Screen title="إعلانات التلفزيون">
      <SectionTitle>حجب الإعلانات (DNS)</SectionTitle>
      <View style={{ marginHorizontal: 18, padding: 16, borderRadius: 18, backgroundColor: colors.surface }}>
        <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 12 }}>
          <View style={{ flex: 1 }}>
            <Text style={{ color: '#fff', fontSize: 18, fontWeight: '800', textAlign: 'right' }}>حجب الإعلانات لكل التطبيقات</Text>
            <Text style={{ color: '#b4b4bc', fontSize: 14, textAlign: 'right', marginTop: 4, lineHeight: 21 }}>يحوّل DNS الخاص في التلفزيون إلى {AD_DNS} اللي يحجب نطاقات الإعلانات والتتبع.</Text>
          </View>
          {busy === 'dns' ? <ActivityIndicator color="#fff" /> : <Switch value={!!dns} onValueChange={toggleDns} trackColor={{ true: colors.green, false: '#444' }} thumbColor="#fff" />}
        </View>
      </View>
      <Note c="#8a8a94">ملاحظة: هذا يحجب أغلب إعلانات الواجهة والتطبيقات، لكنه ما يحجب إعلانات الفيديو داخل يوتيوب أو التطبيقات اللي تعرض إعلاناتها من نفس سيرفر المحتوى.</Note>

      <SectionTitle>تطبيقات الإعلانات والتوصيات</SectionTitle>
      <View style={{ marginHorizontal: 18, flexDirection: 'row-reverse', gap: 10, alignItems: 'center' }}>
        <Btn label={pk ? 'إعادة الفحص' : 'فحص التطبيقات'} onPress={scan} disabled={busy === 'scan'} />
        {busy === 'scan' && <ActivityIndicator color="#fff" />}
      </View>
      <Note c="#f5c26b">{'تحذير: تعطيل تطبيقات النظام قد يخرّب واجهة التلفزيون. عطّل فقط التطبيقات اللي تعرفها، وتقدر ترجعها بزر «تفعيل».'}</Note>
      {pk && pk.length === 0 && <Note>ما لقيت تطبيقات مشبوهة.</Note>}
      {pk?.map((p) => (
        <View key={p.name} style={{ marginHorizontal: 18, marginTop: 8, padding: 12, borderRadius: 14, backgroundColor: colors.surface, flexDirection: 'row-reverse', alignItems: 'center', gap: 10 }}>
          <View style={{ flex: 1 }}>
            <Text numberOfLines={1} style={{ color: '#fff', fontSize: 14.5, textAlign: 'right' }}>{p.name}</Text>
            <Text style={{ color: p.suspect ? '#f5a623' : '#8a8a94', fontSize: 12, textAlign: 'right' }}>{p.suspect ? 'اسمه مشبوه (إعلانات/توصيات)' : p.disabled ? 'معطّل' : 'تطبيق مثبّت'}</Text>
          </View>
          {busy === 'pkg:' + p.name ? <ActivityIndicator color="#fff" /> : <Btn label={p.disabled ? 'تفعيل' : 'تعطيل'} color={p.disabled ? '#2fbf71' : '#c0392b'} onPress={() => flip(p)} />}
        </View>
      ))}
      {msg ? <Note c="#f5a623">{msg}</Note> : null}
    </Screen>
  );
}

// ---------- واجهة التلفزيون ----------
const SUGGEST = [
  { name: 'Projectivy Launcher', pkg: 'com.spocky.projengmenu' },
  { name: 'FLauncher', pkg: 'me.efesser.flauncher' },
];

export function TvLauncherScreen() {
  const [list, setList] = useState<string[] | null>(null);
  const [cur, setCur] = useState('');
  const [busy, setBusy] = useState('');
  const [msg, setMsg] = useState('');
  const load = async () => {
    setBusy('load'); setMsg('');
    try {
      if (!(await adbEnsure())) { setMsg('ما اتصل بالتلفزيون. افتح «ربط التلفزيون» وتأكد من التفعيل.'); return; }
      const r = await listLaunchers(); setList(r.list); setCur(r.current);
    } catch (e: any) { setMsg('صار خطأ: ' + String(e?.message ?? e)); } finally { setBusy(''); }
  };
  const apply = async (c: string) => {
    setBusy(c); setMsg('');
    try { const o = await setLauncher(c); setCur(c); setMsg(o.trim() || 'تم تغيير الواجهة. اضغط زر Home في التلفزيون.'); }
    catch (e: any) { setMsg('صار خطأ: ' + String(e?.message ?? e)); } finally { setBusy(''); }
  };
  return (
    <Screen title="واجهة التلفزيون">
      <Note>اختر الواجهة (Launcher) اللي تطلع عند الضغط على Home في التلفزيون. لازم تكون مثبتة على التلفزيون.</Note>
      <View style={{ marginHorizontal: 18, marginTop: 10, flexDirection: 'row-reverse', gap: 10, alignItems: 'center' }}>
        <Btn label={list ? 'تحديث القائمة' : 'عرض الواجهات المثبتة'} onPress={load} disabled={busy === 'load'} />
        {busy === 'load' && <ActivityIndicator color="#fff" />}
      </View>
      {list?.length === 0 && <Note>ما لقيت واجهات.</Note>}
      {list?.map((c) => (
        <View key={c} style={{ marginHorizontal: 18, marginTop: 8, padding: 12, borderRadius: 14, backgroundColor: colors.surface, flexDirection: 'row-reverse', alignItems: 'center', gap: 10 }}>
          <View style={{ flex: 1 }}>
            <Text numberOfLines={1} style={{ color: '#fff', fontSize: 14.5, textAlign: 'right' }}>{c.split('/')[0]}</Text>
            {c === cur && <Text style={{ color: colors.green, fontSize: 12, textAlign: 'right' }}>● الواجهة الحالية</Text>}
          </View>
          {busy === c ? <ActivityIndicator color="#fff" /> : c !== cur && <Btn label="تعيين" onPress={() => apply(c)} />}
        </View>
      ))}
      <SectionTitle>واجهات مقترحة (تثبيتها من متجر التلفزيون)</SectionTitle>
      {SUGGEST.map((s) => (
        <View key={s.pkg} style={{ marginHorizontal: 18, marginTop: 8, padding: 12, borderRadius: 14, backgroundColor: colors.surface, flexDirection: 'row-reverse', alignItems: 'center', gap: 10 }}>
          <Text style={{ color: '#fff', fontSize: 16, fontWeight: '700', flex: 1, textAlign: 'right' }}>{s.name}</Text>
          <Btn label="افتح المتجر" color="#2f6bff" onPress={() => tv.openStore(s.pkg)} />
        </View>
      ))}
      <Note c="#8a8a94">بعد التثبيت اضغط «تحديث القائمة» ثم «تعيين». للرجوع للواجهة الأصلية اختر الواجهة الأولى (غالباً com.google.android.tvlauncher).</Note>
      {msg ? <Note c="#f5a623">{msg}</Note> : null}
    </Screen>
  );
}
