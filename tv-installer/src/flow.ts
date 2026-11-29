import { Adb } from '../modules/adb-tv';
import { Atv } from '../modules/atv-remote';
import * as Network from 'expo-network';

// ===== منطق التثبيت: بحث ← اتصال ← معلومات ← تثبيت نظام كامل وتفعيله فوراً (بدون إعادة تشغيل) ←→ رجوع للقديم =====
export const SYS_PKG = 'com.raymond.tvsystem';
export const SYS_HOME = `${SYS_PKG}/.MainActivity`;
export const SYS_URL = 'https://github.com/karrarkoqw4v-ux/Mooiihsawwwqzb555/releases/download/tv-system-latest/TV-Raymond-System.apk';

export interface Found { host: string; name?: string; adb: boolean; atv: boolean }
export interface TvInfo { brand: string; model: string; android: string; sdk: number; ssid: string; host: string; oldHome: string }

const sh = async (c: string) => { if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط'); return Adb.shell(c); };

/** بحث عن التلفزيونات: Android TV Remote (mDNS) + منفذ ADB 5555 في الشبكة المحلية /24 */
export async function scan(onFound: (f: Found) => void, isCancelled: () => boolean) {
  const seen = new Map<string, Found>();
  const upd = (host: string, p: Partial<Found>) => { const cur = seen.get(host) ?? { host, adb: false, atv: false }; const n = { ...cur, ...p }; seen.set(host, n); if (n.adb || n.atv) onFound(n); };
  const jobs: Promise<any>[] = [];
  if (Atv) jobs.push(Atv.discover(4500).then((r) => r.devices.forEach((d) => upd(d.host, { name: d.name, atv: true }))).catch(() => {}));
  jobs.push((async () => {
    const A = Adb; if (!A) return;
    const ip = await Network.getIpAddressAsync(); const p = ip.split('.');
    if (p.length !== 4 || ip === '0.0.0.0') return;
    const base = p.slice(0, 3).join('.');
    const hosts = Array.from({ length: 254 }, (_, i) => `${base}.${i + 1}`).filter((h) => h !== ip);
    let i = 0;
    const worker = async () => { while (i < hosts.length && !isCancelled()) { const h = hosts[i++]; if (await A.probe(h, 5555).catch(() => false)) upd(h, { adb: true }); } };
    await Promise.all(Array.from({ length: 48 }, worker));
  })());
  await Promise.all(jobs);
}

const FOREIGN = /samsung|lg|sony|tcl|hisense|xiaomi|philips|sharp|panasonic|toshiba|sky|nvidia|google|amazon/i;
export const guessForeign = (brand: string) => FOREIGN.test(brand);

/** يتصل بالتلفزيون ويقرأ معلوماته (الطراز، أندرويد، اسم الشبكة، الواجهة الحالية) */
export async function connectAndRead(host: string): Promise<TvInfo> {
  if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط');
  try { Adb.disconnect(); } catch {}
  await Adb.connect(host, 5555);
  const props = (await sh('getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.build.version.release; getprop ro.build.version.sdk')).split('\n').map((x) => x.trim());
  let ssid = '';
  try {
    const w = await sh('dumpsys wifi | grep -m1 -o "SSID: [^,]*"');
    ssid = w.replace(/^SSID:\s*/, '').replace(/"/g, '').trim();
    if (!ssid || /<unknown/i.test(ssid)) ssid = (await sh('cmd wifi status | grep -m1 -o "SSID: [^,]*"')).replace(/^SSID:\s*/, '').replace(/"/g, '').trim();
  } catch {}
  let oldHome = '';
  try {
    const r = (await sh('cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME')).split('\n').map((l) => l.trim()).filter((l) => /^[\w.]+\/[\w.$]+$/.test(l));
    oldHome = r[r.length - 1] ?? '';
  } catch {}
  return { brand: props[0] || '—', model: props[1] || '—', android: props[2] || '—', sdk: parseInt(props[3] || '0', 10) || 0, ssid: ssid || 'غير معروف', host, oldHome };
}

export type StepId = 'save' | 'install' | 'grant' | 'home' | 'start' | 'verify';
export interface Step { id: StepId; label: string; state: 'wait' | 'run' | 'ok' | 'err'; pct?: number; note?: string }
export const STEPS: [StepId, string][] = [
  ['save', 'حفظ النظام القديم (على الجوال وعلى التلفزيون)'], ['install', 'تنزيل وبث وتثبيت النظام (مباشر)'],
  ['grant', 'منح صلاحيات النظام (الإعدادات)'], ['home', 'تعيينه نظاماً رئيسياً بدل القديم (مع التحقق)'], ['start', 'تشغيل النظام الجديد فوراً (بدون إعادة تشغيل)'], ['verify', 'التحقق أن النظام الجديد يعمل على الشاشة الآن'],
];
export const initialSteps = (): Step[] => STEPS.map(([id, label]) => ({ id, label, state: 'wait' }));

const isDrop = (e: any) => /abort|broken pipe|reset|closed|eof|not.?connected|timed? ?out/i.test(String(e?.message ?? e));
const BAD = /exception|error|failure|not found|denied|unknown|inaccessible|invalid|no such|cannot|unable/i;
const out = async (c: string) => (await sh(c)).trim();
const pkgOf = (comp: string) => comp.split('/')[0];

/** الواجهة الرئيسية الفعلية الآن (كما يراها النظام) */
export async function currentHome(): Promise<string> {
  const find = (txt: string) => { const r = txt.split('\n').map((l) => (l.match(/[\w.]+\/[\w.$]+/) ?? [''])[0]).filter(Boolean); return r[r.length - 1] ?? ''; };
  let r = find(await sh('cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME'));
  if (!r) r = find(await sh('pm resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME'));
  return r;
}
async function homeList(): Promise<string[]> {
  const q = await sh('cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME');
  return Array.from(new Set(q.split('\n').map((l) => l.trim()).filter((l) => /^[\w.]+\/[\w.$]+$/.test(l))));
}

/** تثبيت النظام الكامل. كل خطوة تُفحص فعلاً (لا نفترض النجاح). يرجع قائمة الواجهات القديمة التي عُطّلت (للرجوع). */
export async function installSystem(info: TvInfo, onStep: (s: Step[]) => void): Promise<{ disabled: string[] }> {
  if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط');
  const steps = initialSteps();
  const upd = (id: StepId, p: Partial<Step>) => { const s = steps.find((x) => x.id === id)!; Object.assign(s, p); onStep(steps.map((x) => ({ ...x }))); };
  const fail = (id: StepId, e: any): never => { const m = isDrop(e) ? 'انقطع الاتصال بالتلفزيون. أعد المحاولة.' : String(e?.message ?? e); upd(id, { state: 'err', note: m }); throw new Error(m); };
  const disabled: string[] = [];

  upd('save', { state: 'run' });
  if (!Adb.isConnected()) { try { await Adb.connect(info.host, 5555); } catch (e) { fail('save', e); } }
  if (info.oldHome && pkgOf(info.oldHome) !== SYS_PKG) { try { await sh(`settings put global tvraymond_old_home ${info.oldHome}`); } catch {} }
  upd('save', { state: 'ok', note: info.oldHome ? 'النظام القديم محفوظ: ' + pkgOf(info.oldHome) : undefined });

  const sub = Adb.addListener('onInstall', (e) => {
    const pct = e.total > 0 ? Math.min(100, Math.round((e.done / e.total) * 100)) : undefined;
    upd('install', { state: 'run', pct });
  });
  try {
    upd('install', { state: 'run', pct: 0 });
    let r: string;
    try { r = (await Adb.installFromUrl(SYS_URL)).trim(); }
    catch (e1) { if (!isDrop(e1)) throw e1; await Adb.connect(info.host, 5555); r = (await Adb.installFromUrl(SYS_URL)).trim(); }
    if (!/Success/i.test(r)) throw new Error('رفض التلفزيون التثبيت: ' + (r || '(بدون رد)'));
    upd('install', { state: 'ok', pct: 100 });
  } catch (e) { fail('install', e); } finally { sub.remove(); }

  // التحقق أن الحزمة مثبّتة فعلاً
  upd('grant', { state: 'run' });
  try {
    const has = await out(`pm list packages ${SYS_PKG}`);
    if (!has.includes(SYS_PKG)) throw new Error('التثبيت قال نجح لكن الحزمة غير موجودة على التلفزيون.');
    const g = await out(`pm grant ${SYS_PKG} android.permission.WRITE_SECURE_SETTINGS`);
    await out(`appops set ${SYS_PKG} WRITE_SETTINGS allow`);
    upd('grant', { state: 'ok', note: g && BAD.test(g) ? 'تحذير: ' + g.slice(0, 120) : undefined });
  } catch (e) { fail('grant', e); }

  // تعيين الواجهة الرئيسية بأمان: لا نعطّل الواجهة القديمة إلا بعد التأكد أن الجديدة مسجّلة، وإن فشل كل شيء نعيد القديمة فوراً
  upd('home', { state: 'run' });
  const wait = (ms: number) => new Promise((r) => setTimeout(r, ms));
  const persist = async () => { try { await sh(`settings put global tvraymond_disabled ${disabled.join(',') || 'none'}`); } catch {} };
  const reenable = async () => { for (const p of disabled) { try { await sh(`pm enable ${p}`); } catch {} } disabled.length = 0; await persist(); };
  try {
    const replies: string[] = [];
    replies.push(await out(`cmd package set-home-activity ${SYS_HOME}`));
    try { replies.push(await out(`cmd role add-role-holder --user 0 android.app.role.HOME ${SYS_PKG}`)); } catch {}
    await wait(800);
    let cur = await currentHome();
    if (pkgOf(cur) !== SYS_PKG) {
      const list = await homeList();
      if (!list.some((c) => pkgOf(c) === SYS_PKG)) throw new Error('النظام الجديد غير مسجّل واجهة رئيسية على التلفزيون. القائمة: ' + (list.join('، ') || 'فارغة'));
      const olds = Array.from(new Set(list.map(pkgOf).filter((p) => p && p !== SYS_PKG)));
      for (const p of olds) { const r = await out(`pm disable-user --user 0 ${p}`); if (!BAD.test(r)) { disabled.push(p); await persist(); } else replies.push(`${p}: ${r.slice(0, 80)}`); }
      for (let i = 0; i < 4 && pkgOf(cur) !== SYS_PKG; i++) { await wait(1200); cur = await currentHome(); }
      if (pkgOf(cur) !== SYS_PKG) {
        await reenable();   // لا نترك التلفزيون بدون واجهة
        throw new Error('لم يقبل التلفزيون تغيير الواجهة، وأُعيدت الواجهة القديمة تلقائياً. الحالية: ' + (cur || '؟') + ' · ردود: ' + replies.filter(Boolean).join(' | ').slice(0, 160));
      }
    }
    upd('home', { state: 'ok', note: disabled.length ? 'عُطّلت الواجهة القديمة: ' + disabled.join('، ') : 'الواجهة الحالية الآن: ' + pkgOf(cur) });
  } catch (e) { if (disabled.length) await reenable(); fail('home', e); }

  upd('start', { state: 'run' });
  try {
    const r = await out(`am start -n ${SYS_HOME}`);
    if (/error|does not exist|exception/i.test(r)) throw new Error('تعذر تشغيل النظام: ' + r.slice(0, 160));
    try { await sh('input keyevent KEYCODE_HOME'); } catch {}
    upd('start', { state: 'ok' });
  } catch (e) { fail('start', e); }

  // التحقق: هل النظام الجديد هو الذي يعمل أمام المستخدم الآن؟ (بدون إعادة تشغيل)
  upd('verify', { state: 'run' });
  try {
    let top = '';
    for (let i = 0; i < 3; i++) {
      top = await out('dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" | head -2');
      if (top.includes(SYS_PKG)) break;
      await sh(`am start -n ${SYS_HOME}`); await new Promise((r) => setTimeout(r, 1000));
    }
    const cur = await currentHome();
    if (pkgOf(cur) !== SYS_PKG) throw new Error('الواجهة الرئيسية ليست النظام الجديد: ' + (cur || '؟'));
    const perm = await out(`dumpsys package ${SYS_PKG} | grep -c "android.permission.WRITE_SECURE_SETTINGS: granted=true"`);
    upd('verify', { state: 'ok', note: (top.includes(SYS_PKG) ? 'النظام الجديد يعمل الآن على الشاشة. ' : 'النظام الجديد هو الرئيسي ويظهر عند الضغط على Home. ') + (perm.trim() === '1' ? 'الصلاحيات ممنوحة.' : 'تحذير: صلاحية الإعدادات لم تُؤكَّد.') });
  } catch (e) { fail('verify', e); }
  return { disabled };
}

/** الرجوع للنظام القديم: يعيد تفعيل الواجهات القديمة ويعيّن القديم ويعطّل الجديد */
export async function rollback(host: string, oldHome: string, disabled: string[] = []): Promise<void> {
  if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط');
  try { Adb.disconnect(); } catch {}
  await Adb.connect(host, 5555);
  if (!oldHome) { try { const v = (await sh('settings get global tvraymond_old_home')).trim(); if (/^[\w.]+\/[\w.$]+$/.test(v)) oldHome = v; } catch {} }
  if (!disabled.length) { try { const v = (await sh('settings get global tvraymond_disabled')).trim(); if (v && v !== 'null') disabled = v.split(','); } catch {} }
  for (const p of disabled) { try { await sh(`pm enable ${p}`); } catch {} }
  if (oldHome) { try { await sh(`cmd role add-role-holder --user 0 android.app.role.HOME ${pkgOf(oldHome)}`); } catch {} await sh(`cmd package set-home-activity ${oldHome}`); }
  await sh(`pm disable-user --user 0 ${SYS_PKG}`);
  try { await sh('input keyevent KEYCODE_HOME'); } catch {}
}


// ===== فحص الشبكة: الكمبيوتر والتلفزيون هل هما على نفس الشبكة؟ =====
export interface NetDev { host: string; kind: 'tv' | 'pc' | 'other'; why: string }
export async function scanNetwork(onFound: (d: NetDev) => void, onInfo: (ip: string) => void, isCancelled: () => boolean) {
  const A = Adb; if (!A) return;
  const ip = await Network.getIpAddressAsync(); onInfo(ip);
  const p = ip.split('.'); if (p.length !== 4 || ip === '0.0.0.0') return;
  const base = p.slice(0, 3).join('.');
  const hosts = Array.from({ length: 254 }, (_, i) => `${base}.${i + 1}`).filter((h) => h !== ip);
  const PORTS: [number, 'tv' | 'pc', string][] = [[5555, 'tv', 'ADB'], [6466, 'tv', 'Android TV'], [445, 'pc', 'مشاركة ملفات'], [3389, 'pc', 'سطح مكتب بعيد'], [135, 'pc', 'Windows'], [22, 'pc', 'SSH']];
  let i = 0;
  const worker = async () => {
    while (i < hosts.length && !isCancelled()) {
      const h = hosts[i++]; const hits: [string, string][] = [];
      for (const [port, kind, why] of PORTS) { if (await A.probe(h, port).catch(() => false)) hits.push([kind, why]); }
      if (hits.length) { const tv = hits.some((x) => x[0] === 'tv'); onFound({ host: h, kind: tv ? 'tv' : 'pc', why: hits.map((x) => x[1]).join(' · ') }); }
    }
  };
  await Promise.all(Array.from({ length: 64 }, worker));
}


const KNOWN_HOMES = ['com.google.android.tvlauncher', 'com.google.android.apps.tv.launcherx', 'com.google.android.leanbacklauncher', 'com.android.tv.launcher'];
/** استعادة طارئة: يعيد تفعيل كل الواجهات القديمة ويعيّن الأصلية رئيسية (يُستعمل إذا بقي التلفزيون بدون واجهة تعمل) */
export async function emergencyRestore(host: string): Promise<string> {
  if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط');
  try { Adb.disconnect(); } catch {}
  await Adb.connect(host, 5555);
  const names = new Set<string>(KNOWN_HOMES);
  try { const v = (await sh('settings get global tvraymond_disabled')).trim(); if (v && v !== 'null' && v !== 'none') v.split(',').forEach((x) => names.add(x)); } catch {}
  const done: string[] = [];
  for (const p of names) { try { const r = (await sh(`pm enable ${p}`)).trim(); if (/enabled/i.test(r)) done.push(p); } catch {} }
  let old = '';
  try { const v = (await sh('settings get global tvraymond_old_home')).trim(); if (/^[\w.]+\/[\w.$]+$/.test(v)) old = v; } catch {}
  if (old) { try { await sh(`cmd package set-home-activity ${old}`); } catch {} }
  try { await sh('input keyevent KEYCODE_HOME'); } catch {}
  const cur = await currentHome();
  return `أُعيد تفعيل: ${done.join('، ') || 'لا شيء (كانت مفعّلة)'}\nالواجهة الحالية الآن: ${cur || 'غير معروفة'}`;
}
