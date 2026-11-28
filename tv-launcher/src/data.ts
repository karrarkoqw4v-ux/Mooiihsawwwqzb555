import { App, Mode, PREVIEW, Sys } from './native';

// طبقة البيانات: على التلفزيون = النظام الحقيقي. على الويب (معاينة فقط) = بيانات تجريبية تتفاعل.
const memory = new Map<string, string>();
const PREVIEW_APPS: App[] = [
  ['YouTube', 'logo-youtube'], ['Netflix', 'film'], ['Prime Video', 'play-circle'], ['Twitter', 'logo-twitter'], ['Instagram', 'logo-instagram'],
  ['TikTok', 'logo-tiktok'], ['WhatsApp', 'logo-whatsapp'], ['Discord', 'logo-discord'], ['Twitch', 'logo-twitch'], ['Files', 'folder'], ['Browser', 'globe'], ['Gallery', 'images'],
].map(([l, g], i) => ({ pkg: 'preview.' + g, label: l, tv: i < 3 || i === 9, system: false }));

export const previewGlyph = (pkg: string) => pkg.replace('preview.', '');

export const getApps = async (): Promise<App[]> => (Sys ? Sys.apps() : PREVIEW ? PREVIEW_APPS : []);
const iconCache = new Map<string, string | null>();
export const getIcon = async (pkg: string): Promise<string | null> => {
  if (!Sys) return null;
  if (iconCache.has(pkg)) return iconCache.get(pkg)!;
  const r = await Sys.icon(pkg, 192);
  iconCache.set(pkg, r);
  return r;
};
export const launch = (pkg: string) => Sys?.launch(pkg) ?? false;

export const getSetting = (ns: string, key: string): string | null => (Sys ? Sys.get(ns, key) : PREVIEW ? memory.get(ns + key) ?? DEFAULTS[ns + key] ?? null : null);
export const putSetting = (ns: string, key: string, v: string): string => {
  if (Sys) return Sys.put(ns, key, v);
  if (PREVIEW) { memory.set(ns + key, v); return 'ok'; }
  return 'ERROR';
};
const DEFAULTS: Record<string, string> = {
  globalwindow_animation_scale: '1', globaltransition_animation_scale: '1', globalanimator_duration_scale: '1', globalprivate_dns_mode: 'hostname', globalprivate_dns_specifier: 'dns.adguard-dns.com',
  globaldevelopment_settings_enabled: '1', globaladb_enabled: '1', globalhdmi_control_enabled: '1', systemfont_scale: '1.0', systempeak_refresh_rate: '60.0', systemscreen_off_timeout: '600000',
  systemsound_effects_enabled: '1', secureui_night_mode: '2', systemtime_12_24: '12', globalauto_time: '1', globalforce_resizable_activities: '0',
};

export const canWrite = (): boolean => (Sys ? Sys.canWriteSecure() : PREVIEW);
export const getModes = (): Mode[] => (Sys ? Sys.modes() : PREVIEW ? [{ id: 1, w: 1920, h: 1080, fps: 60 }, { id: 2, w: 1920, h: 1080, fps: 50 }, { id: 3, w: 3840, h: 2160, fps: 30 }, { id: 4, w: 3840, h: 2160, fps: 60 }, { id: 5, w: 1920, h: 1080, fps: 120 }] : []);
export const getCurrentMode = (): Mode | null => (Sys ? Sys.currentMode() : PREVIEW ? { id: 4, w: 3840, h: 2160, fps: 60 } : null);
export const getInfo = (): Record<string, any> => (Sys ? Sys.info() : PREVIEW ? { model: 'Preview', brand: 'Preview', android: '14', sdk: 34, patch: '2026-11-01', build: 'preview', ip: '192.168.1.20', ssid: 'Home-5G', rssi: -48, linkMbps: 866, ramTotal: 3.2e9, ramFree: 1.1e9, storageTotal: 16e9, storageFree: 9e9 } : {});
export const getHdr = (): number[] => (Sys ? Sys.hdrTypes() : PREVIEW ? [2, 3] : []);
export const getDensity = (): number => (Sys ? Sys.densityDpi() : PREVIEW ? 320 : 0);
export const setMode = (id: number) => Sys?.setMode(id) ?? false;
