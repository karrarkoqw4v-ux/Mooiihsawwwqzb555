import { Platform } from 'react-native';
import { requireOptionalNativeModule } from 'expo-modules-core';

type Native = {
  connect(host: string, port: number): Promise<string>;   // يرجع وصف الجهاز (banner)
  shell(cmd: string): Promise<string>;
  installFromUrl(url: string): Promise<string>;   // يرجع Success أو Failure ...
  wifi(): { ok: boolean; rssi?: number; link?: number; freq?: number; ssid?: string };
  service(name: string): Promise<string>;   // مثل 'reboot:'
  probe(host: string, port: number): Promise<boolean>;   // هل المنفذ مفتوح؟
  addListener(ev: 'onInstall', cb: (e: { stage: 'download' | 'install'; done: number; total: number }) => void): { remove(): void };
  isConnected(): boolean;
  disconnect(): void;
};

// اتصال ADB مباشر بالتلفزيون (أندرويد فقط)
export const Adb: Native | null = Platform.OS === 'android' ? requireOptionalNativeModule<Native>('AdbTv') : null;
