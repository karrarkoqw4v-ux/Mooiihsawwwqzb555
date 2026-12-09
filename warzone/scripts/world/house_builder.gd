class_name HouseBuilder
extends RefCounted
## Builds the SHELL of an enterable house from a blueprint (Registry.houses):
## foundation, structural floor slabs with stair holes, exterior and interior
## walls cut around door / window openings, frames + glass, stairs, railings,
## balconies, exterior details (entry steps, canopies, trims, AC units,
## downpipes) and a flat or gable roof.
##
## Rooms, finished floors, furniture, lamps and loot are InteriorBuilder's job;
## door LEAVES are real nodes (InteractableDoor) spawned by WorldBuilder from
## the `door_specs` this builder returns.
##
## Real-world scale (1 unit = 1 m, the soldier is 1.8 m tall, capsule r = 0.34):
##   storey 3.2 m (3.0 m clear) · exterior wall 0.30 m · interior wall 0.18 m
##   exterior door 1.1 × 2.2 m · interior door 1.0 × 2.2 m
##   window 1.3 × 1.3 m, sill at 0.95 m
##   stairs: 16 steps of 0.20 m rise × 0.30 m tread, 1.2 m wide, rails at 0.95 m
##
## Collision rules (nobody sticks, falls through or walks through walls):
##   * every solid wall piece gets ONE box of the full wall thickness;
##   * openings are 1.1 / 1.0 m wide for a 0.68 m wide capsule;
##   * stairs collide as one smooth ramp (≈33°, under the 48° floor limit);
##     the visual steps sit on it, so the camera and feet never jitter;
##   * glass collides; holes in upper floors are fenced by railings;
##   * balconies and their railings collide; the roof is a solid prism.

const STORY := 3.2
const SLAB := 0.2
const T := 0.3           # exterior wall
const TI := 0.18         # interior wall
const DOOR_W := 1.1
const IDOOR_W := 1.0
const DOOR_H := 2.2
const WIN_W := 1.3
const WIN_H := 1.3
const SILL := 0.95
const STEPS := 16
const TREAD := 0.3
const STAIR_W := 1.2
const RAIL_H := 0.95
const FRAME := 0.07

static var _m := {}

# ------------------------------------------------------------------ materials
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

## Shared kit materials (created once, used by houses, interiors and doors).
static func mats() -> Dictionary:
	if not _m.is_empty():
		return _m
	_m.plaster = _mk("plaster", Color(1, 1, 1), 0.92, 0.0, "plaster_n")
	_m.plaster_cream = _mk("plaster", Color(0.98, 0.9, 0.74), 0.9, 0.0, "plaster_n")
	_m.plaster_white = _mk("plaster", Color(0.93, 0.93, 0.92), 0.9, 0.0, "plaster_n")
	_m.plaster_terracotta = _mk("plaster", Color(0.86, 0.56, 0.42), 0.9, 0.0, "plaster_n")
	_m.plaster_blue = _mk("plaster", Color(0.72, 0.8, 0.88), 0.9, 0.0, "plaster_n")
	_m.brick = _mk("brick", Color(1, 1, 1), 0.88, 0.0, "brick_n")
	_m.wood = _mk("wood", Color(1, 1, 1), 0.7, 0.0, "wood_n")
	_m.parquet = _mk("wood", Color(1.0, 0.86, 0.68), 0.55, 0.0, "wood_n", 2.0)
	_m.tile = _mk("tile", Color(1, 1, 1), 0.35, 0.0, "tile_n")
	_m.tile_dark = _mk("tile", Color(0.45, 0.47, 0.5), 0.3, 0.0, "tile_n")
	_m.carpet_beige = _mk("plaster", Color(0.74, 0.66, 0.55), 1.0, 0.0, "", 3.0)
	_m.carpet_grey = _mk("plaster", Color(0.42, 0.43, 0.46), 1.0, 0.0, "", 3.0)
	_m.carpet_blue = _mk("plaster", Color(0.26, 0.32, 0.45), 1.0, 0.0, "", 3.0)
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

static func mat(key: String) -> Material:
	var m := mats()
	return m.get(key, m.plaster)

# =====================================================================
## Builds the shell of blueprint `bp` into `b` at `xf` (origin = centre of the
## footprint at finished-floor height). Returns the house info dictionary that
## InteriorBuilder and WorldBuilder extend:
##   size: Vector2, xf, floors, holes {floor: [Rect2]}, stairs [{bottom, top, up}]
##   doors: [Vector3] points outside the ground-floor exterior doors
##   door_specs: [{xf, w, h, exterior, open}] for InteractableDoor nodes
##   balconies: [{xf, size}]
func build(b: MeshBuilder, xf: Transform3D, bp: Dictionary) -> Dictionary:
	var w: float = float(bp.size[0])
	var d: float = float(bp.size[1])
	var floors: int = int(bp.get("floors", 1))
	var ext: String = str(bp.get("exterior", "plaster_cream"))
	var info := {"size": Vector2(w, d), "xf": xf, "floors": floors, "holes": {}, "stairs": [],
		"doors": [], "door_specs": [], "balconies": [], "loot": [], "lamps": []}
	for s in bp.get("stairs", []):
		var top := int(s.get("floor", 0)) + 1
		if not info.holes.has(top):
			info.holes[top] = []
		info.holes[top].append(stair_rect(s))
	_foundation(b, xf, w, d)
	for f in floors:
		var y0 := f * STORY
		if f > 0:
			_slab(b, xf, w, d, y0, info.holes.get(f, []))
		_ext_walls(b, xf, bp, w, d, f, ext, info)
		for iw in bp.get("walls", []):
			if int(iw.get("floor", 0)) == f:
				_int_wall(b, xf, iw, y0, info)
	for s in bp.get("stairs", []):
		_stairs(b, xf, s, info)
	for f in range(1, floors):
		for r in info.holes.get(f, []):
			_hole_railing(b, xf, r, f * STORY, w, d, bp)
	for bal in bp.get("balconies", []):
		_balcony(b, xf, bal, w, d, ext, info)
	for det in bp.get("details", []):
		_detail(b, xf, det, w, d)
	_roof(b, xf, bp, w, d, floors, ext)
	return info

# ------------------------------------------------------------------ floors
func _foundation(b: MeshBuilder, xf: Transform3D, w: float, d: float) -> void:
	# deep plinth so sloped ground never shows a gap under the house; its top is
	# the ground-floor surface (collision included)
	b.box(xf * Transform3D(Basis(), Vector3(0, -0.75, 0)), Vector3(w + 0.3, 1.5, d + 0.3), "concrete", mat("concrete"), true, 3.0)

## Structural slab of an upper floor (its underside is the ceiling below).
func _slab(b: MeshBuilder, xf: Transform3D, w: float, d: float, y0: float, cut: Array) -> void:
	for r in subtract_all([inner_rect(w, d)], cut):
		var c := Vector3(r.position.x + r.size.x / 2, y0 - SLAB / 2 - 0.01, r.position.y + r.size.y / 2)
		b.box(xf * Transform3D(Basis(), c), Vector3(r.size.x, SLAB, r.size.y), "plaster", mat("plaster"), true)

static func inner_rect(w: float, d: float) -> Rect2:
	return Rect2(-w / 2 + T, -d / 2 + T, w - 2 * T, d - 2 * T)

## Rect a minus rect h → up to four rects.
static func subtract(a: Rect2, h: Rect2) -> Array:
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

static func subtract_all(rects: Array, cuts: Array) -> Array:
	for h in cuts:
		var out := []
		for r in rects:
			out.append_array(subtract(r, h))
		rects = out
	return rects

# ------------------------------------------------------------------ walls
## Local frame of an exterior side: +X runs along the wall, +Z points outside.
## Returns [Transform3D, a0, a1, sign]; `sign` maps a blueprint `at` (house x
## for n/s, house z for e/w) onto the frame's X axis.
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
				ops.append({"c": at, "w": float(o.get("width", DOOR_W)), "b": 0.0, "t": DOOR_H, "kind": "door",
					"open": bool(o.get("open", f > 0))})
				if f == 0:
					info.doors.append(lxf * Vector3(at, 0, 1.4))
			else:
				ops.append({"c": at, "w": float(o.get("width", WIN_W)), "b": SILL, "t": SILL + WIN_H, "kind": "window"})
		wall(b, lxf, fr[1], fr[2], STORY, T, ops, ext, "plaster", true, info)
		if f == 0:
			for op in ops:
				if op.kind == "door":
					_entry(b, lxf, op)
		_trim(b, lxf, fr, ops, f)

## Entry step + canopy with brackets in front of a ground-floor door.
func _entry(b: MeshBuilder, lxf: Transform3D, op: Dictionary) -> void:
	b.box(lxf * Transform3D(Basis(), Vector3(op.c, -0.09, T / 2 + 0.45)), Vector3(op.w + 0.7, 0.18, 0.9), "concrete", mat("concrete"), true, 2.0)
	# steps down to the ground (0.18 m rise, 0.3 m tread) so a house on a slope
	# never needs a jump; the lower ones disappear into the terrain
	for i in range(1, 8):
		var depth := 0.9 + 0.3 * i
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, -0.09 - 0.18 * i, T / 2 + depth / 2)), Vector3(op.w + 0.7, 0.18, depth), "concrete", mat("concrete"), true, 2.0)
	b.box(lxf * Transform3D(Basis(), Vector3(op.c, DOOR_H + 0.4, T / 2 + 0.55)), Vector3(op.w + 1.0, 0.1, 1.1), "concrete", mat("concrete"), false, 2.0)
	for sx in [-1.0, 1.0]:
		b.box(lxf * Transform3D(Basis(), Vector3(op.c + sx * (op.w / 2 + 0.4), DOOR_H + 0.24, T / 2 + 0.28)), Vector3(0.06, 0.24, 0.55), "metal", mat("metal"), false)
	# outdoor wall lamp beside the door
	b.box(lxf * Transform3D(Basis(), Vector3(op.c + op.w / 2 + 0.3, 1.9, T / 2 + 0.07)), Vector3(0.14, 0.22, 0.12), "lamp", mat("lamp"), false)

## A base course on the ground floor and a band at every upper floor level
## (cut at ground-floor doors).
func _trim(b: MeshBuilder, lxf: Transform3D, fr: Array, ops: Array, f: int) -> void:
	var trim_y := 0.15 if f == 0 else -0.05
	var trim_h := 0.3 if f == 0 else 0.16
	var cuts := []
	for op in ops:
		if op.kind == "door":
			cuts.append(Vector2(op.c - op.w / 2, op.c + op.w / 2))
	cuts.sort_custom(func(p, q): return p.x < q.x)
	var x0: float = fr[1] - 0.03
	for ct in cuts:
		if ct.x > x0 and (f == 0 or trim_y < 0.0):
			b.box(lxf * Transform3D(Basis(), Vector3((x0 + ct.x) / 2, trim_y, T / 2 + 0.03)), Vector3(ct.x - x0, trim_h, 0.06), "concrete", mat("concrete"), false, 2.0)
		x0 = ct.y
	var x1: float = fr[2] + 0.03
	if x1 > x0:
		b.box(lxf * Transform3D(Basis(), Vector3((x0 + x1) / 2, trim_y, T / 2 + 0.03)), Vector3(x1 - x0, trim_h, 0.06), "concrete", mat("concrete"), false, 2.0)

## A straight wall in a local frame (+X along it, +Z = side A). Builds the solid
## pieces left / right / above / below each opening, two finish layers (side A
## material, side B material), one full-thickness collision box per piece,
## frames and glass. Door openings are recorded in info.door_specs.
func wall(b: MeshBuilder, lxf: Transform3D, a0: float, a1: float, h: float, t: float, ops: Array, mat_a: String, mat_b: String, exterior: bool, info: Dictionary) -> void:
	ops = ops.duplicate()
	ops.sort_custom(func(p, q): return p.c < q.c)
	var cur := a0
	for op in ops:
		var l: float = op.c - op.w / 2
		var r: float = op.c + op.w / 2
		_piece(b, lxf, cur, l, 0.0, h, t, mat_a, mat_b)
		_piece(b, lxf, l, r, op.t, h, t, mat_a, mat_b)          # lintel
		if op.b > 0.0:
			_piece(b, lxf, l, r, 0.0, op.b, t, mat_a, mat_b)    # under the window
		_frame(b, lxf, op, t, exterior, info)
		cur = r
	_piece(b, lxf, cur, a1, 0.0, h, t, mat_a, mat_b)

func _piece(b: MeshBuilder, lxf: Transform3D, x0: float, x1: float, y0: float, y1: float, t: float, mat_a: String, mat_b: String) -> void:
	if x1 - x0 < 0.005 or y1 - y0 < 0.005:
		return
	var cx := (x0 + x1) / 2
	var cy := (y0 + y1) / 2
	var size := Vector3(x1 - x0, y1 - y0, t)
	b.box(lxf * Transform3D(Basis(), Vector3(cx, cy, t / 4)), Vector3(size.x, size.y, t / 2), mat_a, mat(mat_a), false, 3.0)
	b.box(lxf * Transform3D(Basis(), Vector3(cx, cy, -t / 4)), Vector3(size.x, size.y, t / 2), mat_b, mat(mat_b), false, 3.0)
	var s := BoxShape3D.new()
	s.size = size
	b.add_shape(lxf * Transform3D(Basis(), Vector3(cx, cy, 0)), s)

func _frame(b: MeshBuilder, lxf: Transform3D, op: Dictionary, t: float, exterior: bool, info: Dictionary) -> void:
	var fw := FRAME
	var depth := t + 0.04
	var l: float = op.c - op.w / 2
	var r: float = op.c + op.w / 2
	if op.kind == "door":
		var fm := "wood_dark"
		b.box(lxf * Transform3D(Basis(), Vector3(l + fw / 2, op.t / 2, 0)), Vector3(fw, op.t, depth), fm, mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(r - fw / 2, op.t / 2, 0)), Vector3(fw, op.t, depth), fm, mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.t - fw / 2, 0)), Vector3(op.w, fw, depth), fm, mat(fm), false)
		# threshold (flush with the floor, no collision so nobody trips)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, 0.004, 0)), Vector3(op.w - 2 * fw, 0.012, t), "stone", mat("stone"), false)
		info.door_specs.append({"xf": lxf * Transform3D(Basis(), Vector3(op.c, 0, 0)), "w": float(op.w), "h": float(op.t),
			"exterior": exterior, "open": bool(op.get("open", not exterior))})
	else:
		var fm := "frame_white"
		b.box(lxf * Transform3D(Basis(), Vector3(l + fw / 2, (op.b + op.t) / 2, 0)), Vector3(fw, op.t - op.b, depth), fm, mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(r - fw / 2, (op.b + op.t) / 2, 0)), Vector3(fw, op.t - op.b, depth), fm, mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.t - fw / 2, 0)), Vector3(op.w, fw, depth), fm, mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.b + fw / 2, 0)), Vector3(op.w, fw, depth), fm, mat(fm), false)
		# mullion + transom
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, (op.b + op.t) / 2, 0)), Vector3(0.04, op.t - op.b, 0.05), fm, mat(fm), false)
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.b + (op.t - op.b) * 0.68, 0)), Vector3(op.w, 0.04, 0.05), fm, mat(fm), false)
		# glass collides: no walking through windows
		b.box(lxf * Transform3D(Basis(), Vector3(op.c, (op.b + op.t) / 2, 0)), Vector3(op.w - 2 * fw, op.t - op.b - 2 * fw, 0.012), "glass", mat("glass"), false)
		var gs := BoxShape3D.new()
		gs.size = Vector3(op.w, op.t - op.b, 0.06)
		b.add_shape(lxf * Transform3D(Basis(), Vector3(op.c, (op.b + op.t) / 2, 0)), gs)
		if exterior:
			# stone sill + slim shutters on both sides
			b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.b - 0.03, t / 2 + 0.06)), Vector3(op.w + 0.2, 0.06, 0.16), "concrete", mat("concrete"), false, 1.0)
			b.box(lxf * Transform3D(Basis(), Vector3(op.c, op.t + 0.05, t / 2 + 0.03)), Vector3(op.w + 0.16, 0.1, 0.06), "concrete", mat("concrete"), false, 1.0)

func _int_wall(b: MeshBuilder, xf: Transform3D, iw: Dictionary, y0: float, info: Dictionary) -> void:
	var ln: Array = iw.line
	var p0 := Vector2(float(ln[0]), float(ln[1]))
	var p1 := Vector2(float(ln[2]), float(ln[3]))
	var along_x := absf(p1.y - p0.y) < 0.01
	var mid := (p0 + p1) / 2
	var half := p0.distance_to(p1) / 2
	# +X along the wall; for a wall running along z, local +X = house +Z
	var basis := Basis() if along_x else Basis(Vector3.UP, -PI / 2)
	var lxf := xf * Transform3D(basis, Vector3(mid.x, y0, mid.y))
	var ops := []
	for at in iw.get("doors", []):
		var c: float = float(at) - (mid.x if along_x else mid.y)
		ops.append({"c": c, "w": IDOOR_W, "b": 0.0, "t": DOOR_H, "kind": "door", "open": true})
	wall(b, lxf, -half, half, STORY - SLAB, TI, ops, str(iw.get("mat_a", "plaster")), str(iw.get("mat_b", "plaster")), false, info)

# ------------------------------------------------------------------ stairs
## Stair blueprint: bottom-centre (x, z), climbing direction n/s/e/w, width.
static func stair_basis(dir: String) -> Basis:
	match dir:
		"s":
			return Basis(Vector3.UP, PI)
		"w":
			return Basis(Vector3.UP, PI / 2)
		"e":
			return Basis(Vector3.UP, -PI / 2)
		_:
			return Basis()

## The hole a stair needs in the floor above (house xz).
static func stair_rect(s: Dictionary) -> Rect2:
	var sw: float = float(s.get("width", STAIR_W))
	var run := STEPS * TREAD
	var bs := stair_basis(str(s.get("dir", "n")))
	var o := Vector3(float(s.x), 0, float(s.z))
	var a := o + bs * Vector3(-sw / 2 - 0.05, 0, 0.1)
	var c := o + bs * Vector3(sw / 2 + 0.05, 0, -run - 0.05)
	return Rect2(Vector2(minf(a.x, c.x), minf(a.z, c.z)), Vector2(absf(c.x - a.x), absf(c.z - a.z)))

func _stairs(b: MeshBuilder, xf: Transform3D, s: Dictionary, info: Dictionary) -> void:
	var sw: float = float(s.get("width", STAIR_W))
	var y0: float = int(s.get("floor", 0)) * STORY
	var rise := STORY / STEPS
	var run := STEPS * TREAD
	var sxf := xf * Transform3D(stair_basis(str(s.get("dir", "n"))), Vector3(float(s.x), y0, float(s.z)))
	# visual steps: wood treads with a nosing on concrete blocks
	for i in STEPS:
		var top := (i + 1) * rise
		var zc := -(i + 0.5) * TREAD
		b.box(sxf * Transform3D(Basis(), Vector3(0, top - 0.02, zc + 0.01)), Vector3(sw, 0.04, TREAD + 0.03), "wood", mat("wood"), false, 1.0)
		b.box(sxf * Transform3D(Basis(), Vector3(0, (top - 0.04) / 2, zc)), Vector3(sw - 0.02, top - 0.04, TREAD), "concrete", mat("concrete"), false, 1.5)
	# handrails on both sides at 0.95 m above the step noses
	var ang := atan2(STORY, run)
	var hl := sqrt(run * run + STORY * STORY)
	for sx in [-1.0, 1.0]:
		b.box(sxf * Transform3D(Basis(Vector3.RIGHT, ang), Vector3(sx * (sw / 2 - 0.04), STORY / 2 + RAIL_H, -run / 2)), Vector3(0.05, 0.05, hl), "wood_dark", mat("wood_dark"), false)
		for k in 5:
			var t := (k + 0.5) / 5.0
			b.box(sxf * Transform3D(Basis(), Vector3(sx * (sw / 2 - 0.04), STORY * t + RAIL_H / 2, -run * t)), Vector3(0.03, RAIL_H, 0.03), "metal", mat("metal"), false)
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
func _hole_railing(b: MeshBuilder, xf: Transform3D, r: Rect2, y: float, w: float, d: float, bp: Dictionary) -> void:
	var exit_side := ""
	for s in bp.get("stairs", []):
		if stair_rect(s) == r:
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
		var yaw := 0.0 if side == "n" or side == "s" else PI / 2
		railing(b, xf * Transform3D(Basis(Vector3.UP, yaw), Vector3(mid.x, y, mid.y)), a.distance_to(c))

## A straight railing centred on `rxf` (+X along it): top rail, balusters and a
## collision box a little taller than the rail.
func railing(b: MeshBuilder, rxf: Transform3D, length: float) -> void:
	b.box(rxf * Transform3D(Basis(), Vector3(0, RAIL_H, 0)), Vector3(length, 0.06, 0.08), "wood_dark", mat("wood_dark"), false)
	b.box(rxf * Transform3D(Basis(), Vector3(0, 0.1, 0)), Vector3(length, 0.04, 0.05), "metal", mat("metal"), false)
	var n := maxi(2, int(length / 0.22))
	for i in n + 1:
		b.box(rxf * Transform3D(Basis(), Vector3(-length / 2 + length * i / n, RAIL_H / 2, 0)), Vector3(0.025, RAIL_H, 0.025), "metal", mat("metal"), false)
	var rs := BoxShape3D.new()
	rs.size = Vector3(length, RAIL_H + 0.15, 0.12)
	b.add_shape(rxf * Transform3D(Basis(), Vector3(0, (RAIL_H + 0.15) / 2, 0)), rs)

# ------------------------------------------------------------------ balconies
## Balcony blueprint: {side, at, width, depth, floor}. A cantilevered slab at
## the floor's height outside the wall, with brackets and a railing on its three
## open edges. Reach it through a door opening on the same side and floor.
func _balcony(b: MeshBuilder, xf: Transform3D, bal: Dictionary, w: float, d: float, ext: String, info: Dictionary) -> void:
	var side := str(bal.get("side", "s"))
	var f := maxi(1, int(bal.get("floor", 1)))
	var fr: Array = side_frame(side, w, d)
	var lxf: Transform3D = xf * (fr[0] as Transform3D).translated_local(Vector3(0, f * STORY, 0))
	var at: float = float(bal.get("at", 0.0)) * float(fr[3])
	var bw: float = float(bal.get("width", 3.0))
	var bd: float = float(bal.get("depth", 1.3))
	var zc := T / 2 + bd / 2
	b.box(lxf * Transform3D(Basis(), Vector3(at, -0.11, zc)), Vector3(bw, 0.22, bd), "concrete", mat("concrete"), true, 2.0)
	b.box(lxf * Transform3D(Basis(), Vector3(at, 0.006, zc)), Vector3(bw - 0.1, 0.012, bd - 0.05), "tile", mat("tile"), false, 2.0)
	# brackets under the slab
	for sx in [-1.0, 1.0]:
		b.box(lxf * Transform3D(Basis(), Vector3(at + sx * (bw / 2 - 0.2), -0.45, T / 2 + bd * 0.35)), Vector3(0.14, 0.5, bd * 0.7), ext, mat(ext), false, 1.0)
	railing(b, lxf * Transform3D(Basis(), Vector3(at, 0, T / 2 + bd - 0.05)), bw)
	railing(b, lxf * Transform3D(Basis(Vector3.UP, PI / 2), Vector3(at - bw / 2 + 0.05, 0, zc)), bd)
	railing(b, lxf * Transform3D(Basis(Vector3.UP, PI / 2), Vector3(at + bw / 2 - 0.05, 0, zc)), bd)
	info.balconies.append({"xf": lxf * Transform3D(Basis(), Vector3(at, 0, zc)), "size": Vector2(bw, bd)})

# ------------------------------------------------------------------ details
## Small exterior details: {type: "ac" | "pipe", side, at, floor, y}.
func _detail(b: MeshBuilder, xf: Transform3D, det: Dictionary, w: float, d: float) -> void:
	var fr: Array = side_frame(str(det.get("side", "e")), w, d)
	var f := int(det.get("floor", 0))
	var lxf: Transform3D = xf * (fr[0] as Transform3D).translated_local(Vector3(0, f * STORY, 0))
	var at: float = float(det.get("at", 0.0)) * float(fr[3])
	match str(det.get("type", "ac")):
		"ac":
			var y: float = float(det.get("y", 2.3))
			var o := Vector3(at, y, T / 2 + 0.2)
			b.box(lxf * Transform3D(Basis(), o), Vector3(0.85, 0.58, 0.34), "white", mat("white"), true)
			b.box(lxf * Transform3D(Basis(), o + Vector3(0.12, 0, 0.172)), Vector3(0.44, 0.44, 0.01), "black", mat("black"), false)
			b.box(lxf * Transform3D(Basis(), o + Vector3(-0.3, -0.29 - 0.03, -0.05)), Vector3(0.6, 0.04, 0.3), "metal", mat("metal"), false)
			b.box(lxf * Transform3D(Basis(), Vector3(at - 0.33, y + 0.5, T / 2 + 0.05)), Vector3(0.05, 0.5, 0.05), "white", mat("white"), false)
		"pipe":
			var h: float = float(det.get("height", STORY))
			b.box(lxf * Transform3D(Basis(), Vector3(at, h / 2, T / 2 + 0.06)), Vector3(0.09, h, 0.09), "metal", mat("metal"), false)

# ------------------------------------------------------------------ roof
func _roof(b: MeshBuilder, xf: Transform3D, bp: Dictionary, w: float, d: float, floors: int, ext: String) -> void:
	var top := floors * STORY
	# top ceiling slab over the whole inner area
	b.box(xf * Transform3D(Basis(), Vector3(0, top - SLAB / 2 - 0.01, 0)), Vector3(w - 2 * T, SLAB, d - 2 * T), "plaster", mat("plaster"), true)
	if str(bp.get("roof", "flat")) == "flat":
		# walkable roof with a parapet and a coping
		b.box(xf * Transform3D(Basis(), Vector3(0, top + 0.05, 0)), Vector3(w, 0.1, d), "concrete", mat("concrete"), true, 3.0)
		for side in ["s", "n", "e", "w"]:
			var fr: Array = side_frame(side, w, d)
			var lxf: Transform3D = xf * (fr[0] as Transform3D).translated_local(Vector3(0, top + 0.1, 0))
			_piece(b, lxf, fr[1], fr[2], 0.0, 0.9, T, ext, ext)
			b.box(lxf * Transform3D(Basis(), Vector3((fr[1] + fr[2]) / 2, 0.93, 0)), Vector3(fr[2] - fr[1] + 0.02, 0.06, T + 0.08), "concrete", mat("concrete"), false, 2.0)
		# roof clutter: water tank + vent
		b.box(xf * Transform3D(Basis(), Vector3(w / 2 - 1.4, top + 0.6, -d / 2 + 1.4)), Vector3(1.0, 1.0, 1.0), "white", mat("white"), true)
		b.box(xf * Transform3D(Basis(), Vector3(-w / 2 + 1.2, top + 0.35, d / 2 - 1.2)), Vector3(0.5, 0.5, 0.5), "metal", mat("metal"), true)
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
		b.box(rxf * Transform3D(Basis(Vector3.RIGHT, sz * slope), mid), Vector3(length + 2 * oh, 0.12, plane_len), "roof", mat("roof"), false, 2.0)
		# gable triangles at both ends
		var ex: float = sz * (length / 2 - T / 2)
		var p0 := Vector3(ex, 0, -half)
		var p1 := Vector3(ex, 0, half)
		var p2 := Vector3(ex, rh, 0)
		var n := Vector3(float(sz), 0, 0)
		var off := n * (T / 2)
		b.tri(rxf * (p0 + off), rxf * (p1 + off), rxf * (p2 + off), rxf.basis * n, ext, mat(ext))
		b.tri(rxf * (p0 - off), rxf * (p1 - off), rxf * (p2 - off), rxf.basis * -n, "plaster", mat("plaster"))
		# gutter along the eave + downpipes at both corners
		var ey := -oh * rh / half
		b.box(rxf * Transform3D(Basis(), Vector3(0, ey - 0.05, sz * (half + oh + 0.06))), Vector3(length + 2 * oh, 0.1, 0.12), "metal", mat("metal"), false)
		for ex2 in [-1.0, 1.0]:
			var px: float = ex2 * (length / 2 + 0.1)
			var pz: float = sz * (half + 0.12)
			var ph := top + ey
			b.box(rxf * Transform3D(Basis(), Vector3(px, (-top + ey) / 2, pz)), Vector3(0.08, ph, 0.08), "metal", mat("metal"), false)
	b.box(rxf * Transform3D(Basis(), Vector3(0, rh + 0.1, 0)), Vector3(length + 2 * oh, 0.14, 0.24), "roof", mat("roof"), false, 1.0)
	# eaves fascia boards
	for sz in [-1.0, 1.0]:
		b.box(rxf * Transform3D(Basis(), Vector3(0, -oh * rh / half + 0.02, sz * (half + oh))), Vector3(length + 2 * oh, 0.2, 0.05), "wood_dark", mat("wood_dark"), false)
	# a chimney on bigger houses
	if length >= 9.0:
		b.box(rxf * Transform3D(Basis(), Vector3(length * 0.25, rh * 0.75, -half * 0.3)), Vector3(0.6, rh * 0.9, 0.6), "brick", mat("brick"), false, 1.0)
	# collision: the whole roof volume as one convex prism (stand on it, never fall in)
	var pts := PackedVector3Array()
	for x in [-length / 2 - oh, length / 2 + oh]:
		pts.append(Vector3(x, 0, -half - oh))
		pts.append(Vector3(x, 0, half + oh))
		pts.append(Vector3(x, rh + 0.15, 0))
	var cs := ConvexPolygonShape3D.new()
	cs.points = pts
	b.add_shape(rxf, cs)
