import React, { useEffect, useRef, useState } from 'react';
import { ActivityIndicator, Animated, Easing, Pressable, ScrollView, TextInput, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { Btn, C, Card, Row, Screen, T } from './ui';
import { Found, NetDev, Step, TvInfo, connectAndRead, guessForeign, initialSteps, installSystem, rollback, scan, scanNetwork, emergencyRestore } from './flow';
import { Saved, clearSaved, saveSaved } from './store';
import { NetResult, runNetTest } from './nettest';

// ===== 1) البحث: زر كبير + بحث تلقائي عن الشاشات في الشبكة =====
export function ScanScreen({ onPick, saved, onRollback, onNet, onRescue, onSpeed }: { onPick: (f: Found) => void; saved: Saved | null; onRollback: () => void; onNet: () => void; onRescue: () => void; onSpeed: () => void }) {
  const [list, setList] = useState<Found[]>([]);
  const [busy, setBusy] = useState(false);
  const [manual, setManual] = useState('');
  const dead = useRef(false);
  const run = () => {
    if (busy) return;
    setBusy(true); setList([]);
    scan((f) => setList((l) => (l.some((x) => x.host === f.host) ? l.map((x) => (x.host === f.host ? { ...x, ...f } : x)) : [...l, f])), () => dead.current)
      .finally(() => !dead.current && setBusy(false));
  };
  useEffect(() => { dead.current = false; run(); return () => { dead.current = true; }; }, []);
  const spin = useRef(new Animated.Value(0)).current;
  useEffect(() => { if (!busy) return; const a = Animated.loop(Animated.timing(spin, { toValue: 1, duration: 1100, easing: Easing.linear, useNativeDriver: true })); a.start(); return () => a.stop(); }, [busy]);
  return (
    <Screen title="تثبيت نظام التلفزيون" sub="ابحث عن الشاشة في نفس الشبكة ثم اضغط عليها">
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16, paddingBottom: 60 }}>
        <Btn label={busy ? 'جارٍ البحث عن الشاشات…' : 'بحث عن الشاشة'} icon="search" onPress={run} busy={false} />
        {busy && <View style={{ alignItems: 'center' }}><Animated.View style={{ transform: [{ rotate: spin.interpolate({ inputRange: [0, 1], outputRange: ['0deg', '360deg'] }) }] }}><Ionicons name="sync" size={30} color={C.sub} /></Animated.View></View>}
        <Btn label="فحص سرعة الشبكة وسبب الضعف" icon="speedometer" ghost onPress={onSpeed} />
        <Btn label="الشبكة والكمبيوتر" icon="desktop" ghost onPress={onNet} />
        <Btn label="استعادة طارئة للواجهة الأصلية" icon="medkit" ghost color={C.orange} onPress={onRescue} />
        {list.map((f) => (
          <Pressable key={f.host} onPress={() => onPick(f)} style={({ pressed }) => ({ transform: [{ scale: pressed ? 0.98 : 1 }] })}>
            <Card style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 16 }}>
              <View style={{ width: 62, height: 62, borderRadius: 18, backgroundColor: C.blue, alignItems: 'center', justifyContent: 'center' }}><Ionicons name="tv" size={34} color="#fff" /></View>
              <View style={{ flex: 1 }}>
                <T style={{ fontSize: 24, fontWeight: '800' }}>{f.name || 'تلفزيون'}</T>
                <T style={{ fontSize: 19, color: C.sub }} selectable>{f.host}</T>
                <T style={{ fontSize: 16, color: f.adb ? C.green : C.orange }}>{f.adb ? 'جاهز للتثبيت (ADB مفتوح)' : 'تحكم Android TV فقط · فعّل تصحيح USB'}</T>
              </View>
              <Ionicons name="chevron-back" size={26} color={C.sub} />
            </Card>
          </Pressable>
        ))}
        {!busy && list.length === 0 && (
          <Card><T style={{ fontSize: 19 }}>لم أجد شاشة. تأكد أن الجوال والتلفزيون على نفس الشبكة، وأن «تصحيح USB» مفعّل في خيارات المطوّر. أو اكتب العنوان:</T>
            <View style={{ flexDirection: 'row-reverse', gap: 10, marginTop: 12 }}>
              <TextInput value={manual} onChangeText={setManual} placeholder="192.168.1.20" placeholderTextColor="#888" keyboardType="numbers-and-punctuation" style={{ flex: 1, height: 56, borderRadius: 16, backgroundColor: C.glass, color: '#fff', fontSize: 20, paddingHorizontal: 16, textAlign: 'center' }} />
              <View style={{ width: 120 }}><Btn label="اختيار" onPress={() => /^\d{1,3}(\.\d{1,3}){3}$/.test(manual.trim()) && onPick({ host: manual.trim(), adb: true, atv: false })} /></View>
            </View></Card>
        )}
        {saved && <Card style={{ borderColor: C.orange }}>
          <T style={{ fontSize: 19, fontWeight: '700' }}>النظام الجديد مثبّت على {saved.model} ({saved.host})</T>
          <View style={{ marginTop: 12 }}><Btn label="الرجوع للنظام القديم" icon="arrow-undo" color={C.orange} onPress={onRollback} /></View>
        </Card>}
      </ScrollView>
    </Screen>
  );
}

// ===== 2) تفاصيل الشاشة: الشبكة والعنوان والنوع ← حفظ ومتابعة =====
export function DetailsScreen({ f, onBack, onNext }: { f: Found; onBack: () => void; onNext: (i: TvInfo) => void }) {
  const [info, setInfo] = useState<TvInfo | null>(null);
  const [err, setErr] = useState('');
  const [foreign, setForeign] = useState(false);
  const go = () => {
    setErr(''); setInfo(null);
    connectAndRead(f.host).then((i) => { setInfo(i); setForeign(guessForeign(i.brand)); }).catch((e) => setErr(/refused|REFUSED/i.test(String(e?.message ?? e)) ? 'التلفزيون رفض الاتصال. فعّل «تصحيح USB» (و«ADB عبر الشبكة» إن وُجد) من خيارات المطوّر.' : /TIMEOUT|timed/i.test(String(e?.message ?? e)) ? 'لم تضغط «السماح» على التلفزيون خلال دقيقة. أعد المحاولة.' : String(e?.message ?? e)));
  };
  useEffect(go, []);
  const bad = info && info.sdk > 0 && info.sdk < 21;
  return (
    <Screen title="تفاصيل الشاشة" sub={f.name || f.host} onBack={onBack}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16, paddingBottom: 60 }}>
        {!info && !err && <Card style={{ alignItems: 'center', gap: 14, paddingVertical: 34 }}><ActivityIndicator size="large" color="#fff" /><T style={{ fontSize: 21, textAlign: 'center' }}>جارٍ الاتصال بالشاشة…</T><T style={{ fontSize: 17, color: C.sub, textAlign: 'center' }}>إن ظهرت على التلفزيون نافذة «السماح بتصحيح USB؟» اختر «السماح دائماً».</T></Card>}
        {err ? <Card style={{ borderColor: C.red }}><T style={{ fontSize: 19, color: '#ff8a80' }}>{err}</T><View style={{ marginTop: 12 }}><Btn label="إعادة المحاولة" icon="refresh" onPress={go} /></View></Card> : null}
        {info && <>
          <Card>
            <T style={{ fontSize: 22, fontWeight: '800', marginBottom: 6 }}>الشبكة</T>
            <Row k="اسم الشبكة" v={info.ssid} />
            <Row k="عنوان الشاشة" v={info.host} />
          </Card>
          <Card>
            <T style={{ fontSize: 22, fontWeight: '800', marginBottom: 6 }}>الشاشة (حسب الاتصال)</T>
            <Row k="الشركة" v={info.brand} /><Row k="الطراز" v={info.model} /><Row k="أندرويد" v={info.android} />
            <T style={{ fontSize: 19, marginTop: 14, marginBottom: 8 }}>نوع الشاشة</T>
            <View style={{ flexDirection: 'row-reverse', gap: 10 }}>
              {[['عراقي / محلي', false], ['أجنبي', true]].map(([l, v]) => (
                <Pressable key={String(l)} onPress={() => setForeign(v as boolean)} style={{ flex: 1, height: 58, borderRadius: 29, backgroundColor: foreign === v ? C.blue : C.glass, alignItems: 'center', justifyContent: 'center' }}>
                  <T style={{ fontSize: 20, fontWeight: '800', textAlign: 'center' }}>{l as string}</T>
                </Pressable>))}
            </View>
            <T style={{ fontSize: 15, color: C.sub, marginTop: 8 }}>اختير تلقائياً من الشركة ({info.brand}) ويمكنك تغييره.</T>
          </Card>
          {bad ? <Card style={{ borderColor: C.red }}><T style={{ fontSize: 18, color: '#ff8a80' }}>هذا التلفزيون أقدم من أندرويد 5 ولا يدعم النظام الجديد.</T></Card> : null}
          <Btn label="حفظ ومتابعة" icon="checkmark-circle" disabled={!!bad} onPress={() => onNext(info)} />
        </>}
      </ScrollView>
    </Screen>
  );
}

// ===== 3) الزر الثالث: تثبيت مباشر =====
export function ReadyScreen({ info, onBack, onInstall }: { info: TvInfo; onBack: () => void; onInstall: () => void }) {
  return (
    <Screen title="جاهز للتثبيت" sub={`${info.brand} ${info.model} · ${info.host}`} onBack={onBack}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16 }}>
        <Card>
          <T style={{ fontSize: 22, fontWeight: '800' }}>ماذا سيحدث؟</T>
          {['يُثبَّت نظام واجهة كامل على التلفزيون (وليس تطبيقاً عادياً)', 'يُعيَّن نظاماً رئيسياً بدل القديم، وبإعداداته الجديدة بدل إعدادات النظام القديم', 'يبدأ النظام الجديد فوراً على الشاشة (بدون إعادة تشغيل)', 'لا يرجع النظام القديم إلا إذا ضغطت «الرجوع للنظام القديم» من هذا التطبيق'].map((x, i) => (
            <View key={i} style={{ flexDirection: 'row-reverse', gap: 10, marginTop: 12, alignItems: 'flex-start' }}><Ionicons name="checkmark-circle" size={26} color={C.green} /><T style={{ flex: 1, fontSize: 19 }}>{x}</T></View>))}
        </Card>
        <Card style={{ borderColor: C.orange }}><T style={{ fontSize: 16, color: C.sub }}>ملاحظة: هذا لا يستبدل نظام أندرويد نفسه (النواة)، بل يثبّت الواجهة والنظام الذي نبنيه فوقه. وشاشة الإقلاع الأولى للشركة تبقى كما هي.</T></Card>
        <Btn label="تثبيت مباشر" icon="download" color={C.green} onPress={onInstall} />
      </ScrollView>
    </Screen>
  );
}

// ===== 4) التثبيت: خطوات وشريط تقدم =====
export function ProgressScreen({ info, onDone, onBack }: { info: TvInfo; onDone: () => void; onBack: () => void }) {
  const [steps, setSteps] = useState<Step[]>(initialSteps());
  const [err, setErr] = useState('');
  const started = useRef(false);
  const run = () => { setErr(''); installSystem(info, setSteps).then(async (r) => { await saveSaved({ host: info.host, model: `${info.brand} ${info.model}`, oldHome: info.oldHome, disabled: r.disabled, at: Date.now() }); setTimeout(onDone, 2500); }).catch((e) => setErr(String(e?.message ?? e))); };
  useEffect(() => { if (started.current) return; started.current = true; run(); }, []);
  const done = steps.filter((s) => s.state === 'ok').length;
  const cur = steps.find((s) => s.state === 'run');
  const overall = Math.round(((done + (cur?.pct != null ? cur.pct / 100 : 0)) / steps.length) * 100);
  return (
    <Screen title="جاري التثبيت" sub={`${overall}%`} onBack={err ? onBack : undefined}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16 }}>
        <View style={{ height: 14, borderRadius: 7, backgroundColor: C.glass, overflow: 'hidden' }}><View style={{ height: 14, width: `${overall}%`, backgroundColor: err ? C.red : C.green, borderRadius: 7 }} /></View>
        <Card style={{ gap: 14 }}>
          {steps.map((s) => (
            <View key={s.id}>
              <View style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 12 }}>
                {s.state === 'run' ? <ActivityIndicator color="#fff" /> : <Ionicons name={s.state === 'ok' ? 'checkmark-circle' : s.state === 'err' ? 'close-circle' : 'ellipse-outline'} size={28} color={s.state === 'ok' ? C.green : s.state === 'err' ? C.red : '#666'} />}
                <T style={{ flex: 1, fontSize: 20, color: s.state === 'wait' ? '#777' : '#fff' }}>{s.label}{s.pct != null && s.state === 'run' ? `  ${s.pct}%` : ''}</T>
              </View>
              {s.pct != null && s.state === 'run' && <View style={{ height: 8, borderRadius: 4, backgroundColor: C.glass, marginTop: 8, overflow: 'hidden' }}><View style={{ height: 8, width: `${s.pct}%`, backgroundColor: C.blue }} /></View>}
              {s.note ? <T style={{ fontSize: 16, color: s.state === 'err' ? '#ff8a80' : C.orange, marginTop: 4 }}>{s.note}</T> : null}
            </View>))}
        </Card>
        {err ? <Btn label="إعادة المحاولة" icon="refresh" onPress={() => { setSteps(initialSteps()); run(); }} /> : null}
      </ScrollView>
    </Screen>
  );
}

export function DoneScreen({ onRollback, onClose }: { onRollback: () => void; onClose: () => void }) {
  return (
    <Screen title="تم تثبيت النظام">
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16 }}>
        <Card style={{ alignItems: 'center', gap: 12, paddingVertical: 30 }}><Ionicons name="checkmark-circle" size={80} color={C.green} /><T style={{ fontSize: 24, fontWeight: '800', textAlign: 'center' }}>النظام الجديد يعمل الآن على التلفزيون</T><T style={{ fontSize: 18, color: C.sub, textAlign: 'center' }}>ثُبّت وعُيّن نظاماً رئيسياً بشكل ثابت، فيبقى بعد إطفاء التلفزيون وتشغيله.</T></Card>
        <Btn label="إغلاق" onPress={onClose} />
        <Btn label="الرجوع للنظام القديم" icon="arrow-undo" color={C.orange} ghost onPress={onRollback} />
      </ScrollView>
    </Screen>
  );
}

// ===== الرجوع للنظام القديم =====
export function RollbackScreen({ saved, onBack, onDone }: { saved: Saved; onBack: () => void; onDone: () => void }) {
  const [st, setSt] = useState<'ask' | 'run' | 'ok' | 'err'>('ask');
  const [msg, setMsg] = useState('');
  const go = () => { setSt('run'); rollback(saved.host, saved.oldHome, saved.disabled).then(async () => { await clearSaved(); setSt('ok'); }).catch((e) => { setMsg(String(e?.message ?? e)); setSt('err'); }); };
  return (
    <Screen title="الرجوع للنظام القديم" sub={`${saved.model} · ${saved.host}`} onBack={st === 'run' ? undefined : onBack}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16 }}>
        {st === 'ask' && <><Card><T style={{ fontSize: 20 }}>سيُعاد النظام القديم ({saved.oldHome ? saved.oldHome.split('/')[0] : 'الواجهة الأصلية'}) نظاماً رئيسياً ويُعطَّل النظام الجديد.</T></Card><Btn label="تأكيد الرجوع" icon="arrow-undo" color={C.orange} onPress={go} /></>}
        {st === 'run' && <Card style={{ alignItems: 'center', gap: 14, paddingVertical: 30 }}><ActivityIndicator size="large" color="#fff" /><T style={{ fontSize: 20 }}>جارٍ الرجوع…</T></Card>}
        {st === 'ok' && <><Card style={{ alignItems: 'center', gap: 12, paddingVertical: 30 }}><Ionicons name="checkmark-circle" size={70} color={C.green} /><T style={{ fontSize: 22, fontWeight: '800', textAlign: 'center' }}>رجع النظام القديم</T></Card><Btn label="تم" onPress={onDone} /></>}
        {st === 'err' && <><Card style={{ borderColor: C.red }}><T style={{ fontSize: 18, color: '#ff8a80' }}>{msg}</T></Card><Btn label="إعادة المحاولة" icon="refresh" onPress={go} /></>}
      </ScrollView>
    </Screen>
  );
}


// ===== الشبكة والكمبيوتر: يتعرف على الأجهزة ويخبرك هل الكمبيوتر والتلفزيون على نفس الشبكة =====
export function NetScreen({ onBack }: { onBack: () => void }) {
  const [ip, setIp] = useState('');
  const [devs, setDevs] = useState<NetDev[]>([]);
  const [busy, setBusy] = useState(false);
  const dead = useRef(false);
  const run = () => { if (busy) return; setBusy(true); setDevs([]); scanNetwork((d) => setDevs((l) => (l.some((x) => x.host === d.host) ? l : [...l, d])), setIp, () => dead.current).finally(() => !dead.current && setBusy(false)); };
  useEffect(() => { dead.current = false; run(); return () => { dead.current = true; }; }, []);
  const tvs = devs.filter((d) => d.kind === 'tv'), pcs = devs.filter((d) => d.kind === 'pc');
  const subnet = ip ? ip.split('.').slice(0, 3).join('.') + '.x' : '—';
  const same = tvs.length > 0 && pcs.length > 0;
  return (
    <Screen title="الشبكة والكمبيوتر" sub="هل الكمبيوتر والتلفزيون على نفس الشبكة؟" onBack={onBack}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16, paddingBottom: 60 }}>
        <Card><Row k="شبكة الجوال" v={subnet} /><Row k="عنوان الجوال" v={ip || '…'} /></Card>
        <Btn label={busy ? 'جارٍ فحص الشبكة…' : 'إعادة الفحص'} icon="search" onPress={run} busy={false} />
        {busy && <ActivityIndicator color="#fff" />}
        <Card style={{ borderColor: same ? C.green : C.orange }}>
          <T style={{ fontSize: 21, fontWeight: '800', color: same ? C.green : C.orange }}>{same ? 'الكمبيوتر والتلفزيون على نفس الشبكة ✓' : busy ? 'جارٍ البحث…' : 'لم أجد الاثنين معاً على هذه الشبكة'}</T>
          {!same && !busy ? <T style={{ fontSize: 17, color: C.sub, marginTop: 6 }}>صِل الكمبيوتر بنفس واي فاي التلفزيون (وليس عبر ربط الجوال بكابل USB)، وأوقف «ربط USB» في الجوال، ثم أعد الفحص.</T> : null}
        </Card>
        {[['التلفزيونات', tvs, 'tv'], ['الكمبيوترات', pcs, 'desktop']].map(([title, arr, icon]) => (
          <View key={title as string} style={{ gap: 10 }}>
            <T style={{ fontSize: 22, fontWeight: '800' }}>{title as string} ({(arr as NetDev[]).length})</T>
            {(arr as NetDev[]).map((d) => (
              <Card key={d.host} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 14 }}>
                <View style={{ width: 54, height: 54, borderRadius: 16, backgroundColor: C.blue, alignItems: 'center', justifyContent: 'center' }}><Ionicons name={icon as any} size={30} color="#fff" /></View>
                <View style={{ flex: 1 }}><T style={{ fontSize: 22, fontWeight: '700' }} selectable>{d.host}</T><T style={{ fontSize: 16, color: C.sub }}>{d.why}</T></View>
              </Card>))}
          </View>))}
        <T style={{ fontSize: 15, color: C.sub }}>التعرف تقديري: أعتمد على المنافذ المفتوحة (مثل 445 وWindows للكمبيوتر، و5555 وAndroid TV للتلفزيون). جدار حماية الكمبيوتر قد يخفيه.</T>
      </ScrollView>
    </Screen>
  );
}


// ===== استعادة طارئة: إذا بقي التلفزيون بدون واجهة تعمل =====
export function RescueScreen({ onBack }: { onBack: () => void }) {
  const [list, setList] = useState<Found[]>([]);
  const [busy, setBusy] = useState(true);
  const [res, setRes] = useState('');
  const [work, setWork] = useState('');
  const dead = useRef(false);
  useEffect(() => { dead.current = false; scan((f) => setList((l) => (l.some((x) => x.host === f.host) ? l : [...l, f])), () => dead.current).finally(() => !dead.current && setBusy(false)); return () => { dead.current = true; }; }, []);
  const go = (h: string) => { setWork(h); setRes(''); emergencyRestore(h).then(setRes).catch((e) => setRes('تعذر: ' + String(e?.message ?? e))).finally(() => setWork('')); };
  return (
    <Screen title="استعادة طارئة" sub="يعيد تفعيل الواجهة الأصلية للتلفزيون" onBack={onBack}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16, paddingBottom: 60 }}>
        <Card><T style={{ fontSize: 19 }}>استخدمها إذا ضغطت Home ولم يظهر شيء بعد التثبيت. اختر التلفزيون:</T></Card>
        {busy && <ActivityIndicator color="#fff" />}
        {list.filter((f) => f.adb).map((f) => (
          <Card key={f.host} style={{ flexDirection: 'row-reverse', alignItems: 'center', gap: 14 }}>
            <View style={{ flex: 1 }}><T style={{ fontSize: 24, fontWeight: '800' }}>{f.name || 'تلفزيون'}</T><T style={{ fontSize: 19, color: C.sub }}>{f.host}</T></View>
            <View style={{ width: 160 }}><Btn label="استعادة" busy={work === f.host} color={C.orange} onPress={() => go(f.host)} /></View>
          </Card>))}
        {res ? <Card><T style={{ fontSize: 19 }} selectable>{res}</T></Card> : null}
      </ScrollView>
    </Screen>
  );
}


// ===== فحص سرعة الشبكة وتشخيص الضعف =====
export function SpeedScreen({ onBack }: { onBack: () => void }) {
  const [busy, setBusy] = useState(false);
  const [step, setStep] = useState('');
  const [plan, setPlan] = useState('');
  const [res, setRes] = useState<NetResult | null>(null);
  const run = () => { setBusy(true); setRes(null); runNetTest(setStep, parseFloat(plan) || undefined).then(setRes).catch((e) => setStep('تعذر الفحص: ' + String(e?.message ?? e))).finally(() => setBusy(false)); };
  const col = (l: string) => (l === 'ok' ? C.green : l === 'warn' ? C.orange : C.red);
  const ico = (l: string) => (l === 'ok' ? 'checkmark-circle' : l === 'warn' ? 'alert-circle' : 'close-circle');
  const Num = ({ k, v, u }: { k: string; v?: number; u: string }) => (
    <Card style={{ flex: 1, alignItems: 'center', paddingVertical: 14 }}><T style={{ fontSize: 16, color: C.sub, textAlign: 'center' }}>{k}</T><T style={{ fontSize: 30, fontWeight: '800', textAlign: 'center' }}>{v == null || v < 0 ? '—' : v}</T><T style={{ fontSize: 14, color: C.sub, textAlign: 'center' }}>{u}</T></Card>
  );
  return (
    <Screen title="فحص الشبكة" sub="يقيس من جوالك ويشخّص سبب الضعف" onBack={busy ? undefined : onBack}>
      <ScrollView contentContainerStyle={{ padding: 20, gap: 16, paddingBottom: 60 }}>
        <Card><T style={{ fontSize: 18 }}>سرعة اشتراكك بالميغا (اختياري، للمقارنة):</T>
          <TextInput value={plan} onChangeText={setPlan} placeholder="مثلاً 50" placeholderTextColor="#888" keyboardType="numeric" style={{ marginTop: 10, height: 56, borderRadius: 16, backgroundColor: C.glass, color: '#fff', fontSize: 22, paddingHorizontal: 16, textAlign: 'center' }} /></Card>
        <Btn label={busy ? 'جارٍ الفحص…' : 'ابدأ الفحص'} icon="speedometer" busy={busy} onPress={run} />
        {busy ? <Card style={{ alignItems: 'center', gap: 10 }}><ActivityIndicator color="#fff" /><T style={{ fontSize: 18, textAlign: 'center' }}>{step}</T></Card> : null}
        {res && <>
          <View style={{ flexDirection: 'row-reverse', gap: 10 }}><Num k="تنزيل" v={res.down} u="Mbps" /><Num k="رفع" v={res.up} u="Mbps" /><Num k="Ping" v={res.pingMs} u="ms" /></View>
          <View style={{ flexDirection: 'row-reverse', gap: 10 }}><Num k="الإشارة" v={res.rssi} u="dBm" /><Num k="ارتباط" v={res.link} u="Mbps" /><Num k="DNS" v={res.dnsMs} u="ms" /></View>
          <Card style={{ gap: 12 }}>
            <T style={{ fontSize: 22, fontWeight: '800' }}>التشخيص</T>
            {res.verdict.map((x, i) => <View key={i} style={{ flexDirection: 'row-reverse', gap: 10, alignItems: 'flex-start' }}><Ionicons name={ico(x.level) as any} size={26} color={col(x.level)} /><T style={{ flex: 1, fontSize: 18 }}>{x.text}</T></View>)}
          </Card>
          <T style={{ fontSize: 15, color: C.sub }}>صوّر هذه الشاشة وأرسلها لي لأحلل أكثر.</T>
        </>}
      </ScrollView>
    </Screen>
  );
}
