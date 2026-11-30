import { create } from 'zustand';
import { Adb } from '../../modules/adb-tv';
import { useStore } from '../store';

// حالة اتصال ADB بالتلفزيون (مشتركة بين شاشات الإعدادات)
interface AdbState {
  status: 'idle' | 'connecting' | 'ready' | 'error';
  error: string;
  info: { brand: string; model: string; android: string } | null;
}
export const useAdb = create<AdbState>(() => ({ status: 'idle', error: '', info: null }));
const set = useAdb.setState;

export const adbAvailable = !!Adb;

const isDrop = (e: any) => /abort|broken pipe|reset|closed|eof|not.?connected|timed? ?out/i.test(String(e?.message ?? e));
export const friendly = (e: any) => isDrop(e) ? 'انقطع الاتصال بالتلفزيون (الاتصال كان قديماً أو التلفزيون قطعه). أعد المحاولة.' : String(e?.message ?? e);

export async function sh(cmd: string): Promise<string> {
  if (!Adb) throw new Error('هذه الميزة تعمل على أندرويد فقط');
  try { return await Adb.shell(cmd); }
  catch (e) {
    if (!isDrop(e)) throw e;
    // الاتصال ميت: نعيد الاتصال من جديد ونكرر الأمر مرة واحدة
    set({ status: 'idle' });
    if (!(await adbConnect())) throw e;
    return Adb.shell(cmd);
  }
}

export function adbHost() {
  const s = useStore.getState();
  return s.devices.find((d) => d.id === s.activeId)?.host ?? '';
}

/** يتصل بالتلفزيون المختار على المنفذ 5555 (أول مرة يظهر على التلفزيون: السماح بتصحيح USB؟) */
export async function adbConnect(): Promise<boolean> {
  if (!Adb) { set({ status: 'error', error: 'هذه الميزة تعمل على أندرويد فقط' }); return false; }
  const host = adbHost();
  if (!host) { set({ status: 'error', error: 'اختر تلفزيوناً أولاً من الشاشة الرئيسية.' }); return false; }
  set({ status: 'connecting', error: '' });
  try {
    await Adb.connect(host, 5555);
    const out = await Adb.shell('getprop ro.product.manufacturer; getprop ro.product.model; getprop ro.build.version.release');
    const [brand = '', model = '', android = ''] = out.split('\n').map((x) => x.trim());
    set({ status: 'ready', error: '', info: { brand, model, android } });
    return true;
  } catch (e: any) {
    set({ status: 'error', error: String(e?.message ?? e) });
    return false;
  }
}

/** يتأكد أن الاتصال حي؛ وإلا يعيد الاتصال */
export async function adbEnsure(): Promise<boolean> {
  if (Adb?.isConnected() && useAdb.getState().status === 'ready') return true;
  return adbConnect();
}

// ===== منع الإعلانات =====
export const AD_DNS = 'dns.adguard-dns.com';
export async function dnsStatus(): Promise<{ on: boolean; host: string }> {
  const out = (await sh('settings get global private_dns_mode; settings get global private_dns_specifier')).split('\n').map((x) => x.trim());
  return { on: out[0] === 'hostname' && out[1] === AD_DNS, host: out[1] ?? '' };
}
export const dnsOn = () => sh(`settings put global private_dns_mode hostname && settings put global private_dns_specifier ${AD_DNS}`);
export const dnsOff = () => sh('settings put global private_dns_mode opportunistic');

const SUSPECT = /(\.ads?\b|adservice|advert|promo|sponsor|recommend|marketing|pushservice|telemetry|tracker)/i;
export interface Pkg { name: string; suspect: boolean; disabled: boolean }
export async function scanPackages(): Promise<Pkg[]> {
  const all = (await sh('pm list packages')).split('\n').map((l) => l.replace('package:', '').trim()).filter(Boolean);
  const third = new Set((await sh('pm list packages -3')).split('\n').map((l) => l.replace('package:', '').trim()));
  const off = new Set((await sh('pm list packages -d')).split('\n').map((l) => l.replace('package:', '').trim()));
  return all
    .filter((n) => SUSPECT.test(n) || third.has(n) || off.has(n))
    .map((n) => ({ name: n, suspect: SUSPECT.test(n), disabled: off.has(n) }))
    .sort((a, b) => Number(b.suspect) - Number(a.suspect) || Number(b.disabled) - Number(a.disabled) || a.name.localeCompare(b.name));
}
export const disablePkg = (p: string) => sh(`pm disable-user --user 0 ${p}`);
export const enablePkg = (p: string) => sh(`pm enable ${p}`);

// ===== واجهة التلفزيون (اللانشر) =====
export async function listLaunchers(): Promise<{ list: string[]; current: string }> {
  const q = await sh('cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME');
  const list = Array.from(new Set(q.split('\n').map((l) => l.trim()).filter((l) => /^[\w.]+\/[\w.$]+$/.test(l))));
  const r = (await sh('cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME')).split('\n').map((l) => l.trim()).filter((l) => /^[\w.]+\/[\w.$]+$/.test(l));
  return { list, current: r[r.length - 1] ?? '' };
}
export const setLauncher = (comp: string) => sh(`cmd package set-home-activity ${comp}`);

// ===== تصميم النظام (كل التطبيقات تتبعه) =====
export type Night = 'yes' | 'no' | 'auto';
export async function getDesign() {
  const night = (await sh('cmd uimode night')).trim();
  const font = (await sh('settings get system font_scale')).trim();
  const den = await sh('wm density');
  const phys = Number(/Physical density:\s*(\d+)/.exec(den)?.[1] ?? 0);
  const over = Number(/Override density:\s*(\d+)/.exec(den)?.[1] ?? 0);
  const anim = (await sh('settings get global window_animation_scale')).trim();
  return { night, font: font === 'null' ? '1.0' : font, phys, density: over || phys, anim: anim === 'null' ? '1.0' : anim };
}
export const setNight = (m: Night) => sh(`cmd uimode night ${m}`);
export const setFont = (f: number) => sh(`settings put system font_scale ${f}`);
export const setDensity = (d: number | null) => sh(d ? `wm density ${d}` : 'wm density reset');
export const setAnim = (x: number) =>
  sh(`settings put global window_animation_scale ${x} && settings put global transition_animation_scale ${x} && settings put global animator_duration_scale ${x}`);
export async function resetDesign() {
  await sh('cmd uimode night auto; settings put system font_scale 1.0; wm density reset');
  await setAnim(1);
}

// ===== تثبيت واجهة TV Raymond System على التلفزيون =====
export const SYS_PKG = 'com.raymond.tvsystem';
export const SYS_URL = 'https://github.com/karrarkoqw4v-ux/Mooiihsawwwqzb555/releases/download/tv-system-latest/TV-Raymond-System.apk';
export type Step = { id: string; label: string; state: 'wait' | 'run' | 'ok' | 'err'; note?: string; pct?: number };
const LABELS: [string, string][] = [
  ['probe', 'فحص أن التلفزيون يستقبل الاتصال (وضع المطور)'],
  ['connect', 'الاتصال والموافقة على التلفزيون'],
  ['download', 'تنزيل الواجهة على الجوال'],
  ['install', 'تثبيت الواجهة على التلفزيون'],
  ['grant', 'منح الصلاحيات (تعديل الإعدادات)'],
];
export const initialSteps = (): Step[] => LABELS.map(([id, label]) => ({ id, label, state: 'wait' }));

/** تثبيت كامل بخطوات ظاهرة: فحص ← اتصال ← تنزيل ← تثبيت ← صلاحيات. onStep يُستدعى عند كل تغيير. */
export async function installSystemFlow(onStep: (s: Step[]) => void): Promise<void> {
  if (!Adb) throw new Error('هذه الميزة تعمل على أندرويد فقط');
  const steps = initialSteps();
  const upd = (id: string, p: Partial<Step>) => { const s = steps.find((x) => x.id === id)!; Object.assign(s, p); onStep(steps.map((x) => ({ ...x }))); };
  const fail = (id: string, note: string): never => { upd(id, { state: 'err', note }); throw new Error(note); };
  const host = adbHost();
  if (!host) fail('probe', 'اختر تلفزيوناً أولاً من الشاشة الرئيسية.');

  upd('probe', { state: 'run' });
  if (!(await Adb.probe(host, 5555))) {
    fail('probe', 'التلفزيون لا يستقبل الاتصال على المنفذ 5555. فعّل «تصحيح USB» (وإن وُجد «ADB عبر الشبكة») من خيارات المطوّر، وتأكد أن الجوال على نفس الشبكة.');
  }
  upd('probe', { state: 'ok' });

  upd('connect', { state: 'run', note: 'انظر لشاشة التلفزيون: اختر «السماح دائماً» ثم موافق' });
  // نقطع أي اتصال قديم (قد يكون ميتاً دون أن يعلم التطبيق) ونتصل من جديد دائماً
  try { Adb.disconnect(); } catch {}
  set({ status: 'idle' });
  if (!(await adbConnect())) fail('connect', friendly(useAdb.getState().error));
  upd('connect', { state: 'ok', note: undefined });

  const sub = Adb.addListener('onInstall', (e) => {
    const pct = e.total > 0 ? Math.min(100, Math.round((e.done / e.total) * 100)) : undefined;
    if (e.stage === 'download') upd('download', { state: 'run', pct });
    else { if (steps.find((x) => x.id === 'download')!.state !== 'ok') upd('download', { state: 'ok', pct: 100 }); upd('install', { state: 'run', pct }); }
  });
  try {
    upd('download', { state: 'run', pct: 0 });
    let r: string;
    try { r = (await Adb.installFromUrl(SYS_URL)).trim(); }
    catch (e1: any) {
      if (!isDrop(e1)) throw e1;
      upd('install', { state: 'run', note: 'انقطع الاتصال، أعيد المحاولة...' });
      if (!(await adbConnect())) throw e1;
      r = (await Adb.installFromUrl(SYS_URL)).trim();
    }
    upd('download', { state: 'ok', pct: 100 });
    if (!/Success/i.test(r)) fail('install', r || 'فشل التثبيت');
    upd('install', { state: 'ok', pct: 100 });
  } catch (e: any) {
    const cur = steps.find((x) => x.state === 'run')?.id ?? 'install';
    if (steps.find((x) => x.id === cur)!.state !== 'err') upd(cur, { state: 'err', note: friendly(e) });
    throw e;
  } finally { sub.remove(); }

  upd('grant', { state: 'run' });
  try {
    await Adb.shell(`pm grant ${SYS_PKG} android.permission.WRITE_SECURE_SETTINGS`);
    await Adb.shell(`appops set ${SYS_PKG} WRITE_SETTINGS allow`);
  } catch (e: any) { fail('grant', String(e?.message ?? e)); }
  upd('grant', { state: 'ok' });
}
export const setSystemHome = () => sh(`cmd package set-home-activity ${SYS_PKG}/.MainActivity`);
