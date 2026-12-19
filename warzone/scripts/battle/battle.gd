class_name Battle
extends Node3D
## Match controller: world, soldiers, drop plane, zone, loot, vehicles, HUD, results.

const SKY_SHADER := """
shader_type sky;
uniform sampler2D pano : source_color, filter_linear_mipmap, repeat_enable;
uniform vec3 ground : source_color = vec3(0.12, 0.11, 0.16);
void sky() {
	vec3 d = normalize(EYEDIR);
	float t = acos(clamp(d.y, 0.0, 1.0)) / 1.5707963;
	vec2 uv = vec2(atan(d.x, -d.z) / 6.2831853 + 0.5, mix(0.16, 0.5, pow(t, 0.85)));
	vec3 c = textureLod(pano, uv, 0.0).rgb;
	vec3 top = textureLod(pano, vec2(0.5, 0.12), 6.0).rgb;
	c = mix(top, c, smoothstep(0.0, 0.55, t));
	float hz = smoothstep(-0.02, 0.05, d.y);
	c = mix(mix(ground, vec3(0.42, 0.36, 0.55), 0.6), c, hz);
	COLOR = c;
}
"""

## Sky, sun, fog and post effects. quality 0..4, weather 0 clear dusk, 1 rain, 2 fog.
static func make_environment(parent: Node, quality: int, weather: int) -> DirectionalLight3D:
	var we := WorldEnvironment.new()
	var e := Environment.new()
	var sky := Sky.new()
	# natural daylight sky (clear midday blue, overcast grey for rain/fog)
	var pm := ProceduralSkyMaterial.new()
	pm.sky_top_color = [Color(0.2, 0.42, 0.78), Color(0.36, 0.4, 0.46), Color(0.55, 0.58, 0.62)][weather]
	pm.sky_horizon_color = [Color(0.7, 0.8, 0.9), Color(0.55, 0.58, 0.62), Color(0.72, 0.74, 0.76)][weather]
	pm.sky_curve = 0.12
	pm.ground_bottom_color = Color(0.22, 0.24, 0.2)
	pm.ground_horizon_color = pm.sky_horizon_color
	pm.sun_angle_max = 18.0
	pm.sun_curve = 0.08
	pm.sky_energy_multiplier = 1.0
	sky.sky_material = pm
	sky.radiance_size = Sky.RADIANCE_SIZE_64
	e.background_mode = Environment.BG_SKY
	e.sky = sky
	e.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
	e.ambient_light_energy = 0.9
	e.ambient_light_sky_contribution = 0.35
	e.ambient_light_color = Color(0.62, 0.64, 0.66)
	e.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	e.tonemap_exposure = 1.1
	e.fog_enabled = true
	e.fog_light_color = [Color(0.68, 0.76, 0.86), Color(0.5, 0.53, 0.57), Color(0.7, 0.72, 0.74)][weather]
	e.fog_density = [0.0011, 0.0022, 0.0045][weather]
	e.fog_sky_affect = 0.35
	e.fog_aerial_perspective = 0.4
	e.glow_enabled = quality >= 2
	e.glow_intensity = 0.7
	e.glow_bloom = 0.05
	e.adjustment_enabled = true
	e.adjustment_saturation = 1.08
	e.adjustment_contrast = 1.06
	we.environment = e
	parent.add_child(we)
	var sun := DirectionalLight3D.new()
	sun.rotation_degrees = Vector3(-52, -130, 0)
	sun.light_color = Color(1.0, 0.96, 0.9)
	sun.light_energy = 2.1 if weather == 0 else 1.2
	sun.shadow_enabled = quality >= 1
	sun.directional_shadow_max_distance = [60.0, 90.0, 140.0, 200.0, 260.0][quality]
	sun.directional_shadow_mode = DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS if quality < 3 else DirectionalLight3D.SHADOW_PARALLEL_4_SPLITS
	sun.shadow_blur = 1.5
	parent.add_child(sun)
	var fill := DirectionalLight3D.new()
	fill.rotation_degrees = Vector3(-50, 60, 0)
	fill.light_color = Color(0.6, 0.7, 0.9)
	fill.light_energy = 0.35
	parent.add_child(fill)
	return sun

# =====================================================================
# match
# =====================================================================
const BOT_NAMES := ["Ghost", "Viper", "Raven", "Nomad", "Hawk", "Blaze", "Echo", "Titan", "Shadow", "Storm", "Falcon", "Cobra", "Wolf", "Frost", "Rogue", "Onyx", "Nova", "Raptor", "Jinn", "Zero", "صقر", "ذيب", "نمر", "رعد", "برق", "شبح", "قناص", "سهم", "أسد", "ليث", "فهد", "نسر", "Kaiser", "Drift", "Blade", "Sable", "Atlas", "Pyro", "Hex", "Volt"]

var cfg := {}
var quality := 2
var weather := 0
var world: World
var camera: Camera3D
var player: Soldier
var soldiers: Array = []
var vehicles: Array = []
var drive_keys := {}          # held driving buttons (d_gas, d_brake, d_left, …)
var veh_cam := 0              # 0 chase, 1 far chase, 2 driver's eye
var pickups: Array = []
var controls: TouchControls
var hud_layer: CanvasLayer
var map_tex: Texture2D
var sun: DirectionalLight3D
var sounds := {}
var _ambient: AudioStreamPlayer
var _plane_snd: AudioStreamPlayer
var weather_fx: GPUParticles3D

# plane
var plane: Node3D
var plane_path: Array = []   # [Vector2 start, Vector2 end]
var plane_t := 0.0
var plane_len := 1.0
const PLANE_ALT := 430.0
const PLANE_SPEED := 85.0

# camera
var cam_yaw := 0.0
var cam_pitch := -0.25
var aiming := false
var fpp := false
var _shake := 0.0

# zone
var zone_c := Vector2.ZERO
var zone_r := 0.0
var zone_from_c := Vector2.ZERO
var zone_from_r := 0.0
var zone_next_c := Vector2.ZERO
var zone_next_r := 0.0
var zone_phase := -1
var zone_timer := 0.0
var zone_shrinking := false
var zone_wall: MeshInstance3D
var _zone_tick := 0.0
const ZONES := [[1150.0, 0.0, 0.0, 0.0], [620.0, 80.0, 60.0, 1.0], [340.0, 60.0, 45.0, 2.0], [170.0, 45.0, 35.0, 4.0], [80.0, 35.0, 30.0, 6.0], [30.0, 25.0, 25.0, 9.0], [0.0, 20.0, 25.0, 14.0]]

var match_time := 0.0
var finished := false
var _lod_t := 0.0
var _skirmish_t := 0.0
var _interact_target: Variant = null
var _pickup_scan := 0.0
var placement := 0
var tdm_score := [0, 0]
var _respawn := {}
var paused := false
var loading: Control
var cam_lock := false   # test driver only
var rig := CameraRig.new()   # on-foot camera (spring arm, TPP/FPP blend)
var _env: Environment
var _fog_base := 0.001

func _ready() -> void:
	cfg = Game.match_cfg.duplicate()
	cfg.merge({"mode": "br", "team_size": 1, "bots": 39, "difficulty": 1, "speed": 1.0}, false)
	quality = clampi(int(Game.settings.get("gfx_quality", 2)), 0, 4)
	weather = [0, 0, 0, 1, 2][randi() % 5] if cfg.mode == "br" else 0
	if OS.get_environment("BT_WEATHER") != "":
		weather = int(OS.get_environment("BT_WEATHER"))
	if Game.music:
		Game.music.stop()
	hud_layer = CanvasLayer.new()
	hud_layer.layer = 5
	add_child(hud_layer)
	_loading_screen()
	await get_tree().process_frame
	await get_tree().process_frame
	_load_sounds()
	world = World.new()
	world.quality = quality
	add_child(world)
	world.build()
	_set_loading(0.55)
	await get_tree().process_frame
	sun = make_environment(self, quality, weather)
	for c in get_children():
		if c is WorldEnvironment:
			_env = c.environment
			_fog_base = _env.fog_density
	map_tex = ImageTexture.create_from_image(world.map_image(512))
	camera = Camera3D.new()
	camera.far = 2600
	camera.near = 0.03
	camera.fov = 70
	add_child(camera)
	camera.make_current()
	_weather()
	_ambient_audio()
	_spawn_vehicles()
	_spawn_loot()
	_set_loading(0.8)
	await get_tree().process_frame
	_spawn_soldiers()
	controls = TouchControls.new()
	controls.battle = self
	controls.player = player
	hud_layer.add_child(controls)
	fpp = int(Game.profile.get("persp", 0)) == 1 and cfg.mode != "training"
	match cfg.mode:
		"br":
			_start_plane()
			_zone_init()
		"tdm":
			_start_tdm()
		"training":
			_start_training()
	loading.queue_free()
	_scale_max = [0.75, 0.85, 1.0, 1.0, 1.0][quality]
	get_viewport().scaling_3d_mode = Viewport.SCALING_3D_MODE_BILINEAR
	get_viewport().scaling_3d_scale = _scale_max
	Engine.max_fps = [30, 40, 60, 90, 120][int(Game.settings.get("fps", 2))] if not Game.settings.get("battery_saver", false) else 30

func _loading_screen() -> void:
	loading = Control.new()
	loading.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud_layer.add_child(loading)
	var bg := TextureRect.new()
	bg.texture = load("res://assets/lobby2/bg.jpg")
	bg.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	bg.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bg.modulate = Color(0.45, 0.42, 0.55)
	loading.add_child(bg)
	var vs := get_viewport().get_visible_rect().size
	var t := UI.label(Game.L("جزيرة الرماد", "ASH ISLAND"), 54, 900)
	t.position = Vector2(60, vs.y - 230)
	loading.add_child(t)
	var mode_name: String = {"br": Game.L("باتل رويال", "Battle Royale"), "tdm": Game.L("مواجهة الفرق", "Team Deathmatch"), "training": Game.L("ساحة التدريب", "Training ground")}.get(cfg.mode, "")
	var s := UI.label(mode_name + "  ·  " + Game.L("جاري تجهيز ساحة المعركة…", "Preparing the battleground…"), 24, 700, Color(1.0, 0.8, 0.24))
	s.position = Vector2(62, vs.y - 160)
	loading.add_child(s)
	var bar_bg := ColorRect.new()
	bar_bg.color = Color(1, 1, 1, 0.15)
	bar_bg.position = Vector2(60, vs.y - 100)
	bar_bg.size = Vector2(vs.x - 120, 8)
	loading.add_child(bar_bg)
	var bar := ColorRect.new()
	bar.name = "Bar"
	bar.color = Color(1.0, 0.8, 0.24)
	bar.position = bar_bg.position
	bar.size = Vector2((vs.x - 120) * 0.2, 8)
	loading.add_child(bar)
	var tip := UI.label(Game.L("نصيحة: اسحب زر الإطلاق لتصوّب وأنت تطلق", "Tip: drag the fire button to aim while shooting"), 19, 600, Color(1, 1, 1, 0.7))
	tip.position = Vector2(62, vs.y - 80)
	loading.add_child(tip)

func _set_loading(f: float) -> void:
	if loading and loading.has_node("Bar"):
		var vs := get_viewport().get_visible_rect().size
		(loading.get_node("Bar") as ColorRect).size.x = (vs.x - 120) * f

# ---------------------------------------------------------------- audio
func _load_sounds() -> void:
	for n in ["shot_ar", "shot_smg", "shot_sg", "shot_dmr", "reload", "step_grass", "step_hard", "step_snow", "engine", "wind", "rain", "plane", "chute", "hit", "kill", "pickup", "explosion", "zone"]:
		var st: AudioStreamWAV = load("res://assets/sfx/%s.wav" % n)
		if n in ["engine", "wind", "rain", "plane"]:
			st = st.duplicate()
			st.loop_mode = AudioStreamWAV.LOOP_FORWARD
			st.loop_end = st.data.size() / 2
		sounds[n] = st

func sound2d(n: String, vol := 0.0, pitch := 1.0) -> void:
	if not sounds.has(n):
		return
	var p := AudioStreamPlayer.new()
	p.stream = sounds[n]
	p.volume_db = vol
	p.pitch_scale = pitch
	p.bus = "SFX"
	add_child(p)
	p.finished.connect(p.queue_free)
	p.play()

func sound3d(n: String, pos: Vector3, vol := 0.0, pitch := 1.0) -> void:
	if not sounds.has(n) or pos.distance_to(listener_pos()) > 400:
		return
	var p := AudioStreamPlayer3D.new()
	p.stream = sounds[n]
	p.volume_db = vol
	p.pitch_scale = pitch
	p.unit_size = 12
	p.max_distance = 420
	p.bus = "SFX"
	add_child(p)
	p.global_position = pos
	p.finished.connect(p.queue_free)
	p.play()

func listener_pos() -> Vector3:
	return camera.global_position if camera else Vector3.ZERO

func footstep(s: Soldier) -> void:
	var p := s.global_position
	var hard := p.y > World.height(p.x, p.z) + 0.25
	var snd := "step_hard" if hard else ("step_snow" if p.y > 95 else "step_grass")
	if s.is_player:
		sound2d(snd, -14.0 + (4.0 if s.in_sprint else 0.0), randf_range(0.9, 1.1))
	else:
		sound3d(snd, p, -2.0, randf_range(0.9, 1.1))

func _ambient_audio() -> void:
	_ambient = AudioStreamPlayer.new()
	_ambient.stream = sounds["rain" if weather == 1 else "wind"]
	_ambient.volume_db = -14.0 if weather == 1 else -20.0
	_ambient.bus = "SFX"
	add_child(_ambient)
	_ambient.play()

# ---------------------------------------------------------------- weather
func _weather() -> void:
	weather_fx = GPUParticles3D.new()
	weather_fx.amount = [300, 600, 1200, 1800, 2400][quality]
	weather_fx.lifetime = 1.2
	weather_fx.visibility_aabb = AABB(Vector3(-40, -30, -40), Vector3(80, 60, 80))
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(30, 1, 30)
	pm.direction = Vector3(0.1, -1, 0)
	pm.spread = 4
	pm.initial_velocity_min = 24
	pm.initial_velocity_max = 30
	pm.gravity = Vector3(0, -10, 0)
	weather_fx.process_material = pm
	var q := QuadMesh.new()
	q.size = Vector2(0.03, 0.6)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.albedo_color = Color(0.8, 0.82, 0.95, 0.35)
	m.billboard_mode = BaseMaterial3D.BILLBOARD_FIXED_Y
	q.material = m
	weather_fx.draw_pass_1 = q
	weather_fx.emitting = weather == 1 and Game.settings.get("fx_weather", true)
	add_child(weather_fx)

func _update_weather() -> void:
	if weather_fx == null or player == null:
		return
	var p := camera.global_position
	weather_fx.global_position = p + Vector3(0, 18, 0)
	var snow := p.z < -330 and World.height(p.x, p.z) > 55
	var pm := weather_fx.process_material as ParticleProcessMaterial
	var mat := (weather_fx.draw_pass_1 as QuadMesh).material as StandardMaterial3D
	if snow and Game.settings.get("fx_weather", true):
		weather_fx.emitting = true
		pm.initial_velocity_min = 2
		pm.initial_velocity_max = 4
		pm.gravity = Vector3(1.5, -2.5, 0)
		weather_fx.lifetime = 6.0
		(weather_fx.draw_pass_1 as QuadMesh).size = Vector2(0.12, 0.12)
		mat.albedo_color = Color(1, 1, 1, 0.85)
		mat.billboard_mode = BaseMaterial3D.BILLBOARD_ENABLED
	elif weather == 1:
		weather_fx.emitting = true
		pm.initial_velocity_min = 24
		pm.initial_velocity_max = 30
		pm.gravity = Vector3(0, -10, 0)
		weather_fx.lifetime = 1.2
		(weather_fx.draw_pass_1 as QuadMesh).size = Vector2(0.03, 0.6)
		mat.albedo_color = Color(0.8, 0.82, 0.95, 0.35)
		mat.billboard_mode = BaseMaterial3D.BILLBOARD_FIXED_Y
	else:
		weather_fx.emitting = false

# ---------------------------------------------------------------- spawning
func _new_soldier(name: String, team: int, look: Dictionary, is_player := false) -> Soldier:
	var s := Soldier.new()
	s.is_player = is_player
	s.team = team
	s.display_name = name
	s.battle = self
	add_child(s)
	s.setup(look)
	s.died.connect(_on_died)
	soldiers.append(s)
	return s

func _random_look() -> Dictionary:
	var outs := Game.OUTFITS3D
	var vis := Game.VISORS
	var g := "m" if randf() < 0.7 else "f"
	var ch: String = ["wajih", "noor"][0 if g == "m" else 1] if randf() < 0.75 else "soldier"
	return {"gender": g, "character": ch, "outfit3d": outs[randi() % outs.size()].id, "visor": vis[randi() % vis.size()].id}

func _spawn_soldiers() -> void:
	player = _new_soldier(str(Game.profile.get("name", "Player")), 0, Game.look(), true)
	player.damaged.connect(func(_a, _f): controls.flash_damage())
	var n: int = cfg.bots
	var ts: int = cfg.team_size
	var names := BOT_NAMES.duplicate()
	names.shuffle()
	for i in n:
		var team := 0
		if cfg.mode == "tdm":
			team = 0 if i < 4 else 1
		elif cfg.mode == "training":
			team = 1
		else:
			team = 0 if i < ts - 1 else 1 + (i - (ts - 1)) / ts
		var s := _new_soldier(names[i % names.size()] + ("" if i < names.size() else str(i)), team, _random_look())
		var ai := BotAI.new()
		s.add_child(ai)
		ai.init_bot(s, self, int(cfg.difficulty) if team != 0 else 2)
		if team == 0:
			ai.follow = player
		s.set_meta("ai", ai)

func _spawn_vehicles() -> void:
	# real-spec road cars (VehicleData) mixed with the original battle vehicles
	var kinds := ["muscle", "suv", "hyper", "truck", "ev", "rhino", "moto", "muscle", "sport", "ev", "hyper", "suv"]
	var i := 0
	for xf in world.vehicle_points:
		var v := Vehicle.new()
		v.battle = self
		add_child(v)
		v.setup(kinds[i % kinds.size()])
		v.global_transform = Transform3D(xf.basis, xf.origin + Vector3(0, 0.6, 0))
		vehicles.append(v)
		i += 1

func _spawn_loot() -> void:
	var pts := world.loot_points.duplicate()
	pts.shuffle()
	var count := mini(pts.size(), [160, 220, 280, 320, 360][quality])
	for k in count:
		var r := randf()
		var kind := "weapon"
		for t in [[0.34, "weapon"], [0.56, "ammo"], [0.7, "heal"], [0.78, "vest"], [0.86, "helmet"], [0.93, "bag"], [1.01, "grenade"]]:
			if r < t[0]:
				kind = t[1]
				break
		# level 1 is common, level 2 rarer, level 3 mostly in air drops
		var lv := 1 if randf() < 0.62 else (2 if randf() < 0.9 else 3)
		_make_pickup(kind, pts[k], Weapons.ORDER[randi() % Weapons.ORDER.size()], lv)

const GEAR_COL := [Color(0.5, 0.5, 0.5), Color(0.42, 0.45, 0.32), Color(0.22, 0.27, 0.32), Color(0.12, 0.12, 0.13)]

func _make_pickup(kind: String, pos: Vector3, wid := "", lv := 1) -> Node3D:
	if kind == "armor":
		kind = "vest"
	var n := Node3D.new()
	n.set_meta("kind", kind)
	n.set_meta("wid", wid)
	n.set_meta("lv", lv)
	add_child(n)
	n.global_position = pos
	var vis: Node3D
	if kind == "weapon":
		vis = Weapons.build(wid)
		vis.rotation = Vector3(0, randf() * TAU, PI / 2)
		vis.position.y = 0.12
	elif kind in ["helmet", "vest", "bag", "grenade"]:
		vis = _gear_mesh(kind, lv)
	else:
		var mi := MeshInstance3D.new()
		var bm := BoxMesh.new()
		bm.size = {"ammo": Vector3(0.4, 0.22, 0.26), "heal": Vector3(0.36, 0.2, 0.36), "armor": Vector3(0.55, 0.65, 0.2)}[kind]
		mi.mesh = bm
		var m := StandardMaterial3D.new()
		m.albedo_color = {"ammo": Color(0.35, 0.3, 0.12), "heal": Color(0.9, 0.9, 0.92), "armor": Color(0.15, 0.2, 0.3)}[kind]
		m.roughness = 0.6
		mi.material_override = m
		mi.position.y = bm.size.y / 2
		vis = mi
		if kind == "heal":
			var cross := MeshInstance3D.new()
			var cm := BoxMesh.new()
			cm.size = Vector3(0.22, 0.02, 0.07)
			cross.mesh = cm
			var cmm := StandardMaterial3D.new()
			cmm.albedo_color = Color(0.85, 0.1, 0.15)
			cross.material_override = cmm
			cross.position.y = 0.11
			mi.add_child(cross)
			var c2 := cross.duplicate()
			c2.rotation.y = PI / 2
			mi.add_child(c2)
	n.add_child(vis)
	var ring := MeshInstance3D.new()
	var tm := TorusMesh.new()
	tm.inner_radius = 0.42
	tm.outer_radius = 0.48
	ring.mesh = tm
	var gm := StandardMaterial3D.new()
	gm.albedo_color = Color(1.0, 0.8, 0.24)
	gm.emission_enabled = true
	gm.emission = Color(1.0, 0.8, 0.24)
	gm.emission_energy_multiplier = 2
	ring.material_override = gm
	ring.position.y = 0.03
	n.add_child(ring)
	pickups.append(n)
	return n

## Simple models for gear on the ground, coloured by level (1 olive, 2 grey-blue, 3 black).
func _gear_mesh(kind: String, lv: int) -> Node3D:
	var root := Node3D.new()
	var m := StandardMaterial3D.new()
	m.albedo_color = GEAR_COL[clampi(lv, 0, 3)]
	m.roughness = 0.7
	var add := func(mesh: Mesh, pos: Vector3, rot := Vector3.ZERO, mat: Material = m):
		var mi := MeshInstance3D.new()
		mi.mesh = mesh
		mi.material_override = mat
		mi.position = pos
		mi.rotation = rot
		root.add_child(mi)
	match kind:
		"helmet":
			var sp := SphereMesh.new()
			sp.radius = 0.16
			sp.height = 0.32
			sp.is_hemisphere = true
			add.call(sp, Vector3(0, 0.02, 0))
			if lv == 3:   # visor
				var vm := StandardMaterial3D.new()
				vm.albedo_color = Color(0.1, 0.12, 0.15)
				vm.metallic = 0.8
				vm.roughness = 0.15
				var bx := BoxMesh.new()
				bx.size = Vector3(0.26, 0.07, 0.03)
				add.call(bx, Vector3(0, 0.07, 0.15), Vector3(-0.3, 0, 0), vm)
		"vest":
			var bx := BoxMesh.new()
			bx.size = Vector3(0.44, 0.52, 0.12 + lv * 0.02)
			add.call(bx, Vector3(0, 0.07, 0), Vector3(-PI / 2, 0, 0))
			for i in lv + 1:
				var pm := BoxMesh.new()
				pm.size = Vector3(0.1, 0.13, 0.05)
				add.call(pm, Vector3(-0.15 + i * 0.1, 0.16, 0.12), Vector3(-PI / 2, 0, 0))
		"bag":
			var bx := BoxMesh.new()
			bx.size = Vector3(0.36, 0.3 + lv * 0.08, 0.22)
			add.call(bx, Vector3(0, bx.size.y / 2, 0))
			var tp := BoxMesh.new()
			tp.size = Vector3(0.3, 0.1, 0.2)
			add.call(tp, Vector3(0, bx.size.y + 0.04, 0.0))
		"grenade":
			var gm := StandardMaterial3D.new()
			gm.albedo_color = Color(0.25, 0.3, 0.2)
			var sp := SphereMesh.new()
			sp.radius = 0.07
			sp.height = 0.16
			add.call(sp, Vector3(0, 0.08, 0), Vector3.ZERO, gm)
			var cap := CylinderMesh.new()
			cap.top_radius = 0.025
			cap.bottom_radius = 0.025
			cap.height = 0.05
			add.call(cap, Vector3(0, 0.17, 0), Vector3.ZERO, gm)
	return root

func _pickup_label(p: Node3D) -> String:
	var k: String = p.get_meta("kind")
	var lv := int(p.get_meta("lv", 1))
	match k:
		"helmet":
			return Game.L("خوذة مستوى %d", "Helmet Lv.%d") % lv
		"vest":
			return Game.L("درع مستوى %d", "Vest Lv.%d") % lv
		"bag":
			return Game.L("حقيبة ظهر مستوى %d", "Backpack Lv.%d") % lv
		"grenade":
			return Game.L("قنبلة يدوية", "Frag grenade")
		"crate":
			return Game.L("صندوق الإسقاط الجوي", "Air drop")
		"coffin":
			return Game.L("تابوت غنائم", "Loot coffin")
		"weapon":
			return Weapons.name_of(p.get_meta("wid"))
		"ammo":
			return Game.L("ذخيرة", "Ammo")
		"heal":
			return Game.L("حقيبة علاج", "Med kit")
		_:
			return Game.L("درع واقٍ", "Armour vest")

## Everything the victim was carrying, as loot entries (see death_crate.gd).
func _coffin_items(v: Soldier) -> Array:
	var items: Array = []
	for i in 2:
		if v.slots[i] != "":
			items.append({"t": "weapon", "wid": v.slots[i]})
	for kk in v.reserve:
		if v.reserve[kk] > 0:
			items.append({"t": "ammo", "kind": kk, "n": v.reserve[kk]})
	if v.heals > 0:
		items.append({"t": "heal", "n": v.heals})
	if v.grenades > 0:
		items.append({"t": "nade", "n": v.grenades})
	if v.helmet_lv > 0:
		items.append({"t": "gear", "kind": "helmet", "lv": v.helmet_lv})
	if v.vest_lv > 0:
		items.append({"t": "gear", "kind": "vest", "lv": v.vest_lv})
	if v.bag_lv > 0:
		items.append({"t": "gear", "kind": "bag", "lv": v.bag_lv})
	return items

## Death crate on the ground where the soldier fell. Bots' corpses disappear
## shortly after so the map stays clean; the player's body stays for the death camera.
func _spawn_coffin(v: Soldier) -> void:
	if cfg.mode == "training":
		return
	var items := _coffin_items(v)
	if items.is_empty():
		return
	var c := DeathCrate.build(items)
	add_child(c)
	c.global_position = World.ground_point(v.global_position.x, v.global_position.z)
	c.rotation.y = randf() * TAU
	pickups.append(c)
	if not v.is_player:
		get_tree().create_timer(1.4).timeout.connect(func():
			if is_instance_valid(v) and v.visual:
				v.visual.visible = false)

func _open_coffin(s: Soldier, crate: Node3D) -> void:
	if not s.is_player:
		return
	controls.open_loot(crate.get_meta("items"), func(idx: int): loot_take(s, crate, idx), crate.global_position)

## Takes one loot entry (idx) or everything (idx < 0) from a crate into the soldier.
func loot_take(s: Soldier, crate: Node3D, idx: int) -> void:
	if not is_instance_valid(crate):
		controls.close_loot()
		return
	var items: Array = crate.get_meta("items")
	if idx < 0:
		for i in range(items.size() - 1, -1, -1):
			_loot_one(s, items, i)
	else:
		_loot_one(s, items, idx)
	if items.is_empty():
		pickups.erase(crate)
		crate.queue_free()
		controls.close_loot()
		if s.is_player:
			sound2d("pickup", -6.0)
	else:
		controls.refresh_loot()

## Applies one entry to the soldier. Entries that fit are removed from the crate;
## partial fits (meds, grenades) leave the remainder behind.
func _loot_one(s: Soldier, items: Array, i: int) -> void:
	if i < 0 or i >= items.size():
		return
	var e: Dictionary = items[i]
	match e.t:
		"weapon":
			if s.slots[0] != "" and s.slots[1] != "":
				# both hands full: the weapon in hand goes on the ground
				_make_pickup("weapon", s.global_position + Vector3(0.6, 0.05, 0), s.slots[s.cur])
				s.slots[s.cur] = ""
			s.give_weapon(e.wid)
			items.remove_at(i)
		"ammo":
			s.reserve[e.kind] += int(e.n)
			items.remove_at(i)
		"heal", "nade":
			var have: int = s.heals if e.t == "heal" else s.grenades
			var cap: int = s.max_heals() if e.t == "heal" else s.max_nades()
			var take := mini(int(e.n), cap - have)
			if take <= 0:
				if s.is_player:
					controls.message(Game.L("الحقيبة مليانة — تحتاج حقيبة أكبر", "Backpack full — find a bigger one"), Color(1, 0.7, 0.6), 1.4)
				return
			if e.t == "heal":
				s.heals += take
			else:
				s.grenades += take
			e.n = int(e.n) - take
			if int(e.n) <= 0:
				items.remove_at(i)
		"gear":
			if s.equip_gear(e.kind, int(e.lv)):
				items.remove_at(i)
			elif s.is_player:
				controls.message(Game.L("عندك أفضل منه", "You already have better"), Color(1, 0.85, 0.6), 1.2)

func take_pickup(s: Soldier, p: Node3D) -> void:
	var k: String = p.get_meta("kind")
	match k:
		"coffin":
			_open_coffin(s, p)
			return
		"weapon":
			var wid: String = p.get_meta("wid")
			if s.slots[0] != "" and s.slots[1] != "":
				# swap with the current weapon: drop it here
				_make_pickup("weapon", p.global_position, s.slots[s.cur])
				s.slots[s.cur] = ""
			s.give_weapon(wid)
		"ammo":
			for kk in s.reserve:
				s.reserve[kk] += {"ar": 60, "smg": 70, "sg": 12, "dmr": 20}[kk]
		"heal":
			if s.heals >= s.max_heals():
				if s.is_player:
					controls.message(Game.L("الحقيبة مليانة — تحتاج حقيبة أكبر", "Backpack full — find a bigger one"), Color(1, 0.7, 0.6), 1.4)
				return
			s.heals += 1
		"grenade":
			if s.grenades >= s.max_nades():
				if s.is_player:
					controls.message(Game.L("الحقيبة مليانة — تحتاج حقيبة أكبر", "Backpack full — find a bigger one"), Color(1, 0.7, 0.6), 1.4)
				return
			s.grenades += 1
		"helmet", "vest", "bag":
			if not s.equip_gear(k, int(p.get_meta("lv", 1))):
				if s.is_player:
					controls.message(Game.L("عندك أفضل منه", "You already have better"), Color(1, 0.85, 0.6), 1.2)
				return
		"crate":
			_open_crate(s, p)
			return
	pickups.erase(p)
	p.queue_free()
	if s.is_player:
		sound2d("pickup", -6.0)

# ---------------------------------------------------------------- plane & drop
func _start_plane() -> void:
	var a := randf() * TAU
	var off := randf_range(-250, 250)
	var dir := Vector2(cos(a), sin(a))
	var side := Vector2(-dir.y, dir.x) * off
	plane_path = [side - dir * 1350, side + dir * 1350]
	plane_len = 2700.0
	plane = Node3D.new()
	add_child(plane)
	var b := MeshBuilder.new()
	World.build_plane_mesh(b, world.mats)
	b.commit(plane, "DropPlane", 0.0)
	plane.scale = Vector3.ONE * 1.4
	for s in soldiers:
		s.state = Soldier.S.PLANE
		s.visual.visible = false
		s.col.disabled = true
		var ai: BotAI = s.get_meta("ai") if s.has_meta("ai") else null
		if ai:
			ai.jump_at = randf_range(0.18, 0.82)
			var poi: Array = World.POIS[randi() % World.POIS.size()]
			ai.drop_goal = poi[2] + Vector2(randf_range(-120, 120), randf_range(-120, 120))
			if ai.follow:
				ai.jump_at = 2.0  # teammates jump with the player
	_plane_snd = AudioStreamPlayer.new()
	_plane_snd.stream = sounds.plane
	_plane_snd.volume_db = -8
	_plane_snd.bus = "SFX"
	add_child(_plane_snd)
	_plane_snd.play()
	cam_yaw = atan2(-dir.x, -dir.y) + PI
	controls.message(Game.L("اختر مكان هبوطك واضغط قفز", "Pick your landing spot and press JUMP"), Color(1.0, 0.8, 0.24), 4.0)

func can_jump() -> bool:
	if plane == null:
		return false
	var p := Vector2(plane.global_position.x, plane.global_position.z)
	return absf(p.x) < 900 and absf(p.y) < 900

func _update_plane(delta: float) -> void:
	if plane == null:
		return
	plane_t += delta * PLANE_SPEED / plane_len
	var a: Vector2 = plane_path[0]
	var e: Vector2 = plane_path[1]
	var p := a.lerp(e, plane_t)
	var dir := (e - a).normalized()
	plane.global_position = Vector3(p.x, PLANE_ALT, p.y)
	plane.rotation.y = atan2(-dir.x, -dir.y)
	for s in soldiers:
		if s.state != Soldier.S.PLANE:
			continue
		s.global_position = plane.global_position + Vector3(0, 2, 0)
		var ai: BotAI = s.get_meta("ai") if s.has_meta("ai") else null
		if ai and plane_t >= ai.jump_at and can_jump():
			_jump(s)
	if plane_t > 0.96:
		for s in soldiers:
			if s.state == Soldier.S.PLANE:
				_jump(s)
	if plane_t > 1.05:
		plane.queue_free()
		plane = null
		_plane_snd.stop()

func _jump(s: Soldier) -> void:
	s.state = Soldier.S.FALL
	s.visual.visible = true
	s.col.disabled = false
	var dir := (plane_path[1] - plane_path[0]).normalized() as Vector2
	s.global_position = plane.global_position + Vector3(randf_range(-3, 3), -6, randf_range(-3, 3)) + Vector3(-dir.x, 0, -dir.y) * 18
	s.velocity = Vector3(dir.x, 0, dir.y) * 30
	s.yaw = atan2(-dir.x, -dir.y)
	if s.is_player:
		sound2d("chute", -6, 0.7)
		_plane_snd.volume_db = -20
		cam_pitch = -0.6
		# teammates follow the leader out
		for m in teammates():
			if m != s and m.state == Soldier.S.PLANE:
				var ai: BotAI = m.get_meta("ai")
				ai.drop_goal = Vector2(s.global_position.x, s.global_position.z) + (dir * 300.0)
				ai.jump_at = 0.0

func on_landed(s: Soldier) -> void:
	if s.is_player:
		controls.message(Game.L("ابحث عن سلاح!", "Find a weapon!"), Color(1, 0.85, 0.4))
	var ai: BotAI = s.get_meta("ai") if s.has_meta("ai") else null
	if ai and ai.follow:
		ai._loot_t = randf_range(4, 8)

# ---------------------------------------------------------------- modes
func _start_tdm() -> void:
	tdm_score = [0, 0]
	for s in soldiers:
		_respawn_at_base(s)
		s.give_weapon("volt")
		s.give_weapon("wasp")
		s.equip(0)
		s.equip_gear("vest", 1)
		s.equip_gear("helmet", 1)
	controls.message(Game.L("مواجهة الفرق — أول فريق يوصل 30 قتلة يفوز", "Team Deathmatch — first team to 30 kills wins"), Color(1.0, 0.8, 0.24), 4.0)

func _respawn_at_base(s: Soldier) -> void:
	var base := Vector2(220, -40) if s.team == 0 else Vector2(540, -40)
	var p := base + Vector2(randf_range(-25, 25), randf_range(-60, 60))
	s.global_position = World.ground_point(p.x, p.y) + Vector3(0, 1.0, 0)
	s.yaw = -PI / 2 if s.team == 0 else PI / 2
	s.state = Soldier.S.GROUND

func _start_training() -> void:
	var c := Vector3(-480, 6.4, 330)
	player.global_position = c
	player.state = Soldier.S.GROUND
	player.yaw = 0
	for i in Weapons.ORDER.size():
		_make_pickup("weapon", c + Vector3(-6 + i * 4, 0.1, -6), Weapons.ORDER[i])
		_make_pickup("ammo", c + Vector3(-6 + i * 4, 0.1, -9), "")
	_make_pickup("vest", c + Vector3(12, 0.1, -6), "", 3)
	_make_pickup("helmet", c + Vector3(15, 0.1, -6), "", 3)
	_make_pickup("bag", c + Vector3(18, 0.1, -6), "", 3)
	_make_pickup("grenade", c + Vector3(18, 0.1, -9))
	_make_pickup("heal", c + Vector3(12, 0.1, -9))
	var k := 0
	for s in soldiers:
		if s == player:
			continue
		var ai: BotAI = s.get_meta("ai")
		ai.set_physics_process(false)  # standing targets
		s.global_position = c + Vector3(-40 + (k % 9) * 10, 0.3, -40 - (k / 9) * 25)
		s.yaw = PI
		s.state = Soldier.S.GROUND
		k += 1
	controls.message(Game.L("ساحة التدريب — التقط سلاحاً وجرّب على الأهداف", "Training — grab a weapon and shoot the targets"), Color(1.0, 0.8, 0.24), 4.0)

# ---------------------------------------------------------------- zone
func _zone_init() -> void:
	zone_phase = 0
	zone_c = Vector2.ZERO
	zone_r = ZONES[0][0]
	zone_next_c = zone_c
	zone_next_r = zone_r
	zone_timer = 60.0 / cfg.speed
	zone_wall = MeshInstance3D.new()
	var cm := CylinderMesh.new()
	cm.top_radius = 1
	cm.bottom_radius = 1
	cm.height = 1
	cm.radial_segments = 96
	cm.cap_top = false
	cm.cap_bottom = false
	zone_wall.mesh = cm
	var sm := ShaderMaterial.new()
	sm.shader = Shader.new()
	sm.shader.code = """
shader_type spatial;
render_mode unshaded, cull_disabled, blend_add, depth_draw_never, shadows_disabled, fog_disabled;
varying vec3 wp;
void vertex() { wp = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; }
void fragment() {
	float stripes = 0.5 + 0.5 * sin(wp.y * 0.6 - TIME * 2.0 + (wp.x + wp.z) * 0.02);
	float d = length(wp - CAMERA_POSITION_WORLD);
	float fade = 1.0 - smoothstep(60.0, 520.0, d);
	ALBEDO = vec3(0.12, 0.35, 0.95) * (0.25 + stripes * 0.35) * fade;
}
"""
	zone_wall.material_override = sm
	zone_wall.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(zone_wall)
	_zone_next()

func _zone_next() -> void:
	var nxt := zone_phase + 1
	if nxt >= ZONES.size():
		return
	var nr: float = ZONES[nxt][0]
	var max_off := maxf(0.0, zone_r - nr)
	var a := randf() * TAU
	var c := zone_c + Vector2(cos(a), sin(a)) * randf() * max_off * 0.8
	# keep the circle on land
	c = c.clamp(Vector2(-700, -700), Vector2(700, 700))
	zone_next_c = c
	zone_next_r = nr

func _update_zone(delta: float) -> void:
	if zone_phase < 0:
		return
	zone_timer -= delta
	if zone_timer <= 0:
		var nxt := zone_phase + 1
		if nxt < ZONES.size():
			if not zone_shrinking:
				zone_shrinking = true
				zone_from_c = zone_c
				zone_from_r = zone_r
				zone_timer = ZONES[nxt][2] / cfg.speed
				controls.message(Game.L("المنطقة الآمنة تتقلص!", "The safe zone is shrinking!"), Color(1.0, 0.8, 0.24))
				sound2d("zone", -8)
			else:
				zone_shrinking = false
				zone_phase = nxt
				zone_c = zone_next_c
				zone_r = zone_next_r
				_zone_next()
				zone_timer = (ZONES[zone_phase + 1][1] if zone_phase + 1 < ZONES.size() else 9999.0) / cfg.speed
	if zone_shrinking:
		var nxt := zone_phase + 1
		var total: float = ZONES[nxt][2] / cfg.speed
		var f := 1.0 - zone_timer / total
		zone_c = zone_from_c.lerp(zone_next_c, f)
		zone_r = lerpf(zone_from_r, zone_next_r, f)
	zone_wall.visible = zone_phase > 0 or zone_shrinking
	zone_wall.position = Vector3(zone_c.x, 150, zone_c.y)
	zone_wall.scale = Vector3(maxf(zone_r, 0.5), 700, maxf(zone_r, 0.5))
	_zone_tick -= delta
	if _zone_tick <= 0:
		_zone_tick = 1.0
		var dmg: float = ZONES[maxi(zone_phase, 1)][3] * (1.0 if zone_phase > 0 else 0.0)
		if zone_phase == 0 and zone_shrinking:
			dmg = 1.0
		for s in soldiers:
			if s.state == Soldier.S.GROUND or s.state == Soldier.S.VEHICLE:
				if not in_zone(s.global_position):
					s.take_damage(maxf(dmg, 1.0), null, "zone")

func in_zone(p: Vector3, margin := 1.0) -> bool:
	if zone_phase < 0:
		return true
	return Vector2(p.x, p.z).distance_to(zone_c) <= zone_r * margin

func random_point_in_zone(f := 0.8) -> Vector3:
	var c := zone_next_c if zone_phase >= 0 else Vector2(380, -40)
	var r := (zone_next_r if zone_phase >= 0 else 250.0) * f
	for i in 12:
		var a := randf() * TAU
		var p := c + Vector2(cos(a), sin(a)) * sqrt(randf()) * r
		if World.height(p.x, p.y) > 1.0:
			return World.ground_point(p.x, p.y)
	return World.ground_point(c.x, c.y)

func zone_text() -> String:
	if cfg.mode == "tdm":
		return Game.L("الفريق %d  —  %d العدو", "Team %d  —  %d Enemy") % [tdm_score[0], tdm_score[1]]
	if cfg.mode == "training":
		return Game.L("ساحة التدريب", "Training")
	if zone_phase < 0:
		return ""
	var secs := maxi(0, int(zone_timer))
	var t := "%d:%02d" % [secs / 60, secs % 60]
	if zone_shrinking:
		return Game.L("تقلص المنطقة  ", "Shrinking  ") + t
	if zone_phase + 1 >= ZONES.size():
		return Game.L("المنطقة النهائية", "Final zone")
	return Game.L("التقلص القادم  ", "Next shrink  ") + t

# ---------------------------------------------------------------- combat
func hitscan(shooter: Soldier, origin: Vector3, dir: Vector3, d: Dictionary) -> void:
	var space := get_world_3d().direct_space_state
	var to := origin + dir * float(d.range)
	var ex: Array[RID] = [shooter.get_rid()]
	if shooter.vehicle is CollisionObject3D:
		ex.append((shooter.vehicle as CollisionObject3D).get_rid())   # passengers don't hit their own car
	var q := PhysicsRayQueryParameters3D.create(origin, to, 1 | 2 | 4, ex)
	var hit := space.intersect_ray(q)
	var end := to
	if hit:
		end = hit.position
		var c: Object = hit.collider
		if c is Soldier:
			var s: Soldier = c
			if s.team != shooter.team or cfg.mode == "training":
				var dist := origin.distance_to(end)
				var fall := clampf(1.0 - (dist - d.range * 0.4) / (d.range * 0.8), 0.45, 1.0)
				var head: bool = end.y > s.global_position.y + 1.5 - [0.0, 0.45, 1.05][s.in_stance]
				var dmg: float = d.dmg * fall * (1.9 if head else 1.0)
				var was_alive := s.state != Soldier.S.DEAD
				s.take_damage(dmg, shooter, shooter.weapon_id(), head)
				if shooter.is_player and was_alive:
					controls.flash_hit(s.state == Soldier.S.DEAD, head)
					sound2d("kill" if s.state == Soldier.S.DEAD else "hit", -6 if s.state == Soldier.S.DEAD else -12)
				_blood(end, dir)
		elif c is Vehicle:
			(c as Vehicle).take_damage(d.dmg, shooter)
			_spark(end, hit.normal)
		else:
			_spark(end, hit.normal)
	if Game.settings.get("fx_bullets", true):
		_tracer(shooter.muzzle_pos(), end, Color(1.0, 0.82, 0.45))
	if shooter.is_player:
		sound2d(d.sound, -4.0, randf_range(0.96, 1.04))
		_shake = 0.08 * d.recoil
	else:
		sound3d(d.sound, shooter.global_position, 4.0, randf_range(0.95, 1.05))

var _tracer_mat: Dictionary = {}
func _tracer(a: Vector3, b: Vector3, col: Color) -> void:
	if a.distance_to(listener_pos()) > 260 and b.distance_to(listener_pos()) > 260:
		return
	var mi := MeshInstance3D.new()
	var bm := BoxMesh.new()
	var len := a.distance_to(b)
	bm.size = Vector3(0.025, 0.025, minf(len, 14.0))
	mi.mesh = bm
	var key := col.to_html()
	if not _tracer_mat.has(key):
		var m := StandardMaterial3D.new()
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.albedo_color = col.lightened(0.4)
		m.emission_enabled = true
		m.emission = col
		_tracer_mat[key] = m
	mi.material_override = _tracer_mat[key]
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mi)
	var dir := (b - a).normalized()
	mi.global_position = a + dir * minf(len, 14.0) / 2
	if absf(dir.y) < 0.999:
		mi.look_at(mi.global_position + dir, Vector3.UP)
	var tw := mi.create_tween()
	tw.tween_property(mi, "global_position", b - dir * minf(len, 14.0) / 2, clampf(len / 900.0, 0.02, 0.25))
	tw.tween_callback(mi.queue_free)

func _spark(p: Vector3, n: Vector3) -> void:
	if p.distance_to(listener_pos()) > 120:
		return
	var parts := CPUParticles3D.new()
	parts.one_shot = true
	parts.amount = 10
	parts.lifetime = 0.35
	parts.explosiveness = 1.0
	parts.direction = n
	parts.spread = 40
	parts.initial_velocity_min = 3
	parts.initial_velocity_max = 7
	parts.gravity = Vector3(0, -12, 0)
	var q := QuadMesh.new()
	q.size = Vector2(0.05, 0.05)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.billboard_mode = BaseMaterial3D.BILLBOARD_ENABLED
	m.albedo_color = Color(1, 0.8, 0.5)
	q.material = m
	parts.mesh = q
	add_child(parts)
	parts.global_position = p
	parts.emitting = true
	get_tree().create_timer(0.6).timeout.connect(parts.queue_free)
	if Game.settings.get("fx_dust", true):
		var dust := parts.duplicate() as CPUParticles3D
		dust.amount = 6
		dust.lifetime = 0.8
		dust.initial_velocity_max = 2
		dust.gravity = Vector3(0, 0.5, 0)
		var dq := QuadMesh.new()
		dq.size = Vector2(0.4, 0.4)
		var dm := m.duplicate() as StandardMaterial3D
		dm.albedo_color = Color(0.55, 0.5, 0.45, 0.45)
		dm.albedo_texture = UI.soft_dot()
		dm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		dq.material = dm
		dust.mesh = dq
		add_child(dust)
		dust.global_position = p
		dust.emitting = true
		get_tree().create_timer(1.0).timeout.connect(dust.queue_free)

func _blood(p: Vector3, dir: Vector3) -> void:
	var c := Color(0.55, 0.05, 0.08) if not Game.settings.get("hit_fx", 0) else (Color(0.2, 0.9, 0.3) if int(Game.settings.hit_fx) == 1 else Color(1, 1, 1, 0))
	if c.a == 0:
		return
	_spark(p, -dir)

func explosion(p: Vector3, radius: float, dmg: float, from: Soldier) -> void:
	sound3d("explosion", p, 8.0)
	if Game.settings.get("fx_explosion", true):
		var parts := CPUParticles3D.new()
		parts.one_shot = true
		parts.amount = 40
		parts.lifetime = 1.4
		parts.explosiveness = 0.9
		parts.spread = 180
		parts.initial_velocity_min = 4
		parts.initial_velocity_max = 12
		parts.gravity = Vector3(0, 2, 0)
		var q := QuadMesh.new()
		q.size = Vector2(1.4, 1.4)
		var m := StandardMaterial3D.new()
		m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		m.billboard_mode = BaseMaterial3D.BILLBOARD_ENABLED
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.vertex_color_use_as_albedo = true
		q.material = m
		parts.mesh = q
		var g := Gradient.new()
		g.set_color(0, Color(1, 0.85, 0.4, 1))
		g.set_color(1, Color(0.15, 0.12, 0.12, 0))
		parts.color_ramp = g
		add_child(parts)
		parts.global_position = p
		parts.emitting = true
		var l := OmniLight3D.new()
		l.light_color = Color(1, 0.6, 0.3)
		l.light_energy = 8
		l.omni_range = 18
		add_child(l)
		l.global_position = p
		l.create_tween().tween_property(l, "light_energy", 0.0, 0.6)
		get_tree().create_timer(2.0).timeout.connect(func():
			parts.queue_free()
			l.queue_free())
	for s in soldiers:
		var d := (s as Soldier).global_position.distance_to(p)
		if d < radius:
			s.take_damage(dmg * (1.0 - d / radius), from, "explosion")
	if p.distance_to(listener_pos()) < 60:
		_shake = 0.6

func can_see(a: Soldier, b: Soldier) -> bool:
	var space := get_world_3d().direct_space_state
	var q := PhysicsRayQueryParameters3D.create(a.global_position + Vector3(0, 1.55, 0), b.global_position + Vector3(0, 1.2 - 0.4 * b.in_stance, 0), 1 | 4)
	return space.intersect_ray(q).is_empty()

func teammates() -> Array:
	return soldiers.filter(func(s): return s.team == 0)

func alive_count() -> int:
	var n := 0
	for s in soldiers:
		if s.state != Soldier.S.DEAD:
			n += 1
	return n

func _alive_teams() -> Dictionary:
	var t := {}
	for s in soldiers:
		if s.state != Soldier.S.DEAD:
			t[s.team] = true
	return t

func _on_died(v: Soldier, k: Soldier, weapon: String, headshot: bool) -> void:
	var kname := k.display_name if k and k != v else Game.L("المنطقة", "Zone") if weapon == "zone" else "—"
	var wname := Weapons.name_of(weapon) if Weapons.DEFS.has(weapon) else (Game.L("انفجار", "Explosion") if weapon == "explosion" else "☠")
	controls.add_feed(kname + (" ✦" if headshot else ""), v.display_name, wname, (k == player) or v == player)
	if k == player and v != player:
		controls.message(Game.L("قضيت على %s", "You eliminated %s") % v.display_name, Color(1, 0.8, 0.4), 1.6)
	_spawn_coffin(v)
	if cfg.mode == "tdm":
		if k and k != v:
			tdm_score[k.team] += 1
		_respawn[v] = 4.0
		if tdm_score[0] >= 30 or tdm_score[1] >= 30:
			_finish(tdm_score[0] >= 30)
		return
	if cfg.mode == "training":
		_respawn[v] = 3.0
		return
	if v == player:
		placement = alive_count() + 1
		get_tree().create_timer(2.2).timeout.connect(func(): _finish(false))
		return
	var teams := _alive_teams()
	if teams.size() == 1 and teams.has(0) and player.state != Soldier.S.DEAD:
		placement = 1
		_finish(true)

func _respawn_tick(delta: float) -> void:
	for s in _respawn.keys():
		_respawn[s] -= delta
		if _respawn[s] <= 0:
			_respawn.erase(s)
			var so: Soldier = s
			so.hp = 100
			so.col.disabled = false
			so.visual.rotation = Vector3.ZERO
			so.visual.position = Vector3.ZERO
			so.anim.play()
			if cfg.mode == "tdm":
				_respawn_at_base(so)
				if so.slots[0] == "":
					so.give_weapon("volt")
			else:
				so.state = Soldier.S.GROUND

# ---------------------------------------------------------------- player input
func on_button(id: String, down: bool) -> void:
	if finished or player == null:
		return
	var st := player.state
	match id:
		"fire", "fire_l":
			player.in_fire = down
		"aim":
			if int(Game.settings.get("scope_mode", 0)) == 1:
				aiming = down
			elif down:
				aiming = not aiming
		"jump":
			if down and st != Soldier.S.VEHICLE:
				player.in_jump = true
		"d_gas", "d_brake", "d_left", "d_right", "d_hand", "d_boost":
			drive_keys[id] = down
		"d_horn":
			if st == Soldier.S.VEHICLE:
				player.vehicle.set_horn(down)
		"d_seat":
			if down and st == Soldier.S.VEHICLE:
				var v: Vehicle = player.vehicle
				if v.switch_seat(player) >= 0:
					v.set_player_driven(player.seat == 0)
					aiming = false
					controls.message(Game.L("السائق", "Driver") if player.seat == 0 else Game.L("راكب — تقدر ترمي من الشباك", "Passenger — you can shoot from the window"), Color(1.0, 0.8, 0.24), 1.4)
				else:
					controls.message(Game.L("ماكو مقعد فارغ", "No free seat"), Color(1, 0.7, 0.6), 1.2)
		"d_exit":
			if down and st == Soldier.S.VEHICLE:
				_interact()
		"crouch":
			if down:
				player.in_stance = 0 if player.in_stance == 1 else 1
		"prone":
			if down:
				player.in_stance = 0 if player.in_stance == 2 else 2
		"reload":
			if down:
				player.reload()
		"heal":
			if down and player.heal():
				controls.message(Game.L("تم العلاج", "Healed"), Color(0.5, 1, 0.6), 1.0)
		"slot0", "slot1":
			if down:
				player.equip(int(id.right(1)))
		"interact":
			if down:
				_interact()
		"plane":
			if down and st == Soldier.S.PLANE and can_jump():
				_jump(player)
		"chute":
			if down:
				player.open_chute()
		"map":
			if down:
				_toggle_big_map()
		"pause":
			if down:
				_pause_menu()
		"peek_l", "peek_r":
			# PUBG-style peek: tap to lean out of cover, tap again to stand straight
			if down and st == Soldier.S.GROUND:
				var side := -1 if id == "peek_l" else 1
				player.lean = 0 if player.lean == side else side
		"grenade":
			if down and st == Soldier.S.GROUND:
				_throw_grenade(player)
		"bag":
			if down:
				controls.toggle_bag()
		"view":
			# in a vehicle: chase / far chase / bonnet camera
			if down and st == Soldier.S.VEHICLE:
				veh_cam = (veh_cam + 1) % 3
				controls.message([Game.L("كاميرا خلفية", "Chase camera"), Game.L("كاميرا بعيدة", "Far camera"), Game.L("كاميرا السائق", "Driver camera")][veh_cam], Color(1.0, 0.8, 0.24), 1.0)
				return
			# third-person <-> first-person, remembered for the next match
			if down:
				fpp = not fpp
				Game.profile["persp"] = 1 if fpp else 0
				controls.message(Game.L("منظور الشخص الأول", "First-person view") if fpp else Game.L("منظور الشخص الثالث", "Third-person view"), Color(1.0, 0.8, 0.24), 1.0)

func _interact() -> void:
	if player.state == Soldier.S.VEHICLE:
		var ov: Vehicle = player.vehicle
		ov.set_player_driven(false)
		ov.set_horn(false)
		ov.eject(player)
		drive_keys.clear()
		return
	if _interact_target is Vehicle:
		var nv: Vehicle = _interact_target
		if nv.enter(player):
			nv.set_player_driven(player.seat == 0)
			drive_keys.clear()
			aiming = false
	elif _interact_target is InteractableDoor:
		(_interact_target as InteractableDoor).toggle(player.global_position)
		_pickup_scan = 0.0
	elif _interact_target is Node3D and is_instance_valid(_interact_target):
		take_pickup(player, _interact_target)

func _scan_interact(delta: float) -> void:
	_pickup_scan -= delta
	if _pickup_scan > 0:
		return
	_pickup_scan = 0.15
	_interact_target = null
	# the loot window closes by itself when you walk away from the coffin
	if controls.is_loot_open() and (player.state != Soldier.S.GROUND or not controls.loot_source_near(player.global_position, 3.4)):
		controls.close_loot()
	if player.state == Soldier.S.VEHICLE:
		controls.set_interact("")      # the vehicle HUD has its own exit button
		return
	if player.state != Soldier.S.GROUND:
		controls.set_interact("")
		return
	var pp := player.global_position
	var best: Node3D = null
	var bd := 2.4
	for p in pickups:
		var d := (p as Node3D).global_position.distance_to(pp)
		if d < bd:
			bd = d
			best = p
	if best:
		var k: String = best.get_meta("kind")
		var auto: bool = Game.settings.get("auto_pickup", true)
		# coffins are never taken automatically: the player opens them on purpose
		if auto and k != "coffin" and (k != "weapon" or player.slots[0] == "" or player.slots[1] == ""):
			take_pickup(player, best)
			controls.message(Game.L("التقطت: ", "Picked up: ") + _pickup_label(best), Color.WHITE, 1.2)
			return
		_interact_target = best
		var verb := Game.L("فتح ", "Open ") if k == "coffin" else Game.L("التقاط ", "Pick up ")
		controls.set_interact(verb + _pickup_label(best))
		return
	for v in vehicles:
		if not is_instance_valid(v):
			continue
		var vv: Vehicle = v
		if not vv.dead and vv.free_seat() >= 0 and vv.global_position.distance_to(pp) < 2.5 + vv.spec.f("length") * 0.45:
			_interact_target = vv
			controls.set_interact((Game.L("سوق ", "Drive ") if vv.driver == null else Game.L("اركب ", "Ride ")) + vv.display_name())
			return
	var door := nearest_door(pp, 1.8)
	if door:
		_interact_target = door
		controls.set_interact(Game.L("سدّ الباب", "Close door") if door.is_open() else Game.L("افتح الباب", "Open door"))
		return
	controls.set_interact("")

## Closest door whose opening is within `max_d` metres of `p` (same storey).
func nearest_door(p: Vector3, max_d: float) -> InteractableDoor:
	var best: InteractableDoor = null
	var bd := max_d
	for dn in world.doors:
		var c: Vector3 = (dn as InteractableDoor).center()
		if absf(c.y - 1.1 - p.y) > 1.2:
			continue
		var d := Vector2(c.x - p.x, c.z - p.z).length()
		if d < bd:
			bd = d
			best = dn
	return best

func _sens(base_key: String, idx: int) -> float:
	var arr: Array = Game.settings.get(base_key, [100, 100, 100, 100, 100, 100])
	return float(arr[clampi(idx, 0, arr.size() - 1)]) / 100.0

func _player_input(delta: float) -> void:
	var mv := controls.move_vector()
	var look := controls.take_look()
	var kb_fire := Input.is_physical_key_pressed(KEY_SPACE) and false
	var st := player.state
	var k := 0.0042
	if st == Soldier.S.GROUND and aiming:
		var d := player.wdef()
		k *= (_sens("scope6", 3) * 0.32) if d.get("zoom", 1.0) > 3 else (_sens("ads5", 0) * 0.62)
	elif st == Soldier.S.VEHICLE:
		k *= _sens("veh3", 0)
	elif st == Soldier.S.FALL or st == Soldier.S.CHUTE:
		k *= float(Game.settings.get("para_sens", 100)) / 100.0
	else:
		k *= _sens("cam5", 0) * (_sens("cam5", 1) if fpp else _sens("cam5", 2))
	# gyroscope (landscape: phone x-axis ≈ world vertical)
	var gm := int(Game.settings.get("gyro_mode", 0))
	if gm == 2 or (gm == 1 and aiming):
		var g := Input.get_gyroscope()
		var gk := _sens("gyro5", 0) * delta * 0.9
		var gx := -g.x if not Game.settings.get("gyro_inv_x", false) else g.x
		var gy := -g.y if not Game.settings.get("gyro_inv_y", false) else g.y
		cam_yaw += gx * gk
		cam_pitch += gy * gk
	cam_yaw -= look.x * k
	cam_pitch = clampf(cam_pitch - look.y * k * (1.0 if not Game.settings.get("invert_y", false) else -1.0), -1.35, 1.1)
	if Input.is_joy_button_pressed(0, JOY_BUTTON_A):
		player.in_jump = true
	var pad_fire := Input.get_joy_axis(0, JOY_AXIS_TRIGGER_RIGHT) > 0.5
	if st == Soldier.S.VEHICLE:
		var v: Vehicle = player.vehicle
		if player.seat == 0:
			# PUBG-style buttons (gas / brake / arrows) + joystick / WASD / pad
			var steer_btn := (1.0 if drive_keys.get("d_right", false) else 0.0) - (1.0 if drive_keys.get("d_left", false) else 0.0)
			v.in_throttle = maxf(1.0 if drive_keys.get("d_gas", false) else 0.0, maxf(mv.y, Input.get_joy_axis(0, JOY_AXIS_TRIGGER_RIGHT)))
			v.in_brake_amt = maxf(1.0 if drive_keys.get("d_brake", false) else 0.0, maxf(-mv.y, Input.get_joy_axis(0, JOY_AXIS_TRIGGER_LEFT)))
			v.in_steer = clampf(steer_btn + mv.x, -1.0, 1.0)
			v.in_brake = drive_keys.get("d_hand", false) or Input.is_physical_key_pressed(KEY_SPACE)
			v.in_boost = drive_keys.get("d_boost", false) or Input.is_physical_key_pressed(KEY_SHIFT)
		else:
			# passenger: aim with the camera, fire / reload buttons work
			player.yaw = cam_yaw
			player.pitch = cam_pitch
			player.in_aim = aiming
			if pad_fire:
				player.in_fire = true
		return
	player.in_move = mv
	player.in_sprint = mv.y > 0.85 or Game.settings.get("sprint_lock", false) and mv.y > 0.6
	if pad_fire:
		player.in_fire = true
	player.in_aim = aiming and st == Soldier.S.GROUND
	player.yaw = cam_yaw
	player.pitch = cam_pitch if st == Soldier.S.GROUND else cam_pitch

# ---------------------------------------------------------------- camera
func _update_camera(delta: float) -> void:
	var target_fov := 70.0
	controls.scope_overlay.visible = false
	if player.state == Soldier.S.PLANE and plane:
		var center := plane.global_position
		var off := Basis.from_euler(Vector3(cam_pitch * 0.6 - 0.15, cam_yaw, 0)) * Vector3(0, 6, 62)
		camera.global_position = center + off
		camera.look_at(center, Vector3.UP)
	elif player.state == Soldier.S.VEHICLE:
		var v: Vehicle = player.vehicle
		var passenger := player.seat > 0
		if veh_cam == 2 and not passenger:
			# driver's eye: inside the cabin, looking down the road
			var eye := v.seats[0].global_position + v.global_basis * Vector3(0.0, v.spec.f("height") * 0.62, 0.05)
			camera.global_position = eye
			camera.global_basis = v.global_basis * Basis.from_euler(Vector3(cam_pitch * 0.4 - 0.04, cam_yaw - v.rotation.y, 0))
			target_fov = 75 + v.linear_velocity.length() * 0.12
		else:
			var center := v.global_position + Vector3(0, minf(1.6, v.spec.f("height") + 0.3), 0)
			var dist := v.cam_dist * (1.45 if veh_cam == 1 else 1.0) * (0.8 if passenger and aiming else 1.0)
			var off := Basis.from_euler(Vector3(cam_pitch * 0.5 - 0.18, cam_yaw, 0)) * Vector3(0, 1.5, dist)
			camera.global_position = camera.global_position.lerp(_cam_clip(center, center + off), minf(1.0, delta * 10))
			if passenger:
				camera.look_at(center + Basis.from_euler(Vector3(cam_pitch, cam_yaw, 0)) * Vector3(0, 0, -30), Vector3.UP)
			else:
				camera.look_at(center, Vector3.UP)
			target_fov = (52.0 if passenger and aiming else 72.0) + v.linear_velocity.length() * 0.2
	else:
		var falling := player.state == Soldier.S.FALL or player.state == Soldier.S.CHUTE
		var d := player.wdef()
		var ads := aiming and player.state == Soldier.S.GROUND and not d.is_empty()
		var pivot := player.global_position + Vector3(0, 1.62 - [0.0, 0.42, 0.95][player.in_stance], 0)
		var rot := Basis.from_euler(Vector3(cam_pitch, cam_yaw, 0))
		if falling:
			pivot = player.global_position + Vector3(0, 1.0 if player.state == Soldier.S.FALL else 3.5, 0)
			var dist := 6.5 if player.state == Soldier.S.FALL else 10.0
			camera.global_position = pivot + rot * Vector3(0, 0.8, dist)
			player.hide_head = false
			rig.snap(fpp)
		else:
			# spring-arm third person / first person / sights (CameraRig)
			var sight: Node3D = null
			if ads and player.gun and player.gun.has_node("Eye"):
				sight = player.gun.get_node("Eye")
			rig.update_ground(camera, player, rot, fpp, sight, delta)
		camera.global_basis = rot
		if ads:
			target_fov = 62.0 / maxf(d.zoom, 1.15)
			controls.scope_overlay.visible = d.zoom > 3
		# a magnified scope fills the screen: the rifle itself is hidden so the
		# camera sees through the glass, not the inside of the tube
		if player.gun:
			player.gun.visible = not (ads and d.get("zoom", 1.0) > 3 and rig.ads > 0.6)
		if player.state == Soldier.S.GROUND:
			cam_pitch += 0.0
	if _shake > 0:
		_shake = maxf(0, _shake - delta * 2.5)
		camera.global_position += Vector3(randf_range(-1, 1), randf_range(-1, 1), randf_range(-1, 1)) * _shake * 0.05
	# recoil climbs the view
	if player.recoil_kick > 0 and player.state == Soldier.S.GROUND:
		var comp := 0.5 if Game.settings.get("recoil_comp", true) else 1.0
		cam_pitch = clampf(cam_pitch + player.recoil_kick * 0.0016 * comp, -1.35, 1.1)
	camera.fov = lerpf(camera.fov, target_fov, minf(1.0, delta * 14))

## Camera shake (hard landings, explosions); strength 0..1.
func shake(strength: float) -> void:
	_shake = maxf(_shake, strength)

func _cam_clip(from: Vector3, to: Vector3) -> Vector3:
	var space := get_world_3d().direct_space_state
	var q := PhysicsRayQueryParameters3D.create(from, to, 1 | 4)
	var hit := space.intersect_ray(q)
	if hit:
		return hit.position + (from - to).normalized() * 0.25
	return to

# ---------------------------------------------------------------- frame
func _physics_process(delta: float) -> void:
	if player == null or controls == null:
		return
	if not finished:
		match_time += delta
	_player_input(delta)
	_update_plane(delta)
	_update_zone(delta)
	_scan_interact(delta)
	_respawn_tick(delta)
	_lod(delta)
	_skirmish(delta)
	_airdrop(delta)
	_adapt(delta)

func _process(delta: float) -> void:
	if player == null or controls == null:
		return
	if not cam_lock:
		_update_camera(delta)
	controls.refresh(delta)
	_update_weather()
	if _env:
		var agl := camera.global_position.y - maxf(0.0, World.height(camera.global_position.x, camera.global_position.z))
		_env.fog_density = _fog_base * clampf(1.0 - (agl - 40.0) / 300.0, 0.22, 1.0)
	if _ambient:
		var agl := camera.global_position.y - World.height(camera.global_position.x, camera.global_position.z)
		_ambient.volume_db = lerpf(_ambient.volume_db, (-14.0 if weather == 1 else -22.0) + clampf(agl / 40.0, 0, 12), delta)
	for p in pickups:
		var n: Node3D = p
		if n.get_child_count() > 0 and n.get_meta("kind") != "coffin" and n.global_position.distance_to(camera.global_position) < 40:
			n.get_child(0).rotation.y += delta * 0.8

## Far bots: no animation / physics; far bots also fight in a simplified way.
## Keeps the frame rate steady: lowers the 3D render resolution when the device
## can't hold the target (heat, weak GPU) and raises it again when there is headroom.
var _perf_t := 0.0
var _perf_frames := 0
var _perf_good := 0.0
func _adapt(delta: float) -> void:
	if not Game.settings.get("thermal", true):
		return
	_perf_t += delta
	_perf_frames += 1
	if _perf_t < 3.0:
		return
	var fps := _perf_frames / _perf_t
	_perf_t = 0
	_perf_frames = 0
	var target := float(Engine.max_fps if Engine.max_fps > 0 else 60)
	var vp := get_viewport()
	if fps < target * 0.72 and vp.scaling_3d_scale > 0.6:
		vp.scaling_3d_scale = maxf(0.6, vp.scaling_3d_scale - 0.1)
		_perf_good = 0
	elif fps > target * 0.95:
		_perf_good += 3.0
		if _perf_good > 12.0 and vp.scaling_3d_scale < _scale_max:
			vp.scaling_3d_scale = minf(_scale_max, vp.scaling_3d_scale + 0.05)
			_perf_good = 0

var _scale_max := 1.0

func _lod(delta: float) -> void:
	_lod_t -= delta
	if _lod_t > 0:
		return
	_lod_t = 0.5
	var cp := camera.global_position
	for s in soldiers:
		if s == player:
			continue
		var d := (s as Soldier).global_position.distance_to(cp)
		s.set_far(d > [120.0, 160.0, 200.0, 240.0, 280.0][quality])

func _skirmish(delta: float) -> void:
	if cfg.mode != "br":
		return
	_skirmish_t -= delta
	if _skirmish_t > 0:
		return
	_skirmish_t = 6.0
	for a in soldiers:
		var sa: Soldier = a
		if not sa.lod_far or sa.state != Soldier.S.GROUND or sa.slots[0] == "":
			continue
		for b in soldiers:
			var sb: Soldier = b
			if sb == sa or sb.team == sa.team or not sb.lod_far or sb.state != Soldier.S.GROUND:
				continue
			if sa.global_position.distance_to(sb.global_position) < 90 and randf() < 0.22:
				var win := sa if randf() < 0.5 else sb
				var lose := sb if win == sa else sa
				lose.take_damage(500, win, win.weapon_id() if win.weapon_id() != "" else "volt", randf() < 0.3)
				return

# ---------------------------------------------------------------- map, pause, end
func _toggle_big_map() -> void:
	if controls.big_map:
		controls.big_map.queue_free()
		controls.big_map = null
		return
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud_layer.add_child(root)
	controls.big_map = root
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.7)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var vs := get_viewport().get_visible_rect().size
	var sz := vs.y - 120
	var mm := TouchControls.MiniMap.new()
	mm.battle = self
	mm.zoom = 1.0
	mm.position = Vector2((vs.x - sz) / 2, 60)
	mm.size = Vector2(sz, sz)
	root.add_child(mm)
	for poi in World.POIS:
		var p: Vector2 = poi[2]
		var l := UI.label(Game.L(poi[0], poi[1]), 17, 900)
		l.position = mm.position + (p + Vector2(World.SIZE, World.SIZE) / 2) / World.SIZE * sz - Vector2(60, 10)
		l.size = Vector2(120, 24)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		root.add_child(l)
	var close := UI.btn(root, Game.L("إغلاق", "Close"), Vector2(160, 56), "glass", "res://assets/icons/close.svg", 20)
	close.position = Vector2(vs.x - 190, 30)
	close.pressed.connect(_toggle_big_map)
	close.set_meta("demo", "map_close")
	var tick := Timer.new()
	tick.wait_time = 0.2
	tick.autostart = true
	tick.timeout.connect(mm.queue_redraw)
	root.add_child(tick)

func _pause_menu() -> void:
	if paused:
		return
	paused = true
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud_layer.add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.65)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var vs := get_viewport().get_visible_rect().size
	var items := [[Game.L("متابعة", "Resume"), "play"], [Game.L("الإعدادات", "Settings"), "gear"], [Game.L("مغادرة المباراة", "Leave match"), "logout"], [Game.L("تعديل الأزرار والواجهة", "Edit HUD"), "edit"]]
	var fs := MobileUIMetrics.font("body", 24, get_viewport())
	for i in items.size():
		var b := UI.btn(root, items[i][0], Vector2(460, 72), "primary" if i == 0 else "glass", "res://assets/icons/%s.svg" % items[i][1], fs)
		b.position = Vector2(vs.x / 2 - 230, vs.y / 2 - 190 + i * 90)
		b.set_meta("demo", "pause_%d" % i)
		match i:
			0:
				b.pressed.connect(func():
					paused = false
					root.queue_free())
			1:
				b.pressed.connect(func():
					var sp: Control = load("res://scripts/settings_panel.gd").new()
					sp.start_tab = 1
					root.add_child(sp))
			2:
				b.pressed.connect(func():
					Game.apply_settings()
					Game.goto("res://scenes/Lobby.tscn"))
			3:
				b.pressed.connect(func(): open_hud_editor(root))

## In-match HUD editor; the HUD is rebuilt with the saved layout.
func open_hud_editor(parent: Node) -> Control:
	var ed: Control = load("res://scripts/hud_editor.gd").new()
	ed.layout_index = int(Game.settings.get("ctl_layout", 0))
	ed.on_saved = func(): controls.rebuild()
	parent.add_child(ed)
	return ed

func _exit_tree() -> void:
	get_viewport().scaling_3d_scale = 1.0
	Game.apply_settings()

func _finish(win: bool) -> void:
	if finished:
		return
	finished = true
	player.in_fire = false
	if cfg.mode == "br" and win:
		placement = 1
	var total := soldiers.size()
	var coins := 40 + player.kills * 25 + (200 if win else maxi(0, (total - placement) * 3))
	var xp := 80 + player.kills * 40 + int(match_time / 6.0) + (300 if win else 0)
	if cfg.mode == "training":
		coins = 0
		xp = 20
	Game.profile["coins"] = int(Game.profile.get("coins", 0)) + coins
	var st: Dictionary = Game.profile.get("stats", {})
	st["matches"] = int(st.get("matches", 0)) + 1
	st["wins"] = int(st.get("wins", 0)) + (1 if win else 0)
	st["kills"] = int(st.get("kills", 0)) + player.kills
	st["damage"] = int(st.get("damage", 0)) + int(player.damage_done)
	st["best_kills"] = maxi(int(st.get("best_kills", 0)), player.kills)
	var hist: Array = st.get("history", [])
	hist.push_front({"mode": cfg.mode, "place": placement, "kills": player.kills, "dmg": int(player.damage_done), "time": int(match_time), "date": Time.get_date_string_from_system()})
	st["history"] = hist.slice(0, 20)
	Game.profile["stats"] = st
	if cfg.mode == "br":
		Game.profile["rank_pts"] = maxi(0, int(Game.profile.get("rank_pts", 1000)) + (40 if win else 0) + player.kills * 8 - (10 if placement > total / 2 else 0))
	Game.add_xp(xp)
	Game.save()
	_results(win, coins, xp)

func _results(win: bool, coins: int, xp: int) -> void:
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	hud_layer.add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0.02, 0.03, 0.04, 0.82)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var vs := get_viewport().get_visible_rect().size
	var title := Game.L("نصر ساحق!", "TOTAL VICTORY!") if win else (Game.L("انتهت المباراة", "Match over") if cfg.mode != "br" else Game.L("تم إقصاؤك", "You were eliminated"))
	var t := UI.label(title, 64, 900, Color(1.0, 0.8, 0.24) if win else Color.WHITE)
	t.position = Vector2(0, 90)
	t.size = Vector2(vs.x, 90)
	t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	root.add_child(t)
	if cfg.mode == "br":
		var pl := UI.label("#%d / %d" % [placement, soldiers.size()], 46, 900, Color(1, 0.85, 0.45))
		pl.position = Vector2(0, 180)
		pl.size = Vector2(vs.x, 60)
		pl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		root.add_child(pl)
	var rows := [[Game.L("القتلى", "Kills"), str(player.kills)], [Game.L("الضرر", "Damage"), str(int(player.damage_done))], [Game.L("مدة البقاء", "Survived"), "%d:%02d" % [int(match_time) / 60, int(match_time) % 60]], [Game.L("العملات", "Coins"), "+%d" % coins], [Game.L("الخبرة", "XP"), "+%d" % xp]]
	for i in rows.size():
		var card := UI.glass(root, Color(0.06, 0.08, 0.09, 0.9), Color(1.0, 0.8, 0.24, 0.4), 10)
		card.position = Vector2(vs.x / 2 - 560 + i * 228, 290)
		card.size = Vector2(212, 140)
		card.add_child(UI.fill_label(UI.label(rows[i][1], 40, 900), Rect2(0, 18, 212, 60)))
		card.add_child(UI.fill_label(UI.label(rows[i][0], 20, 700, Color(1, 1, 1, 0.7)), Rect2(0, 84, 212, 36)))
	var back := UI.btn(root, Game.L("العودة للوبي", "Back to lobby"), Vector2(340, 74), "primary", "res://assets/icons/arrow_l.svg", 26)
	back.position = Vector2(vs.x / 2 - 360, 500)
	back.set_meta("demo", "res_lobby")
	back.pressed.connect(func():
		Game.apply_settings()
		Game.goto("res://scenes/Lobby.tscn"))
	var again := UI.btn(root, Game.L("العب مجدداً", "Play again"), Vector2(340, 74), "glass", "res://assets/icons/refresh.svg", 26)
	again.position = Vector2(vs.x / 2 + 20, 500)
	again.set_meta("demo", "res_again")
	again.pressed.connect(func(): Game.goto("res://scenes/Battle.tscn"))
	sound2d("kill", -4, 0.7)


# ---------------------------------------------------------------- grenades
## Throws a frag along the view: 3.5 s fuse, 7 m blast.
func _throw_grenade(s: Soldier) -> void:
	if s.grenades <= 0:
		if s.is_player:
			controls.message(Game.L("ماكو قنابل", "No grenades"), Color(1, 0.7, 0.6), 1.0)
		return
	s.grenades -= 1
	var g := RigidBody3D.new()
	g.mass = 0.4
	g.collision_layer = 0
	g.collision_mask = 1
	var cs := CollisionShape3D.new()
	var sh := SphereShape3D.new()
	sh.radius = 0.07
	cs.shape = sh
	g.add_child(cs)
	g.add_child(_gear_mesh("grenade", 1))
	add_child(g)
	var dir := (-camera.global_basis.z if s.is_player else -s.visual.global_basis.z).normalized()
	g.global_position = s.global_position + Vector3(0, 1.6, 0) + dir * 0.5
	g.linear_velocity = dir * 17.0 + Vector3(0, 4.0, 0) + s.velocity * 0.5
	g.angular_velocity = Vector3(randf() * 8, randf() * 8, 0)
	if s.is_player:
		sound2d("pickup", -8.0)
	get_tree().create_timer(3.5).timeout.connect(func():
		if is_instance_valid(g):
			explosion(g.global_position, 7.0, 110.0, s)
			g.queue_free())

# ---------------------------------------------------------------- air drops
var _drop_t := 75.0
var _drops := 0

## Every couple of minutes a plane drops a supply crate with red smoke:
## level-3 helmet and vest, a DMR and meds inside.
func _airdrop(delta: float) -> void:
	if cfg.mode != "br" or player == null or player.state == Soldier.S.PLANE or _drops >= 4:
		return
	_drop_t -= delta
	if _drop_t > 0:
		return
	_drop_t = 120.0
	_drops += 1
	var c := Vector2(player.global_position.x, player.global_position.z) + Vector2(randf_range(-120, 120), randf_range(-120, 120))
	spawn_airdrop(World.ground_point(c.x, c.y))
	controls.message(Game.L("إسقاط جوي قريب منك! تابع الدخان الأحمر", "Air drop nearby! Follow the red smoke"), Color(1, 0.55, 0.45), 3.0)

func spawn_airdrop(ground: Vector3, fall_time := 14.0) -> Node3D:
	var n := Node3D.new()
	n.set_meta("kind", "crate")
	n.set_meta("wid", "")
	add_child(n)
	n.global_position = ground + Vector3(0, 90, 0)
	var box := MeshInstance3D.new()
	var bm := BoxMesh.new()
	bm.size = Vector3(1.2, 0.9, 1.2)
	box.mesh = bm
	var red := StandardMaterial3D.new()
	red.albedo_color = Color(0.62, 0.12, 0.1)
	red.roughness = 0.75
	box.material_override = red
	box.position.y = 0.45
	n.add_child(box)
	var lid := MeshInstance3D.new()
	var lm := BoxMesh.new()
	lm.size = Vector3(1.26, 0.12, 1.26)
	lid.mesh = lm
	var blue := StandardMaterial3D.new()
	blue.albedo_color = Color(0.15, 0.35, 0.75)
	blue.roughness = 0.9
	lid.material_override = blue
	lid.position.y = 0.95
	n.add_child(lid)
	for x in [-0.4, 0.4]:
		var st := MeshInstance3D.new()
		var sm := BoxMesh.new()
		sm.size = Vector3(0.08, 0.95, 1.24)
		st.mesh = sm
		var dk := StandardMaterial3D.new()
		dk.albedo_color = Color(0.15, 0.15, 0.16)
		st.material_override = dk
		st.position = Vector3(x, 0.47, 0)
		n.add_child(st)
	# small cargo chute while falling
	var chute_m := MeshInstance3D.new()
	var sp := SphereMesh.new()
	sp.radius = 2.2
	sp.height = 2.2
	sp.is_hemisphere = true
	chute_m.mesh = sp
	var cm := StandardMaterial3D.new()
	cm.albedo_color = Color(0.85, 0.82, 0.7)
	cm.cull_mode = BaseMaterial3D.CULL_DISABLED
	chute_m.material_override = cm
	chute_m.position.y = 4.5
	n.add_child(chute_m)
	# red smoke column
	var smoke := CPUParticles3D.new()
	smoke.amount = 40
	smoke.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	smoke.emission_sphere_radius = 0.4
	smoke.lifetime = 6.0
	smoke.direction = Vector3.UP
	smoke.spread = 12
	smoke.gravity = Vector3(0.4, 1.2, 0)
	smoke.initial_velocity_min = 1.5
	smoke.initial_velocity_max = 3.0
	smoke.scale_amount_min = 1.0
	smoke.scale_amount_max = 3.0
	var q := QuadMesh.new()
	q.size = Vector2(1.6, 1.6)
	var qm := StandardMaterial3D.new()
	qm.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	qm.billboard_mode = BaseMaterial3D.BILLBOARD_ENABLED
	qm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	# plain tinted material: per-particle vertex colours render a black
	# disc at the emitter on some mobile GPUs
	qm.albedo_color = Color(0.85, 0.16, 0.12, 0.22)
	qm.albedo_texture = UI.soft_dot()
	q.material = qm
	smoke.mesh = q
	var gr := Gradient.new()
	gr.set_color(0, Color(0.85, 0.1, 0.08, 0.75))
	gr.set_color(1, Color(0.7, 0.25, 0.2, 0.0))
	smoke.color_ramp = gr
	smoke.position.y = 1.0
	# the smoke node is only added on landing: an idle CPUParticles3D draws a
	# black placeholder quad at its origin
	var tw := n.create_tween()
	tw.tween_property(n, "global_position", ground, fall_time)
	tw.tween_callback(func():
		chute_m.visible = false
		chute_m.queue_free()
		n.add_child(smoke)
		smoke.emitting = true
		pickups.append(n))
	return n

func _open_crate(s: Soldier, crate: Node3D) -> void:
	s.equip_gear("helmet", 3)
	s.equip_gear("vest", 3)
	s.equip_gear("bag", maxi(s.bag_lv, 2))
	s.heals = mini(s.heals + 3, s.max_heals())
	s.grenades = mini(s.grenades + 2, s.max_nades())
	s.give_weapon("lancer")
	pickups.erase(crate)
	crate.set_meta("kind", "opened")
	for c in crate.get_children():
		if c is CPUParticles3D:
			(c as CPUParticles3D).emitting = false
	get_tree().create_timer(5.0).timeout.connect(crate.queue_free)
	if s.is_player:
		sound2d("pickup", -4.0)
		controls.message(Game.L("غنائم الإسقاط: خوذة ودرع مستوى 3 + قناصة", "Air drop loot: Lv.3 helmet & vest + DMR"), Color(1.0, 0.8, 0.24), 2.5)
