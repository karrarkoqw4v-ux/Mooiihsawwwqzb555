import { Adb } from '../modules/adb-tv';
import { Atv } from '../modules/atv-remote';
import * as Network from 'expo-network';

// ===== منطق التثبيت: بحث ← اتصال ← معلومات ← تثبيت نظام كامل ← إعادة تشغيل ←→ رجوع للقديم =====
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

export type StepId = 'save' | 'download' | 'install' | 'grant' | 'home' | 'start' | 'reboot';
export interface Step { id: StepId; label: string; state: 'wait' | 'run' | 'ok' | 'err'; pct?: number; note?: string }
export const STEPS: [StepId, string][] = [
  ['save', 'حفظ النظام القديم للرجوع إليه'], ['download', 'تنزيل النظام الجديد'], ['install', 'تثبيت النظام على التلفزيون'],
  ['grant', 'منح صلاحيات النظام (الإعدادات)'], ['home', 'تعيينه نظاماً رئيسياً بدل القديم'], ['start', 'تشغيل النظام الجديد'], ['reboot', 'إعادة تشغيل التلفزيون'],
];
export const initialSteps = (): Step[] => STEPS.map(([id, label]) => ({ id, label, state: 'wait' }));

const isDrop = (e: any) => /abort|broken pipe|reset|closed|eof|not.?connected|timed? ?out/i.test(String(e?.message ?? e));

/** تثبيت النظام الكامل. يُعيّن نظاماً رئيسياً دائماً (لا يرجع للقديم إلا بأمر المستخدم) ثم يعيد التشغيل. */
export async function installSystem(info: TvInfo, onStep: (s: Step[]) => void): Promise<void> {
  if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط');
  const steps = initialSteps();
  const upd = (id: StepId, p: Partial<Step>) => { const s = steps.find((x) => x.id === id)!; Object.assign(s, p); onStep(steps.map((x) => ({ ...x }))); };
  const fail = (id: StepId, e: any): never => { const m = isDrop(e) ? 'انقطع الاتصال بالتلفزيون. أعد المحاولة.' : String(e?.message ?? e); upd(id, { state: 'err', note: m }); throw new Error(m); };

  upd('save', { state: 'run' });
  if (!Adb.isConnected()) { try { await Adb.connect(info.host, 5555); } catch (e) { fail('save', e); } }
  upd('save', { state: 'ok', note: info.oldHome ? 'النظام القديم: ' + info.oldHome.split('/')[0] : undefined });

  const sub = Adb.addListener('onInstall', (e) => {
    const pct = e.total > 0 ? Math.min(100, Math.round((e.done / e.total) * 100)) : undefined;
    if (e.stage === 'download') upd('download', { state: 'run', pct });
    else { if (steps.find((x) => x.id === 'download')!.state !== 'ok') upd('download', { state: 'ok', pct: 100 }); upd('install', { state: 'run', pct }); }
  });
  try {
    upd('download', { state: 'run', pct: 0 });
    let r: string;
    try { r = (await Adb.installFromUrl(SYS_URL)).trim(); }
    catch (e1) { if (!isDrop(e1)) throw e1; await Adb.connect(info.host, 5555); r = (await Adb.installFromUrl(SYS_URL)).trim(); }
    upd('download', { state: 'ok', pct: 100 });
    if (!/Success/i.test(r)) throw new Error(r || 'فشل التثبيت');
    upd('install', { state: 'ok', pct: 100 });
  } catch (e) { const cur = steps.find((x) => x.state === 'run')?.id ?? 'install'; fail(cur, e); } finally { sub.remove(); }

  upd('grant', { state: 'run' });
  try {
    await sh(`pm grant ${SYS_PKG} android.permission.WRITE_SECURE_SETTINGS`);
    await sh(`appops set ${SYS_PKG} WRITE_SETTINGS allow`);
  } catch (e) { fail('grant', e); }
  upd('grant', { state: 'ok' });

  upd('home', { state: 'run' });
  try { await sh(`cmd package set-home-activity ${SYS_HOME}`); } catch (e) { fail('home', e); }
  upd('home', { state: 'ok' });

  upd('start', { state: 'run' });
  try { await sh(`am start -n ${SYS_HOME}`); } catch (e) { fail('start', e); }
  upd('start', { state: 'ok' });

  upd('reboot', { state: 'run' });
  try { await sh('reboot'); } catch { /* الاتصال ينقطع مع إعادة التشغيل وهذا طبيعي */ }
  upd('reboot', { state: 'ok', note: 'التلفزيون يعيد التشغيل الآن' });
}

/** الرجوع للنظام القديم: يعيّد الواجهة القديمة نظاماً رئيسياً ويعطّل الجديد */
export async function rollback(host: string, oldHome: string): Promise<void> {
  if (!Adb) throw new Error('هذا التطبيق يعمل على أندرويد فقط');
  try { Adb.disconnect(); } catch {}
  await Adb.connect(host, 5555);
  if (oldHome) await sh(`cmd package set-home-activity ${oldHome}`);
  await sh(`pm disable-user --user 0 ${SYS_PKG}`);
  try { await sh('input keyevent KEYCODE_HOME'); } catch {}
}
