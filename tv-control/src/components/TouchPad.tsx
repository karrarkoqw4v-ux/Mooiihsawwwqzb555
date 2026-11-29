import React, { useRef, useState } from 'react';
import { PanResponder, View } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { Text } from './Text';
import { useSendKey } from './common';
import { Key } from '../tv/driver';

const STEP = 22; // كل 22 بكسل سحب = ضغطة اتجاه (حساسية عالية مثل الماوس)

// سطح لمس بنمط ريموت Apple TV: اسحب للتنقل، المس للاختيار
export default function TouchPad({ size = 270 }: { size?: number }) {
  const send = useSendKey();
  const sendRef = useRef(send); sendRef.current = send;
  const [hot, setHot] = useState<string | null>(null);
  const st = useRef({ x: 0, y: 0, moved: false, lx: 0, ly: 0 });
  const hold = useRef<{ t?: ReturnType<typeof setTimeout>; i?: ReturnType<typeof setInterval> }>({});
  const stopHold = () => { if (hold.current.t) clearTimeout(hold.current.t); if (hold.current.i) clearInterval(hold.current.i); hold.current = {}; };
  // مكان اللمس => اتجاه (مثل الريموت: فوق/تحت/يمين/يسار، والوسط = OK)
  const dirAt = (x: number, y: number): Key => {
    const c = size / 2, dx = x - c, dy = y - c;
    if (Math.hypot(dx, dy) < size * 0.19) return 'ok';
    return Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 'right' : 'left') : dy > 0 ? 'down' : 'up';
  };
  const flash = (k: string) => { setHot(k); setTimeout(() => setHot(null), 140); };

  const pan = useRef(
    PanResponder.create({
      onStartShouldSetPanResponder: () => true,
      onStartShouldSetPanResponderCapture: () => true,   // لوحة اللمس تأخذ اللمسة قبل أي ScrollView
      onMoveShouldSetPanResponderCapture: () => true,
      onPanResponderTerminationRequest: () => false,      // لا أحد يسحب اللمسة منها (السحب الأفقي يتحول لـ Left/Right وليس تمرير الصفحة)
      onPanResponderGrant: (e) => {
        const lx = e.nativeEvent.locationX, ly = e.nativeEvent.locationY;
        st.current = { x: 0, y: 0, moved: false, lx, ly };
        stopHold();
        const k = dirAt(lx, ly);
        // ضغط مستمر بدون تحريك = تكرار الاتجاه
        if (k !== 'ok') hold.current.t = setTimeout(() => {
          if (st.current.moved) return;
          sendRef.current(k); flash(k);
          hold.current.i = setInterval(() => { sendRef.current(k); flash(k); }, 90);
        }, 380);
      },
      onPanResponderMove: (_, g) => {
        const s = st.current;
        const dx = g.dx - s.x, dy = g.dy - s.y;
        if (Math.abs(dx) < STEP && Math.abs(dy) < STEP) return;
        const horiz = Math.abs(dx) > Math.abs(dy);
        const k: Key = horiz ? (dx > 0 ? 'right' : 'left') : dy > 0 ? 'down' : 'up';
        // سحبة سريعة/طويلة = عدة ضغطات دفعة واحدة (حتى 5) حتى يلحق التلفزيون يدك
        const n = Math.min(5, Math.floor(Math.abs(horiz ? dx : dy) / STEP));
        for (let i = 0; i < n; i++) sendRef.current(k);
        flash(k);
        if (horiz) { s.x += Math.sign(dx) * n * STEP; s.y = g.dy; } else { s.y += Math.sign(dy) * n * STEP; s.x = g.dx; }
        s.moved = true; stopHold();
      },
      onPanResponderRelease: (_, g) => {
        const wasHolding = !!hold.current.i;
        stopHold();
        if (!st.current.moved && !wasHolding && Math.hypot(g.dx, g.dy) < 12) {
          const k = dirAt(st.current.lx, st.current.ly);
          sendRef.current(k); flash(k);
        }
      },
      onPanResponderTerminate: () => stopHold(),
    }),
  ).current;

  const arrow = (name: any, k: string, pos: object) => (
    <Ionicons name={name} size={26} color={hot === k ? '#fff' : '#6d6d72'} style={[{ position: 'absolute' }, pos]} />
  );
  return (
    <View {...pan.panHandlers} style={{ width: size, height: size }}>
      <LinearGradient
        pointerEvents="none"
        colors={hot ? ['#3b3b40', '#26262a'] : ['#2c2c2f', '#1b1b1d']}
        start={{ x: 0.2, y: 0 }} end={{ x: 0.8, y: 1 }}
        style={{ flex: 1, borderRadius: size / 2, borderWidth: 1, borderColor: '#3a3a3f', alignItems: 'center', justifyContent: 'center' }}
      >
        {arrow('chevron-up', 'up', { top: 18, alignSelf: 'center' })}
        {arrow('chevron-down', 'down', { bottom: 18, alignSelf: 'center' })}
        {arrow('chevron-back', 'left', { left: 18 })}
        {arrow('chevron-forward', 'right', { right: 18 })}
        <View style={{ width: size * 0.3, height: size * 0.3, borderRadius: size * 0.15, backgroundColor: hot === 'ok' ? '#4a4a50' : '#232326', borderWidth: 1, borderColor: '#3a3a3f', alignItems: 'center', justifyContent: 'center' }}>
          <Text style={{ color: '#9a9aa0', fontSize: 15, fontWeight: '700' }}>OK</Text>
        </View>
      </LinearGradient>
    </View>
  );
}
