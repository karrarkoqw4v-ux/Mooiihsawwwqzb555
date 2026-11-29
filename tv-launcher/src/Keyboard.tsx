import React, { useState } from 'react';
import { View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { B, Focusable, Glass, T } from './ui';
import { C } from './theme';

// لوحة مفاتيح كاملة بترتيب أبجدي وأعمدة متراصة. صفحات: عربي، حركات، إنجليزي، رموز.
type Page = 'ar' | 'dia' | 'en' | 'sym';
const AR = [[...'ابتثجحخدذر'], [...'زسشصضطظعغف'], [...'قكلمنهويءة'], ['ى', 'ئ', 'ؤ', 'أ', 'إ', 'آ', 'لا', '،', '؟', '!']];
const EN = [[...'ABCDEFGHI'], [...'JKLMNOPQR'], [...'STUVWXYZ-'], [...'@._/:#&+?']];
const SYM = [[...'!@#$%^&*()'], [...'-_=+[]{}\\|'], [...';:\'",.<>/?'], [...'~`€£¥§©®™°']];
const DIA: [string, string][] = [['َ', 'فتحة'], ['ُ', 'ضمة'], ['ِ', 'كسرة'], ['ْ', 'سكون'], ['ّ', 'شدّة'], ['ً', 'تنوين فتح'], ['ٌ', 'تنوين ضم'], ['ٍ', 'تنوين كسر']];

export default function Keyboard({ title, value, onChange, onDone, onCancel, secret }: { title: string; value: string; onChange: (v: string) => void; onDone: () => void; onCancel: () => void; secret?: boolean }) {
  const [page, setPage] = useState<Page>('ar');
  const [low, setLow] = useState(false);
  const add = (c: string) => onChange(value + (page === 'en' && low ? c.toLowerCase() : c));
  const Key = ({ c, w = 112, fn, onPress }: { c: React.ReactNode; w?: number; fn?: boolean; onPress: () => void }) => (
    <Focusable variant="row" radius={20} onPress={onPress} style={{ width: w, height: 84, alignItems: 'center', justifyContent: 'center', backgroundColor: fn ? 'rgba(255,255,255,0.2)' : 'rgba(255,255,255,0.12)' }}>
      {typeof c === 'string' ? <B style={{ fontSize: 40 }}>{c}</B> : c}
    </Focusable>
  );
  const rows = page === 'ar' ? AR : page === 'en' ? EN : SYM;
  const num = page === 'ar' ? [...'١٢٣٤٥٦٧٨٩٠'] : [...'1234567890'];
  const W = page === 'en' ? 124 : 112;
  return (
    <View style={{ position: 'absolute', left: 0, right: 0, top: 0, bottom: 0, backgroundColor: 'rgba(3,5,10,0.985)', zIndex: 50, alignItems: 'center', paddingTop: 70 }}>
      <B style={{ fontSize: 48 }}>{title}</B>
      <Glass style={{ marginTop: 22, width: 1100, height: 96, borderRadius: 48, alignItems: 'center', justifyContent: 'center', flexDirection: 'row' }}>
        <B style={{ fontSize: 44 }}>{secret ? '•'.repeat(value.length) : value}</B><View style={{ width: 3, height: 54, backgroundColor: '#fff', marginLeft: 6 }} />
      </Glass>
      <View style={{ marginTop: 26, gap: 12, alignItems: 'center' }}>
        {page === 'dia' ? (
          <>
            <View style={{ flexDirection: 'row-reverse', gap: 14 }}>{DIA.map(([d, n]) => (
              <Focusable key={d} variant="row" radius={22} onPress={() => onChange(value + d)} style={{ width: 140, height: 140, alignItems: 'center', justifyContent: 'center', backgroundColor: 'rgba(255,255,255,0.12)' }}>
                <B style={{ fontSize: 70 }}>{'ب' + d}</B><T style={{ fontSize: 20 }}>{n}</T>
              </Focusable>))}</View>
            <View style={{ flexDirection: 'row-reverse', gap: 12 }}>{['ـ', '٪', '«', '»', '؛', '،', '؟', '!'].map((c) => <Key key={c} c={c} fn onPress={() => onChange(value + c)} />)}</View>
          </>
        ) : (
          <>
            <View style={{ flexDirection: page === 'ar' ? 'row-reverse' : 'row', gap: 12 }}>{num.map((c) => <Key key={c} c={c} w={W} fn onPress={() => onChange(value + c)} />)}</View>
            {rows.map((r, i) => <View key={i} style={{ flexDirection: page === 'ar' ? 'row-reverse' : 'row', gap: 12 }}>{r.map((c) => <Key key={c} c={page === 'en' && low ? c.toLowerCase() : c} w={W} onPress={() => add(c)} />)}</View>)}
          </>
        )}
        <View style={{ flexDirection: page === 'ar' || page === 'dia' ? 'row-reverse' : 'row', gap: 12 }}>
          <Key c="123" w={120} fn onPress={() => setPage(page === 'sym' ? 'ar' : 'sym')} />
          <Key c={page === 'en' ? 'ع' : 'EN'} w={120} fn onPress={() => setPage(page === 'en' ? 'ar' : 'en')} />
          {page === 'en' ? <Key c={<Ionicons name="arrow-up" size={36} color="#fff" />} w={120} fn onPress={() => setLow(!low)} /> : <Key c={<B style={{ fontSize: 50 }}>ـَ</B>} w={120} fn onPress={() => setPage(page === 'dia' ? 'ar' : 'dia')} />}
          <Key c={page === 'en' ? 'space' : 'مسافة'} w={330} onPress={() => onChange(value + ' ')} />
          <Key c={<Ionicons name="backspace" size={36} color="#fff" />} w={120} fn onPress={() => onChange(value.slice(0, -1))} />
          <Focusable variant="row" radius={42} onPress={onDone} style={{ height: 84, paddingHorizontal: 56, justifyContent: 'center', backgroundColor: C.accent }}><B style={{ fontSize: 36 }}>{page === 'en' ? 'Done' : 'تم'}</B></Focusable>
          <Focusable variant="row" radius={42} onPress={onCancel} style={{ height: 84, paddingHorizontal: 40, justifyContent: 'center', backgroundColor: 'rgba(255,255,255,0.12)' }}><B style={{ fontSize: 32 }}>إلغاء</B></Focusable>
        </View>
      </View>
    </View>
  );
}
