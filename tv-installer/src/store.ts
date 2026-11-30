import AsyncStorage from '@react-native-async-storage/async-storage';

// يحفظ التلفزيون الذي ثُبّت عليه النظام والواجهة القديمة (للرجوع إليها)
export interface Saved { host: string; model: string; oldHome: string; disabled?: string[]; at: number }
const KEY = 'tv-installer-saved';
export const loadSaved = async (): Promise<Saved | null> => { try { const v = await AsyncStorage.getItem(KEY); return v ? JSON.parse(v) : null; } catch { return null; } };
export const saveSaved = async (s: Saved) => { try { await AsyncStorage.setItem(KEY, JSON.stringify(s)); } catch {} };
export const clearSaved = async () => { try { await AsyncStorage.removeItem(KEY); } catch {} };
