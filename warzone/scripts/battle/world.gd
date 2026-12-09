class_name World
extends Node3D
## "Ash Island" — the 2 km battle royale map, generated in code from a fixed seed
## (same map every match). Regions: military airport (west), river + bridge,
## city (centre-east), village + farms (west), forest, snowy mountains (north)
## with a tunnel and a radar base, desert (east), industrial zone and sea port
## (south-east). Every building is enterable (doors, stairs, floors, roof).

const SIZE := 2000.0
const N := 161                     # terrain grid vertices per side
const CELL := SIZE / (N - 1)       # 12.5 m
const WATER := 0.0
const BRIDGE_Z := 90.0

# POIs: name_ar, name_en, centre
const POIS := [
	["المطار العسكري", "Military Airport", Vector2(-480, 430)],
	["المدينة", "City", Vector2(380, -40)],
	["القرية", "Village", Vector2(-600, -150)],
	["الميناء", "Port", Vector2(600, 800)],
	["المنطقة الصناعية", "Industrial", Vector2(720, 520)],
	["قاعدة الرادار", "Radar Base", Vector2(200, -680)],
	["الجسر", "Bridge", Vector2(-40, 90)],
	["الغابة", "Forest", Vector2(-320, -60)],
	["الصحراء", "Desert", Vector2(780, 40)],
	["المزارع", "Farms", Vector2(-820, -320)],
]

static var _n1: FastNoiseLite
static var _n2: FastNoiseLite
static var _n3: FastNoiseLite
static var _grid: PackedFloat32Array

var quality := 2                  # 0 low .. 4 ultra
var loot_points: Array[Vector3] = []
var vehicle_points: Array[Transform3D] = []
var roads: Array = []             # Array[PackedVector2Array]
var building_rects: Array = []    # [Rect2 (xz), yaw] for minimap
var mats := {}
var houses: Array = []            # HouseKit info dicts (doors, stairs, lamps, loot)
var house_kit := HouseKit.new()
var rng := RandomNumberGenerator.new()

# ---------------------------------------------------------------- height
static func _noise() -> void:
	if _n1:
		return
	_n1 = FastNoiseLite.new()
	_n1.seed = 7
	_n1.frequency = 0.0022
	_n1.fractal_octaves = 4
	_n2 = FastNoiseLite.new()
	_n2.seed = 11
	_n2.frequency = 0.0035
	_n2.fractal_type = FastNoiseLite.FRACTAL_RIDGED
	_n2.fractal_octaves = 4
	_n3 = FastNoiseLite.new()
	_n3.seed = 3
	_n3.frequency = 0.012
	_n3.fractal_octaves = 2

static func river_x(z: float) -> float:
	return -40.0 + sin(z * 0.004) * 40.0 + sin(z * 0.011) * 10.0

static func _flat(h: float, x: float, z: float) -> float:
	# rectangles: centre, half extents, target, edge
	var rects := [
		[Vector2(-480, 430), Vector2(340, 150), 6.0, 60.0],   # airport
		[Vector2(600, 790), Vector2(150, 90), 3.0, 50.0],     # port
		[Vector2(200, -440), Vector2(16, 130), 22.0, 26.0],   # tunnel corridor
	]
	var circles := [
		[Vector2(380, -40), 270.0, 10.0, 90.0],    # city
		[Vector2(-600, -150), 150.0, 12.0, 70.0],  # village
		[Vector2(720, 520), 130.0, 7.0, 60.0],     # industrial
		[Vector2(200, -680), 110.0, 22.0, 70.0],   # radar base valley
		[Vector2(-820, -320), 120.0, 14.0, 70.0],  # farms
	]
	for r in rects:
		var c: Vector2 = r[0]
		var he: Vector2 = r[1]
		var dx := maxf(absf(x - c.x) - he.x, 0.0)
		var dz := maxf(absf(z - c.y) - he.y, 0.0)
		var d := sqrt(dx * dx + dz * dz)
		h = lerpf(r[2], h, smoothstep(0.0, r[3], d))
	for c in circles:
		var d := maxf(Vector2(x, z).distance_to(c[0]) - c[1], 0.0)
		h = lerpf(c[2], h, smoothstep(0.0, c[3], d))
	return h

static func height_raw(x: float, z: float) -> float:
	_noise()
	var ax := absf(x) / 960.0
	var az := absf(z) / 960.0
	var d := pow(ax * ax * ax * ax + az * az * az * az, 0.25) + _n3.get_noise_2d(x * 0.15, z * 0.15) * 0.07
	var island := 1.0 - smoothstep(0.9, 1.0, d)
	var base := 9.0 + _n1.get_noise_2d(x, z) * 16.0
	var m := smoothstep(-300.0, -620.0, z) * (0.55 + 0.45 * smoothstep(500.0, -200.0, x))
	base += m * (55.0 + (_n2.get_noise_2d(x, z) * 0.5 + 0.5) * 190.0)
	var desert := smoothstep(420.0, 620.0, x) * (1.0 - m)
	base = lerpf(base, 9.0 + _n3.get_noise_2d(x, z) * 5.0 + _n1.get_noise_2d(x * 2.0, z) * 6.0, desert)
	var h := lerpf(-16.0, base, island)
	h = _flat(h, x, z)
	# river ravine to the sea
	if z > -320.0:
		var rd := absf(x - river_x(z))
		var depth := smoothstep(-320.0, -200.0, z)
		h = lerpf(h, minf(h, -5.0), (1.0 - smoothstep(14.0, 46.0, rd)) * depth)
	return h

static func _ensure_grid() -> void:
	if _grid.size() == N * N:
		return
	_grid.resize(N * N)
	for j in N:
		for i in N:
			_grid[j * N + i] = height_raw(-SIZE / 2 + i * CELL, -SIZE / 2 + j * CELL)

## Terrain surface height (matches the collision heightmap triangles closely).
static func height(x: float, z: float) -> float:
	_ensure_grid()
	var fx := clampf((x + SIZE / 2) / CELL, 0.0, N - 1.001)
	var fz := clampf((z + SIZE / 2) / CELL, 0.0, N - 1.001)
	var i := int(fx)
	var j := int(fz)
	var tx := fx - i
	var tz := fz - j
	var a := _grid[j * N + i]
	var b := _grid[j * N + i + 1]
	var c := _grid[(j + 1) * N + i]
	var d := _grid[(j + 1) * N + i + 1]
	return lerpf(lerpf(a, b, tx), lerpf(c, d, tx), tz)

static func desert_amount(x: float, z: float) -> float:
	var m := smoothstep(-300.0, -620.0, z)
	return smoothstep(420.0, 620.0, x) * (1.0 - m)

static func ground_point(x: float, z: float) -> Vector3:
	return Vector3(x, height(x, z), z)

# ---------------------------------------------------------------- build
func build() -> void:
	rng.seed = 2026
	_materials()
	_terrain()
	_water()
	_road_network()
	_airport()
	_city()
	_village()
	_farms()
	_industrial()
	_port()
	_bridge()
	_tunnel_and_radar()
	_vegetation()

func _tex(name: String) -> Texture2D:
	return load("res://assets/battle/%s.jpg" % name)

func _mat(albedo: String, tint := Color.WHITE, rough := 0.85, metal := 0.0, normal := "") -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	if albedo != "":
		m.albedo_texture = _tex(albedo)
	m.albedo_color = tint
	m.roughness = rough
	m.metallic = metal
	if normal != "" and quality >= 2:
		m.normal_enabled = true
		m.normal_texture = _tex(normal)
		m.normal_scale = 0.8
	m.texture_filter = BaseMaterial3D.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS_ANISOTROPIC
	return m

func _materials() -> void:
	mats.concrete = _mat("concrete", Color(0.86, 0.85, 0.83), 0.9, 0.0, "concrete_n")
	mats.beige = _mat("concrete", Color(0.95, 0.86, 0.7), 0.9, 0.0, "concrete_n")
	mats.terracotta = _mat("concrete", Color(0.8, 0.55, 0.45), 0.9, 0.0, "concrete_n")
	mats.dark = _mat("concrete", Color(0.42, 0.42, 0.46), 0.9, 0.0, "concrete_n")
	mats.floor = _mat("concrete", Color(0.55, 0.53, 0.5), 0.95)
	mats.asphalt = _mat("asphalt", Color(0.85, 0.85, 0.88), 0.92, 0.0, "asphalt_n")
	mats.runway = _mat("asphalt", Color(0.62, 0.62, 0.66), 0.9, 0.0, "asphalt_n")
	mats.metal = _mat("concrete", Color(0.5, 0.53, 0.56), 0.45, 0.7)
	mats.metal_dark = _mat("", Color(0.16, 0.17, 0.19), 0.5, 0.6)
	mats.glass = _mat("", Color(0.08, 0.1, 0.16), 0.08, 0.8)
	mats.wood = _mat("concrete", Color(0.5, 0.33, 0.2), 0.9)
	mats.white = _mat("", Color(0.92, 0.92, 0.9), 0.6)
	mats.yellow = _mat("", Color(0.95, 0.75, 0.15), 0.6)
	mats.purple_glow = StandardMaterial3D.new()
	mats.purple_glow.albedo_color = Color(0.6, 0.25, 1.0)
	mats.purple_glow.emission_enabled = true
	mats.purple_glow.emission = Color(0.6, 0.25, 1.0)
	mats.purple_glow.emission_energy_multiplier = 3.0
	mats.light = StandardMaterial3D.new()
	mats.light.albedo_color = Color(1, 0.9, 0.7)
	mats.light.emission_enabled = true
	mats.light.emission = Color(1, 0.85, 0.6)
	mats.light.emission_energy_multiplier = 4.0
	for c in [["c_red", Color(0.55, 0.12, 0.1)], ["c_blue", Color(0.1, 0.22, 0.45)], ["c_green", Color(0.15, 0.35, 0.2)], ["c_orange", Color(0.8, 0.4, 0.1)], ["c_purple", Color(0.3, 0.12, 0.5)]]:
		mats[c[0]] = _mat("concrete", c[1], 0.6, 0.4)
	mats.rock = _mat("asphalt", Color(0.75, 0.68, 0.62), 0.95)
	mats.bark = _mat("", Color(0.25, 0.17, 0.11), 0.95)
	mats.pine = _mat("", Color(0.09, 0.2, 0.11), 0.9)
	mats.leaf = _mat("", Color(0.17, 0.3, 0.12), 0.9)
	mats.field = _mat("grass", Color(0.95, 0.85, 0.45), 0.95)

# ---------------------------------------------------------------- terrain
const TERRAIN_SHADER := """
shader_type spatial;
render_mode cull_back;
uniform sampler2D t_grass : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D t_sand : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D t_snow : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D t_rock : source_color, filter_linear_mipmap_anisotropic, repeat_enable;
uniform sampler2D n_grass : hint_normal, filter_linear_mipmap, repeat_enable;
uniform bool use_normal = true;
varying vec3 wpos;
varying vec3 wn;
void vertex() {
	wpos = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	wn = NORMAL;
}
vec3 tri(sampler2D t, vec2 uv) {
	return mix(texture(t, uv).rgb, texture(t, uv * 0.23 + 0.37).rgb, 0.4);
}
void fragment() {
	vec2 uv = wpos.xz / 7.0;
	float macro = texture(t_grass, wpos.xz / 900.0).g;
	vec3 grass = tri(t_grass, uv) * mix(0.8, 1.15, macro) * vec3(0.74, 0.9, 0.62);
	grass = mix(vec3(dot(grass, vec3(0.3, 0.59, 0.11))), grass, 1.15);
	vec3 sand = tri(t_sand, uv * 0.9);
	vec3 snow = tri(t_snow, uv * 0.8);
	vec3 rock = tri(t_rock, uv * 0.6) * vec3(0.78, 0.72, 0.66);
	float s = clamp(COLOR.r + (1.0 - smoothstep(1.0, 3.0, wpos.y)), 0.0, 1.0);
	float field = COLOR.g;
	vec3 c = mix(grass, sand, s);
	c = mix(c, grass * vec3(1.25, 1.05, 0.55), field);
	float slope = 1.0 - wn.y;
	c = mix(c, rock, smoothstep(0.28, 0.5, slope));
	float sn = smoothstep(95.0, 120.0, wpos.y + macro * 30.0) * (1.0 - smoothstep(0.55, 0.8, slope));
	c = mix(c, snow, sn);
	c = mix(c, vec3(0.2, 0.18, 0.15), smoothstep(0.5, -3.0, wpos.y));
	ALBEDO = c;
	ROUGHNESS = mix(0.95, 0.75, sn);
	if (use_normal) { NORMAL_MAP = texture(n_grass, uv).rgb; NORMAL_MAP_DEPTH = 0.6; }
}
"""

func _terrain() -> void:
	_ensure_grid()
	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)
	var verts := PackedVector3Array()
	var cols := PackedColorArray()
	verts.resize(N * N)
	cols.resize(N * N)
	for j in N:
		for i in N:
			var x := -SIZE / 2 + i * CELL
			var z := -SIZE / 2 + j * CELL
			verts[j * N + i] = Vector3(x, _grid[j * N + i], z)
			var fld := 1.0 - smoothstep(60.0, 120.0, Vector2(x, z).distance_to(Vector2(-820, -320)))
			fld *= 0.5 + 0.5 * signf(sin(x * 0.08))
			cols[j * N + i] = Color(desert_amount(x, z), fld, 0)
	var arr := []
	arr.resize(Mesh.ARRAY_MAX)
	var idx := PackedInt32Array()
	for j in N - 1:
		for i in N - 1:
			var a := j * N + i
			idx.append_array([a, a + 1, a + N, a + 1, a + N + 1, a + N])
	arr[Mesh.ARRAY_VERTEX] = verts
	arr[Mesh.ARRAY_COLOR] = cols
	arr[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
	st.create_from(m, 0)
	st.generate_normals()
	var mi := MeshInstance3D.new()
	mi.name = "Terrain"
	mi.mesh = st.commit()
	var sm := ShaderMaterial.new()
	sm.shader = Shader.new()
	sm.shader.code = TERRAIN_SHADER
	sm.set_shader_parameter("t_grass", _tex("grass"))
	sm.set_shader_parameter("t_sand", _tex("sand"))
	sm.set_shader_parameter("t_snow", _tex("snow"))
	sm.set_shader_parameter("t_rock", _tex("asphalt"))
	sm.set_shader_parameter("n_grass", _tex("grass_n"))
	sm.set_shader_parameter("use_normal", quality >= 2)
	mi.material_override = sm
	add_child(mi)
	# collision (uniform scale: heights divided by cell size)
	var hs := HeightMapShape3D.new()
	hs.map_width = N
	hs.map_depth = N
	var data := PackedFloat32Array()
	data.resize(N * N)
	for k in N * N:
		data[k] = _grid[k] / CELL
	hs.map_data = data
	var body := StaticBody3D.new()
	body.name = "TerrainBody"
	var cs := CollisionShape3D.new()
	cs.shape = hs
	cs.scale = Vector3.ONE * CELL
	body.add_child(cs)
	add_child(body)

const WATER_SHADER := """
shader_type spatial;
render_mode cull_disabled, depth_draw_always;
uniform vec3 deep : source_color = vec3(0.02, 0.05, 0.1);
uniform vec3 shallow : source_color = vec3(0.08, 0.16, 0.24);
uniform sampler2D ripples : hint_normal, filter_linear_mipmap, repeat_enable;
varying vec3 wpos;
void vertex() {
	wpos = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	VERTEX.y += sin(wpos.x * 0.05 + TIME) * 0.15 + cos(wpos.z * 0.04 + TIME * 0.8) * 0.15;
}
void fragment() {
	vec2 uv = wpos.xz / 18.0;
	vec3 n1 = texture(ripples, uv + vec2(TIME * 0.02, TIME * 0.01)).rgb;
	vec3 n2 = texture(ripples, uv * 0.6 - vec2(TIME * 0.015, -TIME * 0.02)).rgb;
	NORMAL_MAP = mix(n1, n2, 0.5);
	NORMAL_MAP_DEPTH = 0.6;
	float fres = pow(1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0), 3.0);
	ALBEDO = mix(deep, shallow, fres);
	METALLIC = 0.2;
	ROUGHNESS = 0.06;
	SPECULAR = 0.8;
}
"""

func _water() -> void:
	var mi := MeshInstance3D.new()
	mi.name = "Sea"
	var pm := PlaneMesh.new()
	pm.size = Vector2(6000, 6000)
	pm.subdivide_width = 60
	pm.subdivide_depth = 60
	mi.mesh = pm
	mi.position.y = WATER
	var sm := ShaderMaterial.new()
	sm.shader = Shader.new()
	sm.shader.code = WATER_SHADER
	sm.set_shader_parameter("ripples", _tex("sand_n"))
	mi.material_override = sm
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mi)

# ---------------------------------------------------------------- roads
func _road_network() -> void:
	var bx := river_x(BRIDGE_Z)
	roads = [
		# airport → bridge → city
		PackedVector2Array([Vector2(-260, 330), Vector2(-200, 220), Vector2(-140, 120), Vector2(bx - 75, BRIDGE_Z), Vector2(bx + 75, BRIDGE_Z), Vector2(150, 40), Vector2(240, -20), Vector2(640, -20)]),
		# city north → tunnel → radar
		PackedVector2Array([Vector2(260, -200), Vector2(220, -280), Vector2(200, -330), Vector2(200, -560), Vector2(200, -640)]),
		# city south → industrial → port
		PackedVector2Array([Vector2(420, 140), Vector2(520, 300), Vector2(680, 440), Vector2(700, 600), Vector2(640, 730)]),
		# village → forest → bridge road
		PackedVector2Array([Vector2(-820, -320), Vector2(-700, -220), Vector2(-600, -150), Vector2(-420, -40), Vector2(-260, 60), Vector2(-140, 120)]),
		# city east → desert
		PackedVector2Array([Vector2(640, -20), Vector2(780, 40), Vector2(880, 120)]),
		# airport perimeter road to village
		PackedVector2Array([Vector2(-700, 300), Vector2(-720, 120), Vector2(-680, -40), Vector2(-600, -150)]),
	]
	var b := MeshBuilder.new()
	b.tile = 9.0
	for r in roads:
		_road_strip(b, r, 9.0)
	b.commit(self, "Roads", 0.0, false)

func _road_strip(b: MeshBuilder, pts: PackedVector2Array, width: float) -> void:
	var st := b._st("asphalt_road", mats.asphalt)
	var along := 0.0
	for k in pts.size() - 1:
		var a := pts[k]
		var c := pts[k + 1]
		var len := a.distance_to(c)
		var steps := maxi(1, int(len / 5.0))
		var dir := (c - a).normalized()
		var side := Vector2(-dir.y, dir.x) * width / 2
		for s in steps:
			var p0 := a.lerp(c, float(s) / steps)
			var p1 := a.lerp(c, float(s + 1) / steps)
			var q := [p0 - side, p0 + side, p1 + side, p1 - side]
			var v3: Array[Vector3] = []
			for p in q:
				v3.append(Vector3(p.x, _road_h(p), p.y))
			var u0 := along / 9.0
			along += len / steps
			var u1 := along / 9.0
			var uv := [Vector2(0, u0), Vector2(1, u0), Vector2(1, u1), Vector2(0, u1)]
			for i in [0, 2, 1, 0, 3, 2]:
				st.set_normal(Vector3.UP)
				st.set_uv(uv[i])
				st.add_vertex(v3[i])
		# lane markings
		if k % 1 == 0:
			var mk := 0.0
			while mk < len - 3:
				var p := a + dir * (mk + 1.5)
				b.box(Transform3D(Basis(Vector3.UP, -atan2(dir.y, dir.x) + PI / 2), Vector3(p.x, _road_h(p) + 0.03, p.y)), Vector3(0.18, 0.02, 3.0), "mark", mats.white, false)
				mk += 9.0

func _road_h(p: Vector2) -> float:
	# on the bridge span keep the deck height
	if absf(p.y - BRIDGE_Z) < 6 and absf(p.x - river_x(BRIDGE_Z)) < 76:
		return _bridge_h() + 0.05
	var h := height(p.x, p.y)
	# sample around to stay above coarse terrain triangles
	h = maxf(h, maxf(height(p.x + 4, p.y), height(p.x - 4, p.y)))
	h = maxf(h, maxf(height(p.x, p.y + 4), height(p.x, p.y - 4)))
	return h + 0.12

func _bridge_h() -> float:
	var bx := river_x(BRIDGE_Z)
	return maxf(height(bx - 75, BRIDGE_Z), height(bx + 75, BRIDGE_Z)) + 0.4

# ---------------------------------------------------------------- buildings
## Wall along local X centred at xf, with rectangular openings [cx, w, bottom, top].
func _wall(b: MeshBuilder, xf: Transform3D, length: float, h: float, t: float, holes: Array, mat_key: String, glass := true) -> void:
	holes.sort_custom(func(p, q): return p[0] < q[0])
	var x := -length / 2
	var mat: Material = mats[mat_key]
	for o in holes:
		var l := float(o[0]) - float(o[1]) / 2
		var r := float(o[0]) + float(o[1]) / 2
		if l > x:
			b.box(xf * Transform3D(Basis(), Vector3((x + l) / 2, h / 2, 0)), Vector3(l - x, h, t), mat_key, mat)
		var bot: float = o[2]
		var top: float = o[3]
		if bot > 0.01:
			b.box(xf * Transform3D(Basis(), Vector3((l + r) / 2, bot / 2, 0)), Vector3(r - l, bot, t), mat_key, mat)
		if top < h - 0.01:
			b.box(xf * Transform3D(Basis(), Vector3((l + r) / 2, (top + h) / 2, 0)), Vector3(r - l, h - top, t), mat_key, mat)
		if glass and bot > 0.01:
			b.box(xf * Transform3D(Basis(), Vector3((l + r) / 2, (bot + top) / 2, 0)), Vector3(r - l, top - bot, 0.05), "glass", mats.glass, false)
		x = r
	if x < length / 2:
		b.box(xf * Transform3D(Basis(), Vector3((x + length / 2) / 2, h / 2, 0)), Vector3(length / 2 - x, h, t), mat_key, mat)

func _windows(length: float, door := false) -> Array:
	var holes := []
	var n := int(length / 3.4)
	for i in n:
		var cx := -length / 2 + (i + 0.5) * length / n
		if door and absf(cx) < 1.6:
			continue
		holes.append([cx, 1.3, 0.95, 2.25])
	if door:
		holes.append([0.0, 1.5, 0.0, 2.35])
	return holes

## Enterable building: floors with stairs (ramps) and a flat roof with parapet.
func building(b: MeshBuilder, pos: Vector3, yaw: float, w: float, d: float, floors: int, mat_key := "concrete", door_side := 0) -> void:
	var base := Transform3D(Basis(Vector3.UP, yaw), pos)
	var fh := 3.3
	var t := 0.3
	var stair_w := 1.5
	var run := 4.6
	var sx := -w / 2 + t + stair_w / 2 + 0.1
	var sz0 := -d / 2 + t + 0.6
	# foundation + entrance ramp (so characters walk in without a ledge)
	b.box(base * Transform3D(Basis(), Vector3(0, -1.0, 0)), Vector3(w + 0.6, 2.2, d + 0.6), mat_key, mats[mat_key])
	var dz := d / 2 + 1.2 if door_side == 0 else -d / 2 - 1.2
	b.box(base * Transform3D(Basis(Vector3.RIGHT, 0.32 * signf(dz)), Vector3(0, -0.35, dz)), Vector3(2.6, 0.5, 2.6), "dark", mats.dark)
	for f in floors:
		var y := f * fh
		var fl := base * Transform3D(Basis(), Vector3(0, y, 0))
		# floor slab (with stair hole on upper floors)
		if f == 0:
			b.box(fl * Transform3D(Basis(), Vector3(0, 0.05, 0)), Vector3(w - 0.1, 0.1, d - 0.1), "floor", mats.floor)
		else:
			_slab_with_hole(b, fl, w, d, sx, stair_w, sz0, run)
		# walls
		var front := _windows(w, f == 0 and door_side == 0)
		var back := _windows(w, f == 0 and door_side == 1)
		_wall(b, fl * Transform3D(Basis(), Vector3(0, 0, d / 2 - t / 2)), w, fh, t, front, mat_key)
		_wall(b, fl * Transform3D(Basis(), Vector3(0, 0, -d / 2 + t / 2)), w, fh, t, back, mat_key)
		var side_holes := _windows(d - 2 * t)
		_wall(b, fl * Transform3D(Basis(Vector3.UP, PI / 2), Vector3(w / 2 - t / 2, 0, 0)), d - 2 * t, fh, t, side_holes, mat_key)
		_wall(b, fl * Transform3D(Basis(Vector3.UP, PI / 2), Vector3(-w / 2 + t / 2, 0, 0)), d - 2 * t, fh, t, side_holes.duplicate(true), mat_key)
		# floor band (detail)
		b.box(fl * Transform3D(Basis(), Vector3(0, 0.0, 0)), Vector3(w + 0.16, 0.22, d + 0.16), "dark", mats.dark, false)
		# stairs to the next floor / roof
		_stairs(b, fl * Transform3D(Basis(), Vector3(sx, 0, sz0 + run / 2)), stair_w, run, fh)
		loot_points.append(base * Vector3(w * 0.2, y + 0.4, d * 0.1))
		if w > 10:
			loot_points.append(base * Vector3(-w * 0.1, y + 0.4, -d * 0.2))
		# ceiling lamp
		b.box(fl * Transform3D(Basis(), Vector3(w * 0.15, fh - 0.2, 0)), Vector3(1.2, 0.06, 0.3), "light", mats.light, false)
	# roof + parapet + roof hatch box
	var ry := floors * fh
	var rf := base * Transform3D(Basis(), Vector3(0, ry, 0))
	_slab_with_hole(b, rf, w, d, sx, stair_w, sz0, run)
	for s in [[Vector3(0, 0.5, d / 2 - 0.15), Vector3(w, 1.0, 0.3)], [Vector3(0, 0.5, -d / 2 + 0.15), Vector3(w, 1.0, 0.3)], [Vector3(w / 2 - 0.15, 0.5, 0), Vector3(0.3, 1.0, d)], [Vector3(-w / 2 + 0.15, 0.5, 0), Vector3(0.3, 1.0, d)]]:
		b.box(rf * Transform3D(Basis(), s[0]), s[1], mat_key, mats[mat_key])
	# AC units / water tank on roof
	b.box(rf * Transform3D(Basis(), Vector3(w * 0.25, 0.6, -d * 0.2)), Vector3(1.6, 1.2, 1.2), "metal", mats.metal)
	building_rects.append([Vector2(pos.x, pos.z), Vector2(w, d), yaw])

func _slab_with_hole(b: MeshBuilder, xf: Transform3D, w: float, d: float, sx: float, sw: float, sz0: float, run: float) -> void:
	var th := 0.25
	var hx0 := sx - sw / 2 - 0.05
	var hx1 := sx + sw / 2 + 0.05
	var hz0 := sz0 - 0.05
	var hz1 := sz0 + run + 0.05
	# right of hole (full depth)
	b.box(xf * Transform3D(Basis(), Vector3((hx1 + w / 2) / 2, 0, 0)), Vector3(w / 2 - hx1, th, d), "floor", mats.floor)
	# left of hole
	if hx0 > -w / 2 + 0.01:
		b.box(xf * Transform3D(Basis(), Vector3((hx0 - w / 2) / 2, 0, 0)), Vector3(hx0 + w / 2, th, d), "floor", mats.floor)
	# in front of / behind the hole
	b.box(xf * Transform3D(Basis(), Vector3(sx, 0, (hz1 + d / 2) / 2)), Vector3(hx1 - hx0, th, d / 2 - hz1), "floor", mats.floor)
	b.box(xf * Transform3D(Basis(), Vector3(sx, 0, (hz0 - d / 2) / 2)), Vector3(hx1 - hx0, th, hz0 + d / 2), "floor", mats.floor)

## Ramp collision + step visuals going up along -Z from local origin (+run/2 → -run/2).
func _stairs(b: MeshBuilder, xf: Transform3D, w: float, run: float, rise: float) -> void:
	var ang := atan2(rise, run)
	var len := sqrt(run * run + rise * rise)
	# climbing toward +z (stairs start near the back wall)
	var ramp := Transform3D(Basis(Vector3.RIGHT, -ang), Vector3(0, rise / 2 - 0.08, 0))
	var s := BoxShape3D.new()
	s.size = Vector3(w, 0.16, len)
	b.add_shape(xf * ramp, s)
	var steps := 16
	for i in steps:
		var z := -run / 2 + (i + 0.5) * run / steps
		var hy := (i + 1) * rise / steps
		b.box(xf * Transform3D(Basis(), Vector3(0, hy / 2, z)), Vector3(w, hy, run / steps + 0.01), "dark", mats.dark, false)
	# railing
	b.box(xf * Transform3D(Basis(Vector3.RIGHT, -ang), Vector3(w / 2, rise / 2 + 0.9, 0)), Vector3(0.06, 0.06, len), "metal", mats.metal_dark, false)

# ---------------------------------------------------------------- airport
func _airport() -> void:
	var b := MeshBuilder.new()
	var c := Vector3(-480, 6.0, 430)
	b.tile = 12.0
	# runway + taxiway + apron
	b.box_at(c + Vector3(0, 0.12, 60), Vector3(640, 0.3, 46), "runway", mats.runway, true)
	b.box_at(c + Vector3(0, 0.1, -10), Vector3(560, 0.3, 18), "runway", mats.runway, true)
	b.box_at(c + Vector3(0, 0.1, -75), Vector3(420, 0.3, 110), "runway", mats.runway, true)
	b.tile = 4.0
	# runway markings and edge lights
	for i in 30:
		var x := -300 + i * 20.7
		b.box_at(c + Vector3(x, 0.29, 60), Vector3(10, 0.02, 0.9), "mark", mats.white, false)
		b.box_at(c + Vector3(x, 0.5, 60 + 24), Vector3(0.3, 0.4, 0.3), "light", mats.light, false)
		b.box_at(c + Vector3(x, 0.5, 60 - 24), Vector3(0.3, 0.4, 0.3), "light", mats.light, false)
	for k in 8:
		b.box_at(c + Vector3(-300 + 6, 0.29, 60 - 17 + k * 4.8), Vector3(26, 0.02, 1.6), "mark", mats.white, false)
		b.box_at(c + Vector3(300 - 6, 0.29, 60 - 17 + k * 4.8), Vector3(26, 0.02, 1.6), "mark", mats.white, false)
	# terminal (2 floors, glass front)
	building(b, c + Vector3(-60, 0.2, -170), 0.0, 64, 22, 2, "white" if false else "concrete", 0)
	b.box_at(c + Vector3(-60, 7.4, -158), Vector3(66, 0.6, 6), "metal", mats.metal, true)   # canopy
	# control tower: base building + shaft + glass cab
	building(b, c + Vector3(120, 0.2, -170), 0.0, 12, 12, 1, "dark", 0)
	b.box_at(c + Vector3(120, 16, -170), Vector3(5, 26, 5), "concrete", mats.concrete, true)
	b.box_at(c + Vector3(120, 30.5, -170), Vector3(11, 4, 11), "glass", mats.glass, true)
	b.box_at(c + Vector3(120, 33, -170), Vector3(12.5, 1, 12.5), "dark", mats.dark, true)
	b.box_at(c + Vector3(120, 35, -170), Vector3(0.4, 4, 0.4), "metal", mats.metal_dark, false)
	b.box_at(c + Vector3(120, 37.2, -170), Vector3(0.6, 0.6, 0.6), "purple_glow", mats.purple_glow, false)
	# hangars (enterable, open front)
	for k in 3:
		var hc := c + Vector3(-260 + k * 70, 0.2, -150)
		_hangar(b, hc, 52, 40, 16)
		loot_points.append(hc + Vector3(10, 0.5, 0))
		loot_points.append(hc + Vector3(-12, 0.5, -10))
	# fence around the apron
	for i in 40:
		var x := -340 + i * 17.0
		b.box_at(c + Vector3(x, 1.3, -205), Vector3(17, 2.6, 0.12), "metal_dark", mats.metal_dark, true)
	building_rects.append([Vector2(c.x, c.z + 60), Vector2(640, 46), 0.0])
	b.commit(self, "Airport", 1400.0)
	# parked cargo plane (static, fictional design)
	var plane := Node3D.new()
	plane.position = c + Vector3(80, 0, -70)
	plane.rotation.y = 0.3
	add_child(plane)
	var pb := MeshBuilder.new()
	build_plane_mesh(pb, mats)
	pb.commit(plane, "ParkedPlane", 1400.0)
	vehicle_points.append(Transform3D(Basis(Vector3.UP, 0.0), c + Vector3(-40, 0.8, -110)))
	vehicle_points.append(Transform3D(Basis(Vector3.UP, 1.2), c + Vector3(150, 0.8, -120)))

func _hangar(b: MeshBuilder, c: Vector3, w: float, d: float, h: float) -> void:
	var t := 0.4
	b.box_at(c + Vector3(0, h / 2, -d / 2), Vector3(w, h, t), "metal", mats.metal)
	b.box_at(c + Vector3(-w / 2, h / 2, 0), Vector3(t, h, d), "metal", mats.metal)
	b.box_at(c + Vector3(w / 2, h / 2, 0), Vector3(t, h, d), "metal", mats.metal)
	# curved roof made of tilted panels
	for i in 8:
		var a0 := PI * i / 8.0
		var a1 := PI * (i + 1) / 8.0
		var p0 := Vector3(cos(a0) * w / 2, h + sin(a0) * 6, 0)
		var p1 := Vector3(cos(a1) * w / 2, h + sin(a1) * 6, 0)
		var mid := (p0 + p1) / 2
		var ang := atan2(p1.y - p0.y, p1.x - p0.x)
		b.box(Transform3D(Basis(Vector3.BACK, ang), c + mid), Vector3(p0.distance_to(p1) + 0.2, 0.3, d), "metal", mats.metal)
	# front header beam + lights
	b.box_at(c + Vector3(0, h - 0.6, d / 2), Vector3(w, 1.2, 0.6), "metal_dark", mats.metal_dark)
	for i in 4:
		b.box_at(c + Vector3(-w / 2 + 8 + i * 12, h - 0.4, 0), Vector3(2, 0.2, 0.6), "light", mats.light, false)
	b.box_at(c + Vector3(0, 0.12, 0), Vector3(w - 1, 0.2, d - 1), "floor", mats.floor)
	building_rects.append([Vector2(c.x, c.z), Vector2(w, d), 0.0])

## Fictional twin-prop transport plane (used parked and as the drop plane).
static func build_plane_mesh(b: MeshBuilder, m: Dictionary) -> void:
	var body := CylinderMesh.new()
	body.top_radius = 2.6
	body.bottom_radius = 2.6
	body.height = 30
	body.radial_segments = 14
	b.mesh(Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(0, 4.2, 0)), body, "pl_body", m.metal)
	var nose := CylinderMesh.new()
	nose.top_radius = 0.6
	nose.bottom_radius = 2.6
	nose.height = 6
	nose.radial_segments = 14
	b.mesh(Transform3D(Basis(Vector3.RIGHT, -PI / 2), Vector3(0, 4.0, -18)), nose, "pl_body", m.metal)
	var tail := CylinderMesh.new()
	tail.top_radius = 0.8
	tail.bottom_radius = 2.6
	tail.height = 9
	tail.radial_segments = 14
	b.mesh(Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(0, 5.0, 19.5)), tail, "pl_body", m.metal)
	b.box_at(Vector3(0, 6.4, -1), Vector3(40, 0.5, 6), "pl_dark", m.metal_dark, true)
	b.box_at(Vector3(0, 9.5, 21.5), Vector3(0.5, 7, 5), "pl_dark", m.metal_dark, true)
	b.box_at(Vector3(0, 6.5, 22.5), Vector3(14, 0.4, 3.5), "pl_dark", m.metal_dark, true)
	for s in [-1.0, 1.0]:
		var eng := CylinderMesh.new()
		eng.top_radius = 0.9
		eng.bottom_radius = 1.0
		eng.height = 5
		b.mesh(Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(s * 8, 5.6, -3)), eng, "pl_dark", m.metal_dark)
		b.box_at(Vector3(s * 8, 5.6, -5.7), Vector3(5.6, 0.25, 0.25), "pl_dark", m.metal_dark, false)
		b.box_at(Vector3(s * 19.5, 6.5, -1), Vector3(1.2, 0.3, 1.2), "pl_glow", m.purple_glow, false)
	b.box_at(Vector3(0, 4.6, -17.3), Vector3(3.4, 1.0, 1.2), "pl_glass", m.glass, false)
	# landing gear
	for p in [Vector3(-2.5, 0.9, 2), Vector3(2.5, 0.9, 2), Vector3(0, 0.9, -13)]:
		b.box_at(p, Vector3(0.6, 1.8, 1.4), "pl_dark", m.metal_dark, true)

# ---------------------------------------------------------------- city
func _city() -> void:
	var b := MeshBuilder.new()
	var c := Vector2(380, -40)
	var keys := ["concrete", "beige", "terracotta", "concrete", "dark", "beige"]
	# street grid: avenues every 70 m; blocks hold 1-2 buildings
	for gx in range(-3, 4):
		for gz in range(-3, 4):
			var bc := c + Vector2(gx * 70, gz * 70)
			if bc.distance_to(c) > 250 or (gz == 0):
				continue  # main avenue (gz == 0) stays open
			var n := 1 if rng.randf() < 0.45 else 2
			for k in n:
				var w := rng.randf_range(12, 20)
				var d := rng.randf_range(10, 16)
				var off := Vector2(0, 0) if n == 1 else Vector2(-14 + k * 28, rng.randf_range(-6, 6))
				var p := bc + off
				var floors := rng.randi_range(1, 4) if bc.distance_to(c) > 120 else rng.randi_range(2, 5)
				building(b, ground_point(p.x, p.y) + Vector3(0, 0.15, 0), [0.0, PI][rng.randi() % 2], w, d, floors, keys[rng.randi() % keys.size()])
	# sidewalks along the main avenue + street lamps
	for i in 24:
		var x := c.x - 260 + i * 22
		var y := height(x, c.y) + 0.2
		b.box_at(Vector3(x, y + 3, c.y + 8), Vector3(0.2, 6, 0.2), "metal_dark", mats.metal_dark, true)
		b.box_at(Vector3(x, y + 6, c.y + 7), Vector3(0.4, 0.2, 1.8), "light", mats.light, false)
		if i % 5 == 2:
			vehicle_points.append(Transform3D(Basis(Vector3.UP, PI / 2), Vector3(x, y + 1.0, c.y - 3)))
	b.commit(self, "City", 1500.0)

# ---------------------------------------------------------------- village & farms
func _village() -> void:
	Registry.ensure()
	var b := MeshBuilder.new()
	var c := Vector2(-600, -150)
	# every house blueprint in the registry (built-in + mods) appears in the village
	var ids: Array = Registry.houses.keys()
	ids.sort()
	for i in 11:
		var a := TAU * i / 11.0 + rng.randf_range(-0.12, 0.12)
		var r := rng.randf_range(55, 120)
		var p := c + Vector2(cos(a), sin(a)) * r
		# the front (+z) faces the village centre
		var yaw := atan2(c.x - p.x, c.y - p.y)
		place_house(b, str(ids[i % ids.size()]), p, yaw)
	# low stone walls
	for i in 10:
		var a := rng.randf() * TAU
		# garden walls stay inside the ring of houses
		var p := c + Vector2(cos(a), sin(a)) * rng.randf_range(18, 40)
		b.box_at(ground_point(p.x, p.y) + Vector3(0, 0.5, 0), Vector3(rng.randf_range(5, 9), 1.0, 0.5), "rock", mats.rock, true, a + PI / 2)
	vehicle_points.append(Transform3D(Basis(), ground_point(c.x + 20, c.y + 30) + Vector3(0, 1, 0)))
	b.commit(self, "Village", 1400.0)

## Places a registry house with its floor just above the highest ground under
## the footprint (the deep plinth hides the slope), and records it for gameplay.
func place_house(b: MeshBuilder, id: String, p: Vector2, yaw: float) -> Dictionary:
	var bp: Dictionary = Registry.houses.get(id, Registry.houses.cottage)
	var w: float = float(bp.size[0])
	var d: float = float(bp.size[1])
	var bas := Basis(Vector3.UP, yaw)
	var top := -INF
	for k in [Vector3(-w, 0, -d), Vector3(w, 0, -d), Vector3(-w, 0, d), Vector3(w, 0, d), Vector3.ZERO, Vector3(0, 0, d + 2.0)]:
		var q: Vector3 = Vector3(p.x, 0, p.y) + bas * (k / 2)
		top = maxf(top, height(q.x, q.z))
	var xf := Transform3D(bas, Vector3(p.x, top + 0.2, p.y))
	var info := house_kit.build(b, xf, bp)
	info["id"] = id
	houses.append(info)
	for lp in info.loot:
		loot_points.append(lp)
	building_rects.append([p, Vector2(w, d), yaw])
	# warm interior lights (one per house on mid settings, all on high)
	var n := 0
	for lp in info.lamps:
		if quality < 2 or (quality < 3 and n >= 1):
			break
		var l := OmniLight3D.new()
		l.light_color = Color(1, 0.82, 0.6)
		l.light_energy = 1.3
		l.omni_range = 6.5
		l.distance_fade_enabled = true
		l.distance_fade_begin = 50.0
		l.distance_fade_length = 15.0
		add_child(l)
		l.position = lp
		n += 1
	return info

func _farms() -> void:
	var b := MeshBuilder.new()
	var c := Vector2(-820, -320)
	# barn (big, enterable through the door) + farmhouses
	building(b, ground_point(c.x + 40, c.y - 30) + Vector3(0, 0.15, 0), 0.3, 18, 12, 1, "terracotta", 0)
	place_house(b, "farmhouse", c + Vector2(-20, -60), 0.4)
	place_house(b, "farmhouse", c + Vector2(25, 55), PI + 0.2)
	building(b, ground_point(c.x - 40, c.y + 40) + Vector3(0, 0.15, 0), -0.5, 16, 11, 1, "wood", 0)
	# silos
	for k in 2:
		var cyl := CylinderMesh.new()
		cyl.top_radius = 3
		cyl.bottom_radius = 3
		cyl.height = 14
		var p := ground_point(c.x + 70 + k * 8, c.y - 20)
		b.mesh(Transform3D(Basis(), p + Vector3(0, 7, 0)), cyl, "metal", mats.metal)
		var s := CylinderShape3D.new()
		s.radius = 3
		s.height = 14
		b.add_shape(Transform3D(Basis(), p + Vector3(0, 7, 0)), s)
	# hay bales
	for i in 14:
		var p := c + Vector2(rng.randf_range(-100, 100), rng.randf_range(-90, 90))
		b.box_at(ground_point(p.x, p.y) + Vector3(0, 0.7, 0), Vector3(1.6, 1.4, 2.2), "field", mats.field, true, rng.randf() * PI)
	vehicle_points.append(Transform3D(Basis(Vector3.UP, 0.4), ground_point(c.x + 10, c.y + 5) + Vector3(0, 1, 0)))
	b.commit(self, "Farms", 1300.0)

# ---------------------------------------------------------------- industrial & port
func _industrial() -> void:
	var b := MeshBuilder.new()
	var c := Vector2(720, 520)
	building(b, ground_point(c.x - 30, c.y) + Vector3(0, 0.15, 0), 0.0, 40, 24, 2, "dark", 0)
	building(b, ground_point(c.x + 45, c.y + 50) + Vector3(0, 0.15, 0), PI / 2, 26, 18, 1, "concrete", 0)
	for k in 3:
		var cyl := CylinderMesh.new()
		cyl.top_radius = 1.4
		cyl.bottom_radius = 2.0
		cyl.height = 34
		var p := ground_point(c.x - 52 + k * 12, c.y - 30)
		b.mesh(Transform3D(Basis(), p + Vector3(0, 17, 0)), cyl, "terracotta", mats.terracotta)
		var s := CylinderShape3D.new()
		s.radius = 2
		s.height = 34
		b.add_shape(Transform3D(Basis(), p + Vector3(0, 17, 0)), s)
	for k in 4:
		var tank := CylinderMesh.new()
		tank.top_radius = 6
		tank.bottom_radius = 6
		tank.height = 9
		var p := ground_point(c.x + 30 + (k % 2) * 16, c.y - 40 + (k / 2) * 16)
		b.mesh(Transform3D(Basis(), p + Vector3(0, 4.5, 0)), tank, "metal", mats.metal)
		var s := CylinderShape3D.new()
		s.radius = 6
		s.height = 9
		b.add_shape(Transform3D(Basis(), p + Vector3(0, 4.5, 0)), s)
	vehicle_points.append(Transform3D(Basis(), ground_point(c.x, c.y + 40) + Vector3(0, 1, 0)))
	b.commit(self, "Industrial", 1400.0)

func _port() -> void:
	var b := MeshBuilder.new()
	var c := Vector3(600, 3.0, 800)
	# piers into the sea
	for k in 3:
		b.box_at(c + Vector3(-90 + k * 90, -1.0, 120), Vector3(24, 4.4, 110), "concrete", mats.concrete, true)
		for i in 6:
			b.box_at(c + Vector3(-90 + k * 90 + 11, 1.6, 70 + i * 20), Vector3(0.8, 0.8, 0.8), "yellow", mats.yellow, true)
	# warehouses
	for k in 3:
		building(b, c + Vector3(-110 + k * 75, 0.15, -40), 0.0, 34, 20, 1 + (k % 2), "dark" if k == 1 else "concrete", 0)
	# container stacks
	var cols := ["c_red", "c_blue", "c_green", "c_orange", "c_purple"]
	for i in 36:
		var p := c + Vector3(-120 + (i % 9) * 26, 0, 20 + (i / 9) * 14)
		var stack := 1 + rng.randi() % 3
		for s in stack:
			var key: String = cols[rng.randi() % cols.size()]
			b.box_at(p + Vector3(0, 1.3 + s * 2.6, 0), Vector3(12, 2.6, 2.5), key, mats[key], true)
	# cranes
	for k in 2:
		var p := c + Vector3(-60 + k * 120, 0, 85)
		for lx in [-5, 5]:
			for lz in [-4, 4]:
				b.box_at(p + Vector3(lx, 14, lz), Vector3(0.8, 28, 0.8), "yellow", mats.yellow, true)
		b.box_at(p + Vector3(0, 28.5, 10), Vector3(3, 2, 50), "yellow", mats.yellow, true)
		b.box_at(p + Vector3(0, 26, 0), Vector3(12, 2, 10), "yellow", mats.yellow, true)
	vehicle_points.append(Transform3D(Basis(Vector3.UP, PI / 2), c + Vector3(0, 1, -10)))
	b.commit(self, "Port", 1400.0)

# ---------------------------------------------------------------- bridge, tunnel, radar
func _bridge() -> void:
	var b := MeshBuilder.new()
	var bx := river_x(BRIDGE_Z)
	var y := _bridge_h()
	b.box_at(Vector3(bx, y - 0.4, BRIDGE_Z), Vector3(156, 0.8, 11), "concrete", mats.concrete, true)
	for s in [-1.0, 1.0]:
		b.box_at(Vector3(bx, y + 0.6, BRIDGE_Z + s * 5.3), Vector3(156, 1.2, 0.35), "concrete", mats.concrete, true)
		for i in 9:
			b.box_at(Vector3(bx - 72 + i * 18, y + 4, BRIDGE_Z + s * 5.3), Vector3(0.5, 8, 0.5), "metal", mats.metal, true)
		b.box_at(Vector3(bx, y + 8, BRIDGE_Z + s * 5.3), Vector3(146, 0.5, 0.5), "metal", mats.metal, true)
	for i in 4:
		var px := bx - 45 + i * 30
		var gh := height(px, BRIDGE_Z)
		b.box_at(Vector3(px, (gh + y) / 2 - 1, BRIDGE_Z), Vector3(3, y - gh + 2, 6), "concrete", mats.concrete, true)
	b.commit(self, "Bridge", 1500.0)

func _tunnel_and_radar() -> void:
	var b := MeshBuilder.new()
	var y := 22.0
	var z0 := -350.0
	var z1 := -540.0
	var len := z0 - z1
	var zc := (z0 + z1) / 2
	b.box_at(Vector3(193.5, y + 4, zc), Vector3(1.2, 8, len), "concrete", mats.concrete, true)
	b.box_at(Vector3(206.5, y + 4, zc), Vector3(1.2, 8, len), "concrete", mats.concrete, true)
	b.box_at(Vector3(200, y + 8.5, zc), Vector3(14.2, 1.2, len), "concrete", mats.concrete, true)
	for i in 12:
		b.box_at(Vector3(200, y + 7.8, z0 - 8 - i * 15.5), Vector3(2.5, 0.15, 0.4), "light", mats.light, false)
	# rock mass above the tunnel so it reads as cut through the mountain
	var rock := SphereMesh.new()
	rock.radial_segments = 10
	rock.rings = 6
	for i in 14:
		var z := z0 - 10 - i * 13
		var sc := Vector3(rng.randf_range(18, 26), rng.randf_range(8, 14), rng.randf_range(14, 20))
		b.mesh(Transform3D(Basis().scaled(sc), Vector3(200 + rng.randf_range(-3, 3), y + 9 + sc.y * 0.4, z)), rock, "rock", mats.rock)
	# portals
	for z in [z0, z1]:
		b.box_at(Vector3(200, y + 9.5, z), Vector3(18, 3, 1.5), "dark", mats.dark, true)
	# radar base
	var c := Vector3(200, 22.2, -690)
	building(b, c + Vector3(-25, 0, 10), 0.0, 22, 14, 2, "concrete", 0)
	building(b, c + Vector3(30, 0, 25), PI / 2, 14, 10, 1, "dark", 0)
	b.box_at(c + Vector3(20, 6, -30), Vector3(3, 12, 3), "metal", mats.metal, true)
	var dish := SphereMesh.new()
	dish.radius = 7
	dish.height = 7
	dish.is_hemisphere = true
	b.mesh(Transform3D(Basis(Vector3.RIGHT, 2.2), c + Vector3(20, 14, -30)), dish, "white", mats.white)
	b.box_at(c + Vector3(20, 13, -30), Vector3(0.6, 0.6, 0.6), "purple_glow", mats.purple_glow, false)
	vehicle_points.append(Transform3D(Basis(), c + Vector3(0, 1, 40)))
	b.commit(self, "Tunnel", 1500.0)

# ---------------------------------------------------------------- vegetation
func _near_road(x: float, z: float, dist: float) -> bool:
	var p := Vector2(x, z)
	for r in roads:
		for k in r.size() - 1:
			if Geometry2D.get_closest_point_to_segment(p, r[k], r[k + 1]).distance_to(p) < dist:
				return true
	return false

func _blocked(x: float, z: float) -> bool:
	for poi in [[Vector2(-480, 430), 380.0], [Vector2(380, -40), 280.0], [Vector2(-600, -150), 150.0], [Vector2(600, 800), 190.0], [Vector2(720, 520), 150.0], [Vector2(200, -690), 110.0], [Vector2(-820, -320), 130.0]]:
		var c: Vector2 = poi[0]
		if c.distance_to(Vector2(x, z)) < poi[1]:
			return true
	return absf(x - 200) < 20 and z < -320 and z > -560

func _vegetation() -> void:
	var count: int = [500, 900, 1400, 1800, 2200][quality]
	var pine_xf: Array[Transform3D] = []
	var leaf_xf: Array[Transform3D] = []
	var rock_xf: Array[Transform3D] = []
	var bush_xf: Array[Transform3D] = []
	var chunks := {}
	var tries := 0
	while pine_xf.size() + leaf_xf.size() < count and tries < count * 12:
		tries += 1
		var x := rng.randf_range(-920, 920)
		var z := rng.randf_range(-920, 920)
		var h := height(x, z)
		if h < 2.5 or h > 130 or desert_amount(x, z) > 0.3 or _blocked(x, z):
			continue
		var forest := 0.5 + 0.5 * _n3.get_noise_2d(x * 0.3, z * 0.3)
		if forest < 0.45 and rng.randf() > 0.15:
			continue
		var slope := absf(height(x + 3, z) - height(x - 3, z)) + absf(height(x, z + 3) - height(x, z - 3))
		if slope > 6:
			continue
		if _near_road(x, z, 9):
			continue
		var s := rng.randf_range(0.8, 1.4)
		var xf := Transform3D(Basis(Vector3.UP, rng.randf() * TAU).scaled(Vector3(s, s * rng.randf_range(0.9, 1.25), s)), Vector3(x, h - 0.2, z))
		if h > 60 or rng.randf() < 0.55:
			pine_xf.append(xf)
		else:
			leaf_xf.append(xf)
		var key := Vector2i(int(floor(x / 250)), int(floor(z / 250)))
		if not chunks.has(key):
			chunks[key] = []
		chunks[key].append(Vector3(x, h, z))
	for i in count / 3:
		var x := rng.randf_range(-900, 900)
		var z := rng.randf_range(-900, 900)
		var h := height(x, z)
		if h < 1 or _blocked(x, z) or _near_road(x, z, 8):
			continue
		var s := rng.randf_range(0.6, 2.4) if h < 60 else rng.randf_range(1.5, 5.0)
		if rng.randf() < 0.5 or h > 50:
			rock_xf.append(Transform3D(Basis(Vector3.UP, rng.randf() * TAU).scaled(Vector3(s * 1.3, s * 0.7, s)), Vector3(x, h, z)))
		else:
			bush_xf.append(Transform3D(Basis(Vector3.UP, rng.randf() * TAU).scaled(Vector3.ONE * s * 0.7), Vector3(x, h, z)))
	# meshes
	var pine := _pine_mesh()
	var leaf := _leaf_mesh()
	var rock := SphereMesh.new()
	rock.radius = 1.0
	rock.height = 1.6
	rock.radial_segments = 7
	rock.rings = 4
	var bush := SphereMesh.new()
	bush.radius = 1.0
	bush.height = 1.4
	bush.radial_segments = 6
	bush.rings = 4
	_multi(pine, pine_xf, null, 700.0)
	_multi(leaf, leaf_xf, null, 600.0)
	_multi(rock, rock_xf, mats.rock, 600.0)
	_multi(bush, bush_xf, mats.leaf, 300.0, false)
	# trunk / rock collision in chunked bodies
	for key in chunks:
		var body := StaticBody3D.new()
		for p in chunks[key]:
			var cs := CollisionShape3D.new()
			var sh := CylinderShape3D.new()
			sh.radius = 0.4
			sh.height = 6
			cs.shape = sh
			cs.position = p + Vector3(0, 3, 0)
			body.add_child(cs)
		add_child(body)
	var rb := StaticBody3D.new()
	for xf in rock_xf:
		if xf.basis.get_scale().x < 1.2:
			continue
		var cs := CollisionShape3D.new()
		var sh := SphereShape3D.new()
		sh.radius = xf.basis.get_scale().y * 0.8
		cs.shape = sh
		cs.position = xf.origin
		rb.add_child(cs)
	add_child(rb)

func _multi(m: Mesh, xfs: Array[Transform3D], mat: Material, vis: float, shadow := true) -> void:
	if xfs.is_empty():
		return
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.mesh = m
	mm.instance_count = xfs.size()
	for i in xfs.size():
		mm.set_instance_transform(i, xfs[i])
	var mmi := MultiMeshInstance3D.new()
	mmi.multimesh = mm
	if mat:
		mmi.material_override = mat
	mmi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if shadow and quality >= 2 else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mmi)

func _pine_mesh() -> Mesh:
	var b := MeshBuilder.new()
	var trunk := CylinderMesh.new()
	trunk.top_radius = 0.18
	trunk.bottom_radius = 0.35
	trunk.height = 4
	trunk.radial_segments = 6
	b.mesh(Transform3D(Basis(), Vector3(0, 2, 0)), trunk, "bark", mats.bark)
	for k in 4:
		var cone := CylinderMesh.new()
		cone.top_radius = 0.05
		cone.bottom_radius = 3.0 - k * 0.6
		cone.height = 3.6
		cone.radial_segments = 8
		b.mesh(Transform3D(Basis(), Vector3(0, 3.5 + k * 2.1, 0)), cone, "pine", mats.pine)
	return _to_mesh(b)

func _leaf_mesh() -> Mesh:
	var b := MeshBuilder.new()
	var trunk := CylinderMesh.new()
	trunk.top_radius = 0.2
	trunk.bottom_radius = 0.35
	trunk.height = 4.5
	trunk.radial_segments = 6
	b.mesh(Transform3D(Basis(), Vector3(0, 2.25, 0)), trunk, "bark", mats.bark)
	var s := SphereMesh.new()
	s.radius = 2.4
	s.height = 4.0
	s.radial_segments = 9
	s.rings = 5
	for p in [Vector3(0, 6, 0), Vector3(1.3, 5.2, 0.6), Vector3(-1.2, 5.4, -0.7), Vector3(0.2, 7.2, -0.4)]:
		b.mesh(Transform3D(Basis().scaled(Vector3.ONE * 0.85), p), s, "leaf", mats.leaf)
	return _to_mesh(b)

func _to_mesh(b: MeshBuilder) -> ArrayMesh:
	var out := ArrayMesh.new()
	for key in b.tools:
		var st: SurfaceTool = b.tools[key]
		st.commit(out)
		out.surface_set_material(out.get_surface_count() - 1, b.mats[key])
	return out

## Minimap image built from the height field + roads + buildings.
func map_image(px := 512) -> Image:
	var img := Image.create(px, px, false, Image.FORMAT_RGB8)
	for j in px:
		for i in px:
			var x := -SIZE / 2 + (i + 0.5) * SIZE / px
			var z := -SIZE / 2 + (j + 0.5) * SIZE / px
			var h := height(x, z)
			var c: Color
			if h < 0.3:
				c = Color(0.07, 0.14, 0.24).lerp(Color(0.12, 0.22, 0.32), clampf(h + 6, 0, 6) / 6)
			else:
				c = Color(0.28, 0.36, 0.2).lerp(Color(0.75, 0.64, 0.42), desert_amount(x, z))
				if h < 3.5:
					c = c.lerp(Color(0.72, 0.65, 0.45), 0.6)
				c = c.lerp(Color(0.45, 0.42, 0.4), smoothstep(40, 90, h))
				c = c.lerp(Color(0.92, 0.93, 0.96), smoothstep(100, 125, h))
				var shade := (height(x - 6, z - 6) - h) * 0.03
				c = c.darkened(clampf(shade, -0.2, 0.35))
			img.set_pixel(i, j, c)
	var to_px := func(p: Vector2) -> Vector2: return (p + Vector2(SIZE, SIZE) / 2) * px / SIZE
	for r in roads:
		for k in r.size() - 1:
			var a: Vector2 = to_px.call(r[k])
			var e: Vector2 = to_px.call(r[k + 1])
			var steps := int(a.distance_to(e)) + 1
			for s in steps:
				var p := a.lerp(e, float(s) / steps)
				for o in [Vector2.ZERO, Vector2(1, 0), Vector2(0, 1)]:
					var q := Vector2i(p + o)
					if q.x >= 0 and q.y >= 0 and q.x < px and q.y < px:
						img.set_pixelv(q, Color(0.32, 0.3, 0.32))
	for br in building_rects:
		var c: Vector2 = to_px.call(br[0])
		var sz: Vector2 = br[1] * px / SIZE
		img.fill_rect(Rect2i(Vector2i(c - sz / 2), Vector2i(sz.max(Vector2(2, 2)))), Color(0.62, 0.6, 0.62))
	return img
