import { Platform } from 'react-native';
import { requireOptionalNativeModule } from 'expo-modules-core';

type Native = {
  connect(host: string, port: number): Promise<string>;   // يرجع وصف الجهاز (banner)
  shell(cmd: string): Promise<string>;
  isConnected(): boolean;
  disconnect(): void;
};

// اتصال ADB مباشر بالتلفزيون (أندرويد فقط)
export const Adb: Native | null = Platform.OS === 'android' ? requireOptionalNativeModule<Native>('AdbTv') : null;
