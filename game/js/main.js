"use strict";
/* ===== الحلقة الرئيسية: الإدخال واللاعب والكاميرا ===== */
G.keys = {}; G.queue = []; G.camYaw = 0; G.camPitch = 0.3; G.camDist = 4.2; G.shake = 0; G.mouseT = 0;
G.inp = { mx: 0, mz: 0, throttle: 0, brake: 0, steer: 0, hb: false, sprint: false };
G.player = { x: 10, y: 0, z: 10, vy: 0, yaw: 0, health: 100, food: 100, speed: 0, h: null, pos() { return { x: this.x, z: this.z }; } };
G.focus = new V3(10, 0, 10);

function createPlayer() {
  const p = G.player; p.h = buildHuman(G.char, 1);
  if (G.savedFood != null) p.food = G.savedFood;
}
function initInput() {
  const cv = G.canvas;
  addEventListener("keydown", e => {
    if (e.target && /INPUT|SELECT|TEXTAREA/.test(e.target.tagName)) return;
    if (!e.repeat) G.queue.push(e.code); G.keys[e.code] = true;
    if (["Space", "ArrowUp", "ArrowDown", "ArrowLeft", "ArrowRight"].includes(e.code)) e.preventDefault();
  });
  addEventListener("keyup", e => { G.keys[e.code] = false; });
  cv.addEventListener("click", () => { if (!G.ui && !G.editing && !$id("menu").classList.contains("on")) cv.requestPointerLock && cv.requestPointerLock(); });
  addEventListener("mousemove", e => {
    if (G.editing || G.ui) return;
    const locked = document.pointerLockElement === cv;
    if (locked || e.buttons & 1) { G.camYaw += e.movementX * 0.0028; G.camPitch = clamp(G.camPitch - e.movementY * 0.0028, -0.25, 1.2); G.mouseT = 2; }
  });
  cv.addEventListener("wheel", e => { e.preventDefault(); if (G.editing) G.edit.h = clamp(G.edit.h + e.deltaY * 0.3, 40, 520); else G.camDist = clamp(G.camDist + e.deltaY * 0.004, 2, 9); }, { passive: false });
  cv.addEventListener("pointerdown", e => { if (G.editing && e.button === 0) editClick(e); });
  cv.addEventListener("pointermove", e => editHover(e));
  // لمس بسيط: سحب لتدوير الكاميرا
  let tx = 0, ty = 0; cv.addEventListener("touchstart", e => { tx = e.touches[0].clientX; ty = e.touches[0].clientY; }, { passive: true });
  cv.addEventListener("touchmove", e => { const t = e.touches[0]; G.camYaw += (t.clientX - tx) * 0.005; G.camPitch = clamp(G.camPitch - (t.clientY - ty) * 0.004, -0.25, 1.2); tx = t.clientX; ty = t.clientY; }, { passive: true });
  addEventListener("resize", () => G.engine.resize());
  document.addEventListener("pointerlockchange", () => { });
  addEventListener("beforeunload", saveGame);
}
G.touch = { on: false, mx: 0, mz: 0, jump: false, sprint: false };
function initTouch() {
  if (!(("ontouchstart" in window) || matchMedia("(pointer:coarse)").matches)) return;
  document.body.classList.add("touch"); G.touch.on = true;
  const joy = $id("joy"), knob = joy.firstElementChild; let id = null;
  const mv = t => { const r = joy.getBoundingClientRect(), cx = r.left + r.width / 2, cy = r.top + r.height / 2; let dx = (t.clientX - cx) / 55, dy = (t.clientY - cy) / 55; const l = Math.hypot(dx, dy); if (l > 1) { dx /= l; dy /= l; } G.touch.mx = dx; G.touch.mz = -dy; knob.style.transform = `translate(${dx * 40}px,${dy * 40}px)`; };
  joy.addEventListener("touchstart", e => { e.preventDefault(); id = e.changedTouches[0].identifier; mv(e.changedTouches[0]); }, { passive: false });
  joy.addEventListener("touchmove", e => { e.preventDefault(); for (const t of e.changedTouches) if (t.identifier === id) mv(t); }, { passive: false });
  const end = e => { G.touch.mx = G.touch.mz = 0; knob.style.transform = ""; id = null; };
  joy.addEventListener("touchend", end); joy.addEventListener("touchcancel", end);
  document.querySelectorAll("#tb [data-k]").forEach(b => b.addEventListener("touchstart", e => { e.preventDefault(); G.queue.push(b.dataset.k); }, { passive: false }));
  const hold = (el, key) => { el.addEventListener("touchstart", e => { e.preventDefault(); G.touch[key] = true; }, { passive: false }); el.addEventListener("touchend", () => G.touch[key] = false); el.addEventListener("touchcancel", () => G.touch[key] = false); };
  hold($id("tj"), "jump"); hold($id("ts"), "sprint");
}
function readInput() {
  const k = G.keys, i = G.inp;
  const d = (a, b) => (k[a] ? 1 : 0) - (k[b] ? 1 : 0);
  i.mx = d("KeyD", "KeyA") + d("ArrowRight", "ArrowLeft"); i.mz = d("KeyW", "KeyS") + d("ArrowUp", "ArrowDown");
  i.throttle = (k.KeyW || k.ArrowUp) ? 1 : 0; i.brake = (k.KeyS || k.ArrowDown) ? 1 : 0; i.steer = i.mx; i.hb = !!k.Space; i.sprint = !!(k.ShiftLeft || k.ShiftRight); i.jump = !!k.Space;
  if (G.touch.on && (G.touch.mx || G.touch.mz)) { i.mx = G.touch.mx; i.mz = G.touch.mz; i.steer = G.touch.mx; i.throttle = Math.max(0, G.touch.mz); i.brake = Math.max(0, -G.touch.mz); }
  if (G.touch.on) { if (G.touch.jump) { i.jump = true; i.hb = true; } if (G.touch.sprint) i.sprint = true; }
  const gp = navigator.getGamepads ? [...navigator.getGamepads()].find(g => g && g.connected) : null;
  if (gp) {
    const dz = v => Math.abs(v) < 0.18 ? 0 : v, ax = gp.axes, b = n => gp.buttons[n] ? gp.buttons[n].value : 0;
    if (dz(ax[0]) || dz(ax[1])) { i.mx = dz(ax[0]); i.mz = -dz(ax[1]); }
    i.steer = dz(ax[0]) || i.steer; if (b(7) > 0.05) i.throttle = b(7); if (b(6) > 0.05) i.brake = b(6); if (gp.buttons[1] && gp.buttons[1].pressed) i.hb = true;
    if (dz(ax[2]) || dz(ax[3])) { G.camYaw += dz(ax[2]) * 0.05; G.camPitch = clamp(G.camPitch - dz(ax[3]) * 0.04, -0.25, 1.2); G.mouseT = 2; }
    if (gp.buttons[0] && gp.buttons[0].pressed) i.jump = true; if (gp.buttons[5] && gp.buttons[5].pressed) i.sprint = true;
    G.gpPrev = G.gpPrev || {};
    const edge = (n, code) => { const on = gp.buttons[n] && gp.buttons[n].pressed; if (on && !G.gpPrev[n]) G.queue.push(code); G.gpPrev[n] = on; };
    edge(2, "KeyE"); edge(3, "KeyF"); edge(4, "KeyH"); edge(9, "KeyC");
  }
}
function handleQueue() {
  while (G.queue.length) {
    const c = G.queue.shift();
    if (c === "Escape") { if (G.ui || G.editing) { closePanels(); closeCreator(); } continue; }
    if ($id("menu").classList.contains("on")) continue;
    if (c === "KeyC") { if (G.ui === "creator") { saveGame(); closeCreator(); } else if (!G.ui) openCreator(); continue; }
    if (c === "KeyB") { if (G.editing) { saveGame(); exitEditor(); } else if (!G.ui) openEditor(); continue; }
    if (G.ui) continue;
    if (c === "KeyE" && G.act) { G.act(); sndBlip(700); }
    if (c === "KeyF") { G.driving ? exitCar() : enterCar(); }
    if (c === "KeyH" && G.driving) { G.driving.lightsOn = !G.driving.lightsOn; if (G.headLight) G.headLight.setEnabled(G.driving.lightsOn); toast(G.driving.lightsOn ? "المصابيح مفتوحة" : "المصابيح مغلقة"); }
    if (c === "KeyK" && !G.driving && !G.inside) callCar();
    if (c === "KeyT") setWeather(WEATHERS[(WEATHERS.indexOf(G.weather) + 1) % WEATHERS.length]);
    if (c === "KeyY") { G.time = (G.time + 1) % 24; toast("الساعة " + hhmm(G.time)); }
  }
}

function enterCar() {
  if (G.inside) return; const v = nearestCar(4.2); if (!v) return;
  G.driving = v; v.driven = true; v.vx = v.vz = 0; v.sp = 0; G.player.h.root.setEnabled(false); G.camDist = 8.5;
  if (!G.headLight) { const l = new B.SpotLight("hl", new V3(0, 0.9, 2.2), new V3(0, -0.1, 1), 1.15, 8, G.scene); l.range = 55; l.intensity = 1.6; l.diffuse = new C3(1, 0.95, 0.85); G.headLight = l; }
  G.headLight.parent = v.root; G.headLight.setEnabled(!!v.lightsOn || G.nightF > 0.5); v.lightsOn = v.lightsOn || G.nightF > 0.5;
  sndBlip(500);
}
function exitCar() {
  const v = G.driving; if (!v) return;
  const rx = Math.cos(v.h), rz = -Math.sin(v.h); G.player.x = v.x + rx * 2.6; G.player.z = v.z + rz * 2.6; G.player.y = 0;
  const p = { x: G.player.x, z: G.player.z, y: 0 }; collideCircle(p, 0.4, G.colliders); G.player.x = p.x; G.player.z = p.z;
  v.driven = false; v.vx = v.vz = 0; v.sp = 0; G.driving = null; G.player.h.root.setEnabled(true); G.camDist = 4.2;
  if (G.headLight) G.headLight.setEnabled(false);
}

function updatePlayer(dt) {
  const p = G.player, i = G.inp, h = p.h;
  if (G.ui === "creator") { animateHuman(h, dt, 0); h.root.position.set(p.x, p.y, p.z); h.root.rotation.y = p.yaw; setFace(h.head ? h : { head: h.head }, G.char.face); return; }
  if (G.driving) {
    const v = G.driving; if (!G.ui) driveVehicle(v, dt, i); syncVehicle(v, dt);
    p.x = v.x; p.z = v.z; p.y = 0; G.focus.set(v.x, 0, v.z); return;
  }
  let mx = 0, mz = 0;
  if (!G.ui && !G.editing) { const sy = Math.sin(G.camYaw), cy = Math.cos(G.camYaw); mx = sy * i.mz + cy * i.mx; mz = cy * i.mz - sy * i.mx; }
  const len = Math.hypot(mx, mz), spd = i.sprint ? 6.2 : 2.6, tgtSp = len > 0.05 ? spd * Math.min(1, len) : 0;
  p.speed += (tgtSp - p.speed) * Math.min(1, dt * 9);
  if (len > 0.05) {
    const ty = Math.atan2(mx, mz), df = Math.atan2(Math.sin(ty - p.yaw), Math.cos(ty - p.yaw)); p.yaw += df * Math.min(1, dt * 12);
    p.x += mx / len * p.speed * dt; p.z += mz / len * p.speed * dt;
  }
  if (p.y <= (G.inside ? G.rooms[G.inside].cy : 0) + 0.001 && i.jump && !G.ui && !G.editing && !G.inside) { p.vy = 5.3; }
  const gy = G.inside ? G.rooms[G.inside].cy : 0;
  p.vy -= 14 * dt; p.y += p.vy * dt; if (p.y < gy) { p.y = gy; p.vy = 0; }
  const list = G.inside ? G.intColliders : G.colliders, q = { x: p.x, z: p.z, y: p.y - gy };
  collideCircle(q, 0.36, list); p.x = q.x; p.z = q.z;
  const lim = G.half + 3; if (!G.inside) { p.x = clamp(p.x, -lim, lim); p.z = clamp(p.z, -lim, lim); }
  h.root.position.set(p.x, p.y, p.z); h.root.rotation.y = p.yaw;
  animateHuman(h, dt, p.speed * (p.y > gy + 0.05 ? 0.3 : 1));
  G.focus.set(p.x, p.y, p.z);
  // الحاجات الأساسية
  p.food -= dt * 0.28; if (p.food <= 0) { p.food = 0; p.health -= dt * 1.2; } else if (p.food > 35 && p.health < 100) p.health = Math.min(100, p.health + dt * 0.7);
}
function checkDeath() {
  const p = G.player; if (p.health > 0) return;
  toast("أُغمي عليك... نُقلت للمستشفى (-$100)"); G.money = Math.max(0, G.money - 100); p.health = 60; p.food = Math.max(p.food, 50);
  if (G.driving) exitCar(); if (G.inside) exitShop(); p.x = 10; p.z = 10; p.y = 0; failMission("فشلت المهمة");
}

function updateCamera(dt) {
  const cam = G.cam, p = G.player;
  if (G.editing) {
    const sp = G.edit.h * 0.9 * dt, k = G.keys;
    G.edit.tx = clamp(G.edit.tx + ((k.KeyD || k.ArrowRight ? 1 : 0) - (k.KeyA || k.ArrowLeft ? 1 : 0)) * sp, -G.half, G.half);
    G.edit.tz = clamp(G.edit.tz + ((k.KeyW || k.ArrowUp ? 1 : 0) - (k.KeyS || k.ArrowDown ? 1 : 0)) * sp, -G.half, G.half);
    cam.position.set(G.edit.tx, G.edit.h, G.edit.tz - 0.01); cam.rotation.set(Math.PI / 2 - 0.001, 0, 0); G.focus.set(G.edit.tx, 0, G.edit.tz); return;
  }
  const v = G.driving, ty = G.inside ? G.rooms[G.inside].cy : 0;
  const tgt = v ? new V3(v.x, 1.3, v.z) : new V3(p.x, p.y + (G.ui === "creator" ? 1.35 : 1.55), p.z);
  let dist = G.ui === "creator" ? 2.3 : G.camDist;
  if (G.ui === "creator") { G.camYaw = p.yaw + Math.PI + 0.25; G.camPitch = 0.05; }
  if (v) { G.mouseT -= dt; if (G.mouseT <= 0 && Math.abs(v.sp) > 3) { const th = v.h, df = Math.atan2(Math.sin(th - G.camYaw), Math.cos(th - G.camYaw)); G.camYaw += df * Math.min(1, dt * 2.2 * (v.sp > 0 ? 1 : 0)); } if (v.sp < -1 && G.mouseT <= 0) { const th = v.h + Math.PI, df = Math.atan2(Math.sin(th - G.camYaw), Math.cos(th - G.camYaw)); G.camYaw += df * Math.min(1, dt * 2); } }
  const cp = Math.cos(G.camPitch), sp = Math.sin(G.camPitch), fx = Math.sin(G.camYaw) * cp, fz = Math.cos(G.camYaw) * cp;
  // تصادم الكاميرا مع المباني
  let d = dist;
  const list = G.inside ? G.intColliders : G.colliders;
  for (let s = 1.5; s <= dist; s += 0.5) {
    const x = tgt.x - fx * s, y = tgt.y + sp * s, z = tgt.z - fz * s; let bad = y < ty + 0.3;
    if (!bad) for (const c of list) if (x > c.minx - 0.2 && x < c.maxx + 0.2 && z > c.minz - 0.2 && z < c.maxz + 0.2 && (y - ty) < c.h) { bad = true; break; }
    if (bad) { d = Math.max(1.2, s - 0.6); break; }
  }
  G.camD = G.camD == null ? d : G.camD + (d - G.camD) * Math.min(1, dt * (d < G.camD ? 14 : 3));
  const sh = G.shake; G.shake = Math.max(0, G.shake - dt * 2);
  cam.position.set(tgt.x - fx * G.camD + (Math.random() - 0.5) * sh * 0.6, Math.max(ty + 0.4, tgt.y + sp * G.camD) + (Math.random() - 0.5) * sh * 0.4, tgt.z - fz * G.camD);
  cam.setTarget(tgt);
  if (v) { cam.fov = 0.95 + clamp(Math.abs(v.sp) / 60, 0, 0.3); } else cam.fov = 0.95;
}

function setupLOD() {
  // إخفاء المركبات/البشر البعيدين تتولاه الفئات نفسها؛ هنا ضبط الجودة تلقائياً
  G.qAcc = 0; G.qLevel = 1;
}
function autoQuality(dt) {
  G.qAcc += dt; if (G.qAcc < 4) return; G.qAcc = 0;
  const fps = G.engine.getFps();
  if (fps < 24 && G.qLevel < 2.5) { G.qLevel += 0.5; G.engine.setHardwareScalingLevel(G.qLevel); }
  else if (fps > 55 && G.qLevel > 1) { G.qLevel -= 0.5; G.engine.setHardwareScalingLevel(G.qLevel); }
}

let saveAcc = 0;
function frame() {
  const dt = Math.min(0.05, G.engine.getDeltaTime() / 1000);
  if ($id("menu").classList.contains("on")) { G.camYaw += dt * 0.15; }
  readInput(); handleQueue();
  crashCd = Math.max(0, crashCd - dt);
  if (!G.editing) { updatePlayer(dt); }
  else G.player.h.root.setEnabled(false);
  updateCamera(dt);
  if (!G.inside || G.editing) { updateNPCs(dt); updateTraffic(dt); }
  for (const v of G.vehicles) if (v.kind === "parked" && v !== G.driving) { for (const w of v.c.wheels) w.spin.rotation.x += 0; }
  updateLights(dt); updateTime(dt);
  if (G.inside) { G.hemi.intensity = Math.max(G.hemi.intensity, 0.7); }
  for (const g of G.givers) animateHuman(g.h, dt, 0);
  for (const r of Object.values(G.rooms)) if (G.inside && G.rooms[G.inside] === r) animateHuman(r.keeper, dt, 0);
  computeInteraction(); updateMission(dt); updateEvents(dt); updateHUD(dt); audioUpdate(dt); checkDeath(); autoQuality(dt);
  // مصباح السيارة ليلاً
  if (G.headLight && G.driving) G.headLight.intensity = 1.2 + G.nightF * 1.6;
  saveAcc += dt; if (saveAcc > 25) { saveAcc = 0; saveGame(); }
  G.scene.render();
}

function init(fresh) {
  loadSave(fresh);
  initScene(); initSky(); initWeather();
  buildWorld(); buildInteriors();
  (G.savedProps || []).forEach(p => addProp(p.type, p.x, p.z, true));
  createPlayer(); spawnNPCs(38); G.npcs.forEach((n, k) => { n.hideAtNight = k % 5 < 2; });
  spawnTraffic(30); spawnParked(36); spawnGivers();
  G.ownedType = G.ownedType || "sedan";
  const oc = makeVehicle(G.ownedType, G.carColor, 7.1, 28, 0, "parked"); oc.owner = true; oc.vx = oc.vz = 0;
  G.player.x = 10; G.player.z = 12; G.player.yaw = 0.3; G.camYaw = 0.3;
  initInput(); initTouch(); setupLOD();
  G.engine.runRenderLoop(frame);
  window.G = G;
}

window.addEventListener("DOMContentLoaded", () => {
  const start = fresh => { $id("start").disabled = $id("newgame").disabled = true; $id("start").textContent = "جارٍ بناء المدينة..."; setTimeout(() => { init(fresh); G.ready = true; $id("start").disabled = $id("newgame").disabled = false; $id("start").textContent = "▶ ابدأ اللعب"; document.getElementById("menu").dataset.loaded = 1; showMenuReady(); }, 60); };
  $id("start").onclick = () => { if (!G.ready) { start(false); return; } beginPlay(); };
  $id("newgame").onclick = () => { if (!G.ready) { start(true); return; } if (confirm("بدء لعبة جديدة ومسح التقدم؟")) { try { localStorage.removeItem(SAVE_KEY); } catch (e) { } location.reload(); } };
  const q = new URLSearchParams(location.search); if (q.has("auto")) { start(false); setTimeout(beginPlay, 1500); }
});
function showMenuReady() { $id("start").textContent = "▶ دخول اللعبة"; }
function beginPlay() { audioInit(); if (AU.ctx && AU.ctx.state === "suspended") AU.ctx.resume(); $id("menu").classList.remove("on"); document.getElementById("cross").style.display = "none"; G.canvas.focus(); try { G.canvas.requestPointerLock && G.canvas.requestPointerLock(); } catch (e) { } toast("أهلاً بك في بغداد! اقترب من شخصية عليها (!) لتبدأ مهمة"); }
