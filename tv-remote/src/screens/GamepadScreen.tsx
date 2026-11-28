import React, { useEffect, useRef, useState } from 'react';
import { Animated, Platform, Pressable, ScrollView, StatusBar, TextInput, View, useWindowDimensions } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import Svg, { Circle, Path, Polygon, Rect } from 'react-native-svg';
import * as Haptics from 'expo-haptics';
import { Ionicons } from '@expo/vector-icons';
import * as ImagePicker from 'expo-image-picker';
import { Text } from '../components/Text';
import { useStore } from '../store';
import { useNav } from '../nav';
import { tv } from '../tv/manager';
import { Key } from '../tv/driver';
import { colors } from '../theme';
import GameBackground, { THEMES, Theme, fxPulse } from './GameFx';

// ===== يد ألعاب (Play TV): تنقلب الشاشة أفقياً وتبقى الجلسة متصلة بالتلفزيون =====
// ملاحظة: الأزرار تُرسل كأزرار ريموت (اتجاهات + A/B/X/Y + L1/R1...). الألعاب والتطبيقات اللي تقبل أزرار الريموت تشتغل،
// أما العصا التناظرية (Analog) فتُرسل كاتجاهات لأن بروتوكول الريموت ما يدعم محاور.

type Style = 'ps' | 'classic' | 'xbox' | 'stick' | 'joy' | 'pro' | 'neon';
const STYLES: { id: Style; name: string }[] = [
  { id: 'ps', name: 'PlayStation' },
  { id: 'classic', name: 'كلاسيك' },
  { id: 'xbox', name: 'Xbox' },
  { id: 'stick', name: 'دراع' },
  { id: 'joy', name: 'Joy-Con' },
  { id: 'pro', name: 'Pro' },
  { id: 'neon', name: 'Neon' },
];

const REPEAT_DELAY = 360;
const REPEAT_EVERY = 85;

// زر: يرسل عند اللمس، ويكرر عند الضغط المستمر (للاتجاهات فقط)
function Btn({
  k, repeat, size, w, h, radius, bg = '#2a2a2f', border = '#3c3c42', children, extra,
}: {
  k: Key; repeat?: boolean; size?: number; w?: number; h?: number; radius?: number;
  bg?: string; border?: string; children?: React.ReactNode; extra?: any;
}) {
  const [down, setDown] = useState(false);
  const t1 = useRef<ReturnType<typeof setTimeout> | null>(null);
  const t2 = useRef<ReturnType<typeof setInterval> | null>(null);
  const haptics = useStore((s) => s.haptics);
  const stop = () => {
    if (t1.current) clearTimeout(t1.current);
    if (t2.current) clearInterval(t2.current);
    t1.current = null; t2.current = null; setDown(false);
  };
  useEffect(() => stop, []);
  const press = () => {
    setDown(true);
    if (haptics && Platform.OS !== 'web') Haptics.impactAsync(Haptics.ImpactFeedbackStyle.Light).catch(() => {});
    tv.sendKey(k); fxPulse(1);
    if (repeat) t1.current = setTimeout(() => { t2.current = setInterval(() => tv.sendKey(k), REPEAT_EVERY); }, REPEAT_DELAY);
  };
  const W = w ?? size ?? 60, H = h ?? size ?? 60;
  const isDown = useRef(false);
  const begin = () => { if (isDown.current) return; isDown.current = true; press(); };
  const end = () => { if (!isDown.current) return; isDown.current = false; stop(); };
  // لمس خام (onTouchStart/End) بدل Pressable: يستجيب فوراً ويسمح بعدة أصابع بنفس الوقت (دراع + زر)
  return (
    <View
      onTouchStart={begin} onTouchEnd={end} onTouchCancel={end}
      style={{
        width: W, height: H, borderRadius: radius ?? Math.min(W, H) / 2, alignItems: 'center', justifyContent: 'center',
        backgroundColor: down ? '#55555e' : bg, borderWidth: down ? 2.5 : 1.5, borderColor: down ? '#ffffff' : border,
        transform: [{ scale: down ? 0.9 : 1 }],
        ...(down ? { boxShadow: `0 0 18px ${border === '#3c3c42' ? '#ffffff' : border}` } : {}),
        ...(extra ?? {}),
      }}
    >
      <View pointerEvents="none" style={{ alignItems: 'center', justifyContent: 'center' }}>{children}</View>
    </View>
  );
}

const Label = ({ t, s = 16, c = '#d8d8de' }: { t: string; s?: number; c?: string }) => (
  <Text style={{ color: c, fontSize: s, fontWeight: '800', lineHeight: s * 1.4 }}>{t}</Text>
);

// رموز PlayStation
function Glyph({ kind, color, size }: { kind: 'tri' | 'circle' | 'cross' | 'square'; color: string; size: number }) {
  return (
    <Svg width={size} height={size} viewBox="0 0 24 24" fill="none">
      {kind === 'tri' && <Polygon points="12,3.5 21.5,20 2.5,20" stroke={color} strokeWidth={2.6} strokeLinejoin="round" />}
      {kind === 'circle' && <Circle cx={12} cy={12} r={8.6} stroke={color} strokeWidth={2.6} />}
      {kind === 'cross' && <Path d="M4.5 4.5L19.5 19.5M19.5 4.5L4.5 19.5" stroke={color} strokeWidth={2.8} strokeLinecap="round" />}
      {kind === 'square' && <Rect x={4.5} y={4.5} width={15} height={15} rx={1.5} stroke={color} strokeWidth={2.6} />}
    </Svg>
  );
}

// صليب الاتجاهات (D-pad)
function DPadCross({ u, accent = '#9a9aa2' }: { u: number; accent?: string }) {
  const c = 62 * u, gap = 0;
  const arrow = (n: any) => <Ionicons name={n} size={26 * u} color={accent} />;
  return (
    <View style={{ width: c * 3, height: c * 3 }}>
      <View style={{ position: 'absolute', left: c, top: 0 }}><Btn k="up" repeat w={c} h={c} radius={12 * u}>{arrow('caret-up')}</Btn></View>
      <View style={{ position: 'absolute', left: c, top: c * 2 }}><Btn k="down" repeat w={c} h={c} radius={12 * u}>{arrow('caret-down')}</Btn></View>
      <View style={{ position: 'absolute', left: 0, top: c }}><Btn k="left" repeat w={c} h={c} radius={12 * u}>{arrow('caret-back')}</Btn></View>
      <View style={{ position: 'absolute', left: c * 2, top: c }}><Btn k="right" repeat w={c} h={c} radius={12 * u}>{arrow('caret-forward')}</Btn></View>
      <View style={{ position: 'absolute', left: c + gap, top: c + gap, width: c, height: c, backgroundColor: '#222226' }} />
    </View>
  );
}

// دراع (عصا): الكرة تتبع إصبعك بسلاسة (بدون إعادة رسم)، تدعم الاتجاهات المائلة، وتزيد السرعة كلما بعدت عن الوسط
function Stick({ u }: { u: number }) {
  const R = 78 * u, knob = 66 * u, maxR = R * 0.62;
  const pos = useRef(new Animated.ValueXY({ x: 0, y: 0 })).current;
  const glow = useRef(new Animated.Value(0)).current;
  const theme = useStore((s) => s.gameTheme);
  const accent = theme === 'war' ? '#ff6a2b' : theme === 'racing' ? '#22b8ff' : theme === 'adventure' ? '#3be8a0' : '#7a6cff';
  const [act, setAct] = useState<Key[]>([]);
  const cur = useRef<{ keys: Key[]; every: number; last: number }>({ keys: [], every: 100, last: 0 });
  const tick = useRef<ReturnType<typeof setInterval> | null>(null);
  const stopTick = () => { if (tick.current) clearInterval(tick.current); tick.current = null; cur.current = { keys: [], every: 100, last: 0 }; };
  useEffect(() => stopTick, []);
  const apply = (keys: Key[], ratio: number) => {
    const c = cur.current;
    const changed = keys.join() !== c.keys.join();
    c.keys = keys; c.every = 105 - 62 * ratio;   // 105ms قريب من الوسط → 43ms بأقصى الحافة
    if (changed) { setAct(keys); c.last = 0; }
    if (keys.length && !tick.current) {
      tick.current = setInterval(() => {
        const now = Date.now(), cc = cur.current;
        if (cc.keys.length && now - cc.last >= cc.every) { cc.last = now; cc.keys.forEach((k) => tv.sendKey(k)); fxPulse(0.5); }
      }, 15);
    }
    if (!keys.length) stopTick();
  };
  // لمس خام: الدراع يشتغل مع أزرار اليد بنفس الوقت (إصبع على الدراع وإصبع على زر)
  const tid = useRef<number | null>(null);
  const origin = useRef({ x: 0, y: 0 });
  const move = (dx: number, dy: number) => {
    const d = Math.hypot(dx, dy), f = d > maxR ? maxR / d : 1;
    pos.setValue({ x: dx * f, y: dy * f });
    const dead = R * 0.2;
    if (d < dead) { apply([], 0); return; }
    const thr = R * 0.26, keys: Key[] = [];
    if (dx > thr) keys.push('right'); else if (dx < -thr) keys.push('left');
    if (dy > thr) keys.push('down'); else if (dy < -thr) keys.push('up');
    if (!keys.length) keys.push(Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 'right' : 'left') : (dy > 0 ? 'down' : 'up'));
    apply(keys, Math.min(1, d / maxR));
  };
  const release = () => {
    tid.current = null; apply([], 0);
    Animated.spring(pos, { toValue: { x: 0, y: 0 }, useNativeDriver: false, friction: 6, tension: 180 }).start();
    Animated.timing(glow, { toValue: 0, duration: 200, useNativeDriver: false }).start();
  };
  const touch = {
    onTouchStart: (e: any) => {
      if (tid.current !== null) return;
      const t = e.nativeEvent.changedTouches[0];
      tid.current = t.identifier; origin.current = { x: t.pageX, y: t.pageY };
      Animated.timing(glow, { toValue: 1, duration: 120, useNativeDriver: false }).start();
    },
    onTouchMove: (e: any) => {
      if (tid.current === null) return;
      const t = (e.nativeEvent.touches as any[]).find((x) => x.identifier === tid.current);
      if (t) move(t.pageX - origin.current.x, t.pageY - origin.current.y);
    },
    onTouchEnd: (e: any) => { if (tid.current !== null && (e.nativeEvent.changedTouches as any[]).some((x) => x.identifier === tid.current)) release(); },
    onTouchCancel: () => { if (tid.current !== null) release(); },
  };
  const on = (k: Key) => act.includes(k);
  const ar = (n: any, k: Key, st: object) => <View style={[{ position: 'absolute' }, st]}><Ionicons name={n} size={(on(k) ? 20 : 16) * u} color={on(k) ? accent : '#5b5b64'} /></View>;
  return (
    <View {...touch} style={{ width: R * 2, height: R * 2, alignItems: 'center', justifyContent: 'center' }}>
      <Animated.View pointerEvents="none" style={{
        position: 'absolute', width: R * 2, height: R * 2, borderRadius: R, borderWidth: 2.5,
        borderColor: glow.interpolate({ inputRange: [0, 1], outputRange: ['#3a3a42', accent] }),
        backgroundColor: '#17171b',
        opacity: 1,
      }} />
      <View style={{ position: 'absolute', width: R * 1.5, height: R * 1.5, borderRadius: R * 0.75, borderWidth: 1, borderColor: '#2c2c33' }} />
      {ar('caret-up', 'up', { top: 7 * u })}
      {ar('caret-down', 'down', { bottom: 7 * u })}
      {ar('caret-back', 'left', { left: 7 * u })}
      {ar('caret-forward', 'right', { right: 7 * u })}
      <Animated.View style={{ width: knob, height: knob, borderRadius: knob / 2, transform: pos.getTranslateTransform(), boxShadow: `0 0 ${12 * u}px ${accent}88` } as any}>
        <LinearGradient colors={['#6a6a78', '#2c2c34']} start={{ x: 0.3, y: 0 }} end={{ x: 0.7, y: 1 }}
          style={{ flex: 1, borderRadius: knob / 2, borderWidth: 2, borderColor: act.length ? accent : '#5a5a64', alignItems: 'center', justifyContent: 'center' }}>
          <View style={{ width: knob * 0.42, height: knob * 0.42, borderRadius: knob * 0.21, backgroundColor: 'rgba(255,255,255,0.12)' }} />
        </LinearGradient>
      </Animated.View>
    </View>
  );
}

// التحكم بالحركة: أزرار اتجاهات (صليب) أو دراع دائري، حسب اختيار المستخدم من الأعلى
function Move({ u, accent }: { u: number; accent?: string }) {
  const mode = useStore((s) => s.moveMode);
  if (mode === 'stick') {
    const side = 62 * u * 3;
    return <View style={{ width: side, height: side, alignItems: 'center', justifyContent: 'center' }}><Stick u={u * 1.12} /></View>;
  }
  return <DPadCross u={u} accent={accent} />;
}

// ---------- التصاميم ----------
function PS({ u }: { u: number }) {
  const f = 58 * u;
  const face = (k: Key, kind: any, col: string) => <Btn k={k} size={f} bg="#232328" border={col + '88'}><Glyph kind={kind} color={col} size={f * 0.5} /></Btn>;
  return (
    <View style={{ flex: 1, justifyContent: 'center' }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 18 * u, marginBottom: 8 * u }}>
        <View style={{ gap: 6 * u }}>
          <Btn k="l2" w={110 * u} h={40 * u} radius={14 * u}><Label t="L2" /></Btn>
          <Btn k="l1" w={110 * u} h={34 * u} radius={14 * u}><Label t="L1" /></Btn>
        </View>
        <View style={{ gap: 6 * u, alignItems: 'flex-end' }}>
          <Btn k="r2" w={110 * u} h={40 * u} radius={14 * u}><Label t="R2" /></Btn>
          <Btn k="r1" w={110 * u} h={34 * u} radius={14 * u}><Label t="R1" /></Btn>
        </View>
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 24 * u }}>
        <Move u={u} />
        <View style={{ alignItems: 'center', gap: 14 * u }}>
          <View style={{ flexDirection: 'row', gap: 12 * u }}>
            <Btn k="select" w={74 * u} h={30 * u} radius={15 * u}><Label t="SHARE" s={12} /></Btn>
            <Btn k="start" w={74 * u} h={30 * u} radius={15 * u}><Label t="OPTIONS" s={12} /></Btn>
          </View>
          <Btn k="home" size={52 * u} bg="#1a2a4a" border="#4a74c8"><Ionicons name="logo-playstation" size={28 * u} color="#8fb2ff" /></Btn>
        </View>
        <View style={{ width: f * 3, height: f * 3 }}>
          <View style={{ position: 'absolute', left: f, top: 0 }}>{face('btn_y', 'tri', '#4fd1a5')}</View>
          <View style={{ position: 'absolute', left: f * 2, top: f }}>{face('btn_b', 'circle', '#ef5b5b')}</View>
          <View style={{ position: 'absolute', left: f, top: f * 2 }}>{face('btn_a', 'cross', '#6aa8ff')}</View>
          <View style={{ position: 'absolute', left: 0, top: f }}>{face('btn_x', 'square', '#e589c6')}</View>
        </View>
      </View>
    </View>
  );
}

function Classic({ u }: { u: number }) {
  return (
    <View style={{ flex: 1, justifyContent: 'center' }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 30 * u, marginBottom: 10 * u }}>
        <Btn k="l1" w={120 * u} h={36 * u} radius={10 * u}><Label t="L" /></Btn>
        <Btn k="r1" w={120 * u} h={36 * u} radius={10 * u}><Label t="R" /></Btn>
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 34 * u, backgroundColor: '#2b2b30', marginHorizontal: 14 * u, borderRadius: 26 * u, paddingVertical: 18 * u, borderWidth: 2, borderColor: '#3c3c44' }}>
        <Move u={u * 0.95} />
        <View style={{ alignItems: 'center', gap: 16 * u }}>
          <Label t="TV RAYMOND" s={13} c="#8a8a94" />
          <View style={{ flexDirection: 'row', gap: 16 * u }}>
            <Btn k="select" w={78 * u} h={28 * u} radius={14 * u} bg="#1b1b1f"><Label t="SELECT" s={11} /></Btn>
            <Btn k="start" w={78 * u} h={28 * u} radius={14 * u} bg="#1b1b1f"><Label t="START" s={11} /></Btn>
          </View>
        </View>
        <View style={{ flexDirection: 'row', gap: 22 * u, alignItems: 'center' }}>
          <View style={{ marginTop: 34 * u }}><Btn k="btn_b" size={72 * u} bg="#b3262f" border="#e04b55"><Label t="B" s={24} c="#fff" /></Btn></View>
          <View style={{ marginBottom: 34 * u }}><Btn k="btn_a" size={72 * u} bg="#b3262f" border="#e04b55"><Label t="A" s={24} c="#fff" /></Btn></View>
        </View>
      </View>
    </View>
  );
}

function Xbox({ u }: { u: number }) {
  const f = 56 * u;
  const lt = (k: Key, t: string) => <Btn k={k} w={104 * u} h={38 * u} radius={16 * u}><Label t={t} /></Btn>;
  const face = (k: Key, t: string, col: string) => <Btn k={k} size={f} bg={col + '30'} border={col}><Label t={t} s={22} c={col} /></Btn>;
  return (
    <View style={{ flex: 1, justifyContent: 'center' }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 18 * u, marginBottom: 8 * u }}>
        <View style={{ gap: 6 * u }}>{lt('l2', 'LT')}{lt('l1', 'LB')}</View>
        <View style={{ gap: 6 * u, alignItems: 'flex-end' }}>{lt('r2', 'RT')}{lt('r1', 'RB')}</View>
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 24 * u }}>
        <Move u={u} />
        <View style={{ alignItems: 'center', gap: 14 * u }}>
          <Btn k="home" size={54 * u} bg="#12301a" border="#3fbf5a"><Ionicons name="logo-xbox" size={28 * u} color="#5fe07c" /></Btn>
          <View style={{ flexDirection: 'row', gap: 12 * u }}>
            <Btn k="select" size={34 * u}><Ionicons name="copy-outline" size={16 * u} color="#ccc" /></Btn>
            <Btn k="start" size={34 * u}><Ionicons name="menu" size={18 * u} color="#ccc" /></Btn>
          </View>
        </View>
        <View style={{ width: f * 3, height: f * 3 }}>
          <View style={{ position: 'absolute', left: f, top: 0 }}>{face('btn_y', 'Y', '#f5c518')}</View>
          <View style={{ position: 'absolute', left: f * 2, top: f }}>{face('btn_b', 'B', '#ef5b5b')}</View>
          <View style={{ position: 'absolute', left: f, top: f * 2 }}>{face('btn_a', 'A', '#4fd16b')}</View>
          <View style={{ position: 'absolute', left: 0, top: f }}>{face('btn_x', 'X', '#4a90ff')}</View>
        </View>
      </View>
    </View>
  );
}

function StickPad({ u }: { u: number }) {
  const f = 54 * u;
  const face = (k: Key, t: string, col: string) => <Btn k={k} size={f} bg={col + '30'} border={col}><Label t={t} s={20} c={col} /></Btn>;
  return (
    <View style={{ flex: 1, justifyContent: 'center' }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 18 * u, marginBottom: 14 * u }}>
        <View style={{ flexDirection: 'row', gap: 8 * u }}>
          <Btn k="l1" w={80 * u} h={36 * u} radius={14 * u}><Label t="L1" /></Btn>
          <Btn k="l2" w={80 * u} h={36 * u} radius={14 * u}><Label t="L2" /></Btn>
        </View>
        <View style={{ flexDirection: 'row', gap: 8 * u }}>
          <Btn k="r2" w={80 * u} h={36 * u} radius={14 * u}><Label t="R2" /></Btn>
          <Btn k="r1" w={80 * u} h={36 * u} radius={14 * u}><Label t="R1" /></Btn>
        </View>
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 40 * u }}>
        <Stick u={u} />
        <View style={{ gap: 12 * u, alignItems: 'center' }}>
          <Btn k="home" size={46 * u}><Ionicons name="home" size={22 * u} color="#ccc" /></Btn>
          <View style={{ flexDirection: 'row', gap: 10 * u }}>
            <Btn k="select" w={64 * u} h={28 * u} radius={14 * u}><Label t="SELECT" s={11} /></Btn>
            <Btn k="start" w={64 * u} h={28 * u} radius={14 * u}><Label t="START" s={11} /></Btn>
          </View>
        </View>
        <View style={{ width: f * 3, height: f * 3 }}>
          <View style={{ position: 'absolute', left: f, top: 0 }}>{face('btn_y', 'Y', '#f5c518')}</View>
          <View style={{ position: 'absolute', left: f * 2, top: f }}>{face('btn_b', 'B', '#ef5b5b')}</View>
          <View style={{ position: 'absolute', left: f, top: f * 2 }}>{face('btn_a', 'A', '#4fd16b')}</View>
          <View style={{ position: 'absolute', left: 0, top: f }}>{face('btn_x', 'X', '#4a90ff')}</View>
        </View>
      </View>
    </View>
  );
}

// ---------- تصاميم احترافية ----------
const arrowIc = (n: any, size: number, c = '#e6e6ec') => <Ionicons name={n} size={size} color={c} />;

// Joy-Con: جانبين ملونين مثل Nintendo Switch
function Joy({ u: u0 }: { u: number }) {
  const u = u0 * 0.9;
  const BLUE = '#0ab9e6', RED = '#ff4554';
  const panel = (col: string) => ({
    flex: 1, backgroundColor: col + '22', borderWidth: 3, borderColor: col, borderRadius: 52 * u,
    paddingVertical: 12 * u, paddingHorizontal: 14 * u, alignItems: 'center' as const, gap: 8 * u,
    boxShadow: `0 0 ${18 * u}px ${col}66`,
  });
  const d = 46 * u;
  const dp = (k: Key, ic: string) => <Btn k={k} repeat size={d} bg="#16212a" border={BLUE}>{arrowIc(ic, 22 * u)}</Btn>;
  const fb = (k: Key, t: string) => <Btn k={k} size={d} bg="#2a1619" border={RED}><Label t={t} s={18} c="#fff" /></Btn>;
  return (
    <View style={{ flex: 1, flexDirection: 'row', alignItems: 'center', gap: 10 * u, paddingHorizontal: 10 * u }}>
      <View style={panel(BLUE)}>
        <View style={{ flexDirection: 'row', gap: 8 * u }}>
          <Btn k="l2" w={74 * u} h={30 * u} radius={14 * u} border={BLUE}><Label t="ZL" s={13} /></Btn>
          <Btn k="l1" w={74 * u} h={30 * u} radius={14 * u} border={BLUE}><Label t="L" s={13} /></Btn>
        </View>
        <Stick u={u * 0.85} />
        <View style={{ width: d * 3, height: d * 2.2 }}>
          <View style={{ position: 'absolute', left: d, top: 0 }}>{dp('up', 'caret-up')}</View>
          <View style={{ position: 'absolute', left: 0, top: d * 0.6 }}>{dp('left', 'caret-back')}</View>
          <View style={{ position: 'absolute', left: d * 2, top: d * 0.6 }}>{dp('right', 'caret-forward')}</View>
          <View style={{ position: 'absolute', left: d, top: d * 1.2 }}>{dp('down', 'caret-down')}</View>
        </View>
      </View>
      <View style={{ alignItems: 'center', gap: 14 * u, width: 96 * u }}>
        <Btn k="select" size={38 * u}><Ionicons name="remove" size={22 * u} color="#ccc" /></Btn>
        <Btn k="home" size={52 * u} bg="#1a1a1d" border="#9a9aa4"><Ionicons name="home" size={24 * u} color="#ddd" /></Btn>
        <Btn k="start" size={38 * u}><Ionicons name="add" size={22 * u} color="#ccc" /></Btn>
      </View>
      <View style={panel(RED)}>
        <View style={{ flexDirection: 'row', gap: 8 * u }}>
          <Btn k="r1" w={74 * u} h={30 * u} radius={14 * u} border={RED}><Label t="R" s={13} /></Btn>
          <Btn k="r2" w={74 * u} h={30 * u} radius={14 * u} border={RED}><Label t="ZR" s={13} /></Btn>
        </View>
        <View style={{ width: d * 3, height: d * 2.2, marginTop: 4 * u }}>
          <View style={{ position: 'absolute', left: d, top: 0 }}>{fb('btn_x', 'X')}</View>
          <View style={{ position: 'absolute', left: 0, top: d * 0.6 }}>{fb('btn_y', 'Y')}</View>
          <View style={{ position: 'absolute', left: d * 2, top: d * 0.6 }}>{fb('btn_a', 'A')}</View>
          <View style={{ position: 'absolute', left: d, top: d * 1.2 }}>{fb('btn_b', 'B')}</View>
        </View>
        <View style={{ height: 70 * u, justifyContent: 'flex-end' }}><Label t="TV RAYMOND" s={12} c={RED} /></View>
      </View>
    </View>
  );
}

// Pro: جسم يد حقيقي مع قبضتين ولوحة لمس (لمسها = OK)
function Pro({ u: u0 }: { u: number }) {
  const u = u0 * 1.05;
  const f = 50 * u;
  const face = (k: Key, kind: any, col: string) => <Btn k={k} size={f} bg="#15151a" border={col + '99'}><Glyph kind={kind} color={col} size={f * 0.5} /></Btn>;
  const W = 760 * u;
  const grip = { position: 'absolute' as const, bottom: 0, width: 190 * u, height: 210 * u, borderRadius: 100 * u };
  const sh = (k: Key, t: string) => <Btn k={k} w={74 * u} h={34 * u} radius={14 * u} bg="#2b2f3a" border="#5a6070"><Label t={t} s={13} c="#fff" /></Btn>;
  return (
    <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center' }}>
      <View style={{ width: W, height: 300 * u }}>
        <LinearGradient colors={['#f4f6fa', '#b9bfcd']} style={[grip, { left: 10 * u }]} />
        <LinearGradient colors={['#f4f6fa', '#b9bfcd']} style={[grip, { right: 10 * u }]} />
        <LinearGradient colors={['#fbfcff', '#cfd4de']} start={{ x: 0.5, y: 0 }} end={{ x: 0.5, y: 1 }}
          style={{ position: 'absolute', left: 0, right: 0, top: 36 * u, height: 190 * u, borderRadius: 95 * u, borderWidth: 2, borderColor: '#9aa1b0' }} />
        <View style={{ position: 'absolute', left: 36 * u, top: 0, flexDirection: 'row', gap: 6 * u }}>{sh('l2', 'L2')}{sh('l1', 'L1')}</View>
        <View style={{ position: 'absolute', right: 36 * u, top: 0, flexDirection: 'row', gap: 6 * u }}>{sh('r1', 'R1')}{sh('r2', 'R2')}</View>
        <View style={{ position: 'absolute', left: 64 * u, top: 78 * u }}><Move u={u * 0.62} accent="#cfd3df" /></View>
        <View style={{ position: 'absolute', right: 52 * u, top: 74 * u, width: f * 3, height: f * 3 }}>
          <View style={{ position: 'absolute', left: f, top: 0 }}>{face('btn_y', 'tri', '#4fd1a5')}</View>
          <View style={{ position: 'absolute', left: f * 2, top: f }}>{face('btn_b', 'circle', '#ef5b5b')}</View>
          <View style={{ position: 'absolute', left: f, top: f * 2 }}>{face('btn_a', 'cross', '#6aa8ff')}</View>
          <View style={{ position: 'absolute', left: 0, top: f }}>{face('btn_x', 'square', '#e589c6')}</View>
        </View>
        <View style={{ position: 'absolute', left: W / 2 - 100 * u, top: 62 * u, width: 200 * u }}>
          <View style={{ height: 5 * u, borderRadius: 3, backgroundColor: '#3b82ff', marginBottom: 6 * u, marginHorizontal: 30 * u, boxShadow: `0 0 ${10 * u}px #3b82ff` } as any} />
          <Btn k="ok" w={200 * u} h={92 * u} radius={22 * u} bg="#17171c" border="#3a3a44"><Label t="OK" s={14} c="#7d7d88" /></Btn>
        </View>
        <View style={{ position: 'absolute', left: W / 2 - 100 * u, top: 178 * u, width: 200 * u, flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
          <Btn k="select" w={52 * u} h={22 * u} radius={11 * u} bg="#2b2f3a" border="#5a6070"><Label t="SHARE" s={9} c="#fff" /></Btn>
          <Btn k="home" size={40 * u} bg="#15151a" border="#3a3a44"><Ionicons name="logo-playstation" size={22 * u} color="#8fb2ff" /></Btn>
          <Btn k="start" w={52 * u} h={22 * u} radius={11 * u} bg="#2b2f3a" border="#5a6070"><Label t="OPT" s={9} c="#fff" /></Btn>
        </View>
      </View>
    </View>
  );
}

// Neon: أزرار متوهجة
function Neon({ u }: { u: number }) {
  const moveMode = useStore((s) => s.moveMode);
  const f = 56 * u;
  const CY = '#22e6ff', MG = '#ff3df2', YE = '#ffe94d', GR = '#47ff8a';
  const glow = (c: string) => ({ boxShadow: `0 0 ${14 * u}px ${c}aa` });
  const face = (k: Key, t: string, c: string) => <Btn k={k} size={f} bg="#0b0b10" border={c} extra={glow(c)}><Label t={t} s={20} c={c} /></Btn>;
  const sh = (k: Key, t: string, c: string) => <Btn k={k} w={104 * u} h={36 * u} radius={18 * u} bg="#0b0b10" border={c} extra={glow(c)}><Label t={t} s={14} c={c} /></Btn>;
  const c = 60 * u;
  const dp = (k: Key, ic: string, style: object) => (
    <View style={[{ position: 'absolute' }, style]}><Btn k={k} repeat w={c} h={c} radius={14 * u} bg="#0b0b10" border={CY} extra={glow(CY)}>{arrowIc(ic, 26 * u, CY)}</Btn></View>
  );
  return (
    <View style={{ flex: 1, justifyContent: 'center' }}>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 22 * u, marginBottom: 12 * u }}>
        <View style={{ flexDirection: 'row', gap: 10 * u }}>{sh('l2', 'L2', MG)}{sh('l1', 'L1', MG)}</View>
        <View style={{ flexDirection: 'row', gap: 10 * u }}>{sh('r1', 'R1', MG)}{sh('r2', 'R2', MG)}</View>
      </View>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 30 * u }}>
        {moveMode === 'stick' ? (
          <View style={{ width: c * 3, height: c * 3, alignItems: 'center', justifyContent: 'center' }}><Stick u={u * 1.12} /></View>
        ) : (
          <View style={{ width: c * 3, height: c * 3 }}>
            {dp('up', 'caret-up', { left: c, top: 0 })}
            {dp('left', 'caret-back', { left: 0, top: c })}
            {dp('right', 'caret-forward', { left: c * 2, top: c })}
            {dp('down', 'caret-down', { left: c, top: c * 2 })}
          </View>
        )}
        <View style={{ alignItems: 'center', gap: 14 * u }}>
          <Btn k="home" size={54 * u} bg="#0b0b10" border={GR} extra={glow(GR)}><Ionicons name="home" size={24 * u} color={GR} /></Btn>
          <View style={{ flexDirection: 'row', gap: 12 * u }}>
            <Btn k="select" w={70 * u} h={28 * u} radius={14 * u} bg="#0b0b10" border="#8a8a98"><Label t="SELECT" s={11} /></Btn>
            <Btn k="start" w={70 * u} h={28 * u} radius={14 * u} bg="#0b0b10" border="#8a8a98"><Label t="START" s={11} /></Btn>
          </View>
        </View>
        <View style={{ width: f * 3, height: f * 3 }}>
          <View style={{ position: 'absolute', left: f, top: 0 }}>{face('btn_y', 'Y', YE)}</View>
          <View style={{ position: 'absolute', left: f * 2, top: f }}>{face('btn_b', 'B', MG)}</View>
          <View style={{ position: 'absolute', left: f, top: f * 2 }}>{face('btn_a', 'A', GR)}</View>
          <View style={{ position: 'absolute', left: 0, top: f }}>{face('btn_x', 'X', CY)}</View>
        </View>
      </View>
    </View>
  );
}

// مكتبة ألعاب (حزم أندرويد المعروفة). ما يمكن اكتشاف الألعاب المثبتة تلقائياً عبر بروتوكول الريموت، فنعرض الشائع وتقدر تضيف لعبتك.
type Game = { id: string; name: string; pkg: string; theme: 'war' | 'racing' | 'adventure' };
const CATALOG: Game[] = [
  { id: 'mc5', name: 'Modern Combat 5', pkg: 'com.gameloft.android.ANMP.GloftMBHM', theme: 'war' },
  { id: 'dt2', name: 'Dead Trigger 2', pkg: 'com.madfingergames.deadtrigger2', theme: 'war' },
  { id: 'cod', name: 'Call of Duty Mobile', pkg: 'com.activision.callofduty.shooter', theme: 'war' },
  { id: 'pubg', name: 'PUBG Mobile', pkg: 'com.tencent.ig', theme: 'war' },
  { id: 'ff', name: 'Free Fire', pkg: 'com.dts.freefireth', theme: 'war' },
  { id: 'a9', name: 'Asphalt 9', pkg: 'com.gameloft.android.ANMP.GloftA9HM', theme: 'racing' },
  { id: 'rr3', name: 'Real Racing 3', pkg: 'com.ea.games.r3_row', theme: 'racing' },
  { id: 'hcr2', name: 'Hill Climb Racing 2', pkg: 'com.fingersoft.hcr2', theme: 'racing' },
  { id: 'mc', name: 'Minecraft', pkg: 'com.mojang.minecraftpe', theme: 'adventure' },
  { id: 'subway', name: 'Subway Surfers', pkg: 'com.kiloo.subwaysurf', theme: 'adventure' },
  { id: 'crossy', name: 'Crossy Road', pkg: 'com.yodo1.crossyroad', theme: 'adventure' },
];
const GENRE_ICON: Record<string, any> = { war: 'flame', racing: 'speedometer', adventure: 'leaf' };
const GENRE_NAME: Record<string, string> = { war: 'حرب', racing: 'سباق', adventure: 'مغامرات' };
const GENRE_COLOR: Record<string, string> = { war: '#ff6a2b', racing: '#22b8ff', adventure: '#3be8a0' };

function GamesSheet({ onClose, onPick }: { onClose: () => void; onPick: (g: Game) => void }) {
  const custom = useStore((s) => s.customGames);
  const set = useStore((s) => s.set);
  const images = useStore((s) => s.gameImages);
  const pickImage = async (g: Game) => {
    try {
      const r = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], quality: 0.7 });
      if (!r.canceled && r.assets[0]) set({ gameImages: { ...images, [g.id]: r.assets[0].uri } });
    } catch {}
  };
  const [adding, setAdding] = useState(false);
  const [name, setName] = useState('');
  const [pkg, setPkg] = useState('');
  const [theme, setTheme] = useState<Game['theme']>('war');
  const all = [...CATALOG, ...custom];
  const save = () => {
    if (!name.trim() || !pkg.trim()) return;
    set({ customGames: [...custom, { id: 'c' + Date.now(), name: name.trim(), pkg: pkg.trim(), theme }] });
    setName(''); setPkg(''); setAdding(false);
  };
  const input = { color: '#fff', fontSize: 15, backgroundColor: '#1c1c22', borderRadius: 12, paddingHorizontal: 12, paddingVertical: 8, minWidth: 190, borderWidth: 1, borderColor: '#34343c' } as const;
  return (
    <View style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0, backgroundColor: 'rgba(8,8,12,0.95)', paddingTop: 10, paddingHorizontal: 14 }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', height: 40 }}>
        <Pressable onPress={onClose} hitSlop={12}><Ionicons name="close" size={28} color="#eee" /></Pressable>
        <Text style={{ color: '#fff', fontSize: 20, fontWeight: '800' }}>ألعابي</Text>
        <Pressable onPress={() => setAdding(!adding)} style={{ paddingHorizontal: 12, paddingVertical: 5, borderRadius: 14, backgroundColor: '#5b4bd6' }}>
          <Text style={{ color: '#fff', fontSize: 14, fontWeight: '700' }}>{adding ? 'إلغاء' : '+ أضف لعبة'}</Text>
        </Pressable>
      </View>
      {adding ? (
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10, alignItems: 'center', marginTop: 12 }}>
          <TextInput value={name} onChangeText={setName} placeholder="اسم اللعبة" placeholderTextColor="#777" style={input} />
          <TextInput value={pkg} onChangeText={setPkg} placeholder="اسم الحزمة com.game.name" placeholderTextColor="#777" autoCapitalize="none" autoCorrect={false} style={[input, { minWidth: 260 }]} />
          {(['war', 'racing', 'adventure'] as const).map((t) => (
            <Pressable key={t} onPress={() => setTheme(t)} style={{ paddingHorizontal: 12, paddingVertical: 6, borderRadius: 14, backgroundColor: theme === t ? GENRE_COLOR[t] : '#222227' }}>
              <Text style={{ color: theme === t ? '#000' : '#fff', fontSize: 13, fontWeight: '800' }}>{GENRE_NAME[t]}</Text>
            </Pressable>
          ))}
          <Pressable onPress={save} style={{ paddingHorizontal: 16, paddingVertical: 7, borderRadius: 14, backgroundColor: '#2fbf71' }}><Text style={{ color: '#fff', fontSize: 14, fontWeight: '800' }}>حفظ</Text></Pressable>
        </View>
      ) : (
        <Text style={{ color: '#8a8a94', fontSize: 12.5, marginTop: 6, textAlign: 'right' }}>
          اختر لعبة لتفتحها على التلفزيون وتتغير الخلفية حسب نوعها. التطبيق ما يقدر يكتشف ألعاب التلفزيون المثبتة تلقائياً، فأضف لعبتك بحزمتها إذا ما لقيتها.
        </Text>
      )}
      <ScrollView style={{ marginTop: 10 }} contentContainerStyle={{ flexDirection: 'row', flexWrap: 'wrap', gap: 10, paddingBottom: 20 }}>
        {all.map((g) => (
          <Pressable key={g.id} onPress={() => onPick(g)}
            style={({ pressed }) => ({ width: 190, flexDirection: 'row', alignItems: 'center', gap: 10, padding: 12, borderRadius: 16, backgroundColor: pressed ? '#2c2c34' : '#1b1b21', borderWidth: 1.5, borderColor: GENRE_COLOR[g.theme] + '77' })}>
            <View style={{ width: 38, height: 38, borderRadius: 19, backgroundColor: GENRE_COLOR[g.theme] + '2a', alignItems: 'center', justifyContent: 'center' }}>
              <Ionicons name={GENRE_ICON[g.theme]} size={20} color={GENRE_COLOR[g.theme]} />
            </View>
            <View style={{ flex: 1 }}>
              <Text numberOfLines={1} style={{ color: '#fff', fontSize: 14, fontWeight: '800' }}>{g.name}</Text>
              <Text style={{ color: '#8a8a94', fontSize: 12 }}>{GENRE_NAME[g.theme]}</Text>
            </View>
            <Pressable onPress={() => pickImage(g)} hitSlop={8} accessibilityLabel="صورة خلفية">
              <Ionicons name={images[g.id] ? 'image' : 'image-outline'} size={22} color={images[g.id] ? '#3be8a0' : '#8a8a94'} />
            </Pressable>
          </Pressable>
        ))}
      </ScrollView>
    </View>
  );
}

export default function GamepadScreen() {
  const nav = useNav();
  const style = useStore((s) => s.gamepadStyle);
  const set = useStore((s) => s.set);
  const conn = useStore((s) => s.conn);
  const moveMode = useStore((s) => s.moveMode);
  const theme = useStore((s) => s.gameTheme) as Theme;
  const device = useStore((s) => s.devices.find((d) => d.id === s.activeId));
  const gameImages = useStore((s) => s.gameImages);
  const activeId = useStore((s) => s.activeGame);
  const customGames = useStore((s) => s.customGames);
  const activeGame = [...CATALOG, ...customGames].find((g) => g.id === activeId);
  const [games, setGames] = useState(false);
  const [toast, setToast] = useState('');
  const { width, height } = useWindowDimensions();
  // الشاشة تنقلب أفقياً عند فتح اليد وترجع عمودية عند الإغلاق
  useEffect(() => {
    let SO: any = null;
    try { SO = require('expo-screen-orientation'); } catch {}
    SO?.lockAsync?.(SO.OrientationLock.LANDSCAPE).catch?.(() => {});
    return () => { SO?.lockAsync?.(SO.OrientationLock.PORTRAIT_UP).catch?.(() => {}); };
  }, []);
  // وضع ملء الشاشة: نخفي شريط الحالة وشريط التنقل حتى ما يغطون الأزرار
  useEffect(() => {
    let NB: any = null;
    try { NB = require('expo-navigation-bar'); } catch {}
    try { StatusBar.setHidden(true, 'none'); } catch {}
    try { NB?.setVisibilityAsync?.('hidden')?.catch?.(() => {}); } catch {}
    return () => {
      try { StatusBar.setHidden(false, 'none'); } catch {}
      try { NB?.setVisibilityAsync?.('visible')?.catch?.(() => {}); } catch {}
    };
  }, []);
  // المقاسات تُحسب من مساحة المحتوى الفعلية (بعد خصم الترويسة) وليس من النافذة، حتى تتوزع الأزرار بنفس المقاسات
  const [box, setBox] = useState({ w: 0, h: 0 });
  const u = box.w && box.h
    ? Math.max(0.5, Math.min(box.w / 880, box.h / 330, 1.4))
    : Math.max(0.55, Math.min(Math.max(width, height) / 880, Math.min(width, height) / 400, 1.25));
  const dot = conn === 'connected' ? colors.green : conn === 'connecting' ? '#f5a623' : colors.red;
  const th = THEMES.find((t) => t.id === theme) ?? THEMES[0];
  const nextTheme = () => set({ gameTheme: THEMES[(THEMES.findIndex((t) => t.id === theme) + 1) % THEMES.length].id });
  const pick = (g: Game) => {
    tv.launchPackage(g.pkg);
    set({ gameTheme: g.theme, activeGame: g.id });
    setGames(false);
    setToast(`تم إرسال «${g.name}» للتلفزيون`);
    setTimeout(() => setToast(''), 2600);
  };
  const reconnect = () => {
    if (device) tv.connect(device);
    else { nav.pop(); setTimeout(() => nav.push('tvPicker'), 50); }
  };
  const chip = (on: boolean) => ({ paddingHorizontal: 11, paddingVertical: 4, borderRadius: 14, backgroundColor: on ? '#5b4bd6' : '#222227' });
  return (
    <View style={{ flex: 1, backgroundColor: '#0d0d0f' }}>
      <GameBackground theme={theme} image={activeGame ? gameImages[activeGame.id] : undefined} title={activeGame?.name} />
      <View style={{ flex: 1, paddingTop: 8, paddingHorizontal: 12, paddingBottom: 6 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', height: 44, gap: 10 }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8, flexShrink: 1 }}>
            <Pressable onPress={nav.pop} hitSlop={14} style={{ padding: 6 }}><Ionicons name="close" size={28} color="#eee" /></Pressable>
            <View style={{ width: 9, height: 9, borderRadius: 5, backgroundColor: dot }} />
            <Text numberOfLines={1} style={{ color: '#fff', fontSize: 15, fontWeight: '800', flexShrink: 1 }}>{device?.name ?? 'غير متصل'}</Text>
          </View>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ flexGrow: 0, maxWidth: '72%' }} contentContainerStyle={{ gap: 6, alignItems: 'center' }}>
            {/* الحركة: أزرار اتجاهات أو دراع دائري */}
            <View style={{ flexDirection: 'row', backgroundColor: '#1a1a1f', borderRadius: 16, padding: 2 }}>
              <Pressable onPress={() => set({ moveMode: 'dpad' })} style={chip(moveMode === 'dpad')} accessibilityLabel="أزرار الاتجاهات"><Ionicons name="add" size={18} color="#fff" /></Pressable>
              <Pressable onPress={() => set({ moveMode: 'stick' })} style={chip(moveMode === 'stick')} accessibilityLabel="دراع"><Ionicons name="radio-button-on" size={18} color="#fff" /></Pressable>
            </View>
            <Pressable onPress={() => setGames(true)} style={{ flexDirection: 'row', alignItems: 'center', gap: 5, paddingHorizontal: 11, paddingVertical: 4, borderRadius: 14, backgroundColor: '#2fbf71' }}>
              <Ionicons name="game-controller" size={16} color="#fff" /><Text style={{ color: '#fff', fontSize: 13, fontWeight: '800' }}>ألعابي</Text>
            </Pressable>
            <Pressable onPress={nextTheme} style={{ flexDirection: 'row', alignItems: 'center', gap: 5, paddingHorizontal: 11, paddingVertical: 4, borderRadius: 14, backgroundColor: '#222227', borderWidth: 1.5, borderColor: th.accent }}>
              <Ionicons name={th.icon as any} size={16} color={th.accent} /><Text style={{ color: '#fff', fontSize: 13, fontWeight: '700' }}>{th.name}</Text>
            </Pressable>
            {STYLES.map((s) => (
              <Pressable key={s.id} onPress={() => set({ gamepadStyle: s.id })} style={chip(style === s.id)}>
                <Text style={{ color: '#fff', fontSize: 13, fontWeight: '700' }}>{s.name}</Text>
              </Pressable>
            ))}
          </ScrollView>
        </View>
        {conn !== 'connected' && (
          <Pressable onPress={reconnect} style={{ alignSelf: 'center', flexDirection: 'row', gap: 8, alignItems: 'center', backgroundColor: 'rgba(192,57,43,0.92)', paddingHorizontal: 16, paddingVertical: 5, borderRadius: 16, marginTop: 2 }}>
            <Ionicons name="warning" size={16} color="#fff" />
            <Text style={{ color: '#fff', fontSize: 13.5, fontWeight: '800' }}>{device ? (conn === 'connecting' ? 'جاري الاتصال بالتلفزيون…' : 'غير متصل بالتلفزيون — اضغط للاتصال') : 'ما في تلفزيون مختار — اضغط لاختياره'}</Text>
          </Pressable>
        )}
        <View style={{ flex: 1 }} onLayout={(e) => setBox({ w: e.nativeEvent.layout.width, h: e.nativeEvent.layout.height })}>
        {style === 'ps' ? <PS u={u} /> : style === 'classic' ? <Classic u={u} /> : style === 'xbox' ? <Xbox u={u} /> : style === 'joy' ? <Joy u={u} /> : style === 'pro' ? <Pro u={u} /> : style === 'neon' ? <Neon u={u} /> : <StickPad u={u} />}
        </View>
      </View>
      {toast ? (
        <View pointerEvents="none" style={{ position: 'absolute', top: 54, alignSelf: 'center', backgroundColor: 'rgba(30,30,36,0.95)', paddingHorizontal: 16, paddingVertical: 7, borderRadius: 16 }}>
          <Text style={{ color: '#fff', fontSize: 14, fontWeight: '700' }}>{toast}</Text>
        </View>
      ) : null}
      {games && <GamesSheet onClose={() => setGames(false)} onPick={pick} />}
    </View>
  );
}
