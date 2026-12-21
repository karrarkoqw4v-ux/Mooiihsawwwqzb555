"use strict";
/* ===== الأنظمة: صوت، واجهة، محلات، مهام، أحداث، محررات، حفظ ===== */
const $id = id => document.getElementById(id);
const fmt = n => "$" + Math.round(n).toLocaleString("en");

/* ---------- الصوت ---------- */
const AU = { ctx: null };
function audioInit() {
  if (AU.ctx) return;
  try {
    const c = AU.ctx = new (window.AudioContext || window.webkitAudioContext)();
    AU.master = c.createGain(); AU.master.gain.value = 0.5; AU.master.connect(c.destination);
    AU.eg = c.createGain(); AU.eg.gain.value = 0; AU.eg.connect(AU.master);
    AU.lp = c.createBiquadFilter(); AU.lp.type = "lowpass"; AU.lp.frequency.value = 500; AU.lp.connect(AU.eg);
    AU.o1 = c.createOscillator(); AU.o1.type = "sawtooth"; AU.o1.frequency.value = 40; AU.o1.connect(AU.lp); AU.o1.start();
    AU.o2 = c.createOscillator(); AU.o2.type = "square"; AU.o2.frequency.value = 20; const g2 = c.createGain(); g2.gain.value = 0.5; AU.o2.connect(g2); g2.connect(AU.lp); AU.o2.start();
    const nb = c.createBuffer(1, c.sampleRate * 2, c.sampleRate), d = nb.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    AU.noise = nb;
    const rn = c.createBufferSource(); rn.buffer = nb; rn.loop = true; const rf = c.createBiquadFilter(); rf.type = "highpass"; rf.frequency.value = 1500;
    AU.rg = c.createGain(); AU.rg.gain.value = 0; rn.connect(rf); rf.connect(AU.rg); AU.rg.connect(AU.master); rn.start();
    const wn = c.createBufferSource(); wn.buffer = nb; wn.loop = true; const wf = c.createBiquadFilter(); wf.type = "lowpass"; wf.frequency.value = 400;
    AU.wg = c.createGain(); AU.wg.gain.value = 0.02; wn.connect(wf); wf.connect(AU.wg); AU.wg.connect(AU.master); wn.start();
  } catch (e) { AU.ctx = null; }
}
function burst(freq, dur, vol, type) {
  if (!AU.ctx) return; const c = AU.ctx, s = c.createBufferSource(); s.buffer = AU.noise;
  const f = c.createBiquadFilter(); f.type = type || "lowpass"; f.frequency.value = freq; const g = c.createGain(); g.gain.value = vol; g.gain.exponentialRampToValueAtTime(0.001, c.currentTime + dur);
  s.connect(f); f.connect(g); g.connect(AU.master); s.start(); s.stop(c.currentTime + dur);
}
function sndCrash(imp) { burst(900, 0.35, Math.min(1, imp / 14), "lowpass"); }
function sndThunder() { burst(220, 2.6, 0.9, "lowpass"); }
function sndBlip(f = 880) { if (!AU.ctx) return; const o = AU.ctx.createOscillator(), g = AU.ctx.createGain(); o.frequency.value = f; o.type = "sine"; g.gain.value = 0.12; g.gain.exponentialRampToValueAtTime(0.001, AU.ctx.currentTime + 0.18); o.connect(g); g.connect(AU.master); o.start(); o.stop(AU.ctx.currentTime + 0.2); }
function audioUpdate(dt) {
  if (!AU.ctx) return;
  const t = AU.ctx.currentTime, v = G.driving;
  if (v) { const r = clamp(Math.abs(v.sp) / CAR_TYPES[v.type].max, 0, 1); AU.o1.frequency.setTargetAtTime(38 + r * 150 + (G.inp.throttle > 0 ? 18 : 0), t, 0.08); AU.o2.frequency.setTargetAtTime(19 + r * 75, t, 0.08); AU.lp.frequency.setTargetAtTime(300 + r * 900, t, 0.1); AU.eg.gain.setTargetAtTime(0.12 + r * 0.1, t, 0.1); }
  else AU.eg.gain.setTargetAtTime(0, t, 0.2);
  AU.rg.gain.setTargetAtTime(G.inside ? 0.02 : G.wc.rain * 0.18, t, 0.5);
  AU.wg.gain.setTargetAtTime(G.weather === "storm" ? 0.1 : 0.025, t, 1);
}

/* ---------- واجهة ---------- */
function toast(msg, ms = 3200) {
  const box = $id("toasts"); if (!box) return; const e = document.createElement("div"); e.className = "t glass"; e.textContent = msg; box.appendChild(e);
  while (box.children.length > 4) box.removeChild(box.firstChild);
  setTimeout(() => { e.style.opacity = 0; setTimeout(() => e.remove(), 500); }, ms);
}
function setPrompt(html) { const p = $id("prompt"); if (!html) { p.style.display = "none"; return; } p.innerHTML = html; p.style.display = "block"; }
const hhmm = t => { const h = Math.floor(t), m = Math.floor((t - h) * 60); return String(h).padStart(2, "0") + ":" + String(m).padStart(2, "0"); };
let hudAcc = 0, mmAcc = 0;
function updateHUD(dt) {
  hudAcc += dt; mmAcc += dt;
  if (hudAcc > 0.15) {
    hudAcc = 0;
    $id("money").textContent = fmt(G.money);
    $id("hp").firstChild.style.width = clamp(G.player.health, 0, 100) + "%";
    $id("fd").firstChild.style.width = clamp(G.player.food, 0, 100) + "%";
    $id("time").textContent = hhmm(G.time); $id("wx").textContent = W_AR[G.weather]; $id("dayn").textContent = "اليوم " + G.day + " · " + ["ربيع", "صيف", "خريف", "شتاء"][G.season];
    const sp = $id("speedo"); sp.style.display = G.driving ? "block" : "none"; if (G.driving) $id("spd").textContent = Math.round(Math.abs(G.driving.sp) * 3.6);
    const o = $id("objective");
    if (G.mission) { o.style.display = "block"; o.innerHTML = "🎯 " + G.mission.text() + (G.mission.limit ? ` · ⏱ ${Math.max(0, Math.ceil(G.mission.limit))}ث` : ""); } else o.style.display = "none";
  }
  if (mmAcc > 0.07) { mmAcc = 0; drawMinimap(); }
}
function drawMinimap() {
  const cv = $id("mm"), c = cv.getContext("2d"), S = 196, sc = 0.5, px = G.focus.x, pz = G.focus.z, Y = G.camYaw || 0;
  c.save(); c.fillStyle = "#1a2030"; c.fillRect(0, 0, S, S);
  c.translate(S / 2, S / 2); c.rotate(-Y);
  const X = x => (x - px) * sc, Z = z => -(z - pz) * sc;
  c.fillStyle = "#2c5a34";
  for (let i = 0; i < G.N; i++) for (let j = 0; j < G.N; j++) { const b = G.blocks[i][j]; if (b.t === "park") c.fillRect(X(G.bc(i) - 34), Z(G.bc(j) + 34), 68 * sc, 68 * sc); else if (b.t !== "empty") { c.fillStyle = "#2a3042"; c.fillRect(X(G.bc(i) - 34), Z(G.bc(j) + 34), 68 * sc, 68 * sc); c.fillStyle = "#2c5a34"; } }
  c.strokeStyle = "#8b93a5"; c.lineWidth = G.W * sc * 0.75;
  const e = G.half + 8;
  for (let i = 0; i <= G.N; i++) { c.beginPath(); c.moveTo(X(G.xs(i)), Z(-e)); c.lineTo(X(G.xs(i)), Z(e)); c.stroke(); c.beginPath(); c.moveTo(X(-e), Z(G.xs(i))); c.lineTo(X(e), Z(G.xs(i))); c.stroke(); }
  if (G.entrances) for (const en of G.entrances) { c.fillStyle = { food: "#ff6b5e", clothes: "#c08cff", market: "#5bd68a", garage: "#ffb340" }[en.type]; c.beginPath(); c.arc(X(en.x), Z(en.z), 3.2, 0, 7); c.fill(); }
  for (const m of G.markers || []) { c.fillStyle = m.color || "#ffd84a"; c.beginPath(); c.arc(X(m.x), Z(m.z), 4.5, 0, 7); c.fill(); c.strokeStyle = "#000"; c.lineWidth = 1; c.stroke(); }
  for (const v of G.vehicles) if (v.owner) { c.fillStyle = "#4ac8ff"; c.fillRect(X(v.x) - 3, Z(v.z) - 3, 6, 6); }
  c.restore();
  c.save(); c.translate(S / 2, S / 2); c.rotate((G.player.yaw || 0) - Y); c.fillStyle = "#fff"; c.strokeStyle = "#000"; c.beginPath(); c.moveTo(0, -8); c.lineTo(6, 7); c.lineTo(0, 3); c.lineTo(-6, 7); c.closePath(); c.fill(); c.stroke(); c.restore();
}

/* ---------- الداخليات والمحلات ---------- */
const ROOM_KEYS = ["food", "clothes", "market", "garage"];
G.rooms = {}; G.intColliders = [];
function box(w, h, d, x, y, z, color, room, cast = true, o = {}) {
  const m = B.MeshBuilder.CreateBox("ib", { width: w, height: h, depth: d }, G.scene); m.position.set(room.cx + x, room.cy + y, room.cz + z); m.material = mat(color, o);
  m.isPickable = false; m.receiveShadows = true; if (cast) G.sg.addShadowCaster(m); room.meshes.push(m); return m;
}
function buildInteriors() {
  ROOM_KEYS.forEach((k, idx) => {
    const room = G.rooms[k] = { cx: idx * 40, cy: -500, cz: 0, meshes: [], cols: [], k };
    const col = (x, z, w, d) => room.cols.push({ minx: room.cx + x - w / 2, maxx: room.cx + x + w / 2, minz: room.cz + z - d / 2, maxz: room.cz + z + d / 2, h: 3 });
    const floorC = { food: "#a8977c", clothes: "#c9b8d6", market: "#d8d8d0", garage: "#6b6e73" }[k];
    box(20, 0.2, 16, 0, -0.1, 0, floorC, room, false, { spec: 0.3 });
    box(20, 0.2, 16, 0, 4.1, 0, "#e6e2da", room, true);
    const wallC = { food: "#d9b28b", clothes: "#e8d6ef", market: "#cfe0d0", garage: "#b8b8b8" }[k];
    box(20, 4, 0.4, 0, 2, 8, wallC, room); box(20, 4, 0.4, 0, 2, -8, wallC, room); box(0.4, 4, 16, -10, 2, 0, wallC, room); box(0.4, 4, 16, 10, 2, 0, wallC, room);
    col(0, 8.2, 20, 0.6); col(0, -8.2, 20, 0.6); col(-10.2, 0, 0.6, 16); col(10.2, 0, 0.6, 16);
    const door = box(2.2, 3.2, 0.2, 0, 1.6, -7.8, "#3b2a1a", room, false, { emi: "#241a10" });
    const lt = new B.PointLight("il" + k, new V3(room.cx, room.cy + 3.3, room.cz), G.scene); lt.intensity = 0.9; lt.range = 30; lt.diffuse = new C3(1, 0.93, 0.8); lt.setEnabled(false); room.light = lt;
    // الكاونتر
    box(7, 1.1, 1.2, 0, 0.55, 3.2, "#4b3a2a", room); col(0, 3.2, 7, 1.4);
    const keeper = buildHuman(Object.assign(randomChar(0.5), { shirt: { food: "#b3261e", clothes: "#7b3fa0", market: "#1f7a3d", garage: "#c77d0a" }[k], shirtType: "tee", face: "smile" }), 1);
    keeper.root.position.set(room.cx, room.cy, room.cz + 4.6); keeper.root.rotation.y = Math.PI; room.keeper = keeper; room.meshes.push(...keeper.root.getChildMeshes());
    if (k === "food") for (const [x, z] of [[-6, -2], [-6, 2], [6, -2], [6, 2]]) { box(1.6, 0.1, 1.6, x, 0.75, z, "#7a5a3a", room); box(0.15, 0.75, 0.15, x, 0.37, z, "#333", room); col(x, z, 1.6, 1.6); for (const sx of [-1.2, 1.2]) box(0.6, 0.5, 0.6, x + sx, 0.25, z, "#b3261e", room, false); }
    if (k === "clothes") for (let r = 0; r < 3; r++) for (let q = 0; q < 4; q++) { box(0.1, 1.6, 0.1, -8 + q * 1.7 + r * 0, 0.8, -4 + r * 2.6, "#444", room, false); box(1.4, 0.08, 0.1, -8 + q * 1.7, 1.55, -4 + r * 2.6, "#bbb", room, false); for (let c = 0; c < 4; c++) box(0.08, 0.8, 0.35, -8.6 + q * 1.7 + c * 0.35, 1.1, -4 + r * 2.6, ["#d94f4f", "#3b82c4", "#e0b43c", "#3aa66a", "#8a58b5"][(q + c + r) % 5], room, false); col(-7.2 + q * 1.7, -4 + r * 2.6, 1.6, 0.8); }
    if (k === "market") for (let r = 0; r < 3; r++) { box(8, 2, 0.8, -5, 1, -4 + r * 2.6, "#8d8f92", room); col(-5, -4 + r * 2.6, 8, 0.9); for (let c = 0; c < 8; c++) for (let l = 0; l < 3; l++) box(0.7, 0.4, 0.5, -8.4 + c, 0.45 + l * 0.6, -4 + r * 2.6, ["#d94f4f", "#e0b43c", "#3aa66a", "#3b82c4"][(c + l + r) % 4], room, false); }
    if (k === "garage") { const cv = buildCar("sedan", G.carColor); cv.root.position.set(room.cx - 4, room.cy + 0.5, room.cz - 2); cv.root.rotation.y = 0.5; room.car = cv; room.meshes.push(...cv.parts); box(2.5, 0.5, 5, -4, 0.25, -2, "#444", room, false); for (let i = 0; i < 3; i++) box(1.2, 1.2, 0.8, 6, 0.6, -5 + i * 1.5, ["#c0392b", "#f39c12", "#2980b9"][i], room); col(-4, -2, 3, 5.5); col(6, -3.5, 1.4, 4.5); }
    room.meshes.forEach(m => m.setEnabled(false)); keeper.root.setEnabled(false);
  });
}
function setRoomVisible(room, on) { room.meshes.forEach(m => m.setEnabled(on)); room.keeper.root.setEnabled(on); room.light.setEnabled(on); if (room.car) room.car.root.setEnabled(on); }
function enterShop(en) {
  const room = G.rooms[en.type]; G.inside = en.type; G.returnPos = { x: G.player.x, z: G.player.z }; G.shopName = en.name;
  setRoomVisible(room, true); G.intColliders = room.cols;
  G.player.x = room.cx; G.player.z = room.cz - 5.2; G.player.y = room.cy; G.player.yaw = 0; G.camYaw = 0; G.camPitch = 0.25;
  if (room.car) { paintCarPreview(room); }
  toast("مرحباً في " + en.name);
}
function exitShop() {
  const room = G.rooms[G.inside]; setRoomVisible(room, false); closePanels();
  G.inside = null; G.intColliders = []; G.player.x = G.returnPos.x; G.player.z = G.returnPos.z; G.player.y = 0;
}
function paintCarPreview(room) { room.car.paint.diffuseColor = hex(G.carColor); }

const SHOP_ITEMS = {
  food: [["برغر لحم", 12, p => feed(35)], ["شاورما", 9, p => feed(28)], ["كباب مشوي", 18, p => feed(55)], ["عصير طازج", 4, p => feed(10)]],
  market: [["ماء", 2, p => feed(5)], ["خبز طازج", 3, p => feed(12)], ["سناك", 5, p => feed(15)], ["حقيبة إسعاف", 25, p => { G.player.health = Math.min(100, G.player.health + 60); toast("تم علاجك"); }]],
};
function feed(n) { G.player.food = Math.min(100, G.player.food + n); toast("شبعت قليلاً 😋"); }
function closePanels() { for (const id of ["creator", "shop", "editor"]) $id(id).classList.remove("on"); G.ui = null; if (G.editing) exitEditor(true); }
function pay(n) { if (G.money < n) { toast("ما عندك فلوس كافية"); sndBlip(220); return false; } G.money -= n; sndBlip(660); return true; }
function swatches(list, cur, cb) { return `<div class="chips">${list.map(c => `<i data-c="${c}" style="background:${c};${cur === c ? "border-color:#fff;border-width:3px" : ""}"></i>`).join("")}</div>`; }

function openShop() {
  const t = G.inside, box = $id("shop"); G.ui = "shop";
  let h = `<h3>${G.shopName}</h3><div style="opacity:.8;margin-bottom:8px">رصيدك: <b>${fmt(G.money)}</b></div>`;
  if (SHOP_ITEMS[t]) h += SHOP_ITEMS[t].map((it, i) => `<div class="item"><span>${it[0]}</span><span>${fmt(it[1])} <button class="btn" data-buy="${i}">شراء</button></span></div>`).join("");
  if (t === "market") h += `<div class="item"><span>بيع الأوراق المجموعة (${G.docs || 0}×$25)</span><button class="btn alt" data-sell>بيع</button></div>`;
  if (t === "clothes") {
    const cols = ["#d94f4f", "#3b82c4", "#e0b43c", "#3aa66a", "#8a58b5", "#e8e8e8", "#2b2b2b", "#e07a2f"];
    h += `<div class="item"><span>قميص جديد ($40)</span>${swatches(cols, G.char.shirt)}</div><div class="item"><span>بنطال جديد ($35)</span>${swatches(["#2b2f3a", "#1f2a44", "#4a3b2b", "#5a5a5a", "#6e8b5b", "#c9c1b0"], G.char.pants)}</div>`;
    h += `<div class="item"><span>جاكيت ($80)</span><button class="btn" data-jacket>اشترِ</button></div>`;
    h += `<div class="item"><span>قصّة شعر ($20)</span><select id="hairsel" style="background:#232838;color:#fff;border-radius:8px;padding:6px">${Object.entries(HAIR_STYLES).map(([k, v]) => `<option value="${k}" ${G.char.hair === k ? "selected" : ""}>${v}</option>`).join("")}</select><button class="btn" data-hair>تغيير</button></div>`;
  }
  if (t === "garage") {
    h += `<div class="item"><span>صبغ السيارة ($150)</span>${swatches(CAR_COLORS, G.carColor)}</div>`;
    for (const k of ["suv", "sports"]) { const own = G.owned.includes(k); h += `<div class="item"><span>${CAR_TYPES[k].name} ${own ? "(تملكها)" : ""}</span>${own ? `<button class="btn alt" data-use="${k}">استخدام</button>` : `<span>${fmt(CAR_TYPES[k].price)} <button class="btn" data-car="${k}">شراء</button></span>`}</div>`; }
    h += `<div class="item"><span>إصلاح السيارة ($60)</span><button class="btn" data-fix>إصلاح</button></div>`;
  }
  h += `<div style="margin-top:12px;text-align:left"><button class="btn alt" data-close>إغلاق</button></div>`;
  box.innerHTML = h; box.classList.add("on");
  document.exitPointerLock && document.exitPointerLock();
  box.querySelectorAll("[data-buy]").forEach(b => b.onclick = () => { const it = SHOP_ITEMS[t][+b.dataset.buy]; if (pay(it[1])) { it[2](); openShop(); } });
  const sell = box.querySelector("[data-sell]"); if (sell) sell.onclick = () => { const n = G.docs || 0; if (!n) return toast("ما عندك أوراق"); G.money += n * 25; G.docs = 0; toast("بعت " + n + " أوراق"); sndBlip(900); openShop(); };
  box.querySelectorAll(".chips").forEach((ch, ci) => ch.querySelectorAll("i").forEach(i => i.onclick = () => {
    const c = i.dataset.c;
    if (t === "clothes") { const isShirt = ci === 0; if (pay(isShirt ? 40 : 35)) { G.char[isShirt ? "shirt" : "pants"] = c; rebuildPlayer(); openShop(); } }
    if (t === "garage") { if (pay(150)) { G.carColor = c; const oc = G.vehicles.find(v => v.owner); if (oc) paintVehicle(oc, c); paintCarPreview(G.rooms.garage); openShop(); } }
  }));
  const jk = box.querySelector("[data-jacket]"); if (jk) jk.onclick = () => { if (pay(80)) { G.char.shirtType = "jacket"; rebuildPlayer(); toast("جاكيت جديد!"); } };
  const hb = box.querySelector("[data-hair]"); if (hb) hb.onclick = () => { if (pay(20)) { G.char.hair = $id("hairsel").value; rebuildPlayer(); } };
  box.querySelectorAll("[data-car]").forEach(b => b.onclick = () => { const k = b.dataset.car; if (pay(CAR_TYPES[k].price)) { G.owned.push(k); toast("اشتريت " + CAR_TYPES[k].name); openShop(); } });
  box.querySelectorAll("[data-use]").forEach(b => b.onclick = () => { G.ownedType = b.dataset.use; callCar(true); toast("غيّرت السيارة"); });
  const fx = box.querySelector("[data-fix]"); if (fx) fx.onclick = () => { const oc = G.vehicles.find(v => v.owner); if (oc && pay(60)) { oc.health = 100; toast("تم الإصلاح"); } };
  box.querySelector("[data-close]").onclick = closePanels;
}
function rebuildPlayer() { G.player.h = applyChar(G.player.h, G.char); G.player.h.root.setEnabled(!G.driving); saveGame(); }

/* ---------- المهام والأحداث ---------- */
G.markers = []; G.givers = []; G.items = [];
function beacon(x, z, color) {
  const m = B.MeshBuilder.CreateCylinder("bc", { height: 40, diameter: 2.4, tessellation: 20 }, G.scene);
  m.position.set(x, 20, z); const mm = new B.StandardMaterial("bcm", G.scene); mm.emissiveColor = hex(color); mm.diffuseColor = C3.Black(); mm.alpha = 0.35; mm.disableLighting = true; m.material = mm; m.isPickable = false; m.fogEnabled = false;
  return m;
}
function addMarker(x, z, color) { const mk = { x, z, color, mesh: beacon(x, z, color) }; G.markers.push(mk); return mk; }
function clearMarkers() { G.markers.forEach(m => m.mesh.dispose()); G.markers = []; G.items.forEach(i => i.dispose()); G.items = []; }
function streetPoint(near, minD, maxD) {
  for (let t = 0; t < 40; t++) {
    const i = Math.floor(Math.random() * (G.N + 1)), j = Math.floor(Math.random() * (G.N + 1));
    const x = G.xs(i) + (Math.random() < 0.5 ? 1 : -1) * (G.W / 2 + 2), z = G.xs(j) + (Math.random() < 0.5 ? 1 : -1) * (G.W / 2 + 2);
    const d = Math.hypot(x - near.x, z - near.z);
    if (d >= minD && d <= maxD) return { x, z };
  }
  return { x: G.xs(5) + 10, z: G.xs(5) + 10 };
}
const dist2 = (a, b) => Math.hypot(a.x - b.x, a.z - b.z);
function newMission() {
  const p = { x: G.player.x, z: G.player.z }, r = Math.random();
  clearMarkers();
  if (r < 0.4) {                                      // توصيل طرد
    const a = streetPoint(p, 60, 220), b = streetPoint(a, 180, 420), mk = addMarker(a.x, a.z, "#ffd84a");
    const m = G.mission = { kind: "delivery", stage: 0, reward: Math.round(60 + dist2(a, b) / 3), limit: dist2(a, b) / 4.2 + dist2(p, a) / 3 + 45, a, b, mk };
    m.text = () => m.stage === 0 ? `اذهب لاستلام الطرد (${Math.round(dist2(G.player.pos(), a))}م)` : `أوصل الطرد (${Math.round(dist2(G.player.pos(), b))}م) · ${fmt(m.reward)}`;
    toast("مهمة: توصيل طرد 📦");
  } else if (r < 0.72) {                              // جمع أوراق
    const pts = []; for (let k = 0; k < 5; k++) pts.push(streetPoint(p, 30, 170));
    pts.forEach(q => { addMarker(q.x, q.z, "#4ac8ff"); }); const m = G.mission = { kind: "collect", left: 5, reward: 100, limit: 240, pts };
    m.text = () => `اجمع الأوراق المبعثرة (${m.left} متبقية)`; toast("مهمة: اجمع 5 أوراق مهمة 📄");
  } else {                                            // سباق نقاط تفتيش
    const pts = []; let last = p; for (let k = 0; k < 6; k++) { const q = streetPoint(last, 120, 260); pts.push(q); last = q; }
    const m = G.mission = { kind: "race", idx: 0, reward: 220, limit: 150 + pts.length * 8, pts }; m.mk = addMarker(pts[0].x, pts[0].z, "#ff5ec4");
    m.text = () => `سباق: نقطة ${m.idx + 1}/${pts.length} (بسيارة!)`; toast("مهمة: سباق بالسيارة 🏁");
  }
  sndBlip(1000);
}
function failMission(msg) { toast(msg || "فشلت المهمة"); G.mission = null; clearMarkers(); sndBlip(200); }
function winMission() { const m = G.mission; G.money += m.reward; toast("نجحت المهمة! +" + fmt(m.reward) + " 🎉"); G.mission = null; clearMarkers(); sndBlip(1200); saveGame(); }
function updateMission(dt) {
  const m = G.mission; if (!m) return; const pp = G.driving ? { x: G.driving.x, z: G.driving.z } : { x: G.player.x, z: G.player.z };
  m.limit -= dt; if (m.limit <= 0) return failMission("انتهى الوقت!");
  if (m.kind === "delivery") {
    if (m.stage === 0 && dist2(pp, m.a) < 4) { m.stage = 1; m.mk.mesh.dispose(); G.markers = []; m.mk = addMarker(m.b.x, m.b.z, "#3ddc84"); toast("استلمت الطرد 📦"); sndBlip(900); }
    else if (m.stage === 1 && dist2(pp, m.b) < 4.5) winMission();
  } else if (m.kind === "collect") {
    for (let k = G.markers.length - 1; k >= 0; k--) if (dist2(pp, G.markers[k]) < 3.5) { G.markers[k].mesh.dispose(); G.markers.splice(k, 1); m.left--; G.docs = (G.docs || 0) + 1; sndBlip(1100); toast("وجدت ورقة 📄"); }
    if (m.left <= 0) winMission();
  } else if (m.kind === "race") {
    if (dist2(pp, m.pts[m.idx]) < 10) { m.idx++; sndBlip(1000); m.mk.mesh.dispose(); G.markers = []; if (m.idx >= m.pts.length) winMission(); else m.mk = addMarker(m.pts[m.idx].x, m.pts[m.idx].z, "#ff5ec4"); }
  }
}
// معطي المهام
function spawnGivers() {
  const spots = [[10, 22], [-10, -22], [G.xs(3) + 10, G.xs(6) - 10], [G.xs(7) - 10, G.xs(4) + 10]];
  spots.forEach(([x, z]) => {
    const o = randomChar(0.5); o.shirt = "#d4a017"; const h = buildHuman(o, 1); h.root.position.set(x, 0, z);
    const tx = new B.DynamicTexture("ex", { width: 128, height: 128 }, G.scene, true); const c = tx.getContext(); c.fillStyle = "#ffd84a"; c.font = "bold 110px Arial"; c.textAlign = "center"; c.fillText("!", 64, 105); tx.update(); tx.hasAlpha = true;
    const pl = B.MeshBuilder.CreatePlane("ex", { size: 0.6 }, G.scene); pl.billboardMode = 7; pl.position.set(x, 2.35, z); const pm = new B.StandardMaterial("exm", G.scene); pm.diffuseTexture = tx; pm.emissiveTexture = tx; pm.useAlphaFromDiffuseTexture = true; pm.disableLighting = true; pl.material = pm; pl.isPickable = false;
    G.givers.push({ h, x, z });
  });
}
// أحداث ديناميكية
G.events = []; let evT = 40;
function spawnEvent() {
  const p = streetPoint({ x: G.player.x, z: G.player.z }, 80, 300);
  if (Math.random() < 0.5) {   // سيارة معطلة
    const v = makeVehicle("sedan", CAR_COLORS[Math.floor(Math.random() * 8)], p.x + 1, p.z, Math.random() * 3, "parked"); v.hazard = true; v.lightsOn = false;
    const o = randomChar(0.5), h = buildHuman(o, 0); h.root.position.set(p.x + 3.2, 0, p.z); h.root.rotation.y = 1.5;
    G.events.push({ kind: "breakdown", x: p.x, z: p.z, v, h, t: 260, done: false });
    toast("سيارة معطلة تحتاج مساعدة قرب موقعك 🚗");
  } else {                     // عرض شارع
    const hs = []; for (let k = 0; k < 6; k++) { const a = k / 6 * 6.28; const h = buildHuman(randomChar(0.5), 0); h.root.position.set(p.x + Math.cos(a) * 3.6, 0, p.z + Math.sin(a) * 3.6); h.root.rotation.y = -a - 1.57; hs.push(h); }
    const perf = buildHuman(Object.assign(randomChar(0.5), { shirt: "#c0392b", face: "smile" }), 0); perf.root.position.set(p.x, 0, p.z); hs.push(perf);
    G.events.push({ kind: "crowd", x: p.x, z: p.z, hs, perf, t: 200, done: false });
    toast("عرض شارع بالقرب منك 🎭");
  }
}
function updateEvents(dt) {
  evT -= dt; if (evT <= 0 && G.events.length < 2 && !G.inside) { spawnEvent(); evT = 70 + Math.random() * 40; }
  for (let k = G.events.length - 1; k >= 0; k--) {
    const e = G.events[k]; e.t -= dt;
    if (e.kind === "crowd") { animateHuman(e.perf, dt, 0); e.perf.armL.pivot.rotation.x = Math.sin(G.clock * 6) * 1.2; e.perf.armR.pivot.rotation.x = -Math.sin(G.clock * 6) * 1.2; if (!e.done && dist2({ x: G.player.x, z: G.player.z }, e) < 8) { e.done = true; G.money += 15; toast("استمتعت بالعرض +$15 🎭"); sndBlip(800); } }
    if (e.t <= 0) { removeEvent(e); G.events.splice(k, 1); }
  }
}
function removeEvent(e) { if (e.v) removeVehicle(e.v); if (e.h) disposeHuman(e.h); if (e.hs) e.hs.forEach(disposeHuman); }

/* ---------- التفاعل ---------- */
function nearestNPC(r) { let best = null, bd = r; for (const n of G.npcs) { if (!n.active) continue; const d = Math.hypot(n.h.root.position.x - G.player.x, n.h.root.position.z - G.player.z); if (d < bd) { bd = d; best = n; } } return best; }
function computeInteraction() {
  const p = G.player; G.act = null;
  if (G.ui || G.editing) return;
  if (G.driving) { setPrompt(`<kbd>F</kbd> النزول من السيارة`); return; }
  if (G.inside) {
    const room = G.rooms[G.inside];
    if (Math.hypot(p.x - room.cx, p.z - (room.cz + 2.6)) < 3.4) { G.act = openShop; setPrompt(`<kbd>E</kbd> التسوق`); return; }
    if (p.z < room.cz - 5) { G.act = exitShop; setPrompt(`<kbd>E</kbd> الخروج`); return; }
    setPrompt(""); return;
  }
  for (const en of G.entrances || []) if (Math.hypot(en.x - p.x, en.z - p.z) < 3) { G.act = () => enterShop(en); setPrompt(`<kbd>E</kbd> دخول ${en.name}`); return; }
  for (const g of G.givers) if (Math.hypot(g.x - p.x, g.z - p.z) < 3) { G.act = () => { if (G.mission) toast("أنجز مهمتك الحالية أولاً"); else newMission(); }; setPrompt(`<kbd>E</kbd> تحدث (مهمة)`); return; }
  for (const e of G.events) if (e.kind === "breakdown" && !e.done && dist2({ x: p.x, z: p.z }, e) < 5) { G.act = () => { e.done = true; G.money += 40; toast("ساعدت السائق +$40 👍"); sndBlip(900); e.t = 6; e.v.hazard = false; }; setPrompt(`<kbd>E</kbd> ساعد السائق`); return; }
  const n = nearestNPC(2.6); if (n) { G.act = () => { n.talking = 3.5; toast("🗣 " + n.line); n.line = NPC_LINES[Math.floor(Math.random() * NPC_LINES.length)]; }; setPrompt(`<kbd>E</kbd> تحدث`); return; }
  const v = nearestCar(4); if (v) { setPrompt(`<kbd>F</kbd> ركوب السيارة`); return; }
  setPrompt("");
}
function nearestCar(r) { let best = null, bd = r; for (const v of G.vehicles) { if (v.kind !== "parked" || !v.active) continue; const d = Math.hypot(v.x - G.player.x, v.z - G.player.z); if (d < bd) { bd = d; best = v; } } return best; }

/* ---------- سيارة اللاعب ---------- */
function callCar(force) {
  let v = G.vehicles.find(a => a.owner);
  if (v && (force || v.type !== (G.ownedType || "sedan"))) { removeVehicle(v); v = null; }
  const type = G.ownedType || "sedan";
  const ang = G.camYaw || 0, x = G.player.x + Math.sin(ang) * 7 + Math.cos(ang) * 3, z = G.player.z + Math.cos(ang) * 7 - Math.sin(ang) * 3;
  if (!v) { v = makeVehicle(type, G.carColor, x, z, ang, "parked"); v.owner = true; v.vx = v.vz = 0; }
  else { v.x = x; v.z = z; v.h = ang; v.vx = v.vz = 0; v.sp = 0; v.root.position.set(x, 0, z); v.root.rotation.y = ang; }
  v.lightsOn = false; toast("سيارتك وصلت 🚘");
}

/* ---------- محرر الشخصية ---------- */
function openCreator() {
  if (G.driving || G.inside) return toast("غير متاح الآن");
  G.ui = "creator"; G.creatorCam = true; const el = $id("creator"); el.classList.add("on");
  document.exitPointerLock && document.exitPointerLock();
  const c = G.char, sel = (id, opts, cur) => `<select id="${id}">${Object.entries(opts).map(([k, v]) => `<option value="${k}" ${cur === k ? "selected" : ""}>${v}</option>`).join("")}</select>`;
  el.innerHTML = `<h3>🧑 محرر الشخصية</h3>
  <div class="row"><span>الطول</span><input type="range" id="c_height" min="1.5" max="2" step="0.01" value="${c.height}"></div>
  <div class="row"><span>البنية</span><input type="range" id="c_build" min="0.85" max="1.35" step="0.01" value="${c.build}"></div>
  <div class="row"><span>شكل الفك</span><input type="range" id="c_jaw" min="0.85" max="1.15" step="0.01" value="${c.jaw}"></div>
  <div class="row"><span>حجم الأنف</span><input type="range" id="c_nose" min="0.6" max="1.6" step="0.05" value="${c.nose}"></div>
  <div class="row"><span>لون البشرة</span><div class="sw" id="c_skin">${SKINS.map((s, i) => `<i data-i="${i}" style="background:${s}" class="${c.skin === i ? "on" : ""}"></i>`).join("")}</div></div>
  <div class="row"><span>الشعر</span>${sel("c_hair", HAIR_STYLES, c.hair)}</div>
  <div class="row"><span>لون الشعر</span><div class="sw" id="c_hc">${HAIRS.map(s => `<i data-c="${s}" style="background:${s}" class="${c.hairColor === s ? "on" : ""}"></i>`).join("")}</div></div>
  <div class="row"><span>اللحية</span>${sel("c_beard", { none: "بدون", short: "خفيفة", full: "كاملة" }, c.beard)}</div>
  <div class="row"><span>لون العين</span><input type="color" id="c_eye" value="${c.eye}"></div>
  <div class="row"><span>التعبير</span>${sel("c_face", { neutral: "محايد", smile: "ابتسامة", angry: "غضب", sad: "حزن" }, c.face)}</div>
  <div class="row"><span>نوع القميص</span>${sel("c_st", { tee: "تيشيرت", long: "كم طويل", jacket: "جاكيت" }, c.shirtType)}</div>
  <div class="row"><span>لون القميص</span><input type="color" id="c_shirt" value="${c.shirt}"></div>
  <div class="row"><span>لون البنطال</span><input type="color" id="c_pants" value="${c.pants}"></div>
  <div class="row"><span>لون الحذاء</span><input type="color" id="c_shoes" value="${c.shoes}"></div>
  <div style="display:flex;gap:8px;margin-top:12px"><button class="btn" id="c_save">حفظ</button><button class="btn alt" id="c_rand">عشوائي</button></div>`;
  const upd = () => { G.player.h = applyChar(G.player.h, G.char); };
  const bind = (id, key, num) => { $id(id).oninput = $id(id).onchange = e => { G.char[key] = num ? +e.target.value : e.target.value; upd(); }; };
  [["c_height", "height", 1], ["c_build", "build", 1], ["c_jaw", "jaw", 1], ["c_nose", "nose", 1], ["c_hair", "hair"], ["c_beard", "beard"], ["c_eye", "eye"], ["c_face", "face"], ["c_st", "shirtType"], ["c_shirt", "shirt"], ["c_pants", "pants"], ["c_shoes", "shoes"]].forEach(a => bind(a[0], a[1], a[2]));
  $id("c_skin").querySelectorAll("i").forEach(i => i.onclick = () => { G.char.skin = +i.dataset.i; upd(); openCreator(); });
  $id("c_hc").querySelectorAll("i").forEach(i => i.onclick = () => { G.char.hairColor = i.dataset.c; upd(); openCreator(); });
  $id("c_save").onclick = () => { saveGame(); closeCreator(); toast("تم حفظ الشخصية"); };
  $id("c_rand").onclick = () => { G.char = Object.assign({}, DEFAULT_CHAR, randomChar(0.5)); upd(); openCreator(); };
}
function closeCreator() { $id("creator").classList.remove("on"); G.creatorCam = false; G.ui = null; }

/* ---------- محرر المدينة ---------- */
const TOOLS = [["tower", "برج عالٍ"], ["mix", "مبانٍ متوسطة"], ["res", "بيوت سكنية"], ["shop", "محلات"], ["park", "حديقة"], ["empty", "أرض فارغة"], ["tree", "شجرة"], ["bench", "مقعد"], ["crate", "صندوق"], ["remove", "إزالة"]];
G.edit = { tool: "tower", h: 220, tx: 0, tz: 0 };
function openEditor() {
  if (G.driving || G.inside) return toast("غير متاح الآن");
  G.editing = true; G.ui = "editor"; setPrompt(""); document.exitPointerLock && document.exitPointerLock();
  G.edit.tx = G.player.x; G.edit.tz = G.player.z; G.player.h.root.setEnabled(false);
  const el = $id("editor"); el.classList.add("on");
  el.innerHTML = `<h3>🏗 محرر المدينة</h3><p style="font-size:13px;opacity:.8;margin-bottom:8px">اختر أداة ثم اضغط على الخريطة. WASD للتحريك، العجلة للتقريب. المبنى يستبدل الكتلة كاملة.</p>
  <div class="tools">${TOOLS.map(t => `<button data-t="${t[0]}" class="${G.edit.tool === t[0] ? "on" : ""}">${t[1]}</button>`).join("")}</div>
  <div style="display:flex;gap:8px;margin-top:10px"><button class="btn" id="e_save">حفظ وخروج</button><button class="btn alt" id="e_reset">إعادة الضبط</button></div>`;
  el.querySelectorAll("[data-t]").forEach(b => b.onclick = () => { G.edit.tool = b.dataset.t; el.querySelectorAll("button[data-t]").forEach(x => x.classList.toggle("on", x === b)); });
  $id("e_save").onclick = () => { saveGame(); exitEditor(); toast("تم حفظ المدينة"); };
  $id("e_reset").onclick = () => { if (!confirm("حذف كل التعديلات؟")) return; G.savedBlocks = {}; G.savedProps = []; saveGame(); location.reload(); };
  if (!G.cursor) { const c = B.MeshBuilder.CreateBox("cursor", { width: 68, height: 1, depth: 68 }, G.scene); const m = new B.StandardMaterial("cm", G.scene); m.emissiveColor = new C3(0.2, 0.7, 1); m.disableLighting = true; m.alpha = 0.3; c.material = m; c.isPickable = false; G.cursor = c; }
  G.cursor.setEnabled(true);
}
function exitEditor(silent) { G.editing = false; G.ui = null; $id("editor").classList.remove("on"); if (G.cursor) G.cursor.setEnabled(false); G.player.h.root.setEnabled(!G.driving); }
function editPick(ev) {
  const r = G.canvas.getBoundingClientRect(), pk = G.scene.pick(ev.clientX - r.left, ev.clientY - r.top, m => m.name === "ground");
  return pk.hit ? pk.pickedPoint : null;
}
function editHover(ev) {
  if (!G.editing) return; const p = editPick(ev); if (!p) return;
  const bi = clamp(Math.floor((p.x + G.half) / G.P), 0, G.N - 1), bj = clamp(Math.floor((p.z + G.half) / G.P), 0, G.N - 1);
  G.cursor.position.set(G.bc(bi), 0.6, G.bc(bj)); G.cursor.isVisible = !["tree", "bench", "crate"].includes(G.edit.tool);
}
function editClick(ev) {
  if (!G.editing) return; const p = editPick(ev); if (!p) return;
  const t = G.edit.tool, bi = Math.floor((p.x + G.half) / G.P), bj = Math.floor((p.z + G.half) / G.P);
  if (["tree", "bench", "crate"].includes(t)) { addProp(t, p.x, p.z); sndBlip(700); return; }
  if (bi < 0 || bj < 0 || bi >= G.N || bj >= G.N) return;
  if (t === "remove") {
    let best = null, bd = 5; for (const q of G.props) { const d = Math.hypot(q.x - p.x, q.z - p.z); if (d < bd) { bd = d; best = q; } }
    if (best) { removeProp(best); sndBlip(400); return; }
    G.blocks[bi][bj] = { t: "empty", seed: 1 };
  } else G.blocks[bi][bj] = { t, seed: Math.floor(Math.random() * 1e6) };
  G.savedBlocks = G.savedBlocks || {}; G.savedBlocks[bi + "," + bj] = G.blocks[bi][bj];
  buildBlock(bi, bj); sndBlip(600); toast("تم تعديل الكتلة");
}
function removeProp(q) {
  G.props = G.props.filter(x => x !== q);
  if (q.mesh) q.mesh.forEach(m => m.dispose && m.dispose());
  G.colliders = G.colliders.filter(c => !(c.tag === "prop" && Math.abs((c.minx + c.maxx) / 2 - q.x) < 0.01 && Math.abs((c.minz + c.maxz) / 2 - q.z) < 0.01));
}

/* ---------- الحفظ ---------- */
const SAVE_KEY = "baghdad_city_v1";
function saveGame() {
  try {
    localStorage.setItem(SAVE_KEY, JSON.stringify({ money: G.money, char: G.char, time: G.time, day: G.day, season: G.season, owned: G.owned, ownedType: G.ownedType, carColor: G.carColor, docs: G.docs || 0, savedBlocks: G.savedBlocks || {}, props: G.props.map(p => ({ type: p.type, x: p.x, z: p.z })), food: G.player ? G.player.food : 100 }));
  } catch (e) { }
}
function loadSave(fresh) {
  G.char = Object.assign({}, DEFAULT_CHAR); G.savedBlocks = {}; G.savedProps = [];
  if (fresh) { try { localStorage.removeItem(SAVE_KEY); } catch (e) { } return; }
  try {
    const s = JSON.parse(localStorage.getItem(SAVE_KEY) || "null"); if (!s) return;
    G.money = s.money ?? G.money; G.char = Object.assign({}, DEFAULT_CHAR, s.char); G.time = s.time ?? G.time; G.day = s.day ?? 1; G.season = s.season ?? 0; G.owned = s.owned || ["sedan"]; G.ownedType = s.ownedType || "sedan"; G.carColor = s.carColor || G.carColor; G.docs = s.docs || 0; G.savedBlocks = s.savedBlocks || {}; G.savedProps = s.props || []; G.savedFood = s.food;
  } catch (e) { }
}
