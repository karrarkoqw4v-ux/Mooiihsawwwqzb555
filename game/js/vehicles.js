"use strict";
/* ===== السيارات والمرور وفيزياء القيادة ===== */
const CAR_TYPES = {
  sedan: { name: "سيدان", L: 4.5, Wd: 1.85, H: 0.62, cab: 0.55, acc: 9, max: 36, grip: 7, price: 0 },
  suv: { name: "دفع رباعي", L: 4.7, Wd: 1.95, H: 0.85, cab: 0.65, acc: 8, max: 33, grip: 6.5, price: 3000 },
  taxi: { name: "تاكسي", L: 4.5, Wd: 1.85, H: 0.62, cab: 0.55, acc: 9, max: 34, grip: 7, price: 0 },
  sports: { name: "رياضية", L: 4.4, Wd: 1.95, H: 0.5, cab: 0.45, acc: 15, max: 52, grip: 9, price: 8000 },
};
const CAR_COLORS = ["#c0392b", "#2c6fbb", "#1e1e22", "#e8e8e8", "#7f8c8d", "#27ae60", "#e67e22", "#8e44ad", "#d4ac0d"];
G.vehicles = [];

function carMats() {
  if (G.carM) return G.carM;
  const s = G.scene;
  const glass = new B.StandardMaterial("glass", s); glass.diffuseColor = new C3(0.05, 0.09, 0.14); glass.specularColor = new C3(0.9, 0.9, 0.95); glass.specularPower = 120; glass.alpha = 0.78; glass.emissiveColor = new C3(0.01, 0.02, 0.03);
  const tyre = mat("#141414", { spec: 0.05 }), rim = mat("#b5b8bd", { spec: 0.8, pow: 80 });
  const head = new B.StandardMaterial("head", s); head.diffuseColor = new C3(0.9, 0.9, 0.85); head.emissiveColor = new C3(0.15, 0.15, 0.13);
  const tail = new B.StandardMaterial("tail", s); tail.diffuseColor = new C3(0.5, 0.05, 0.05); tail.emissiveColor = new C3(0.25, 0, 0);
  return G.carM = { glass, tyre, rim, head, tail };
}

function buildCar(type, color) {
  const s = G.scene, T = CAR_TYPES[type], M = carMats();
  const root = new B.TransformNode("car", s), body = [];
  const paint = new B.StandardMaterial("paint" + color + Math.random(), s);
  paint.diffuseColor = hex(color); paint.specularColor = new C3(0.95, 0.95, 0.95); paint.specularPower = 140;
  paint.emissiveColor = hex(color).scale(0.04);
  const add = (m, mt, x, y, z) => { m.position.set(x, y, z); m.material = mt; body.push(m); return m; };
  const L = T.L, W = T.Wd;
  add(B.MeshBuilder.CreateBox("chassis", { width: W, height: T.H, depth: L }, s), paint, 0, 0.3 + T.H / 2, 0);
  const hood = add(B.MeshBuilder.CreateBox("hood", { width: W * 0.96, height: 0.12, depth: L * 0.3 }, s), paint, 0, 0.3 + T.H + 0.04, L * 0.3); hood.rotation.x = 0.06;
  const cab = B.MeshBuilder.CreateCylinder("cab", { height: T.cab, diameterTop: 1.0, diameterBottom: 1.45, tessellation: 4 }, s);
  cab.rotation.y = Math.PI / 4; cab.bakeCurrentTransformIntoVertices();
  cab.scaling.set(W * 0.88 / 1.02, 1, L * 0.54 / 1.02);
  add(cab, M.glass, 0, 0.3 + T.H + T.cab / 2, -L * 0.07);
  add(B.MeshBuilder.CreateBox("roof", { width: W * 0.62, height: 0.07, depth: L * 0.3 }, s), paint, 0, 0.3 + T.H + T.cab + 0.02, -L * 0.07);
  for (const sx of [-1, 1]) {
    add(B.MeshBuilder.CreateBox("hl", { width: 0.4, height: 0.14, depth: 0.08 }, s), M.head, sx * W * 0.34, 0.3 + T.H * 0.6, L / 2 + 0.01);
    add(B.MeshBuilder.CreateBox("tl", { width: 0.42, height: 0.14, depth: 0.08 }, s), M.tail, sx * W * 0.34, 0.3 + T.H * 0.6, -L / 2 - 0.01);
  }
  if (type === "taxi") add(B.MeshBuilder.CreateBox("taxiSign", { width: 0.7, height: 0.18, depth: 0.28 }, s), mat("#fff1a8", { emi: "#fff1a8" }), 0, 0.3 + T.H + T.cab + 0.16, -L * 0.07);
  if (type === "sports") add(B.MeshBuilder.CreateBox("wing", { width: W * 0.9, height: 0.05, depth: 0.4 }, s), mat("#111"), 0, 0.3 + T.H + 0.3, -L / 2 + 0.2);
  const merged = B.Mesh.MergeMeshes(body, true, true, undefined, false, true);
  merged.name = "carBody"; merged.parent = root; merged.isPickable = false; merged.receiveShadows = false; G.sg.addShadowCaster(merged);
  const parts = [merged], wheels = [];
  for (const [sx, sz] of [[-1, 1], [1, 1], [-1, -1], [1, -1]]) {
    const steer = new B.TransformNode("st", s); steer.parent = root; steer.position.set(sx * (W / 2 - 0.12), 0.36, sz * L * 0.32);
    const spin = new B.TransformNode("sp", s); spin.parent = steer;
    const tm = B.MeshBuilder.CreateCylinder("tyre", { height: 0.28, diameter: 0.72, tessellation: 14 }, s); tm.rotation.z = Math.PI / 2; tm.material = M.tyre;
    const rm = B.MeshBuilder.CreateCylinder("rim", { height: 0.3, diameter: 0.46, tessellation: 8 }, s); rm.rotation.z = Math.PI / 2; rm.material = M.rim;
    const wm = B.Mesh.MergeMeshes([tm, rm], true, true, undefined, false, true); wm.parent = spin; wm.isPickable = false; parts.push(wm);
    wheels.push({ steer, spin, front: sz > 0 });
  }
  return { root, parts, wheels, paint, T };
}

function makeVehicle(type, color, x, z, heading, kind) {
  const c = buildCar(type, type === "taxi" ? "#e8b923" : color);
  const v = { type, kind, c, root: c.root, x, z, h: heading, vx: 0, vz: 0, sp: 0, steer: 0, health: 100, owner: false, brake: false, color, hazard: false, active: true };
  v.root.position.set(x, 0, z); v.root.rotation.y = heading;
  G.vehicles.push(v); return v;
}
function removeVehicle(v) { v.c.parts.forEach(p => { G.sg.removeShadowCaster(p); p.dispose(); }); v.c.wheels.forEach(w => { w.steer.dispose(); }); v.root.dispose(); G.vehicles = G.vehicles.filter(a => a !== v); }
function paintVehicle(v, color) { v.color = color; v.c.paint.diffuseColor = hex(color); v.c.paint.emissiveColor = hex(color).scale(0.04); }

/* تصادم دائرة مع صناديق */
function collideCircle(p, r, list) {
  let hit = null;
  for (let k = 0; k < list.length; k++) {
    const c = list[k];
    if (p.x < c.minx - r || p.x > c.maxx + r || p.z < c.minz - r || p.z > c.maxz + r) continue;
    if (p.y !== undefined && p.y > c.h) continue;
    const qx = clamp(p.x, c.minx, c.maxx), qz = clamp(p.z, c.minz, c.maxz);
    let dx = p.x - qx, dz = p.z - qz, d2 = dx * dx + dz * dz;
    if (d2 < r * r) {
      if (d2 > 1e-8) { const d = Math.sqrt(d2), push = r - d; p.x += dx / d * push; p.z += dz / d * push; hit = { nx: dx / d, nz: dz / d }; }
      else { const l = p.x - c.minx, rr = c.maxx - p.x, t = p.z - c.minz, b = c.maxz - p.z, m = Math.min(l, rr, t, b); if (m === l) { p.x = c.minx - r; hit = { nx: -1, nz: 0 }; } else if (m === rr) { p.x = c.maxx + r; hit = { nx: 1, nz: 0 }; } else if (m === t) { p.z = c.minz - r; hit = { nx: 0, nz: -1 }; } else { p.z = c.maxz + r; hit = { nx: 0, nz: 1 }; } }
    }
  }
  return hit;
}

/* ---- القيادة ---- */
function driveVehicle(v, dt, inp) {
  const T = CAR_TYPES[v.type];
  const fx = Math.sin(v.h), fz = Math.cos(v.h), rx = fz, rz = -fx;
  let vf = v.vx * fx + v.vz * fz, vl = v.vx * rx + v.vz * rz;
  const thr = inp.throttle, brk = inp.brake;
  if (thr > 0) vf += T.acc * thr * (1 - Math.min(1, Math.abs(vf) / T.max)) * dt * 1.6;
  if (brk > 0) { if (vf > 0.5) vf -= 22 * brk * dt; else vf -= T.acc * 0.6 * brk * dt; vf = Math.max(vf, -9); }
  vf -= vf * 0.12 * dt + Math.sign(vf) * 0.8 * dt;            // احتكاك ومقاومة
  if (inp.hb) vf -= Math.sign(vf) * 10 * dt;
  const grip = inp.hb ? 1.4 : T.grip;
  vl *= Math.exp(-grip * dt);
  const maxSteer = 0.62 / (1 + Math.abs(vf) * 0.07);
  v.steer += (inp.steer * maxSteer - v.steer) * Math.min(1, dt * 7);
  const yaw = vf / (T.L * 0.62) * Math.tan(v.steer);
  v.h += yaw * dt * (Math.abs(vf) < 0.3 ? 0 : 1);
  const nfx = Math.sin(v.h), nfz = Math.cos(v.h), nrx = nfz, nrz = -nfx;
  v.vx = nfx * vf + nrx * vl; v.vz = nfz * vf + nrz * vl;
  v.x += v.vx * dt; v.z += v.vz * dt;
  v.sp = vf; v.lat = vl; v.brake = brk > 0.1 && vf > 0.5 || inp.hb;
  // تصادم مع المباني (دائرتان)
  const list = G.inside ? G.intColliders : G.colliders;
  for (const off of [1.35, -1.35]) {
    const p = { x: v.x + Math.sin(v.h) * off, z: v.z + Math.cos(v.h) * off, y: 0.5 };
    const hit = collideCircle(p, 1.05, list);
    if (hit) {
      v.x = p.x - Math.sin(v.h) * off; v.z = p.z - Math.cos(v.h) * off;
      const imp = -(v.vx * hit.nx + v.vz * hit.nz);
      if (imp > 0) { v.vx += hit.nx * imp * 1.3; v.vz += hit.nz * imp * 1.3; if (imp > 5) crash(v, imp); }
    }
  }
  // تصادم مع مركبات أخرى
  for (const o of G.vehicles) {
    if (o === v || !o.active) continue;
    const dx = o.x - v.x, dz = o.z - v.z, d2 = dx * dx + dz * dz;
    if (d2 < 4.6 * 4.6) {
      const d = Math.sqrt(d2) || 0.01, nx = dx / d, nz = dz / d, pen = 4.0 - d;
      if (pen > 0) {
        const rel = (v.vx - (o.vx || 0)) * nx + (v.vz - (o.vz || 0)) * nz;
        if (o.kind === "parked") { o.x += nx * pen * 0.7; o.z += nz * pen * 0.7; o.root.position.x = o.x; o.root.position.z = o.z; v.x -= nx * pen * 0.3; v.z -= nz * pen * 0.3; }
        else { v.x -= nx * pen * 0.6; v.z -= nz * pen * 0.6; if (o.kind === "traffic") { o.sp = 0; o.hitT = 1.2; } }
        if (rel > 0) { v.vx -= nx * rel * 1.1; v.vz -= nz * rel * 1.1; if (rel > 5) crash(v, rel); }
      }
    }
  }
  if (Math.abs(v.x) > G.half + 2 || Math.abs(v.z) > G.half + 2) { v.x = clamp(v.x, -G.half - 2, G.half + 2); v.z = clamp(v.z, -G.half - 2, G.half + 2); }
}
let crashCd = 0;
function crash(v, imp) {
  if (crashCd > 0) return; crashCd = 0.4;
  v.health = Math.max(0, v.health - imp * 1.5); G.shake = Math.min(1, imp / 18); sndCrash(imp);
  if (v === G.driving) { G.player.health = Math.max(0, G.player.health - imp * 0.4); if (imp > 10) toast("تصادم قوي!"); }
}
function syncVehicle(v, dt) {
  v.root.position.set(v.x, 0, v.z); v.root.rotation.y = v.h;
  const spinRate = v.sp / 0.36 * dt;
  for (const w of v.c.wheels) { w.spin.rotation.x += spinRate; if (w.front) w.steer.rotation.y = v.steer; }
  // أضواء الفرامل والمصابيح
  const M = carMats();
  if (v === G.driving || v.lightsOn) { M.head.emissiveColor.set(0.15 + G.nightF * 0.9, 0.15 + G.nightF * 0.9, 0.12 + G.nightF * 0.75); }
}

/* ===== المرور ===== */
function spawnTraffic(n) {
  for (let k = 0; k < n; k++) {
    const type = ["sedan", "sedan", "suv", "taxi", "sedan"][Math.floor(Math.random() * 5)];
    const v = makeVehicle(type, CAR_COLORS[Math.floor(Math.random() * CAR_COLORS.length)], 0, 0, 0, "traffic");
    v.i = Math.floor(Math.random() * (G.N + 1)); v.j = Math.floor(Math.random() * (G.N + 1)); v.dir = validDir(v.i, v.j, Math.floor(Math.random() * 4)); v.s = Math.random() * G.P;
    v.vmax = 11 + Math.random() * 6; v.sp = 0; v.hitT = 0;
    placeTraffic(v, true);
  }
}
function trafficPoint(v) {
  const [dx, dz] = DIRS[v.dir], x0 = G.xs(v.i), z0 = G.xs(v.j);
  return { x: x0 + dx * v.s + dz * 4, z: z0 + dz * v.s - dx * 4 };
}
function placeTraffic(v, snap) {
  const p = trafficPoint(v), [dx, dz] = DIRS[v.dir];
  if (snap) { v.x = p.x; v.z = p.z; v.h = Math.atan2(dx, dz); }
  v.root.position.set(v.x, 0, v.z); v.root.rotation.y = v.h;
}
function updateTraffic(dt) {
  const f = G.focus;
  for (const v of G.vehicles) {
    const d2 = (v.x - f.x) ** 2 + (v.z - f.z) ** 2;
    if (v.kind !== "traffic") { if (v.kind === "parked" && !v.driven) { const a = d2 < 150 * 150 && !G.inside; if (a !== v.active) { v.active = a; v.root.setEnabled(a); } } continue; }
    const act = d2 < 170 * 170 && !G.inside;
    if (act !== v.active) { v.active = act; v.root.setEnabled(act); }
    const [dx, dz] = DIRS[v.dir];
    let tgt = v.vmax;
    const approach = G.P - v.s, st = G.lightState(v.i + dx, v.j + dz, dx ? "x" : "z");
    const bd = v.sp * v.sp / 14;
    if (approach > 10.5 && approach - 11 < bd + 9 && (st === "r" || (st === "y" && approach - 11 > bd))) tgt = 0;
    if (approach <= 11 && approach > 9 && st !== "g") tgt = 0;
    for (const o of G.vehicles) {
      if (o === v || o.kind !== "traffic" || o.i !== v.i || o.j !== v.j || o.dir !== v.dir || o.s <= v.s) continue;
      const gap = o.s - v.s - 5; if (gap < 6 + v.sp * 0.9) tgt = Math.min(tgt, gap < 2 ? 0 : v.sp * gap / 14);
    }
    for (const o of G.vehicles) {      // مركبة اللاعب أمامها
      if (o === v || o.kind === "traffic" || o.kind === "parked" && !o.driven) continue;
      const ox = o.x - v.x, oz = o.z - v.z, fwd = ox * dx + oz * dz, lat = Math.abs(ox * dz - oz * dx);
      if (fwd > 0 && fwd < 11 + v.sp && lat < 2.4) tgt = 0;
    }
    if (G.player && !G.driving) { const ox = f.x - v.x, oz = f.z - v.z, fwd = ox * dx + oz * dz, lat = Math.abs(ox * dz - oz * dx); if (fwd > 0 && fwd < 9 && lat < 2.2) tgt = 0; }
    if (v.hitT > 0) { v.hitT -= dt; tgt = 0; }
    v.sp += clamp(tgt - v.sp, -9 * dt, 3.2 * dt);
    if (!act) { v.s += Math.max(v.sp, 3) * dt * 0; continue; }
    v.s += Math.max(0, v.sp) * dt;
    if (v.s >= G.P) {
      v.i += dx; v.j += dz; v.s = 0;
      const opts = [0, 1, 2, 3].filter(d => dirOK(v.i, v.j, d) && (d ^ 1) !== v.dir);
      v.dir = opts.length ? (opts.includes(v.dir) && Math.random() < 0.6 ? v.dir : opts[Math.floor(Math.random() * opts.length)]) : (v.dir ^ 1);
    }
    const p = trafficPoint(v), k = Math.min(1, dt * 7);
    v.vx = (p.x - v.x) / Math.max(dt, 1e-3); v.vz = (p.z - v.z) / Math.max(dt, 1e-3);
    v.x += (p.x - v.x) * k; v.z += (p.z - v.z) * k;
    const [ddx, ddz] = DIRS[v.dir], th = Math.atan2(ddx, ddz), df = Math.atan2(Math.sin(th - v.h), Math.cos(th - v.h));
    v.h += df * Math.min(1, dt * 5); v.steer = clamp(df * 0.6, -0.5, 0.5);
    v.brake = tgt < v.sp - 0.5;
    v.root.position.set(v.x, 0, v.z); v.root.rotation.y = v.h;
    for (const w of v.c.wheels) { w.spin.rotation.x += v.sp / 0.36 * dt; if (w.front) w.steer.rotation.y = v.steer; }
  }
}
function spawnParked(n) {
  for (let k = 0; k < n; k++) {
    const i = Math.floor(Math.random() * (G.N + 1)), j = Math.floor(Math.random() * (G.N + 1)), d = validDir(i, j, Math.floor(Math.random() * 4));
    const [dx, dz] = DIRS[d], s = 18 + Math.random() * (G.P - 36);
    const x = G.xs(i) + dx * s + dz * 7.1, z = G.xs(j) + dz * s - dx * 7.1;
    const type = ["sedan", "suv", "sedan", "sports"][Math.floor(Math.random() * 4)];
    const v = makeVehicle(type, CAR_COLORS[Math.floor(Math.random() * CAR_COLORS.length)], x, z, Math.atan2(dx, dz), "parked"); v.lightsOn = false;
  }
}
