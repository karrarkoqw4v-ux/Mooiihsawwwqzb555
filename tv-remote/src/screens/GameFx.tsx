import React, { useEffect, useMemo, useRef } from 'react';
import { Animated, Easing, Platform, StyleSheet, View, useWindowDimensions } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';

// خلفيات متحركة حسب نوع اللعبة (حرب / سباق / مغامرات)
export type Theme = 'none' | 'war' | 'racing' | 'adventure';
export const THEMES: { id: Theme; name: string; icon: string; accent: string }[] = [
  { id: 'none', name: 'بدون', icon: 'ban-outline', accent: '#8a8a94' },
  { id: 'war', name: 'حرب', icon: 'flame', accent: '#ff6a2b' },
  { id: 'racing', name: 'سباق', icon: 'speedometer', accent: '#22b8ff' },
  { id: 'adventure', name: 'مغامرات', icon: 'leaf', accent: '#3be8a0' },
];

const native = Platform.OS !== 'web';
const rnd = (a: number, b: number) => a + Math.random() * (b - a);

function Particle({ theme, w, h }: { theme: Theme; w: number; h: number }) {
  const v = useRef(new Animated.Value(0)).current;
  const cfg = useMemo(() => {
    if (theme === 'war') {
      const c = ['#ff5a1f', '#ffb02e', '#ff3b30', '#ffd36b'][Math.floor(rnd(0, 4))];
      return { x: rnd(0, w), size: rnd(3, 7), dur: rnd(2600, 5200), delay: rnd(0, 3000), color: c, sway: rnd(-40, 40) };
    }
    if (theme === 'racing') {
      return { x: 0, y: rnd(0, h), size: rnd(1.5, 3), len: rnd(70, 220), dur: rnd(500, 1100), delay: rnd(0, 900), color: Math.random() > 0.5 ? '#22b8ff' : '#7fe0ff', sway: 0 };
    }
    const c = ['#3be8a0', '#7cf0ff', '#ffd166', '#ff8fd0'][Math.floor(rnd(0, 4))];
    return { x: rnd(0, w), size: rnd(8, 22), dur: rnd(6000, 11000), delay: rnd(0, 5000), color: c, sway: rnd(-60, 60) };
  }, [theme, w, h]);
  useEffect(() => {
    v.setValue(0);
    const a = Animated.loop(Animated.timing(v, { toValue: 1, duration: cfg.dur, delay: cfg.delay, easing: Easing.linear, useNativeDriver: native }));
    a.start();
    return () => a.stop();
  }, [theme]);

  if (theme === 'racing') {
    const c: any = cfg;
    return (
      <Animated.View
        style={{
          position: 'absolute', left: 0, top: c.y, width: c.len, height: c.size, borderRadius: 2, backgroundColor: c.color,
          opacity: v.interpolate({ inputRange: [0, 0.15, 0.85, 1], outputRange: [0, 0.8, 0.8, 0] }),
          transform: [{ translateX: v.interpolate({ inputRange: [0, 1], outputRange: [w + 40, -c.len - 40] }) }],
        }}
      />
    );
  }
  const war = theme === 'war';
  return (
    <Animated.View
      style={{
        position: 'absolute', left: cfg.x, top: 0, width: cfg.size, height: cfg.size, borderRadius: cfg.size,
        backgroundColor: cfg.color, opacity: v.interpolate({ inputRange: [0, 0.2, 0.8, 1], outputRange: [0, war ? 0.95 : 0.55, war ? 0.6 : 0.4, 0] }),
        ...(war ? ({ boxShadow: `0 0 ${cfg.size * 2}px ${cfg.color}` } as any) : {}),
        transform: [
          { translateY: v.interpolate({ inputRange: [0, 1], outputRange: war ? [h + 10, -20] : [h + 30, -40] }) },
          { translateX: v.interpolate({ inputRange: [0, 0.5, 1], outputRange: [0, cfg.sway, 0] }) },
        ],
      }}
    />
  );
}

export default function GameBackground({ theme }: { theme: Theme }) {
  const { width, height } = useWindowDimensions();
  if (theme === 'none') return null;
  const n = theme === 'war' ? 28 : theme === 'racing' ? 16 : 20;
  const grad: Record<string, [string, string, string]> = {
    war: ['#2a0707', '#120505', '#3a1204'],
    racing: ['#04101f', '#071a30', '#0b2a4a'],
    adventure: ['#04201a', '#06151a', '#0a2a22'],
  };
  const g = grad[theme];
  return (
    <View pointerEvents="none" style={StyleSheet.absoluteFill}>
      <LinearGradient colors={g} start={{ x: 0.5, y: 0 }} end={{ x: 0.5, y: 1 }} style={StyleSheet.absoluteFill} />
      {Array.from({ length: n }, (_, i) => <Particle key={theme + i} theme={theme} w={width} h={height} />)}
      {theme === 'war' && (
        <LinearGradient colors={['transparent', 'rgba(255,90,20,0.28)']} style={{ position: 'absolute', left: 0, right: 0, bottom: 0, height: height * 0.45 }} />
      )}
    </View>
  );
}
