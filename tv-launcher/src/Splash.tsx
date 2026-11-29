import React, { useEffect, useRef } from 'react';
import { Animated, Easing, Platform, StyleSheet, Text, View } from 'react-native';
import Svg, { Circle, Defs, Ellipse, LinearGradient as G, Stop } from 'react-native-svg';

// شاشة بدء سريعة بشعار النظام (هويتنا، وليست شعار Apple): تظهر ~1.6 ثانية عند تشغيل النظام ثم تتلاشى.
const native = Platform.OS !== 'web';
export default function Splash({ onDone }: { onDone: () => void }) {
  const a = useRef(new Animated.Value(0)).current;     // ظهور الشعار
  const sweep = useRef(new Animated.Value(0)).current; // مرور الضوء
  const out = useRef(new Animated.Value(1)).current;   // تلاشي الشاشة
  useEffect(() => {
    Animated.sequence([
      Animated.parallel([
        Animated.timing(a, { toValue: 1, duration: 620, easing: Easing.out(Easing.cubic), useNativeDriver: native }),
        Animated.timing(sweep, { toValue: 1, duration: 1000, delay: 250, easing: Easing.inOut(Easing.quad), useNativeDriver: native }),
      ]),
      Animated.delay(250),
      Animated.timing(out, { toValue: 0, duration: 380, useNativeDriver: native }),
    ]).start(() => onDone());
  }, []);
  return (
    <Animated.View pointerEvents="none" style={[StyleSheet.absoluteFill, { backgroundColor: '#000', alignItems: 'center', justifyContent: 'center', opacity: out, zIndex: 999 }]}>
      <Animated.View style={{ alignItems: 'center', opacity: a, transform: [{ scale: a.interpolate({ inputRange: [0, 1], outputRange: [0.86, 1] }) }] }}>
        <Svg width={260} height={260} viewBox="0 0 120 120">
          <Defs>
            <G id="x" x1="0" y1="0" x2="1" y2="1"><Stop offset="0" stopColor="#8ad0ff" /><Stop offset="1" stopColor="#2f6fe8" /></G>
            <G id="y" x1="1" y1="0" x2="0" y2="1"><Stop offset="0" stopColor="#d9c7ff" /><Stop offset="1" stopColor="#7a5af5" /></G>
          </Defs>
          <Ellipse cx="60" cy="62" rx="46" ry="19" stroke="url(#x)" strokeWidth="11" fill="none" transform="rotate(-24 60 62)" />
          <Ellipse cx="60" cy="62" rx="46" ry="19" stroke="url(#y)" strokeWidth="9" fill="none" transform="rotate(32 60 62)" opacity="0.92" />
          <Circle cx="92" cy="26" r="7" fill="#7cc4ff" />
        </Svg>
        <Text style={{ color: '#fff', fontSize: 54, fontWeight: '700', letterSpacing: 2, marginTop: 6 }}>TV Raymond</Text>
        <Text style={{ color: 'rgba(255,255,255,.55)', fontSize: 26, marginTop: 4 }}>System</Text>
        <Animated.View style={{ position: 'absolute', top: 0, bottom: 0, width: 120, backgroundColor: 'rgba(255,255,255,.14)', transform: [{ translateX: sweep.interpolate({ inputRange: [0, 1], outputRange: [-380, 380] }) }, { skewX: '-20deg' }] }} />
      </Animated.View>
    </Animated.View>
  );
}
