class_name HouseKit
extends RefCounted
## Builds enterable houses from modular pieces, driven by a blueprint
## (Registry.houses). Pieces: foundation + entry step, floor slabs (with stair
## holes), finished floors, exterior and interior walls with door / window
## openings, door and window frames, glass, open door leaves, ramp-collision
## stairs with real steps, railings, flat or gable roofs, furniture props and
## ceiling lamps.
##
## Real-world scale (character = 1.8 m):
##   storey 3.2 m (2.8 m clear + 0.2 m slab + finish) · wall 0.2 m thick
##   exterior door 1.0 × 2.1 m · interior door 0.9 × 2.1 m
##   window 1.2 × 1.25 m with the sill at 0.9 m · 18 stair steps of 17.8 × 28 cm
##
## Collision rules (so nobody sticks, falls or passes through walls):
##   * every solid wall piece gets one box of the FULL wall thickness;
##   * door openings are 1.0 / 0.9 m wide for a 0.68 m capsule, leaves don't collide;
##   * stairs collide as one smooth ramp (32.6°, under the 48° floor limit);
##     the visual steps sit on it;
##   * glass collides, so you can't walk through windows; openings above the
##     stairs are cut out of the upper slab and fenced with a railing.

const STORY := 3.2
const SLAB := 0.2
const T := 0.2
const DOOR_W := 1.0
const IDOOR_W := 0.9
const DOOR_H := 2.1
const WIN_W := 1.2
const WIN_H := 1.25
const SILL := 0.9
const STEPS := 18
const TREAD := 0.28

static var _m := {}

static func _tex(n: String) -> Texture2D:
	var p := "res://assets/battle/%s.jpg" % n
	return load(p) if ResourceLoader.exists(p) else null

static func _mk(albedo: String, tint: Color, rough: float, metal := 0.0, normal := "", uv_scale := 1.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = tint
	m.roughness = rough
	m.metallic = metal
	if albedo != "":
		m.albedo_texture = _tex(albedo)
	if normal != "":
		m.normal_enabled = true
		m.normal_texture = _tex(normal)
		m.normal_scale = 0.6
	m.uv1_scale = Vector3.ONE * uv_scale
	m.texture_filter = BaseMaterial3D.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS_ANISOTROPIC
	return m

## Shared kit materials (created once).
static func mats() -> Dictionary:
	if not _m.is_empty():
		return _m
	_m.plaster = _mk("plaster", Color(1, 1, 1), 0.92, 0.0, "plaster_n")
	_m.plaster_cream = _mk("plaster", Color(0.98, 0.9, 0.74), 0.9, 0.0, "plaster_n")
	_m.plaster_white = _mk("plaster", Color(0.93, 0.93, 0.92), 0.9, 0.0, "plaster_n")
	_m.plaster_terracotta = _mk("plaster", Color(0.86, 0.56, 0.42), 0.9, 0.0, "plaster_n")
	_m.brick = _mk("brick", Color(1, 1, 1), 0.88, 0.0, "brick_n")
	_m.wood = _mk("wood", Color(1, 1, 1), 0.7, 0.0, "wood_n")
	_m.tile = _mk("tile", Color(1, 1, 1), 0.35, 0.0, "tile_n")
	_m.roof = _mk("roof", Color(1, 1, 1), 0.8, 0.0, "roof_n")
	_m.concrete = _mk("concrete", Color(0.7, 0.7, 0.7), 0.95, 0.0, "concrete_n")
	_m.wood_dark = _mk("wood", Color(0.45, 0.32, 0.25), 0.6, 0.0, "wood_n")
	_m.frame_white = _mk("", Color(0.95, 0.95, 0.93), 0.45)
	_m.metal = _mk("", Color(0.62, 0.63, 0.66), 0.3, 0.9)
	_m.black = _mk("", Color(0.04, 0.04, 0.05), 0.5)
	_m.white = _mk("", Color(0.94, 0.94, 0.92), 0.4)
	_m.stone = _mk("concrete", Color(0.25, 0.25, 0.27), 0.3, 0.1)
	_m.mattress = _mk("", Color(0.9, 0.9, 0.88), 0.95)
	_m.fabric_red = _mk("", Color(0.5, 0.12, 0.13), 0.95)
	_m.fabric_blue = _mk("", Color(0.16, 0.24, 0.42), 0.95)
	_m.fabric_grey = _mk("", Color(0.35, 0.35, 0.38), 0.95)
	_m.plant = _mk("", Color(0.16, 0.36, 0.14), 0.9)
	var g := StandardMaterial3D.new()
	g.albedo_color = Color(0.55, 0.7, 0.8, 0.28)
	g.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	g.roughness = 0.04
	g.metallic = 0.3
	g.cull_mode = BaseMaterial3D.CULL_DISABLED
	_m.glass = g
	var lamp := StandardMaterial3D.new()
	lamp.albedo_color = Color(1, 0.95, 0.85)
	lamp.emission_enabled = true
	lamp.emission = Color(1, 0.88, 0.7)
	lamp.emission_energy_multiplier = 3.0
	_m.lamp = lamp
	return _m

static func _mat(key: String) -> Material:
	var m := mats()
	return m.get(key, m.plaster)

# =====================================================================
## Builds blueprint `bp` into `b` at transform `xf` (origin = centre of the
## footprint at finished-floor height). Returns info for gameplay:
## {loot: Array[Vector3], lamps: Array[Vector3], doors: Array[Vector3] (outside
## points in front of exterior doors), size: Vector2, stairs: Array}
func build(b: MeshBuilder, xf: Transform3D, bp: Dictionary) -> Dictionary:
	var w: float = float(bp.size[0])
	var d: float = float(bp.size[1])
	var floors: int = int(bp.get("floors", 1))
	var ext: String = str(bp.get("exterior", "plaster_cream"))
	var floor_mat: String = str(bp.get("floor_mat", "wood"))
	var info := {"loot": [], "lamps": [], "doors": [], "size": Vector2(w, d), "stairs": [], "xf": xf}
	var holes := {}   # floor index -> Array[Rect2] (house xz) cut out of that floor's slab
	for s in bp.get("stairs", []):
		var r := _stair_rect(s)
		var top := int(s.get("floor", 0)) + 1
		if not holes.has(top):
			holes[top] = []
		holes[top].append(r)
	_foundation(b, xf, w, d)
	for f in floors:
		var y0 := f * STORY
		_floor(b, xf, w, d, y0, f, floor_mat, holes.get(f, []))
		_ext_walls(b, xf, bp, w, d, f, ext, info)
		for iw in bp.get("walls", []):
			if int(iw.get("floor", 0)) == f:
				_int_wall(b, xf, iw, y0)
	for s in bp.get("stairs", []):
		_stairs(b, xf, s, info)
	for f in range(1, floors):
		for r in holes.get(f, []):
			_railing(b, xf, r, f * STORY, w, d, bp)
	_roof(b, xf, bp, w, d, floors, ext)
	for p in bp.get("props", []):
		prop(b, xf, str(p.id), Vector3(float(p.pos[0]), int(p.get("floor", 0)) * STORY, float(p.pos[1])), deg_to_rad(float(p.get("rot", 0))))
	for l in bp.get("lamps", []):
		var y: float = int(l[2]) * STORY + STORY - SLAB
		var lp := Vector3(float(l[0]), y, float(l[1]))
		b.box(xf * Transform3D(Basis(), lp - Vector3(0, 0.03, 0)), Vector3(0.5, 0.05, 0.5), "lamp", _mat("lamp"), false)
		info.lamps.append(xf * (lp - Vector3(0, 0.35, 0)))
	for l in bp.get("loot", []):
		info.loot.append(xf * Vector3(float(l[0]), int(l[2]) * STORY + 0.15, float(l[1])))
	return info

# ------------------------------------------------------------------ pieces
func _foundation(b: MeshBuilder, xf: Transform3D, w: float, d: float) -> void:
	# deep plinth so sloped ground never shows a gap under the house
	b.box(xf * Transform3D(Basis(), Vector3(0, -0.75, 0)), Vector3(w + 0.3, 1.5, d + 0.3), "concrete", _mat("concrete"), true, 3.0)

func _floor(b: MeshBuilder, xf: Transform3D, w: float, d: float, y0: float, f: int, fm: String, cut: Array) -> void:
	var inner := Rect2(-w / 2 + T, -d / 2 + T, w - 2 * T, d - 2 * T)
	var rects := [inner]
	for h in cut:
		var out := []
		for r in rects:
			out.append_array(_subtract(r, h))
		rects = out
	for r in rects:
		var c := Vector3(r.position.x + r.size.x / 2, 0, r.position.y + r.size.y / 2)
		if f > 0:
			# structural slab (its underside is the ceiling of the floor below)
			b.box(xf * Transform3D(Basis(), c + Vector3(0, y0 - SLAB / 2 - 0.01, 0)), Vector3(r.size.x, SLAB, r.size.y), "plaster", _mat("plaster"), true)
		# finished floor (wood / tile), thin and without collision
		b.box(xf * Transform3D(Basis(), c + Vector3(0, y0 - 0.004, 0)), Vector3(r.size.x, 0.012, r.size.y), fm, _mat(fm), false, 2.0)

## Rect a minus rect h → up to four rects.
static func _subtract(a: Rect2, h: Rect2) -> Array:
	if not a.intersects(h):
		return [a]
	var res := []
	var x0 := a.position.x
	var x1 := a.end.x
	var z0 := a.position.y
	var z1 := a.end.y
	var hx0 := maxf(h.position.x, x0)
	var hx1 := minf(h.end.x, x1)
	var hz0 := maxf(h.position.y, z0)
	var hz1 := minf(h.end.y, z1)
	if hz0 > z0:
		res.append(Rect2(x0, z0, x1 - x0, hz0 - z0))
	if hz1 < z1:
		res.append(Rect2(x0, hz1, x1 - x0, z1 - hz1))
	if hx0 > x0:
		res.append(Rect2(x0, hz0, hx0 - x0, hz1 - hz0))
	if hx1 < x1:
		res.append(Rect2(hx1, hz0, x1 - hx1, hz1 - hz0))
	return res

## Local frame of an exterior side: +X runs along the wall, +Z points outside.
static func side_frame(side: String, w: float, d: float) -> Array:
	match side:
		"n":
			return [Transform3D(Basis(Vector3.UP, PI), Vector3(0, 0, -d / 2 + T / 2)), -w / 2, w / 2, -1.0]
		"e":
			return [Transform3D(Basis(Vector3.UP, PI / 2), Vector3(w / 2 - T / 2, 0, 0)), -(d / 2 - T), d / 2 - T, -1.0]
		"w":
			return [Transform3D(Basis(Vector3.UP, -PI / 2), Vector3(-w / 2 + T / 2, 0, 0)), -(d / 2 - T), d / 2 - T, 1.0]
		_:
			return [Transform3D(Basis(), Vector3(0, 0, d / 2 - T / 2)), -w / 2, w / 2, 1.0]

func _ext_walls(b: MeshBuilder, xf: Transform3D, bp: Dictionary, w: float, d: float, f: int, ext: String, info: Dictionary) -> void:
	var y0 := f * STORY
	for side in ["s", "n", "e", "w"]:
		var fr: Array = side_frame(side, w, d)
		var lxf: Transform3D = xf * (fr[0] as Transform3D).translated_local(Vector3(0, y0, 0))
		var sign: float = fr[3]
		var ops := []
		for o in bp.get("openings", []):
			if str(o.side) != side or int(o.get("floor", 0)) != f:
				continue
			var at: float = float(o.at) * sign
			if str(o.type) == "door":
				ops.append({"c": at, "w": DOOR_W, "b": 0.0, "t": DOOR_H, "kind": "door"})
				var out_p: Vector3 = lxf * Vector3(at, 0, 1.4)
				info.doors.append(out_p)
			else:
				ops.append({"c": at, "w": float(o.get("width", WIN_W)), "b": SILL, "t": SILL + WIN_H, "kind": "window"})
		wall(b, lxf, fr[1], fr[2], STORY, ops, ext, "plaster", true)
		# entry step + canopy at each ground-floor exterior door
		if f == 0:
			for op in ops:
				if op.kind == "door":
					b.box(lxf * Transform3D(Basis(), Vector3(op.c, -0.09, T / 2 + 0.4)), Vector3(op.w + 0.6, 0.18, 0.8), "concrete", _mat("concrete"), true, 2.0)
					b.box(lxf * Transform3D(Basis(), Vector3(op.c, DOOR_H + 0.35, T / 2 + 0.5)), Vector3(op.w + 0.9, 0.1, 1.0), "concrete", _mat("concrete"), false, 2.0)
					for sx in [-1.0, 1.0]:
						b.box(lxf * Transform3D(Basis(), Vector3(op.c + sx * (op.w / 2 + 0.35), DOOR_H + 0.2, T / 2 + 0.25)), Vector3(0.06, 0.22, 0.5), "metal", _mat("metal"), false)
		# trim: a base course and a band at every upper floor level
		var trim_y := 0.15 if f == 0 else -0.05
		var trim_h := 0.3 if f == 0 else 0.16
		var cuts := []
		for op in ops:
			if op.kind == "door" and f == 0:
				cuts.append(Vector2(op.c - op.w / 2, op.c + op.w / 2))
		cuts.sort_custom(func(p, q): return p.x < q.x)
		var x0: float = fr[1] - 0.03
		for ct in cuts:
			if ct.x > x0:
				b.box(lxf * Transform3D(Basis(), Vector3((x0 + ct.x) / 2, trim_y, T / 2 + 0.03)), Vector3(ct.x - x0, trim_h, 0.06), "concrete", _mat("concrete"), false, 2.0)
			x0 = ct.y
		var x1: float = fr[2] + 0.03
		if x1 > x0:
			b.box(lxf * Transform3D(Basis(), Vector3((x0 + x1) / 2, trim_y, T / 2 + 0.03)), Vector3(x1 - x0, trim_h, 0.06), "concrete", _mat("concrete"), false, 2.0)

## A straight wall in a local frame (+X along it, +Z = side A). Builds the solid
## pieces around the openings, two finish layers (side A material / side B
## material), one full-thickness collision box per piece, frames, glass and
## door leaves.
func wall(b: MeshBuilder, lxf: Transform3D, a0: float, a1: float, h: float, ops: Array, mat_a: String, mat_b: String, exterior: bool) -> void:
	ops = ops.duplicate()
	ops.sort_custom(func(p, q): return p.c < q.c)
	var cur := a0
	for op in ops:
		var l: float = op.c - op.w / 2
		var r: float = op.c + op.w / 2
		_piece(b, lxf, cur, l, 0.0, h, mat_a, mat_b)
		_piece(b, lxf, l, r, op.t, h, mat_a, mat_b)          # lintel
		if op.b > 0.0:
			_piece(b, lxf, l, r, 0.0, op.b, mat_a, mat_b)    # under the window
		_frame(b, lxf, op, exterior)
		cur = r
	_piece(b, lxf, cur, a1, 0.0, h, mat_a, mat_b)

func _piece(b: MeshBuilder, lxf: Transform3D, x0: float, x1: float, y0: float, y1: float, mat_a: String, mat_b: String) -> void:
	if x1 - x0 < 0.005 or y1 - y0 < 0.005:
		return
	var cx := (x0 + x1) / 2
	var cy := (y0 + y1) / 2
	var size := Vector3(x1 - x0, y1 - y0, T)
	b.box(lxf * Transform3D(Basis(), Vector3(cx, cy, T / 4)), Vector3(size.x, size.y, T / 2), mat_a, _mat(mat_a), false, 3.0)
	b.box(lxf * Transform3D(Basis(), Vector3(cx, cy, -T / 4)), Vector3(size.x, size.y, T / 2), mat_b, _mat(mat_b), false, 3.0)
	var s := BoxShape3D.new()
	s.size = size
	b.add_shape(lxf * Transform3D(Basis(), Vector3(cx, cy, 0)), s)

func _frame(b: MeshBuilder, lxf: Transform3D, op: Dictionary, exterior: bool) -> void:
	var fw := 0.07
	var depth := T + 0.04
	var l: float = op.c - op.w / 2
	var r: float = op.c + op.w / 2
	if op.kind == "door":
		var fm := "wood_dark"
		b.box(lxf * Transform3D(Basis(), Vector3(l + fw / 2, op.t / 2, 0)), Vector3(fw, op.t, depth), fm, _mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(r - fw / 2, op.t / 2, 0)), Vector3(fw, op.t, depth), fm, _mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.t - fw / 2, 0)), Vector3(op.w, fw, depth), fm, _mat(fm), false)
		# leaf, swung open ~100° to the inside (side B) against the wall; no collision
		var hinge := Vector3(l + fw, 0, -T / 2)
		var ang := 1.75
		var dir := Basis(Vector3.UP, ang) * Vector3.RIGHT
		var lw: float = op.w - 2 * fw
		var leaf_xf := Transform3D(Basis(Vector3.UP, ang), hinge + dir * lw / 2 + Vector3(0, (op.t - fw) / 2, 0))
		b.box(lxf * leaf_xf, Vector3(lw, op.t - fw - 0.01, 0.045), "wood", _mat("wood"), false, 1.0)
		var knob := hinge + dir * (lw - 0.08) + Vector3(0, 1.0, 0)
		b.box(lxf * Transform3D(Basis(Vector3.UP, ang), knob), Vector3(0.03, 0.03, 0.14), "metal", _mat("metal"), false)
	else:
		var fm := "frame_white"
		b.box(lxf * Transform3D(Basis(), Vector3(l + fw / 2, (op.b + op.t) / 2, 0)), Vector3(fw, op.t - op.b, depth), fm, _mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(r - fw / 2, (op.b + op.t) / 2, 0)), Vector3(fw, op.t - op.b, depth), fm, _mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.t - fw / 2, 0)), Vector3(op.w, fw, depth), fm, _mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.b + fw / 2, 0)), Vector3(op.w, fw, depth), fm, _mat(fm), false)
		# mullion + transom
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, (op.b + op.t) / 2, 0)), Vector3(0.04, op.t - op.b, 0.05), fm, _mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.b + (op.t - op.b) * 0.68, 0)), Vector3(op.w, 0.04, 0.05), fm, _mat(fm), false)
		# glass collides: no walking through windows
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, (op.b + op.t) / 2, 0)), Vector3(op.w - 2 * fw, op.t - op.b - 2 * fw, 0.012), "glass", _mat("glass"), false)
		var gs := BoxShape3D.new()
		gs.size = Vector3(op.w, op.t - op.b, 0.06)
		b.add_shape(lxf * Transform3D(Basis(), Vector3(op.c, (op.b + op.t) / 2, 0)), gs)
		if exterior:
			b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.b - 0.03, T / 2 + 0.05)), Vector3(op.w + 0.2, 0.06, 0.14), "concrete", _mat("concrete"), false, 1.0)

func _int_wall(b: MeshBuilder, xf: Transform3D, iw: Dictionary, y0: float) -> void:
	var ln: Array = iw.line
	var p0 := Vector2(float(ln[0]), float(ln[1]))
	var p1 := Vector2(float(ln[2]), float(ln[3]))
	var along_x := absf(p1.y - p0.y) < 0.01
	var mid := (p0 + p1) / 2
	var half := p0.distance_to(p1) / 2
	# +X along the wall; for a wall running along z, local +X = world +Z
	var basis := Basis() if along_x else Basis(Vector3.UP, -PI / 2)
	var lxf := xf * Transform3D(basis, Vector3(mid.x, y0, mid.y))
	var ops := []
	for at in iw.get("doors", []):
		var c: float = float(at) - (mid.x if along_x else mid.y)
		ops.append({"c": c, "w": IDOOR_W, "b": 0.0, "t": DOOR_H, "kind": "door"})
	wall(b, lxf, -half, half, STORY - SLAB, ops, "plaster", "plaster", false)

# ------------------------------------------------------------------ stairs
## Stair blueprint: bottom-centre (x, z), climbing direction n/s/e/w, width.
static func _stair_basis(dir: String) -> Basis:
	match dir:
		"s":
			return Basis(Vector3.UP, PI)
		"w":
			return Basis(Vector3.UP, PI / 2)
		"e":
			return Basis(Vector3.UP, -PI / 2)
		_:
			return Basis()

static func _stair_rect(s: Dictionary) -> Rect2:
	var sw: float = float(s.get("width", 1.1))
	var run := STEPS * TREAD
	var bs := _stair_basis(str(s.get("dir", "n")))
	var o := Vector3(float(s.x), 0, float(s.z))
	var a := o + bs * Vector3(-sw / 2 - 0.05, 0, 0.1)
	var c := o + bs * Vector3(sw / 2 + 0.05, 0, -run - 0.05)
	return Rect2(Vector2(minf(a.x, c.x), minf(a.z, c.z)), Vector2(absf(c.x - a.x), absf(c.z - a.z)))

func _stairs(b: MeshBuilder, xf: Transform3D, s: Dictionary, info: Dictionary) -> void:
	var sw: float = float(s.get("width", 1.1))
	var y0: float = int(s.get("floor", 0)) * STORY
	var rise := STORY / STEPS
	var run := STEPS * TREAD
	var sxf := xf * Transform3D(_stair_basis(str(s.get("dir", "n"))), Vector3(float(s.x), y0, float(s.z)))
	# visual steps: solid blocks (wood treads on concrete risers)
	for i in STEPS:
		var top := (i + 1) * rise
		var zc := -(i + 0.5) * TREAD
		b.box(sxf * Transform3D(Basis(), Vector3(0, top - 0.02, zc)), Vector3(sw, 0.04, TREAD + 0.02), "wood", _mat("wood"), false, 1.0)
		b.box(sxf * Transform3D(Basis(), Vector3(0, (top - 0.04) / 2, zc)), Vector3(sw - 0.02, top - 0.04, TREAD), "concrete", _mat("concrete"), false, 1.5)
	# handrail on both sides (visual)
	var ang := atan2(STORY, run)
	var hl := sqrt(run * run + STORY * STORY)
	for sx in [-1.0, 1.0]:
		b.box(sxf * Transform3D(Basis(Vector3.RIGHT, ang), Vector3(sx * (sw / 2 - 0.04), STORY / 2 + 0.95, -run / 2)), Vector3(0.05, 0.05, hl), "wood_dark", _mat("wood_dark"), false)
		for k in 4:
			var t := (k + 0.5) / 4.0
			b.box(sxf * Transform3D(Basis(), Vector3(sx * (sw / 2 - 0.04), STORY * t + 0.47, -run * t)), Vector3(0.03, 0.95, 0.03), "metal", _mat("metal"), false)
	# collision: one smooth ramp from just in front of the first step up to the
	# upper floor; it runs close under the step noses so feet stay on the treads
	var ra := Vector3(0, 0, 0.25)
	var rb := Vector3(0, STORY, -run + 0.1)
	var rang := atan2(STORY, run - 0.1 + 0.25)
	var rbas := Basis(Vector3.RIGHT, rang)
	var ramp := BoxShape3D.new()
	ramp.size = Vector3(sw, 0.1, ra.distance_to(rb) + 0.1)
	b.add_shape(sxf * Transform3D(rbas, (ra + rb) / 2 - rbas * Vector3.UP * 0.05), ramp)
	info.stairs.append({"bottom": sxf * Vector3(0, 0.05, 0.6), "top": sxf * Vector3(0, STORY + 0.05, -run - 0.8), "up": sxf.basis * Vector3.FORWARD})

## Fence around a stair hole on the upper floor (open on the stairs' top end
## and wherever the hole touches an exterior wall).
func _railing(b: MeshBuilder, xf: Transform3D, r: Rect2, y: float, w: float, d: float, bp: Dictionary) -> void:
	var exit_side := ""
	for s in bp.get("stairs", []):
		if _stair_rect(s) == r:
			exit_side = str(s.get("dir", "n"))
	var x0 := r.position.x
	var x1 := r.end.x
	var z0 := r.position.y
	var z1 := r.end.y
	var edges := {"n": [Vector2(x0, z0), Vector2(x1, z0)], "s": [Vector2(x0, z1), Vector2(x1, z1)], "w": [Vector2(x0, z0), Vector2(x0, z1)], "e": [Vector2(x1, z0), Vector2(x1, z1)]}
	for side in edges:
		if side == exit_side:
			continue
		var e: Array = edges[side]
		var a: Vector2 = e[0]
		var c: Vector2 = e[1]
		var mid := (a + c) / 2
		if absf(absf(mid.x) - (w / 2 - T)) < 0.3 and (side == "w" or side == "e"):
			continue
		if absf(absf(mid.y) - (d / 2 - T)) < 0.3 and (side == "n" or side == "s"):
			continue
		var len := a.distance_to(c)
		var yaw := 0.0 if side == "n" or side == "s" else PI / 2
		var rxf := xf * Transform3D(Basis(Vector3.UP, yaw), Vector3(mid.x, y, mid.y))
		b.box(rxf * Transform3D(Basis(), Vector3(0, 1.0, 0)), Vector3(len, 0.06, 0.08), "wood_dark", _mat("wood_dark"), false)
		var n := maxi(2, int(len / 0.25))
		for i in n + 1:
			b.box(rxf * Transform3D(Basis(), Vector3(-len / 2 + len * i / n, 0.5, 0)), Vector3(0.025, 1.0, 0.025), "metal", _mat("metal"), false)
		var rs := BoxShape3D.new()
		rs.size = Vector3(len, 1.05, 0.12)
		b.add_shape(rxf * Transform3D(Basis(), Vector3(0, 0.52, 0)), rs)

# ------------------------------------------------------------------ roof
func _roof(b: MeshBuilder, xf: Transform3D, bp: Dictionary, w: float, d: float, floors: int, ext: String) -> void:
	var top := floors * STORY
	# top ceiling slab over the whole inner area
	b.box(xf * Transform3D(Basis(), Vector3(0, top - SLAB / 2 - 0.01, 0)), Vector3(w - 2 * T, SLAB, d - 2 * T), "plaster", _mat("plaster"), true)
	if str(bp.get("roof", "flat")) == "flat":
		# walkable roof with a parapet
		b.box(xf * Transform3D(Basis(), Vector3(0, top + 0.05, 0)), Vector3(w, 0.1, d), "concrete", _mat("concrete"), true, 3.0)
		for side in ["s", "n", "e", "w"]:
			var fr: Array = side_frame(side, w, d)
			var lxf: Transform3D = xf * (fr[0] as Transform3D).translated_local(Vector3(0, top + 0.1, 0))
			_piece(b, lxf, fr[1], fr[2], 0.0, 0.9, ext, ext)
			b.box(lxf * Transform3D(Basis(), Vector3((fr[1] + fr[2]) / 2, 0.93, 0)), Vector3(fr[2] - fr[1] + 0.02, 0.06, T + 0.08), "concrete", _mat("concrete"), false, 2.0)
		return
	# gable: ridge along the longer side
	var ridge_x := w >= d
	var span := d if ridge_x else w
	var length := w if ridge_x else d
	var rh := span * 0.32
	var oh := 0.45
	var bas := Basis() if ridge_x else Basis(Vector3.UP, PI / 2)
	var rxf := xf * Transform3D(bas, Vector3(0, top, 0))
	var half := span / 2
	var slope := atan2(rh, half)
	var plane_len := sqrt((half + oh) * (half + oh) + (rh + oh * rh / half) * (rh + oh * rh / half))
	for sz in [-1.0, 1.0]:
		# roof plane from the eave (beyond the wall) up to the ridge
		var mid := Vector3(0, rh / 2 - oh * rh / half / 2 + 0.08, sz * (half + oh) / 2)
		b.box(rxf * Transform3D(Basis(Vector3.RIGHT, sz * slope), mid), Vector3(length + 2 * oh, 0.12, plane_len), "roof", _mat("roof"), false, 2.0)
		# gable triangles at both ends
		var ex: float = sz * (length / 2 - T / 2)
		var p0 := Vector3(ex, 0, -half)
		var p1 := Vector3(ex, 0, half)
		var p2 := Vector3(ex, rh, 0)
		var n := Vector3(float(sz), 0, 0)
		var off := n * (T / 2)
		b.tri(rxf * (p0 + off), rxf * (p1 + off), rxf * (p2 + off), rxf.basis * n, ext, _mat(ext))
		b.tri(rxf * (p0 - off), rxf * (p1 - off), rxf * (p2 - off), rxf.basis * -n, "plaster", _mat("plaster"))
	b.box(rxf * Transform3D(Basis(), Vector3(0, rh + 0.1, 0)), Vector3(length + 2 * oh, 0.14, 0.24), "roof", _mat("roof"), false, 1.0)
	# eaves fascia boards
	for sz in [-1.0, 1.0]:
		b.box(rxf * Transform3D(Basis(), Vector3(0, -oh * rh / half + 0.02, sz * (half + oh))), Vector3(length + 2 * oh, 0.2, 0.05), "wood_dark", _mat("wood_dark"), false)
	# collision: the whole roof volume as one convex prism (you can stand on it, never fall in)
	var pts := PackedVector3Array()
	for x in [-length / 2 - oh, length / 2 + oh]:
		pts.append(Vector3(x, 0, -half - oh))
		pts.append(Vector3(x, 0, half + oh))
		pts.append(Vector3(x, rh + 0.15, 0))
	var cs := ConvexPolygonShape3D.new()
	cs.points = pts
	b.add_shape(rxf, cs)

# ------------------------------------------------------------------ props
## Places a registry prop (furniture) at house-local `pos` (y = floor height).
func prop(b: MeshBuilder, xf: Transform3D, id: String, pos: Vector3, yaw: float) -> void:
	var p: Dictionary = Registry.props.get(id, {})
	if p.is_empty():
		push_warning("HouseKit: unknown prop " + id)
		return
	var pxf := xf * Transform3D(Basis(Vector3.UP, yaw), pos)
	var lo := Vector3(INF, INF, INF)
	var hi := -lo
	for bx in p.boxes:
		var c := Vector3(bx[0], bx[1], bx[2])
		var s := Vector3(bx[3], bx[4], bx[5])
		b.box(pxf * Transform3D(Basis(), c), s, str(bx[6]), _mat(str(bx[6])), false, 1.0)
		lo = lo.min(c - s / 2)
		hi = hi.max(c + s / 2)
	if p.get("collide", true):
		var sh := BoxShape3D.new()
		sh.size = hi - lo
		b.add_shape(pxf * Transform3D(Basis(), (lo + hi) / 2), sh)
