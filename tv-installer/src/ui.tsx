import React from 'react';
import { ActivityIndicator, Platform, Pressable, StatusBar, StyleProp, Text as RNText, TextProps, View, ViewStyle } from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';

export const C = { bg: '#06080f', ink: '#fff', sub: 'rgba(255,255,255,.62)', glass: 'rgba(255,255,255,.09)', line: 'rgba(255,255,255,.16)', blue: '#0a84ff', green: '#30d158', red: '#ff453a', orange: '#ff9f0a' };
export const TOP = Platform.OS === 'android' ? (StatusBar.currentHeight ?? 28) : 50;

const fam = (w?: string | number) => (Number(w ?? 600) >= 800 ? 'Cairo_800ExtraBold' : Number(w ?? 600) >= 700 ? 'Cairo_700Bold' : 'Cairo_600SemiBold');
export function T({ style, ...p }: TextProps) {
  const f: any = StyleSheet_flat(style);
  return <RNText {...p} style={[{ color: C.ink, textAlign: 'right' }, style, { fontFamily: fam(f.fontWeight), fontWeight: undefined, lineHeight: f.lineHeight ?? Math.round((f.fontSize ?? 16) * 1.55) }]} />;
}
const StyleSheet_flat = (s: any): any => { const o: any = {}; (Array.isArray(s) ? s.flat(5) : [s]).forEach((x: any) => x && Object.assign(o, x)); return o; };

export const Card = ({ children, style }: { children: React.ReactNode; style?: StyleProp<ViewStyle> }) => (
  <View style={[{ backgroundColor: C.glass, borderRadius: 26, borderWidth: 1, borderColor: C.line, padding: 18 }, style]}>{children}</View>
);

export function Btn({ label, onPress, icon, color = C.blue, busy, disabled, ghost }: { label: string; onPress: () => void; icon?: any; color?: string; busy?: boolean; disabled?: boolean; ghost?: boolean }) {
  return (
    <Pressable disabled={disabled || busy} onPress={onPress} style={({ pressed }) => ({ opacity: disabled ? 0.45 : pressed ? 0.8 : 1, transform: [{ scale: pressed ? 0.98 : 1 }] })}>
      <View style={{ height: 66, borderRadius: 33, backgroundColor: ghost ? C.glass : color, borderWidth: ghost ? 1 : 0, borderColor: C.line, flexDirection: 'row-reverse', alignItems: 'center', justifyContent: 'center', gap: 12, paddingHorizontal: 28 }}>
        {busy ? <ActivityIndicator color="#fff" /> : icon ? <Ionicons name={icon} size={26} color="#fff" /> : null}
        <T style={{ fontSize: 21, fontWeight: '800', textAlign: 'center' }}>{label}</T>
      </View>
    </Pressable>
  );
}

export function Screen({ title, sub, children, onBack }: { title: string; sub?: string; children: React.ReactNode; onBack?: () => void }) {
  return (
    <View style={{ flex: 1, backgroundColor: C.bg, direction: 'ltr' }}>
      <LinearGradient colors={['#1a1456', '#06080f', '#082a3a']} start={{ x: 0.1, y: 0 }} end={{ x: 0.9, y: 1 }} style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0 }} />
      <View style={{ paddingTop: TOP + 14, paddingHorizontal: 20, paddingBottom: 10, flexDirection: 'row-reverse', alignItems: 'center', gap: 12 }}>
        {onBack && <Pressable onPress={onBack} style={{ width: 46, height: 46, borderRadius: 23, backgroundColor: C.glass, alignItems: 'center', justifyContent: 'center' }}><Ionicons name="arrow-forward" size={24} color="#fff" /></Pressable>}
        <View style={{ flex: 1 }}>
          <T style={{ fontSize: 30, fontWeight: '800' }}>{title}</T>
          {sub ? <T style={{ fontSize: 17, color: C.sub }}>{sub}</T> : null}
        </View>
      </View>
      {children}
    </View>
  );
}

export const Row = ({ k, v }: { k: string; v: string }) => (
  <View style={{ flexDirection: 'row-reverse', justifyContent: 'space-between', alignItems: 'center', paddingVertical: 10, borderBottomWidth: 1, borderBottomColor: C.line, gap: 12 }}>
    <T style={{ fontSize: 18, color: C.sub }}>{k}</T>
    <T style={{ fontSize: 20, fontWeight: '700', flexShrink: 1 }} numberOfLines={1}>{v}</T>
  </View>
);
