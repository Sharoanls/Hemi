// H450 Garage — interactive 3D Himalayan 450 (procedural model, no external assets)
import {
  WebGLRenderer, Scene, PerspectiveCamera, Group, Mesh, MeshStandardMaterial, MeshPhysicalMaterial,
  MeshBasicMaterial, ShadowMaterial, PlaneGeometry, CircleGeometry, CylinderGeometry, TorusGeometry,
  BoxGeometry, ConeGeometry, RingGeometry, Shape, ExtrudeGeometry, ShapeGeometry, TubeGeometry,
  CatmullRomCurve3, Vector3, Vector2, Quaternion, Object3D, InstancedMesh, Color, CanvasTexture,
  RepeatWrapping, SRGBColorSpace, DirectionalLight, HemisphereLight, SpotLight, PointLight,
  PMREMGenerator, Fog, ACESFilmicToneMapping, PCFShadowMap, DoubleSide, BufferGeometry,
  Float32BufferAttribute, Points, PointsMaterial, LineBasicMaterial, Line, AdditiveBlending,
  Raycaster, MathUtils
} from 'three';
import { RoomEnvironment } from 'three/examples/jsm/environments/RoomEnvironment.js';
import { RoundedBoxGeometry } from 'three/examples/jsm/geometries/RoundedBoxGeometry.js';

const V = (x, y, z = 0) => new Vector3(x, y, z);
const YUP = V(0, 1, 0);
const RK = 26.5 * Math.PI / 180;               // rake
const FD = V(-Math.sin(RK), Math.cos(RK), 0);   // fork axis, axle -> head
const WB = 1.51, AF = V(WB / 2, 0.3475, 0), AR = V(-WB / 2, 0.328, 0);
const RF = 0.3475, RR = 0.328, SAG = 0.06;
const ease = t => t < .5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
const lerp = MathUtils.lerp, clamp = MathUtils.clamp;

export const PAINTS = {
  'Hanle Black': { body: 0x0c0d0f, acc: 0xf3c41e, rough: .18, coat: 1, seat: 0x141518 },
  'Mana Black': { body: 0x1a1b1d, acc: 0x323438, rough: .72, coat: 0, seat: 0x101113 },
  'Kamet White': { body: 0xe4e2da, acc: 0x6f7464, rough: .5, coat: .3, seat: 0x16171a },
  'Slate Himalayan Salt': { body: 0x868b91, acc: 0xd4382c, rough: .45, coat: .4, seat: 0x16171a },
  'Slate Poppy Blue': { body: 0x868b91, acc: 0x2f6ee0, rough: .45, coat: .4, seat: 0x16171a },
  'Kaza Brown': { body: 0x553a27, acc: 0xd9c59c, rough: .3, coat: .8, seat: 0x2a1d14 }
};

export const SPOTS = [
  { id: 'engine', t: 'Sherpa 450 engine', d: '452 cc liquid-cooled single with twin overhead cams. 40.02 PS at 8,000 rpm and 40 Nm at 5,500 rpm, with ride-by-wire throttle.', az: 1.35, po: 1.35, r: 1.7 },
  { id: 'gearbox', t: '6-speed gearbox', d: 'Assist-and-slipper clutch: a lighter lever and less rear-wheel hop when you downshift hard.', az: -1.5, po: 1.4, r: 1.8 },
  { id: 'fork', t: '43 mm upside-down fork', d: '200 mm of travel up front. Watch it dive when you brake in Ride mode.', az: .55, po: 1.3, r: 1.7 },
  { id: 'shock', t: 'Linkage monoshock', d: '200 mm of travel at the rear too, which is why the Himalayan floats over broken roads.', az: 1.9, po: 1.25, r: 1.7 },
  { id: 'front', t: '21-inch front wheel', d: '90/90-21 tyre on a spoked rim. The tall wheel rolls over rocks and ruts that stop a 17-inch.', az: .25, po: 1.35, r: 1.9 },
  { id: 'rear', t: '17-inch rear wheel', d: '140/80-17 tyre. Chain on the left, 270 mm disc on the right.', az: 2.6, po: 1.35, r: 1.9 },
  { id: 'brakes', t: '320 mm front disc', d: 'Twin-piston caliper with dual-channel ABS. The rear disc is 270 mm.', az: -.4, po: 1.4, r: 1.5 },
  { id: 'tank', t: '17-litre tank', d: 'About 3.4 L of it is reserve.', az: 1.1, po: .95, r: 1.9 },
  { id: 'tft', t: '4-inch round TFT', d: 'Bluetooth dash with Google Maps through the Royal Enfield app. Start the engine to wake it.', az: 3.14, po: .9, r: 1.25 },
  { id: 'seat', t: 'Two-piece seat', d: '825 mm standard, adjustable to 845 mm. The pillion seat sits higher.', az: 1.6, po: .95, r: 1.9 },
  { id: 'clear', t: '230 mm ground clearance', d: 'An aluminium bash plate guards the engine underneath.', az: .9, po: 1.5, r: 1.9 },
  { id: 'light', t: 'Round LED headlight', d: 'Turn on Lights or Night to see the beam.', az: .15, po: 1.3, r: 1.6 },
  { id: 'rack', t: 'Rear rack', d: 'Strap points for a tail bag on long tours.', az: 2.5, po: 1.05, r: 1.8 }
];

/* ---------------- textures ---------------- */
function canvasTex(w, h, draw, repeat) {
  const c = document.createElement('canvas'); c.width = w; c.height = h; draw(c.getContext('2d'), w, h);
  const t = new CanvasTexture(c); t.colorSpace = SRGBColorSpace; t.anisotropy = 4;
  if (repeat) { t.wrapS = t.wrapT = RepeatWrapping; }
  return t;
}
const discTex = () => canvasTex(256, 256, (g, w) => {
  g.fillStyle = '#000'; g.fillRect(0, 0, w, w); const c = w / 2; g.fillStyle = '#fff';
  g.beginPath(); g.arc(c, c, c, 0, 7); g.arc(c, c, c * .66, 0, 7, true); g.fill();
  g.beginPath(); g.arc(c, c, c * .3, 0, 7); g.fill();
  g.lineWidth = 14; g.strokeStyle = '#fff';
  for (let i = 0; i < 6; i++) { const a = i / 6 * Math.PI * 2; g.beginPath(); g.moveTo(c + Math.cos(a) * c * .25, c + Math.sin(a) * c * .25); g.lineTo(c + Math.cos(a + .25) * c * .72, c + Math.sin(a + .25) * c * .72); g.stroke(); }
  g.fillStyle = '#000';
  for (let i = 0; i < 30; i++) { const a = i / 30 * Math.PI * 2, r = c * (i % 2 ? .78 : .88); g.beginPath(); g.arc(c + Math.cos(a) * r, c + Math.sin(a) * r, 5, 0, 7); g.fill(); }
});
const grilleTex = () => canvasTex(128, 128, (g, w) => {
  g.fillStyle = '#1a1c20'; g.fillRect(0, 0, w, w); g.strokeStyle = '#05060a'; g.lineWidth = 3;
  for (let i = -w; i < w * 2; i += 9) { g.beginPath(); g.moveTo(i, 0); g.lineTo(i + w, w); g.stroke(); g.beginPath(); g.moveTo(i, w); g.lineTo(i + w, 0); g.stroke(); }
});
const floorTex = () => canvasTex(512, 512, (g, w) => {
  const c = w / 2, gr = g.createRadialGradient(c, c, 0, c, c, c);
  gr.addColorStop(0, 'rgba(40,44,52,1)'); gr.addColorStop(.55, 'rgba(22,24,28,1)'); gr.addColorStop(1, 'rgba(11,12,14,0)');
  g.fillStyle = gr; g.fillRect(0, 0, w, w);
  g.strokeStyle = 'rgba(255,255,255,.05)'; g.lineWidth = 1;
  for (let i = 0; i <= w; i += 32) { g.beginPath(); g.moveTo(i, 0); g.lineTo(i, w); g.stroke(); g.beginPath(); g.moveTo(0, i); g.lineTo(w, i); g.stroke(); }
  g.globalCompositeOperation = 'destination-in'; const m = g.createRadialGradient(c, c, c * .35, c, c, c); m.addColorStop(0, 'rgba(0,0,0,1)'); m.addColorStop(1, 'rgba(0,0,0,0)');
  g.fillStyle = m; g.fillRect(0, 0, w, w); g.globalCompositeOperation = 'source-over';
});
function roadTex(dirt) {
  return canvasTex(512, 512, (g, w) => {
    g.fillStyle = dirt ? '#4a3a2a' : '#26282c'; g.fillRect(0, 0, w, w);
    for (let i = 0; i < 9000; i++) { const v = Math.random(); g.fillStyle = dirt ? `rgba(${120 + v * 60},${95 + v * 40},${65 + v * 30},.35)` : `rgba(${60 + v * 70},${62 + v * 70},${66 + v * 70},.28)`; g.fillRect(Math.random() * w, Math.random() * w, 2, 2); }
    if (dirt) {
      g.strokeStyle = 'rgba(30,22,14,.55)'; g.lineWidth = 16;
      [w * .38, w * .62].forEach(y => { g.beginPath(); g.moveTo(0, y); for (let x = 0; x <= w; x += 32) g.lineTo(x, y + Math.sin(x / w * Math.PI * 2) * 10); g.stroke(); });
      for (let i = 0; i < 40; i++) { g.fillStyle = 'rgba(150,130,100,.6)'; g.beginPath(); g.arc(Math.random() * w, Math.random() * w, 2 + Math.random() * 4, 0, 7); g.fill(); }
    } else {
      g.fillStyle = '#e8e8e2'; g.fillRect(0, w * .06, w, 7); g.fillRect(0, w * .94 - 7, w, 7);
      g.fillStyle = '#f2c94c'; for (let x = 0; x < w; x += 128) g.fillRect(x, w * .5 - 4, 70, 8);
    }
  }, true);
}
function stoneTex(name, km) {
  return canvasTex(256, 320, (g, w, h) => {
    g.fillStyle = '#f2f0ea'; g.fillRect(0, 0, w, h);
    g.fillStyle = '#f2c230'; g.beginPath(); g.arc(w / 2, 96, w / 2, Math.PI, 0); g.lineTo(w, 96); g.lineTo(0, 96); g.fill(); g.fillRect(0, 60, w, 40);
    g.fillStyle = '#111'; g.textAlign = 'center'; g.font = '700 34px Geist, sans-serif';
    const n = String(name || 'Leh').toUpperCase().slice(0, 12); g.fillText(n, w / 2, 160);
    g.font = '900 86px "Big Shoulders Display", Geist, sans-serif'; g.fillText(String(Math.max(0, Math.round(km))), w / 2, 260);
    g.font = '600 26px Geist, sans-serif'; g.fillText('KM', w / 2, 300);
  });
}

/* ---------------- builder helpers ---------------- */
function mk(geo, mat, parent, pos, rot, shadow = true) {
  const m = new Mesh(geo, mat); m.castShadow = shadow; m.receiveShadow = shadow;
  if (pos) m.position.copy(pos); if (rot) m.rotation.set(rot[0] || 0, rot[1] || 0, rot[2] || 0);
  parent.add(m); return m;
}
function tube(pts, r, mat, parent, closed = false, seg = 48) {
  const c = new CatmullRomCurve3(pts, closed, 'catmullrom', .5);
  return mk(new TubeGeometry(c, seg, r, 10, closed), mat, parent);
}
function rod(a, b, r, mat, parent, rs = 12) {
  const d = b.clone().sub(a), m = mk(new CylinderGeometry(r, r, d.length(), rs), mat, parent);
  m.position.copy(a).addScaledVector(d, .5); m.quaternion.setFromUnitVectors(YUP, d.normalize()); return m;
}
function profile(pts, depth, bev, mat, parent, z = 0, smooth = true) {
  const s = new Shape(); s.moveTo(pts[0][0], pts[0][1]);
  if (smooth) s.splineThru(pts.slice(1).concat([pts[0]]).map(p => new Vector2(p[0], p[1])));
  else { pts.slice(1).forEach(p => s.lineTo(p[0], p[1])); s.closePath(); }
  const g = new ExtrudeGeometry(s, { depth, bevelEnabled: bev > 0, bevelThickness: bev, bevelSize: bev * .8, bevelSegments: 5, curveSegments: 40 });
  g.translate(0, 0, -depth / 2 + z); return mk(g, mat, parent);
}
function decal(pts, mat, parent, z, flip) {
  const s = new Shape(); s.moveTo(pts[0][0], pts[0][1]); pts.slice(1).forEach(p => s.lineTo(p[0], p[1])); s.closePath();
  const m = mk(new ShapeGeometry(s), mat, parent, V(0, 0, z), null, false); if (flip) m.scale.z = -1; return m;
}

/* ---------------- engine sound ---------------- */
class Sound {
  constructor() { this.c = null; this.on = false; }
  start() {
    const C = window.AudioContext || window.webkitAudioContext; if (!C) return false;
    if (!this.c) {
      const c = this.c = new C(), n = 40, re = new Float32Array(n), im = new Float32Array(n);
      for (let k = 1; k < n; k++) im[k] = Math.pow(k, -.75) * (k % 2 ? 1 : .7);
      this.o1 = c.createOscillator(); this.o1.setPeriodicWave(c.createPeriodicWave(re, im));
      this.o2 = c.createOscillator(); this.o2.type = 'triangle';
      const og = c.createGain(); og.gain.value = .3;
      this.lp = c.createBiquadFilter(); this.lp.type = 'lowpass'; this.lp.Q.value = 5; this.lp.frequency.value = 300;
      const sh = c.createWaveShaper(), cv = new Float32Array(512); for (let i = 0; i < 512; i++) { const x = i / 255.5 - 1; cv[i] = Math.tanh(2.2 * x); } sh.curve = cv;
      const buf = c.createBuffer(1, c.sampleRate * 2, c.sampleRate), d = buf.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
      this.ns = c.createBufferSource(); this.ns.buffer = buf; this.ns.loop = true;
      const bp = c.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 700; bp.Q.value = .7;
      this.ng = c.createGain(); this.ng.gain.value = 0;
      this.g = c.createGain(); this.g.gain.value = 0;
      this.o1.connect(this.lp); this.o2.connect(og); og.connect(this.lp); this.lp.connect(sh); sh.connect(this.g);
      this.ns.connect(bp); bp.connect(this.ng); this.ng.connect(this.g); this.g.connect(c.destination);
      this.o1.start(); this.o2.start(); this.ns.start();
    }
    this.c.resume(); this.on = true; return true;
  }
  stop() { if (!this.c) return; this.on = false; const t = this.c.currentTime; this.g.gain.setTargetAtTime(0, t, .08); setTimeout(() => { if (!this.on && this.c) this.c.suspend(); }, 600); }
  update(rpm, thr) {
    if (!this.on || !this.c) return; const t = this.c.currentTime, f = rpm / 120;
    this.o1.frequency.setTargetAtTime(f, t, .02); this.o2.frequency.setTargetAtTime(f * 2, t, .02);
    this.lp.frequency.setTargetAtTime(160 + rpm * .12 + thr * 500, t, .04);
    this.ng.gain.setTargetAtTime(.015 + thr * .09, t, .05); this.g.gain.setTargetAtTime(.2 + thr * .16, t, .05);
  }
}

/* ---------------- main ---------------- */
export function mount(host, ctx = {}) {
  const canvas = document.createElement('canvas'); canvas.className = 'b3-canvas';
  host.appendChild(canvas);
  let renderer;
  try { renderer = new WebGLRenderer({ canvas, antialias: true, alpha: true, preserveDrawingBuffer: true, powerPreference: 'high-performance' }); }
  catch (e) { canvas.remove(); return null; }
  renderer.setPixelRatio(Math.min(2, window.devicePixelRatio || 1));
  renderer.toneMapping = ACESFilmicToneMapping; renderer.toneMappingExposure = 1.2;
  renderer.shadowMap.enabled = true; renderer.shadowMap.type = PCFShadowMap;
  const scene = new Scene();
  const pm = new PMREMGenerator(renderer); scene.environment = pm.fromScene(new RoomEnvironment(), .04).texture; scene.environmentIntensity = .75;
  const camera = new PerspectiveCamera(34, 1, .05, 120);

  /* lights */
  const hemi = new HemisphereLight(0x9aa6b8, 0x0b0c0e, .55); scene.add(hemi);
  const key = new DirectionalLight(0xffffff, 2.4); key.position.set(2.2, 4.2, 2.6); key.castShadow = true;
  key.shadow.mapSize.set(1024, 1024); Object.assign(key.shadow.camera, { left: -1.8, right: 1.8, top: 1.8, bottom: -1.8, near: .5, far: 12 }); key.shadow.radius = 4; key.shadow.bias = -.0004;
  scene.add(key);
  const rim = new DirectionalLight(0xd6f36b, .9); rim.position.set(-3, 2.2, -2.4); scene.add(rim);
  const fill = new DirectionalLight(0x9db8ff, .6); fill.position.set(-1.5, 1.2, 3.2); scene.add(fill);

  /* materials */
  const P0 = PAINTS[ctx.colour] || PAINTS['Hanle Black'];
  const M = {
    paint: new MeshPhysicalMaterial({ color: P0.body, metalness: .35, roughness: P0.rough, clearcoat: P0.coat, clearcoatRoughness: .06 }),
    acc: new MeshStandardMaterial({ color: P0.acc, roughness: .4, metalness: .1, side: DoubleSide, polygonOffset: true, polygonOffsetFactor: -2 }),
    black: new MeshStandardMaterial({ color: 0x131416, roughness: .62, metalness: .1 }),
    frame: new MeshStandardMaterial({ color: 0x18191c, roughness: .42, metalness: .55 }),
    engine: new MeshStandardMaterial({ color: 0x2b2e33, roughness: .42, metalness: .7 }),
    alu: new MeshStandardMaterial({ color: 0x9aa0a8, roughness: .32, metalness: .9 }),
    steel: new MeshStandardMaterial({ color: 0xd4d8de, roughness: .18, metalness: 1 }),
    disc: new MeshStandardMaterial({ color: 0xaab0b8, roughness: .3, metalness: 1, alphaMap: discTex(), alphaTest: .5, side: DoubleSide }),
    rubber: new MeshStandardMaterial({ color: 0x0f0f10, roughness: .92, metalness: 0 }),
    rim: new MeshStandardMaterial({ color: 0x15161a, roughness: .3, metalness: .8, side: DoubleSide }),
    seat: new MeshStandardMaterial({ color: P0.seat, roughness: .95, metalness: 0 }),
    pipe: new MeshStandardMaterial({ color: 0x8b8077, roughness: .3, metalness: .95 }),
    muff: new MeshStandardMaterial({ color: 0x1c1d20, roughness: .5, metalness: .6 }),
    glass: new MeshPhysicalMaterial({ color: 0x2a3038, roughness: .04, metalness: 0, transparent: true, opacity: .32, side: DoubleSide, depthWrite: false }),
    lens: new MeshStandardMaterial({ color: 0x20242a, emissive: 0xfff6e0, emissiveIntensity: 0, roughness: .1, metalness: .2 }),
    drl: new MeshStandardMaterial({ color: 0x30343a, emissive: 0xeaf6ff, emissiveIntensity: 0, roughness: .2 }),
    tail: new MeshStandardMaterial({ color: 0x3a0b0b, emissive: 0xff2a1a, emissiveIntensity: .15, roughness: .3 }),
    amber: new MeshStandardMaterial({ color: 0x6a4a10, emissive: 0xffa31a, emissiveIntensity: .05, roughness: .3 }),
    grille: new MeshStandardMaterial({ map: grilleTex(), roughness: .8, metalness: .3 }),
    caliper: new MeshStandardMaterial({ color: 0x2d2f33, roughness: .35, metalness: .7 }),
    spring: new MeshStandardMaterial({ color: 0x3b3e44, roughness: .35, metalness: .6 })
  };
  const tftCanvas = document.createElement('canvas'); tftCanvas.width = tftCanvas.height = 512;
  const tftTex = new CanvasTexture(tftCanvas); tftTex.colorSpace = SRGBColorSpace;
  M.tft = new MeshBasicMaterial({ map: tftTex, toneMapped: false });

  /* ---------- bike ---------- */
  const bike = new Group(); scene.add(bike);
  const sprung = new Group(); bike.add(sprung);
  const ex = []; // explode parts
  const part = (parent, id, off) => { const g = new Group(); g.userData.hs = id; parent.add(g); if (off) ex.push({ g, off }); return g; };
  const anchors = {};
  const anchor = (id, parent, p) => { const o = new Object3D(); o.position.copy(p); parent.add(o); anchors[id] = o; };

  // frame
  const frameG = part(sprung, null);
  [1, -1].forEach(s => {
    tube([V(.40, .99, .05 * s), V(.24, .93, .12 * s), V(.04, .84, .145 * s), V(-.14, .70, .14 * s), V(-.2, .49, .13 * s)], .017, M.frame, frameG);
    tube([V(.43, .90, .04 * s), V(.39, .62, .10 * s), V(.31, .33, .11 * s), V(.10, .265, .115 * s), V(-.13, .29, .125 * s), V(-.2, .46, .13 * s)], .016, M.frame, frameG);
    tube([V(-.10, .76, .125 * s), V(-.48, .79, .115 * s), V(-.96, .83, .09 * s)], .012, M.frame, frameG);
    tube([V(-.19, .52, .13 * s), V(-.38, .66, .12 * s), V(-.55, .78, .11 * s)], .011, M.frame, frameG);
    tube([V(.40, .97, .07 * s), V(.39, .87, .21 * s), V(.31, .70, .245 * s), V(.17, .62, .22 * s), V(.05, .70, .16 * s)], .012, M.frame, frameG);
  });
  rod(AF.clone().addScaledVector(FD, .6).add(V(-.035, 0, 0)), AF.clone().addScaledVector(FD, .86).add(V(-.035, 0, 0)), .03, M.frame, frameG);

  // engine
  const engG = part(sprung, 'engine', V(.05, -.06, 0));
  mk(new RoundedBoxGeometry(.40, .30, .30, 4, .045), M.engine, engG, V(.02, .43, 0));
  mk(new RoundedBoxGeometry(.17, .25, .2, 4, .03), M.engine, engG, V(.15, .66, 0), [0, 0, -.28]);
  for (let i = 0; i < 4; i++) mk(new BoxGeometry(.19, .006, .21), M.alu, engG, V(.155 + i * .012, .58 + i * .045, 0), [0, 0, -.28]);
  mk(new RoundedBoxGeometry(.21, .12, .24, 4, .035), M.alu, engG, V(.205, .815, 0), [0, 0, -.28]);
  mk(new RoundedBoxGeometry(.19, .05, .2, 4, .02), M.black, engG, V(.222, .885, 0), [0, 0, -.28]);
  mk(new CylinderGeometry(.105, .105, .045, 40), M.black, engG, V(.05, .42, .17), [Math.PI / 2, 0, 0]);
  mk(new TorusGeometry(.09, .006, 8, 40), M.alu, engG, V(.05, .42, .195));
  const gbx = part(engG, 'gearbox');
  mk(new CylinderGeometry(.09, .09, .035, 36), M.black, gbx, V(-.04, .45, -.165), [Math.PI / 2, 0, 0]);
  mk(new RoundedBoxGeometry(.14, .12, .05, 3, .02), M.black, gbx, V(-.13, .40, -.15));
  mk(new RoundedBoxGeometry(.22, .12, .18, 3, .03), M.black, engG, V(-.02, .73, 0));
  anchor('engine', engG, V(.12, .62, .17)); anchor('gearbox', gbx, V(-.08, .45, -.2));
  // radiator
  const radG = part(sprung, null, V(.2, .04, 0));
  mk(new RoundedBoxGeometry(.05, .28, .30, 2, .01), M.grille, radG, V(.37, .64, 0), [0, 0, .25]);
  tube([V(.36, .78, .08), V(.32, .82, .08), V(.27, .80, .06)], .012, M.black, radG);
  tube([V(.40, .52, -.08), V(.33, .45, -.09), V(.22, .42, -.08)], .012, M.black, radG);
  // bash plate
  const bashG = part(sprung, 'clear', V(.18, -.04, 0));
  mk(new BoxGeometry(.36, .012, .26), M.alu, bashG, V(.05, .241, 0));
  mk(new BoxGeometry(.13, .012, .26), M.alu, bashG, V(.27, .272, 0), [0, 0, .5]);
  anchor('clear', bashG, V(.05, .25, .14));

  // exhaust
  const exG = part(sprung, null, V(0, 0, .32));
  tube([V(.27, .78, .06), V(.34, .70, .09), V(.36, .50, .10), V(.30, .32, .10), V(.10, .27, .12), V(-.12, .30, .16), V(-.28, .42, .185), V(-.38, .52, .195)], .022, M.pipe, exG, false, 80);
  const mA = V(-.36, .51, .2), mB = V(-.74, .69, .2);
  rod(mA, mB, .062, M.muff, exG, 28);
  rod(mA.clone().lerp(mB, .2), mA.clone().lerp(mB, .75), .066, M.black, exG, 28);
  rod(mB, mB.clone().add(V(-.035, .016, 0)), .056, M.alu, exG, 28); rod(mB.clone().add(V(-.03, .014, 0)), mB.clone().add(V(-.05, .023, 0)), .03, M.rubber, exG, 20);

  // tank + shrouds
  const tankG = part(sprung, 'tank', V(0, .36, 0));
  profile([[.31, .965], [.2, 1.0], [.05, .995], [-.06, .955], [-.10, .885], [-.07, .83], [.08, .815], [.22, .845], [.30, .9]], .30, .055, M.paint, tankG);
  mk(new CylinderGeometry(.045, .045, .02, 24), M.alu, tankG, V(.13, 1.05, 0));
  [1, -1].forEach(s => decal([[.29, .92], [.05, .855], [-.06, .865], [.06, .875], [.29, .945]], M.acc, tankG, .2085 * s));
  anchor('tank', tankG, V(.12, 1.02, .2));
  [1, -1].forEach(s => {
    const sh = part(sprung, null, V(.12, .05, .22 * s));
    profile([[.36, .90], [.42, .80], [.40, .62], [.30, .56], [.22, .64], [.22, .80]], .012, .006, M.paint, sh, .21 * s, false);
    decal([[.40, .68], [.31, .60], [.27, .63], [.37, .71]], M.acc, sh, .2235 * s);
  });
  // seats & side panels
  const seatG = part(sprung, 'seat', V(-.06, .3, 0));
  profile([[-.03, .905], [-.12, .845], [-.3, .822], [-.44, .832], [-.44, .77], [-.1, .765]], .24, .03, M.seat, seatG);
  profile([[-.45, .868], [-.6, .875], [-.75, .885], [-.76, .80], [-.45, .80]], .2, .028, M.seat, seatG);
  anchor('seat', seatG, V(-.28, .86, .16));
  [1, -1].forEach(s => { const sp = part(sprung, null, V(0, 0, .2 * s)); profile([[-.11, .79], [-.46, .81], [-.53, .74], [-.41, .62], [-.17, .60]], .012, .008, M.black, sp, .15 * s, false); });
  // tail + rack
  const tailG = part(sprung, 'rack', V(-.3, .18, 0));
  mk(new RoundedBoxGeometry(.3, .07, .18, 3, .03), M.black, tailG, V(-.86, .80, 0), [0, 0, .06]);
  tube([V(-.70, .925, .12), V(-1.0, .93, .12), V(-1.03, .93, 0), V(-1.0, .93, -.12), V(-.70, .925, -.12), V(-.66, .925, 0)], .011, M.frame, tailG, true, 64);
  [1, -1].forEach(s => { rod(V(-.72, .925, .12 * s), V(-.72, .84, .1 * s), .009, M.frame, tailG); rod(V(-.98, .93, .12 * s), V(-.95, .83, .09 * s), .009, M.frame, tailG); });
  mk(new RoundedBoxGeometry(.04, .05, .15, 3, .015), M.tail, tailG, V(-1.0, .79, 0));
  mk(new BoxGeometry(.14, .012, .15), M.black, tailG, V(-1.05, .67, 0), [0, 0, 1.1]);
  [1, -1].forEach(s => mk(new CylinderGeometry(.013, .013, .07, 12), M.amber, tailG, V(-1.03, .72, .1 * s), [Math.PI / 2, 0, 0]));
  anchor('rack', tailG, V(-.88, .95, 0));

  // fork outers + clamps
  const forkG = part(sprung, 'fork');
  [1, -1].forEach(s => {
    rod(AF.clone().addScaledVector(FD, .34).setZ(.105 * s), AF.clone().addScaledVector(FD, .9).setZ(.105 * s), .03, M.black, forkG, 20);
    mk(new CylinderGeometry(.031, .031, .012, 20), M.alu, forkG, AF.clone().addScaledVector(FD, .905).setZ(.105 * s), [0, 0, RK]);
  });
  [.62, .84].forEach(t => mk(new RoundedBoxGeometry(.07, .03, .3, 3, .012), M.alu, forkG, AF.clone().addScaledVector(FD, t).add(V(-.02, 0, 0)), [0, 0, RK]));
  anchor('fork', forkG, AF.clone().addScaledVector(FD, .5).setZ(.14));

  // cockpit: headlight, screen, TFT, indicators
  const ckG = part(sprung, 'light', V(.26, .2, 0));
  const HL = V(.575, 1.03, 0);
  mk(new CylinderGeometry(.097, .097, .09, 36), M.black, ckG, HL, [0, 0, Math.PI / 2]);
  const lens = mk(new CircleGeometry(.084, 40), M.lens, ckG, HL.clone().add(V(.047, 0, 0)), [0, Math.PI / 2, 0], false);
  mk(new TorusGeometry(.088, .007, 8, 48), M.drl, ckG, HL.clone().add(V(.048, 0, 0)), [0, Math.PI / 2, 0]);
  mk(new TorusGeometry(.1, .01, 8, 48), M.alu, ckG, HL.clone().add(V(.045, 0, 0)), [0, Math.PI / 2, 0]);
  const visor = new CylinderGeometry(.125, .125, .12, 30, 1, true, Math.PI * .15, Math.PI * .7); visor.rotateZ(Math.PI / 2);
  mk(visor, M.paint, ckG, HL.clone().add(V(-.01, .0, 0)));
  const ws = new CylinderGeometry(.42, .42, .24, 30, 1, true, Math.PI / 2 - .38, .76); ws.translate(-.42, 0, 0);
  mk(ws, M.glass, ckG, V(.525, 1.222, 0), [0, 0, .42], false).renderOrder = 2;
  [1, -1].forEach(s => { rod(V(.49, 1.08, .08 * s), V(.45, 1.16, .1 * s), .007, M.frame, ckG); mk(new CylinderGeometry(.012, .012, .06, 12), M.amber, ckG, V(.54, 1.0, .14 * s), [Math.PI / 2, 0, 0]); });
  const tftPos = V(.415, 1.15, 0), tftN = V(-.87, .5, 0).normalize();
  const tftHouse = mk(new CylinderGeometry(.066, .066, .035, 40), M.black, ckG, tftPos.clone().addScaledVector(tftN, -.02));
  tftHouse.quaternion.setFromUnitVectors(YUP, tftN);
  const tft = mk(new CircleGeometry(.056, 48), M.tft, ckG, tftPos.clone().addScaledVector(tftN, .0), null, false);
  tft.lookAt(tftPos.clone().add(tftN)); tft.userData.hs = 'tft';
  anchor('tft', ckG, tftPos.clone().add(V(0, .07, 0))); anchor('light', ckG, HL.clone().add(V(.06, .08, 0)));

  // handlebar
  const barG = part(sprung, null, V(0, .28, 0));
  rod(V(.372, 1.117, 0), V(.365, 1.175, 0), .02, M.alu, barG);
  const barPts = [V(.27, 1.205, -.41), V(.33, 1.19, -.22), V(.36, 1.18, 0), V(.33, 1.19, .22), V(.27, 1.205, .41)];
  tube(barPts, .012, M.black, barG, false, 40);
  [1, -1].forEach(s => {
    const a = V(.30, 1.198, .3 * s), b = V(.268, 1.206, .42 * s); rod(a, b, .02, M.rubber, barG);
    rod(V(.335, 1.19, .21 * s), V(.39, 1.18, .37 * s), .006, M.alu, barG);
    mk(new RoundedBoxGeometry(.05, .035, .04, 2, .01), M.black, barG, V(.33, 1.215, .19 * s));
    rod(V(.335, 1.2, .2 * s), V(.31, 1.34, .27 * s), .006, M.black, barG);
    const mir = mk(new CylinderGeometry(.06, .06, .018, 30), M.black, barG, V(.305, 1.365, .285 * s), [0, 0, Math.PI / 2]); mir.scale.set(1, 1, .72);
  });
  // footpegs, levers
  [1, -1].forEach(s => { mk(new RoundedBoxGeometry(.06, .022, .1, 2, .006), M.alu, sprung, V(-.12, .37, .2 * s)); rod(V(-.1, .36, .19 * s), V(.06, .38, .2 * s), .006, M.alu, sprung); });

  // front unsprung
  const front = part(bike, 'front', V(.5, 0, 0)); front.position.copy(AF);
  const fWheel = new Group(); front.add(fWheel);
  buildWheel(fWheel, RF, .09, .2667, .16, -1);
  [1, -1].forEach(s => {
    rod(FD.clone().multiplyScalar(-.01).setZ(.105 * s), FD.clone().multiplyScalar(.43).setZ(.105 * s), .022, M.steel, front, 16);
    mk(new RoundedBoxGeometry(.05, .07, .045, 2, .012), M.black, front, V(0, 0, .105 * s));
  });
  const brk = part(front, 'brakes');
  mk(new RoundedBoxGeometry(.075, .09, .035, 2, .012), M.caliper, brk, V(-.13, .08, -.085), [0, 0, .7]);
  anchor('brakes', brk, V(-.1, .12, -.1)); anchor('front', front, V(.05, .3, .07));
  const fen = new CylinderGeometry(RF + .035, RF + .035, .12, 30, 1, true, Math.PI * .58, Math.PI * .6); fen.rotateX(Math.PI / 2);
  mk(fen, M.paint, front);
  [1, -1].forEach(s => rod(V(.0, .05, .07 * s), V(-.05, RF + .02, .065 * s), .006, M.black, front));

  // rear unsprung
  const rear = part(bike, 'rear', V(-.45, 0, 0)); rear.position.copy(AR);
  const rWheel = new Group(); rear.add(rWheel);
  buildWheel(rWheel, RR, .14, .216, .135, 1, true);
  mk(new RoundedBoxGeometry(.07, .08, .035, 2, .012), M.caliper, rear, V(.04, .12, .09), [0, 0, -.4]);
  anchor('rear', rear, V(-.05, .3, .1));

  // swingarm, shock, chain (updated per frame)
  const swing = new Group(); bike.add(swing);
  const pivotL = V(-.2, .47, 0), shockTopL = V(-.16, .66, 0);
  let SWL = 0;
  {
    const pw = sprung.localToWorld(pivotL.clone()); SWL = pw.distanceTo(AR);
    [1, -1].forEach(s => mk(new RoundedBoxGeometry(SWL, .065, .03, 2, .01), M.frame, swing, V(SWL / 2, 0, .1 * s)));
    mk(new BoxGeometry(.06, .05, .2), M.frame, swing, V(.11, 0, 0));
    mk(new CylinderGeometry(.018, .018, .24, 12), M.alu, swing, V(0, 0, 0), [Math.PI / 2, 0, 0]);
  }
  const shock = part(bike, 'shock');
  const shockInner = new Group(); shock.add(shockInner);
  {
    const pts = []; for (let i = 0; i <= 260; i++) { const a = i / 260 * Math.PI * 2 * 9; pts.push(V(Math.cos(a) * .032, .12 + i / 260 * .62, Math.sin(a) * .032)); }
    mk(new TubeGeometry(new CatmullRomCurve3(pts), 400, .0055, 6), M.spring, shockInner);
    mk(new CylinderGeometry(.018, .018, 1, 14), M.steel, shockInner, V(0, .5, 0));
    mk(new CylinderGeometry(.03, .03, .4, 16), M.black, shockInner, V(0, .78, 0));
  }
  anchor('shock', shock, V(0, .5, .06));
  const chainMat = new MeshStandardMaterial({ color: 0x2a2b2e, roughness: .5, metalness: .8 });
  const chainTop = mk(new BoxGeometry(1, .012, .014), chainMat, bike), chainBot = mk(new BoxGeometry(1, .012, .014), chainMat, bike);
  mk(new CylinderGeometry(.045, .045, .02, 18), M.alu, sprung, V(-.1, .4, -.125), [Math.PI / 2, 0, 0]);

  function buildWheel(g, R, W, rimR, discR, discSide, sprocket) {
    const tr = (R - rimR) * .5 + .003, mid = R - tr;
    const ty = mk(new TorusGeometry(mid, tr, 18, 72), M.rubber, g); ty.scale.z = W / (2 * tr);
    const kn = new InstancedMesh(new BoxGeometry(.026, .014, W * .36), M.rubber, 104); kn.castShadow = true;
    const o = new Object3D();
    for (let i = 0; i < 104; i++) { const a = i / 52 * Math.PI, row = i % 2 ? 1 : -1; o.position.set(Math.cos(a) * (R - .004), Math.sin(a) * (R - .004), row * W * .2); o.rotation.set(0, 0, a); o.updateMatrix(); kn.setMatrixAt(i, o.matrix); }
    g.add(kn);
    mk(new TorusGeometry(rimR, .011, 8, 72), M.rim, g);
    mk(new CylinderGeometry(rimR + .006, rimR + .006, W * .62, 72, 1, true), M.rim, g, null, [Math.PI / 2, 0, 0]);
    mk(new CylinderGeometry(.045, .045, .14, 24), M.alu, g, null, [Math.PI / 2, 0, 0]);
    [1, -1].forEach(s => mk(new CylinderGeometry(.064, .064, .008, 24), M.alu, g, V(0, 0, .045 * s), [Math.PI / 2, 0, 0]));
    const n = 36, sp = new InstancedMesh(new CylinderGeometry(.0022, .0022, 1, 5), M.steel, n);
    for (let i = 0; i < n; i++) {
      const s = i % 2 ? 1 : -1, ah = i / n * Math.PI * 2, ar = ah + s * .38;
      const a = V(Math.cos(ah) * .06, Math.sin(ah) * .06, .045 * s), b = V(Math.cos(ar) * (rimR - .004), Math.sin(ar) * (rimR - .004), .006 * s);
      const d = b.clone().sub(a); o.position.copy(a).addScaledVector(d, .5); o.quaternion.setFromUnitVectors(YUP, d.clone().normalize()); o.scale.set(1, d.length(), 1); o.updateMatrix(); sp.setMatrixAt(i, o.matrix);
    }
    o.scale.set(1, 1, 1); g.add(sp);
    mk(new CylinderGeometry(discR, discR, .005, 64), M.disc, g, V(0, 0, .075 * discSide), [Math.PI / 2, 0, 0]);
    if (sprocket) {
      const s = new Shape(); for (let i = 0; i <= 84; i++) { const a = i / 84 * Math.PI * 2, r = i % 2 ? .1 : .094; i ? s.lineTo(Math.cos(a) * r, Math.sin(a) * r) : s.moveTo(Math.cos(a) * r, Math.sin(a) * r); }
      const h = new Shape(); h.absarc(0, 0, .06, 0, Math.PI * 2, true); s.holes.push(h);
      const gg = new ExtrudeGeometry(s, { depth: .006, bevelEnabled: false }); gg.translate(0, 0, -.125);
      mk(gg, M.alu, g);
    }
  }

  // tag meshes with hotspot ids from their part groups
  bike.traverse(o => { if (o.isMesh && !o.userData.hs) { let p = o.parent; while (p && !p.userData.hs && p !== bike) p = p.parent; if (p && p.userData.hs) o.userData.hs = p.userData.hs; } });
  ex.forEach(e => e.base = e.g.position.clone());

  /* ---------- studio + ride world ---------- */
  const studio = new Group(); scene.add(studio);
  mk(new PlaneGeometry(6, 6), new MeshBasicMaterial({ map: floorTex(), transparent: true, depthWrite: false, toneMapped: false }), studio, V(0, -.001, 0), [-Math.PI / 2, 0, 0], false);
  const shadowPlane = mk(new PlaneGeometry(8, 8), new ShadowMaterial({ opacity: .55 }), scene, V(0, 0, 0), [-Math.PI / 2, 0, 0], false); shadowPlane.receiveShadow = true;
  const ringMat = new MeshBasicMaterial({ color: 0xd6f36b, transparent: true, opacity: .35, blending: AdditiveBlending, depthWrite: false });
  const ring = mk(new RingGeometry(1.42, 1.435, 128), ringMat, studio, V(0, .002, 0), [-Math.PI / 2, 0, 0], false);

  const world = new Group(); world.visible = false; scene.add(world);
  const roadT = roadTex(false), dirtT = roadTex(true);
  [roadT, dirtT].forEach(t => t.repeat.set(10, 1));
  const roadMat = new MeshStandardMaterial({ map: roadT, roughness: .95 });
  const road = mk(new PlaneGeometry(60, 4.2), roadMat, world, V(0, -.002, .9), [-Math.PI / 2, 0, 0], false); road.receiveShadow = true;
  const sideMat = new MeshStandardMaterial({ color: 0x1d2219, roughness: 1 });
  [1, -1].forEach(s => mk(new PlaneGeometry(60, 30), sideMat, world, V(0, -.004, .9 + s * 17.1), [-Math.PI / 2, 0, 0], false));
  const treeN = 46, trees = new InstancedMesh(new ConeGeometry(.55, 2.2, 6), new MeshStandardMaterial({ color: 0x23301f, roughness: 1, flatShading: true }), treeN);
  const treeP = []; for (let i = 0; i < treeN; i++) treeP.push({ x: -30 + Math.random() * 60, z: (i % 2 ? 1 : -1) * (3.6 + Math.random() * 9) + .9, s: .7 + Math.random() * .9 });
  world.add(trees);
  const stoneG = new Group(); world.add(stoneG);
  const stoneFace = new MeshBasicMaterial({ map: stoneTex(ctx.next && ctx.next.name, 0) });
  mk(new BoxGeometry(.12, .42, .26), new MeshStandardMaterial({ color: 0xefede6, roughness: .8 }), stoneG, V(0, .21, 0));
  mk(new CylinderGeometry(.13, .13, .12, 24, 1, false, 0, Math.PI), new MeshStandardMaterial({ color: 0xf2c230, roughness: .6 }), stoneG, V(0, .42, 0), [0, 0, Math.PI / 2]);
  mk(new PlaneGeometry(.25, .32), stoneFace, stoneG, V(-.061, .25, 0), [0, -Math.PI / 2, 0], false);
  stoneG.position.set(14, 0, -1.55);
  const dustN = 140, dustGeo = new BufferGeometry(), dustPos = new Float32Array(dustN * 3), dustV = [];
  for (let i = 0; i < dustN; i++) { dustPos[i * 3 + 1] = -5; dustV.push({ x: 0, y: 0, z: 0, l: 0 }); }
  dustGeo.setAttribute('position', new Float32BufferAttribute(dustPos, 3));
  const dust = new Points(dustGeo, new PointsMaterial({ color: 0xb79b74, size: .06, transparent: true, opacity: .55, depthWrite: false }));
  dust.frustumCulled = false; world.add(dust);
  const beam = new SpotLight(0xfff2d8, 0, 0, .42, .5, 1.6); beam.position.copy(HL).add(V(.05, 0, 0)); beam.target.position.set(4, 0, 0);
  ckG.add(beam); ckG.add(beam.target);
  const tailGlow = new PointLight(0xff3020, 0, 1.6, 2); tailGlow.position.set(-1.05, .79, 0); tailG.add(tailGlow);

  /* ---------- measurement lines ---------- */
  const meas = new Group(); meas.visible = false; scene.add(meas);
  const lm = new LineBasicMaterial({ color: 0xd6f36b, transparent: true, opacity: .9 });
  const line = (a, b) => { const g = new BufferGeometry().setFromPoints([a, b]); meas.add(new Line(g, lm)); };
  const zM = .5;
  line(V(-.28, 0, zM), V(-.28, .825 + .3 * 0, zM)); line(V(-.34, .825, zM), V(-.22, .825, zM));
  line(V(.06, 0, zM), V(.06, .23, zM)); line(V(0, .23, zM), V(.12, .23, zM));
  line(V(AR.x, .02, zM), V(AF.x, .02, zM)); line(V(AR.x, 0, zM), V(AR.x, .06, zM)); line(V(AF.x, 0, zM), V(AF.x, .06, zM));
  line(V(-1.05, 1.316, -zM), V(.6, 1.316, -zM)); line(V(.5, 0, -zM), V(.5, 1.316, -zM));
  const measLabels = [['825 mm seat', V(-.28, .5, zM)], ['230 mm', V(.06, .12, zM)], ['1,510 mm wheelbase', V(0, .02, zM)], ['1,316 mm tall', V(.5, .7, -zM)]];

  /* ---------- overlay (pins + labels) ---------- */
  const ov = document.createElement('div'); ov.className = 'b3-ov'; host.appendChild(ov);
  const pins = SPOTS.map((s, i) => {
    const b = document.createElement('button'); b.className = 'b3-pin'; b.type = 'button'; b.dataset.id = s.id;
    b.innerHTML = `<i>${i + 1}</i><span>${s.t}</span>`; b.setAttribute('aria-label', s.t);
    b.addEventListener('click', e => { e.stopPropagation(); api.focus(s.id); ctx.onSpot && ctx.onSpot(s.id); });
    ov.appendChild(b); return { s, b };
  });
  const mls = measLabels.map(([t, p]) => { const d = document.createElement('span'); d.className = 'b3-ml'; d.textContent = t; ov.appendChild(d); return { d, p }; });

  /* ---------- state ---------- */
  const st = {
    az: .95, po: 1.3, r: 4.2, tgt: V(0, .62, 0), vaz: 0, vpo: 0,
    tw: null, auto: ctx.reduced ? false : true, idleT: 0, pov: false, povYaw: 0, povPitch: 0,
    explode: 0, exT: 0, pinsOn: false, measOn: false, lights: false, night: false, nightT: 0,
    running: false, startT: -9, rpm: 0, thr: 0, thrIn: false, brkIn: false, speed: 0, gear: 0, trip: 0, dist: 0,
    ride: false, dirt: false, sound: true, bounceT: -9, cf: SAG, cr: SAG, bfF: 0, bfR: 0,
    paint: { from: new Color(P0.body), to: new Color(P0.body), af: new Color(P0.acc), at: new Color(P0.acc), t: 1, rough: P0.rough, coat: P0.coat },
    teleT: 0, tftT: 0, stoneKm: null, focus: null, raf: 0, run: true, last: performance.now(), wheelA: 0
  };
  const snd = new Sound();
  const presets = {
    'three': { az: .95, po: 1.3, r: 4.2, t: V(0, .62, 0) }, side: { az: Math.PI / 2, po: 1.45, r: 4.0, t: V(0, .62, 0) },
    left: { az: -Math.PI / 2, po: 1.45, r: 4.0, t: V(0, .62, 0) }, front: { az: 0, po: 1.4, r: 3.6, t: V(0, .66, 0) },
    rear: { az: Math.PI, po: 1.3, r: 3.6, t: V(0, .66, 0) }, top: { az: Math.PI / 2, po: .12, r: 4.4, t: V(0, .5, 0) },
    chase: { az: 2.35, po: 1.2, r: 4.6, t: V(.4, .7, 0) }
  };
  function tweenTo(p, dur = .9) { st.pov = false; st.tw = { a: { az: st.az, po: st.po, r: st.r, t: st.tgt.clone() }, b: p, t: 0, d: dur }; let d = p.az - st.az; while (d > Math.PI) d -= Math.PI * 2; while (d < -Math.PI) d += Math.PI * 2; st.tw.b = { ...p, az: st.az + d }; }

  /* ---------- input ---------- */
  const ptrs = new Map(); let downAt = null, moved = 0, lastTap = 0, pinch0 = 0;
  canvas.style.touchAction = 'none';
  canvas.addEventListener('pointerdown', e => { canvas.setPointerCapture(e.pointerId); ptrs.set(e.pointerId, { x: e.clientX, y: e.clientY }); downAt = { x: e.clientX, y: e.clientY, t: performance.now() }; moved = 0; st.idleT = 0; st.tw = null; if (ptrs.size === 2) { const [a, b] = [...ptrs.values()]; pinch0 = Math.hypot(a.x - b.x, a.y - b.y); } });
  canvas.addEventListener('pointermove', e => {
    const p = ptrs.get(e.pointerId); if (!p) return; const dx = e.clientX - p.x, dy = e.clientY - p.y; p.x = e.clientX; p.y = e.clientY; moved += Math.abs(dx) + Math.abs(dy);
    if (ptrs.size === 1) {
      if (st.pov) { st.povYaw = clamp(st.povYaw - dx * .004, -1.2, 1.2); st.povPitch = clamp(st.povPitch - dy * .003, -.5, .4); }
      else { st.vaz = -dx * .0085; st.vpo = -dy * .0065; st.az += st.vaz; st.po = clamp(st.po + st.vpo, .1, 1.62); }
    } else if (ptrs.size === 2 && !st.pov) { const [a, b] = [...ptrs.values()]; const d = Math.hypot(a.x - b.x, a.y - b.y); if (pinch0) st.r = clamp(st.r * pinch0 / d, 1.1, 8); pinch0 = d; }
  });
  const up = e => {
    ptrs.delete(e.pointerId); if (ptrs.size < 2) pinch0 = 0;
    if (downAt && moved < 8 && performance.now() - downAt.t < 350) {
      const now = performance.now(); if (now - lastTap < 320) { api.preset('three'); lastTap = 0; } else { lastTap = now; pick(e); }
    }
    downAt = null;
  };
  canvas.addEventListener('pointerup', up); canvas.addEventListener('pointercancel', up);
  canvas.addEventListener('wheel', e => { e.preventDefault(); if (!st.pov) { st.r = clamp(st.r * (1 + e.deltaY * .0012), 1.1, 8); st.tw = null; st.idleT = 0; } }, { passive: false });
  const ray = new Raycaster();
  function pick(e) {
    const rc = canvas.getBoundingClientRect(); ray.setFromCamera(new Vector2((e.clientX - rc.left) / rc.width * 2 - 1, -(e.clientY - rc.top) / rc.height * 2 + 1), camera);
    const hit = ray.intersectObject(bike, true).find(h => h.object.userData.hs);
    if (hit) { api.focus(hit.object.userData.hs); ctx.onSpot && ctx.onSpot(hit.object.userData.hs); }
  }

  /* ---------- TFT ---------- */
  function drawTFT(now) {
    const g = tftCanvas.getContext('2d'), W = 512, c = W / 2;
    g.clearRect(0, 0, W, W); g.save(); g.beginPath(); g.arc(c, c, c, 0, 7); g.clip();
    g.fillStyle = '#050607'; g.fillRect(0, 0, W, W);
    const on = st.running, since = (now - st.startT) / 1000;
    if (!on) { const gr = g.createLinearGradient(0, 0, W, W); gr.addColorStop(0, 'rgba(255,255,255,.06)'); gr.addColorStop(.5, 'rgba(255,255,255,0)'); g.fillStyle = gr; g.fillRect(0, 0, W, W); g.restore(); tftTex.needsUpdate = true; return; }
    const sweep = since < 1.4 ? Math.sin(Math.min(1, since / 1.4) * Math.PI) : null;
    const rpmF = sweep != null ? sweep : st.rpm / 9000;
    g.lineWidth = 26; g.lineCap = 'round'; g.strokeStyle = '#1c1f24'; g.beginPath(); g.arc(c, c, c - 34, Math.PI * .75, Math.PI * 2.25); g.stroke();
    g.strokeStyle = rpmF > .92 ? '#ff5d50' : '#d6f36b'; g.beginPath(); g.arc(c, c, c - 34, Math.PI * .75, Math.PI * (.75 + 1.5 * clamp(rpmF, 0, 1))); g.stroke();
    g.fillStyle = '#ff5d50'; g.beginPath(); g.arc(c, c, c - 34, Math.PI * (.75 + 1.5 * .92), Math.PI * 2.25); g.arc(c, c, c - 50, Math.PI * 2.25, Math.PI * (.75 + 1.5 * .92), true); g.globalAlpha = .35; g.fill(); g.globalAlpha = 1;
    g.textAlign = 'center'; g.fillStyle = '#eef0f2';
    const D = getD();
    if (st.ride || st.speed > .5) {
      g.font = '900 170px "Big Shoulders Display", Geist, sans-serif'; g.fillText(String(Math.round(st.speed)), c, c + 40);
      g.font = '600 30px Geist, sans-serif'; g.fillStyle = '#a3a8b0'; g.fillText('km/h', c, c + 84);
      g.fillStyle = '#d6f36b'; g.font = '800 30px Geist, sans-serif'; g.fillText(st.dirt ? 'ECO' : 'PERFORMANCE', c, c - 112);
      g.fillStyle = '#a3a8b0'; g.font = '500 26px Geist, sans-serif'; g.fillText('TRIP ' + st.trip.toFixed(2) + ' km', c, c + 140);
    } else {
      const d = new Date(); g.font = '600 32px Geist, sans-serif'; g.fillStyle = '#a3a8b0'; g.fillText(String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0'), c, c - 112);
      g.fillStyle = '#eef0f2'; g.font = '900 92px "Big Shoulders Display", Geist, sans-serif'; g.fillText(D.odo != null ? Math.round(D.odo).toLocaleString('en-IN') : '—', c, c + 10);
      g.font = '600 24px Geist, sans-serif'; g.fillStyle = '#a3a8b0'; g.fillText('ODO km', c, c + 44);
      g.fillStyle = '#d6f36b'; g.font = '700 28px Geist, sans-serif'; g.fillText(D.range != null ? 'RANGE ' + Math.round(D.range) + ' km' : 'RANGE —', c, c + 92);
      if (D.next) { g.fillStyle = '#eef0f2'; g.font = '600 24px Geist, sans-serif'; g.fillText('▲ ' + D.next.name + ' · ' + Math.round(D.next.km) + ' km', c, c + 140); }
    }
    g.fillStyle = '#0b0c0e'; g.strokeStyle = '#d6f36b'; g.lineWidth = 4; g.beginPath(); g.arc(c + 150, c + 10, 34, 0, 7); g.fill(); g.stroke();
    g.fillStyle = '#d6f36b'; g.font = '900 46px "Big Shoulders Display", Geist, sans-serif'; g.fillText(st.gear ? String(st.gear) : 'N', c + 150, c + 26);
    const fl = D.fuelFrac != null ? D.fuelFrac : .6; for (let i = 0; i < 8; i++) { g.fillStyle = i < Math.round(fl * 8) ? (fl < .2 ? '#f5a524' : '#eef0f2') : '#24262b'; g.fillRect(c - 196 + i * 11, c - 14 - i * 4, 8, 24 + i * 4); }
    g.restore(); tftTex.needsUpdate = true;
  }

  let dC = null, dT = 0;
  const getD = () => { const n = performance.now(); if (!dC || n - dT > 2000) { dT = n; try { dC = ctx.data ? ctx.data() || {} : {}; } catch (e) { dC = {}; } } return dC; };
  /* ---------- per-frame ---------- */
  const dummy = new Object3D(), tmp = V(0, 0, 0), tmp2 = V(0, 0, 0);
  function groundH(x, k) { if (!st.dirt) return Math.sin(x * 2.1) * .002; return (Math.sin(x * 1.7) * .018 + Math.sin(x * 4.3 + 1) * .011 + Math.max(0, Math.sin(x * .45)) ** 8 * .06) * k; }
  function frame(now) {
    st.raf = st.run ? requestAnimationFrame(frame) : 0;
    let dt = Math.min(.05, (now - st.last) / 1000); st.last = now;
    // camera
    if (st.tw) { st.tw.t += dt / st.tw.d; const k = ease(Math.min(1, st.tw.t)), a = st.tw.a, b = st.tw.b; st.az = lerp(a.az, b.az, k); st.po = lerp(a.po, b.po, k); st.r = lerp(a.r, b.r, k); st.tgt.lerpVectors(a.t, b.t, k); if (st.tw.t >= 1) st.tw = null; }
    else if (!ptrs.size && !st.pov) { st.az += st.vaz; st.po = clamp(st.po + st.vpo, .1, 1.62); st.vaz *= .93; st.vpo *= .9; st.idleT += dt; if (st.auto && st.idleT > 3) st.az += dt * .22 * Math.min(1, (st.idleT - 3) / 1.5); }
    const asp = camera.aspect, fit = Math.pow(Math.max(1, 1.2 / asp), .85);
    if (st.pov) {
      const eye = sprung.localToWorld(V(-.24, 1.53, 0)); camera.position.copy(eye);
      const look = sprung.localToWorld(V(1.4, .74 + st.povPitch * 1.4, st.povYaw * 1.6)); camera.lookAt(look);
    } else {
      const r = st.r * fit; camera.position.set(st.tgt.x + r * Math.sin(st.po) * Math.cos(st.az), st.tgt.y + r * Math.cos(st.po), st.tgt.z + r * Math.sin(st.po) * Math.sin(st.az));
      if (camera.position.y < .05) camera.position.y = .05; camera.lookAt(st.tgt);
    }
    // paint
    if (st.paint.t < 1) { st.paint.t = Math.min(1, st.paint.t + dt / .7); const k = ease(st.paint.t); M.paint.color.lerpColors(st.paint.from, st.paint.to, k); M.acc.color.lerpColors(st.paint.af, st.paint.at, k); }
    // explode
    st.exT += (st.explode - st.exT) * Math.min(1, dt * 6);
    ex.forEach(e => e.g.position.copy(e.base).addScaledVector(e.off, st.exT));
    // engine & ride
    const run = st.running;
    st.thr += ((st.thrIn && run ? 1 : 0) - st.thr) * Math.min(1, dt * (st.thrIn ? 5 : 8));
    if (st.ride && run) {
      const vmax = [0, 45, 70, 92, 112, 128, 140];
      if (!st.gear) st.gear = 1;
      let a = st.thr * 13 * (1 - st.speed / 148) - .8 - .0007 * st.speed * st.speed - (st.thr < .05 ? 1.2 : 0) - (st.brkIn ? 22 : 0);
      st.speed = Math.max(0, st.speed + a * dt);
      let rpmT = 1400 + st.speed / vmax[st.gear] * 7600;
      if (rpmT > 8300 && st.gear < 6 && st.thr > .3) { st.gear++; st.rpm *= .72; }
      else if (rpmT < 3000 && st.gear > 1 && st.thr > .2) st.gear--;
      else if (st.speed < 4 && st.gear > 1) st.gear = 1;
      rpmT = Math.min(9100, 1400 + st.speed / vmax[st.gear] * 7600 + (st.speed < 6 ? st.thr * 3000 : 0));
      st.rpm += (rpmT - st.rpm) * Math.min(1, dt * 7);
    } else {
      st.speed = Math.max(0, st.speed - 30 * dt); if (!st.ride) st.gear = 0;
      const rpmT = run ? 1400 + st.thr * 7700 : 0; st.rpm += (rpmT - st.rpm) * Math.min(1, dt * (rpmT > st.rpm ? 7 : 3));
      if (st.rpm > 8900) st.rpm -= 900 * Math.random();
    }
    const ms = st.speed / 3.6, dd = ms * dt; st.dist += dd; st.trip += dd / 1000;
    snd.update(Math.max(st.rpm, 600), st.thr);
    // wheels
    st.wheelA -= dd / RR;
    fWheel.rotation.z = st.wheelA * RR / RF; rWheel.rotation.z = st.wheelA;
    // suspension
    const hF = st.ride ? groundH(st.dist + WB, 1) : 0, hR = st.ride ? groundH(st.dist, 1) : 0;
    st.bfF += (hF - st.bfF) * Math.min(1, dt * 4); st.bfR += (hR - st.bfR) * Math.min(1, dt * 4);
    const bt = (now - st.bounceT) / 1000, bounce = bt < 2.4 ? Math.sin(bt * 7) * Math.exp(-bt * 1.6) * .11 : 0;
    const dive = st.brkIn && st.speed > 1 ? .09 : 0, squat = st.thr * (st.ride ? .03 : 0);
    const cfT = clamp(SAG + (hF - st.bfF) * 1.4 + dive + bounce, .005, .2), crT = clamp(SAG + (hR - st.bfR) * 1.4 + squat + bounce * .8 - dive * .3, .005, .2);
    st.cf += (cfT - st.cf) * Math.min(1, dt * 12); st.cr += (crT - st.cr) * Math.min(1, dt * 12);
    const dF = hF - (st.cf - SAG) * Math.cos(RK), dR = hR - (st.cr - SAG);
    const vib = run ? Math.sin(now * .001 * (st.rpm / 60) * Math.PI) * .0007 * (1 + st.thr) : 0;
    sprung.position.y = (dF + dR) / 2 + vib; sprung.rotation.z = (dF - dR) / WB;
    front.position.set(AF.x, AF.y + hF, 0); rear.position.set(AR.x, AR.y + hR, 0);
    if (st.exT > .001) { front.position.addScaledVector(V(.5, 0, 0), st.exT); rear.position.addScaledVector(V(-.45, 0, 0), st.exT); }
    // swingarm
    sprung.updateMatrixWorld(true);
    const pv = sprung.localToWorld(tmp.copy(pivotL)), ax = tmp2.copy(AR).setY(AR.y + hR);
    swing.position.copy(pv); swing.rotation.z = Math.atan2(ax.y - pv.y, ax.x - pv.x);
    swing.updateMatrixWorld(true);
    const sb = swing.localToWorld(V(.19, -.045, 0)), stp = sprung.localToWorld(shockTopL.clone()), sd = stp.clone().sub(sb);
    shock.position.copy(sb); shock.quaternion.setFromUnitVectors(YUP, sd.clone().normalize()); shock.scale.set(1, sd.length(), 1);
    const fs = sprung.localToWorld(V(-.1, .4, -.125));
    [[chainTop, .045, .1], [chainBot, -.045, -.1]].forEach(([m, a, b]) => { const p1 = V(fs.x, fs.y + a, -.125), p2 = V(ax.x, ax.y + b, -.125), d = p2.clone().sub(p1); m.position.copy(p1).addScaledVector(d, .5); m.rotation.z = Math.atan2(d.y, d.x); m.scale.x = d.length(); });
    // world
    world.visible = st.ride; studio.visible = !st.ride;
    if (st.ride) {
      const T = st.dirt ? dirtT : roadT; if (roadMat.map !== T) { roadMat.map = T; roadMat.needsUpdate = true; }
      T.offset.x = (st.dist / 6) % 1;
      treeP.forEach((p, i) => { p.x -= dd; if (p.x < -30) { p.x += 60; } dummy.position.set(p.x, 1.1 * p.s, p.z); dummy.scale.setScalar(p.s); dummy.updateMatrix(); trees.setMatrixAt(i, dummy.matrix); });
      trees.instanceMatrix.needsUpdate = true;
      stoneG.position.x -= dd; if (stoneG.position.x < -16) stoneG.position.x = 22;
      const D = getD(); const km = D.next ? Math.max(0, D.next.km - st.trip) : 0, kr = Math.round(km);
      if (D.next && kr !== st.stoneKm) { st.stoneKm = kr; const old = stoneFace.map; stoneFace.map = stoneTex(D.next.name, kr); stoneFace.needsUpdate = true; old && old.dispose(); }
      // dust
      for (let i = 0; i < dustN; i++) {
        const p = dustV[i];
        if (p.l <= 0 && st.dirt && st.speed > 8 && Math.random() < .25 + st.speed / 200) { p.x = AR.x - .1; p.y = .05; p.z = (Math.random() - .5) * .2; p.vx = -ms * .3 - Math.random(); p.vy = .4 + Math.random() * .9; p.vz = (Math.random() - .5) * .8; p.l = .8 + Math.random() * .6; }
        if (p.l > 0) { p.l -= dt; p.x += (p.vx - ms) * dt; p.y += p.vy * dt; p.z += p.vz * dt; p.vy -= .6 * dt; dustPos[i * 3] = p.x; dustPos[i * 3 + 1] = p.l > 0 ? Math.max(0, p.y) : -5; dustPos[i * 3 + 2] = p.z; }
      }
      dustGeo.attributes.position.needsUpdate = true;
      scene.fog = scene.fog || new Fog(0x0b0c0e, 7, 26);
    } else { scene.fog = null; ring.material.opacity = .22 + Math.sin(now * .002) * .12; }
    // lights / night
    st.nightT += ((st.night ? 1 : 0) - st.nightT) * Math.min(1, dt * 3);
    const n = st.nightT; key.intensity = 2.4 * (1 - n * .88); hemi.intensity = .55 * (1 - n * .8); fill.intensity = .6 * (1 - n * .7); rim.intensity = .9 * (1 - n * .5); scene.environmentIntensity = .75 * (1 - n * .8);
    const lit = st.lights || st.night || run;
    M.drl.emissiveIntensity += ((lit ? 3 : 0) - M.drl.emissiveIntensity) * Math.min(1, dt * 6);
    M.lens.emissiveIntensity += (((st.lights || st.night) ? 2.2 : run ? .5 : 0) - M.lens.emissiveIntensity) * Math.min(1, dt * 6);
    beam.intensity = (st.lights || st.night) ? 14 + n * 30 : 0;
    M.tail.emissiveIntensity = lit ? (st.brkIn ? 6 : 2.2) : .15; tailGlow.intensity = lit ? (st.brkIn ? 1.6 : .5) : 0;
    const blink = st.hazard && (now / 450 | 0) % 2; M.amber.emissiveIntensity = blink ? 4 : .05;
    // TFT
    st.tftT -= dt; if (st.tftT <= 0) { drawTFT(now); st.tftT = run ? .08 : 1; }
    // overlay
    const rc = host.getBoundingClientRect(), W = rc.width, H = rc.height;
    pins.forEach(({ s, b }) => {
      const a = anchors[s.id]; if (!a) return; a.getWorldPosition(tmp); tmp.project(camera);
      const vis = st.pinsOn && tmp.z < 1 && !st.pov;
      b.style.transform = `translate(${(tmp.x * .5 + .5) * W}px,${(-tmp.y * .5 + .5) * H}px)`; b.classList.toggle('on', vis); b.classList.toggle('sel', st.focus === s.id);
    });
    meas.visible = st.measOn && !st.pov;
    mls.forEach(({ d, p }) => { tmp.copy(p).project(camera); d.style.transform = `translate(${(tmp.x * .5 + .5) * W}px,${(-tmp.y * .5 + .5) * H}px)`; d.classList.toggle('on', meas.visible && tmp.z < 1); });
    renderer.render(scene, camera);
    st.teleT -= dt; if (st.teleT <= 0 && ctx.onTele) { st.teleT = .08; ctx.onTele({ running: run, speed: st.speed, gear: st.gear, rpm: st.rpm, trip: st.trip, thr: st.thr }); }
  }

  function resize() { const w = host.clientWidth || 1, h = host.clientHeight || 1; renderer.setSize(w, h, false); camera.aspect = w / h; camera.updateProjectionMatrix(); }
  const ro = new ResizeObserver(resize); ro.observe(host); resize();
  const onVis = () => { if (document.hidden) api.pause(); else if (st.wasRun) api.resume(); };
  document.addEventListener('visibilitychange', onVis);

  const api = {
    preset(id) { if (id === 'rider') { st.tw = null; st.pov = true; st.povYaw = 0; st.povPitch = 0; st.focus = null; return; } const p = presets[id]; if (p) { st.focus = null; tweenTo(p); } },
    focus(id) { const s = SPOTS.find(x => x.id === id), a = anchors[id]; if (!s || !a) return; st.focus = id; a.getWorldPosition(tmp); st.idleT = -6; tweenTo({ az: s.az, po: s.po, r: s.r, t: tmp.clone().lerp(V(0, .6, 0), .25) }, 1); },
    clearFocus() { st.focus = null; },
    setColour(name) { const p = PAINTS[name]; if (!p) return; st.paint.from.copy(M.paint.color); st.paint.af.copy(M.acc.color); st.paint.to.set(p.body); st.paint.at.set(p.acc); st.paint.t = 0; M.paint.roughness = p.rough; M.paint.clearcoat = p.coat; M.seat.color.set(p.seat); },
    setExplode(v) { st.explode = clamp(v, 0, 1); if (v > 0 && st.ride) api.setRide(false); },
    setPins(v) { st.pinsOn = !!v; }, setMeasure(v) { st.measOn = !!v; }, setAuto(v) { st.auto = !!v; st.idleT = 3; },
    setLights(v) { st.lights = !!v; }, setNight(v) { st.night = !!v; }, setHazard(v) { st.hazard = !!v; },
    bounce() { st.bounceT = performance.now(); },
    setEngine(v) {
      if (v && !st.running) { st.running = true; st.startT = performance.now(); if (st.sound) snd.start(); }
      else if (!v && st.running) { st.running = false; st.thrIn = false; snd.stop(); if (st.ride) api.setRide(false); }
      return st.running;
    },
    setSound(v) { st.sound = !!v; if (v && st.running) snd.start(); else snd.stop(); },
    throttle(v) { st.thrIn = !!v && st.running; st.idleT = 0; },
    brake(v) { st.brkIn = !!v; },
    setRide(v) { st.ride = !!v; if (st.ride) { api.setEngine(true); st.explode = 0; st.trip = 0; st.stoneKm = null; stoneG.position.x = 14; if (!st.pov) tweenTo(presets.chase, 1.1); } else { st.thrIn = false; if (!st.pov) tweenTo(presets.three, 1); } },
    setDirt(v) { st.dirt = !!v; },
    state: () => ({ ride: st.ride, running: st.running, pov: st.pov }),
    snapshot() { renderer.render(scene, camera); return canvas.toDataURL('image/png'); },
    pause() { st.wasRun = st.run; st.run = false; if (st.raf) cancelAnimationFrame(st.raf); st.raf = 0; if (snd.on) { snd.stop(); st.sndWas = true; } },
    resume() { if (st.raf) return; st.run = true; st.wasRun = true; st.last = performance.now(); st.raf = requestAnimationFrame(frame); if (st.sndWas && st.running && st.sound) snd.start(); st.sndWas = false; },
    setData(fn) { ctx.data = fn; dC = null; st.tftT = 0; }
  };
  st.raf = requestAnimationFrame(frame); st.wasRun = true;
  return api;
}

window.Bike3D = { mount, PAINTS, SPOTS };
