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
  Night, getDesign, installSystemFlow, initialSteps, Step, setSystemHome, listLaunchers, resetDesign, scanPackages, setAnim, setDensity, setFont, setLauncher, setNight, useAdb,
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
      <Card icon="brush" title="تغيير تصميم النظام والتطبيقات" desc="الوضع الداكن، حجم الخط، حجم الواجهة كلها، وسرعة الحركات." onPress={() => nav.push('tvDesign')} />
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
  const [steps, setSteps] = useState<Step[]>([]);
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
      <SectionTitle>TV Raymond System</SectionTitle>
      <Note>ينزّل الواجهة على الجوال ثم يثبتها على التلفزيون عبر ADB ويمنحها صلاحيات الإعدادات.</Note>
      <View style={{ marginHorizontal: 18, marginTop: 10, flexDirection: 'row-reverse', gap: 10, alignItems: 'center' }}>
        <Btn label="تثبيت على التلفزيون" color="#2fbf71" disabled={!!busy} onPress={async () => {
          setBusy('inst'); setMsg(''); setSteps(initialSteps());
          try { await installSystemFlow(setSteps); setMsg('تم التثبيت بنجاح. اضغط «جعلها الواجهة» ثم Home في التلفزيون.'); }
          catch (e: any) { setMsg('توقف التثبيت: ' + String(e?.message ?? e)); } finally { setBusy(''); }
        }} />
        <Btn label="جعلها الواجهة" disabled={!!busy} onPress={async () => {
          setBusy('home'); setMsg('');
          try { const o = await setSystemHome(); setMsg(o.trim() || 'تم. اضغط Home في التلفزيون.'); }
          catch (e: any) { setMsg('صار خطأ: ' + String(e?.message ?? e)); } finally { setBusy(''); }
        }} />
        {(busy === 'inst' || busy === 'home') && <ActivityIndicator color="#fff" />}
      </View>
      {steps.length > 0 && (
        <View style={{ marginHorizontal: 18, marginTop: 12, padding: 14, borderRadius: 16, backgroundColor: colors.surface, gap: 10 }}>
          {steps.map((st) => (
            <View key={st.id}>
              <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 10 }}>
                {st.state === 'run' ? <ActivityIndicator color="#8f84ff" size="small" />
                  : <Ionicons name={st.state === 'ok' ? 'checkmark-circle' : st.state === 'err' ? 'close-circle' : 'ellipse-outline'} size={22} color={st.state === 'ok' ? colors.green : st.state === 'err' ? '#ff5a4f' : '#666'} />}
                <Text style={{ flex: 1, textAlign: 'right', color: st.state === 'wait' ? '#777' : '#fff', fontSize: 15, fontWeight: '700' }}>{st.label}{st.pct != null && st.state === 'run' ? `  ${st.pct}%` : ''}</Text>
              </View>
              {st.pct != null && st.state === 'run' && (
                <View style={{ height: 6, borderRadius: 3, backgroundColor: '#2a2a30', marginTop: 6, overflow: 'hidden' }}>
                  <View style={{ height: 6, width: `${st.pct}%`, backgroundColor: '#8f84ff' }} />
                </View>
              )}
              {st.note ? <Text style={{ color: st.state === 'err' ? '#ff8a80' : '#f5a623', fontSize: 13, textAlign: 'right', marginTop: 4, lineHeight: 20 }}>{st.note}</Text> : null}
            </View>
          ))}
        </View>
      )}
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

// ---------- تصميم النظام والتطبيقات ----------
const Chips = ({ items, active, onPick, busy }: { items: { id: string; label: string }[]; active: string; onPick: (id: string) => void; busy?: boolean }) => (
  <View style={{ flexDirection: 'row-reverse', flexWrap: 'wrap', gap: 8, paddingHorizontal: 18, marginTop: 8 }}>
    {items.map((i) => (
      <Pressable key={i.id} disabled={busy} onPress={() => onPick(i.id)} style={{ paddingHorizontal: 16, height: 40, borderRadius: 20, backgroundColor: active === i.id ? '#5b4bd6' : '#26262c', alignItems: 'center', justifyContent: 'center', opacity: busy ? 0.6 : 1 }}>
        <Text style={{ color: '#fff', fontSize: 15, fontWeight: '700' }}>{i.label}</Text>
      </Pressable>
    ))}
  </View>
);

export function TvDesignScreen() {
  const { status } = useAdb();
  const [d, setD] = useState<{ night: string; font: string; phys: number; density: number; anim: string } | null>(null);
  const [busy, setBusy] = useState('');
  const [msg, setMsg] = useState('');
  const load = async () => { try { if (await adbEnsure()) setD(await getDesign()); else setMsg('ما اتصل بالتلفزيون. افتح «ربط التلفزيون» وتأكد من التفعيل.'); } catch (e: any) { setMsg('صار خطأ: ' + String(e?.message ?? e)); } };
  useEffect(() => { if (status === 'ready') load(); }, [status]);
  const act = async (label: string, f: () => Promise<any>) => {
    setBusy(label); setMsg('');
    try { if (!(await adbEnsure())) { setMsg('ما اتصل بالتلفزيون.'); return; } await f(); setD(await getDesign()); setMsg('تم التطبيق على التلفزيون.'); }
    catch (e: any) { setMsg('صار خطأ: ' + String(e?.message ?? e)); } finally { setBusy(''); }
  };
  const fonts = [0.85, 1.0, 1.15, 1.3, 1.5];
  const dens = [0.8, 0.9, 1.0, 1.1, 1.25];
  const anims = [{ id: '0', label: 'بدون' }, { id: '0.5', label: 'سريعة' }, { id: '1', label: 'عادية' }, { id: '1.5', label: 'بطيئة' }];
  const fontNow = d ? String(Number(d.font)) : '';
  const denRatio = d && d.phys ? (d.density / d.phys).toFixed(2) : '';
  return (
    <Screen title="تصميم النظام والتطبيقات">
      <Note>هذي الإعدادات تغيّر النظام كله في التلفزيون، وكل التطبيقات تتبعها. ما أقدر أعيد رسم تصميم التطبيقات نفسها أو أغيّر أسماءها، لكن تقدر تغيّر الوضع والحجم والخط والحركات.</Note>
      <View style={{ marginHorizontal: 18, marginTop: 10, flexDirection: 'row-reverse', gap: 10, alignItems: 'center' }}>
        <Btn label={d ? 'تحديث القراءة' : 'قراءة إعدادات التلفزيون'} onPress={() => act('load', async () => {})} disabled={!!busy} />
        {busy && <ActivityIndicator color="#fff" />}
      </View>

      <SectionTitle>الوضع (فاتح / داكن)</SectionTitle>
      <Chips busy={!!busy || !d} active={d?.night.includes('yes') ? 'yes' : d?.night.includes('no') ? 'no' : 'auto'} onPick={(id) => act('night', () => setNight(id as Night))}
        items={[{ id: 'yes', label: 'داكن' }, { id: 'no', label: 'فاتح' }, { id: 'auto', label: 'تلقائي' }]} />

      <SectionTitle>حجم الخط</SectionTitle>
      <Chips busy={!!busy || !d} active={fontNow} onPick={(id) => act('font', () => setFont(Number(id)))}
        items={fonts.map((f) => ({ id: String(f), label: f === 1 ? 'عادي' : `${f}×` }))} />

      <SectionTitle>حجم عناصر النظام (كل الواجهة)</SectionTitle>
      <Chips busy={!!busy || !d || !d.phys} active={denRatio ? (Number(denRatio) === 1 ? '1' : String(Number(denRatio))) : ''} onPick={(id) => act('den', () => setDensity(id === '1' ? null : Math.round((d?.phys ?? 320) * Number(id))))}
        items={dens.map((x) => ({ id: String(x), label: x === 1 ? 'الأصلي' : `${x}×` }))} />
      <Note c="#8a8a94">أرقام أقل = عناصر أصغر وتتسع أكثر. أرقام أكثر = أكبر.</Note>

      <SectionTitle>سرعة الحركات والانتقالات</SectionTitle>
      <Chips busy={!!busy || !d} active={d ? String(Number(d.anim)) : ''} onPick={(id) => act('anim', () => setAnim(Number(id)))} items={anims} />

      <View style={{ marginHorizontal: 18, marginTop: 22 }}>
        <Btn label="رجوع كل شي للافتراضي" color="#c0392b" onPress={() => act('reset', resetDesign)} disabled={!!busy} />
      </View>
      {msg ? <Note c="#f5a623">{msg}</Note> : null}
    </Screen>
  );
}
