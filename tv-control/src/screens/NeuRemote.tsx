import React, { useRef, useState } from 'react';
import { Platform, Pressable, StatusBar, View, useWindowDimensions } from 'react-native';
import { Ionicons, MaterialCommunityIcons } from '@expo/vector-icons';
import { Text } from '../components/Text';
import TouchPad from '../components/TouchPad';
import { useSendKey } from '../components/common';
import { useStore } from '../store';
import { useNav } from '../nav';
import { Key } from '../tv/driver';

// ===== ريموت بنمط Neumorphism (أسطح ناعمة بارزة/غائرة بلون واحد) =====
const BG = '#f4f6f6', IC = '#8d9a98', RED = '#e96a68', BLUE = '#3f86f6';
const TOP = Platform.OS === 'android' ? (StatusBar.currentHeight ?? 28) : 50;
const RAISED = '-6px -6px 14px rgba(255,255,255,0.95), 7px 7px 16px rgba(150,168,166,0.34)';
const SOFT = '-3px -3px 8px rgba(255,255,255,0.95), 4px 4px 10px rgba(150,168,166,0.30)';
const PRESSED = 'inset 4px 4px 10px rgba(150,168,166,0.40), inset -4px -4px 9px rgba(255,255,255,0.95)';
const sh = (v: string) => ({ boxShadow: v } as any);

function NeuBtn({ children, onPress, onDown, onUp, w, h, r, soft }: { children: React.ReactNode; onPress?: () => void; onDown?: () => void; onUp?: () => void; w: number; h: number; r?: number; soft?: boolean }) {
  return (
    <Pressable onPress={onPress} onPressIn={onDown} onPressOut={onUp}>
      {({ pressed }) => (
        <View style={[{ width: w, height: h, borderRadius: r ?? h / 2, backgroundColor: BG, alignItems: 'center', justifyContent: 'center', transform: [{ scale: pressed ? 0.985 : 1 }] }, sh(pressed ? PRESSED : soft ? SOFT : RAISED)]}>
          <View pointerEvents="none" style={{ alignItems: 'center', justifyContent: 'center', opacity: pressed ? 0.8 : 1 }}>{children}</View>
        </View>
      )}
    </Pressable>
  );
}

export default function NeuRemote() {
  const nav = useNav();
  const send = useSendKey();
  const conn = useStore((s) => s.conn);
  const device = useStore((s) => s.devices.find((d) => d.id === s.activeId));
  const { width } = useWindowDimensions();
  const [mode, setMode] = useState<'dpad' | 'touch'>('dpad');
  const hold = useRef<{ a?: ReturnType<typeof setTimeout>; i?: ReturnType<typeof setInterval> }>({});
  const stop = () => { if (hold.current.a) clearTimeout(hold.current.a); if (hold.current.i) clearInterval(hold.current.i); hold.current = {}; };
  const down = (k: Key, repeat = true) => { stop(); send(k); if (repeat) hold.current.a = setTimeout(() => { hold.current.i = setInterval(() => send(k), 85); }, 360); };

  const pw = Math.min(124, (width - 32 - 36) / 3);          // عرض زر الكبسولة
  const ph = Math.round(pw * 0.64);
  const D = Math.min(300, width - 70);                      // قطر القرص
  const arrow = (name: string, k: Key, style: any) => (
    <Pressable onPressIn={() => down(k)} onPressOut={stop} style={[{ position: 'absolute', width: D * 0.3, height: D * 0.3, alignItems: 'center', justifyContent: 'center' }, style]}>
      {({ pressed }) => <Ionicons name={name as any} size={pressed ? 30 : 26} color={pressed ? BLUE : IC} />}
    </Pressable>
  );
  const Pill = ({ children, k, onPress }: { children: React.ReactNode; k?: Key; onPress?: () => void }) => (
    <NeuBtn w={pw} h={ph} onPress={onPress ?? (() => k && send(k))}>{children}</NeuBtn>
  );

  return (
    <View style={{ flex: 1, backgroundColor: BG, direction: 'ltr', paddingTop: TOP + 8, paddingHorizontal: 16, paddingBottom: 22, justifyContent: 'space-between' }}>
      {/* الشريط العلوي: ربط + اختيار النمط + رجوع */}
      <View style={{ flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' }}>
        <NeuBtn w={58} h={44} onPress={() => nav.push('tvPicker')} soft>
          <MaterialCommunityIcons name="link-variant" size={24} color={BLUE} />
          <View style={{ position: 'absolute', right: -16, bottom: -12, backgroundColor: '#dff5e8', borderRadius: 7, paddingHorizontal: 3 }}><Text style={{ color: '#26a65b', fontSize: 9, fontWeight: '800' }}>TV</Text></View>
        </NeuBtn>
        <View style={[{ flexDirection: 'row', height: 48, borderRadius: 24, backgroundColor: BG, alignItems: 'center', paddingHorizontal: 5, gap: 4 }, sh(PRESSED)]}>
          <Pressable onPress={() => nav.push('mouse')} style={{ width: 56, height: 38, alignItems: 'center', justifyContent: 'center' }}><Ionicons name="navigate" size={22} color="#c5cdcc" style={{ transform: [{ rotate: '-20deg' }] }} /></Pressable>
          <Pressable onPress={() => setMode('dpad')}>
            <View style={[{ width: 62, height: 38, borderRadius: 19, backgroundColor: BG, alignItems: 'center', justifyContent: 'center' }, sh(mode === 'dpad' ? SOFT : '0 0 0 transparent')]}>
              <MaterialCommunityIcons name="remote" size={24} color={mode === 'dpad' ? '#7f8c8a' : '#c5cdcc'} />
            </View>
          </Pressable>
          <Pressable onPress={() => setMode('touch')}>
            <View style={[{ width: 62, height: 38, borderRadius: 19, backgroundColor: BG, alignItems: 'center', justifyContent: 'center' }, sh(mode === 'touch' ? SOFT : '0 0 0 transparent')]}>
              <Ionicons name="hand-left" size={22} color={mode === 'touch' ? '#7f8c8a' : '#c5cdcc'} />
            </View>
          </Pressable>
        </View>
        <NeuBtn w={58} h={44} onPress={nav.pop} soft>
          <Ionicons name="chevron-back" size={24} color="#3a4a68" />
        </NeuBtn>
      </View>

      {conn !== 'connected' && (
        <Pressable onPress={() => nav.push('tvPicker')} style={{ alignSelf: 'center', marginTop: 6 }}>
          <Text style={{ color: '#c0562a', fontSize: 13, fontWeight: '700' }}>{device ? 'غير متصل بـ ' + device.name : 'غير متصل بتلفزيون'} · اضغط للربط</Text>
        </Pressable>
      )}

      {/* طاقة / مصدر / لوحة مفاتيح */}
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        <Pill k="power"><Ionicons name="power" size={30} color={RED} /></Pill>
        <Pill k="tv"><MaterialCommunityIcons name="login-variant" size={30} color={IC} /></Pill>
        <Pill onPress={() => nav.push('keyboard')}><MaterialCommunityIcons name="keyboard" size={30} color={IC} /></Pill>
      </View>

      {/* القرص + OK (أو لوحة اللمس) */}
      <View style={{ alignItems: 'center' }}>
        {mode === 'touch' ? (
          <TouchPad size={Math.min(D, 290)} />
        ) : (
          <View style={[{ width: D, height: D, borderRadius: D / 2, backgroundColor: BG, alignItems: 'center', justifyContent: 'center' }, sh(RAISED)]}>
            {arrow('caret-up', 'up', { top: D * 0.07 })}
            {arrow('caret-down', 'down', { bottom: D * 0.07 })}
            {arrow('caret-back', 'left', { left: D * 0.05 })}
            {arrow('caret-forward', 'right', { right: D * 0.05 })}
            <NeuBtn w={D * 0.4} h={D * 0.4} onDown={() => send('ok')}>
              <Text style={{ color: IC, fontSize: D * 0.15, fontWeight: '600' }}>OK</Text>
            </NeuBtn>
          </View>
        )}
      </View>

      {/* رئيسية / رجوع / صوت+ ، قائمة / كتم / صوت- */}
      <View style={{ gap: 14 }}>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
          <Pill k="home"><Ionicons name="home" size={28} color={IC} /></Pill>
          <Pill k="back"><Ionicons name="arrow-undo" size={28} color={IC} /></Pill>
          <NeuBtn w={pw} h={ph} onDown={() => down('vol_up')} onUp={stop}><MaterialCommunityIcons name="volume-plus" size={30} color={IC} /></NeuBtn>
        </View>
        <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
          <Pill k="menu"><Ionicons name="menu" size={32} color={IC} /></Pill>
          <Pill k="mute"><MaterialCommunityIcons name="volume-off" size={28} color={IC} /></Pill>
          <NeuBtn w={pw} h={ph} onDown={() => down('vol_down')} onUp={stop}><MaterialCommunityIcons name="volume-minus" size={30} color={IC} /></NeuBtn>
        </View>
      </View>
    </View>
  );
}
