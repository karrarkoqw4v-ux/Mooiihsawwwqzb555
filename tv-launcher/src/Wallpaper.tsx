import React, { useEffect, useMemo, useRef } from 'react';
import { Animated, Easing, Platform, StyleSheet, View, useWindowDimensions } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { WALLPAPERS } from './theme';

const native = Platform.OS !== 'web';

// خلفية متحركة: كتل ضوئية كبيرة تنجرف ببطء (شفق)، مع طبقة تعتيم حتى يبقى النص واضحاً
function Blob({ color, size, x, y, dur, dx, dy, delay }: any) {
  const v = useRef(new Animated.Value(0)).current;
  useEffect(() => {
    const a = Animated.loop(Animated.sequence([
      Animated.timing(v, { toValue: 1, duration: dur, delay, easing: Easing.inOut(Easing.sin), useNativeDriver: native }),
      Animated.timing(v, { toValue: 0, duration: dur, easing: Easing.inOut(Easing.sin), useNativeDriver: native }),
    ]));
    a.start();
    return () => a.stop();
  }, []);
  return (
    <Animated.View style={{
      position: 'absolute', left: x, top: y, width: size, height: size, borderRadius: size / 2, opacity: 0.55,
      transform: [{ translateX: v.interpolate({ inputRange: [0, 1], outputRange: [0, dx] }) }, { translateY: v.interpolate({ inputRange: [0, 1], outputRange: [0, dy] }) }, { scale: v.interpolate({ inputRange: [0, 1], outputRange: [1, 1.18] }) }],
    }}>
      <LinearGradient colors={[color, 'transparent']} start={{ x: 0.3, y: 0.3 }} end={{ x: 1, y: 1 }} style={{ flex: 1, borderRadius: size / 2 }} />
    </Animated.View>
  );
}

export default function Wallpaper({ id = 'aurora' }: { id?: string }) {
  const { width: w, height: h } = useWindowDimensions();
  const wp = WALLPAPERS.find((x) => x.id === id) ?? WALLPAPERS[0];
  const blobs = useMemo(() => [
    { color: wp.colors[0], size: w * 0.62, x: -w * 0.1, y: -h * 0.3, dur: 15000, dx: w * 0.18, dy: h * 0.2, delay: 0 },
    { color: wp.colors[1], size: w * 0.55, x: w * 0.5, y: h * 0.1, dur: 19000, dx: -w * 0.2, dy: h * 0.25, delay: 1500 },
    { color: wp.colors[2], size: w * 0.5, x: w * 0.1, y: h * 0.45, dur: 22000, dx: w * 0.25, dy: -h * 0.2, delay: 800 },
  ], [id, w, h]);
  return (
    <View pointerEvents="none" style={[StyleSheet.absoluteFill, { backgroundColor: '#090b12', overflow: 'hidden' }]}>
      {blobs.map((b, i) => <Blob key={id + i} {...b} />)}
      <LinearGradient colors={['rgba(9,11,18,0.35)', 'rgba(9,11,18,0.78)']} style={StyleSheet.absoluteFill} />
    </View>
  );
}
