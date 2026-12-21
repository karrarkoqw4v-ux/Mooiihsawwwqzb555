"use strict";
/* ===== المدينة المفتوحة: العالم والإضاءة والطقس ===== */
const B = BABYLON, V3 = B.Vector3, C3 = B.Color3;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const lerp = (a, b, t) => a + (b - a) * t;
const smooth = (a, b, x) => { const t = clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
function rng(seed) { let a = seed >>> 0; return () => { a = (a + 0x6D2B79F5) | 0; let t = Math.imul(a ^ (a >>> 15), 1 | a); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }
const hex = c => C3.FromHexString(c);

const G = {
  P: 84, W: 16, SW: 4, N: 10, Z: 60,   // الشوارع والكتل
  time: 9, day: 1, weather: "clear", weatherT: 0, season: 0,
  clock: 0, money: 500, colliders: [], props: [], blocks: [], bmeshes: {},
  inside: null, editing: false, mission: null,
  nightF: 0, wet: 0, rainI: 0, owned: ["sedan"], carColor: "#c0392b",
};
G.xs = i => (i - G.N / 2) * G.P;       // إحداثي الشارع i
G.half = G.N / 2 * G.P;                 // نصف العالم
G.bc = b => (b + 0.5 - G.N / 2) * G.P;  // مركز الكتلة

const matCache = {};
function mat(color, o = {}) {
  const k = color + JSON.stringify(o);
  if (matCache[k]) return matCache[k];
  const m = new B.StandardMaterial("m" + k, G.scene);
  m.diffuseColor = hex(color);
  m.specularColor = new C3(o.spec ?? 0.12, o.spec ?? 0.12, o.spec ?? 0.12);
  m.specularPower = o.pow ?? 32;
  if (o.emi) m.emissiveColor = hex(o.emi);
  if (o.alpha != null) m.alpha = o.alpha;
  matCache[k] = m;
  return m;
}
function shadowCast(m) { G.sg.addShadowCaster(m); }

/* ---------- المحرك والمشهد ---------- */
function initScene() {
  G.canvas = document.getElementById("c");
  G.engine = new B.Engine(G.canvas, true, { stencil: false, antialias: true, preserveDrawingBuffer: false });
  const scene = G.scene = new B.Scene(G.engine);
  scene.clearColor = new B.Color4(0.5, 0.7, 0.9, 1);
  scene.fogMode = B.Scene.FOGMODE_EXP2; scene.fogDensity = 0.0012;
  G.cam = new B.FreeCamera("cam", new V3(0, 5, -10), scene);
  G.cam.minZ = 0.3; G.cam.maxZ = 2600; G.cam.fov = 0.95;
  G.hemi = new B.HemisphericLight("hemi", new V3(0, 1, 0), scene);
  G.hemi.groundColor = new C3(0.5, 0.48, 0.44);
  G.sun = new B.DirectionalLight("sun", new V3(-0.4, -1, -0.3), scene);
  G.sun.autoUpdateExtends = false;
  G.sun.orthoLeft = -110; G.sun.orthoRight = 110; G.sun.orthoTop = 110; G.sun.orthoBottom = -110;
  G.sun.shadowMinZ = 1; G.sun.shadowMaxZ = 600;
  const sg = G.sg = new B.ShadowGenerator(2048, G.sun);
  sg.usePercentageCloserFiltering = true; sg.filteringQuality = B.ShadowGenerator.QUALITY_LOW; sg.bias = 0.0015; sg.normalBias = 0.02;
  G.glow = new B.GlowLayer("glow", scene, { mainTextureSamples: 1, blurKernelSize: 24 });
  G.glow.intensity = 0.55;
  const pipe = G.pipe = new B.DefaultRenderingPipeline("pipe", true, scene, [G.cam]);
  pipe.fxaaEnabled = true;
  pipe.bloomEnabled = true; pipe.bloomThreshold = 0.85; pipe.bloomWeight = 0.25; pipe.bloomKernel = 48;
  pipe.imageProcessingEnabled = true;
  pipe.imageProcessing.toneMappingEnabled = true;
  pipe.imageProcessing.toneMappingType = B.ImageProcessingConfiguration.TONEMAPPING_ACES;
  pipe.imageProcessing.exposure = 1.15; pipe.imageProcessing.contrast = 1.0;
  pipe.imageProcessing.vignetteEnabled = true; pipe.imageProcessing.vignetteWeight = 1.6;
  pipe.imageProcessing.vignetteColor = new B.Color4(0, 0, 0, 0);
}

/* ---------- السماء ---------- */
function initSky() {
  const scene = G.scene;
  G.skyTex = new B.DynamicTexture("skyT", { width: 512, height: 256 }, scene, false);
  const sm = new B.StandardMaterial("skyM", scene);
  sm.backFaceCulling = false; sm.disableLighting = true; sm.fogEnabled = false;
  sm.emissiveTexture = G.skyTex; sm.diffuseColor = C3.Black(); sm.specularColor = C3.Black();
  G.sky = B.MeshBuilder.CreateSphere("sky", { diameter: 2000, segments: 24 }, scene);
  G.sky.material = sm; G.sky.infiniteDistance = true; G.sky.isPickable = false;
  const sunM = new B.StandardMaterial("sunM", scene); sunM.disableLighting = true; sunM.emissiveColor = new C3(1, 0.93, 0.7); sunM.fogEnabled = false;
  G.sunMesh = B.MeshBuilder.CreateSphere("sunD", { diameter: 90, segments: 12 }, scene);
  G.sunMesh.material = sunM; G.sunMesh.infiniteDistance = true; G.sunMesh.isPickable = false;
  const moonM = new B.StandardMaterial("moonM", scene); moonM.disableLighting = true; moonM.emissiveColor = new C3(0.75, 0.8, 0.9); moonM.fogEnabled = false;
  G.moonMesh = B.MeshBuilder.CreateSphere("moonD", { diameter: 60, segments: 12 }, scene);
  G.moonMesh.material = moonM; G.moonMesh.infiniteDistance = true; G.moonMesh.isPickable = false;
  // غيوم
  const ct = new B.DynamicTexture("cloudT", { width: 512, height: 512 }, scene, true);
  const cx = ct.getContext(); const r = rng(7);
  cx.clearRect(0, 0, 512, 512);
  for (let i = 0; i < 160; i++) {
    const x = r() * 512, y = r() * 512, rad = 20 + r() * 60;
    for (const ox of [-512, 0, 512]) for (const oy of [-512, 0, 512]) {
      const g = cx.createRadialGradient(x + ox, y + oy, 0, x + ox, y + oy, rad);
      g.addColorStop(0, "rgba(255,255,255,0.22)"); g.addColorStop(1, "rgba(255,255,255,0)");
      cx.fillStyle = g; cx.fillRect(x + ox - rad, y + oy - rad, rad * 2, rad * 2);
    }
  }
  ct.update(); ct.hasAlpha = true;
  const cm = new B.StandardMaterial("cloudM", scene);
  cm.diffuseTexture = ct; cm.diffuseTexture.hasAlpha = true; cm.useAlphaFromDiffuseTexture = true;
  cm.disableLighting = true; cm.emissiveColor = new C3(1, 1, 1); cm.backFaceCulling = false; cm.fogEnabled = false; cm.alpha = 0.9;
  ct.uScale = ct.vScale = 5;
  G.cloudTex = ct; G.cloudMat = cm;
  G.clouds = B.MeshBuilder.CreateGround("clouds", { width: 4000, height: 4000 }, scene);
  G.clouds.position.y = 420; G.clouds.material = cm; G.clouds.isPickable = false;
}
let skyAcc = 99;
function drawSky(top, hor, starA) {
  const ctx = G.skyTex.getContext();
  const g = ctx.createLinearGradient(0, 0, 0, 256);
  g.addColorStop(0, top); g.addColorStop(0.5, hor); g.addColorStop(1, hor);
  ctx.fillStyle = g; ctx.fillRect(0, 0, 512, 256);
  if (starA > 0.02) {
    const r = rng(99); ctx.fillStyle = `rgba(255,255,255,${starA})`;
    for (let i = 0; i < 380; i++) { const x = r() * 512, y = r() * 110, s = r() < 0.1 ? 2 : 1; ctx.fillRect(x, y, s, s); }
  }
  G.skyTex.update();
}
const col = (h, k = 1) => { const c = hex(h); return new C3(c.r * k, c.g * k, c.b * k); };
const mix3 = (a, b, t) => new C3(lerp(a.r, b.r, t), lerp(a.g, b.g, t), lerp(a.b, b.b, t));
const toCss = c => `rgb(${Math.round(clamp(c.r, 0, 1) * 255)},${Math.round(clamp(c.g, 0, 1) * 255)},${Math.round(clamp(c.b, 0, 1) * 255)})`;

/* ---------- الوقت والطقس ---------- */
const WEATHERS = ["clear", "cloudy", "rain", "fog", "storm"];
const W_AR = { clear: "صافٍ", cloudy: "غائم", rain: "مطر", fog: "ضباب", storm: "عاصفة" };
const W = {
  clear: { cloud: 0.15, fog: 0.0011, rain: 0, gray: 0 },
  cloudy: { cloud: 0.7, fog: 0.0018, rain: 0, gray: 0.45 },
  rain: { cloud: 0.95, fog: 0.0035, rain: 0.6, gray: 0.7 },
  fog: { cloud: 0.6, fog: 0.011, rain: 0, gray: 0.6 },
  storm: { cloud: 1, fog: 0.005, rain: 1, gray: 0.85 },
};
G.wc = { cloud: 0.15, fog: 0.0011, rain: 0, gray: 0 };  // القيم الحالية بعد الانتقال التدريجي

function initWeather() {
  const scene = G.scene;
  const t = new B.DynamicTexture("rainT", { width: 16, height: 64 }, scene, true);
  const c = t.getContext(); const g = c.createLinearGradient(0, 0, 0, 64);
  g.addColorStop(0, "rgba(220,230,255,0)"); g.addColorStop(1, "rgba(220,230,255,0.9)");
  c.fillStyle = g; c.fillRect(6, 0, 3, 64); t.update(); t.hasAlpha = true;
  G.rainNode = new B.TransformNode("rainN", scene);
  const ps = G.rain = new B.ParticleSystem("rain", 5000, scene);
  ps.particleTexture = t; ps.emitter = G.rainNode;
  ps.minEmitBox = new V3(-28, 18, -28); ps.maxEmitBox = new V3(28, 20, 28);
  ps.direction1 = new V3(-0.15, -1, 0.05); ps.direction2 = new V3(0.15, -1, -0.05);
  ps.minEmitPower = 28; ps.maxEmitPower = 36; ps.minLifeTime = 0.6; ps.maxLifeTime = 0.8;
  ps.minSize = 0.12; ps.maxSize = 0.2; ps.minScaleY = 5; ps.maxScaleY = 7;
  ps.emitRate = 0; ps.blendMode = B.ParticleSystem.BLENDMODE_STANDARD; ps.gravity = new V3(0, -9, 0);
  ps.color1 = new B.Color4(1, 1, 1, 0.55); ps.color2 = new B.Color4(0.8, 0.85, 1, 0.45); ps.colorDead = new B.Color4(1, 1, 1, 0);
  ps.start();
  G.nextWeather = 90 + Math.random() * 90;
}
function setWeather(w) { G.weather = w; G.nextWeather = 100 + Math.random() * 120; toast("الطقس: " + W_AR[w]); }

let flash = 0, flashAcc = 4;
function updateTime(dt) {
  G.clock += dt;
  G.time += dt / 60;                      // ساعة لعبة كل دقيقة حقيقية
  if (G.time >= 24) {
    G.time -= 24; G.day++;
    if (G.day % 3 === 0) { G.season = (G.season + 1) % 4; applySeason(); toast("تغيّر الفصل: " + ["الربيع", "الصيف", "الخريف", "الشتاء"][G.season]); }
  }
  // انتقال الطقس
  G.nextWeather -= dt;
  if (G.nextWeather <= 0) {
    const pool = G.season === 3 ? ["clear", "cloudy", "rain", "fog", "storm", "rain"] : G.season === 1 ? ["clear", "clear", "clear", "cloudy", "fog"] : ["clear", "cloudy", "rain", "fog", "clear", "storm"];
    setWeather(pool[Math.floor(Math.random() * pool.length)]);
  }
  const tw = W[G.weather], k = Math.min(1, dt * 0.35);
  for (const key of ["cloud", "fog", "rain", "gray"]) G.wc[key] += (tw[key] - G.wc[key]) * k;
  G.rainI = G.wc.rain;
  G.wet += ((G.wc.rain > 0.2 ? 1 : 0) - G.wet) * Math.min(1, dt * (G.wc.rain > 0.2 ? 0.2 : 0.02));

  const a = (G.time - 6) / 12 * Math.PI;
  const e = Math.sin(a);                                     // ارتفاع الشمس
  const toSun = new V3(Math.cos(a), e, 0.35).normalize();
  const gray = G.wc.gray, cl = G.wc.cloud;
  const sunI = clamp(e * 3, 0, 1) * (1.7 - cl * 1.0);
  const moonI = clamp(-e * 3, 0, 1) * 0.55;
  const useSun = e >= -0.02;
  const dir = useSun ? toSun.scale(-1) : toSun;              // القمر يقابل الشمس
  G.sun.direction = dir.clone();
  G.sun.intensity = useSun ? sunI : moonI;
  G.sun.diffuse = useSun ? mix3(new C3(1, 0.62, 0.35), new C3(1, 0.96, 0.9), smooth(0.05, 0.5, e)) : new C3(0.55, 0.65, 1);
  G.sun.specular = G.sun.diffuse;
  const dayW = smooth(-0.05, 0.4, e);
  G.hemi.intensity = lerp(0.34, 0.95, dayW) * (1 - gray * 0.2);
  G.hemi.diffuse = mix3(new C3(0.5, 0.58, 0.9), new C3(1, 1, 1), dayW);
  G.scene.ambientColor = new C3(0.22, 0.22, 0.24).scale(dayW);
  G.nightF = 1 - smooth(-0.12, 0.12, e);

  // ألوان السماء
  let top, hor;
  const topD = col("#3f86dc"), horD = col("#b9d4ee"), topS = col("#3a4f8a"), horS = col("#ff9a58"), topN = col("#04060f"), horN = col("#0f1830");
  if (e > 0.3) { top = topD; hor = horD; }
  else if (e > 0) { const t = e / 0.3; top = mix3(topS, topD, t); hor = mix3(horS, horD, t); }
  else { const t = smooth(-0.25, 0, e); top = mix3(topN, topS, t); hor = mix3(horN, horS, t * 0.8); }
  const grayC = mix3(new C3(0.45, 0.47, 0.5), new C3(0.08, 0.09, 0.12), G.nightF);
  top = mix3(top, grayC, gray); hor = mix3(hor, mix3(new C3(0.62, 0.64, 0.67), new C3(0.1, 0.11, 0.14), G.nightF), gray);
  G.scene.clearColor = new B.Color4(hor.r, hor.g, hor.b, 1);
  G.scene.fogColor = hor;
  G.scene.fogDensity = G.inside ? 0 : G.wc.fog;
  skyAcc += dt;
  if (skyAcc > 1.2) { skyAcc = 0; drawSky(toCss(top), toCss(hor), G.nightF * (1 - cl) * 0.9); }
  G.sunMesh.position = toSun.scale(850); G.sunMesh.setEnabled(e > -0.1 && cl < 0.9);
  G.moonMesh.position = toSun.scale(-850); G.moonMesh.setEnabled(e < 0.1 && cl < 0.9);
  G.cloudMat.emissiveColor = mix3(new C3(1, 1, 1), new C3(0.08, 0.09, 0.13), G.nightF).scale(1 - gray * 0.55);
  G.cloudMat.alpha = clamp(cl * 1.1, 0, 1);
  G.cloudTex.uOffset += dt * 0.0006;
  G.clouds.position.x = G.cam.position.x; G.clouds.position.z = G.cam.position.z;

  // نهار/ليل: الأضواء
  const n = G.nightF;
  if (G.winMats) for (const m of G.winMats) m.emissiveColor = new C3(n * 0.95, n * 0.9, n * 0.75);
  if (G.lampMat) G.lampMat.emissiveColor = new C3(1, 0.85, 0.55).scale(clamp(n * 1.4, 0, 1));
  if (G.signMats) for (const m of G.signMats) m.emissiveColor = new C3(1, 1, 1).scale(0.25 + n * 0.75);
  G.glow.intensity = 0.25 + n * 0.5;
  // الشارع المبلل
  if (G.groundMat) {
    const w = G.wet; G.groundMat.specularColor = new C3(0.08 + w * 0.5, 0.08 + w * 0.5, 0.08 + w * 0.55); G.groundMat.specularPower = 24 + w * 90;
    const dk = 1 - w * 0.4; G.groundMat.diffuseColor = new C3(dk, dk, dk);
  }
  // المطر
  const rainOn = G.wc.rain > 0.05 && !G.inside;
  G.rain.emitRate = rainOn ? 3800 * G.wc.rain : 0;
  G.rainNode.position.copyFrom(G.cam.position);
  // البرق
  if (G.weather === "storm" && !G.inside) {
    flashAcc -= dt; if (flashAcc <= 0) { flash = 0.25; flashAcc = 4 + Math.random() * 9; sndThunder(); }
  }
  if (flash > 0) { flash -= dt; G.hemi.intensity += 1.6 * clamp(flash / 0.25, 0, 1) * (Math.random() > 0.4 ? 1 : 0.3); }
  // موضع الظل يتبع اللاعب
  const f = G.focus || G.cam.position;
  G.sun.position = new V3(f.x - dir.x * 220, f.y - dir.y * 220, f.z - dir.z * 220);
  G.pipe.imageProcessing.exposure = lerp(1.25, 1.0, dayW);
}

/* ---------- الفصول ---------- */
const SEASON_LEAF = ["#6fae4a", "#3e8a2e", "#d2832a", "#8a8f80"];
function applySeason() {
  if (!G.leafMat) return;
  G.leafMat.diffuseColor = hex(SEASON_LEAF[G.season]);
  if (G.grassMat) G.grassMat.diffuseColor = hex(["#4f9a3c", "#4a8a35", "#8a8a3c", "#a9afa0"][G.season]);
  if (G.trees) for (const t of G.trees) t.scaling.setAll(t._s * (G.season === 3 ? 0.65 : 1));
}

/* ---------- نسيج المباني ---------- */
const BSTYLES = [
  { wall: "#cfc7b6", win: ["#1f2d3d", "#3d5671"], glass: false },   // خرسانة بيج
  { wall: "#b8694e", win: ["#1b2530", "#34495e"], glass: false },   // طوب
  { wall: "#3f6f95", win: ["#2b4a66", "#9cc4e6"], glass: true },    // زجاج أزرق
  { wall: "#aeb2b8", win: ["#1f2a36", "#40566c"], glass: false },   // رمادي
  { wall: "#59606c", win: ["#172230", "#6b8cab"], glass: true },    // حديث داكن
];
function makeStyles() {
  const scene = G.scene; G.bmat = []; G.winMats = [];
  BSTYLES.forEach((s, si) => {
    const r = rng(100 + si);
    const mk = (emi) => {
      const t = new B.DynamicTexture("bt" + si + emi, { width: 512, height: 512 }, scene, true);
      const c = t.getContext(); const rr = rng(100 + si);       // نفس القناع للنسيجين
      c.fillStyle = emi ? "#000" : s.wall; c.fillRect(0, 0, 512, 512);
      if (!emi) { for (let i = 0; i < 2600; i++) { c.fillStyle = `rgba(${rr() < 0.5 ? "255,255,255" : "0,0,0"},${rr() * 0.07})`; c.fillRect(rr() * 512, rr() * 512, 2 + rr() * 5, 2 + rr() * 5); } }
      else for (let i = 0; i < 2600; i++) rr();
      for (let row = 0; row < 4; row++) for (let cc = 0; cc < 4; cc++) {
        const lit = rr() < 0.38, tint = rr();
        const m = s.glass ? 6 : 26, x = cc * 128 + m, y = row * 128 + (s.glass ? 6 : 22), w = 128 - m * 2, h = 128 - (s.glass ? 12 : 44);
        if (emi) { if (lit) { c.fillStyle = tint < 0.7 ? "#ffd896" : tint < 0.9 ? "#fff0cc" : "#bfe0ff"; c.fillRect(x, y, w, h); } }
        else {
          const g = c.createLinearGradient(0, y, 0, y + h);
          if (lit) { g.addColorStop(0, "#f3e2b0"); g.addColorStop(1, "#c9b27a"); } else { g.addColorStop(0, s.win[1]); g.addColorStop(1, s.win[0]); }
          c.fillStyle = g; c.fillRect(x, y, w, h);
          c.fillStyle = "rgba(0,0,0,.35)"; c.fillRect(x, y + h - 3, w, 3);
          if (!s.glass) { c.fillStyle = "rgba(255,255,255,.18)"; c.fillRect(x - 3, y - 4, w + 6, 4); }
        }
      }
      t.update(); t.anisotropicFilteringLevel = 4; return t;
    };
    const m = new B.StandardMaterial("bst" + si, scene);
    m.diffuseTexture = mk(false); m.emissiveTexture = mk(true); m.ambientColor = new C3(1, 1, 1);
    m.emissiveColor = C3.Black(); m.specularColor = new C3(s.glass ? 0.5 : 0.12, s.glass ? 0.5 : 0.12, s.glass ? 0.55 : 0.12); m.specularPower = s.glass ? 80 : 24;
    G.bmat.push(m); G.winMats.push(m);
  });
}

/* ---------- العناصر الأساسية ---------- */
function addCollider(x, z, w, d, h, tag) {
  const c = { minx: x - w / 2, maxx: x + w / 2, minz: z - d / 2, maxz: z + d / 2, h, tag };
  G.colliders.push(c); return c;
}
function keep(tag, m) { (G.bmeshes[tag] = G.bmeshes[tag] || []).push(m); return m; }
function finish(m, tag, cast = true, recv = true) {
  m.isPickable = false; m.receiveShadows = recv; if (cast) shadowCast(m); m.freezeWorldMatrix(); if (tag) keep(tag, m); return m;
}

function textPlane(text, w, h, bg, fg, tag) {
  const t = new B.DynamicTexture("tx" + text, { width: 512, height: Math.round(512 * h / w) }, G.scene, true);
  const c = t.getContext(); c.fillStyle = bg; c.fillRect(0, 0, 512, 512 * h / w);
  c.strokeStyle = fg; c.lineWidth = 8; c.strokeRect(6, 6, 500, 512 * h / w - 12);
  c.fillStyle = fg; c.font = "bold 70px Tahoma, Arial"; c.textAlign = "center"; c.textBaseline = "middle"; c.direction = "rtl";
  c.fillText(text, 256, 256 * h / w + 4); t.update();
  const m = new B.StandardMaterial("sg" + text, G.scene); m.diffuseTexture = t; m.emissiveTexture = t; m.emissiveColor = new C3(0.3, 0.3, 0.3);
  m.specularColor = C3.Black(); m.backFaceCulling = false;
  (G.signMats = G.signMats || []).push(m);
  return m;
}

const SHOP_TYPES = {
  food: { names: ["مطعم الرافدين", "شاورما بغداد", "مطعم دجلة", "كباب أبو علي"], color: "#b3261e", label: "مطعم" },
  clothes: { names: ["أزياء الفرات", "بوتيك النخيل", "ملابس الكرادة"], color: "#7b3fa0", label: "ملابس" },
  market: { names: ["بقالة السلام", "سوبرماركت الكرخ", "بقالة الأمل"], color: "#1f7a3d", label: "بقالة" },
  garage: { names: ["ورشة الأمل", "كراج المنصور"], color: "#c77d0a", label: "ورشة" },
};

function makeBuilding(x, z, w, d, h, style, tag, o = {}) {
  const s = G.scene;
  const nu = (ww) => Math.max(1, Math.round(ww / 16)), nv = Math.max(1, Math.round(h / 14.4));
  const uv = [new B.Vector4(0, 0, nu(w), nv), new B.Vector4(0, 0, nu(w), nv), new B.Vector4(0, 0, nu(d), nv), new B.Vector4(0, 0, nu(d), nv), new B.Vector4(0, 0, 1, 1), new B.Vector4(0, 0, 1, 1)];
  const m = B.MeshBuilder.CreateBox("bld", { width: w, depth: d, height: h, faceUV: uv }, s);
  m.position.set(x, h / 2, z); m.material = G.bmat[style];
  finish(m, tag);
  addCollider(x, z, w, d, h, tag);
  // سطح المبنى
  const rm = mat("#555a60", { spec: 0.05 });
  if (h > 30) {
    const ac = B.MeshBuilder.CreateBox("ac", { width: w * 0.3, depth: d * 0.3, height: 3 }, s);
    ac.position.set(x + w * 0.15, h + 1.5, z - d * 0.1); ac.material = rm; finish(ac, tag);
    if (h > 60) {
      const an = B.MeshBuilder.CreateCylinder("an", { height: 18, diameter: 0.5 }, s);
      an.position.set(x, h + 9, z); an.material = rm; finish(an, tag, false, false);
      const lt = B.MeshBuilder.CreateSphere("al", { diameter: 1.2, segments: 6 }, s);
      lt.position.set(x, h + 18, z); lt.material = mat("#ff2222", { emi: "#ff2222" }); finish(lt, tag, false, false);
    }
  } else {
    const ac = B.MeshBuilder.CreateBox("ac", { width: 3, depth: 3, height: 1.6 }, s);
    ac.position.set(x + w * 0.2, h + 0.8, z + d * 0.2); ac.material = rm; finish(ac, tag);
  }
  // مدخل المحل
  if (o.shop) {
    const st = SHOP_TYPES[o.shop], nm = st.names[Math.floor(o.rnd() * st.names.length)];
    const face = o.face;  // [nx,nz]
    const px = x + face[0] * (w / 2 + 0.05), pz = z + face[1] * (d / 2 + 0.05);
    const sign = B.MeshBuilder.CreatePlane("sign", { width: Math.min(w * 0.7, 16), height: 3 }, s);
    sign.material = textPlane(nm, 16, 3, st.color, "#ffffff");
    sign.position.set(px, 5.2, pz); sign.rotation.y = Math.atan2(-face[0], -face[1]); sign.isPickable = false; keep(tag, sign); sign.freezeWorldMatrix();
    const door = B.MeshBuilder.CreateBox("door", { width: face[0] ? 0.4 : 3, depth: face[1] ? 0.4 : 3, height: 3.4 }, s);
    door.position.set(px + face[0] * 0.1, 1.7, pz + face[1] * 0.1); door.material = mat("#3b2a1a", { emi: "#241a10" }); finish(door, tag, false, false);
    const awn = B.MeshBuilder.CreateBox("awn", { width: face[0] ? 2 : 8, depth: face[1] ? 2 : 8, height: 0.3 }, s);
    awn.position.set(px + face[0] * 1, 3.9, pz + face[1] * 1); awn.material = mat(st.color, { spec: 0.05 }); finish(awn, tag);
    const ent = { x: px + face[0] * 2.2, z: pz + face[1] * 2.2, type: o.shop, tag, name: nm };
    (G.entrances = G.entrances || []).push(ent);
    keep(tag, { dispose() { G.entrances = G.entrances.filter(e => e !== ent); } });
  }
}

function makeHouse(x, z, w, d, rnd, tag) {
  const s = G.scene, h = 5 + Math.floor(rnd() * 3);
  const wall = ["#e8dcc3", "#d9c9a8", "#f0e6d6", "#cdb892", "#e3d3d0"][Math.floor(rnd() * 5)];
  const b = B.MeshBuilder.CreateBox("house", { width: w, depth: d, height: h }, s);
  b.position.set(x, h / 2, z); b.material = mat(wall, { spec: 0.04 }); finish(b, tag);
  const rf = B.MeshBuilder.CreateCylinder("roof", { height: 2.4, diameterTop: 0.4, diameterBottom: Math.max(w, d) * 1.5, tessellation: 4 }, s);
  rf.rotation.y = Math.PI / 4; rf.scaling.set(w / Math.max(w, d), 1, d / Math.max(w, d)); rf.position.set(x, h + 1.2, z);
  rf.material = mat(["#8a3b2a", "#6d4c3d", "#555a60"][Math.floor(rnd() * 3)], { spec: 0.05 }); finish(rf, tag);
  // نوافذ وباب
  for (let i = 0; i < 2; i++) {
    const wn = B.MeshBuilder.CreateBox("win", { width: 1.6, height: 1.6, depth: 0.1 }, s);
    wn.position.set(x + (i ? 1 : -1) * w * 0.25, h * 0.55, z - d / 2 - 0.02); wn.material = mat("#27384a", { spec: 0.6, pow: 90 }); finish(wn, tag, false, false);
  }
  const dr = B.MeshBuilder.CreateBox("dr", { width: 1.4, height: 2.6, depth: 0.1 }, s);
  dr.position.set(x, 1.3, z - d / 2 - 0.02); dr.material = mat("#5a3b22"); finish(dr, tag, false, false);
  addCollider(x, z, w, d, h + 2, tag);
}

function makeTree(x, z, tag, rnd = Math.random) {
  const tr = G.treeTrunk.createInstance("t");
  const s = 0.8 + rnd() * 0.6; tr.position.set(x, 0, z); tr.scaling.set(s, s, s); finish(tr, tag, true, false);
  const lf = G.treeLeaf.createInstance("l");
  lf.position.set(x, 4.2 * s, z); lf.scaling.set(s, s * (0.9 + rnd() * 0.3), s); lf._s = s; finish(lf, tag, true, false);
  (G.trees = G.trees || []).push(lf);
  if (G.season === 3) lf.scaling.setAll(s * 0.65);
}

/* ---------- بناء الكتلة ---------- */
function defaultBlock(bi, bj) {
  const r = rng(bi * 131 + bj * 17 + 5);
  const dc = Math.hypot(bi - (G.N - 1) / 2, bj - (G.N - 1) / 2);
  let t = "mix";
  const q = r();
  if (dc < 1.8) t = q < 0.7 ? "tower" : "mix";
  else if (dc < 3.8) t = q < 0.15 ? "park" : q < 0.35 ? "tower" : q < 0.7 ? "mix" : "shop";
  else t = q < 0.25 ? "park" : q < 0.65 ? "res" : q < 0.9 ? "mix" : "empty";
  return { t, seed: Math.floor(r() * 1e6) };
}

function clearBlock(bi, bj) {
  const tag = bi + "," + bj;
  (G.bmeshes[tag] || []).forEach(m => m.dispose && m.dispose());
  delete G.bmeshes[tag];
  G.colliders = G.colliders.filter(c => c.tag !== tag);
  if (G.trees) G.trees = G.trees.filter(t => !t.isDisposed());
}

function buildBlock(bi, bj) {
  const tag = bi + "," + bj, blk = G.blocks[bi][bj], r = rng(blk.seed), s = G.scene;
  clearBlock(bi, bj);
  const cx = G.bc(bi), cz = G.bc(bj), land = G.P - G.W;     // 68
  const slab = B.MeshBuilder.CreateBox("slab", { width: land, depth: land, height: 0.3 }, s);
  slab.position.set(cx, 0.15, cz); slab.material = (blk.t === "park" || blk.t === "empty") ? G.grassMat : G.sidewalkMat; finish(slab, tag, false, true);
  if (blk.t === "empty") {
    for (let i = 0; i < 5; i++) { const cr = B.MeshBuilder.CreateBox("rb", { width: 1 + r() * 2, height: 0.6 + r(), depth: 1 + r() * 2 }, s); cr.position.set(cx + (r() - 0.5) * 50, 0.5, cz + (r() - 0.5) * 50); cr.rotation.y = r() * 3; cr.material = mat("#8a7a62"); finish(cr, tag); }
    return;
  }
  const zone = G.Z, lots = [];
  const near = (bi === 0 ? 1 : 0) + (bj === 0 ? 1 : 0);
  if (blk.t === "park") {
    const fo = B.MeshBuilder.CreateCylinder("fountain", { height: 1, diameter: 8, tessellation: 20 }, s);
    fo.position.set(cx, 0.8, cz); fo.material = mat("#9aa0a8"); finish(fo, tag);
    const wt = B.MeshBuilder.CreateCylinder("water", { height: 0.1, diameter: 7, tessellation: 20 }, s);
    wt.position.set(cx, 1.3, cz); wt.material = mat("#3a7fb5", { spec: 0.8, pow: 100, emi: "#0a2236" }); finish(wt, tag, false, false);
    addCollider(cx, cz, 8, 8, 1.3, tag);
    for (let i = 0; i < 16; i++) { const a = r() * 6.28, rr = 12 + r() * 18; makeTree(cx + Math.cos(a) * rr, cz + Math.sin(a) * rr, tag, r); }
    for (let i = 0; i < 4; i++) {
      const bn = B.MeshBuilder.CreateBox("bench", { width: 2.2, height: 0.5, depth: 0.7 }, s);
      const a = i * Math.PI / 2; bn.position.set(cx + Math.cos(a) * 9, 0.55, cz + Math.sin(a) * 9); bn.rotation.y = -a + Math.PI / 2; bn.material = mat("#6b4a2b"); finish(bn, tag);
    }
    return;
  }
  const L = 28, gap = 2;
  const cells = [[-1, -1], [1, -1], [-1, 1], [1, 1]];
  let layout = blk.t === "tower" ? "one" : blk.t === "res" ? "four" : (r() < 0.35 ? "one" : r() < 0.6 ? "two" : "four");
  if (layout === "one") lots.push({ x: cx, z: cz, w: zone - 6, d: zone - 6 });
  else if (layout === "two") { const sw = r() < 0.5; lots.push({ x: sw ? cx : cx - 15, z: sw ? cz - 15 : cz, w: sw ? zone - 6 : 26, d: sw ? 26 : zone - 6 }); lots.push({ x: sw ? cx : cx + 15, z: sw ? cz + 15 : cz, w: sw ? zone - 6 : 26, d: sw ? 26 : zone - 6 }); }
  else cells.forEach(c => lots.push({ x: cx + c[0] * (L / 2 + gap / 2), z: cz + c[1] * (L / 2 + gap / 2), w: L - 2, d: L - 2 }));
  const dc = Math.hypot(bi - (G.N - 1) / 2, bj - (G.N - 1) / 2);
  let shopMade = false;
  lots.forEach((lot, li) => {
    const q = r(), out = [Math.sign(lot.x - cx) || (r() < 0.5 ? 1 : -1), Math.sign(lot.z - cz) || (r() < 0.5 ? 1 : -1)];
    const face = r() < 0.5 ? [out[0], 0] : [0, out[1]];
    if (blk.t === "res") { makeHouse(lot.x, lot.z, lot.w * 0.7, lot.d * 0.7, r, tag); return; }
    const wantShop = (blk.t === "shop" && li < 2) || (blk.t === "mix" && !shopMade && q < 0.35 && lots.length > 1);
    if (wantShop) {
      shopMade = true;
      const types = Object.keys(SHOP_TYPES), type = types[Math.floor(r() * types.length)];
      makeBuilding(lot.x, lot.z, lot.w, lot.d, 9 + r() * 5, Math.floor(r() * 2) * 3, tag, { shop: type, face, rnd: r }); return;
    }
    let h;
    if (blk.t === "tower" || dc < 2.2) h = 45 + r() * 90; else if (q < 0.5) h = 16 + r() * 28; else h = 9 + r() * 12;
    const style = h > 45 ? (r() < 0.65 ? 2 + Math.floor(r() * 3) % 3 : 3) : Math.floor(r() * 4);
    makeBuilding(lot.x, lot.z, lot.w, lot.d, h, style, tag);
  });
  // أشجار على الرصيف
  for (let i = 0; i < 2; i++) { const t = (i - 0.5) * 34; makeTree(cx + t, cz + land / 2 - 2, tag, r); makeTree(cx + t, cz - land / 2 + 2, tag, r); }
}

/* ---------- الشوارع وأثاثها ---------- */
function laneTexture() {
  const t = new B.DynamicTexture("laneT", { width: 256, height: 256 }, G.scene, true);
  const c = t.getContext(); c.fillStyle = "#35373b"; c.fillRect(0, 0, 256, 256);
  const r = rng(3); for (let i = 0; i < 1500; i++) { c.fillStyle = `rgba(${r() < 0.5 ? 255 : 0},${r() < 0.5 ? 255 : 0},0,${r() * 0.05})`; c.fillRect(r() * 256, r() * 256, 3, 3); }
  c.fillStyle = "#e9c33a"; c.fillRect(124, 0, 3, 128); c.fillRect(129, 0, 3, 128);   // خط أصفر متقطع بالنصف
  c.fillStyle = "#e8e8e8"; c.fillRect(8, 0, 3, 256); c.fillRect(245, 0, 3, 256);
  t.update(); t.anisotropicFilteringLevel = 8; return t;
}
function buildStreets() {
  const s = G.scene, N = G.N, len = G.N * G.P + G.W;
  const gm = G.groundMat = new B.StandardMaterial("ground", s);
  const gt = new B.DynamicTexture("gt", { width: 256, height: 256 }, s, true); const gc = gt.getContext(); gc.fillStyle = "#2f3134"; gc.fillRect(0, 0, 256, 256);
  const r = rng(11); for (let i = 0; i < 3000; i++) { const v = 30 + r() * 40; gc.fillStyle = `rgb(${v},${v},${v + 3})`; gc.fillRect(r() * 256, r() * 256, 2, 2); } gt.update();
  gm.diffuseTexture = gt; gm.diffuseTexture.uScale = gm.diffuseTexture.vScale = 150; gm.specularColor = new C3(0.08, 0.08, 0.08);
  const ground = B.MeshBuilder.CreateGround("ground", { width: len + 800, height: len + 800 }, s);
  ground.material = gm; ground.receiveShadows = true; ground.isPickable = true;
  // شوارع بعلامات
  const lm = new B.StandardMaterial("laneM", s); const lt = laneTexture(); lm.diffuseTexture = lt; lm.specularColor = new C3(0.1, 0.1, 0.1); lm.zOffset = -2;
  lt.uScale = 1; lt.vScale = len / 16 / 2 * 2; lm.diffuseTexture.vScale = len / 32;
  G.laneMat = lm;
  const planes = [];
  for (let i = 0; i <= N; i++) {
    const a = B.MeshBuilder.CreateGround("sx", { width: G.W, height: len }, s); a.position.set(G.xs(i), 0.03, 0); planes.push(a);
    const b = B.MeshBuilder.CreateGround("sz", { width: G.W, height: len }, s); b.rotation.y = Math.PI / 2; b.position.set(0, 0.03, G.xs(i)); planes.push(b);
  }
  const street = B.Mesh.MergeMeshes(planes, true, true); street.material = lm; street.receiveShadows = true; street.isPickable = false; street.freezeWorldMatrix();
  // تقاطعات + ممرات مشاة
  const am = new B.StandardMaterial("asM", s); am.diffuseTexture = gt; am.specularColor = new C3(0.08, 0.08, 0.08); am.zOffset = -4;
  const zebra = new B.DynamicTexture("zeb", { width: 128, height: 64 }, s, true); const zc = zebra.getContext(); zc.fillStyle = "#35373b"; zc.fillRect(0, 0, 128, 64);
  zc.fillStyle = "#eeeeee"; for (let i = 0; i < 8; i++) zc.fillRect(i * 16 + 3, 0, 9, 64); zebra.update();
  const zm = new B.StandardMaterial("zebM", s); zm.diffuseTexture = zebra; zm.specularColor = C3.Black(); zm.zOffset = -6;
  const ints = [], zebs = [];
  for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) {
    const x = G.xs(i), z = G.xs(j);
    const p = B.MeshBuilder.CreateGround("int", { width: G.W, height: G.W }, s); p.position.set(x, 0.05, z); ints.push(p);
    for (const [dx, dz] of [[1, 0], [-1, 0], [0, 1], [0, -1]]) {
      const zb = B.MeshBuilder.CreateGround("zb", { width: dx ? 3.2 : G.W - 1, height: dx ? G.W - 1 : 3.2 }, s);
      if (dx) zb.rotation.y = Math.PI / 2;     // خطوط عمودية على اتجاه السير
      zb.position.set(x + dx * (G.W / 2 + 2.6), 0.07, z + dz * (G.W / 2 + 2.6)); zebs.push(zb);
    }
  }
  const im = B.Mesh.MergeMeshes(ints, true, true); im.material = am; im.isPickable = false; im.receiveShadows = true; im.freezeWorldMatrix();
  const zbm = B.Mesh.MergeMeshes(zebs, true, true); zbm.material = zm; zbm.isPickable = false; zbm.freezeWorldMatrix();
}

function thin(mesh, mats) {
  const buf = new Float32Array(mats.length * 16);
  mats.forEach((m, i) => m.copyToArray(buf, i * 16));
  mesh.thinInstanceSetBuffer("matrix", buf, 16, true);
  mesh.thinInstanceRefreshBoundingInfo(false); mesh.isPickable = false; mesh.alwaysSelectAsActiveMesh = true;
}
const TM = (x, y, z, ry = 0, sx = 1, sy = 1, sz = 1) => B.Matrix.Compose(new V3(sx, sy, sz), B.Quaternion.FromEulerAngles(0, ry, 0), new V3(x, y, z));
function buildFurniture() {
  const s = G.scene, P = G.P, N = G.N, off = G.W / 2 + 1.5;
  // أعمدة إنارة (thin instances)
  const pole = B.MeshBuilder.CreateCylinder("pole", { height: 8, diameter: 0.28, tessellation: 8 }, s); pole.material = mat("#3a3d42", { spec: 0.3 });
  const head = B.MeshBuilder.CreateBox("lh", { width: 0.9, height: 0.25, depth: 0.5 }, s);
  G.lampMat = new B.StandardMaterial("lampM", s); G.lampMat.diffuseColor = new C3(0.2, 0.2, 0.2); G.lampMat.emissiveColor = C3.Black(); head.material = G.lampMat;
  const pm = [], hm = [];
  for (let i = 0; i <= N; i++) for (let k = 0; k < N; k++) for (const sd of [-1, 1]) {
    const along = G.xs(k) + P / 2, lat = G.xs(i) + sd * off;
    if ((i + k) % 2 === 0 && sd > 0 || (i + k) % 2 === 1 && sd < 0) continue;
    pm.push(TM(lat, 4, along)); hm.push(TM(lat - sd * 1.1, 7.9, along, 0)); pm.push(TM(along, 4, lat)); hm.push(TM(along, 7.9, lat - sd * 1.1, Math.PI / 2));
  }
  thin(pole, pm); thin(head, hm);
  // أشجار (ماسترات)
  G.treeTrunk = B.MeshBuilder.CreateCylinder("trunk", { height: 4.2, diameterTop: 0.35, diameterBottom: 0.55, tessellation: 7 }, s);
  G.treeTrunk.position.y = 2.1; G.treeTrunk.bakeCurrentTransformIntoVertices(); G.treeTrunk.material = mat("#5b3f27", { spec: 0.03 }); G.treeTrunk.isVisible = false;
  G.treeLeaf = B.MeshBuilder.CreateSphere("leaf", { diameter: 5, segments: 6 }, s);
  G.leafMat = new B.StandardMaterial("leafM", s); G.leafMat.diffuseColor = hex(SEASON_LEAF[0]); G.leafMat.specularColor = new C3(0.03, 0.03, 0.03);
  G.treeLeaf.material = G.leafMat; G.treeLeaf.isVisible = false;
  G.grassMat = mat("#4f9a3c", { spec: 0.02 }); G.grassMat.diffuseColor = hex("#4f9a3c");
  G.sidewalkMat = mat("#a3a39b", { spec: 0.05 });
  // إشارات المرور: أعمدة + رؤوس بلون لكل نسخة
  const tp = B.MeshBuilder.CreateCylinder("tpole", { height: 5.5, diameter: 0.22 }, s); tp.material = mat("#2d3035");
  const th = B.MeshBuilder.CreateBox("thead", { width: 0.6, height: 1.5, depth: 0.6 }, s);
  const tm = new B.StandardMaterial("thm", s); tm.diffuseColor = C3.White(); tm.emissiveColor = C3.White(); tm.disableLighting = true; th.material = tm;
  const tpm = [], thm = []; G.tl = [];
  for (let i = 0; i <= N; i++) for (let j = 0; j <= N; j++) {
    const x = G.xs(i), z = G.xs(j), o = G.W / 2 + 1, node = { i, j, x, z, heads: [] };
    for (const [sx, sz, axis] of [[1, 1, "x"], [-1, -1, "x"], [-1, 1, "z"], [1, -1, "z"]]) {
      tpm.push(TM(x + sx * o, 2.75, z + sz * o)); node.heads.push({ axis, idx: thm.length }); thm.push(TM(x + sx * o, 5.5, z + sz * o));
    }
    G.tl.push(node);
  }
  thin(tp, tpm); thin(th, thm);
  G.tlMesh = th; G.tlCol = new Float32Array(thm.length * 4).fill(0.2);
  th.thinInstanceSetBuffer("color", G.tlCol, 4, false);
}

G.lightState = function (i, j, axis) {
  const t = (G.clock + (i * 3 + j * 5)) % 24;
  if (axis === "x") return t < 9 ? "g" : t < 11 ? "y" : "r";
  return t >= 12 && t < 21 ? "g" : t >= 21 && t < 23 ? "y" : "r";
};
let tlAcc = 9;
const TLC = { r: [1, 0.12, 0.1], y: [1, 0.78, 0.1], g: [0.1, 1, 0.35] };
function updateLights(dt) {
  tlAcc += dt; if (tlAcc < 0.4) return; tlAcc = 0; let ch = false;
  for (const n of G.tl) for (const h of n.heads) {
    const st = G.lightState(n.i, n.j, h.axis);
    if (h.cur !== st) { const c = TLC[st]; G.tlCol[h.idx * 4] = c[0]; G.tlCol[h.idx * 4 + 1] = c[1]; G.tlCol[h.idx * 4 + 2] = c[2]; G.tlCol[h.idx * 4 + 3] = 1; h.cur = st; ch = true; }
  }
  if (ch) G.tlMesh.thinInstanceBufferUpdated("color");
}

function buildWorld() {
  makeStyles(); buildStreets(); buildFurniture();
  for (let i = 0; i < G.N; i++) { G.blocks[i] = []; for (let j = 0; j < G.N; j++) G.blocks[i][j] = defaultBlock(i, j); }
  if (G.savedBlocks) for (const k in G.savedBlocks) { const [a, b] = k.split(",").map(Number); if (G.blocks[a] && G.blocks[a][b]) G.blocks[a][b] = G.savedBlocks[k]; }
  for (let i = 0; i < G.N; i++) for (let j = 0; j < G.N; j++) buildBlock(i, j);
  // حدود العالم
  const h = G.half + 4;
  for (const [x, z, w, d] of [[0, -h, 2 * h, 2], [0, h, 2 * h, 2], [-h, 0, 2, 2 * h], [h, 0, 2, 2 * h]]) addCollider(x, z, w, d, 100, "edge");
  applySeason();
}

/* ---------- عناصر قابلة للوضع (المحرر) ---------- */
function addProp(type, x, z, silent) {
  const s = G.scene; let m;
  if (type === "tree") { makeTree(x, z, "prop"); const p = { type, x, z, tag: "prop" }; G.props.push(p); G.bmeshes.prop && (p.mesh = G.bmeshes.prop.slice(-2)); return p; }
  if (type === "bench") { m = B.MeshBuilder.CreateBox("bench", { width: 2.2, height: 0.5, depth: 0.7 }, s); m.material = mat("#6b4a2b"); m.position.set(x, 0.55, z); addCollider(x, z, 2.2, 0.8, 0.9, "prop"); }
  else { m = B.MeshBuilder.CreateBox("crate", { size: 1.4 }, s); m.material = mat("#9a6b32"); m.position.set(x, 0.7, z); addCollider(x, z, 1.4, 1.4, 1.4, "prop"); }
  finish(m, "prop"); const p = { type, x, z, mesh: [m] }; G.props.push(p); return p;
}
