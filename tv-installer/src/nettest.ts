import { Adb } from '../modules/adb-tv';

// ===== فحص الشبكة من الجوال: إشارة الواي فاي + تأخر + سرعة تنزيل/رفع + DNS، مع تشخيص السبب =====
export interface NetResult {
  rssi?: number; link?: number; freq?: number;
  pingMs?: number; jitterMs?: number; dnsMs?: number;
  down?: number; up?: number;
  verdict: { level: 'ok' | 'warn' | 'bad'; text: string }[];
}
const now = () => Date.now();
async function timed(url: string, init?: RequestInit) { const t = now(); const r = await fetch(url, { cache: 'no-store', ...init }); await r.text(); return now() - t; }

async function ping(): Promise<{ avg: number; jitter: number }> {
  const v: number[] = [];
  for (let i = 0; i < 6; i++) { try { v.push(await timed('https://1.1.1.1/cdn-cgi/trace?x=' + Math.random())); } catch {} }
  if (!v.length) return { avg: -1, jitter: 0 };
  const avg = v.reduce((a, b) => a + b, 0) / v.length;
  return { avg: Math.round(avg), jitter: Math.round(Math.max(...v) - Math.min(...v)) };
}
async function download(ms = 7000): Promise<number> {
  // 4 اتصالات متوازية لمدة محددة، نحسب البايتات المستلمة
  let bytes = 0; const t0 = now(); const end = t0 + ms;
  const one = async () => { while (now() < end) { try { const r = await fetch('https://speed.cloudflare.com/__down?bytes=10000000&x=' + Math.random(), { cache: 'no-store' }); const b = await r.arrayBuffer(); bytes += b.byteLength; } catch { break; } } };
  await Promise.all([one(), one(), one(), one()]);
  const sec = (now() - t0) / 1000; return +(bytes * 8 / sec / 1e6).toFixed(1);
}
async function upload(): Promise<number> {
  const data = new Uint8Array(4_000_000); const t0 = now();
  let sent = 0;
  for (let i = 0; i < 3; i++) { try { await fetch('https://speed.cloudflare.com/__up', { method: 'POST', body: data, cache: 'no-store' }); sent += data.length; } catch { break; } }
  const sec = (now() - t0) / 1000; return sent ? +(sent * 8 / sec / 1e6).toFixed(1) : 0;
}
async function dnsTime(): Promise<number> {
  try { return await timed('https://dns.google/resolve?name=example.com&x=' + Math.random()); } catch { return -1; }
}

export async function runNetTest(step: (s: string) => void, plan?: number): Promise<NetResult> {
  const r: NetResult = { verdict: [] };
  step('قراءة إشارة الواي فاي…');
  const w = Adb?.wifi?.();
  if (w?.ok) { r.rssi = w.rssi; r.link = w.link; r.freq = w.freq; }
  step('قياس التأخر (Ping)…');
  const p = await ping(); r.pingMs = p.avg; r.jitterMs = p.jitter;
  step('قياس سرعة DNS…'); r.dnsMs = await dnsTime();
  step('قياس سرعة التنزيل (7 ثوانٍ)…'); r.down = await download();
  step('قياس سرعة الرفع…'); r.up = await upload();

  const v = r.verdict; const push = (level: 'ok' | 'warn' | 'bad', text: string) => v.push({ level, text });
  if (r.rssi != null) {
    if (r.rssi >= -55) push('ok', `إشارة الواي فاي ممتازة (${r.rssi} dBm).`);
    else if (r.rssi >= -67) push('ok', `إشارة الواي فاي جيدة (${r.rssi} dBm).`);
    else if (r.rssi >= -75) push('warn', `إشارة الواي فاي ضعيفة (${r.rssi} dBm): قرّب الجوال من الراوتر أو استخدم مقوّي إشارة أو شبكة 5G.`);
    else push('bad', `إشارة الواي فاي سيئة جداً (${r.rssi} dBm): الجدران أو البعد هما السبب غالباً.`);
  }
  if (r.freq) push(r.freq > 4900 ? 'ok' : 'warn', r.freq > 4900 ? 'متصل بشبكة 5 غيغاهرتز (أسرع وأقل ازدحاماً).' : 'متصل بشبكة 2.4 غيغاهرتز: بطيئة ومزدحمة. إن وُجدت شبكة 5G فاتصل بها.');
  if (r.link != null && r.link > 0 && r.link < 100) push('warn', `سرعة الارتباط بالراوتر ${r.link} Mbps فقط: الإشارة أو الراوتر يحدّان السرعة.`);
  if (r.pingMs != null && r.pingMs >= 0) {
    if (r.pingMs > 150) push('bad', `التأخر عالٍ جداً (${r.pingMs}ms): الخط أو ازدحام الشبكة.`);
    else if (r.pingMs > 80) push('warn', `التأخر مرتفع (${r.pingMs}ms).`);
    else push('ok', `التأخر جيد (${r.pingMs}ms).`);
    if ((r.jitterMs ?? 0) > 100) push('warn', `التذبذب كبير (${r.jitterMs}ms): الاتصال غير مستقر (تشويش أو ازدحام).`);
  } else push('bad', 'تعذّر الوصول للإنترنت أثناء الفحص.');
  if (r.dnsMs != null && r.dnsMs > 400) push('warn', `استجابة DNS بطيئة (${r.dnsMs}ms): جرّب DNS آخر مثل 1.1.1.1 أو 8.8.8.8.`);
  if (r.down != null) {
    if (plan && plan > 0) {
      const ratio = r.down / plan;
      if (ratio < 0.3) push('bad', `سرعة التنزيل ${r.down} Mbps = ${Math.round(ratio * 100)}% من اشتراكك (${plan}): المشكلة كبيرة (إشارة أو راوتر أو الشركة).`);
      else if (ratio < 0.7) push('warn', `سرعة التنزيل ${r.down} Mbps = ${Math.round(ratio * 100)}% من اشتراكك (${plan}).`);
      else push('ok', `سرعة التنزيل ${r.down} Mbps قريبة من اشتراكك (${plan}).`);
    } else push(r.down < 10 ? 'bad' : r.down < 25 ? 'warn' : 'ok', `سرعة التنزيل ${r.down} Mbps.`);
  }
  if (r.up != null && r.up > 0 && r.down != null && r.up < r.down / 12) push('warn', `سرعة الرفع منخفضة (${r.up} Mbps).`);
  return r;
}
