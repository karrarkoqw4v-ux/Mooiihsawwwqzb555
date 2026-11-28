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

export async function sh(cmd: string): Promise<string> {
  if (!Adb) throw new Error('هذه الميزة تعمل على أندرويد فقط');
  return Adb.shell(cmd);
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
/** ينزّل الـAPK على الجوال ثم يبثه للتلفزيون ويثبته ويمنحه صلاحيات تعديل الإعدادات (لا يغيّر الواجهة الافتراضية) */
export async function installSystem(): Promise<string> {
  if (!Adb) throw new Error('ADB غير متاح');
  const r = (await Adb.installFromUrl(SYS_URL)).trim();
  if (!/Success/i.test(r)) throw new Error(r || 'فشل التثبيت');
  await Adb.shell(`pm grant ${SYS_PKG} android.permission.WRITE_SECURE_SETTINGS`);
  await Adb.shell(`appops set ${SYS_PKG} WRITE_SETTINGS allow`);
  return r;
}
export const setSystemHome = () => sh(`cmd package set-home-activity ${SYS_PKG}/.MainActivity`);
