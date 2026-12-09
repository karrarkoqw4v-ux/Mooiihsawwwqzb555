class_name BaseVehicle
extends VehicleBody3D
## Drivable vehicle driven by a VehicleData record (real-world specs).
## Godot's VehicleBody3D is a ray-cast vehicle (each VehicleWheel3D is a
## spring + damper + tyre-friction ray), the same model as UE's Chaos
## "simple wheel" vehicles. On top of it this class runs, every physics tick:
##
##   drivetrain   engine / motor torque curve (power-limited), automatic
##                gearbox with shift time, final drive, efficiency, rev and
##                top-speed limiters, reverse gear, nitro / overboost
##   traction     RWD / FWD / AWD split, simple traction control, ABS,
##                hand-brake (rear lock + reduced rear grip → drifts)
##   tyres        grip per surface (asphalt, concrete, dirt, grass, sand,
##                snow), rear-grip bias for tail-happy muscle cars
##   aero         drag ½ρCdA·v², downforce ½ρClA·v², rolling resistance,
##                active rear wing (rises at speed, air-brake when braking)
##   steering     lock from the real turning circle, Ackermann geometry,
##                speed-sensitive steering
##   visuals      head / brake / reverse lights, blinking indicators, tyre
##                smoke + skid marks, engine smoke → fire → explosion,
##                opening doors, engine sound pitched by rpm, horn
##   seats        driver + passengers (switch seat, passengers can shoot)
##
## Godot units: 1 = 1 m. Godot's engine_force pushes +Z, our cars face −Z.

const G := 9.81
const RHO := 1.225
## Godot's ray-cast suspension comes out ~1.67× softer than the textbook
## k = m·ω² (measured by the "rest_height" test), so specs are scaled by this.
const SPRING_CAL := 1.67
const SURFACES := {"asphalt": 1.0, "concrete": 0.95, "dirt": 0.72, "grass": 0.62, "sand": 0.55, "snow": 0.4}

var spec: VehicleData
var kind := "suv"
var def: Dictionary            # = spec.d (old code reads def.*)
var hp := 800.0
var max_hp := 800.0
var dead := false
var battle: Node

# ---- inputs (set by the player or AI)
var in_throttle := 0.0         # 0..1 (negative = brake / reverse, for pads)
var in_brake_amt := 0.0        # 0..1
var in_steer := 0.0            # -1 left .. 1 right
var in_brake := false          # hand-brake
var in_boost := false
var in_horn := false
var autopilot := false         # drive without a seated soldier (AI / tests)

# ---- drivetrain state
var gear := 1                  # -1 reverse, 1..n
var rpm := 800.0
var shift_t := 0.0
var reversing := false
var boost_left := 6.0
var brake_cmd := 0.0
var drive_force := 0.0         # total longitudinal force at the tyres (N)
var surface := "asphalt"
var surface_mu := 1.0
var surface_override := ""     # tests
var slip := 0.0                # 0..1 most-slipping tyre
var a_long := 0.0

# ---- nodes
var wheels: Array[VehicleWheel3D] = []
var seats: Array[Marker3D] = []
var occupants: Array = []
var lights := {}               # head, tail, rev, ind_l, ind_r -> StandardMaterial3D
var wing: Node3D
var wing_angle := 0.0
var doors: Array = []          # [Node3D hinge, side]
var engine_snd: AudioStreamPlayer3D
var horn_snd: AudioStreamPlayer3D
var smoke: Array[CPUParticles3D] = []
var engine_smoke: CPUParticles3D
var engine_fire: CPUParticles3D
var head_spot: SpotLight3D
var cam_dist := 8.0
var seat: Marker3D             # driver seat (old code)

var _prev_vel := Vector3.ZERO
var _surf_t := 0.0
var _mark_t := 0.0
var _blink := 0.0
var _burn := false
var _v_long_prev := 0.0
var _stop_t := 0.0             # how long the brake is held at a stand-still

## Driver = occupant of seat 0.
var driver: Soldier:
	get:
		return occupants[0] if occupants.size() > 0 else null

# ------------------------------------------------------------------ build
func setup(k: String) -> void:
	kind = k if VehicleData.has_id(k) else "suv"
	spec = VehicleData.get_spec(kind)
	def = spec.d
	max_hp = spec.f("hp")
	hp = max_hp
	mass = spec.f("mass")
	boost_left = spec.f("boost_secs")
	collision_layer = 4
	collision_mask = 1 | 2 | 4
	linear_damp_mode = RigidBody3D.DAMP_MODE_REPLACE
	linear_damp = 0.0            # aero drag is modelled explicitly
	angular_damp_mode = RigidBody3D.DAMP_MODE_REPLACE
	angular_damp = 0.6
	center_of_mass_mode = RigidBody3D.CENTER_OF_MASS_MODE_CUSTOM
	can_sleep = true
	cam_dist = 5.0 + spec.f("length") * 0.6
	_build_body()
	_build_wheels()
	_build_seats()
	_build_fx()
	_load_model()

func display_name() -> String:
	return spec.display_name()

## Procedural road-car body (Vehicle overrides this for the old battle kinds).
func _build_body() -> void:
	var wb := spec.f("wheelbase")
	var out := CarBodyBuilder.build(self, spec, [-wb / 2.0, wb / 2.0])
	lights = out.lights
	wing = out.wing
	if wing:
		add_child(wing)
	var H := spec.f("height")
	var W := spec.f("width") * 0.5
	var L := spec.f("length")
	var cl := spec.f("clearance")
	center_of_mass = Vector3(0, spec.f("cg_height"), wb * (0.5 - spec.f("weight_front")))
	# collision: lower body + cabin
	var low := CollisionShape3D.new()
	var lb := BoxShape3D.new()
	lb.size = Vector3(W * 2.0 * 0.98, H * 0.6 - cl - 0.06, L * 0.97)
	low.shape = lb
	low.position = Vector3(0, cl + 0.06 + lb.size.y / 2.0, 0)
	add_child(low)
	var cab := CollisionShape3D.new()
	var cb := BoxShape3D.new()
	cb.size = Vector3(W * 2.0 * 0.78, H * 0.4, L * 0.38)
	cab.shape = cb
	cab.position = Vector3(0, H * 0.8, L * 0.05)
	add_child(cab)
	# front doors (shown while opening / open)
	var mz: float = out.mirror_z
	for side in [-1.0, 1.0]:
		var dh := CarBodyBuilder.door(side, mz + 0.1, 1.05 if int(spec.d.seats) > 2 else 1.15, cl + 0.18, H * 0.6, W * 0.99, out.mats)
		add_child(dh)
		doors.append([dh, side])

func _wheel_points() -> Array:
	var wb := spec.f("wheelbase") / 2.0
	var tr := spec.f("track") / 2.0
	var y := _attach_y()
	return [Vector3(-tr, y, -wb), Vector3(tr, y, -wb), Vector3(-tr, y, wb), Vector3(tr, y, wb)]

## Suspension rest length / attach height so the tyres sit on the ground at
## static sag: sag = g / (4 · spring rate).
func _rest_length() -> float:
	return _sag() + spec.f("susp_travel") * 0.5

func _sag() -> float:
	return G / (4.0 * _stiffness())

func _stiffness() -> float:
	return spec.spring_rate()

func _attach_y() -> float:
	return spec.f("tyre_radius") + _rest_length() - _sag()

func _build_wheels() -> void:
	var pts := _wheel_points()
	var mats := CarBodyBuilder.materials(spec) if not spec.is_legacy() else {}
	var k := _stiffness()
	var zeta := spec.f("susp_damp")
	var drive := str(spec.d.drive)
	for i in 4:
		var p: Vector3 = pts[i]
		var w := VehicleWheel3D.new()
		w.name = ["FL", "FR", "RL", "RR"][i]
		w.position = p
		w.wheel_radius = spec.f("tyre_radius")
		w.wheel_rest_length = _rest_length()
		w.suspension_travel = spec.f("susp_travel")
		w.suspension_stiffness = k * (1.0 if spec.is_legacy() else SPRING_CAL)
		w.suspension_max_force = mass * G * 1.6
		w.damping_compression = zeta * sqrt(k) * 0.8
		w.damping_relaxation = zeta * sqrt(k) * 1.25
		w.wheel_friction_slip = spec.f("mu")
		w.wheel_roll_influence = spec.f("roll")
		w.use_as_steering = i < 2
		w.use_as_traction = (drive == "AWD") or (drive == "FWD" and i < 2) or (drive == "RWD" and i >= 2)
		if spec.is_legacy():
			w.add_child(_legacy_wheel_visual(p))
		else:
			w.add_child(CarBodyBuilder.wheel_visual(spec, mats, -1.0 if p.x < 0 else 1.0))
		add_child(w)
		wheels.append(w)

func _legacy_wheel_visual(_p: Vector3) -> Node3D:
	return Node3D.new()

func _build_seats() -> void:
	var n := int(spec.d.seats)
	var W := spec.f("width") * 0.5
	var L := spec.f("length")
	var pts := [Vector3(-W * 0.42, 0.25, -0.02 * L + 0.15), Vector3(W * 0.42, 0.25, -0.02 * L + 0.15),
		Vector3(-W * 0.42, 0.25, 0.18 * L + 0.15), Vector3(W * 0.42, 0.25, 0.18 * L + 0.15)]
	for i in n:
		var m := Marker3D.new()
		m.name = "Seat%d" % i
		m.position = pts[i % 4]
		add_child(m)
		seats.append(m)
		occupants.append(null)
	seat = seats[0]

func _build_fx() -> void:
	engine_snd = AudioStreamPlayer3D.new()
	engine_snd.stream = load(str(spec.d.engine_sound)) if ResourceLoader.exists(str(spec.d.engine_sound)) else load("res://assets/sfx/engine.wav")
	engine_snd.bus = "SFX"
	engine_snd.unit_size = 8
	engine_snd.max_distance = 140
	if bool(spec.d.electric):
		engine_snd.volume_db = -12.0
	add_child(engine_snd)
	horn_snd = AudioStreamPlayer3D.new()
	horn_snd.stream = _horn_stream()
	horn_snd.bus = "SFX"
	horn_snd.unit_size = 14
	horn_snd.max_distance = 200
	add_child(horn_snd)
	for i in 4:
		var p := _particles(Color(0.85, 0.85, 0.85, 0.35), 18, 1.4, 0.35, 1.6)
		p.position = wheels[i].position + Vector3(0, -_attach_y() + 0.1, 0.1)
		smoke.append(p)
	var ez := -spec.f("length") * 0.32 if spec.d.style != "hyper" else spec.f("length") * 0.3
	engine_smoke = _particles(Color(0.15, 0.15, 0.15, 0.55), 24, 2.2, 0.4, 2.4)
	engine_smoke.position = Vector3(0, spec.f("height") * 0.65, ez)
	engine_fire = _particles(Color(1.0, 0.45, 0.08, 0.9), 30, 0.7, 0.25, 0.9)
	engine_fire.position = engine_smoke.position
	var fm := StandardMaterial3D.new()
	fm.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	fm.vertex_color_use_as_albedo = true
	fm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	fm.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	fm.albedo_texture = _puff_tex()
	fm.emission_enabled = true
	fm.emission = Color(1, 0.4, 0.05)
	fm.emission_energy_multiplier = 3.0
	(engine_fire.mesh as QuadMesh).material = fm

func _particles(col: Color, amount: int, life: float, size: float, grow: float) -> CPUParticles3D:
	var p := CPUParticles3D.new()
	p.emitting = false
	p.amount = amount
	p.lifetime = life
	p.local_coords = false
	var q := QuadMesh.new()
	q.size = Vector2(size, size)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.vertex_color_use_as_albedo = true
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	m.albedo_texture = _puff_tex()
	q.material = m
	p.mesh = q
	p.direction = Vector3.UP
	p.spread = 35.0
	p.gravity = Vector3(0, 0.6, 0)
	p.initial_velocity_min = 0.4
	p.initial_velocity_max = 1.4
	var curve := Curve.new()
	curve.add_point(Vector2(0, 0.5))
	curve.add_point(Vector2(1, grow))
	p.scale_amount_curve = curve
	var grad := Gradient.new()
	grad.set_color(0, col)
	grad.set_color(1, Color(col.r, col.g, col.b, 0.0))
	p.color_ramp = grad
	add_child(p)
	return p

static var _puff: GradientTexture2D
## Soft round puff for smoke / fire particles.
static func _puff_tex() -> GradientTexture2D:
	if _puff:
		return _puff
	var g := Gradient.new()
	g.set_color(0, Color(1, 1, 1, 1))
	g.set_color(1, Color(1, 1, 1, 0))
	g.add_point(0.45, Color(1, 1, 1, 0.55))
	_puff = GradientTexture2D.new()
	_puff.gradient = g
	_puff.fill = GradientTexture2D.FILL_RADIAL
	_puff.fill_from = Vector2(0.5, 0.5)
	_puff.fill_to = Vector2(1.0, 0.5)
	_puff.width = 64
	_puff.height = 64
	return _puff

static var _horn: AudioStreamWAV
## Two-tone car horn (≈ 420 + 500 Hz) synthesised once.
static func _horn_stream() -> AudioStreamWAV:
	if _horn:
		return _horn
	var rate := 22050
	var n := rate / 2
	var data := PackedByteArray()
	data.resize(n * 2)
	for i in n:
		var t := float(i) / rate
		var s := sin(TAU * 420.0 * t) + 0.8 * sin(TAU * 500.0 * t) + 0.25 * sin(TAU * 840.0 * t)
		s = clampf(s * 0.5, -1.0, 1.0)
		data.encode_s16(i * 2, int(s * 12000.0))
	_horn = AudioStreamWAV.new()
	_horn.format = AudioStreamWAV.FORMAT_16_BITS
	_horn.mix_rate = rate
	_horn.data = data
	_horn.loop_mode = AudioStreamWAV.LOOP_FORWARD
	_horn.loop_end = n
	return _horn

## Optional imported model. Brake / head / reverse lights are found by
## material name (contains "brake"/"tail", "head", "reverse") so they light up.
func _load_model() -> void:
	var path := str(spec.d.model)
	if path == "" or not ResourceLoader.exists(path):
		return
	var ps = load(path)
	if not ps is PackedScene:
		return
	var model: Node3D = (ps as PackedScene).instantiate()
	model.name = "Model"
	var o: Array = spec.d.model_offset
	model.position = Vector3(float(o[0]), float(o[1]), float(o[2]))
	model.rotation_degrees.y = spec.f("model_yaw_deg")
	model.scale = Vector3.ONE * spec.f("model_scale")
	add_child(model)
	for n in ["BodyShell", "Glass"]:
		if has_node(n):
			get_node(n).visible = false
	for c in get_children():
		if c is MeshInstance3D and (String(c.name).begins_with("Detail") or String(c.name).begins_with("Interior")):
			c.visible = false
	var map: Dictionary = spec.d.model_wheels
	for i in 4:
		var key: String = ["fl", "fr", "rl", "rr"][i]
		if map.has(key):
			var wn := model.find_child(str(map[key]), true, false) as Node3D
			if wn:
				var gx := wn.global_transform
				wn.get_parent().remove_child(wn)
				wheels[i].get_node("WheelVisual").visible = false
				wheels[i].add_child(wn)
				wn.global_transform = gx
				wn.position = Vector3.ZERO
	for mi in model.find_children("*", "MeshInstance3D", true, false):
		var m3 := mi as MeshInstance3D
		for s in m3.mesh.get_surface_count():
			var mat := m3.get_active_material(s)
			if mat == null or not mat is StandardMaterial3D:
				continue
			var nm := (String(mat.resource_name) + " " + String(m3.name)).to_lower()
			for pair in [["brake", "tail"], ["tail", "tail"], ["head", "head"], ["reverse", "rev"]]:
				if nm.contains(pair[0]):
					var dup := (mat as StandardMaterial3D).duplicate() as StandardMaterial3D
					dup.emission_enabled = true
					if dup.emission == Color.BLACK:
						dup.emission = dup.albedo_color
					m3.set_surface_override_material(s, dup)
					lights[pair[1]] = dup
					break

# ------------------------------------------------------------------ seats
func free_seat() -> int:
	for i in occupants.size():
		if occupants[i] == null:
			return i
	return -1

func seat_of(s: Soldier) -> int:
	return occupants.find(s)

func enter(s: Soldier, want := -1) -> bool:
	if dead:
		return false
	var i := want if want >= 0 and want < occupants.size() and occupants[want] == null else free_seat()
	if i < 0:
		return false
	occupants[i] = s
	s.vehicle = self
	s.seat = i
	s.state = Soldier.S.VEHICLE
	s.col.disabled = true
	s.velocity = Vector3.ZERO
	s.in_stance = 1
	s.in_fire = false
	_show_occupant(s, i)
	_door(i)
	if i == 0:
		engine_snd.play()
	sleeping = false
	return true

func _show_occupant(s: Soldier, i: int) -> void:
	var show := bool(spec.d.show_occupants)
	s.visual.visible = show
	if s.gun:
		s.gun.visible = show and i > 0

## Moves `s` to the next free seat. Returns the new seat or -1.
func switch_seat(s: Soldier) -> int:
	var cur := seat_of(s)
	if cur < 0:
		return -1
	for k in range(1, occupants.size()):
		var j := (cur + k) % occupants.size()
		if occupants[j] == null:
			occupants[cur] = null
			occupants[j] = s
			s.seat = j
			s.in_fire = false
			_show_occupant(s, j)
			if cur == 0:
				_clear_inputs()
			if j == 0:
				engine_snd.play()
			return j
	return -1

func eject(s: Soldier) -> void:
	var i := seat_of(s)
	if i < 0:
		return
	occupants[i] = null
	s.vehicle = null
	s.seat = -1
	if s.state != Soldier.S.DEAD:
		s.state = Soldier.S.GROUND
		s.in_stance = 0
	s.col.disabled = false
	var sp: Vector3 = seats[i].position
	var side := -1.0 if sp.x <= 0 else 1.0
	var out := global_basis * Vector3(side * (spec.f("width") * 0.5 + 0.9), 0.4, sp.z)
	s.global_position = global_position + out
	s.visual.visible = true
	s.visual.rotation = Vector3(0, s.visual.rotation.y, 0)
	if s.gun:
		s.gun.visible = true
	_door(i)
	if i == 0:
		_clear_inputs()
		if engine_snd.playing:
			engine_snd.stop()
		horn_snd.stop()

func _clear_inputs() -> void:
	in_throttle = 0
	in_brake_amt = 0
	in_steer = 0
	in_brake = false
	in_boost = false
	in_horn = false

## Front door of seat `i` swings open and closes again.
func _door(i: int) -> void:
	if i > 1 or doors.is_empty():
		return
	var side := -1.0 if seats[i].position.x <= 0 else 1.0
	for dd in doors:
		if dd[1] == side:
			var h: Node3D = dd[0]
			h.visible = true
			h.rotation.y = 0
			var tw := h.create_tween()
			tw.tween_property(h, "rotation:y", -side * 1.05, 0.28).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_OUT)
			tw.tween_interval(0.35)
			tw.tween_property(h, "rotation:y", 0.0, 0.25).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
			tw.tween_callback(func(): h.visible = false)

func set_horn(on: bool) -> void:
	in_horn = on
	if on and not horn_snd.playing and not dead:
		horn_snd.play()
	elif not on:
		horn_snd.stop()

## Spot light for the car the PLAYER drives (one light keeps phones fast).
func set_player_driven(on: bool) -> void:
	if on and head_spot == null:
		head_spot = SpotLight3D.new()
		head_spot.position = Vector3(0, spec.f("height") * 0.45, -spec.f("length") * 0.5)
		head_spot.spot_range = 45.0
		head_spot.spot_angle = 32.0
		head_spot.light_energy = 2.2
		head_spot.light_color = Color(1, 0.96, 0.88)
		head_spot.shadow_enabled = false
		add_child(head_spot)
	if head_spot:
		head_spot.visible = on

# ------------------------------------------------------------------ telemetry
func speed_kmh() -> float:
	return absf(forward_speed()) * 3.6

func forward_speed() -> float:
	return -global_basis.z.dot(linear_velocity)

func gear_label() -> String:
	if reversing:
		return "R"
	if bool(spec.d.electric):
		return "D"
	return str(gear)

func rpm_norm() -> float:
	return clampf(rpm / spec.f("redline_rpm"), 0.0, 1.0)

func boost_norm() -> float:
	return clampf(boost_left / maxf(0.01, spec.f("boost_secs")), 0.0, 1.0)

func hp_norm() -> float:
	return clampf(hp / max_hp, 0.0, 1.0)

# ------------------------------------------------------------------ physics
func _physics_process(delta: float) -> void:
	if dead:
		return
	var vf := forward_speed()
	var spd := linear_velocity.length()
	a_long = lerpf(a_long, (vf - _v_long_prev) / maxf(delta, 0.0001), minf(1.0, delta * 8.0))
	_v_long_prev = vf
	_surf_t -= delta
	if _surf_t <= 0.0:
		_surf_t = 0.2
		_update_surface()
	var d := driver
	var thr := 0.0
	var brk := 0.0
	var hand := false
	if d or autopilot:
		thr = clampf(in_throttle, 0.0, 1.0)
		brk = maxf(in_brake_amt, clampf(-in_throttle, 0.0, 1.0))
		hand = in_brake
		# reverse when braking at (almost) a stand-still; gas cancels reverse
		_stop_t = _stop_t + get_physics_process_delta_time() if (brk > 0.1 and thr < 0.05 and absf(vf) < 1.0) else 0.0
		if brk > 0.1 and thr < 0.05 and vf < 1.0 and (_stop_t > 0.35 or vf < -0.3):
			reversing = true
		elif thr > 0.05 and vf > -1.0:
			reversing = false
	var cmd_drive := (brk if reversing else thr)
	brake_cmd = (thr if reversing else brk)
	_gearbox(delta, vf, cmd_drive)
	_drive(delta, vf, cmd_drive, brake_cmd, hand, d != null or autopilot)
	_steer(delta, spd)
	_aero(delta, spd)
	_lights(delta, d != null)
	_tyre_fx(delta, vf)
	_damage_check(delta)
	_occupants()
	_sounds(spd)
	# keep upright (arcade recovery): bikes always, cars when flipped
	var up := global_basis.y
	if up.y < 0.6 or kind == "moto":
		apply_torque(up.cross(Vector3.UP) * mass * (40.0 if kind == "moto" else 18.0))
	if global_position.y < -2.0 and d:
		take_damage(delta * 200.0, null)

func _update_surface() -> void:
	if surface_override != "":
		surface = surface_override
	else:
		surface = "asphalt"
		var on_terrain := false
		for w in wheels:
			if w.is_in_contact():
				var b := w.get_contact_body()
				if b and String(b.name) == "TerrainBody":
					on_terrain = true
		if on_terrain and battle and battle.get("world"):
			var wd: Node = battle.world
			var p := global_position
			if wd.has_method("_near_road") and wd._near_road(p.x, p.z, 5.0):
				surface = "asphalt"
			elif p.y > 95.0:
				surface = "snow"
			elif World.desert_amount(p.x, p.z) > 0.5:
				surface = "sand"
			else:
				surface = "grass"
	surface_mu = float(SURFACES.get(surface, 1.0))
	if battle and str(battle.get("weather")) == "rain":
		surface_mu *= 0.85

func _gearbox(delta: float, vf: float, cmd: float) -> void:
	shift_t = maxf(0.0, shift_t - delta)
	var r := spec.f("tyre_radius")
	var wheel_rpm := absf(vf) / r * 60.0 / TAU
	# include wheel-spin of the driven wheels
	var spin := 0.0
	for w in wheels:
		if w.use_as_traction:
			spin = maxf(spin, absf(w.get_rpm()))
	wheel_rpm = maxf(wheel_rpm, lerpf(wheel_rpm, spin, 0.6))
	var g := -1 if reversing else gear
	if bool(spec.d.electric):
		gear = 1
		rpm = wheel_rpm * spec.total_ratio(-1 if reversing else 1)
		return
	var idle := spec.f("idle_rpm")
	var red := spec.f("redline_rpm")
	var engine := wheel_rpm * spec.total_ratio(g)
	# clutch slip at launch: the engine revs above the wheel speed
	var launch := idle + cmd * (spec.f("peak_torque_rpm") * 0.75 - idle)
	if g == 1 or g == -1:
		engine = maxf(engine, launch)
	rpm = clampf(lerpf(rpm, maxf(engine, idle), minf(1.0, delta * 14.0)), idle, red * 1.02)
	if reversing:
		return
	var n := (spec.d.gears as Array).size()
	if shift_t <= 0.0:
		if gear < n and rpm > red * 0.93 and cmd > 0.1:
			gear += 1
			shift_t = spec.f("shift_time")
		elif gear > 1:
			var down_rpm := wheel_rpm * spec.total_ratio(gear - 1)
			if rpm < spec.f("peak_torque_rpm") * 0.55 and down_rpm < red * 0.85:
				gear -= 1
				shift_t = spec.f("shift_time") * 0.5

func _drive(delta: float, vf: float, cmd: float, brk: float, hand: bool, has_driver: bool) -> void:
	var r := spec.f("tyre_radius")
	var kmh := absf(vf) * 3.6
	var torque := spec.torque_at(rpm) * cmd
	if shift_t > 0.0 and not bool(spec.d.electric):
		torque *= 0.2
	if in_boost and boost_left > 0.0 and cmd > 0.1 and not reversing:
		torque *= spec.f("boost")
		boost_left = maxf(0.0, boost_left - delta)
	else:
		boost_left = minf(spec.f("boost_secs"), boost_left + delta * 0.12)
	var ratio := spec.total_ratio(-1 if reversing else gear)
	var force := torque * ratio * spec.f("efficiency") / r
	# rotating inertia (engine, gearbox, wheels) eats force in low gears:
	# equivalent mass factor ≈ 1.04 + 0.0012·N² (N = overall ratio); e-motors are light
	force /= (1.04 + (0.0 if bool(spec.d.electric) else 0.0012 * ratio * ratio))
	if rpm >= spec.f("redline_rpm") * 0.995:
		force = 0.0                                  # rev limiter
	if not reversing and kmh >= spec.f("top_speed_kmh"):
		force = 0.0                                  # top-speed limiter
	if reversing and kmh >= spec.f("reverse_kmh"):
		force = 0.0
	drive_force = force
	# axle split
	var drv := str(spec.d.drive)
	var front := 0.0 if drv == "RWD" else (1.0 if drv == "FWD" else spec.f("front_split"))
	# static + dynamic (weight transfer) load per wheel
	var wb := spec.f("wheelbase")
	var transfer := mass * a_long * spec.f("cg_height") / wb
	var load_f := maxf(0.0, mass * G * spec.f("weight_front") - transfer) * 0.5
	var load_r := maxf(0.0, mass * G * (1.0 - spec.f("weight_front")) + transfer) * 0.5
	var mu := spec.f("mu") * surface_mu
	var dt := delta
	slip = 0.0
	for i in 4:
		var w := wheels[i]
		var is_front := i < 2
		var grip := mu * (1.0 if is_front else spec.f("rear_grip"))
		if hand and not is_front:
			grip *= 0.55
		w.wheel_friction_slip = grip
		var load := load_f if is_front else load_r
		var share := (front if is_front else 1.0 - front) * 0.5
		var f := force * share
		if not hand:
			f = minf(f, grip * load * 1.12)          # traction control (peak slip ≈ 1.1 µ)
		var b := 0.0
		if not has_driver:
			b = mass * G * 0.25 * dt                 # parked
		elif brk > 0.02:
			var bias := spec.f("brake_front") if is_front else 1.0 - spec.f("brake_front")
			b = spec.f("brake_g") * mass * G * bias * 0.5 * brk * dt
			b = minf(b, grip * load * dt * 1.02)     # ABS
		if hand and not is_front:
			b = maxf(b, mass * G * 0.4 * dt)
		if b > 0.0:
			w.engine_force = 0.0
			w.brake = b
		else:
			w.brake = 0.0
			w.engine_force = (f if reversing else -f)
		if w.is_in_contact():
			slip = maxf(slip, 1.0 - w.get_skidinfo())

func _steer(delta: float, spd: float) -> void:
	var lock := spec.steer_lock()
	var k := lerpf(1.0, 0.2, clampf(spd / 45.0, 0.0, 1.0))
	var target := -in_steer * lock * k
	var mid := (wheels[0].steering + wheels[1].steering) * 0.5
	mid = move_toward(mid, target, delta * 2.6)
	steering = mid
	# Ackermann: the inner wheel turns more than the outer one
	if absf(mid) > 0.001:
		var wb := spec.f("wheelbase")
		var tr := spec.f("track") * 0.5
		var rr := wb / tan(absf(mid))
		var inner := atan(wb / maxf(0.5, rr - tr))
		var outer := atan(wb / (rr + tr))
		var sgn := signf(mid)
		# positive steering turns left: left wheel (FL) is the inner one
		wheels[0].steering = sgn * (inner if sgn > 0 else outer)
		wheels[1].steering = sgn * (outer if sgn > 0 else inner)
	else:
		wheels[0].steering = 0.0
		wheels[1].steering = 0.0

func _aero(delta: float, spd: float) -> void:
	var q := 0.5 * RHO * spd * spd
	var cd := spec.f("cd_a")
	var cl := spec.f("cl_a")
	if wing:
		var kmh := spd * 3.6
		var target := 0.0
		var lift := 0.0
		if brake_cmd > 0.3 and kmh > 90.0:
			target = -0.85                            # air-brake
		elif kmh > 120.0:
			target = -0.2
		wing_angle = move_toward(wing_angle, target, delta * 2.5)
		lift = clampf(-wing_angle / 0.2, 0.0, 1.0) * 0.12
		wing.rotation.x = wing_angle
		wing.position.y = wing.position.y if wing.has_meta("y0") else wing.position.y
		if not wing.has_meta("y0"):
			wing.set_meta("y0", wing.position.y)
		wing.position.y = float(wing.get_meta("y0")) + lift
		cd += absf(wing_angle) * 0.9
		cl += absf(wing_angle) * 0.6
	if spd > 0.5:
		apply_central_force(-linear_velocity.normalized() * q * cd)
		var grounded := false
		for w in wheels:
			grounded = grounded or w.is_in_contact()
		if grounded:
			apply_central_force(-global_basis.y * q * cl)
			var hv := Vector3(linear_velocity.x, 0, linear_velocity.z)
			if hv.length() > 0.5:
				apply_central_force(-hv.normalized() * mass * G * 0.013)

func _lights(delta: float, on: bool) -> void:
	_blink += delta
	var blink_on := fmod(_blink, 0.7) < 0.35
	var hazard := hp < max_hp * 0.3
	var steer_l := in_steer < -0.5 and speed_kmh() < 50.0
	var steer_r := in_steer > 0.5 and speed_kmh() < 50.0
	_lamp("head", 3.2 if on else 0.25)
	_lamp("tail", (1.4 + 5.0 * minf(1.0, brake_cmd * 1.5 + (1.0 if in_brake else 0.0))) if on else 0.2)
	_lamp("rev", 3.0 if on and reversing else 0.0)
	_lamp("ind_l", 4.0 if (on or hazard) and (steer_l or hazard) and blink_on else 0.0)
	_lamp("ind_r", 4.0 if (on or hazard) and (steer_r or hazard) and blink_on else 0.0)

func _lamp(key: String, e: float) -> void:
	var m: StandardMaterial3D = lights.get(key)
	if m and not is_equal_approx(m.emission_energy_multiplier, e):
		m.emission_energy_multiplier = e

## Tyre smoke + skid marks where a tyre slides or spins.
func _tyre_fx(delta: float, vf: float) -> void:
	_mark_t -= delta
	var marks := _mark_t <= 0.0
	if marks:
		_mark_t = 0.05
	var r := spec.f("tyre_radius")
	for i in 4:
		var w := wheels[i]
		var on := false
		if w.is_in_contact() and linear_velocity.length() > 1.5:
			var side_slip := 1.0 - w.get_skidinfo()
			var spin := absf(absf(w.get_rpm()) * TAU / 60.0 * r - absf(vf))
			on = side_slip > 0.3 or spin > 4.0
			if on and marks and (surface == "asphalt" or surface == "concrete"):
				SkidMarks.of(self).add(w.get_contact_point(), w.get_contact_normal(), linear_velocity, spec.f("tyre_width"))
		on = on and (surface == "asphalt" or surface == "concrete" or surface == "sand" or surface == "dirt")
		if smoke[i].emitting != on:
			smoke[i].emitting = on

func _damage_check(delta: float) -> void:
	var dv := (_prev_vel - linear_velocity).length()
	if dv > 5.0 and _prev_vel.length() > 5.0:
		take_damage((dv - 5.0) * mass / 1000.0 * 12.0, null)
	_prev_vel = linear_velocity
	var f := hp_norm()
	if engine_smoke.emitting != (f < 0.5):
		engine_smoke.emitting = f < 0.5
	if f < 0.2 and not _burn:
		_burn = true
		engine_fire.emitting = true
	if _burn:
		take_damage(delta * max_hp * 0.06, null)

func _occupants() -> void:
	for i in occupants.size():
		var s: Soldier = occupants[i]
		if s == null:
			continue
		s.global_position = seats[i].global_position
		if i == 0 or not s.is_player:
			s.yaw = rotation.y
		s.visual.global_rotation = Vector3(global_rotation.x, global_rotation.y, global_rotation.z)

func _sounds(spd: float) -> void:
	if not engine_snd.playing:
		return
	if bool(spec.d.electric):
		engine_snd.pitch_scale = 0.8 + clampf(spd * 3.6 / spec.f("top_speed_kmh"), 0, 1) * 2.0
	else:
		engine_snd.pitch_scale = 0.45 + rpm_norm() * 1.5

# ------------------------------------------------------------------ damage
func take_damage(a: float, from: Soldier) -> void:
	if dead or a <= 0.0:
		return
	hp -= a
	for s in occupants:
		if s and from:
			(s as Soldier).take_damage(a * 0.15, from, "vehicle")
	if hp <= 0:
		explode(from)

func explode(from: Soldier) -> void:
	if dead:
		return
	dead = true
	for i in occupants.size():
		var s: Soldier = occupants[i]
		if s:
			eject(s)
			s.take_damage(200, from, "explosion")
	if battle and battle.has_method("explosion"):
		battle.explosion(global_position + Vector3.UP, 7.0, 120.0, from)
	for mi in find_children("*", "MeshInstance3D", true, false):
		var m := StandardMaterial3D.new()
		m.albedo_color = Color(0.06, 0.05, 0.05)
		m.roughness = 1
		(mi as MeshInstance3D).material_override = m
	engine_snd.stop()
	horn_snd.stop()
	engine_fire.emitting = false
	engine_smoke.emitting = true
	for w in wheels:
		w.engine_force = 0
		w.brake = mass * G * 0.3 / 60.0

# =====================================================================
## Shared skid-mark pool: one MultiMesh of dark quads per scene (ring buffer).
class SkidMarks extends MultiMeshInstance3D:
	const MAX := 900
	var next := 0
	static var _inst: SkidMarks

	static func of(n: Node) -> SkidMarks:
		if _inst == null or not is_instance_valid(_inst) or not _inst.is_inside_tree():
			_inst = SkidMarks.new()
			n.get_tree().current_scene.add_child(_inst)
		return _inst

	func _init() -> void:
		name = "SkidMarks"
		top_level = true
		cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		var mm := MultiMesh.new()
		mm.transform_format = MultiMesh.TRANSFORM_3D
		var q := QuadMesh.new()
		q.size = Vector2(1, 1)
		q.orientation = PlaneMesh.FACE_Y
		var m := StandardMaterial3D.new()
		m.albedo_color = Color(0.03, 0.03, 0.03, 0.6)
		m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
		m.roughness = 1.0
		m.cull_mode = BaseMaterial3D.CULL_DISABLED
		q.material = m
		mm.mesh = q
		mm.instance_count = MAX
		mm.visible_instance_count = 0
		multimesh = mm

	var count := 0
	func add(p: Vector3, n: Vector3, vel: Vector3, width: float) -> void:
		var dir := (vel - n * vel.dot(n)).normalized()
		if dir.length() < 0.5:
			return
		var x := n.cross(dir).normalized()
		var b := Basis(x * width, n, dir * maxf(0.35, vel.length() * 0.055))
		multimesh.set_instance_transform(next, Transform3D(b, p + n * 0.025))
		next = (next + 1) % MAX
		count = mini(count + 1, MAX)
		multimesh.visible_instance_count = count
