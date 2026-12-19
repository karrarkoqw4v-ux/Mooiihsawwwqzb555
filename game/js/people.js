"use strict";
/* ===== الشخصيات البشرية ثلاثية الأبعاد (قابلة للتخصيص) والسكان ===== */
const SKINS = ["#f1c9a5", "#e0ac84", "#c68b63", "#a56b45", "#7a4a2d", "#553320"];
const HAIRS = ["#0d0b0a", "#2b1b12", "#5a3a22", "#8b6b3a", "#b9b2a8", "#a8342a"];
const DEFAULT_CHAR = {
  height: 1.75, build: 1, skin: 2, hair: "short", hairColor: "#2b1b12", eye: "#3a2a1a", beard: "none",
  face: "neutral", shirt: "#2f6db5", shirtType: "tee", pants: "#2b2f3a", shoes: "#151515", nose: 1, jaw: 1,
};
const HAIR_STYLES = { short: "قصير", long: "طويل", buzz: "حلاقة خفيفة", bald: "أصلع", bun: "كعكة", curly: "مجعد" };

function limb(parent, name, radius, length, material, x, y, z, s) {
  const pivot = new B.TransformNode(name, s); pivot.parent = parent; pivot.position.set(x, y, z);
  const m = B.MeshBuilder.CreateCapsule(name + "m", { radius, height: length, tessellation: 8, subdivisions: 1 }, s);
  m.parent = pivot; m.position.y = -length / 2 + radius * 0.6; m.material = material; m.isPickable = false;
  return { pivot, mesh: m };
}

/* يبني إنساناً كاملاً: opts = خيارات الشخصية، lod=1 للتفاصيل الكاملة */
function buildHuman(opts, lod = 1) {
  const s = G.scene, o = Object.assign({}, DEFAULT_CHAR, opts);
  const root = new B.TransformNode("human", s);
  const body = new B.TransformNode("body", s); body.parent = root; body.rotation.y = Math.PI;   // الوجه نحو +z
  const skin = mat(SKINS[o.skin], { spec: 0.18, pow: 24 });
  const shirt = mat(o.shirt, { spec: 0.05 }), pants = mat(o.pants, { spec: 0.05 }), shoes = mat(o.shoes, { spec: 0.25 });
  const hairM = mat(o.hairColor, { spec: 0.3, pow: 20 });
  const meshes = [], statics = [];
  const reg = m => { meshes.push(m); m.isPickable = false; return m; };
  const st = m => { statics.push(m); return m; };
  const bw = o.build, S = o.height / 1.75;
  body.scaling.set(S * bw, S, S * bw);
  // أرجل
  const legL = limb(body, "legL", 0.095, 0.92, pants, -0.1, 0.92, 0, s), legR = limb(body, "legR", 0.095, 0.92, pants, 0.1, 0.92, 0, s);
  for (const l of [legL, legR]) {
    reg(l.mesh); const sh = reg(B.MeshBuilder.CreateBox("shoe", { width: 0.13, height: 0.09, depth: 0.28 }, s));
    sh.parent = l.pivot; sh.position.set(0, -0.88, -0.05); sh.material = shoes;
  }
  // جذع
  const torso = reg(B.MeshBuilder.CreateCapsule("torso", { radius: 0.17, height: 0.62, tessellation: 10, subdivisions: 1 }, s));
  torso.parent = body; torso.position.y = 1.2; torso.scaling.set(1.15, 1, 0.68); torso.material = shirt;
  const hips = reg(B.MeshBuilder.CreateBox("hips", { width: 0.34, height: 0.22, depth: 0.2 }, s)); hips.parent = body; hips.position.y = 0.95; hips.material = pants;
  if (o.shirtType === "jacket") {
    const zip = reg(B.MeshBuilder.CreateBox("zip", { width: 0.02, height: 0.55, depth: 0.01 }, s)); zip.parent = body; zip.position.set(0, 1.22, -0.118); zip.material = mat("#d0d0d0", { spec: 0.6 });
  }
  // أذرع
  const sleeveLong = o.shirtType !== "tee";
  const armMat = shirt;
  const armL = limb(body, "armL", 0.052, 0.62, armMat, -0.25, 1.46, 0, s), armR = limb(body, "armR", 0.052, 0.62, armMat, 0.25, 1.46, 0, s);
  for (const a of [armL, armR]) {
    reg(a.mesh);
    const hand = reg(B.MeshBuilder.CreateSphere("hand", { diameter: 0.1, segments: 6 }, s)); hand.parent = a.pivot; hand.position.y = -0.55; hand.material = skin;
    if (!sleeveLong) { const fore = reg(B.MeshBuilder.CreateCapsule("fore", { radius: 0.045, height: 0.3, tessellation: 8, subdivisions: 1 }, s)); fore.parent = a.pivot; fore.position.y = -0.4; fore.material = skin; }
  }
  // رقبة ورأس
  const neck = reg(B.MeshBuilder.CreateCylinder("neck", { height: 0.1, diameter: 0.1, tessellation: 8 }, s)); neck.parent = body; neck.position.y = 1.55; neck.material = skin;
  const head = new B.TransformNode("head", s); head.parent = body; head.position.y = 1.67;
  const skull = reg(B.MeshBuilder.CreateSphere("skull", { diameter: 0.22, segments: lod ? 14 : 8 }, s)); skull.parent = head; skull.scaling.set(0.92 * o.jaw, 1.15, 1.02); skull.material = skin;
  const jaw = reg(B.MeshBuilder.CreateSphere("jaw", { diameter: 0.17, segments: 8 }, s)); jaw.parent = head; jaw.position.set(0, -0.07, -0.02); jaw.scaling.set(0.95 * o.jaw, 0.85, 0.9); jaw.material = skin;
  const eyeW = mat("#f5f5f5", { spec: 0.4 }), iris = mat(o.eye, { spec: 0.6 }), dark = mat("#111111");
  for (const sx of [-1, 1]) {
    const eye = reg(B.MeshBuilder.CreateSphere("eye", { diameter: 0.036, segments: 8 }, s)); eye.parent = head; eye.position.set(sx * 0.04, 0.02, -0.095); eye.material = eyeW;
    const ir = reg(B.MeshBuilder.CreateSphere("iris", { diameter: 0.02, segments: 6 }, s)); ir.parent = head; ir.position.set(sx * 0.04, 0.02, -0.112); ir.material = iris;
    const pu = reg(B.MeshBuilder.CreateSphere("pupil", { diameter: 0.009, segments: 4 }, s)); pu.parent = head; pu.position.set(sx * 0.04, 0.02, -0.119); pu.material = dark;
    if (lod) { const ear = reg(B.MeshBuilder.CreateSphere("ear", { diameter: 0.05, segments: 6 }, s)); ear.parent = head; ear.position.set(sx * 0.098, -0.005, 0); ear.scaling.set(0.4, 1, 0.7); ear.material = skin; }
  }
  head._brows = [];
  for (const sx of [-1, 1]) {
    const br = reg(B.MeshBuilder.CreateBox("brow", { width: 0.05, height: 0.01, depth: 0.012 }, s)); br.parent = head; br.position.set(sx * 0.04, 0.054, -0.1); br.material = hairM; head._brows.push(br);
  }
  const nose = reg(B.MeshBuilder.CreateSphere("nose", { diameter: 0.035, segments: 6 }, s)); nose.parent = head; nose.position.set(0, -0.012, -0.108); nose.scaling.set(0.8, 1.1, 1.2 * o.nose); nose.material = skin;
  const mouth = reg(B.MeshBuilder.CreateBox("mouth", { width: 0.05, height: 0.008, depth: 0.01 }, s)); mouth.parent = head; mouth.position.set(0, -0.056, -0.098); mouth.material = mat("#7a2f2f");
  head._mouth = mouth;
  setFace({ head }, o.face);
  // شعر
  const hs = o.hair;
  if (hs !== "bald") {
    const cap = reg(B.MeshBuilder.CreateSphere("hair", { diameter: hs === "buzz" ? 0.228 : 0.235, segments: 12, slice: hs === "curly" ? 0.62 : 0.55 }, s));
    cap.parent = head; cap.position.y = hs === "buzz" ? 0.006 : 0.012; cap.scaling.set(0.93, 1.15, 1.04); cap.material = hairM;
    if (hs === "long") { const back = reg(B.MeshBuilder.CreateBox("hb", { width: 0.2, height: 0.3, depth: 0.07 }, s)); back.parent = head; back.position.set(0, -0.09, 0.085); back.material = hairM; for (const sx of [-1, 1]) { const sd = reg(B.MeshBuilder.CreateBox("hs", { width: 0.03, height: 0.24, depth: 0.1 }, s)); sd.parent = head; sd.position.set(sx * 0.1, -0.06, 0.03); sd.material = hairM; } }
    if (hs === "bun") { const bn = reg(B.MeshBuilder.CreateSphere("bun", { diameter: 0.09, segments: 8 }, s)); bn.parent = head; bn.position.set(0, 0.13, 0.04); bn.material = hairM; }
    if (hs === "curly") for (let i = 0; i < 9; i++) { const a = i / 9 * 6.28; const cl = reg(B.MeshBuilder.CreateSphere("cl", { diameter: 0.07, segments: 5 }, s)); cl.parent = head; cl.position.set(Math.cos(a) * 0.09, 0.09 + Math.sin(i * 2) * 0.02, Math.sin(a) * 0.09); cl.material = hairM; }
  }
  if (o.beard !== "none") {
    const bm = reg(B.MeshBuilder.CreateSphere("beard", { diameter: 0.17, segments: 10, slice: 0.5 }, s)); bm.parent = head; bm.rotation.x = Math.PI; bm.position.set(0, -0.03, -0.015);
    bm.scaling.set(0.97 * o.jaw, o.beard === "full" ? 0.9 : 0.55, 1.0); bm.material = hairM;
  }
  let torsoRef = torso;
  if (lod === 0) {                      // دمج الأجزاء الثابتة لتقليل عدد الأجسام
    const grp = meshes.filter(m => m.parent === head || m.parent === body), rest = meshes.filter(m => !grp.includes(m));
    const merged = B.Mesh.MergeMeshes(grp, true, true, undefined, false, true);
    merged.parent = root; merged.isPickable = false; meshes.length = 0; meshes.push(...rest, merged); torsoRef = { rotation: { y: 0 } };
  }
  const h = { root, body, head, legL, legR, armL, armR, torso: torsoRef, meshes, o, phase: Math.random() * 6, mats: { skin, shirt, pants, shoes, hairM } };
  meshes.forEach(m => { m.receiveShadows = true; G.sg.addShadowCaster(m); });
  return h;
}

function setFace(h, f) {
  const head = h.head; if (!head._mouth) return;
  const m = head._mouth, [bl, br] = head._brows;
  m.scaling.set(1, 1, 1); m.rotation.z = 0; m.position.y = -0.056; bl.rotation.z = br.rotation.z = 0; bl.position.y = br.position.y = 0.054;
  if (f === "smile") { m.scaling.set(1.35, 2.2, 1); m.position.y = -0.052; }
  else if (f === "angry") { bl.rotation.z = -0.5; br.rotation.z = 0.5; bl.position.y = br.position.y = 0.05; m.scaling.set(0.8, 1.4, 1); }
  else if (f === "sad") { bl.rotation.z = 0.35; br.rotation.z = -0.35; m.scaling.set(0.7, 1.4, 1); m.position.y = -0.06; }
}

function applyChar(h, o) {          // يعيد بناء الشخصية بالخيارات الجديدة
  const parent = h.root.parent, pos = h.root.position.clone(), rot = h.root.rotation.y;
  disposeHuman(h);
  const n = buildHuman(o, 1); n.root.position.copyFrom(pos); n.root.rotation.y = rot; return n;
}
function disposeHuman(h) { h.meshes.forEach(m => { G.sg.removeShadowCaster(m); m.dispose(); }); h.root.getChildMeshes().forEach(m => m.dispose()); h.root.dispose(false, false); }

/* حركة المشي والوقوف */
function animateHuman(h, dt, speed, sit) {
  h.phase += dt * (3 + speed * 1.2);
  const amp = clamp(speed / 3, 0, 1.2), sw = Math.sin(h.phase) * 0.9 * amp;
  h.legL.pivot.rotation.x = sw; h.legR.pivot.rotation.x = -sw;
  h.armL.pivot.rotation.x = -sw * 0.8; h.armR.pivot.rotation.x = sw * 0.8;
  h.body.position.y = Math.abs(Math.sin(h.phase)) * 0.035 * amp;
  h.torso.rotation.y = Math.sin(h.phase) * 0.06 * amp;
  if (speed < 0.1) { h.armL.pivot.rotation.z = 0.06 + Math.sin(G.clock * 1.6 + h.phase) * 0.01; h.armR.pivot.rotation.z = -0.06; h.body.position.y = Math.sin(G.clock * 1.5 + h.phase) * 0.004; }
  else { h.armL.pivot.rotation.z = 0.06; h.armR.pivot.rotation.z = -0.06; }
  if (sit != null) { h.legL.pivot.rotation.x = h.legR.pivot.rotation.x = -1.45; h.armL.pivot.rotation.x = h.armR.pivot.rotation.x = -0.9; }
}

/* ===== السكان (مشاة) ===== */
const NPC_LINES = [
  "هلا والله! الجو اليوم حلو.", "تعرف وين أقرب مطعم؟", "الشوارع مزدحمة اليوم.", "الله يعطيك العافية.", "شفت الحادث اللي صار قبل شوية؟",
  "أدور على شغل... تعرف أحد يحتاج مساعدة؟", "لا تسوق بسرعة، الشرطة بالمنطقة!", "سمعت أكو عاصفة جاية الليلة.", "المحلات تسكر متأخر هنا.", "أحب هذي المدينة بالليل."
];
function randomChar(r) {
  const hairs = Object.keys(HAIR_STYLES), shirts = ["#d94f4f", "#3b82c4", "#e0b43c", "#3aa66a", "#8a58b5", "#e8e8e8", "#2b2b2b", "#e07a2f", "#5b6b7a"], pants = ["#2b2f3a", "#3a3f4a", "#4a3b2b", "#1f2a44", "#5a5a5a"];
  const f = r < 0.5;
  return {
    height: 1.58 + Math.random() * 0.34, build: 0.9 + Math.random() * 0.3, skin: Math.floor(Math.random() * 5),
    hair: hairs[Math.floor(Math.random() * hairs.length)], hairColor: HAIRS[Math.floor(Math.random() * HAIRS.length)],
    eye: ["#3a2a1a", "#2a4a6a", "#2a5a3a", "#4a3a1a"][Math.floor(Math.random() * 4)], beard: Math.random() < 0.3 ? (Math.random() < 0.5 ? "short" : "full") : "none",
    face: ["neutral", "neutral", "smile", "sad"][Math.floor(Math.random() * 4)], shirt: shirts[Math.floor(Math.random() * shirts.length)],
    shirtType: ["tee", "long", "jacket"][Math.floor(Math.random() * 3)], pants: pants[Math.floor(Math.random() * pants.length)], shoes: "#1a1a1a",
    nose: 0.8 + Math.random() * 0.6, jaw: 0.9 + Math.random() * 0.2,
  };
}

G.npcs = [];
function spawnNPCs(n) {
  const N = G.N;
  for (let k = 0; k < n; k++) {
    const opts = randomChar(Math.random());
    const h = buildHuman(opts, 0);
    const npc = { h, i: Math.floor(Math.random() * (N + 1)), j: Math.floor(Math.random() * (N + 1)), dir: Math.floor(Math.random() * 4), s: Math.random() * G.P, side: Math.random() < 0.5 ? 1 : -1, speed: 1.3 + Math.random() * 0.6, wait: 0, idle: 0, active: true, line: NPC_LINES[Math.floor(Math.random() * NPC_LINES.length)], giver: false };
    // يبدأ على حافة صالحة
    npc.dir = validDir(npc.i, npc.j, npc.dir);
    setNpcPos(npc); h.root.setEnabled(true);
    G.npcs.push(npc);
  }
}
const DIRS = [[1, 0], [-1, 0], [0, 1], [0, -1]];
function dirOK(i, j, d) { const ni = i + DIRS[d][0], nj = j + DIRS[d][1]; return ni >= 0 && ni <= G.N && nj >= 0 && nj <= G.N; }
function validDir(i, j, d) {
  for (let t = 0; t < 4; t++) { const dd = (d + t) % 4, ni = i + DIRS[dd][0], nj = j + DIRS[dd][1]; if (ni >= 0 && ni <= G.N && nj >= 0 && nj <= G.N) return dd; }
  return 0;
}
function npcTarget(n) {
  const [dx, dz] = DIRS[n.dir], x0 = G.xs(n.i), z0 = G.xs(n.j);
  const off = G.W / 2 + 2;          // الرصيف
  const rx = dz * n.side, rz = -dx * n.side;
  return new V3(x0 + dx * n.s + rx * off, 0, z0 + dz * n.s + rz * off);
}
function setNpcPos(n) {
  const p = npcTarget(n), [dx, dz] = DIRS[n.dir];
  n.h.root.position.copyFrom(p); n.h.root.rotation.y = Math.atan2(dx, dz);
}
function updateNPCs(dt) {
  const f = G.focus;
  for (const n of G.npcs) {
    const root = n.h.root, d2 = (root.position.x - f.x) ** 2 + (root.position.z - f.z) ** 2;
    const night = G.nightF > 0.6 && n.hideAtNight;
    const act = d2 < 110 * 110 && !G.inside && !night;
    if (act !== n.active) { n.active = act; root.setEnabled(act); }
    if (!act) { n.s += dt * 0; continue; }
    if (n.talking > 0) { n.talking -= dt; const dx = f.x - root.position.x, dz = f.z - root.position.z; root.rotation.y = Math.atan2(dx, dz); animateHuman(n.h, dt, 0); continue; }
    if (n.idle > 0) { n.idle -= dt; animateHuman(n.h, dt, 0); continue; }
    // الانتظار عند الإشارة قبل العبور
    const approach = G.P - n.s;
    if (approach < 14 && approach > 8) {
      const [dx] = DIRS[n.dir]; const perpAxis = dx ? "z" : "x";
      const st = G.lightState(n.i + DIRS[n.dir][0], n.j + DIRS[n.dir][1], perpAxis);
      if (st !== "r") { animateHuman(n.h, dt, 0); continue; }
    }
    n.s += n.speed * dt;
    if (n.s >= G.P) {            // عند التقاطع
      n.i += DIRS[n.dir][0]; n.j += DIRS[n.dir][1]; n.s = 0;
      const opts = [0, 1, 2, 3].filter(d => dirOK(n.i, n.j, d) && (d ^ 1) !== n.dir);
      n.dir = opts.length ? (opts.includes(n.dir) && Math.random() < 0.6 ? n.dir : opts[Math.floor(Math.random() * opts.length)]) : (n.dir ^ 1);
      n.side = Math.random() < 0.5 ? 1 : -1;
      if (Math.random() < 0.25) n.idle = 2 + Math.random() * 4;
    }
    const p = npcTarget(n);
    root.position.x += (p.x - root.position.x) * Math.min(1, dt * 5); root.position.z += (p.z - root.position.z) * Math.min(1, dt * 5);
    const [dx, dz] = DIRS[n.dir]; let ry = Math.atan2(dx, dz), cur = root.rotation.y, df = Math.atan2(Math.sin(ry - cur), Math.cos(ry - cur));
    root.rotation.y = cur + df * Math.min(1, dt * 6);
    animateHuman(n.h, dt, n.speed * 2);
  }
}
