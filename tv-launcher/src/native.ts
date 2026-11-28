import { Platform } from 'react-native';
import { requireOptionalNativeModule } from 'expo-modules-core';

export type App = { pkg: string; label: string; tv: boolean; system: boolean };
export type Mode = { id: number; w: number; h: number; fps: number };
type Native = {
  apps(): Promise<App[]>;
  icon(pkg: string, size: number): Promise<string | null>;
  launch(pkg: string): boolean;
  uninstall(pkg: string): boolean;
  appDetails(pkg: string): boolean;
  openUrl(url: string): boolean;
  openAction(action: string): boolean;
  canWriteSecure(): boolean;
  canWriteSystem(): boolean;
  requestWriteSystem(): boolean;
  get(ns: string, key: string): string | null;
  put(ns: string, key: string, value: string): string;   // ok | NO_PERMISSION | ERROR
  modes(): Mode[];
  currentMode(): Mode | null;
  hdrTypes(): number[];
  densityDpi(): number;
  setMode(id: number): boolean;
  info(): Record<string, any>;
};

export const Sys: Native | null = Platform.OS === 'android' ? requireOptionalNativeModule<Native>('TvSystem') : null;
// على الويب فقط (للمعاينة): بيانات تجريبية. على التلفزيون كل شي حقيقي من النظام.
export const PREVIEW = Platform.OS === 'web';
