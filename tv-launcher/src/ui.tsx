import React, { createContext, useContext, useEffect, useRef, useState } from 'react';
import { Animated, Easing, Platform, Pressable, StyleSheet, Text as RNText, TextProps, View, ViewStyle } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { C } from './theme';

// ===== نصوص تنقلب للأسود عند التركيز على صف أبيض (مثل tvOS) =====
const FocusCtx = createContext({ on: false, invert: false });
const col = (style: any, ctx: { on: boolean; invert: boolean }, base: string) => {
  const flat: any = StyleSheet.flatten(style) || {};
  if (ctx.on && ctx.invert) return flat.color && flat.color !== C.text ? 'rgba(0,0,0,0.55)' : '#000';
  return flat.color ?? base;
};
export const T = ({ style, ...p }: TextProps) => { const c = useContext(FocusCtx); return <RNText {...p} style={[{ fontFamily: 'Cairo_400Regular' }, style, { color: col(style, c, C.text) }]} />; };
export const B = ({ style, ...p }: TextProps) => { const c = useContext(FocusCtx); return <RNText {...p} style={[{ fontFamily: 'Cairo_700Bold' }, style, { color: col(style, c, C.text) }]} />; };
const native = Platform.OS !== 'web';

/** عنصر قابل للتركيز بالـD-pad. tile = تكبير + ظل + إطار أبيض. row = صف يصير أبيض والنص أسود. */
export function Focusable({ children, style, onPress, onLongPress, focused, radius = 24, variant = 'tile' }: { children?: React.ReactNode; style?: any; onPress?: () => void; onLongPress?: () => void; focused?: boolean; radius?: number; variant?: 'tile' | 'row' }) {
  const [f, setF] = useState(false);
  const [p, setP] = useState(false);
  const on = f || !!focused;
  const sc = useRef(new Animated.Value(1)).current;
  useEffect(() => { Animated.spring(sc, { toValue: p ? 0.97 : on ? (variant === 'row' ? 1.03 : 1.12) : 1, useNativeDriver: native, speed: 22, bounciness: 7 }).start(); }, [on, p]);
  const base: ViewStyle = variant === 'row' && on ? { backgroundColor: '#fff' } : {};
  const shadow = on ? ({ boxShadow: variant === 'row' ? '0 24px 50px rgba(0,0,0,0.5)' : '0 36px 60px rgba(0,0,0,0.6), 0 0 0 5px #fff, 0 16px 50px rgba(120,160,255,0.45)' } as any) : {};
  return (
    <Pressable focusable onFocus={() => setF(true)} onBlur={() => setF(false)} onPress={onPress} onLongPress={onLongPress} onPressIn={() => setP(true)} onPressOut={() => setP(false)}>
      <Animated.View style={[style, base, { borderRadius: radius, transform: [{ scale: sc }], zIndex: on ? 5 : 0 }, shadow]}>
        <FocusCtx.Provider value={{ on, invert: variant === 'row' }}>{children}</FocusCtx.Provider>
      </Animated.View>
    </Pressable>
  );
}

export function Toggle({ on }: { on: boolean }) {
  return (
    <View style={{ width: 92, height: 54, borderRadius: 27, backgroundColor: on ? C.good : 'rgba(255,255,255,0.28)', justifyContent: 'center' }}>
      <View style={{ position: 'absolute', top: 5, [on ? 'left' : 'right']: 5, width: 44, height: 44, borderRadius: 22, backgroundColor: '#fff', boxShadow: '0 4px 10px rgba(0,0,0,0.3)' } as any} />
    </View>
  );
}
export const Chip = ({ t, on, onPress }: { t: string; on?: boolean; onPress?: () => void }) => (
  <Focusable onPress={onPress} variant="row" radius={32} style={{ paddingHorizontal: 30, height: 64, justifyContent: 'center', backgroundColor: on ? 'rgba(255,255,255,0.28)' : 'rgba(255,255,255,0.1)' }}>
    <B style={{ fontSize: 27 }}>{t}</B>
  </Focusable>
);
export const Glass = ({ children, style }: { children?: React.ReactNode; style?: any }) => (
  <View style={[{ borderRadius: 32, backgroundColor: 'rgba(255,255,255,0.10)', borderWidth: 1.5, borderColor: 'rgba(255,255,255,0.18)', boxShadow: '0 30px 80px rgba(0,0,0,0.35)' } as any, style]}>{children}</View>
);

// دائرة الانتظار البيضاء
export function Spinner({ size = 80 }: { size?: number }) {
  const r = useRef(new Animated.Value(0)).current;
  useEffect(() => { const a = Animated.loop(Animated.timing(r, { toValue: 1, duration: 900, easing: Easing.linear, useNativeDriver: native })); a.start(); return () => a.stop(); }, []);
  return <Animated.View style={{ width: size, height: size, borderRadius: size / 2, borderWidth: size / 9, borderColor: 'rgba(255,255,255,0.25)', borderTopColor: '#fff', transform: [{ rotate: r.interpolate({ inputRange: [0, 1], outputRange: ['0deg', '360deg'] }) }] }} />;
}

// ===== الإشعارات المنبثقة (لافتة زجاجية أعلى الشاشة) =====
type Notice = { id: number; icon: string; title: string; body?: string; color?: string };
let nid = 0; const subs = new Set<(n: Notice) => void>();
export const notify = (icon: string, title: string, body?: string, color?: string) => subs.forEach((f) => f({ id: ++nid, icon, title, body, color }));
export function NoticeHost() {
  const [n, setN] = useState<Notice | null>(null);
  const v = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    let t: any;
    const f = (x: Notice) => { setN(x); v.setValue(0); Animated.spring(v, { toValue: 1, useNativeDriver: native, speed: 14, bounciness: 8 }).start(); clearTimeout(t); t = setTimeout(() => Animated.timing(v, { toValue: 0, duration: 300, useNativeDriver: native }).start(() => setN(null)), 4200); };
    subs.add(f); return () => { subs.delete(f); clearTimeout(t); };
  }, []);
  if (!n) return null;
  return (
    <Animated.View pointerEvents="none" style={{ position: 'absolute', left: 80, top: 44, width: 720, zIndex: 100, opacity: v, transform: [{ translateY: v.interpolate({ inputRange: [0, 1], outputRange: [-60, 0] }) }] }}>
      <Glass style={{ backgroundColor: 'rgba(40,40,52,0.78)', borderRadius: 34, padding: 22, flexDirection: 'row-reverse', alignItems: 'center', gap: 22 }}>
        <View style={{ width: 96, height: 96, borderRadius: 24, backgroundColor: n.color ?? C.accent, alignItems: 'center', justifyContent: 'center' }}><Ionicons name={n.icon as any} size={52} color="#fff" /></View>
        <View style={{ flex: 1 }}><B style={{ fontSize: 30, textAlign: 'right' }}>{n.title}</B>{n.body ? <T style={{ fontSize: 24, color: C.sub, textAlign: 'right' }}>{n.body}</T> : null}</View>
      </Glass>
    </Animated.View>
  );
}
