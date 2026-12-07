class_name Vehicle
extends VehicleBody3D
## Drivable vehicles (original designs): sport car, 4x4, cargo truck,
## armoured "Rhino" and a motorbike. Real wheel physics (VehicleWheel3D).

const KINDS := {
	"sport": {"ar": "سيارة رياضية", "en": "Sports car", "mass": 1100.0, "engine": 5200.0, "top": 38.0, "size": Vector3(2.0, 0.9, 4.4), "wheel": 0.36, "hp": 500.0, "color": Color(0.22, 0.08, 0.42)},
	"suv": {"ar": "دفع رباعي", "en": "4x4", "mass": 1700.0, "engine": 6200.0, "top": 30.0, "size": Vector3(2.2, 1.4, 4.6), "wheel": 0.46, "hp": 800.0, "color": Color(0.3, 0.31, 0.28)},
	"truck": {"ar": "شاحنة نقل", "en": "Cargo truck", "mass": 3200.0, "engine": 9000.0, "top": 24.0, "size": Vector3(2.5, 1.8, 6.6), "wheel": 0.55, "hp": 1200.0, "color": Color(0.32, 0.33, 0.25)},
	"rhino": {"ar": "رينو المدرعة", "en": "Rhino APC", "mass": 4200.0, "engine": 13000.0, "top": 26.0, "size": Vector3(2.7, 1.9, 5.8), "wheel": 0.62, "hp": 2200.0, "color": Color(0.12, 0.12, 0.14)},
	"moto": {"ar": "دراجة نارية", "en": "Motorbike", "mass": 380.0, "engine": 2300.0, "top": 42.0, "size": Vector3(0.6, 0.8, 2.1), "wheel": 0.36, "hp": 250.0, "color": Color(0.5, 0.2, 0.9)},
}

var kind := "suv"
var def: Dictionary
var hp := 800.0
var driver: Soldier = null
var battle: Node
var in_throttle := 0.0
var in_steer := 0.0
var in_brake := false
var engine_snd: AudioStreamPlayer3D
var dead := false
var seat: Marker3D
var cam_dist := 8.0

func setup(k: String) -> void:
	kind = k
	def = KINDS[k]
	hp = def.hp
	mass = def.mass
	collision_layer = 4
	collision_mask = 1 | 2 | 4
	center_of_mass_mode = RigidBody3D.CENTER_OF_MASS_MODE_CUSTOM
	center_of_mass = Vector3(0, -0.35, 0)
	can_sleep = true
	var sz: Vector3 = def.size
	cam_dist = 7.0 + sz.z * 0.6
	var cs := CollisionShape3D.new()
	var box := BoxShape3D.new()
	box.size = Vector3(sz.x, sz.y * 0.75, sz.z)
	cs.shape = box
	cs.position.y = sz.y * 0.45
	add_child(cs)
	var b := MeshBuilder.new()
	var paint := StandardMaterial3D.new()
	paint.albedo_color = def.color
	paint.metallic = 0.45 if k == "sport" or k == "moto" else 0.1
	paint.roughness = 0.35 if k == "sport" or k == "moto" else 0.75
	paint.clearcoat_enabled = k == "sport"
	var dark := StandardMaterial3D.new()
	dark.albedo_color = Color(0.05, 0.05, 0.06)
	dark.roughness = 0.6
	var glass := StandardMaterial3D.new()
	glass.albedo_color = Color(0.05, 0.07, 0.1)
	glass.metallic = 0.8
	glass.roughness = 0.05
	var glow := StandardMaterial3D.new()
	glow.albedo_color = Color(0.7, 0.4, 1)
	glow.emission_enabled = true
	glow.emission = Color(0.65, 0.35, 1)
	glow.emission_energy_multiplier = 3
	var lamp := StandardMaterial3D.new()
	lamp.albedo_color = Color(1, 0.95, 0.8)
	lamp.emission_enabled = true
	lamp.emission = Color(1, 0.95, 0.8)
	lamp.emission_energy_multiplier = 4
	var tail := StandardMaterial3D.new()
	tail.albedo_color = Color(0.9, 0.1, 0.15)
	tail.emission_enabled = true
	tail.emission = Color(1, 0.1, 0.15)
	tail.emission_energy_multiplier = 2
	var canvas := StandardMaterial3D.new()
	canvas.albedo_color = Color(0.27, 0.29, 0.2)
	canvas.roughness = 0.95
	b.tile = 2.0
	var y0: float = def.wheel * 0.9
	match k:
		"moto":
			b.box_at(Vector3(0, y0 + 0.25, 0), Vector3(0.3, 0.35, 1.3), "paint", paint, false)
			b.box_at(Vector3(0, y0 + 0.45, 0.25), Vector3(0.28, 0.12, 0.7), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.55, -0.6), Vector3(0.6, 0.06, 0.06), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.3, -0.78), Vector3(0.12, 0.12, 0.05), "lamp", lamp, false)
			b.box_at(Vector3(0.16, y0 + 0.25, 0), Vector3(0.02, 0.05, 1.1), "glow", glow, false)
		_:
			var cab_h: float = sz.y * (0.42 if k == "sport" else 0.5)
			var belt: float = y0 + sz.y * 0.5
			b.box_at(Vector3(0, y0 + sz.y * 0.22, 0), Vector3(sz.x, sz.y * 0.44, sz.z), "paint", paint, false)
			b.box_at(Vector3(0, belt - 0.03, 0), Vector3(sz.x * 0.97, 0.06, sz.z * 0.985), "paint", paint, false)
			var cz: float = -0.15 if k != "truck" else -sz.z * 0.31
			var cl: float = sz.z * (0.42 if k == "sport" else (0.5 if k != "truck" else 0.28))
			if k == "rhino":
				cl = sz.z * 0.8
				cz = 0.2
			b.box_at(Vector3(0, belt + cab_h / 2, cz), Vector3(sz.x * 0.86, cab_h, cl), "paint", paint, false)
			var rake: float = 0.75 if k == "sport" else (0.45 if k != "truck" and k != "rhino" else 0.12)
			var ws_len: float = cab_h / cos(rake)
			b.box(Transform3D(Basis(Vector3.RIGHT, -rake), Vector3(0, belt + cab_h / 2, cz - cl / 2 - sin(rake) * ws_len / 2 + 0.02)), Vector3(sz.x * 0.84, ws_len, 0.05), "glass", glass, false)
			b.box(Transform3D(Basis(Vector3.RIGHT, -rake), Vector3(0, belt + cab_h / 2, cz - cl / 2 - sin(rake) * ws_len / 2 - 0.01)), Vector3(sz.x * 0.86, ws_len * 1.02, 0.03), "paint", paint, false)
			if k != "truck":
				b.box(Transform3D(Basis(Vector3.RIGHT, rake * 0.8), Vector3(0, belt + cab_h / 2, cz + cl / 2 + sin(rake * 0.8) * ws_len / 2 - 0.02)), Vector3(sz.x * 0.84, ws_len, 0.05), "glass", glass, false)
			for sd in [-1.0, 1.0]:
				b.box_at(Vector3(sd * (sz.x * 0.43 + 0.01), belt + cab_h * 0.52, cz), Vector3(0.03, cab_h * 0.62, cl * 0.86), "glass", glass, false)
				b.box_at(Vector3(sd * (sz.x * 0.5 + 0.08), belt + 0.08, cz - cl / 2 + 0.1), Vector3(0.16, 0.1, 0.06), "dark", dark, false)
				b.box_at(Vector3(sd * sz.x * 0.34, y0 + sz.y * 0.32, -sz.z / 2 - 0.01), Vector3(0.38, 0.12, 0.04), "lamp", lamp, false)
				b.box_at(Vector3(sd * sz.x * 0.36, y0 + sz.y * 0.34, sz.z / 2 + 0.01), Vector3(0.32, 0.1, 0.04), "tail", tail, false)
				b.box_at(Vector3(sd * (sz.x / 2 + 0.01), y0 + sz.y * 0.16, 0), Vector3(0.03, 0.035, sz.z * 0.7), "glow", glow, false)
				for wzz in [-1.0, 1.0]:
					var az: float = wzz * (sz.z / 2 - def.wheel - 0.15)
					b.box_at(Vector3(sd * (sz.x / 2 + 0.02), y0 + def.wheel * 0.75, az), Vector3(0.08, 0.1, def.wheel * 2.5), "dark", dark, false)
			b.box_at(Vector3(0, y0 + sz.y * 0.3, -sz.z / 2 - 0.015), Vector3(sz.x * 0.4, sz.y * 0.16, 0.03), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.12, -sz.z / 2 - 0.06), Vector3(sz.x * 0.98, 0.22, 0.16), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.12, sz.z / 2 + 0.06), Vector3(sz.x * 0.98, 0.22, 0.16), "dark", dark, false)
			b.box_at(Vector3(0, y0 - 0.02, 0), Vector3(sz.x * 0.9, 0.1, sz.z * 0.9), "dark", dark, false)
			match k:
				"sport":
					b.box_at(Vector3(0, belt + 0.28, sz.z / 2 - 0.2), Vector3(sz.x * 0.9, 0.04, 0.3), "dark", dark, false)
					for sd in [-1.0, 1.0]:
						b.box_at(Vector3(sd * sz.x * 0.38, belt + 0.13, sz.z / 2 - 0.2), Vector3(0.05, 0.26, 0.08), "dark", dark, false)
				"suv":
					b.box_at(Vector3(0, belt + cab_h + 0.06, cz), Vector3(sz.x * 0.75, 0.05, cl * 0.8), "dark", dark, false)
					b.box_at(Vector3(0, y0 + sz.y * 0.4, sz.z / 2 + 0.2), Vector3(0.6, 0.6, 0.25), "dark", dark, false)
				"truck":
					b.box_at(Vector3(0, belt + sz.y * 0.42, sz.z * 0.17), Vector3(sz.x, sz.y * 0.95, sz.z * 0.6), "canvas", canvas, false)
					for r in 4:
						b.box_at(Vector3(0, belt + sz.y * 0.9, sz.z * 0.17 - sz.z * 0.27 + r * sz.z * 0.18), Vector3(sz.x * 1.02, 0.06, 0.06), "dark", dark, false)
				"rhino":
					b.box_at(Vector3(0, belt + cab_h + 0.22, 0.4), Vector3(1.1, 0.42, 1.3), "paint", paint, false)
					b.box_at(Vector3(0, belt + cab_h + 0.3, -0.7), Vector3(0.13, 0.13, 1.9), "dark", dark, false)
					for sd in [-1.0, 1.0]:
						b.box_at(Vector3(sd * (sz.x / 2 + 0.04), y0 + sz.y * 0.4, 0), Vector3(0.06, sz.y * 0.4, sz.z * 0.85), "paint", paint, false)
	b.commit(self, "Body", 700.0)
	# wheels: moto uses close pairs so it reads as two wheels but stays upright
	var wx := sz.x / 2 - 0.05 if k != "moto" else 0.14
	var wz: float = sz.z / 2 - def.wheel - 0.15
	for p in [Vector3(-wx, y0, -wz), Vector3(wx, y0, -wz), Vector3(-wx, y0, wz), Vector3(wx, y0, wz)]:
		var w := VehicleWheel3D.new()
		w.position = p
		w.wheel_radius = def.wheel
		w.suspension_travel = 0.25 if k != "rhino" else 0.35
		w.suspension_stiffness = 40.0 if k != "sport" else 60.0
		w.damping_compression = 0.9
		w.damping_relaxation = 1.4
		w.wheel_friction_slip = 2.6 if k != "moto" else 3.2
		w.wheel_roll_influence = 0.12 if k != "moto" else 0.02
		w.use_as_steering = p.z < 0
		w.use_as_traction = p.z > 0 or k in ["suv", "rhino"]
		var wm := MeshInstance3D.new()
		var cyl := CylinderMesh.new()
		cyl.top_radius = def.wheel
		cyl.bottom_radius = def.wheel
		cyl.height = 0.32 if k != "moto" else 0.14
		cyl.radial_segments = 14
		wm.mesh = cyl
		wm.rotation.z = PI / 2
		wm.material_override = dark
		if k == "moto" and p.x > 0:
			wm.visible = false
		w.add_child(wm)
		add_child(w)
	seat = Marker3D.new()
	seat.position = Vector3(-sz.x * 0.22 if k != "moto" else 0.0, y0 + 0.2, -0.1 if k != "truck" else -sz.z * 0.3)
	add_child(seat)
	engine_snd = AudioStreamPlayer3D.new()
	engine_snd.stream = load("res://assets/sfx/engine.wav")
	engine_snd.bus = "SFX"
	engine_snd.unit_size = 8
	engine_snd.max_distance = 120
	add_child(engine_snd)

func display_name() -> String:
	return Game.L(def.ar, def.en)

func enter(s: Soldier) -> bool:
	if driver or dead:
		return false
	driver = s
	s.vehicle = self
	s.state = Soldier.S.VEHICLE
	s.col.disabled = true
	s.velocity = Vector3.ZERO
	s.in_stance = 1
	if s.gun:
		s.gun.visible = false
	engine_snd.play()
	sleeping = false
	return true

func eject(s: Soldier) -> void:
	if driver != s:
		return
	driver = null
	s.vehicle = null
	if s.state != Soldier.S.DEAD:
		s.state = Soldier.S.GROUND
		s.in_stance = 0
	s.col.disabled = false
	var side: Vector3 = global_basis * Vector3.LEFT * (def.size.x / 2 + 1.0)
	s.global_position = global_position + side + Vector3.UP * 0.5
	s.visual.rotation = Vector3(0, s.visual.rotation.y, 0)
	if s.gun:
		s.gun.visible = true
	engine_snd.stop()
	in_throttle = 0
	in_steer = 0

func _physics_process(delta: float) -> void:
	if dead:
		return
	var spd := linear_velocity.length()
	if driver:
		var top: float = def.top
		var fwd_speed := -(global_basis.z).dot(linear_velocity)
		var thr := in_throttle
		if thr < 0 and fwd_speed > 2:
			brake = 40.0
			engine_force = 0
		else:
			brake = 30.0 if in_brake else 0.0
			engine_force = thr * def.engine * (1.0 if absf(fwd_speed) < top else 0.0) * (0.5 if thr < 0 else 1.0)
		# Godot's engine_force pushes +Z; our front is -Z
		engine_force = -engine_force
		var max_steer := lerpf(0.55, 0.16, clampf(spd / top, 0, 1))
		steering = move_toward(steering, -in_steer * max_steer, delta * 2.5)
		driver.global_position = seat.global_position
		driver.yaw = rotation.y
		driver.visual.global_rotation = Vector3(global_rotation.x, global_rotation.y, global_rotation.z)
		engine_snd.pitch_scale = 0.7 + clampf(spd / top, 0, 1) * 1.1
		# keep upright (arcade): bikes and flipped cars recover
		var up := global_basis.y
		if up.y < 0.6 or kind == "moto":
			var axis := up.cross(Vector3.UP)
			apply_torque(axis * mass * (40.0 if kind == "moto" else 18.0))
	else:
		engine_force = 0
		brake = 8.0
		steering = 0
	if global_position.y < -2.0 and driver:
		# drove into the sea: engine floods
		take_damage(delta * 200.0, null)

func take_damage(a: float, from: Soldier) -> void:
	if dead:
		return
	hp -= a
	if driver and from:
		driver.take_damage(a * 0.15, from, "vehicle")
	if hp <= 0:
		explode(from)

func explode(from: Soldier) -> void:
	dead = true
	var d := driver
	if d:
		eject(d)
		d.take_damage(200, from, "explosion")
	if battle:
		battle.explosion(global_position + Vector3.UP, 7.0, 120.0, from)
	for mi in find_children("*", "MeshInstance3D", true, false):
		var m := StandardMaterial3D.new()
		m.albedo_color = Color(0.06, 0.05, 0.05)
		m.roughness = 1
		(mi as MeshInstance3D).material_override = m
	engine_snd.stop()
