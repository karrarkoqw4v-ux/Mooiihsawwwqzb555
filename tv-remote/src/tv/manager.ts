import { useStore } from '../store';
import { Key, TvDevice, TvDriver } from './driver';
import { RokuDriver } from './roku';
import { SamsungDriver } from './samsung';
import { LgDriver } from './lg';
import { AndroidTvDriver, NeedPairing } from './androidtv';

// المدير الوحيد الذي تتعامل معه الواجهة: يختار السائق حسب نوع التلفزيون
type KbListener = (text: string) => void;

class TvManager {
  private d: TvDriver | null = null;
  private kb = new Set<KbListener>();

  /** يُستدعى عندما يفتح التلفزيون حقل كتابة (بحث...) لنعرض لوحة المفاتيح على الجوال */
  onKeyboard(cb: KbListener) { this.kb.add(cb); return () => { this.kb.delete(cb); }; }

  private retry = 0;
  private timer: ReturnType<typeof setTimeout> | null = null;
  private wanted: TvDevice | null = null;   // آخر جهاز طلب المستخدم الاتصال به (لإعادة الاتصال تلقائياً)

  async connect(dev: TvDevice, auto = false) {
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
      else { set({ conn: 'error' }); if (auto) this.scheduleReconnect(); }
    }
  }
  // انقطع الاتصال (شاشة انطفت / واي فاي): نعيد المحاولة تلقائياً بدون اقتران جديد (الاقتران محفوظ)
  private scheduleReconnect() {
    const dev = this.wanted;
    if (!dev || this.retry >= 6) return;
    const wait = Math.min(1000 * 2 ** this.retry, 15000); this.retry++;
    this.timer = setTimeout(() => {
      const cur = useStore.getState().devices.find((x) => x.id === dev.id) ?? dev;
      this.connect(cur, true);
    }, wait);
  }
  disconnect() {
    this.wanted = null; if (this.timer) { clearTimeout(this.timer); this.timer = null; }
    this.d?.disconnect(); this.d = null; useStore.setState({ conn: 'idle' });
  }
  sendKey(k: Key) { this.d?.sendKey(k); }
  sendText(t: string) { this.d?.sendText(t); }
  launchApp(id: string) { this.d?.launchApp(id); }
  /** يشغّل لعبة بحزمتها على التلفزيون (Android TV فقط) */
  launchPackage(pkg: string) { this.d?.launchLink?.('market://launch?id=' + pkg); }
}
export const tv = new TvManager();
