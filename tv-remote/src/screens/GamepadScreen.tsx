import React, { useEffect, useRef, useState } from 'react';
import { PanResponder, Platform, Pressable, ScrollView, View, useWindowDimensions } from 'react-native';
import Svg, { Circle, Path, Polygon, Rect } from 'react-native-svg';
import * as Haptics from 'expo-haptics';
import { Ionicons } from '@expo/vector-icons';
import { Text } from '../components/Text';
import { useStore } from '../store';
import { useNav } from '../nav';
import { tv } from '../tv/manager';
import { Key } from '../tv/driver';
import { colors } from '../theme';

// ===== يد ألعاب (Play TV): تنقلب الشاشة أفقياً وتبقى الجلسة متصلة بالتلفزيون =====
// ملاحظة: الأزرار تُرسل كأزرار ريموت (اتجاهات + A/B/X/Y + L1/R1...). الألعاب والتطبيقات اللي تقبل أزرار الريموت تشتغل،
// أما العصا التناظرية (Analog) فتُرسل كاتجاهات لأن بروتوكول الريموت ما يدعم محاور.

type Style = 'ps' | 'classic' | 'xbox' | 'stick';
const STYLES: { id: Style; name: string }[] = [
  { id: 'ps', name: 'PlayStation' },
  { id: 'classic', name: 'كلاسيك' },
  { id: 'xbox', name: 'Xbox' },
  { id: 'stick', name: 'دراع' },
];

const REPEAT_DELAY = 360;
const REPEAT_EVERY = 85;

// زر: يرسل عند اللمس، ويكرر عند الضغط المستمر (للاتجاهات فقط)
function Btn({
  k, repeat, size, w, h, radius, bg = '#2a2a2f', border = '#3c3c42', children,
}: {
  k: Key; repeat?: boolean; size?: number; w?: number; h?: number; radius?: number;
  bg?: string; border?: string; children?: React.ReactNode;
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
    tv.sendKey(k);
    if (repeat) t1.current = setTimeout(() => { t2.current = setInterval(() => tv.sendKey(k), REPEAT_EVERY); }, REPEAT_DELAY);
  };
  const W = w ?? size ?? 60, H = h ?? size ?? 60;
  return (
    <Pressable
      onPressIn={press} onPressOut={stop}
      style={{
        width: W, height: H, borderRadius: radius ?? Math.min(W, H) / 2, alignItems: 'center', justifyContent: 'center',
        backgroundColor: down ? '#4a4a52' : bg, borderWidth: 1.5, borderColor: border,
        transform: [{ scale: down ? 0.94 : 1 }],
      }}
    >
      {children}
    </Pressable>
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

// دراع (عصا تناظرية): اسحب لتحريك الاتجاهات، وتكرر ما دمت ماسكها
function Stick({ u }: { u: number }) {
  const R = 78 * u, knob = 64 * u;
  const [pos, setPos] = useState({ x: 0, y: 0 });
  const dir = useRef<Key | null>(null);
  const timer = useRef<ReturnType<typeof setInterval> | null>(null);
  const stopT = () => { if (timer.current) clearInterval(timer.current); timer.current = null; dir.current = null; };
  useEffect(() => stopT, []);
  const setDir = (k: Key | null) => {
    if (k === dir.current) return;
    stopT();
    if (!k) return;
    dir.current = k; tv.sendKey(k);
    timer.current = setInterval(() => dir.current && tv.sendKey(dir.current), 95);
  };
  const pan = useRef(PanResponder.create({
    onStartShouldSetPanResponder: () => true,
    onMoveShouldSetPanResponder: () => true,
    onPanResponderTerminationRequest: () => false,
    onPanResponderMove: (_, g) => {
      const d = Math.hypot(g.dx, g.dy), max = R * 0.62;
      const k = d > R * 0.28 ? (Math.abs(g.dx) > Math.abs(g.dy) ? (g.dx > 0 ? 'right' : 'left') : (g.dy > 0 ? 'down' : 'up')) as Key : null;
      setDir(k);
      const f = d > max ? max / d : 1;
      setPos({ x: g.dx * f, y: g.dy * f });
    },
    onPanResponderRelease: () => { setDir(null); setPos({ x: 0, y: 0 }); },
    onPanResponderTerminate: () => { setDir(null); setPos({ x: 0, y: 0 }); },
  })).current;
  return (
    <View {...pan.panHandlers} style={{ width: R * 2, height: R * 2, borderRadius: R, backgroundColor: '#1d1d21', borderWidth: 2, borderColor: '#3a3a42', alignItems: 'center', justifyContent: 'center' }}>
      <View style={{ position: 'absolute', top: 6 * u }}><Ionicons name="caret-up" size={16 * u} color="#55555c" /></View>
      <View style={{ position: 'absolute', bottom: 6 * u }}><Ionicons name="caret-down" size={16 * u} color="#55555c" /></View>
      <View style={{ position: 'absolute', left: 6 * u }}><Ionicons name="caret-back" size={16 * u} color="#55555c" /></View>
      <View style={{ position: 'absolute', right: 6 * u }}><Ionicons name="caret-forward" size={16 * u} color="#55555c" /></View>
      <View style={{ width: knob, height: knob, borderRadius: knob / 2, backgroundColor: '#35353c', borderWidth: 2, borderColor: '#5a5a64', transform: [{ translateX: pos.x }, { translateY: pos.y }] }} />
    </View>
  );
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
        <DPadCross u={u} />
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
        <DPadCross u={u * 0.95} />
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
        <DPadCross u={u} />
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

export default function GamepadScreen() {
  const nav = useNav();
  const style = useStore((s) => s.gamepadStyle);
  const set = useStore((s) => s.set);
  const conn = useStore((s) => s.conn);
  const device = useStore((s) => s.devices.find((d) => d.id === s.activeId));
  const { width, height } = useWindowDimensions();
  // الشاشة تنقلب أفقياً عند فتح اليد وترجع عمودية عند الإغلاق
  useEffect(() => {
    let SO: any = null;
    try { SO = require('expo-screen-orientation'); } catch {}
    SO?.lockAsync?.(SO.OrientationLock.LANDSCAPE).catch?.(() => {});
    return () => { SO?.lockAsync?.(SO.OrientationLock.PORTRAIT_UP).catch?.(() => {}); };
  }, []);
  const land = Math.max(width, height), port = Math.min(width, height);
  const u = Math.max(0.55, Math.min(land / 880, port / 400, 1.25));
  const dot = conn === 'connected' ? colors.green : conn === 'connecting' ? '#f5a623' : colors.red;
  return (
    <View style={{ flex: 1, backgroundColor: '#0d0d0f', paddingTop: 8, paddingHorizontal: 12, paddingBottom: 6 }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', height: 44 }}>
        <Pressable onPress={nav.pop} hitSlop={14} style={{ padding: 6 }}><Ionicons name="close" size={28} color="#eee" /></Pressable>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
          <View style={{ width: 9, height: 9, borderRadius: 5, backgroundColor: dot }} />
          <Text numberOfLines={1} style={{ color: '#fff', fontSize: 16, fontWeight: '800' }}>{device?.name ?? 'غير متصل'}</Text>
          <Text style={{ color: '#7d7d86', fontSize: 13 }}>· Play TV</Text>
        </View>
        <ScrollView horizontal showsHorizontalScrollIndicator={false} style={{ flexGrow: 0, maxWidth: '45%' }} contentContainerStyle={{ gap: 6, alignItems: 'center' }}>
          {STYLES.map((s) => (
            <Pressable key={s.id} onPress={() => set({ gamepadStyle: s.id })}
              style={{ paddingHorizontal: 12, paddingVertical: 4, borderRadius: 14, backgroundColor: style === s.id ? '#5b4bd6' : '#222227' }}>
              <Text style={{ color: '#fff', fontSize: 13, fontWeight: '700' }}>{s.name}</Text>
            </Pressable>
          ))}
        </ScrollView>
      </View>
      {style === 'ps' ? <PS u={u} /> : style === 'classic' ? <Classic u={u} /> : style === 'xbox' ? <Xbox u={u} /> : <StickPad u={u} />}
    </View>
  );
}
