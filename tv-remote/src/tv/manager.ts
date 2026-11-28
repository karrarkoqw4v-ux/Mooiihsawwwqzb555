import { AppState } from 'react-native';
import { useStore } from '../store';
import { Key, TvDevice, TvDriver } from './driver';
import { RokuDriver } from './roku';
import { SamsungDriver } from './samsung';
import { LgDriver } from './lg';
import { AndroidTvDriver, NeedPairing } from './androidtv';
import { Atv } from '../../modules/atv-remote';

// المدير الوحيد الذي تتعامل معه الواجهة: يختار السائق حسب نوع التلفزيون ويحافظ على الاتصال حياً.
//  - الاقتران يُحفظ (شهادة الجهاز + token الجهاز) فلا يُطلب مرة ثانية.
//  - إذا انقطع الاتصال: إعادة محاولة تلقائية بدون توقف (تأخير متزايد حتى 8 ثواني).
//  - إذا تغيّر عنوان التلفزيون (DHCP): نعيد اكتشافه بالشبكة ونطابقه بالـMAC/الاسم ونتصل بالعنوان الجديد.
//  - عند رجوع التطبيق للواجهة أو عند ضغط أي زر والاتصال مقطوع: نعيد الاتصال فوراً.
type KbListener = (text: string) => void;

class TvManager {
  private d: TvDriver | null = null;
  private kb = new Set<KbListener>();
  private retry = 0;
  private timer: ReturnType<typeof setTimeout> | null = null;
  private busy = false;
  private wanted: TvDevice | null = null;   // آخر جهاز طلب المستخدم الاتصال به

  constructor() {
    AppState.addEventListener('change', (st) => { if (st === 'active') this.ensure(); });
  }

  /** يُستدعى عندما يفتح التلفزيون حقل كتابة (بحث...) لنعرض لوحة المفاتيح على الجوال */
  onKeyboard(cb: KbListener) { this.kb.add(cb); return () => { this.kb.delete(cb); }; }

  private current(dev: TvDevice) { return useStore.getState().devices.find((x) => x.id === dev.id) ?? dev; }

  async connect(dev: TvDevice, auto = false) {
    if (this.busy && auto) return;
    this.busy = true;
    const set = useStore.setState;
    if (!auto) this.retry = 0;
    if (this.timer) { clearTimeout(this.timer); this.timer = null; }
    this.wanted = dev;
    this.d?.disconnect();
    set({ conn: 'connecting', activeId: dev.id, pairingFor: null });
    const drv: TvDriver =
      dev.brand === 'roku' ? new RokuDriver()
      : dev.brand === 'samsung' ? new SamsungDriver()
      : dev.brand === 'androidtv' ? new AndroidTvDriver()
      : new LgDriver();
    if (drv instanceof AndroidTvDriver) {
      drv.onKeyboard = (t) => this.kb.forEach((f) => f(t));
      drv.onClosed = () => {
        if (this.d !== drv) return;
        this.d = null; useStore.setState({ conn: 'idle' });
        this.scheduleReconnect();
      };
    }
    try {
      await drv.connect(dev, (token) => useStore.getState().updateDevice(dev.id, { token }));
      this.d = drv;
      this.retry = 0;
      set({ conn: 'connected' });
    } catch (e) {
      this.d = null;
      if (e instanceof NeedPairing) set({ conn: 'idle', pairingFor: dev.id });   // الواجهة تفتح شاشة إدخال الرمز
      else { set({ conn: 'error' }); this.scheduleReconnect(); }
    } finally {
      this.busy = false;
    }
  }

  // إعادة اكتشاف التلفزيون إذا تغيّر عنوانه (نفس الـMAC أو نفس الاسم الفريد)
  private async relocate(dev: TvDevice): Promise<TvDevice | null> {
    if (dev.brand !== 'androidtv' || !Atv) return null;
    try {
      const r = await Atv.discover(2800);
      const byMac = dev.address && dev.address !== dev.host ? r.devices.filter((f) => f.mac && f.mac === dev.address) : [];
      const byName = r.devices.filter((f) => f.name && f.name === dev.name);
      const m = byMac[0] ?? (byName.length === 1 ? byName[0] : undefined);
      if (m && m.host !== dev.host) {
        useStore.getState().updateDevice(dev.id, { host: m.host });
        return { ...dev, host: m.host };
      }
    } catch {}
    return null;
  }

  // إعادة المحاولة بدون توقف ما دام المستخدم يريد هذا التلفزيون والتطبيق ظاهر
  private scheduleReconnect() {
    const dev = this.wanted;
    if (!dev || this.timer) return;
    if (AppState.currentState !== 'active') return;   // نكمل عند الرجوع للتطبيق (ensure)
    const wait = Math.min(600 * 1.6 ** this.retry, 8000);
    const n = this.retry++;
    this.timer = setTimeout(async () => {
      this.timer = null;
      let cur = this.current(dev);
      if (n >= 2 && n % 2 === 0) { const moved = await this.relocate(cur); if (moved) cur = moved; }
      if (this.wanted?.id === dev.id) this.connect(cur, true);
    }, wait);
  }

  /** يتأكد أن الاتصال حي؛ إذا لا يعيد الاتصال فوراً */
  ensure() {
    const dev = this.wanted;
    if (!dev || this.d || this.busy) return;
    if (this.timer) { clearTimeout(this.timer); this.timer = null; }
    this.retry = 0;
    this.connect(this.current(dev), true);
  }

  disconnect() {
    this.wanted = null; if (this.timer) { clearTimeout(this.timer); this.timer = null; }
    this.d?.disconnect(); this.d = null; useStore.setState({ conn: 'idle' });
  }
  sendKey(k: Key) { if (this.d) this.d.sendKey(k); else this.ensure(); }
  sendText(t: string) { this.d?.sendText(t); }
  launchApp(id: string) { this.d?.launchApp(id); }
  /** يشغّل لعبة بحزمتها على التلفزيون (Android TV فقط) */
  /** يفتح صفحة التطبيق في متجر التلفزيون */
  openStore(pkg: string) { this.d?.launchLink?.('market://details?id=' + pkg); }
  launchPackage(pkg: string) { this.d?.launchLink?.('market://launch?id=' + pkg); }
}
export const tv = new TvManager();
