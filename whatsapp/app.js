'use strict';
/* ===== واتساب (نسخة تصميم كاملة) — تخزين مشفّر AES-256-GCM محلياً ===== */
const APP = 'واتساب';
const $ = (s, r = document) => r.querySelector(s);
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const uid = () => Math.random().toString(36).slice(2, 10);
const sleep = ms => new Promise(r => setTimeout(r, ms));

/* ---------- أيقونات ---------- */
const P = {
  back: 'M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z', more: 'M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z',
  search: 'M15.5 14h-.79l-.28-.27A6.471 6.471 0 0016 9.5 6.5 6.5 0 109.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z',
  send: 'M2.01 21L23 12 2.01 3 2 10l15 2-15 2z', mic: 'M12 14c1.66 0 2.99-1.34 2.99-3L15 5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zm5.3-3c0 3-2.54 5.1-5.3 5.1S6.7 14 6.7 11H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c3.28-.48 6-3.3 6-6.72h-1.7z',
  attach: 'M16.5 6v11.5c0 2.21-1.79 4-4 4s-4-1.79-4-4V5a2.5 2.5 0 015 0v10.5c0 .55-.45 1-1 1s-1-.45-1-1V6H10v9.5a2.5 2.5 0 005 0V5c0-2.21-1.79-4-4-4S7 2.79 7 5v12.5c0 3.04 2.46 5.5 5.5 5.5s5.5-2.46 5.5-5.5V6h-1.5z',
  camera: 'M9 2L7.17 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2h-3.17L15 2H9zm3 15c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8a3 3 0 100 6 3 3 0 000-6z',
  phone: 'M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z',
  video: 'M17 10.5V7c0-.55-.45-1-1-1H4c-.55 0-1 .45-1 1v10c0 .55.45 1 1 1h12c.55 0 1-.45 1-1v-3.5l4 4v-11l-4 4z', check: 'M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z',
  checks: 'M18 7l-1.41-1.41-6.34 6.34 1.41 1.41L18 7zm4.24-1.41L11.66 16.17 7.48 12l-1.41 1.41L11.66 19l12-12-1.42-1.41zM.41 13.41L6 19l1.41-1.41L1.83 12 .41 13.41z',
  emoji: 'M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm3.5-9c.83 0 1.5-.67 1.5-1.5S16.33 8 15.5 8 14 8.67 14 9.5s.67 1.5 1.5 1.5zm-7 0c.83 0 1.5-.67 1.5-1.5S9.33 8 8.5 8 7 8.67 7 9.5 7.67 11 8.5 11zm3.5 6.5c2.33 0 4.31-1.46 5.11-3.5H6.89c.8 2.04 2.78 3.5 5.11 3.5z',
  close: 'M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z', plus: 'M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z',
  chat: 'M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z', star: 'M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z',
  del: 'M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z', reply: 'M10 9V5l-7 7 7 7v-4.1c5 0 8.5 1.6 11 5.1-1-5-4-10-11-11z', fwd: 'M14 9V5l7 7-7 7v-4.1c-5 0-8.5 1.6-11 5.1 1-5 4-10 11-11z',
  lock: 'M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zm-6 9c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2zm3.1-9H8.9V6c0-1.71 1.39-3.1 3.1-3.1 1.71 0 3.1 1.39 3.1 3.1v2z',
  people: 'M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z',
  gear: 'M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 00.12-.61l-1.92-3.32a.488.488 0 00-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 00-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 00-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z',
  archive: 'M20.54 5.23l-1.39-1.68C18.88 3.21 18.47 3 18 3H6c-.47 0-.88.21-1.16.55L3.46 5.23C3.17 5.57 3 6.02 3 6.5V19c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V6.5c0-.48-.17-.93-.46-1.27zM12 17.5L6.5 12H10v-2h4v2h3.5L12 17.5zM5.12 5l.81-1h12l.94 1H5.12z',
  arrow: 'M9 5v2h6.59L4 18.59 5.41 20 17 8.41V15h2V5z', image: 'M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z',
  doc: 'M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z', loc: 'M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5a2.5 2.5 0 010-5 2.5 2.5 0 010 5z',
  person: 'M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z', bell: 'M12 22c1.1 0 2-.9 2-2h-4c0 1.1.89 2 2 2zm6-6v-5c0-3.07-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z',
  help: 'M11 18h2v-2h-2v2zm1-16C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm0-14c-2.21 0-4 1.79-4 4h2c0-1.1.9-2 2-2s2 .9 2 2c0 2-3 1.75-3 5h2c0-2.25 3-2.5 3-5 0-2.21-1.79-4-4-4z',
  play: 'M8 5v14l11-7z', pause: 'M6 19h4V5H6v14zm8-14v14h4V5h-4z', vol: 'M3 9v6h4l5 5V4L7 9H3zm13.5 3A4.5 4.5 0 0014 7.97v8.05c1.48-.73 2.5-2.25 2.5-4.02z',
  pencil: 'M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a.996.996 0 000-1.41l-2.34-2.34a.996.996 0 00-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z', moon: 'M12 3a9 9 0 109 9c0-.46-.04-.92-.1-1.36a5.389 5.389 0 01-4.4 2.26 5.403 5.403 0 01-3.14-9.8c-.44-.06-.9-.1-1.36-.1z',
  pin: 'M16 9V4h1c.55 0 1-.45 1-1s-.45-1-1-1H7c-.55 0-1 .45-1 1s.45 1 1 1h1v5c0 1.66-1.34 3-3 3v2h5.97v7l1 1 1-1v-7H19v-2c-1.66 0-3-1.34-3-3z', mute: 'M16.5 12A4.5 4.5 0 0014 7.97v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51A8.796 8.796 0 0021 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06a8.99 8.99 0 003.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z',
  link: 'M3.9 12c0-1.71 1.39-3.1 3.1-3.1h4V7H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h4v-1.9H7c-1.71 0-3.1-1.39-3.1-3.1zM8 13h8v-2H8v2zm9-6h-4v1.9h4c1.71 0 3.1 1.39 3.1 3.1s-1.39 3.1-3.1 3.1h-4V17h4c2.76 0 5-2.24 5-5s-2.24-5-5-5z',
  hist: 'M13 3a9 9 0 00-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42A8.954 8.954 0 0013 21a9 9 0 000-18zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z',
  comm: 'M12 5.5A2.5 2.5 0 119.5 8 2.5 2.5 0 0112 5.5zM5 8c.56 0 1.08.15 1.53.42C6.2 9.2 6 10.08 6 11c0 .6.1 1.17.28 1.7A2.5 2.5 0 112.5 10.5 2.5 2.5 0 015 8zm14 0a2.5 2.5 0 11-2.5 2.5c0-.38.1-.73.25-1.05A5 5 0 0018 11c0-.92-.2-1.8-.53-2.58A2.5 2.5 0 0119 8zM12 10c2.21 0 4 1.79 4 4v3H8v-3c0-2.21 1.79-4 4-4z',
  upd: 'M12 2a10 10 0 100 20 10 10 0 000-20zm0 2a8 8 0 018 8h-3.2A4.8 4.8 0 0012 7.2V4zm0 16a8 8 0 01-8-8h3.2a4.8 4.8 0 004.8 4.8V20z', cal: 'M9 11H7v2h2v-2zm4 0h-2v2h2v-2zm4 0h-2v2h2v-2zm2-7h-1V2h-2v2H8V2H6v2H5a2 2 0 00-2 2v14a2 2 0 002 2h14a2 2 0 002-2V6a2 2 0 00-2-2zm0 16H5V9h14v11z'
};
const ic = (n, c = '') => `<svg viewBox="0 0 24 24" class="${c}"><path d="${P[n]}"/></svg>`;
const ibtn = (n, a, arg = '') => `<button class="ib" data-act="${a}" data-arg="${esc(arg)}">${ic(n)}</button>`;

/* ---------- تخزين مشفّر ---------- */
const b64 = u8 => btoa(String.fromCharCode(...u8)), unb64 = s => Uint8Array.from(atob(s), c => c.charCodeAt(0));
const idb = () => new Promise((res, rej) => { const r = indexedDB.open('wa_secure', 1); r.onupgradeneeded = () => r.result.createObjectStore('k'); r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error); });
const idbGet = async k => { const d = await idb(); return new Promise(r => { const q = d.transaction('k').objectStore('k').get(k); q.onsuccess = () => r(q.result); q.onerror = () => r(); }); };
const idbSet = async (k, v) => { const d = await idb(); return new Promise(r => { const t = d.transaction('k', 'readwrite'); t.objectStore('k').put(v, k); t.oncomplete = r; t.onerror = r; }); };
let KEY = null, ENC_OK = !!(window.crypto && crypto.subtle);
async function initKey() {
  if (!ENC_OK) return;
  try { KEY = await idbGet('key'); if (!KEY) { KEY = await crypto.subtle.generateKey({ name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']); await idbSet('key', KEY); } }
  catch (e) { ENC_OK = false; }
}
async function encObj(o) {
  const txt = JSON.stringify(o); if (!ENC_OK) return 'P:' + txt;
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ct = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, KEY, new TextEncoder().encode(txt)));
  let s = ''; for (let i = 0; i < ct.length; i += 8192) s += String.fromCharCode(...ct.subarray(i, i + 8192));
  return 'E:' + b64(iv) + '.' + btoa(s);
}
async function decObj(s) {
  if (!s) return null; if (s.startsWith('P:')) return JSON.parse(s.slice(2));
  const [iv, ct] = s.slice(2).split('.');
  const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: unb64(iv) }, KEY, unb64(ct));
  return JSON.parse(new TextDecoder().decode(pt));
}
async function sha(s) { if (!ENC_OK) return s; return b64(new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s)))); }
let saveT; function save() { clearTimeout(saveT); saveT = setTimeout(async () => { try { await idbSet('state', await encObj(S)); } catch (e) { console.warn(e); } }, 250); }

/* ---------- بيانات ---------- */
const COLORS = ['#e57373', '#f06292', '#ba68c8', '#7986cb', '#4fc3f7', '#4db6ac', '#81c784', '#ffb74d', '#a1887f', '#90a4ae', '#ff8a65', '#9575cd'];
const WPS = [['افتراضي', ''], ['أخضر', '#d7e8d0'], ['أزرق', '#d3e5f2'], ['وردي', '#f3dce4'], ['رمادي', '#e4e4e4'], ['داكن', '#0b141a']];
const REPLIES = ['تمام 👍', 'أكيد!', 'هههه 😂', 'ممتاز، شكراً لك', 'خلنا نتكلم لاحقاً', 'أنا في الطريق', 'وصلت رسالتك', 'طيب سأرد عليك بعد قليل', 'الله يعطيك العافية', 'ما شاء الله 🌹', 'ابعث لي التفاصيل', 'ممكن نتصل؟', 'ok', '❤️'];
const EMOJIS = '😀😃😄😁😆😅😂🤣😊😇🙂😉😍🥰😘😋😎🤩🥳😏😒😞😔😟😕🙁😣😖😫😩🥺😢😭😤😠😡🤬🤯😳🥵🥶😱😨😰😥😓🤗🤔🤭🤫😶😐😑😬🙄😯😦😧😮😲🥱😴🤤😪😵🤐🥴🤢🤮🤧😷🤒🤕🤑🤠😈👿👹👺🤡💩👻💀👽🤖🎃😺👍👎👌✌️🤞🤟🤘👋🤝🙏💪👏🙌👀❤️🧡💛💚💙💜🖤💔💕💖🔥✨🎉🎂🌹☕🍕⚽🚗✈️📱💻🎵'.match(/\p{Extended_Pictographic}️?/gu);
const DAY = 864e5;
let S = null;

function seed() {
  const now = Date.now(), mk = (id, name, phone, about, o = {}) => ({ id, name, phone, about, color: COLORS[Math.abs([...id].reduce((a, c) => a + c.charCodeAt(0), 0)) % COLORS.length], online: false, lastSeen: now - 3600e3, pinned: false, muted: false, archived: false, fav: false, unread: 0, msgs: [], draft: '', ...o });
  const m = (from, text, ago, st = 'read') => ({ id: uid(), from, type: 'text', text, t: now - ago, st });
  const cs = [
    mk('c1', 'أحمد العلي', '+966 50 123 4567', 'مشغول', { online: true, fav: true, pinned: true }),
    mk('c2', 'سارة محمد', '+966 55 765 4321', 'الحمد لله 🌸', { fav: true }),
    mk('c3', 'فاطمة الزهراء', '+971 50 222 3344', 'في العمل'),
    mk('c4', 'خالد بن سعد', '+965 99 887 766', 'متاح'),
    mk('c5', 'نور الهدى', '+962 79 555 1212', 'لا تتصل بعد التاسعة 🌙'),
    mk('c6', 'عمر يوسف', '+20 100 333 4455', 'Hey there! I am using واتساب.'),
    mk('c7', 'ليلى حسن', '+964 770 123 9988', '✨'),
    mk('c8', 'مكتب الشركة', '+966 11 400 5500', 'ساعات العمل ٩ - ٥')
  ];
  cs[0].msgs = [m('c1', 'السلام عليكم، كيف الحال؟', 2 * DAY), m('me', 'وعليكم السلام، بخير الحمد لله 🙏', 2 * DAY - 6e4), m('c1', 'هل جهزت التقرير؟', 3600e3 * 3), m('me', 'نعم، سأرسله بعد قليل', 3600e3 * 3 - 12e4), m('c1', 'تمام، بانتظارك 👍', 3600e3)];
  cs[0].unread = 0;
  cs[1].msgs = [m('me', 'مرحباً سارة', DAY * 1.2), m('c2', 'أهلاً! كيف حالك؟', DAY * 1.2 - 6e4), m('c2', 'هل سنلتقي غداً؟', 5400e3)]; cs[1].unread = 2;
  cs[2].msgs = [m('c3', 'شكراً جزيلاً على المساعدة 🌹', DAY * 3)];
  cs[3].msgs = [m('me', 'وصلت؟', DAY * 5), m('c4', 'نعم وصلت بالسلامة', DAY * 5 - 3e5)];
  cs[4].msgs = [{ id: uid(), from: 'c5', type: 'voice', dur: 14, t: now - 7200e3, st: 'read' }]; cs[4].unread = 1;
  cs[5].msgs = [m('me', 'See you tomorrow', DAY * 8), m('c6', 'Sure 👋', DAY * 8 - 1e5)];
  cs[6].msgs = [m('c7', 'صباح الخير ☀️', DAY * 0.6)]; cs[6].unread = 1;
  cs[7].msgs = [m('c8', 'تم استلام طلبكم وسيتم التواصل معكم قريباً.', DAY * 10)];
  const g = mk('g1', 'مجموعة العائلة 👨‍👩‍👧', '', 'مجموعة العائلة الكبيرة', { isGroup: true, members: ['c1', 'c2', 'c3', 'c4'], admins: ['me'], pinned: true, color: '#4db6ac' });
  g.msgs = [m('c2', 'من سيحضر العشاء الجمعة؟', 4 * 3600e3), m('c1', 'أنا إن شاء الله', 3.5 * 3600e3), m('me', 'وأنا أيضاً 🙋‍♂️', 3 * 3600e3), m('c3', 'سأجهز الحلويات 🍰', 2.5 * 3600e3)]; g.unread = 3;
  const g2 = mk('g2', 'فريق العمل', '', 'اجتماعات الأسبوع', { isGroup: true, members: ['c4', 'c5', 'c6'], admins: ['me'], color: '#7986cb' });
  g2.msgs = [m('c4', 'الاجتماع غداً الساعة 10', DAY * 2), m('c6', 'تمام', DAY * 2 - 6e4)];
  const st = ['c2', 'c3', 'c5', 'c7'].map((c, i) => ({ uid: c, items: [{ id: uid(), t: now - (i + 1) * 3600e3 * 2, kind: 'text', text: ['الحمد لله على كل حال 🌿', 'صباح الخير يا أحبة ☀️', 'اللهم لك الحمد 🤲', 'عطلة سعيدة 🏖️'][i], bg: COLORS[(i * 3 + 2) % COLORS.length], viewed: false }] }));
  return {
    v: 1, me: null, chats: [g, g2, ...cs], statuses: st, myStatus: [],
    channels: [{ id: 'h1', name: 'أخبار التقنية', desc: 'آخر أخبار التكنولوجيا', f: '١٢٠ ألف', color: '#5c6bc0', follow: true }, { id: 'h2', name: 'وصفات شهية', desc: 'وصفات يومية', f: '٨٥ ألف', color: '#ef6c00', follow: false }, { id: 'h3', name: 'رياضة اليوم', desc: 'نتائج ومباريات', f: '٣٤٠ ألف', color: '#2e7d32', follow: false }],
    calls: [{ id: uid(), cid: 'c1', dir: 'in', video: false, t: now - 5 * 3600e3, dur: 312 }, { id: uid(), cid: 'c2', dir: 'missed', video: true, t: now - DAY, dur: 0 }, { id: uid(), cid: 'c4', dir: 'out', video: false, t: now - 2 * DAY, dur: 95 }, { id: uid(), cid: 'c3', dir: 'in', video: true, t: now - 4 * DAY, dur: 1240 }],
    set: { theme: 'light', wp: 0, font: 'm', enterSend: false, notif: true, sound: true, preview: true, receipts: true, lastSeenP: 'الجميع', photoP: 'الجميع', aboutP: 'الجميع', pin: '', disappear: 'إيقاف', lang: 'العربية' }
  };
}

/* ---------- أدوات ---------- */
const chatOf = id => S.chats.find(c => c.id === id);
const last = c => c.msgs[c.msgs.length - 1];
const nf = n => String(n);
const lat = { hour: '2-digit', minute: '2-digit', hour12: true };
const ftime = t => new Date(t).toLocaleTimeString('ar-u-nu-latn', lat);
function dayLabel(t) {
  const d = new Date(t), n = new Date(); const s = x => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime(); const diff = Math.round((s(n) - s(d)) / DAY);
  if (diff === 0) return 'اليوم'; if (diff === 1) return 'أمس'; if (diff < 7) return d.toLocaleDateString('ar', { weekday: 'long' });
  return d.toLocaleDateString('ar-u-nu-latn', { day: 'numeric', month: 'long', year: 'numeric' });
}
const listTime = t => { const l = dayLabel(t); return l === 'اليوم' ? ftime(t) : (l === 'أمس' ? l : (Date.now() - t < 7 * DAY ? l : new Date(t).toLocaleDateString('ar-u-nu-latn', { day: '2-digit', month: '2-digit', year: '2-digit' }))); };
const fdur = s => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;
const initial = n => [...(n || '?')][0];
function av(c, size = 49) {
  const st = `width:${size}px;height:${size}px;font-size:${size * .42}px;`;
  if (!c) return `<div class="av" style="${st}">${ic('person')}</div>`;
  if (c.photo) return `<div class="av" style="${st}"><img src="${c.photo}"></div>`;
  return `<div class="av" style="${st}background:${c.color || '#b0bec5'}">${c.isGroup ? ic('people') : (c.me ? initial(c.name) : initial(c.name))}</div>`;
}
const meChat = () => ({ ...S.me, me: true });
function preview(m) {
  if (!m) return '';
  if (m.deleted) return '🚫 تم حذف هذه الرسالة';
  return { text: m.text, image: '📷 صورة', voice: '🎤 رسالة صوتية ' + fdur(m.dur || 0), doc: '📄 ' + m.name, loc: '📍 الموقع', contact: '👤 ' + m.name, poll: '📊 ' + m.q }[m.type] || m.text;
}
function tickIcon(m) {
  if (m.st === 'sent') return ic('check', 'tick'); if (m.st === 'del') return ic('checks', 'tick'); return ic('checks', 'tick r');
}
let toastT;
function toast(t) { const d = document.createElement('div'); d.className = 'toast'; d.textContent = t; $('#toasts').appendChild(d); setTimeout(() => d.remove(), 2600); }
function beep() { if (!S.set.sound) return; try { const a = new (window.AudioContext || window.webkitAudioContext)(), o = a.createOscillator(), g = a.createGain(); o.connect(g); g.connect(a.destination); o.frequency.value = 880; g.gain.setValueAtTime(.15, a.currentTime); g.gain.exponentialRampToValueAtTime(.001, a.currentTime + .35); o.start(); o.stop(a.currentTime + .35); } catch (e) { } }
function notify(title, body, cid) {
  if (!S.set.notif) return; beep();
  const d = document.createElement('div'); d.className = 'notif';
  const c = cid && chatOf(cid);
  d.innerHTML = `${av(c, 42)}<div><div class="n1">${esc(title)}</div><div class="n2">${esc(S.set.preview ? body : 'رسالة جديدة')}</div></div>`;
  d.onclick = () => { d.remove(); if (cid) openChat(cid); }; $('#toasts').appendChild(d); setTimeout(() => d.remove(), 4500);
  if (document.hidden && 'Notification' in window && Notification.permission === 'granted') {
    try { const n = new Notification(title, { body: S.set.preview ? body : 'رسالة جديدة', icon: 'icon.svg', tag: cid }); n.onclick = () => { window.focus(); if (cid) openChat(cid); }; } catch (e) { }
  }
}
function totalUnread() { return S.chats.filter(c => !c.archived || !c.muted).reduce((a, c) => a + (c.unread || 0), 0); }
function updTitle() { const u = totalUnread(); document.title = (u ? `(${u}) ` : '') + APP; }

/* ---------- تنقل ---------- */
let stack = [], tab = 0, filter = 'all', selList = new Set(), selMsg = new Set(), q = '', replyTo = null, openId = null, emojiOpen = false, recording = null, curAudio = null, timers = [];
const app = () => $('#app');
function nav(name, p = {}, replace = false) { if (replace) stack.pop(); stack.push({ name, p }); selList.clear(); selMsg.clear(); render(true); }
function back() { if (!stack.length) return; const t = stack.pop(); if (t.name === 'chat') { openId = null; } if (t.onClose) t.onClose(); selList.clear(); selMsg.clear(); render(true); }
function render(anim) {
  const top = stack[stack.length - 1]; if (!top) return;
  document.documentElement.dataset.theme = S.set.theme === 'dark' || (S.set.theme === 'auto' && matchMedia('(prefers-color-scheme:dark)').matches) ? 'dark' : 'light';
  document.body.dataset.font = S.set.font;
  const R = SCREENS[top.name]; const sy = $('#list') ? $('#list').scrollTop : 0;
  app().innerHTML = `<div class="screen ${R.cls || ''} ${anim ? 'in' : ''}" id="scr">${R.html(top.p)}</div>`;
  if (R.mount) R.mount(top.p); if (top.name === 'main' && !anim && $('#list')) $('#list').scrollTop = sy;
  updTitle();
}
function ov(html) { $('#overlay').innerHTML = html; }
const closeOv = () => ov('');
function menu(items) { ov(`<div class="scrim" data-act="closeov"></div><div class="menu">${items.map(([l, a, arg]) => `<button data-act="${a}" data-arg="${esc(arg ?? '')}">${l}</button>`).join('')}</div>`); }
function dialog(title, text, ok, okAct, o = {}) {
  ov(`<div class="scrim" data-act="closeov"></div><div class="dlg"><h3>${title}</h3>${text ? `<p>${text}</p>` : ''}${o.input !== undefined ? `<input id="dlgi" value="${esc(o.input)}" placeholder="${esc(o.ph || '')}">` : ''}<div class="acts"><button data-act="closeov">إلغاء</button><button id="dlgok">${ok}</button></div></div>`);
  $('#dlgok').onclick = () => { const v = $('#dlgi') ? $('#dlgi').value : null; closeOv(); okAct(v); };
  if ($('#dlgi')) $('#dlgi').focus();
}

/* ---------- شاشات ---------- */
const SCREENS = {};
const logo = `<img class="logo" src="icon.svg" alt="">`;

SCREENS.welcome = {
  cls: 'auth', html: () => `<div class="sp"></div>${logo}<h2>مرحباً بك في ${APP}</h2><p>اقرأ <a>سياسة الخصوصية</a>. اضغط "موافقة ومتابعة" لقبول <a>شروط الخدمة</a>.</p><button class="btn" data-act="toPhone">موافقة ومتابعة</button><div class="sp"></div><p style="font-size:.85em">🔒 رسائلك مشفّرة ومحفوظة على جهازك فقط (AES-256)</p>`
};
SCREENS.phone = {
  cls: 'auth', html: () => `<h2 style="margin-top:40px">أدخل رقم هاتفك</h2><p>سيرسل ${APP} رمز تحقق لتأكيد رقمك. قد تُطبَّق رسوم الرسائل.</p>
  <div class="pgrow"><select id="cc">${[['+966', 'السعودية'], ['+964', 'العراق'], ['+20', 'مصر'], ['+971', 'الإمارات'], ['+962', 'الأردن'], ['+965', 'الكويت'], ['+974', 'قطر'], ['+968', 'عُمان'], ['+973', 'البحرين'], ['+967', 'اليمن'], ['+212', 'المغرب'], ['+213', 'الجزائر'], ['+216', 'تونس'], ['+249', 'السودان'], ['+963', 'سوريا'], ['+961', 'لبنان'], ['+970', 'فلسطين'], ['+218', 'ليبيا']].map(([c, n]) => `<option value="${c}">${n} (${c})</option>`).join('')}</select><input id="ph" type="tel" inputmode="numeric" placeholder="رقم الهاتف" autofocus></div><div class="sp"></div><button class="btn" data-act="sendOtp">التالي</button>`
};
let otpCode = '', otpPhone = '';
SCREENS.otp = {
  cls: 'auth', html: p => `<h2 style="margin-top:40px">التحقق من ${esc(p.phone)}</h2><p>أرسلنا رمزاً مكوناً من ٦ أرقام. أدخله أدناه.</p><input class="fld otp" id="otp" maxlength="6" inputmode="numeric" placeholder="——————"><p id="oerr" style="color:#e53935;margin-top:10px"></p><p>لم يصلك الرمز؟ <a data-act="resend">إعادة الإرسال</a></p>`,
  mount: () => { const i = $('#otp'); i.focus(); i.oninput = () => { if (i.value.length === 6) { if (i.value === otpCode) { nav('profileSetup', { phone: otpPhone }, true); } else $('#oerr').textContent = 'الرمز غير صحيح'; } }; }
};
SCREENS.profileSetup = {
  cls: 'auth', html: () => `<h2 style="margin-top:30px">معلومات الملف الشخصي</h2><p>أدخل اسمك وصورة اختيارية.</p><div data-act="pickMyPhoto" id="pp" style="cursor:pointer">${av({ name: '', color: '#b0bec5', photo: window._pp }, 120)}</div><input class="fld" id="pname" placeholder="اكتب اسمك هنا" maxlength="25" style="margin-top:24px;text-align:start"><div class="sp"></div><button class="btn" data-act="finishProfile">التالي</button>`
};

/* --- الرئيسية --- */
function filteredChats() {
  let l = S.chats.filter(c => !c.archived && c.msgs.length || (!c.archived && c.isGroup));
  if (filter === 'unread') l = l.filter(c => c.unread); if (filter === 'fav') l = l.filter(c => c.fav); if (filter === 'groups') l = l.filter(c => c.isGroup);
  if (q) l = l.filter(c => c.name.includes(q) || c.msgs.some(m => m.text && m.text.includes(q)));
  return l.sort((a, b) => (b.pinned - a.pinned) || ((last(b)?.t || 0) - (last(a)?.t || 0)));
}
function chatRow(c) {
  const m = last(c), sel = selList.has(c.id);
  const who = c.isGroup && m && m.from !== 'me' ? (chatOf(m.from)?.name.split(' ')[0] || '') + ': ' : '';
  return `<div class="row ${sel ? 'sel' : ''}" data-act="rowTap" data-arg="${c.id}" data-lp="row">${av(c)}<span class="chk">${ic('check')}</span><div class="mid"><div class="t1"><span class="nm">${esc(c.name)}</span><span class="tm ${c.unread ? 'u' : ''}">${m ? listTime(m.t) : ''}</span></div>
  <div class="t2"><span class="lm">${c.typing ? `<span class="typ">${c.isGroup ? '' : ''}يكتب…</span>` : `${m && m.from === 'me' && !m.deleted ? tickIcon(m) : ''}${esc(who)}${esc(preview(m))}`}</span><span style="display:flex;gap:6px;align-items:center">${c.muted ? ic('mute', 'tick') : ''}${c.pinned ? ic('pin', 'tick') : ''}${c.unread ? `<span class="badge">${c.unread}</span>` : ''}</span></div></div></div>`;
}
function topBar() {
  if (selList.size) {
    const one = selList.size === 1 ? chatOf([...selList][0]) : null;
    return `<div class="bar">${ibtn('close', 'clearSel')}<h2>${selList.size}</h2>${ibtn('pin', 'selPin')}${ibtn('mute', 'selMute')}${ibtn('archive', 'selArch')}${ibtn('del', 'selDel')}${ibtn('more', 'selMore')}</div>`;
  }
  const t = ['', 'التحديثات', 'المجتمعات', 'المكالمات'][tab];
  return `<div class="bar"><h1>${tab === 0 ? APP : t}</h1>${ibtn('camera', 'cam')}${ibtn('search', 'msearch')}${ibtn('more', 'mainMenu')}</div>`;
}
SCREENS.main = {
  html: () => {
    let body = '';
    if (tab === 0) {
      const arch = S.chats.filter(c => c.archived);
      body = `<div class="search" data-act="msearch">${ic('search')}<span>اسأل ${APP} أو ابحث</span></div><div class="chips">${[['all', 'الكل'], ['unread', 'غير مقروءة'], ['fav', 'المفضلة'], ['groups', 'المجموعات']].map(([k, l]) => `<button class="chip ${filter === k ? 'on' : ''}" data-act="filt" data-arg="${k}">${l}</button>`).join('')}</div>`
        + (arch.length && filter === 'all' ? `<div class="row" data-act="archived" style="gap:24px;color:var(--tx2)">${ic('archive')}<b style="flex:1;color:var(--tx)">مؤرشفة</b><span>${arch.length}</span></div>` : '')
        + filteredChats().map(chatRow).join('') || '';
      if (!filteredChats().length) body += `<div class="empty">لا توجد محادثات</div>`;
      body += `<div class="sub" style="text-align:center;margin-top:10px">${ic('lock', 'tick')} رسائلك الشخصية <b>مشفّرة</b></div>`;
    } else if (tab === 1) {
      const mine = S.myStatus.length;
      const rows = S.statuses.filter(s => s.items.length);
      body = `<div class="sec">الحالة</div><div class="row" data-act="${mine ? 'viewStatus' : 'newStatus'}" data-arg="me" style="position:relative"><div class="ring ${mine ? '' : 'none'}">${av({ ...S.me, me: true }, 52)}</div><span class="plus">+</span><div class="mid"><div class="nm">حالتي</div><div class="sub" style="padding:0">${mine ? ftime(S.myStatus[S.myStatus.length - 1].t) : 'اضغط لإضافة تحديث للحالة'}</div></div></div>
      <div class="sub" style="padding-top:12px">التحديثات الأخيرة</div>${rows.map(s => { const c = chatOf(s.uid), seen = s.items.every(i => i.viewed); return `<div class="row" data-act="viewStatus" data-arg="${s.uid}"><div class="ring ${seen ? 'seen' : ''}">${av(c, 52)}</div><div class="mid"><div class="nm">${esc(c.name)}</div><div class="sub" style="padding:0">${ftime(s.items[s.items.length - 1].t)}</div></div></div>`; }).join('')}
      <div class="sec">القنوات <small data-act="exploreCh" style="color:var(--g2)">استكشاف</small></div>${S.channels.map(h => `<div class="row" data-act="toggleCh" data-arg="${h.id}"><div class="av" style="width:49px;height:49px;background:${h.color}">${ic('chat')}</div><div class="mid"><div class="nm">${esc(h.name)}</div><div class="sub" style="padding:0">${esc(h.desc)} • ${h.f} متابع</div></div><button class="chip ${h.follow ? 'on' : ''}">${h.follow ? 'تتابعها' : 'متابعة'}</button></div>`).join('')}`;
    } else if (tab === 2) {
      body = `<div class="row" data-act="newGroup"><div class="av" style="width:49px;height:49px;background:var(--g2);border-radius:14px">${ic('comm')}</div><div class="mid"><div class="nm">مجتمع جديد</div></div></div><div class="blk"></div>
      <div class="row" data-act="openChat" data-arg="g1"><div class="av" style="width:49px;height:49px;background:#4db6ac;border-radius:14px">${ic('comm')}</div><div class="mid"><div class="nm">عائلتنا</div><div class="sub" style="padding:0">مجموعتان</div></div></div>
      ${S.chats.filter(c => c.isGroup).map(c => `<div class="row" data-act="openChat" data-arg="${c.id}" style="padding-inline-start:40px">${av(c, 40)}<div class="mid"><div class="nm">${esc(c.name)}</div><div class="sub" style="padding:0">${c.members.length + 1} أعضاء</div></div></div>`).join('')}
      <div class="empty" style="padding:30px">أنشئ مجتمعاً لتجمع مجموعاتك وتبقى على تواصل مع الجميع.</div>`;
    } else {
      body = `<div class="row" data-act="callLink"><div class="av" style="width:49px;height:49px;background:var(--g2)">${ic('link')}</div><div class="mid"><div class="nm">إنشاء رابط مكالمة</div><div class="sub" style="padding:0">شارك رابطاً لمكالمة ${APP}</div></div></div>
      <div class="sec">الأحدث</div>${S.calls.sort((a, b) => b.t - a.t).map(k => { const c = chatOf(k.cid); return `<div class="row" data-act="callInfoRow" data-arg="${k.id}">${av(c)}<div class="mid"><div class="nm" style="${k.dir === 'missed' ? 'color:#e53935' : ''}">${esc(c.name)}</div><div class="sub" style="padding:0;display:flex;gap:4px;align-items:center"><span style="color:${k.dir === 'missed' ? '#e53935' : 'var(--g2)'};display:inline-flex;transform:${k.dir === 'out' ? '' : 'rotate(90deg)'}">${ic('arrow', 'tick')}</span>${dayLabel(k.t)}, ${ftime(k.t)}</div></div><span data-act="startCall" data-arg="${k.cid}|${k.video ? 1 : 0}" style="color:var(--g2)">${ic(k.video ? 'video' : 'phone')}</span></div>`; }).join('')}`;
    }
    const fab = tab === 0 ? `<button class="fab" data-act="newChat">${ic('chat')}</button>` : tab === 1 ? `<button class="fab sm" data-act="newStatusText">${ic('pencil')}</button><button class="fab" data-act="newStatus">${ic('camera')}</button>` : tab === 3 ? `<button class="fab" data-act="newCall">${ic('phone')}</button>` : '';
    const tabs = [['chat', 'المحادثات', totalUnread()], ['upd', 'التحديثات', S.statuses.filter(s => s.items.some(i => !i.viewed)).length], ['comm', 'المجتمعات', 0], ['phone', 'المكالمات', S.calls.filter(k => k.dir === 'missed' && !k.seen).length]];
    return `${topBar()}<div class="scroll" id="list">${body}</div><div class="fabs">${fab}</div><div class="nav">${tabs.map(([i, l, b], n) => `<button class="${tab === n ? 'on' : ''}" data-act="tab" data-arg="${n}"><span class="pl">${ic(i)}${b ? `<span class="badge">${b}</span>` : ''}</span>${l}</button>`).join('')}</div>`;
  }
};
SCREENS.search = {
  html: p => `<div class="bar">${ibtn('back', 'back')}<input id="gs" placeholder="بحث…" style="flex:1;background:none;border:0;font-size:1.1em" autofocus></div><div class="scroll" id="sres"></div>`,
  mount: () => { const i = $('#gs'); i.focus(); const go = () => { const v = i.value.trim(); let h = ''; if (v) { const cs = S.chats.filter(c => c.name.includes(v)); h += cs.length ? `<div class="sec">جهات الاتصال</div>` + cs.map(c => `<div class="row" data-act="openChat" data-arg="${c.id}">${av(c)}<div class="mid nm">${esc(c.name)}</div></div>`).join('') : ''; const ms = []; S.chats.forEach(c => c.msgs.forEach(m => { if (m.text && m.text.includes(v) && !m.deleted) ms.push([c, m]); })); h += ms.length ? `<div class="sec">الرسائل</div>` + ms.slice(0, 40).map(([c, m]) => `<div class="row" data-act="openChat" data-arg="${c.id}|${m.id}">${av(c)}<div class="mid"><div class="t1"><span class="nm">${esc(c.name)}</span><span class="tm">${listTime(m.t)}</span></div><div class="t2"><span class="lm">${esc(m.text)}</span></div></div></div>`).join('') : ''; if (!cs.length && !ms.length) h = `<div class="empty">لا توجد نتائج لـ "${esc(v)}"</div>`; } $('#sres').innerHTML = h; }; i.oninput = go; }
};
SCREENS.archived = {
  html: () => `<div class="bar">${ibtn('back', 'back')}<h2>مؤرشفة</h2></div><div class="scroll">${S.chats.filter(c => c.archived).map(chatRow).join('') || '<div class="empty">لا توجد محادثات مؤرشفة</div>'}</div>`
};
SCREENS.newChat = {
  html: () => `<div class="bar">${ibtn('back', 'back')}<h2>تحديد جهة اتصال<br><small style="font-weight:400;color:var(--tx2);font-size:.7em">${S.chats.filter(c => !c.isGroup).length} جهة اتصال</small></h2>${ibtn('search', 'ncsearch')}</div><div class="scroll">
  <div class="row" data-act="newGroup"><div class="av" style="width:49px;height:49px;background:var(--g2)">${ic('people')}</div><div class="mid nm">مجموعة جديدة</div></div>
  <div class="row" data-act="newContact"><div class="av" style="width:49px;height:49px;background:var(--g2)">${ic('person')}</div><div class="mid nm">جهة اتصال جديدة</div></div>
  <div class="row" data-act="newComm"><div class="av" style="width:49px;height:49px;background:var(--g2)">${ic('comm')}</div><div class="mid nm">مجتمع جديد</div></div>
  <div class="sec">جهات الاتصال على ${APP}</div><div id="ncl">${S.chats.filter(c => !c.isGroup).sort((a, b) => a.name.localeCompare(b.name, 'ar')).map(c => `<div class="row" data-act="openChat" data-arg="${c.id}">${av(c)}<div class="mid"><div class="nm">${esc(c.name)}</div><div class="sub" style="padding:0">${esc(c.about)}</div></div></div>`).join('')}</div></div>`
};
SCREENS.newGroup = {
  html: p => { const sel = p.sel || []; const step2 = p.step2; return `<div class="bar">${ibtn('back', 'back')}<h2>${step2 ? 'مجموعة جديدة' : 'إضافة أعضاء'}<br><small style="font-weight:400;color:var(--tx2);font-size:.7em">${step2 ? 'أدخل اسم المجموعة' : `${sel.length} من ${S.chats.filter(c => !c.isGroup).length}`}</small></h2></div>
  ${step2 ? `<div class="hero"><div class="av" style="width:90px;height:90px;background:#b0bec5">${ic('camera')}</div><input class="fld" id="gname" placeholder="اسم المجموعة" maxlength="25" style="margin-top:14px;text-align:start"></div><div class="sec">الأعضاء: ${sel.length}</div><div class="scroll">${sel.map(i => { const c = chatOf(i); return `<div class="row">${av(c, 40)}<div class="mid nm">${esc(c.name)}</div></div>`; }).join('')}</div>`
      : `<div style="display:flex;gap:10px;padding:8px 16px;overflow-x:auto;min-height:${sel.length ? 80 : 0}px">${sel.map(i => `<div style="text-align:center;font-size:.75em" data-act="gsel" data-arg="${i}">${av(chatOf(i), 44)}${esc(chatOf(i).name.split(' ')[0])}</div>`).join('')}</div><div class="scroll">${S.chats.filter(c => !c.isGroup).map(c => `<div class="row" data-act="gsel" data-arg="${c.id}">${av(c, 44)}<div class="mid nm">${esc(c.name)}</div>${sel.includes(c.id) ? `<span style="color:var(--g2)">${ic('check')}</span>` : ''}</div>`).join('')}</div>`}
  <div class="fabs"><button class="fab" data-act="${step2 ? 'mkGroup' : 'gnext'}">${ic(step2 ? 'check' : 'back')}</button></div>`; }
};

/* --- الدردشة --- */
function statusLine(c) {
  if (c.typing) return 'يكتب…'; if (c.isGroup) return c.members.map(i => chatOf(i)?.name.split(' ')[0]).concat('أنت').join('، ');
  if (c.online) return 'متصل الآن'; const l = dayLabel(c.lastSeen); return 'آخر ظهور ' + (l === 'اليوم' ? 'اليوم' : l === 'أمس' ? 'أمس' : l) + ' في ' + ftime(c.lastSeen);
}
function hl(t) { const s = esc(t); const sq = SCREENS.chat.sq; return sq ? s.split(esc(sq)).join(`<mark>${esc(sq)}</mark>`) : s; }
function msgHTML(m, c) {
  const out = m.from === 'me', sel = selMsg.has(m.id); let body = '';
  const sender = chatOf(m.from);
  if (c.isGroup && !out) body += `<div class="who" style="color:${sender?.color}">${esc(sender?.name || '')}</div>`;
  if (m.fwd) body += `<div style="font-size:.75em;color:var(--tx2);font-style:italic">↪ تمت إعادة توجيهها</div>`;
  if (m.reply) { const r = c.msgs.find(x => x.id === m.reply); if (r) body += `<div class="quote" data-act="jump" data-arg="${r.id}"><b>${r.from === 'me' ? 'أنت' : esc(chatOf(r.from)?.name || '')}</b>${esc(preview(r))}</div>`; }
  if (m.deleted) body += `<span class="del">🚫 ${out ? 'لقد حذفت هذه الرسالة' : 'تم حذف هذه الرسالة'}</span>`;
  else if (m.type === 'text') body += `<span class="txt">${hl(m.text)}</span>`;
  else if (m.type === 'image') body += `<img class="pic" src="${m.src}" data-act="viewImg" data-arg="${m.id}">${m.text ? `<span class="txt">${hl(m.text)}</span>` : ''}`;
  else if (m.type === 'voice') { const bars = Array.from({ length: 28 }, (_, i) => 6 + ((i * 37 + (m.dur || 5) * 11) % 20)); body += `<div class="voice" data-act="playVoice" data-arg="${m.id}"><span class="pp" id="pp-${m.id}">${ic('play')}</span><div class="wave" id="wv-${m.id}">${bars.map(h => `<i style="height:${h}px"></i>`).join('')}</div><small>${fdur(m.dur || 0)}</small></div>`; }
  else if (m.type === 'doc') body += `<div class="doc">${ic('doc')}<div><div>${esc(m.name)}</div><small style="color:var(--tx2)">${esc(m.size || '')}</small></div></div>`;
  else if (m.type === 'loc') body += `<div class="map">${ic('loc')}</div><div>📍 موقعي الحالي</div><small style="color:var(--tx2)">${esc(m.text || '')}</small>`;
  else if (m.type === 'contact') body += `<div class="card">${av({ name: m.name, color: '#78909c' }, 40)}<div><div>${esc(m.name)}</div><small style="color:var(--tx2)">${esc(m.phone)}</small></div></div>`;
  else if (m.type === 'poll') { const tot = m.opts.reduce((a, o) => a + o.v.length, 0); body += `<div class="poll"><b>📊 ${esc(m.q)}</b>${m.opts.map((o, i) => `<div class="opt" data-act="vote" data-arg="${m.id}|${i}"><div style="display:flex;justify-content:space-between"><span>${o.v.includes('me') ? '✅ ' : '⚪ '}${esc(o.t)}</span><span>${o.v.length}</span></div><div class="bar2"><i style="width:${tot ? o.v.length / tot * 100 : 0}%"></i></div></div>`).join('')}</div>`; }
  const meta = `<span class="meta">${m.star ? ic('star', 'st') : ''}${ftime(m.t)}${out && !m.deleted ? tickIcon(m) : ''}</span>`;
  return `<div class="mrow ${out ? 'out' : 'in'} ${sel ? 'sel' : ''}" id="m-${m.id}" data-act="msgTap" data-arg="${m.id}" data-lp="msg"><div class="bub">${body}${meta}</div>${m.react ? `<div class="react">${m.react}</div>` : ''}</div>`;
}
function msgsHTML(c) {
  let h = `<div class="enc" data-act="encInfo">${ic('lock', 'tick')} الرسائل والمكالمات مشفّرة. لا يمكن لأحد خارج هذه المحادثة قراءتها. اضغط للمزيد.</div>`, ld = '';
  c.msgs.forEach(m => { const d = dayLabel(m.t); if (d !== ld) { h += `<div class="dsep">${d}</div>`; ld = d; } h += msgHTML(m, c); });
  if (c.typing) h += `<div class="mrow in"><div class="bub">⋯ يكتب</div></div>`;
  return h;
}
function footHTML(c) {
  if (recording) return `<div class="rec"><span class="dot"></span><span id="rt">0:00</span><span style="flex:1;color:var(--tx2)">جارٍ التسجيل…</span><button data-act="recCancel" style="color:#e53935">${ic('del')}</button></div><button class="sendb" data-act="recSend">${ic('send')}</button>`;
  const txt = c.draft || '';
  return `<div class="inp">${ibtn('emoji', 'emoji')}<textarea id="inp" rows="1" placeholder="رسالة">${esc(txt)}</textarea>${ibtn('attach', 'attach')}${txt.trim() ? '' : ibtn('camera', 'camPick')}</div><button class="sendb" data-act="${txt.trim() ? 'send' : 'recStart'}" id="sb">${ic(txt.trim() ? 'send' : 'mic')}</button>`;
}
function chatBar(c) {
  if (selMsg.size) { const one = selMsg.size === 1; return `<div class="bar">${ibtn('close', 'clearSel')}<h2>${selMsg.size}</h2>${one ? ibtn('reply', 'msgReply') : ''}${ibtn('star', 'msgStar')}${one ? ibtn('doc', 'msgCopy') : ''}${ibtn('fwd', 'msgFwd')}${ibtn('del', 'msgDel')}</div>`; }
  return `<div class="bar">${ibtn('back', 'back')}<div class="hd" data-act="info">${av(c, 40)}<div style="min-width:0"><div class="nm">${esc(c.name)}</div><div class="st" id="hst">${esc(statusLine(c))}</div></div></div>${ibtn('video', 'vcall')}${ibtn('phone', 'acall')}${ibtn('more', 'chatMenu')}</div>`;
}
SCREENS.chat = {
  cls: 'chat', sq: '',
  html: p => { const c = chatOf(p.id); const wp = WPS[S.set.wp][1]; return `<div id="cbar">${chatBar(c)}</div><div id="sbar"></div><div id="msgs" style="background-color:${wp || 'var(--chatbg)'}">${msgsHTML(c)}</div><div id="rp"></div><div class="foot" id="foot">${footHTML(c)}</div><div id="emo"></div>`; },
  mount: p => { bindInput(); const m = $('#msgs'); if (p.jump) { const e = $('#m-' + p.jump); if (e) { e.scrollIntoView({ block: 'center' }); e.firstChild.style.outline = '2px solid var(--g2)'; return; } } m.scrollTop = m.scrollHeight; }
};
function bindInput() {
  const i = $('#inp'); if (!i) return; const c = chatOf(openId);
  const fit = () => { i.style.height = '44px'; i.style.height = Math.min(120, i.scrollHeight) + 'px'; };
  i.oninput = () => { const had = !!c.draft.trim(); c.draft = i.value; fit(); if (!!c.draft.trim() !== had) { $('#sb').innerHTML = ic(c.draft.trim() ? 'send' : 'mic'); $('#sb').dataset.act = c.draft.trim() ? 'send' : 'recStart'; const cam = $('.inp .ib:last-child'); if (cam && cam.dataset.act === 'camPick') cam.style.display = c.draft.trim() ? 'none' : ''; } save(); };
  i.onkeydown = e => { if (e.key === 'Enter' && !e.shiftKey && S.set.enterSend) { e.preventDefault(); sendText(); } };
  if (c.draft) fit();
}
function updChat(scroll = true) {
  if (!openId || stack[stack.length - 1].name !== 'chat') return; const c = chatOf(openId), m = $('#msgs'); if (!m) return;
  const near = m.scrollHeight - m.scrollTop - m.clientHeight < 140;
  m.innerHTML = msgsHTML(c); $('#cbar').innerHTML = chatBar(c);
  if (scroll && near) m.scrollTop = m.scrollHeight;
}
function renderReply() {
  const c = chatOf(openId), r = replyTo && c.msgs.find(m => m.id === replyTo);
  $('#rp').innerHTML = r ? `<div class="replybar"><div><b>${r.from === 'me' ? 'أنت' : esc(chatOf(r.from)?.name)}</b>${esc(preview(r))}</div><button data-act="cancelReply">${ic('close')}</button></div>` : '';
}
function openChat(id, jump) {
  const c = chatOf(id); if (!c) return; openId = id; replyTo = null; recording = null; emojiOpen = false; SCREENS.chat.sq = '';
  c.unread = 0; c.msgs.forEach(m => { if (m.from !== 'me') m.read = true; });
  if (stack.length && stack[stack.length - 1].name === 'chat') stack.pop();
  nav('chat', { id, jump }); save();
}
function pushMsg(c, m) { c.msgs.push({ id: uid(), t: Date.now(), from: 'me', st: 'sent', ...m }); save(); updChat(); const mm = c.msgs[c.msgs.length - 1]; autoReply(c, mm); return mm; }
function sendText() { const c = chatOf(openId), i = $('#inp'); const t = (i ? i.value : c.draft).trim(); if (!t) return; c.draft = ''; const m = { type: 'text', text: t.slice(0, 4000) }; if (replyTo) m.reply = replyTo; replyTo = null; if (i) { i.value = ''; i.style.height = '44px'; } pushMsg(c, m); $('#foot').innerHTML = footHTML(c); bindInput(); renderReply(); $('#inp').focus(); }
function autoReply(c, m) {
  const t1 = setTimeout(() => { m.st = 'del'; updChat(false); updRow(); save(); }, 700);
  const t2 = setTimeout(() => { m.st = S.set.receipts ? 'read' : 'del'; updChat(false); updRow(); save(); }, 1700);
  timers.push(t1, t2);
  if (c.id === 'c8' && false) return;
  const t3 = setTimeout(() => { c.typing = true; if (openId === c.id) { $('#hst') && ($('#hst').textContent = 'يكتب…'); updChat(); } updRow(); }, 2200);
  const t4 = setTimeout(() => {
    c.typing = false; const from = c.isGroup ? c.members[Math.floor(Math.random() * c.members.length)] : c.id;
    c.online = true; c.lastSeen = Date.now(); incoming(c, { from, type: 'text', text: REPLIES[Math.floor(Math.random() * REPLIES.length)] });
  }, 4200 + Math.random() * 2000);
  timers.push(t3, t4);
}
function incoming(c, m) {
  c.msgs.push({ id: uid(), t: Date.now(), st: 'read', ...m }); const viewing = openId === c.id && stack[stack.length - 1].name === 'chat' && !document.hidden;
  if (!viewing) { c.unread = (c.unread || 0) + 1; if (!c.muted) notify(c.isGroup ? c.name : c.name, (c.isGroup ? chatOf(m.from).name.split(' ')[0] + ': ' : '') + preview(m), c.id); }
  else beep();
  if (viewing && $('#hst')) $('#hst').textContent = statusLine(c); updChat(); updRow(); save(); updTitle();
}
function updRow() { const t = stack[stack.length - 1]; if (t && (t.name === 'main' || t.name === 'archived')) { const s = $('#list'); const y = s ? s.scrollTop : 0; render(); if ($('#list')) $('#list').scrollTop = y; } updTitle(); }

/* --- معلومات --- */
SCREENS.info = {
  html: p => { const c = chatOf(p.id); const media = c.msgs.filter(m => m.type === 'image').length, stars = c.msgs.filter(m => m.star).length;
    return `<div class="bar">${ibtn('back', 'back')}<h2>${c.isGroup ? 'معلومات المجموعة' : 'معلومات جهة الاتصال'}</h2>${ibtn('more', 'infoMenu')}</div><div class="scroll"><div class="hero"><div data-act="${c.isGroup ? '' : ''}">${av(c, 130)}</div><div class="nm">${esc(c.name)}</div><div class="ph">${c.isGroup ? `مجموعة · ${c.members.length + 1} أعضاء` : esc(c.phone)}</div></div>
    <div class="acts3"><button data-act="acall">${ic('phone')}صوتية</button><button data-act="vcall">${ic('video')}فيديو</button><button data-act="back">${ic('search')}بحث</button></div><div class="blk"></div>
    <div class="srow"><div><div class="s1">${c.isGroup ? 'وصف المجموعة' : 'الحالة'}</div><div class="s2">${esc(c.about)}</div></div></div><div class="blk"></div>
    <div class="srow" data-act="media"><div><div class="s1">الوسائط والروابط والمستندات</div></div><span>${media}</span></div>
    <div class="srow" data-act="starred" data-arg="${c.id}">${ic('star')}<div class="s1">الرسائل المميّزة بنجمة</div><span>${stars}</span></div><div class="blk"></div>
    <div class="srow" data-act="muteTog">${ic('bell')}<div><div class="s1">كتم الإشعارات</div></div><span class="sw ${c.muted ? 'on' : ''}"></span></div>
    <div class="srow" data-act="favTog">${ic('star')}<div><div class="s1">إضافة إلى المفضلة</div></div><span class="sw ${c.fav ? 'on' : ''}"></span></div>
    <div class="srow" data-act="disap">${ic('hist')}<div><div class="s1">الرسائل المؤقتة</div><div class="s2">${esc(c.disappear || S.set.disappear)}</div></div></div>
    <div class="srow" data-act="encInfo2">${ic('lock')}<div><div class="s1">التشفير</div><div class="s2">الرسائل والمكالمات مشفّرة. اضغط للتحقق.</div></div></div><div class="blk"></div>
    ${c.isGroup ? `<div class="sec">${c.members.length + 1} أعضاء</div><div class="row">${av(meChat(), 40)}<div class="mid"><div class="nm">أنت</div></div><small style="color:var(--g2);border:1px solid var(--g2);border-radius:4px;padding:1px 6px">مشرف المجموعة</small></div>${c.members.map(i => { const m = chatOf(i); return `<div class="row" data-act="openChat" data-arg="${i}">${av(m, 40)}<div class="mid"><div class="nm">${esc(m.name)}</div><div class="sub" style="padding:0">${esc(m.about)}</div></div></div>`; }).join('')}<div class="blk"></div><div class="srow" style="color:#e53935" data-act="leaveGroup"><div class="s1">مغادرة المجموعة</div></div>` : `<div class="srow" style="color:#e53935" data-act="blockC"><div class="s1">حظر ${esc(c.name)}</div></div><div class="srow" style="color:#e53935" data-act="blockC"><div class="s1">إبلاغ</div></div>`}</div>`; }
};
SCREENS.enc = {
  html: p => { const c = chatOf(p.id); return `<div class="bar">${ibtn('back', 'back')}<h2>التشفير</h2></div><div class="scroll"><div id="qrw"></div><p class="sub" style="text-align:center;font-size:1em;line-height:1.6;padding:0 24px">للتحقق من أن الرسائل مشفّرة، قارن هذا الرمز المكوّن من ٦٠ رقماً على جهاز ${esc(c.name)}.</p><div class="sec-grid" id="secg"></div><p class="sub" style="text-align:center;padding:0 24px 24px;line-height:1.6">${ic('lock', 'tick')} الرسائل المحفوظة على جهازك تُخزَّن بتشفير AES-256-GCM بمفتاح غير قابل للاستخراج. ${ENC_OK ? '' : '<br><b>تنبيه:</b> المتصفح لا يدعم التشفير هنا (يلزم HTTPS أو localhost).'}</p></div>`; },
  mount: async p => { const c = chatOf(p.id); const h = await sha((S.me.phone || '') + '|' + (c.phone || c.id)); const bytes = ENC_OK ? [...atob(h)].map(x => x.charCodeAt(0)) : [...h].map(x => x.charCodeAt(0)); let num = ''; for (let i = 0; num.length < 60; i++) num += String(bytes[i % bytes.length] * 7 + i * 13).padStart(5, '0').slice(-5); $('#secg').innerHTML = num.match(/.{5}/g).map(x => `<span>${x}</span>`).join(''); let q = ''; for (let i = 0; i < 441; i++) { const r = Math.floor(i / 21), cc = i % 21; const finder = (r < 7 && cc < 7) || (r < 7 && cc > 13) || (r > 13 && cc < 7); const on = finder ? ((r % 14 % 7 === 0 || cc % 14 % 7 === 0 || (r % 14 % 7 > 1 && r % 14 % 7 < 5 && cc % 14 % 7 > 1 && cc % 14 % 7 < 5)) ? 1 : 0) : (bytes[(i * 3) % bytes.length] >> (i % 8)) & 1; q += `<i class="${on ? 'k' : ''}"></i>`; } $('#qrw').innerHTML = `<div class="qr">${q}</div>`; }
};
SCREENS.starred = {
  html: p => { const l = []; S.chats.filter(c => !p.id || c.id === p.id).forEach(c => c.msgs.forEach(m => m.star && l.push([c, m]))); return `<div class="bar">${ibtn('back', 'back')}<h2>رسائل مميّزة بنجمة</h2></div><div class="scroll">${l.map(([c, m]) => `<div class="row" data-act="openChat" data-arg="${c.id}|${m.id}">${av(c, 40)}<div class="mid"><div class="t1"><span class="nm">${m.from === 'me' ? 'أنت' : esc(chatOf(m.from)?.name)} ← ${esc(c.name)}</span><span class="tm">${listTime(m.t)}</span></div><div class="t2"><span class="lm">${esc(preview(m))}</span></div></div></div>`).join('') || `<div class="empty">${ic('star')}<br>اضغط مطولاً على رسالة ثم اختر النجمة لتجدها هنا بسهولة</div>`}</div>`; }
};
SCREENS.media = { html: p => { const c = chatOf(p.id); const im = c.msgs.filter(m => m.type === 'image'); return `<div class="bar">${ibtn('back', 'back')}<h2>الوسائط</h2></div><div class="scroll">${im.length ? `<div style="display:grid;grid-template-columns:repeat(3,1fr);gap:3px;padding:3px">${im.map(m => `<img src="${m.src}" style="width:100%;aspect-ratio:1;object-fit:cover" data-act="viewImg" data-arg="${m.id}">`).join('')}</div>` : '<div class="empty">لا توجد وسائط</div>'}</div>`; } };

/* --- الحالة --- */
let stTimer = null;
SCREENS.status = {
  cls: 'full', html: p => { const items = p.uid === 'me' ? S.myStatus : chatOf(p.uid).items || S.statuses.find(s => s.uid === p.uid).items; const it = items[p.i], c = p.uid === 'me' ? meChat() : chatOf(p.uid);
    return `<div class="prog">${items.map((_, k) => `<i class="${k < p.i ? 'd' : k === p.i ? 'a' : ''}"><b></b></i>`).join('')}</div><div class="bar" style="background:none;color:#fff"><button data-act="back" class="ib" style="color:#fff">${ic('back')}</button>${av(c, 40)}<div style="flex:1"><div style="font-weight:600">${p.uid === 'me' ? 'حالتي' : esc(c.name)}</div><small>${ftime(it.t)}</small></div>${p.uid === 'me' ? `<button class="ib" style="color:#fff" data-act="delStatus" data-arg="${it.id}">${ic('del')}</button>` : ''}</div>
    <div class="sbody" style="background:${it.kind === 'text' ? it.bg : '#000'}" data-act="stNext">${it.kind === 'text' ? esc(it.text) : `<img src="${it.src}">`}</div>${p.uid !== 'me' ? `<div class="foot"><div class="inp" style="background:#fff2"><textarea id="sr" rows="1" placeholder="رد على الحالة…" style="color:#fff"></textarea></div><button class="sendb" data-act="stReply">${ic('send')}</button></div>` : `<div style="text-align:center;padding:16px;opacity:.8">👁 ${it.views || 0} مشاهدات</div>`}`; },
  mount: p => { const items = p.uid === 'me' ? S.myStatus : S.statuses.find(s => s.uid === p.uid).items; items[p.i].viewed = true; if (p.uid === 'me') items[p.i].views = (items[p.i].views || 0) + 0; save(); clearTimeout(stTimer); stTimer = setTimeout(() => { const t = stack[stack.length - 1]; if (t && t.name === 'status' && t.p === p) stNext(); }, 5000); }
};
function stNext() { const t = stack[stack.length - 1], p = t.p; const items = p.uid === 'me' ? S.myStatus : S.statuses.find(s => s.uid === p.uid).items; clearTimeout(stTimer); if (p.i + 1 < items.length) { t.p = { ...p, i: p.i + 1 }; render(); } else back(); }
SCREENS.statusNew = {
  cls: 'full', html: p => `<div class="bar" style="background:none;color:#fff"><button data-act="back" class="ib" style="color:#fff">${ic('close')}</button><div style="flex:1"></div><button class="ib" style="color:#fff" data-act="stBg">🎨</button></div><div class="sbody" id="stb" style="background:${p.bg}"><div id="stt" contenteditable="true" style="outline:0;min-width:60%;min-height:40px" data-ph="اكتب حالة"></div></div><div class="foot"><div style="flex:1"></div><button class="sendb" data-act="postStatus">${ic('send')}</button></div>`,
  mount: () => $('#stt').focus()
};

/* --- مكالمة --- */
let callT = null, callStream = null;
SCREENS.call = {
  cls: 'call', html: p => { const c = chatOf(p.id); return `${p.video ? '<video id="cv" autoplay muted playsinline></video>' : ''}<div class="pulse" style="border-radius:50%">${av(c, 130)}</div><div class="nm">${esc(c.name)}</div><div class="stt" id="cst">${p.incoming ? 'مكالمة ' + (p.video ? 'فيديو ' : 'صوتية ') + 'واردة…' : 'جارٍ الاتصال…'}</div>
    <div class="ctl" id="cctl">${p.incoming ? `<button class="end" data-act="callEnd">${ic('phone')}</button><button style="background:#25d366" data-act="callAccept">${ic('phone')}</button>` : `<button data-act="cTog" data-arg="spk">${ic('vol')}</button><button data-act="cTog" data-arg="vid">${ic('video')}</button><button data-act="cTog" data-arg="mic">${ic('mic')}</button><button class="end" data-act="callEnd" style="transform:rotate(135deg)">${ic('phone')}</button>`}</div>`; },
  mount: p => { if (!p.incoming) startCallFlow(p); if (p.video && !p.incoming) camStart(); }
};
async function camStart() { try { callStream = await navigator.mediaDevices.getUserMedia({ video: true, audio: false }); const v = $('#cv'); if (v) v.srcObject = callStream; } catch (e) { } }
function camStop() { if (callStream) { callStream.getTracks().forEach(t => t.stop()); callStream = null; } }
function startCallFlow(p) { let n = 0; clearInterval(callT); const st = $('#cst'); setTimeout(() => { if ($('#cst')) $('#cst').textContent = 'يرنّ…'; }, 1200); setTimeout(() => { if (!$('#cst')) return; callT = setInterval(() => { n++; if ($('#cst')) $('#cst').textContent = fdur(n); else clearInterval(callT); }, 1000); stack[stack.length - 1].p.t0 = Date.now(); $('#cst').textContent = '0:00'; }, 3500); }
function endCall() { const t = stack[stack.length - 1]; clearInterval(callT); camStop(); if (t && t.name === 'call') { const p = t.p; const dur = p.t0 ? Math.round((Date.now() - p.t0) / 1000) : 0; S.calls.push({ id: uid(), cid: p.id, dir: p.incoming ? (p.t0 ? 'in' : 'missed') : 'out', video: !!p.video, t: Date.now(), dur }); save(); back(); } }
function startCall(id, video) { nav('call', { id, video: !!video }); }

/* --- الإعدادات --- */
function sw(on) { return `<span class="sw ${on ? 'on' : ''}"></span>`; }
const SET = {
  main: () => ({ title: 'الإعدادات', html: `<div class="srow" data-act="editProfile" style="padding:16px 20px">${av(meChat(), 64)}<div><div class="s1" style="font-size:1.2em">${esc(S.me.name)}</div><div class="s2">${esc(S.me.about || '')}</div></div></div><div class="blk"></div>${[['person', 'الحساب', 'الخصوصية، الأمان، تغيير الرقم', 'account'], ['lock', 'الخصوصية', 'آخر ظهور، الصورة، قفل التطبيق', 'privacy'], ['chat', 'الدردشات', 'السمة، الخلفيات، سجل الدردشات', 'chats'], ['bell', 'الإشعارات', 'الرسائل، المجموعات، النغمات', 'notif'], ['upd', 'التخزين والبيانات', 'استخدام الشبكة والتخزين', 'storage'], ['star', 'الرسائل المميزة', '', 'starredAll'], ['comm', 'الأجهزة المرتبطة', 'ربط جهاز جديد', 'devices'], ['help', 'المساعدة', 'مركز المساعدة، اتصل بنا', 'help']].map(([i, t, s, k]) => `<div class="srow" data-act="setPage" data-arg="${k}">${ic(i)}<div><div class="s1">${t}</div><div class="s2">${s}</div></div></div>`).join('')}<div class="srow" data-act="logout" style="color:#e53935"><div class="s1">تسجيل الخروج ومسح البيانات</div></div><p class="sub" style="text-align:center;padding:20px">من ${APP} · نسخة تصميم</p>` }),
  account: () => ({ title: 'الحساب', html: `<div class="srow" data-act="soon"><div><div class="s1">مفاتيح المرور</div></div></div><div class="srow" data-act="soon"><div><div class="s1">البريد الإلكتروني</div></div></div><div class="srow" data-act="soon"><div><div class="s1">التحقق بخطوتين</div></div></div><div class="srow" data-act="soon"><div><div class="s1">تغيير الرقم</div><div class="s2">${esc(S.me.phone)}</div></div></div><div class="srow" data-act="delAcc" style="color:#e53935"><div class="s1">حذف الحساب</div></div>` }),
  privacy: () => ({ title: 'الخصوصية', html: `<div class="sub">من يمكنه رؤية معلوماتي الشخصية</div>${[['آخر ظهور ومتصل', 'lastSeenP'], ['صورة الملف الشخصي', 'photoP'], ['الحالة / نبذة', 'aboutP']].map(([t, k]) => `<div class="srow" data-act="cyc" data-arg="${k}"><div><div class="s1">${t}</div><div class="s2">${S.set[k]}</div></div></div>`).join('')}<div class="srow" data-act="tog" data-arg="receipts"><div><div class="s1">إشعارات القراءة</div><div class="s2">إن عطّلتها فلن ترى علامة القراءة الزرقاء لدى الآخرين أيضاً</div></div>${sw(S.set.receipts)}</div><div class="srow" data-act="cyc" data-arg="disappear"><div><div class="s1">مدة الرسائل المؤقتة الافتراضية</div><div class="s2">${S.set.disappear}</div></div></div><div class="blk"></div><div class="srow" data-act="pinSet">${ic('lock')}<div><div class="s1">قفل التطبيق</div><div class="s2">${S.set.pin ? 'مفعّل — اضغط للتعطيل' : 'اطلب رمز PIN عند فتح التطبيق'}</div></div>${sw(!!S.set.pin)}</div>` }),
  chats: () => ({ title: 'الدردشات', html: `<div class="sub">العرض</div><div class="srow" data-act="cyc" data-arg="theme"><div><div class="s1">السمة</div><div class="s2">${{ light: 'فاتح', dark: 'داكن', auto: 'تلقائي' }[S.set.theme]}</div></div></div><div class="srow" data-act="wpPick"><div><div class="s1">خلفية الدردشة</div><div class="s2">${WPS[S.set.wp][0]}</div></div></div><div class="sub">إعدادات الدردشة</div><div class="srow" data-act="tog" data-arg="enterSend"><div><div class="s1">Enter للإرسال</div><div class="s2">ضغط Enter يرسل الرسالة</div></div>${sw(S.set.enterSend)}</div><div class="srow" data-act="cyc" data-arg="font"><div><div class="s1">حجم الخط</div><div class="s2">${{ s: 'صغير', m: 'متوسط', l: 'كبير' }[S.set.font]}</div></div></div><div class="srow" data-act="exportChats"><div><div class="s1">تصدير نسخة احتياطية (مشفّرة)</div></div></div><div class="srow" data-act="clearAll" style="color:#e53935"><div class="s1">مسح كل الدردشات</div></div>` }),
  notif: () => ({ title: 'الإشعارات', html: `<div class="srow" data-act="tog" data-arg="notif"><div><div class="s1">إشعارات الرسائل</div><div class="s2">عرض إشعار عند وصول رسالة</div></div>${sw(S.set.notif)}</div><div class="srow" data-act="tog" data-arg="sound"><div><div class="s1">الأصوات</div><div class="s2">نغمة عند وصول الرسائل</div></div>${sw(S.set.sound)}</div><div class="srow" data-act="tog" data-arg="preview"><div><div class="s1">إظهار المعاينة</div><div class="s2">عرض نص الرسالة داخل الإشعار</div></div>${sw(S.set.preview)}</div><div class="srow" data-act="askPerm"><div><div class="s1">إشعارات المتصفح</div><div class="s2">${'Notification' in window ? { granted: 'مسموح', denied: 'محظور من المتصفح', default: 'اضغط للسماح' }[Notification.permission] : 'غير مدعوم'}</div></div></div><div class="srow" data-act="testNotif"><div><div class="s1">إرسال إشعار تجريبي</div></div></div>` }),
  storage: () => ({ title: 'التخزين والبيانات', html: `<div class="srow"><div><div class="s1">عدد الرسائل</div><div class="s2">${S.chats.reduce((a, c) => a + c.msgs.length, 0)}</div></div></div><div class="srow"><div><div class="s1">حجم البيانات المشفّرة</div><div class="s2" id="sz">…</div></div></div><div class="srow"><div><div class="s1">التشفير</div><div class="s2">${ENC_OK ? 'AES-256-GCM (مفتاح غير قابل للاستخراج)' : 'غير متاح'}</div></div></div>`, mount: async () => { const e = await encObj(S); $('#sz') && ($('#sz').textContent = (e.length / 1024).toFixed(1) + ' ك.ب'); } }),
  devices: () => ({ title: 'الأجهزة المرتبطة', html: `<div class="hero">${logo.replace('class="logo"', 'style="width:120px"')}<p class="sub" style="text-align:center">استخدم ${APP} على أجهزة أخرى بدون الحاجة إلى هاتفك.</p><button class="btn" data-act="soon">ربط جهاز</button></div>` }),
  help: () => ({ title: 'المساعدة', html: `<div class="srow" data-act="soon">${ic('help')}<div class="s1">مركز المساعدة</div></div><div class="srow" data-act="soon">${ic('chat')}<div class="s1">اتصل بنا</div></div><div class="srow" data-act="soon">${ic('doc')}<div class="s1">الشروط وسياسة الخصوصية</div></div><div class="srow">${ic('help')}<div><div class="s1">معلومات التطبيق</div><div class="s2">نسخة تصميم محلية — بدون خادم</div></div></div>` })
};
SCREENS.settings = { html: p => { const s = SET[p.page || 'main'](); return `<div class="bar">${ibtn('back', 'back')}<h2>${s.title}</h2></div><div class="scroll">${s.html}</div>`; }, mount: p => { const s = SET[p.page || 'main'](); s.mount && s.mount(); } };
SCREENS.wp = { html: () => `<div class="bar">${ibtn('back', 'back')}<h2>خلفية الدردشة</h2></div><div class="scroll"><div class="wpg">${WPS.map(([n, c], i) => `<button class="${S.set.wp === i ? 'on' : ''}" style="background:${c || 'var(--chatbg)'}" data-act="setWp" data-arg="${i}">${n}</button>`).join('')}</div></div>` };
SCREENS.editProfile = { html: () => `<div class="bar">${ibtn('back', 'back')}<h2>الملف الشخصي</h2></div><div class="scroll"><div class="hero" data-act="pickMyPhoto">${av(meChat(), 130)}<small style="color:var(--g2)">تغيير الصورة</small></div><div class="srow" data-act="editField" data-arg="name"><div><div class="s2">الاسم</div><div class="s1">${esc(S.me.name)}</div></div></div><div class="srow" data-act="editField" data-arg="about"><div><div class="s2">النبذة</div><div class="s1">${esc(S.me.about)}</div></div></div><div class="srow"><div><div class="s2">الهاتف</div><div class="s1" style="direction:ltr;text-align:right">${esc(S.me.phone)}</div></div></div></div>` };
SCREENS.lock = {
  cls: 'lock', html: p => `<img src="icon.svg" style="width:80px"><h2>${p.set ? (p.step2 ? 'أكّد الرمز' : 'اختر رمز PIN') : 'أدخل رمز PIN'}</h2><div class="dots">${[0, 1, 2, 3].map(i => `<i class="${(p.v || '').length > i ? 'f' : ''}"></i>`).join('')}</div><div class="pad">${[1, 2, 3, 4, 5, 6, 7, 8, 9, '', 0, '⌫'].map(k => k === '' ? '<span></span>' : `<button data-act="pad" data-arg="${k}">${k}</button>`).join('')}</div>${p.set ? `<button style="margin-top:20px;color:var(--g2)" data-act="back">إلغاء</button>` : ''}`
};

/* ---------- الإجراءات ---------- */
const ACT = {
  closeov: closeOv, back,
  toPhone: () => nav('phone'),
  sendOtp: async () => {
    const ph = $('#ph').value.replace(/\D/g, ''); if (ph.length < 6) return toast('رقم الهاتف غير صحيح');
    const full = $('#cc').value + ' ' + ph; dialog('تأكيد الرقم', `هل الرقم <b dir="ltr">${full}</b> صحيح؟`, 'موافق', () => { otpPhone = full; otpCode = String(Math.floor(100000 + Math.random() * 900000)); nav('otp', { phone: full }); setTimeout(() => { toast('📩 رمز التحقق الخاص بك: ' + otpCode); }, 1200); });
  },
  resend: () => { otpCode = String(Math.floor(100000 + Math.random() * 900000)); toast('📩 رمز التحقق الجديد: ' + otpCode); },
  pickMyPhoto: () => pickImage(src => { window._pp = src; if (S.me) { S.me.photo = src; save(); } render(); }),
  finishProfile: () => { const n = $('#pname').value.trim(); if (!n) return toast('اكتب اسمك'); S.me = { name: n, phone: otpPhone, about: 'Hey there! I am using ' + APP + '.', photo: window._pp || '', color: '#00a884' }; save(); stack = []; nav('main'); setTimeout(askPerm, 600); },
  tab: a => { tab = +a; selList.clear(); render(); },
  filt: a => { filter = a; render(); },
  msearch: () => nav('search'), cam: () => ACT.newStatus(), archived: () => nav('archived'),
  mainMenu: () => menu(tab === 3 ? [['محاكاة مكالمة واردة', 'fakeCall'], ['مسح سجل المكالمات', 'clearCalls'], ['الإعدادات', 'settings']] : [['مجموعة جديدة', 'newGroup'], ['رسالة جديدة', 'newChat'], ['الرسائل المميزة', 'starredAll'], ['الأجهزة المرتبطة', 'devices'], ['وضع داكن / فاتح', 'darkTog'], ['الإعدادات', 'settings']]),
  settings: () => { closeOv(); nav('settings', {}); }, devices: () => { closeOv(); nav('settings', { page: 'devices' }); }, starredAll: () => { closeOv(); nav('starred', {}); },
  darkTog: () => { closeOv(); S.set.theme = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark'; save(); render(); },
  setPage: a => nav('settings', { page: a }), soon: () => toast('هذه الميزة غير متاحة في النسخة التجريبية'),
  rowTap: a => { if (selList.size) { selList.has(a) ? selList.delete(a) : selList.add(a); render(); } else openChat(a); },
  clearSel: () => { selList.clear(); selMsg.clear(); const t = stack[stack.length - 1]; if (t.name === 'chat') updChat(false); else render(); },
  selPin: () => { const cs = [...selList].map(chatOf); const v = !cs.every(c => c.pinned); cs.forEach(c => c.pinned = v); selList.clear(); save(); render(); },
  selMute: () => { const cs = [...selList].map(chatOf); const v = !cs.every(c => c.muted); cs.forEach(c => c.muted = v); selList.clear(); save(); render(); },
  selArch: () => { [...selList].forEach(i => chatOf(i).archived = !chatOf(i).archived); selList.clear(); save(); render(); toast('تمت الأرشفة'); },
  selDel: () => dialog('حذف المحادثات؟', 'سيتم حذف الرسائل من هذا الجهاز.', 'حذف', () => { [...selList].forEach(i => { const c = chatOf(i); c.msgs = []; c.unread = 0; }); selList.clear(); save(); render(); }),
  selMore: () => menu([['تحديد كمقروءة', 'selRead'], ['إضافة للمفضلة', 'selFav']]),
  selRead: () => { closeOv(); [...selList].forEach(i => chatOf(i).unread = 0); selList.clear(); save(); render(); },
  selFav: () => { closeOv(); [...selList].forEach(i => chatOf(i).fav = true); selList.clear(); save(); render(); },
  newChat: () => nav('newChat'), newComm: () => ACT.newGroup(), ncsearch: () => nav('search'),
  newContact: () => dialog('جهة اتصال جديدة', '', 'حفظ', v => { if (!v || !v.trim()) return; const id = 'n' + uid(); S.chats.push({ id, name: v.trim(), phone: '+966 5' + Math.floor(1e7 + Math.random() * 9e7), about: 'Hey there! I am using ' + APP + '.', color: COLORS[Math.floor(Math.random() * COLORS.length)], online: false, lastSeen: Date.now() - 8e5, msgs: [], unread: 0, draft: '' }); save(); openChat(id); }, { input: '', ph: 'الاسم' }),
  newGroup: () => { closeOv(); nav('newGroup', { sel: [] }); },
  gsel: a => { const t = stack[stack.length - 1]; const s = t.p.sel; s.includes(a) ? s.splice(s.indexOf(a), 1) : s.push(a); render(); },
  gnext: () => { const t = stack[stack.length - 1]; if (!t.p.sel.length) return toast('اختر عضواً واحداً على الأقل'); t.p = { ...t.p, step2: true }; render(); },
  mkGroup: () => { const t = stack[stack.length - 1], n = $('#gname').value.trim(); if (!n) return toast('اكتب اسم المجموعة'); const g = { id: 'g' + uid(), name: n, isGroup: true, members: t.p.sel, admins: ['me'], about: 'مجموعة جديدة', color: COLORS[Math.floor(Math.random() * COLORS.length)], phone: '', msgs: [{ id: uid(), from: 'me', type: 'text', text: 'أنشأت المجموعة "' + n + '"', t: Date.now(), st: 'read' }], unread: 0, draft: '', online: false, lastSeen: Date.now() }; S.chats.push(g); save(); stack = [stack[0]]; openChat(g.id); },
  openChat: a => { const [id, j] = String(a).split('|'); if (stack[stack.length - 1].name === 'info' || stack[stack.length - 1].name === 'newChat' || stack[stack.length - 1].name === 'search') { } openChat(id, j); },
  /* chat */
  info: () => nav('info', { id: openId }), encInfo: () => nav('enc', { id: openId }), encInfo2: () => nav('enc', { id: stack[stack.length - 1].p.id }),
  vcall: () => startCall(stack[stack.length - 1].p.id, true), acall: () => startCall(stack[stack.length - 1].p.id, false),
  startCall: a => { const [id, v] = a.split('|'); startCall(id, v === '1'); }, newCall: () => ACT.newChat(), callLink: () => { navigator.clipboard && navigator.clipboard.writeText('https://call.example/' + uid()); toast('تم نسخ رابط المكالمة'); },
  callInfoRow: a => { const k = S.calls.find(x => x.id === a); k.seen = true; startCall(k.cid, k.video); },
  clearCalls: () => { closeOv(); S.calls = []; save(); render(); },
  fakeCall: () => { closeOv(); const c = chatOf('c' + (1 + Math.floor(Math.random() * 7))); const v = Math.random() > .5; setTimeout(() => { nav('call', { id: c.id, video: v, incoming: true }); notify(c.name, 'مكالمة واردة…', c.id); }, 1200); toast('ستصلك مكالمة بعد لحظات'); },
  callAccept: () => { const t = stack[stack.length - 1]; t.p.incoming = false; t.p.t0 = null; render(); startCallFlow(t.p); if (t.p.video) camStart(); setTimeout(() => { t.p.t0 = Date.now(); t.p.incoming = true; }, 3500); t.p.accepted = true; },
  callEnd: () => { const t = stack[stack.length - 1]; if (t.p.accepted) t.p.incoming = true; endCall(); },
  cTog: (a, el) => el.classList.toggle('on'),
  chatMenu: () => { const c = chatOf(openId); menu([['عرض جهة الاتصال', 'info'], ['بحث', 'inSearch'], [c.muted ? 'إلغاء كتم الإشعارات' : 'كتم الإشعارات', 'muteTog2'], ['الرسائل المؤقتة', 'disap'], ['خلفية الدردشة', 'wpPick'], ['المزيد ▸', 'chatMore']]); },
  chatMore: () => menu([['مسح الدردشة', 'clearChat'], ['تصدير الدردشة', 'exportChat'], ['إضافة اختصار', 'soon']]),
  infoMenu: () => menu([['مشاركة', 'soon'], ['تعديل', 'soon'], ['حظر', 'blockC']]),
  inSearch: () => { closeOv(); const s = $('#sbar'); s.innerHTML = `<div class="bar" style="padding:2px 6px"><input id="csq" placeholder="بحث في المحادثة" style="flex:1;background:none;border:0">${ibtn('close', 'closeSearch')}</div>`; const i = $('#csq'); i.focus(); i.oninput = () => { SCREENS.chat.sq = i.value; updChat(false); const m = document.querySelector('#msgs mark'); if (m) m.scrollIntoView({ block: 'center' }); }; },
  closeSearch: () => { SCREENS.chat.sq = ''; $('#sbar').innerHTML = ''; updChat(false); },
  muteTog: () => { const c = chatOf(stack[stack.length - 1].p.id); c.muted = !c.muted; save(); render(); }, muteTog2: () => { closeOv(); const c = chatOf(openId); c.muted = !c.muted; save(); toast(c.muted ? 'تم كتم الإشعارات' : 'تم إلغاء الكتم'); },
  favTog: () => { const c = chatOf(stack[stack.length - 1].p.id); c.fav = !c.fav; save(); render(); },
  disap: () => { closeOv(); const t = stack[stack.length - 1]; const c = chatOf(t.name === 'chat' ? openId : t.p.id); menu([['٢٤ ساعة', 'setDis', '24 ساعة'], ['٧ أيام', 'setDis', '7 أيام'], ['٩٠ يوماً', 'setDis', '90 يوماً'], ['إيقاف', 'setDis', 'إيقاف']].map(x => x)); window._dc = c; },
  setDis: a => { closeOv(); window._dc.disappear = a; save(); toast('الرسائل المؤقتة: ' + a); const m = window._dc.msgs; if (a !== 'إيقاف') m.push({ id: uid(), t: Date.now(), from: 'me', type: 'text', text: '⏳ تم تفعيل الرسائل المؤقتة (' + a + ')', st: 'read' }); updChat(); },
  wpPick: () => { closeOv(); nav('wp'); }, setWp: a => { S.set.wp = +a; save(); render(); },
  clearChat: () => { closeOv(); dialog('مسح الدردشة؟', '', 'مسح', () => { chatOf(openId).msgs = []; save(); updChat(); }); },
  exportChat: () => { closeOv(); const c = chatOf(openId); const t = c.msgs.map(m => `[${new Date(m.t).toLocaleString('ar')}] ${m.from === 'me' ? S.me.name : chatOf(m.from)?.name}: ${preview(m)}`).join('\n'); dl('chat-' + c.name + '.txt', t); },
  blockC: () => dialog('حظر؟', 'لن تتلقى رسائل أو مكالمات من جهة الاتصال هذه.', 'حظر', () => toast('تم الحظر')),
  leaveGroup: () => dialog('مغادرة المجموعة؟', '', 'مغادرة', () => { const id = stack[stack.length - 1].p.id; S.chats = S.chats.filter(c => c.id !== id); save(); stack = [stack[0]]; render(); }),
  media: () => nav('media', { id: stack[stack.length - 1].p.id }), starred: a => nav('starred', { id: a }),
  emoji: () => { emojiOpen = !emojiOpen; $('#emo').innerHTML = emojiOpen ? `<div class="emo">${EMOJIS.map(e => `<span data-act="addEmoji" data-arg="${e}">${e}</span>`).join('')}</div>` : ''; },
  addEmoji: a => { const i = $('#inp'); i.value += a; i.dispatchEvent(new Event('input')); },
  send: sendText, cancelReply: () => { replyTo = null; renderReply(); },
  attach: () => ov(`<div class="scrim" data-act="closeov"></div><div class="sheet"><div class="attg">${[['doc', 'مستند', '#7e57c2', 'attDoc'], ['camera', 'الكاميرا', '#e53935', 'camPick'], ['image', 'المعرض', '#ab47bc', 'camPick'], ['mic', 'صوت', '#ef6c00', 'recStart'], ['loc', 'الموقع', '#43a047', 'attLoc'], ['person', 'جهة اتصال', '#1e88e5', 'attContact'], ['star', 'استطلاع', '#00acc1', 'attPoll']].map(([i, l, c, a]) => `<button data-act="${a}"><i style="background:${c}">${ic(i)}</i>${l}</button>`).join('')}</div></div>`),
  camPick: () => { closeOv(); pickImage(src => { const c = chatOf(openId); pushMsg(c, { type: 'image', src, text: '' }); }); },
  attDoc: () => { closeOv(); const f = $('#file'); f.accept = '*/*'; f.onchange = () => { const x = f.files[0]; if (x) pushMsg(chatOf(openId), { type: 'doc', name: x.name, size: (x.size / 1024).toFixed(1) + ' ك.ب' }); f.value = ''; }; f.click(); },
  attLoc: () => { closeOv(); const c = chatOf(openId); const done = t => pushMsg(c, { type: 'loc', text: t }); if (navigator.geolocation) navigator.geolocation.getCurrentPosition(p => done(p.coords.latitude.toFixed(5) + ', ' + p.coords.longitude.toFixed(5)), () => done('24.71355, 46.67530'), { timeout: 4000 }); else done('24.71355, 46.67530'); },
  attContact: () => ov(`<div class="scrim" data-act="closeov"></div><div class="sheet"><b>اختر جهة اتصال</b>${S.chats.filter(c => !c.isGroup).map(c => `<div class="row" data-act="sendContact" data-arg="${c.id}">${av(c, 40)}<div class="mid nm">${esc(c.name)}</div></div>`).join('')}</div>`),
  sendContact: a => { closeOv(); const x = chatOf(a); pushMsg(chatOf(openId), { type: 'contact', name: x.name, phone: x.phone }); },
  attPoll: () => { closeOv(); dialog('استطلاع جديد', '', 'إرسال', v => { if (!v || !v.trim()) return; pushMsg(chatOf(openId), { type: 'poll', q: v.trim(), opts: [{ t: 'نعم', v: [] }, { t: 'لا', v: [] }, { t: 'ربما', v: [] }] }); }, { input: '', ph: 'السؤال' }); },
  vote: a => { const [id, i] = a.split('|'); const m = chatOf(openId).msgs.find(x => x.id === id); m.opts.forEach(o => o.v = o.v.filter(x => x !== 'me')); m.opts[+i].v.push('me'); save(); updChat(false); },
  viewImg: a => { const m = chatOf(openId || stack[stack.length - 1].p.id).msgs.find(x => x.id === a); ov(`<div class="scrim" style="background:#000e" data-act="closeov"></div><img src="${m.src}" style="position:absolute;inset:0;margin:auto;max-width:100%;max-height:100%" data-act="closeov">`); },
  jump: (a, el, e) => { e.stopPropagation(); const t = $('#m-' + a); if (t) { t.scrollIntoView({ block: 'center', behavior: 'smooth' }); t.firstChild.style.outline = '2px solid var(--g2)'; setTimeout(() => t.firstChild.style.outline = '', 1500); } },
  msgTap: a => { if (selMsg.size) { selMsg.has(a) ? selMsg.delete(a) : selMsg.add(a); updChat(false); } },
  msgReply: () => { replyTo = [...selMsg][0]; selMsg.clear(); updChat(false); renderReply(); $('#inp') && $('#inp').focus(); },
  msgStar: () => { const c = chatOf(openId), ms = [...selMsg].map(i => c.msgs.find(m => m.id === i)); const v = !ms.every(m => m.star); ms.forEach(m => m.star = v); selMsg.clear(); save(); updChat(false); toast(v ? 'تمت إضافة نجمة' : 'أُزيلت النجمة'); },
  msgCopy: () => { const c = chatOf(openId), m = c.msgs.find(x => x.id === [...selMsg][0]); navigator.clipboard && navigator.clipboard.writeText(m.text || preview(m)); selMsg.clear(); updChat(false); toast('تم النسخ'); },
  msgFwd: () => ov(`<div class="scrim" data-act="closeov"></div><div class="sheet"><b>إعادة توجيه إلى…</b>${S.chats.map(c => `<div class="row" data-act="doFwd" data-arg="${c.id}">${av(c, 40)}<div class="mid nm">${esc(c.name)}</div></div>`).join('')}</div>`),
  doFwd: a => { closeOv(); const c = chatOf(openId), t = chatOf(a); [...selMsg].map(i => c.msgs.find(m => m.id === i)).sort((x, y) => x.t - y.t).forEach(m => { const n = { ...m, id: uid(), t: Date.now(), from: 'me', st: 'sent', fwd: true, star: false, react: '', reply: null }; t.msgs.push(n); }); selMsg.clear(); save(); updChat(false); toast('تمت إعادة التوجيه إلى ' + t.name); },
  msgDel: () => { const c = chatOf(openId), ms = [...selMsg].map(i => c.msgs.find(m => m.id === i)); const mine = ms.every(m => m.from === 'me'); ov(`<div class="scrim" data-act="closeov"></div><div class="dlg"><h3>حذف الرسالة؟</h3><div class="acts" style="flex-direction:column;align-items:flex-end">${mine ? `<button data-act="delAll">حذف للجميع</button>` : ''}<button data-act="delMe">حذف لدي</button><button data-act="closeov">إلغاء</button></div></div>`); },
  delAll: () => { const c = chatOf(openId); selMsg.forEach(i => { const m = c.msgs.find(x => x.id === i); m.deleted = true; m.text = ''; m.type = 'text'; m.src = ''; }); selMsg.clear(); closeOv(); save(); updChat(false); },
  delMe: () => { const c = chatOf(openId); c.msgs = c.msgs.filter(m => !selMsg.has(m.id)); selMsg.clear(); closeOv(); save(); updChat(false); },
  react: a => { const c = chatOf(openId), m = c.msgs.find(x => x.id === [...selMsg][0]); m.react = m.react === a ? '' : a; selMsg.clear(); closeOv(); save(); updChat(false); },
  playVoice: a => { const m = chatOf(openId).msgs.find(x => x.id === a); if (curAudio) { curAudio.pause(); curAudio = null; } const wv = $('#wv-' + a), pp = $('#pp-' + a); const bars = [...wv.children]; let i = 0; const tick = setInterval(() => { bars.forEach((b, k) => b.classList.toggle('p', k <= i)); i++; if (i > bars.length) { clearInterval(tick); pp.innerHTML = ic('play'); bars.forEach(b => b.classList.remove('p')); } }, ((m.dur || 5) * 1000) / bars.length); pp.innerHTML = ic('pause'); if (m.src) { curAudio = new Audio(m.src); curAudio.play().catch(() => { }); } },
  recStart: async () => { closeOv(); const c = chatOf(openId); recording = { t0: Date.now(), chunks: [] }; try { const s = await navigator.mediaDevices.getUserMedia({ audio: true }); recording.stream = s; recording.mr = new MediaRecorder(s); recording.mr.ondataavailable = e => recording.chunks.push(e.data); recording.mr.start(); } catch (e) { recording.fake = true; } $('#foot').innerHTML = footHTML(c); recording.iv = setInterval(() => { const e = $('#rt'); if (e) e.textContent = fdur((Date.now() - recording.t0) / 1000); }, 500); },
  recCancel: () => { stopRec(); $('#foot').innerHTML = footHTML(chatOf(openId)); bindInput(); },
  recSend: async () => { const r = recording, dur = Math.max(1, Math.round((Date.now() - r.t0) / 1000)); let src = ''; if (r.mr) { src = await new Promise(res => { r.mr.onstop = () => { const fr = new FileReader(); fr.onload = () => res(fr.result); fr.readAsDataURL(new Blob(r.chunks, { type: r.mr.mimeType })); }; r.mr.stop(); }); } stopRec(true); const c = chatOf(openId); $('#foot').innerHTML = footHTML(c); bindInput(); pushMsg(c, { type: 'voice', dur, src }); },
  /* حالة */
  viewStatus: a => { const items = a === 'me' ? S.myStatus : S.statuses.find(s => s.uid === a).items; nav('status', { uid: a, i: 0 }); }, stNext,
  newStatus: () => pickImage(src => { S.myStatus.push({ id: uid(), t: Date.now(), kind: 'img', src, views: 0 }); save(); toast('تم نشر الحالة'); tab = 1; if (stack[stack.length - 1].name !== 'main') back(); render(); }),
  newStatusText: () => nav('statusNew', { bg: COLORS[Math.floor(Math.random() * COLORS.length)] }),
  stBg: () => { const t = stack[stack.length - 1]; t.p.bg = COLORS[Math.floor(Math.random() * COLORS.length)]; $('#stb').style.background = t.p.bg; },
  postStatus: () => { const tx = $('#stt').innerText.trim(); if (!tx) return toast('اكتب شيئاً'); S.myStatus.push({ id: uid(), t: Date.now(), kind: 'text', text: tx, bg: stack[stack.length - 1].p.bg, views: 0 }); save(); tab = 1; back(); toast('تم نشر الحالة'); },
  delStatus: a => { S.myStatus = S.myStatus.filter(s => s.id !== a); save(); back(); },
  stReply: () => { const v = $('#sr').value.trim(); if (!v) return; const u = stack[stack.length - 1].p.uid, c = chatOf(u); c.msgs.push({ id: uid(), t: Date.now(), from: 'me', st: 'sent', type: 'text', text: '↩️ ردّ على الحالة: ' + v }); save(); toast('تم إرسال الرد'); back(); },
  toggleCh: a => { const h = S.channels.find(x => x.id === a); h.follow = !h.follow; save(); render(); }, exploreCh: () => toast('استكشاف القنوات غير متاح في النسخة التجريبية'),
  /* إعدادات */
  tog: a => { S.set[a] = !S.set[a]; save(); render(); },
  cyc: a => { const o = { theme: ['light', 'dark', 'auto'], font: ['s', 'm', 'l'], lastSeenP: ['الجميع', 'جهات اتصالي', 'لا أحد'], photoP: ['الجميع', 'جهات اتصالي', 'لا أحد'], aboutP: ['الجميع', 'جهات اتصالي', 'لا أحد'], disappear: ['إيقاف', '24 ساعة', '7 أيام', '90 يوماً'] }[a]; S.set[a] = o[(o.indexOf(S.set[a]) + 1) % o.length]; save(); render(); },
  editField: a => dialog(a === 'name' ? 'الاسم' : 'النبذة', '', 'حفظ', v => { if (v && v.trim()) { S.me[a] = v.trim(); save(); render(); } }, { input: S.me[a] }),
  askPerm, testNotif: () => { const c = S.chats[2]; notify(c.name, 'هذا إشعار تجريبي 🔔', c.id); },
  pinSet: () => { if (S.set.pin) { dialog('تعطيل قفل التطبيق؟', '', 'تعطيل', () => { S.set.pin = ''; save(); render(); }); } else nav('lock', { set: true, v: '' }); },
  pad: async a => { const t = stack[stack.length - 1], p = t.p; let v = p.v || ''; if (a === '⌫') v = v.slice(0, -1); else if (v.length < 4) v += a; p.v = v; if (v.length === 4) { if (p.set) { if (!p.step2) { t.p = { set: true, step2: true, first: v, v: '' }; return render(); } if (v === p.first) { S.set.pin = await sha('wa-pin:' + v); save(); toast('تم تفعيل قفل التطبيق'); return back(); } toast('الرمز غير متطابق'); t.p = { set: true, v: '' }; return render(); } if ((await sha('wa-pin:' + v)) === S.set.pin) { stack = []; nav('main'); return; } toast('الرمز غير صحيح'); p.v = ''; } render(); },
  logout: () => dialog('تسجيل الخروج؟', 'سيتم حذف كل بياناتك المشفّرة من هذا الجهاز.', 'خروج', async () => { await idbSet('state', null); location.reload(); }),
  delAcc: () => ACT.logout(),
  clearAll: () => dialog('مسح كل الدردشات؟', '', 'مسح', () => { S.chats.forEach(c => { c.msgs = []; c.unread = 0; }); save(); toast('تم المسح'); }),
  exportChats: async () => { dl('backup.enc.txt', await encObj(S)); }
};
function dl(name, text) { const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([text], { type: 'text/plain' })); a.download = name; a.click(); }
function stopRec(keep) { if (!recording) return; clearInterval(recording.iv); if (!keep && recording.mr && recording.mr.state !== 'inactive') recording.mr.stop(); if (recording.stream) recording.stream.getTracks().forEach(t => t.stop()); recording = null; }
function pickImage(cb) {
  const f = $('#file'); f.accept = 'image/*'; f.onchange = () => { const x = f.files[0]; f.value = ''; if (!x) return; const r = new FileReader(); r.onload = () => { const im = new Image(); im.onload = () => { const k = Math.min(1, 1024 / Math.max(im.width, im.height)), cv = document.createElement('canvas'); cv.width = im.width * k; cv.height = im.height * k; cv.getContext('2d').drawImage(im, 0, 0, cv.width, cv.height); cb(cv.toDataURL('image/jpeg', .82)); }; im.src = r.result; }; r.readAsDataURL(x); }; f.click();
}
async function askPerm() {
  if (!('Notification' in window)) return toast('المتصفح لا يدعم الإشعارات'); if (Notification.permission === 'granted') return toast('الإشعارات مفعّلة');
  if (Notification.permission === 'denied') return toast('الإشعارات محظورة من إعدادات المتصفح');
  try { const r = await Notification.requestPermission(); if (r === 'granted') toast('تم تفعيل الإشعارات'); if (stack[stack.length - 1].name === 'settings') render(); } catch (e) { }
}

/* ---------- أحداث ---------- */
let lpT = null, lpDone = false;
document.addEventListener('click', e => {
  if (lpDone) { lpDone = false; e.stopPropagation(); return; }
  const el = e.target.closest('[data-act]'); if (!el) return; const f = ACT[el.dataset.act]; if (!f) return;
  if (el.dataset.act !== 'jump' && e.target.closest('[data-act="jump"]') && el.dataset.act === 'msgTap') { }
  f(el.dataset.arg, el, e);
}, true);
function lpStart(e) { const el = e.target.closest('[data-lp]'); if (!el) return; lpT = setTimeout(() => { lpDone = true; lpT = null; const a = el.dataset.arg; if (el.dataset.lp === 'row') { selList.add(a); render(); } else { selMsg.add(a); updChat(false); if (selMsg.size === 1) { ov(`<div class="reactbar">${['👍', '❤️', '😂', '😮', '😢', '🙏'].map(r => `<span data-act="react" data-arg="${r}">${r}</span>`).join('')}</div>`); $('#overlay').style.pointerEvents = 'none'; } } navigator.vibrate && navigator.vibrate(15); setTimeout(() => lpDone = false, 400); }, 450); }
function lpEnd() { clearTimeout(lpT); }
document.addEventListener('pointerdown', lpStart); document.addEventListener('pointerup', lpEnd); document.addEventListener('pointermove', lpEnd); document.addEventListener('pointercancel', lpEnd);
document.addEventListener('contextmenu', e => { if (e.target.closest('[data-lp]')) e.preventDefault(); });
window.addEventListener('popstate', () => { if (stack.length > 1) { history.pushState(null, ''); back(); } });
document.addEventListener('visibilitychange', () => { if (!document.hidden && openId) { const c = chatOf(openId); if (c) { c.unread = 0; updTitle(); } } });
document.addEventListener('keydown', e => { if (e.key === 'Escape') { closeOv(); } });

/* ---------- بدء التشغيل ---------- */
(async function boot() {
  await initKey();
  try { S = await decObj(await idbGet('state')); } catch (e) { console.warn('decrypt', e); S = null; }
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => { });
  history.pushState(null, '');
  if (S && S.me) { SCREENS.chat.sq = ''; if (S.set.pin) nav('lock', { v: '' }); else nav('main'); }
  else { S = seed(); nav('welcome'); }
  // رسائل واردة عشوائية لإظهار الإشعارات
  setInterval(() => { if (!S.me || S.set.pin && stack[stack.length - 1].name === 'lock') return; if (Math.random() < .12) { const cs = S.chats.filter(c => !c.isGroup && !c.muted && c.id !== openId); const c = cs[Math.floor(Math.random() * cs.length)]; if (c) incoming(c, { from: c.id, type: 'text', text: REPLIES[Math.floor(Math.random() * REPLIES.length)] }); } }, 45000);
})();
