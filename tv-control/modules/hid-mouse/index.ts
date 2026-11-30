import { Platform } from 'react-native';
import { requireOptionalNativeModule } from 'expo-modules-core';

export type Bonded = { name: string; address: string };
type Native = {
  isSupported(): boolean;
  isConnected(): boolean;
  isRegistered(): boolean;
  start(): Promise<string>;
  bonded(): Bonded[];
  startScan(): boolean;
  stopScan(): void;
  bond(address: string): boolean;
  bondState(address: string): number;   // 12 مقترن، 11 جاري، 10 لا
  connect(address: string): boolean;
  move(dx: number, dy: number): void;
  click(button: number): void;   // 1 يسار، 2 يمين، 4 وسط
  scroll(amount: number): void;
  stop(): void;
  addListener(event: 'state', cb: (e: { state: string }) => void): { remove(): void };
  addListener(event: 'found', cb: (e: { name: string; address: string }) => void): { remove(): void };
};

// ماوس بلوتوث حقيقي (الجوال يظهر للتلفزيون كماوس). null على الويب/آيفون.
export const Mouse: Native | null = Platform.OS === 'android' ? requireOptionalNativeModule<Native>('HidMouse') : null;
