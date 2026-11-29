import React, { useEffect, useState } from 'react';
import { BackHandler, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { Cairo_600SemiBold, Cairo_700Bold, Cairo_800ExtraBold, useFonts } from '@expo-google-fonts/cairo';
import { DetailsScreen, DoneScreen, NetScreen, ProgressScreen, ReadyScreen, RescueScreen, RollbackScreen, ScanScreen, SpeedScreen } from './src/screens';
import { Found, TvInfo } from './src/flow';
import { Saved, loadSaved } from './src/store';
import { C } from './src/ui';

// تطبيق منفصل: يبحث عن الشاشة ← تفاصيل ← تثبيت مباشر لنظام كامل ← إعادة تشغيل. ويرجع للنظام القديم عند الطلب فقط.
type Route = 'scan' | 'speed' | 'rescue' | 'net' | 'details' | 'ready' | 'progress' | 'done' | 'rollback';
export default function App() {
  useFonts({ Cairo_600SemiBold, Cairo_700Bold, Cairo_800ExtraBold });
  const [route, setRoute] = useState<Route>('scan');
  const [found, setFound] = useState<Found | null>(null);
  const [info, setInfo] = useState<TvInfo | null>(null);
  const [saved, setSaved] = useState<Saved | null>(null);
  useEffect(() => { loadSaved().then(setSaved); }, [route]);
  useEffect(() => {
    const h = BackHandler.addEventListener('hardwareBackPress', () => {
      if (route === 'details' || route === 'net' || route === 'rescue' || route === 'speed') { setRoute('scan'); return true; }
      if (route === 'ready') { setRoute('details'); return true; }
      if (route === 'rollback') { setRoute('scan'); return true; }
      return route === 'progress';   // أثناء التثبيت لا نخرج
    });
    return () => h.remove();
  }, [route]);
  return (
    <View style={{ flex: 1, backgroundColor: C.bg }}>
      <StatusBar style="light" />
      {route === 'scan' && <ScanScreen saved={saved} onPick={(f) => { setFound(f); setRoute('details'); }} onRollback={() => setRoute('rollback')} onNet={() => setRoute('net')} onRescue={() => setRoute('rescue')} onSpeed={() => setRoute('speed')} />}
      {route === 'speed' && <SpeedScreen onBack={() => setRoute('scan')} />}
      {route === 'rescue' && <RescueScreen onBack={() => setRoute('scan')} />}
      {route === 'net' && <NetScreen onBack={() => setRoute('scan')} />}
      {route === 'details' && found && <DetailsScreen f={found} onBack={() => setRoute('scan')} onNext={(i) => { setInfo(i); setRoute('ready'); }} />}
      {route === 'ready' && info && <ReadyScreen info={info} onBack={() => setRoute('details')} onInstall={() => setRoute('progress')} />}
      {route === 'progress' && info && <ProgressScreen info={info} onBack={() => setRoute('ready')} onDone={() => setRoute('done')} />}
      {route === 'done' && <DoneScreen onRollback={() => setRoute('rollback')} onClose={() => setRoute('scan')} />}
      {route === 'rollback' && saved && <RollbackScreen saved={saved} onBack={() => setRoute('scan')} onDone={() => setRoute('scan')} />}
    </View>
  );
}
