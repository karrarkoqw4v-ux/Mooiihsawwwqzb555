class_name InteriorBuilder
extends RefCounted
## Fills a house shell (built by HouseBuilder) with its interior:
##   * finished floors per room (parquet, tile, carpet …) cut around stair holes;
##   * skirting boards along the room walls;
##   * furniture props from the Registry, each with ONE collision box that
##     matches its real size, pushed back inside the walls if a blueprint (or a
##     mod) places it a little too far;
##   * ceiling lamps and loot points.
##
## Blueprint keys used here:
##   floor_mat  default finish for every floor ("wood", "parquet", "tile" …)
##   rooms      [{name, rect: [x0, z0, x1, z1], floor, mat}]  (house metres)
##   props      [{id, pos: [x, z], rot (deg), floor}]
##   lamps      [[x, z, floor]]
##   loot       [[x, z, floor]]


## Adds the interior of `bp` into `b`; extends `info` (from HouseBuilder.build)
## with lamps (world positions for lights) and loot (world positions).
func build(b: MeshBuilder, xf: Transform3D, bp: Dictionary, info: Dictionary) -> void:
	var w: float = info.size.x
	var d: float = info.size.y
	var inner := HouseBuilder.inner_rect(w, d)
	for f in int(info.floors):
		_floors(b, xf, bp, inner, f, info.holes.get(f, []))
		_skirting(b, xf, inner, f, info)
	for p in bp.get("props", []):
		prop(b, xf, str(p.id), Vector3(float(p.pos[0]), int(p.get("floor", 0)) * HouseBuilder.STORY, float(p.pos[1])), deg_to_rad(float(p.get("rot", 0))), inner)
	for l in bp.get("lamps", []):
		var y: float = int(l[2]) * HouseBuilder.STORY + HouseBuilder.STORY - HouseBuilder.SLAB
		var lp := Vector3(float(l[0]), y, float(l[1]))
		b.box(xf * Transform3D(Basis(), lp - Vector3(0, 0.03, 0)), Vector3(0.5, 0.05, 0.5), "lamp", HouseBuilder.mat("lamp"), false)
		b.box(xf * Transform3D(Basis(), lp - Vector3(0, 0.005, 0)), Vector3(0.58, 0.012, 0.58), "metal", HouseBuilder.mat("metal"), false)
		info.lamps.append(xf * (lp - Vector3(0, 0.35, 0)))
	for l in bp.get("loot", []):
		info.loot.append(xf * Vector3(float(l[0]), int(l[2]) * HouseBuilder.STORY + 0.15, float(l[1])))

# ------------------------------------------------------------------ floors
## Thin finish layers (no collision: the slab / foundation below collides).
## Rooms get their own material; the rest of the floor gets `floor_mat`.
## Rects never overlap, so there is no z-fighting.
func _floors(b: MeshBuilder, xf: Transform3D, bp: Dictionary, inner: Rect2, f: int, holes: Array) -> void:
	var y0 := f * HouseBuilder.STORY
	var room_rects := []
	for rm in bp.get("rooms", []):
		if int(rm.get("floor", 0)) != f:
			continue
		var rr: Array = rm.rect
		var r := Rect2(Vector2(minf(rr[0], rr[2]), minf(rr[1], rr[3])), Vector2(absf(float(rr[2]) - float(rr[0])), absf(float(rr[3]) - float(rr[1]))))
		r = r.intersection(inner)
		if r.has_area():
			for piece in HouseBuilder.subtract_all(HouseBuilder.subtract_all([r], room_rects), holes):
				_finish(b, xf, piece, y0, str(rm.get("mat", "parquet")))
			room_rects.append(r)
	var fm := str(bp.get("floor_mat", "wood"))
	for piece in HouseBuilder.subtract_all(HouseBuilder.subtract_all([inner], room_rects), holes):
		_finish(b, xf, piece, y0, fm)

func _finish(b: MeshBuilder, xf: Transform3D, r: Rect2, y0: float, m: String) -> void:
	if r.size.x < 0.01 or r.size.y < 0.01:
		return
	var c := Vector3(r.position.x + r.size.x / 2, y0 - 0.004, r.position.y + r.size.y / 2)
	b.box(xf * Transform3D(Basis(), c), Vector3(r.size.x, 0.012, r.size.y), m, HouseBuilder.mat(m), false, 2.0)

## 8 cm skirting along the inside of the exterior walls, interrupted at door
## openings (no collision).
func _skirting(b: MeshBuilder, xf: Transform3D, inner: Rect2, f: int, info: Dictionary) -> void:
	var y := f * HouseBuilder.STORY + 0.04
	var inv := xf.affine_inverse()
	var gaps := []   # house-local door centres + widths on this floor
	for ds in info.door_specs:
		var o: Vector3 = inv * (ds.xf as Transform3D).origin
		if absf(o.y - f * HouseBuilder.STORY) < 0.5:
			gaps.append([Vector2(o.x, o.z), float(ds.w)])
	var x0 := inner.position.x
	var x1 := inner.end.x
	var z0 := inner.position.y
	var z1 := inner.end.y
	# [start, end, fixed coordinate, along x?]
	for e in [[x0, x1, z0 + 0.01, true], [x0, x1, z1 - 0.01, true], [z0, z1, x0 + 0.01, false], [z0, z1, x1 - 0.01, false]]:
		var cuts := []
		for g in gaps:
			var gp: Vector2 = g[0]
			var off: float = absf((gp.y if e[3] else gp.x) - e[2])
			if off < HouseBuilder.T:
				var c: float = gp.x if e[3] else gp.y
				cuts.append(Vector2(c - g[1] / 2, c + g[1] / 2))
		cuts.sort_custom(func(p, q): return p.x < q.x)
		var a: float = e[0]
		for ct in cuts + [Vector2(e[1], e[1])]:
			var bnd: float = minf(ct.x, e[1])
			if bnd - a > 0.05:
				var mid := (a + bnd) / 2
				var pos := Vector3(mid, y, e[2]) if e[3] else Vector3(e[2], y, mid)
				var size := Vector3(bnd - a, 0.08, 0.02) if e[3] else Vector3(0.02, 0.08, bnd - a)
				b.box(xf * Transform3D(Basis(), pos), size, "white", HouseBuilder.mat("white"), false)
			a = maxf(a, ct.y)

# ------------------------------------------------------------------ props
## Places a registry prop (furniture) at house-local `pos` (y = floor height).
## Its footprint is kept inside `inner` (the inside faces of the exterior
## walls) so furniture never pokes through a wall.
func prop(b: MeshBuilder, xf: Transform3D, id: String, pos: Vector3, yaw: float, inner := Rect2()) -> void:
	var p: Dictionary = Registry.props.get(id, {})
	if p.is_empty():
		push_warning("InteriorBuilder: unknown prop " + id)
		return
	var rot := Basis(Vector3.UP, yaw)
	# prop-space bounds
	var lo := Vector3(INF, INF, INF)
	var hi := -lo
	for bx in p.boxes:
		var c := Vector3(bx[0], bx[1], bx[2])
		var s := Vector3(bx[3], bx[4], bx[5])
		lo = lo.min(c - s / 2)
		hi = hi.max(c + s / 2)
	if inner.has_area():
		# footprint in house space → nudge inside the walls (2 cm gap)
		var fl := Vector2(INF, INF)
		var fh := -fl
		for cx in [lo.x, hi.x]:
			for cz in [lo.z, hi.z]:
				var q := rot * Vector3(cx, 0, cz) + pos
				fl = fl.min(Vector2(q.x, q.z))
				fh = fh.max(Vector2(q.x, q.z))
		var shift := Vector2.ZERO
		var a := inner.grow(-0.02)
		if fl.x < a.position.x:
			shift.x = a.position.x - fl.x
		elif fh.x > a.end.x:
			shift.x = a.end.x - fh.x
		if fl.y < a.position.y:
			shift.y = a.position.y - fl.y
		elif fh.y > a.end.y:
			shift.y = a.end.y - fh.y
		pos += Vector3(shift.x, 0, shift.y)
	var pxf := xf * Transform3D(rot, pos)
	for bx in p.boxes:
		b.box(pxf * Transform3D(Basis(), Vector3(bx[0], bx[1], bx[2])), Vector3(bx[3], bx[4], bx[5]), str(bx[6]), HouseBuilder.mat(str(bx[6])), false, 1.0)
	if p.get("collide", true):
		var sh := BoxShape3D.new()
		sh.size = hi - lo
		b.add_shape(pxf * Transform3D(Basis(), (lo + hi) / 2), sh)
