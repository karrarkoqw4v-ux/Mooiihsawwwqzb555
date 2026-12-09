class_name CarBodyBuilder
extends RefCounted
## Builds a road car body in code from its VehicleData (no model files):
## a smooth LOFTED shell (cross-sections along the car, like a clay model)
## with real wheel-arch cut-outs, tinted glass greenhouse, pillars, mirrors,
## lights, grille, diffuser, exhausts, interior seats and (hypercar) an
## active rear wing. Body coordinates: origin on the ground under the middle
## of the wheelbase, -Z = front, +X = right, metres.
##
## Returns handles the vehicle animates:
##   {lights: {head, tail, rev, ind_l, ind_r}, wing, doors: [Node3D…], body_meshes}

const RHO := 1.225

## Section stations per style. Each row:
## [z (−0.5 front … 0.5 rear, × length), yb, ys, yt (× height), w, wt (× half width), side_glass, top_glass]
## yb = underside, ys = belt line, yt = top surface; w = width at the shoulder,
## wt = width at the top. side/top glass apply to the segment to the NEXT row.
const STATIONS := {
	"sedan": [
		[-0.500, 0.17, 0.44, 0.47, 0.86, 0.80, false, false],
		[-0.488, 0.12, 0.52, 0.55, 0.96, 0.90, false, false],
		[-0.420, 0.10, 0.56, 0.60, 1.00, 0.94, false, false],
		[-0.260, 0.10, 0.58, 0.635, 1.00, 0.95, false, false],
		[-0.110, 0.10, 0.60, 0.66, 1.00, 0.95, true, true],
		[-0.030, 0.10, 0.61, 0.83, 1.00, 0.85, true, true],
		[0.050, 0.10, 0.615, 1.00, 1.00, 0.77, true, false],
		[0.220, 0.10, 0.62, 1.00, 1.00, 0.77, true, true],
		[0.330, 0.10, 0.625, 0.80, 1.00, 0.84, true, false],
		[0.400, 0.10, 0.63, 0.675, 1.00, 0.93, false, false],
		[0.470, 0.11, 0.62, 0.66, 1.00, 0.95, false, false],
		[0.493, 0.15, 0.55, 0.58, 0.96, 0.90, false, false],
		[0.500, 0.20, 0.49, 0.52, 0.90, 0.84, false, false],
	],
	"hyper": [
		[-0.500, 0.17, 0.27, 0.30, 0.76, 0.64, false, false],
		[-0.480, 0.13, 0.35, 0.39, 0.90, 0.78, false, false],
		[-0.380, 0.11, 0.42, 0.47, 0.98, 0.84, false, false],
		[-0.240, 0.11, 0.50, 0.56, 1.00, 0.80, false, false],
		[-0.130, 0.11, 0.50, 0.58, 1.00, 0.74, true, true],
		[0.020, 0.11, 0.52, 0.95, 0.97, 0.56, true, false],
		[0.130, 0.11, 0.54, 1.00, 0.98, 0.54, true, false],
		[0.250, 0.11, 0.58, 0.80, 1.00, 0.62, false, false],
		[0.390, 0.11, 0.62, 0.70, 1.00, 0.82, false, false],
		[0.470, 0.13, 0.62, 0.665, 0.98, 0.86, false, false],
		[0.500, 0.22, 0.56, 0.60, 0.90, 0.84, false, false],
	],
	"ev": [
		[-0.500, 0.18, 0.40, 0.43, 0.86, 0.78, false, false],
		[-0.482, 0.13, 0.47, 0.51, 0.96, 0.88, false, false],
		[-0.360, 0.11, 0.53, 0.58, 1.00, 0.92, false, false],
		[-0.220, 0.11, 0.57, 0.63, 1.00, 0.92, true, true],
		[-0.080, 0.11, 0.59, 0.88, 1.00, 0.80, true, true],
		[0.080, 0.11, 0.60, 1.00, 1.00, 0.74, true, true],
		[0.240, 0.11, 0.61, 0.96, 1.00, 0.74, true, true],
		[0.360, 0.11, 0.62, 0.74, 1.00, 0.86, false, false],
		[0.450, 0.12, 0.62, 0.68, 1.00, 0.92, false, false],
		[0.500, 0.20, 0.54, 0.58, 0.90, 0.84, false, false],
	],
}

# ------------------------------------------------------------------ materials
static func materials(v: VehicleData) -> Dictionary:
	var paint = StandardMaterial3D.new()
	paint.albedo_color = v.color("paint")
	paint.metallic = v.f("metallic")
	paint.roughness = 0.28
	paint.clearcoat_enabled = true
	paint.clearcoat = 1.0
	paint.clearcoat_roughness = 0.06
	var paint2 = StandardMaterial3D.new()
	paint2.albedo_color = v.color("paint2")
	paint2.metallic = 0.4
	paint2.roughness = 0.35
	var carbon = StandardMaterial3D.new()
	carbon.albedo_texture = _carbon_tex()
	carbon.albedo_color = Color(0.55, 0.55, 0.6)
	carbon.metallic = 0.35
	carbon.roughness = 0.32
	carbon.clearcoat_enabled = true
	carbon.uv1_scale = Vector3(6, 6, 6)
	var glass = StandardMaterial3D.new()
	glass.albedo_color = Color(0.025, 0.035, 0.05)   # opaque tinted glass: cheap on phones
	glass.metallic = 0.85
	glass.roughness = 0.03
	var trim = StandardMaterial3D.new()
	trim.albedo_color = Color(0.035, 0.035, 0.04)
	trim.roughness = 0.6
	var chrome = StandardMaterial3D.new()
	chrome.albedo_color = Color(0.85, 0.86, 0.9)
	chrome.metallic = 1.0
	chrome.roughness = 0.12
	var tyre = StandardMaterial3D.new()
	tyre.albedo_color = Color(0.045, 0.045, 0.05)
	tyre.roughness = 0.92
	var rim = StandardMaterial3D.new()
	rim.albedo_color = v.color("rim")
	rim.metallic = 0.95
	rim.roughness = 0.22
	var disc = StandardMaterial3D.new()
	disc.albedo_color = Color(0.32, 0.31, 0.3)
	disc.metallic = 0.8
	disc.roughness = 0.45
	var caliper = StandardMaterial3D.new()
	caliper.albedo_color = v.color("caliper")
	caliper.roughness = 0.4
	var seat = StandardMaterial3D.new()
	seat.albedo_color = Color(0.08, 0.07, 0.07)
	seat.roughness = 0.8
	return {"paint": paint, "paint2": paint2, "carbon": carbon, "glass": glass, "trim": trim, "chrome": chrome,
		"tyre": tyre, "rim": rim, "disc": disc, "caliper": caliper, "seat": seat,
		"head": _lamp(Color(1, 0.97, 0.9), 0.4), "tail": _lamp(Color(1, 0.04, 0.06), 0.3),
		"rev": _lamp(Color(0.95, 0.95, 1), 0.0), "ind_l": _lamp(Color(1, 0.55, 0.05), 0.0), "ind_r": _lamp(Color(1, 0.55, 0.05), 0.0)}

static func _lamp(c: Color, energy: float) -> StandardMaterial3D:
	var m = StandardMaterial3D.new()
	m.albedo_color = c.darkened(0.3)
	m.emission_enabled = true
	m.emission = c
	m.emission_energy_multiplier = energy
	m.roughness = 0.2
	return m

static var _carbon: ImageTexture
## Procedural 2×2 twill weave (carbon fibre) texture.
static func _carbon_tex() -> ImageTexture:
	if _carbon:
		return _carbon
	var img = Image.create(32, 32, true, Image.FORMAT_RGB8)
	for y in 32:
		for x in 32:
			var cell = ((x / 4) + (y / 4)) % 4
			var a = 0.09 if cell < 2 else 0.16
			var g = a + 0.03 * sin(float(x if cell < 2 else y) * 1.6)
			img.set_pixel(x, y, Color(g, g, g * 1.08))
	img.generate_mipmaps()
	_carbon = ImageTexture.create_from_image(img)
	return _carbon

# ------------------------------------------------------------------ build
static func build(parent: Node3D, v: VehicleData, wheel_z: Array) -> Dictionary:
	var m = materials(v)
	var L := v.f("length")
	var W := v.f("width") * 0.5
	var H := v.f("height")
	var style = str(v.d["style"])
	var rows: Array = STATIONS.get(style, STATIONS.sedan)
	var st = _stations(rows, L, W, H, v, wheel_z)
	var body = MeshInstance3D.new()
	body.name = "BodyShell"
	body.mesh = _loft(st, false)
	body.material_override = m.paint
	parent.add_child(body)
	var glass = MeshInstance3D.new()
	glass.name = "Glass"
	glass.mesh = _loft(st, true)
	glass.material_override = m.glass
	glass.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	parent.add_child(glass)
	var b = MeshBuilder.new()
	b.tile = 1.0
	var out = {"lights": {}, "wing": null, "doors": [], "mats": m}
	_details(b, v, st, m, L, W, H, style, out)
	b.commit(parent, "Detail", 0.0)
	# interior (visible through the glass)
	var ib = MeshBuilder.new()
	var seat_rows = [-0.02 * L] if int(v.d.seats) <= 2 else [-0.02 * L, 0.18 * L]
	for z in seat_rows:
		for sx in [-1.0, 1.0]:
			var x = sx * W * 0.42
			ib.box_at(Vector3(x, 0.42, z + 0.12), Vector3(0.5, 0.14, 0.5), "seat", m.seat, false)
			ib.box(Transform3D(Basis(Vector3.RIGHT, -0.2), Vector3(x, 0.78, z + 0.38)), Vector3(0.48, 0.62, 0.12), "seat", m.seat, false)
	ib.box_at(Vector3(0, 0.72, -0.2 * L * 0.5 - 0.35), Vector3(W * 1.6, 0.16, 0.4), "trim", m.trim, false)  # dashboard
	ib.box(Transform3D(Basis(Vector3.RIGHT, 1.2), Vector3(-W * 0.42, 0.86, -0.25 * L * 0.5 - 0.1)), Vector3(0.36, 0.36, 0.04), "trim", m.trim, false)  # wheel
	ib.commit(parent, "Interior", 120.0, false)
	return out

## Resamples the style rows, adds extra rows around each wheel and cuts the
## wheel arches (the underside rises over the tyre in a circle).
static func _stations(rows: Array, L: float, W: float, H: float, v: VehicleData, wheel_z: Array) -> Array:
	var zs = []
	for r in rows:
		zs.append(float(r[0]) * L)
	var ra = v.f("tyre_radius") + 0.045
	for wz in wheel_z:
		for k in [-1.12, -0.95, -0.75, -0.5, -0.25, 0.0, 0.25, 0.5, 0.75, 0.95, 1.12]:
			zs.append(float(wz) + k * ra)
	zs.sort()
	var out = []
	var last = -INF
	for z in zs:
		if z - last < 0.02 or z < rows[0][0] * L - 0.001 or z > rows[-1][0] * L + 0.001:
			continue
		last = z
		# interpolate the style rows at z
		var i = 0
		while i < rows.size() - 2 and float(rows[i + 1][0]) * L < z:
			i += 1
		var a: Array = rows[i]
		var c: Array = rows[i + 1]
		var t = clampf((z - float(a[0]) * L) / maxf(0.0001, (float(c[0]) - float(a[0])) * L), 0.0, 1.0)
		var s = {"z": z, "yb": lerpf(a[1], c[1], t) * H, "ys": lerpf(a[2], c[2], t) * H, "yt": lerpf(a[3], c[3], t) * H,
			"w": lerpf(a[4], c[4], t) * W, "wt": lerpf(a[5], c[5], t) * W, "gs": a[6], "gt": a[7]}
		if t >= 0.999 and i + 1 < rows.size():
			s.gs = c[6]
			s.gt = c[7]
		# wheel arch
		for wz in wheel_z:
			var dz = absf(z - float(wz))
			if dz < ra:
				var arch = v.f("tyre_radius") + 0.03 + sqrt(ra * ra - dz * dz)
				s.yb = maxf(s.yb, minf(arch, s.ys - 0.08))
		out.append(s)
	return out

## Cross-section ring (right half from the bottom centre to the top centre,
## then mirrored): 13 points.
static func _ring(s: Dictionary) -> Array:
	var yb: float = s.yb
	var ys: float = s.ys
	var yt: float = s.yt
	var w: float = s.w
	var wt: float = s.wt
	var r = [
		Vector2(0, yb), Vector2(w * 0.86, yb), Vector2(w, yb + (ys - yb) * 0.42), Vector2(w * 0.985, ys),
		Vector2(lerpf(w * 0.97, wt, 0.55), ys + (yt - ys) * 0.55), Vector2(wt, yt - (yt - ys) * 0.1), Vector2(wt * 0.55, yt), Vector2(0, yt),
	]
	var ring = []
	for p in r:
		ring.append(p)
	for k in range(r.size() - 2, 0, -1):
		ring.append(Vector2(-r[k].x, r[k].y))
	return ring  # 14 points, closed loop

## Body (glass=false) or greenhouse glass (glass=true) loft.
static func _loft(st: Array, glass: bool) -> ArrayMesh:
	var t = SurfaceTool.new()
	t.begin(Mesh.PRIMITIVE_TRIANGLES)
	t.set_smooth_group(0)
	var rings = []
	for s in st:
		rings.append(_ring(s))
	var n: int = rings[0].size()
	for i in st.size() - 1:
		var s0: Dictionary = st[i]
		var r0: Array = rings[i]
		var r1: Array = rings[i + 1]
		var z0: float = s0.z
		var z1: float = st[i + 1].z
		for k in n:
			var k2 = (k + 1) % n
			# segment k: points k → k2. Side glass = ring segments 3→4→5 (and
			# mirror 9→10→11 … indices 8..10), top glass = 5→6→7→8.
			var side = k in [3, 4, 9, 10]
			var top = k in [5, 6, 7, 8]
			if glass:
				if not ((side and s0.gs) or (top and s0.gt)):
					continue
			var off = 0.012 if glass else 0.0
			var a = _v(r0[k], z0, off)
			var b = _v(r0[k2], z0, off)
			var c = _v(r1[k2], z1, off)
			var d = _v(r1[k], z1, off)
			var u0 = float(k) / n
			var u1 = float(k + 1) / n
			_quad(t, a, b, c, d, Vector2(u0, z0), Vector2(u1, z0), Vector2(u1, z1), Vector2(u0, z1))
	if not glass:
		_cap(t, rings[0], st[0].z, true)
		_cap(t, rings[-1], st[-1].z, false)
	t.generate_normals()
	t.generate_tangents()
	return t.commit()

static func _v(p: Vector2, z: float, off: float) -> Vector3:
	var o = Vector2(signf(p.x) * off, off * 0.6)
	return Vector3(p.x + o.x, p.y + o.y, z)

static func _quad(t: SurfaceTool, a: Vector3, b: Vector3, c: Vector3, d: Vector3, ua: Vector2, ub: Vector2, uc: Vector2, ud: Vector2) -> void:
	# winding so the outside faces out (ring runs counter-clockwise seen from the front)
	for pair in [[a, ua], [c, uc], [b, ub], [a, ua], [d, ud], [c, uc]]:
		t.set_uv(pair[1])
		t.add_vertex(pair[0])

static func _cap(t: SurfaceTool, ring: Array, z: float, front: bool) -> void:
	var c = Vector3(0, (ring[0].y + ring[7].y) * 0.5, z)
	t.set_smooth_group(-1)
	for k in ring.size():
		var a = Vector3(ring[k].x, ring[k].y, z)
		var b = Vector3(ring[(k + 1) % ring.size()].x, ring[(k + 1) % ring.size()].y, z)
		var tri = [c, a, b] if front else [c, b, a]
		for p in tri:
			t.set_uv(Vector2(p.x, p.y))
			t.add_vertex(p)
	t.set_smooth_group(0)

## Station closest to z.
static func _at(st: Array, z: float) -> Dictionary:
	var best: Dictionary = st[0]
	for s in st:
		if absf(s.z - z) < absf(best.z - z):
			best = s
	return best

# ------------------------------------------------------------------ details
static func _details(b: MeshBuilder, v: VehicleData, st: Array, m: Dictionary, L: float, W: float, H: float, style: String, out: Dictionary) -> void:
	var front: Dictionary = st[1]
	var rear: Dictionary = st[-2]
	var zf: float = st[0].z
	var zr: float = st[-1].z
	var nose = _at(st, zf + 0.12)
	var tailst = _at(st, zr - 0.1)
	# --- headlights (slim LED units)
	var hl_y: float = nose.ys - 0.05
	var hl_w = 0.42 if style != "hyper" else 0.36
	for sx in [-1.0, 1.0]:
		var x: float = sx * (nose.w - hl_w * 0.5 - 0.06)
		b.box(Transform3D(Basis(Vector3.UP, -sx * 0.18), Vector3(x, hl_y, zf + 0.09)), Vector3(hl_w, 0.07 if style == "sedan" else 0.05, 0.12), "head", m.head, false)
		b.box(Transform3D(Basis(Vector3.UP, -sx * 0.18), Vector3(x, hl_y - 0.045, zf + 0.1)), Vector3(hl_w * 0.95, 0.018, 0.1), "trim", m.trim, false)
		# front indicators
		b.box_at(Vector3(sx * (nose.w - 0.05), hl_y - 0.1, zf + 0.12), Vector3(0.1, 0.035, 0.08), "ind_l" if sx < 0 else "ind_r", m["ind_l" if sx < 0 else "ind_r"], false)
	# --- grille / intakes
	match style:
		"sedan":
			b.box_at(Vector3(0, hl_y - 0.02, zf + 0.04), Vector3(nose.w * 1.1, 0.13, 0.06), "trim", m.trim, false)
			b.box_at(Vector3(0, front.yb + 0.16, zf + 0.06), Vector3(nose.w * 1.3, 0.12, 0.06), "trim", m.trim, false)
		"hyper":
			b.box_at(Vector3(0, nose.ys - 0.18, zf + 0.06), Vector3(0.34, 0.2, 0.06), "trim", m.trim, false)
			for sx in [-1.0, 1.0]:
				b.box_at(Vector3(sx * nose.w * 0.62, nose.yb + 0.12, zf + 0.12), Vector3(0.42, 0.14, 0.08), "trim", m.trim, false)
			b.box_at(Vector3(0, front.yb + 0.03, zf + 0.2), Vector3(W * 1.75, 0.03, 0.34), "carbon", m.carbon, false)  # splitter
		"ev":
			b.box_at(Vector3(0, front.yb + 0.12, zf + 0.07), Vector3(nose.w * 0.9, 0.08, 0.06), "trim", m.trim, false)
	# --- tail lights
	var tl_y: float = tailst.ys - 0.04
	match style:
		"sedan":
			b.box_at(Vector3(0, tl_y, zr - 0.04), Vector3(tailst.w * 1.9, 0.1, 0.06), "tail", m.tail, false)   # full-width bar
		"hyper":
			b.box_at(Vector3(0, tl_y + 0.02, zr - 0.03), Vector3(tailst.w * 1.7, 0.035, 0.06), "tail", m.tail, false)
			b.box_at(Vector3(0, rear.yb + 0.08, zr - 0.12), Vector3(W * 1.5, 0.16, 0.25), "carbon", m.carbon, false)   # diffuser
			for k in 5:
				b.box_at(Vector3(-W * 0.6 + k * W * 0.3, rear.yb + 0.08, zr - 0.06), Vector3(0.02, 0.15, 0.2), "carbon", m.carbon, false)
		"ev":
			for sx in [-1.0, 1.0]:
				b.box(Transform3D(Basis(Vector3.UP, sx * 0.15), Vector3(sx * (tailst.w - 0.28), tl_y, zr - 0.05)), Vector3(0.46, 0.07, 0.08), "tail", m.tail, false)
	for sx in [-1.0, 1.0]:
		b.box_at(Vector3(sx * tailst.w * 0.45, tl_y - 0.11, zr - 0.03), Vector3(0.14, 0.04, 0.05), "rev", m.rev, false)
		b.box_at(Vector3(sx * (tailst.w - 0.08), tl_y - 0.02, zr - 0.02), Vector3(0.1, 0.04, 0.05), "ind_l" if sx < 0 else "ind_r", m["ind_l" if sx < 0 else "ind_r"], false)
	# rear valance + exhausts (none on the EV)
	b.box_at(Vector3(0, rear.yb + 0.06, zr - 0.05), Vector3(rear.w * 1.75, 0.12, 0.1), "trim", m.trim, false)
	if style == "sedan":
		for sx in [-1.0, 1.0]:
			for dx in [0.0, 0.11]:
				b.box(Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(sx * (rear.w * 0.62 + dx), rear.yb + 0.08, zr + 0.01)), Vector3(0.09, 0.1, 0.09), "chrome", m.chrome, false)
	elif style == "hyper":
		b.box(Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(0, rear.yb + 0.26, zr - 0.02)), Vector3(0.36, 0.08, 0.12), "chrome", m.chrome, false)
	# --- side skirts, mirrors, door seams, handles
	var mid = _at(st, 0.0)
	b.box_at(Vector3(-mid.w * 0.9, mid.yb + 0.03, 0), Vector3(0.06, 0.06, v.f("wheelbase") - v.f("tyre_radius") * 2.2), "carbon" if style == "hyper" else "trim", m.carbon if style == "hyper" else m.trim, false)
	b.box_at(Vector3(mid.w * 0.9, mid.yb + 0.03, 0), Vector3(0.06, 0.06, v.f("wheelbase") - v.f("tyre_radius") * 2.2), "carbon" if style == "hyper" else "trim", m.carbon if style == "hyper" else m.trim, false)
	var ap: Dictionary = _first_glass(st)
	for sx in [-1.0, 1.0]:
		var mx: float = sx * (ap.w + 0.1)
		b.box_at(Vector3(mx, ap.ys + 0.1, ap.z + 0.05), Vector3(0.16, 0.1, 0.1), "paint2", m.paint2, false)
		b.box_at(Vector3(sx * (ap.w + 0.02), ap.ys + 0.08, ap.z + 0.08), Vector3(0.06, 0.03, 0.05), "paint2", m.paint2, false)
		# door seams + handles
		var d0: float = ap.z + 0.1
		var d1: float = d0 + (1.1 if int(v.d.seats) <= 2 else 1.0)
		for z in ([d0, d1] if int(v.d.seats) <= 2 else [d0, d1, d1 + 0.92]):
			var s = _at(st, z)
			b.box_at(Vector3(sx * (s.w + 0.003), (s.yb + s.ys) * 0.5 + 0.04, z), Vector3(0.006, (s.ys - s.yb) * 0.8, 0.01), "trim", m.trim, false)
		var hs = _at(st, d1 - 0.25)
		b.box_at(Vector3(sx * (hs.w + 0.01), hs.ys - 0.09, d1 - 0.25), Vector3(0.02, 0.03, 0.16), "chrome" if style == "sedan" else "trim", m.chrome if style == "sedan" else m.trim, false)
	# B pillar + roof rails
	var bp = _at(st, ap.z + (1.15 if int(v.d.seats) <= 2 else 1.05))
	for sx in [-1.0, 1.0]:
		b.box_at(Vector3(sx * (lerpf(bp.w, bp.wt, 0.5) + 0.016), (bp.ys + bp.yt) * 0.5, bp.z), Vector3(0.02, (bp.yt - bp.ys) * 0.95, 0.09), "paint2", m.paint2, false)
	# --- style extras
	if style == "sedan":
		var dk = _at(st, zr - 0.18)
		b.box_at(Vector3(0, dk.yt + 0.02, zr - 0.18), Vector3(dk.wt * 1.7, 0.03, 0.14), "paint", m.paint, false)  # lip spoiler
		var hd = _at(st, zf + 1.0)
		for sx in [-1.0, 1.0]:
			b.box_at(Vector3(sx * 0.22, hd.yt + 0.012, zf + 1.0), Vector3(0.12, 0.02, 0.7), "trim", m.trim, false)  # hood vents
	elif style == "hyper":
		var side = _at(st, 0.32)
		for sx in [-1.0, 1.0]:
			b.box_at(Vector3(sx * (side.w - 0.02), (side.yb + side.ys) * 0.55, 0.32), Vector3(0.05, (side.ys - side.yb) * 0.6, 0.5), "trim", m.trim, false)  # side intake
			b.box_at(Vector3(sx * (_at(st, -0.55).w * 0.98), (_at(st, -0.55).yb + _at(st, -0.55).ys) * 0.5, -0.55), Vector3(0.03, 0.03, 1.0), "chrome", m.chrome, false)  # side sweep
		var eng = _at(st, zr - 0.75)
		b.box_at(Vector3(0, eng.yt + 0.01, zr - 0.75), Vector3(0.5, 0.03, 0.6), "carbon", m.carbon, false)   # engine cover spine
	# --- active wing (own node so it can rise / tilt)
	if bool(v.d.active_wing):
		var ws = _at(st, zr - 0.3)
		var wing = Node3D.new()
		wing.name = "Wing"
		wing.position = Vector3(0, ws.yt + 0.01, zr - 0.3)
		var wb = MeshBuilder.new()
		wb.box_at(Vector3(0, 0.0, 0.0), Vector3(ws.wt * 1.9, 0.035, 0.42), "carbon", m.carbon, false)
		for sx in [-1.0, 1.0]:
			wb.box_at(Vector3(sx * ws.wt * 0.55, -0.05, 0.08), Vector3(0.04, 0.1, 0.14), "carbon", m.carbon, false)
		wb.commit(wing, "WingMesh", 0.0)
		out.wing = wing
		out["wing_parent_y"] = ws.yt
	out.lights = {"head": m.head, "tail": m.tail, "rev": m.rev, "ind_l": m.ind_l, "ind_r": m.ind_r}
	out["mirror_z"] = ap.z
	out["front_z"] = zf
	out["rear_z"] = zr

static func _first_glass(st: Array) -> Dictionary:
	for s in st:
		if s.gs:
			return s
	return st[st.size() / 2]

## Front door panel (shown only while the door is open): hinged at its front edge.
static func door(side: float, z_front: float, length: float, bottom: float, belt: float, half_w: float, m: Dictionary) -> Node3D:
	var hinge = Node3D.new()
	hinge.name = "Door_" + ("L" if side < 0 else "R")
	hinge.position = Vector3(side * half_w, 0, z_front)
	var db = MeshBuilder.new()
	db.box_at(Vector3(side * -0.03, (bottom + belt) * 0.5, length * 0.5), Vector3(0.06, belt - bottom, length), "paint", m.paint, false)
	db.box_at(Vector3(side * -0.03, belt + 0.22, length * 0.45), Vector3(0.025, 0.42, length * 0.85), "glass", m.glass, false)
	db.box_at(Vector3(side * -0.07, (bottom + belt) * 0.55, length * 0.5), Vector3(0.03, (belt - bottom) * 0.8, length * 0.95), "seat", m.seat, false)
	db.commit(hinge, "DoorMesh", 0.0, false)
	hinge.visible = false
	return hinge

# ------------------------------------------------------------------ wheels
## Visual wheel: tyre, rim with 10 spokes, brake disc. (Children of the
## VehicleWheel3D, which spins and steers them.) side = -1 left, +1 right.
static func wheel_visual(v: VehicleData, m: Dictionary, side: float) -> Node3D:
	var r = v.f("tyre_radius")
	var w = v.f("tyre_width")
	var root = Node3D.new()
	root.name = "WheelVisual"
	var tyre = MeshInstance3D.new()
	var cyl = CylinderMesh.new()
	cyl.top_radius = r
	cyl.bottom_radius = r
	cyl.height = w
	cyl.radial_segments = 22
	cyl.rings = 1
	tyre.mesh = cyl
	tyre.rotation.z = PI / 2
	tyre.material_override = m.tyre
	root.add_child(tyre)
	var rim_r = r * 0.72
	var face = MeshInstance3D.new()
	var rc = CylinderMesh.new()
	rc.top_radius = rim_r
	rc.bottom_radius = rim_r
	rc.height = 0.02
	rc.radial_segments = 20
	face.mesh = rc
	face.rotation.z = PI / 2
	face.position.x = side * (w * 0.5 + 0.004)
	var dark = StandardMaterial3D.new()
	dark.albedo_color = Color(0.06, 0.06, 0.065)
	dark.roughness = 0.5
	face.material_override = dark
	root.add_child(face)
	var sb = MeshBuilder.new()
	for k in 10:
		var a = TAU * k / 10.0
		var xf = Transform3D(Basis(Vector3.RIGHT, a), Vector3(side * (w * 0.5 + 0.012), 0, 0))
		xf = xf.translated_local(Vector3(0, rim_r * 0.5, 0))
		sb.box(xf, Vector3(0.025, rim_r * 0.95, 0.045 if k % 2 == 0 else 0.03), "rim", m.rim, false)
	# rim lip + hub
	for k in 20:
		var a = TAU * k / 20.0
		var xf = Transform3D(Basis(Vector3.RIGHT, a), Vector3(side * (w * 0.5 + 0.01), 0, 0)).translated_local(Vector3(0, rim_r, 0))
		sb.box(xf, Vector3(0.03, 0.03, rim_r * TAU / 20.0 + 0.01), "rim", m.rim, false)
	sb.box_at(Vector3(side * (w * 0.5 + 0.02), 0, 0), Vector3(0.03, rim_r * 0.28, rim_r * 0.28), "chrome", m.chrome, false)
	sb.box_at(Vector3(side * (w * 0.5 - 0.035), 0, 0), Vector3(0.025, rim_r * 1.45, rim_r * 1.45), "disc", m.disc, false)
	sb.commit(root, "Rim", 0.0, false)
	return root

## Brake caliper (child of the wheel's steering knuckle, does not spin).
static func caliper(v: VehicleData, m: Dictionary, side: float) -> MeshInstance3D:
	var r = v.f("tyre_radius") * 0.72
	var mi = MeshInstance3D.new()
	var bm = BoxMesh.new()
	bm.size = Vector3(0.06, r * 0.5, r * 0.36)
	mi.mesh = bm
	mi.material_override = m.caliper
	mi.position = Vector3(side * (v.f("tyre_width") * 0.5 - 0.02), r * 0.55, -r * 0.35)
	return mi
