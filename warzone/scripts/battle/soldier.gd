class_name Soldier
extends CharacterBody3D
## One fighter (player or bot): movement states, animation + procedural pose,
## weapons, health/armour, damage and death. Input is written by the owner
## (PlayerCtl for the player, BotAI for bots) into the `in_*` fields.

signal died(victim: Soldier, killer: Soldier, weapon: String, headshot: bool)
signal damaged(amount: float, from: Soldier)
signal fired(s: Soldier)

enum S { PLANE, FALL, CHUTE, GROUND, VEHICLE, DEAD }
## On-foot movement / action state (only meaningful while state == S.GROUND).
## Exactly one is active; animation, pose and speed are chosen from it.
enum Move { IDLE, WALK, RUN, JUMP, AIM, SHOOT, RELOAD, FALL }
const MOVE_NAMES := ["Idle", "Walk", "Run", "Jump", "Aim", "Shoot", "Reload", "Fall"]
signal move_state_changed(old_state: int, new_state: int)

const WALK := 4.7           # jog, like a real run (PUBG: 4.7 m/s)
const RUN := 6.3            # sprint (PUBG: 6.3 m/s)
const CROUCH := 3.4         # crouch run (3.4 m/s)
const PRONE := 1.2          # crawl (1.2 m/s)
const AIM := 2.6            # walking while aiming down sights
const GRAVITY := 22.0
const ACCEL := 22.0          # m/s² when speeding up on the ground
const DECEL := 30.0          # m/s² braking (damping) when input stops or reverses
const AIR_ACCEL := 5.0       # limited steering in the air
const COYOTE := 0.12         # can still jump this long after walking off a ledge
const JUMP_BUFFER := 0.15    # a jump pressed this early before landing still fires
const JUMP := 6.0           # ~0.8 m hop, enough for low walls
const FALL_SPEED := 52.0
const CHUTE_SPEED := 6.5

var is_player := false
var team := 0
var display_name := ""
var state := S.GROUND
var hp := 100.0
var armor := 0.0
var kills := 0
var damage_done := 0.0
var battle: Node

# input (written by controller)
var in_move := Vector2.ZERO      # x right, y forward  (-1..1)
var in_sprint := false
var in_fire := false
var in_aim := false
var in_jump := false
var in_stance := 0               # 0 stand, 1 crouch, 2 prone
var yaw := 0.0
var pitch := 0.0

# weapons: two slots
var slots: Array = ["", ""]
var ammo: Array = [0, 0]         # in magazine
var reserve := {"ar": 0, "smg": 0, "sg": 0, "dmr": 0}
var cur := 0
var heals := 0
# gear (PUBG-style levels 0..3): helmet protects the head, vest the body,
# backpack raises how much ammo / meds / grenades you can carry
var helmet_lv := 0
var vest_lv := 0
var bag_lv := 0
var helmet_hp := 0.0
var grenades := 0
var lean := 0                 # -1 left, 0 none, 1 right (peek)
var lean_amt := 0.0           # smoothed -1..1
const GEAR_CUT := [0.0, 0.3, 0.4, 0.55]      # damage reduction per level
const GEAR_HP := [0.0, 80.0, 150.0, 230.0]   # durability per level
const BAG_HEALS := [3, 5, 7, 10]
const BAG_NADES := [2, 3, 4, 6]
var reloading := 0.0
var _cool := 0.0
var _spread_bloom := 0.0
var recoil_kick := 0.0

var vehicle: Node = null
var seat := -1                 # seat index while in a vehicle (0 = driver)
var visual: Node3D
var model: Node3D
var skel: Skeleton3D
var anim: AnimationPlayer
var pose: SoldierPose
var aim_pivot: Node3D
var gun: Node3D
var chute: Node3D
var flash: OmniLight3D
var col: CollisionShape3D
var body_mat: ShaderMaterial
var _anim_name := ""
var _land_t := 0.0
var _foot_t := 0.0
var lod_far := false
var hide_head := false
var move_state := Move.IDLE
var move_time := 0.0          # seconds in the current move state
var _air_t := 0.0
var _jump_buf := 0.0
var _shot_t := 9.0            # time since the last shot (SHOOT lasts a moment)
var _kick := 0.0              # visual gun kick-back   # first-person camera: the head bone is collapsed

var motor: PlayerController   # ground movement: steps, ledges, slopes, landings

func _init() -> void:
	motor = PlayerController.new(self, 0.34)
	motor.landed.connect(_on_motor_landed)
	collision_layer = 2
	collision_mask = 1 | 2 | 4

func setup(look: Dictionary) -> void:
	col = CollisionShape3D.new()
	var cap := CapsuleShape3D.new()
	cap.radius = 0.34
	cap.height = 1.8
	col.shape = cap
	col.position.y = 0.9
	add_child(col)
	visual = Node3D.new()
	visual.name = "Visual"
	add_child(visual)
	# the model comes from the registry, so mods can add characters
	model = Registry.instantiate_character(Registry.character_for(look), true)
	visual.add_child(model)
	skel = model.find_child("*", true, false) as Skeleton3D
	for n in model.find_children("*", "Skeleton3D", true, false):
		skel = n
	anim = model.find_child("AnimationPlayer", true, false)
	if anim:
		for n in ["Idle", "Walk", "Run"]:
			if anim.has_animation(n):
				anim.get_animation(n).loop_mode = Animation.LOOP_LINEAR
	_play("Idle")
	_apply_look(look)
	aim_pivot = Node3D.new()
	aim_pivot.position = Vector3(0.05, 1.38, 0)
	visual.add_child(aim_pivot)
	flash = OmniLight3D.new()
	flash.light_color = Color(1.0, 0.72, 0.38)
	flash.light_energy = 0.0
	flash.omni_range = 4
	aim_pivot.add_child(flash)
	pose = SoldierPose.new()
	pose.soldier = self
	skel.add_child(pose)
	chute = _build_chute()
	chute.visible = false
	visual.add_child(chute)

func _apply_look(look: Dictionary) -> void:
	if model.has_meta("human"):
		# real people keep their own clothes and skin
		for mi in model.find_children("*", "MeshInstance3D", true, false):
			(mi as MeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		return
	var o: Dictionary = Game.outfit3d(str(look.get("outfit3d", "desert")))
	for mi in model.find_children("*", "MeshInstance3D", true, false):
		var m: MeshInstance3D = mi
		m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		if m.name.contains("visor"):
			var vm := StandardMaterial3D.new()
			var v: Dictionary = Game.visor(str(look.get("visor", "purple")))
			vm.albedo_color = v.col.darkened(0.6)
			vm.metallic = 0.9
			vm.roughness = 0.15
			vm.emission_enabled = true
			vm.emission = v.col
			vm.emission_energy_multiplier = 0.8
			m.material_override = vm
			continue
		var src := m.mesh.surface_get_material(0) as BaseMaterial3D
		body_mat = ShaderMaterial.new()
		body_mat.shader = _body_shader()
		if src:
			body_mat.set_shader_parameter("albedo_tex", src.albedo_texture)
			if src.normal_enabled and src.normal_texture:
				body_mat.set_shader_parameter("normal_tex", src.normal_texture)
				body_mat.set_shader_parameter("has_normal", true)
		body_mat.set_shader_parameter("amount", o.get("amount", 1.0))
		for k in ["c_dark", "c_mid", "c_light", "c_accent", "camo_a", "camo_b"]:
			if o.has(k):
				body_mat.set_shader_parameter(k, o[k])
		body_mat.set_shader_parameter("camo", o.get("camo", 0.0))
		body_mat.set_shader_parameter("rough", o.get("rough", 0.75))
		m.material_override = body_mat
	if str(look.get("gender", "m")) == "f":
		model.scale = Vector3(0.92, 0.96, 0.92)

static var _shader: Shader
static func _body_shader() -> Shader:
	if _shader == null:
		_shader = Shader.new()
		var cv := load("res://scripts/char_view.gd")
		_shader.code = cv.BODY_SHADER
	return _shader

func _build_chute() -> Node3D:
	var n := Node3D.new()
	var canopy := MeshInstance3D.new()
	var sm := SphereMesh.new()
	sm.radius = 3.6
	sm.height = 2.4
	sm.is_hemisphere = true
	sm.radial_segments = 16
	sm.rings = 6
	canopy.mesh = sm
	var m := StandardMaterial3D.new()
	m.albedo_color = Color(0.12, 0.62, 0.57)
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	m.roughness = 0.7
	canopy.material_override = m
	canopy.position.y = 5.6
	canopy.scale = Vector3(1, 0.7, 0.75)
	n.add_child(canopy)
	var stripe := MeshInstance3D.new()
	var bm := BoxMesh.new()
	bm.size = Vector3(0.25, 0.05, 5.2)
	stripe.mesh = bm
	stripe.position.y = 7.05
	var gm := StandardMaterial3D.new()
	gm.albedo_color = Color(0.6, 1.0, 0.96)
	gm.emission_enabled = true
	gm.emission = Color(0.3, 1.0, 0.93)
	stripe.material_override = gm
	n.add_child(stripe)
	for p in [Vector3(-2.4, 5.5, -1.2), Vector3(2.4, 5.5, -1.2), Vector3(-2.4, 5.5, 1.2), Vector3(2.4, 5.5, 1.2)]:
		var line := MeshInstance3D.new()
		var lm := CylinderMesh.new()
		lm.top_radius = 0.01
		lm.bottom_radius = 0.01
		lm.height = 1.0
		line.mesh = lm
		var from := Vector3(0, 1.6, 0)
		var dir: Vector3 = p - from
		line.position = from + dir / 2
		line.scale.y = dir.length()
		line.basis = Basis(Quaternion(Vector3.UP, dir.normalized())).scaled(Vector3(1, dir.length(), 1))
		n.add_child(line)
	return n

# ---------------------------------------------------------------- weapons
func weapon_id() -> String:
	return slots[cur]

func wdef() -> Dictionary:
	return Weapons.DEFS.get(slots[cur], {})

func give_weapon(id: String) -> void:
	var slot := 0 if slots[0] == "" else (1 if slots[1] == "" else cur)
	slots[slot] = id
	ammo[slot] = Weapons.DEFS[id].mag
	reserve[Weapons.DEFS[id].kind] = maxi(reserve[Weapons.DEFS[id].kind], Weapons.DEFS[id].mag * 2)
	if slots[cur] == "" or slot == cur:
		equip(slot)

func equip(slot: int) -> void:
	if slots[slot] == "":
		return
	cur = slot
	reloading = 0.0
	if gun:
		gun.queue_free()
	gun = Weapons.build(slots[slot])
	gun.position = Vector3(0.16, -0.12, -0.32)
	aim_pivot.add_child(gun)
	if lod_far:
		gun.visible = visual.visible

func reload() -> void:
	var d := wdef()
	if d.is_empty() or reloading > 0 or ammo[cur] >= d.mag or reserve[d.kind] <= 0:
		return
	reloading = d.reload
	if battle:
		battle.sound3d("reload", global_position, -4.0)

## Picks up gear; returns false if what you wear is already as good.
func equip_gear(kind: String, lv: int) -> bool:
	match kind:
		"helmet":
			if lv < helmet_lv or (lv == helmet_lv and helmet_hp >= GEAR_HP[lv] * 0.6):
				return false
			helmet_lv = lv
			helmet_hp = GEAR_HP[lv]
		"vest":
			if lv < vest_lv or (lv == vest_lv and armor >= GEAR_HP[lv] * 0.6):
				return false
			vest_lv = lv
			armor = GEAR_HP[lv]
		"bag":
			if lv <= bag_lv:
				return false
			bag_lv = lv
	return true

func max_heals() -> int:
	return BAG_HEALS[bag_lv]

func max_nades() -> int:
	return BAG_NADES[bag_lv]

func heal() -> bool:
	if heals <= 0 or hp >= 100:
		return false
	heals -= 1
	hp = minf(100.0, hp + 60.0)
	return true

## Aim origin and direction. The player uses the camera; bots use their head.
func aim_ray() -> Array:
	var cam: Camera3D = battle.camera if is_player and battle else null
	if cam and (state == S.GROUND or can_shoot_from_vehicle()):
		var c := cam.global_position
		var f := -cam.global_basis.z
		# start the ray in front of the character so it does not hit cover behind us
		var t := maxf(0.0, (global_position + Vector3.UP * 1.4 - c).dot(f))
		return [c + f * t, f]
	var o := global_position + Vector3(0, 1.5, 0)
	var dir := Basis.from_euler(Vector3(pitch, yaw, 0)) * Vector3.FORWARD
	return [o, dir]

func _try_fire(delta: float) -> void:
	_shot_t += delta
	_cool -= delta
	_spread_bloom = maxf(0.0, _spread_bloom - delta * 4.0)
	recoil_kick = move_toward(recoil_kick, 0.0, delta * 6.0)
	if reloading > 0:
		reloading -= delta
		if reloading <= 0:
			var d := wdef()
			var need: int = d.mag - ammo[cur]
			var take: int = mini(need, reserve[d.kind])
			reserve[d.kind] -= take
			ammo[cur] += take
		return
	if not in_fire or _cool > 0 or slots[cur] == "" or not (state == S.GROUND or can_shoot_from_vehicle()):
		return
	if move_state == Move.RUN and Vector2(velocity.x, velocity.z).length() > WALK + 0.5:
		return  # weapon is lowered while sprinting; firing first slows you to a walk
	var d := wdef()
	if ammo[cur] <= 0:
		if Game.settings.get("auto_switch", true) and slots[1 - cur] != "" and ammo[1 - cur] > 0:
			equip(1 - cur)
		else:
			reload()
		return
	ammo[cur] -= 1
	_cool = 60.0 / d.rpm
	var ray := aim_ray()
	var spread: float = d.spread * (0.45 if in_aim else 1.0) * (1.6 if velocity.length() > 3 else 1.0) * (0.75 if in_stance > 0 else 1.0) + _spread_bloom
	_spread_bloom = minf(_spread_bloom + d.recoil * 0.25, 3.0)
	recoil_kick += d.recoil
	_shot_t = 0.0
	_kick = minf(0.08, _kick + 0.025 * d.recoil)
	for p in d.pellets:
		var dir: Vector3 = ray[1]
		var r := deg_to_rad(spread) * sqrt(randf())
		var a := randf() * TAU
		var side := dir.cross(Vector3.UP).normalized()
		var up := side.cross(dir).normalized()
		dir = (dir + (side * cos(a) + up * sin(a)) * tan(r)).normalized()
		battle.hitscan(self, ray[0], dir, d)
	# the flash lights the world at the muzzle, not the shooter's face
	if gun and gun.has_node("Muzzle"):
		flash.global_position = (gun.get_node("Muzzle") as Node3D).global_position + aim_pivot.global_basis.z * -0.15
	flash.light_energy = 1.6
	get_tree().create_timer(0.05).timeout.connect(func(): if is_instance_valid(flash): flash.light_energy = 0.0)
	fired.emit(self)

func muzzle_pos() -> Vector3:
	if gun and gun.has_node("Muzzle"):
		return (gun.get_node("Muzzle") as Node3D).global_position
	return global_position + Vector3(0, 1.4, 0)

# ---------------------------------------------------------------- damage
func take_damage(amount: float, from: Soldier, weapon := "", headshot := false) -> void:
	if state == S.DEAD:
		return
	var a := amount
	if headshot and helmet_lv > 0 and helmet_hp > 0:
		var cut: float = a * GEAR_CUT[helmet_lv]
		helmet_hp = maxf(0.0, helmet_hp - a * 0.6)
		a -= cut
		if helmet_hp <= 0:
			helmet_lv = 0
	elif not headshot and armor > 0:
		var lv := maxi(vest_lv, 1)
		var absorbed: float = minf(armor, a * float(GEAR_CUT[lv]))
		armor = maxf(0.0, armor - a * 0.6)
		a -= absorbed
		if armor <= 0:
			vest_lv = 0
	hp -= a
	damaged.emit(a, from)
	if from and from != self:
		from.damage_done += a
	if hp <= 0:
		hp = 0
		die(from, weapon, headshot)

func die(killer: Soldier, weapon := "", headshot := false) -> void:
	if state == S.DEAD:
		return
	if vehicle and vehicle.has_method("eject"):
		vehicle.eject(self)
	state = S.DEAD
	if killer and killer != self:
		killer.kills += 1
	in_fire = false
	col.set_deferred("disabled", true)
	anim.pause()
	var tw := create_tween()
	tw.tween_property(visual, "rotation:x", -PI / 2 * 0.98, 0.55).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tw.parallel().tween_property(visual, "position:y", 0.25, 0.55)
	died.emit(self, killer, weapon, headshot)

# ---------------------------------------------------------------- physics
## Passengers (any seat but the driver's) can shoot out of the window.
func can_shoot_from_vehicle() -> bool:
	return state == S.VEHICLE and seat > 0 and vehicle != null

func _physics_process(delta: float) -> void:
	if state == S.VEHICLE:
		if can_shoot_from_vehicle():
			_try_fire(delta)
		return
	if state == S.DEAD or state == S.PLANE:
		return
	if lod_far and not is_player:
		_far_move(delta)
		return
	match state:
		S.FALL:
			_fall(delta)
		S.CHUTE:
			_chute(delta)
		S.GROUND:
			_ground(delta)
	_try_fire(delta)

func _basis_yaw() -> Basis:
	return Basis(Vector3.UP, yaw)

func _ground(delta: float) -> void:
	var speed := WALK
	if in_sprint and in_move.y > 0.5 and not in_aim and not in_fire and reloading <= 0.0 and in_stance == 0:
		speed = RUN
	if in_stance == 1:
		speed = CROUCH
	elif in_stance == 2:
		speed = PRONE
	if in_aim:
		speed = minf(speed, AIM)
	speed *= motor.speed_factor()
	var mv := _basis_yaw() * Vector3(in_move.x, 0, -in_move.y)
	if mv.length() > 1:
		mv = mv.normalized()
	var target := mv * speed
	var hv := Vector3(velocity.x, 0, velocity.z)
	var on_floor := is_on_floor()
	_air_t = 0.0 if on_floor else _air_t + delta
	# accelerate toward the input; brake harder when stopping or reversing
	var rate := AIR_ACCEL
	if on_floor or _air_t < COYOTE:
		rate = ACCEL if target.length() > 0.1 and hv.dot(target) >= 0.0 else DECEL
	hv = hv.move_toward(target, rate * delta)
	velocity.x = hv.x
	velocity.z = hv.z
	if in_jump:
		_jump_buf = JUMP_BUFFER
		in_jump = false
	_jump_buf = maxf(0.0, _jump_buf - delta)
	if _jump_buf > 0.0 and (on_floor or _air_t < COYOTE) and velocity.y <= 0.5:
		if in_stance == 0:
			velocity.y = JUMP
			_air_t = COYOTE   # no double jump from coyote time
		else:
			in_stance = 0      # jump from crouch / prone stands up first
		_jump_buf = 0.0
	if not on_floor:
		velocity.y -= GRAVITY * delta
	# crouched or aiming soldiers don't walk off high ledges
	motor.move(delta, mv, in_stance == 1 or in_aim, lod_far)
	# water: soldiers wade, they can't go under the sea
	if global_position.y < -0.9:
		global_position.y = -0.9
		velocity.y = maxf(velocity.y, 0)
	visual.rotation.y = lerp_angle(visual.rotation.y, yaw, minf(1.0, delta * 14.0))
	# prone: the whole body lies forward around the capsule centre
	var prone := in_stance == 2
	visual.rotation.x = lerpf(visual.rotation.x, -1.42 if prone else 0.0, minf(1.0, delta * 7.0))
	var lie := clampf(-visual.rotation.x / 1.42, 0.0, 1.0)
	var cap := col.shape as CapsuleShape3D
	var ch: float = [1.8, 1.3, 0.8][in_stance]
	if absf(cap.height - ch) > 0.01:
		cap.height = ch
		col.position.y = ch / 2.0
	visual.position = Basis(Vector3.UP, visual.rotation.y) * Vector3(0, 0.13 * lie, 0.9 * lie) + Vector3(0, motor.visual_dy, 0)
	aim_pivot.rotation.x = pitch + recoil_kick * 0.02 - visual.rotation.x
	aim_pivot.position.y = lerpf(1.38 - (0.42 if in_stance == 1 else 0.0), 1.3, lie)
	# peek: sprinting or going prone cancels the lean
	if speed == RUN or in_stance == 2:
		lean = 0
	lean_amt = move_toward(lean_amt, float(lean), delta * 5.0)
	_update_move_state(delta)
	if gun:
		var gp := Vector3(0.16, -0.12, -0.32)
		var gr := Vector3.ZERO
		match move_state:
			Move.AIM, Move.SHOOT:
				gp = Vector3(-0.05, 0.12, -0.34) if in_aim else gp
			Move.RELOAD:
				# gun tilted and lowered while the left hand swaps the magazine
				gp = Vector3(0.08, -0.17, -0.3)
				gr = Vector3(-0.2, 0.0, 0.4)
			Move.RUN:
				gp = Vector3(0.12, -0.2, -0.22)
				gr = Vector3(-0.5, 0.45, 0.0)
		_kick = move_toward(_kick, 0.0, delta * 0.6)
		gun.position = gun.position.lerp(gp + Vector3(0, 0, _kick), minf(1.0, delta * 12.0))
		gun.rotation = gun.rotation.lerp(gr, minf(1.0, delta * 10.0))
	_animate(Vector2(velocity.x, velocity.z).length(), delta)

## Climb small ledges (kerbs, steps, building foundations) that a capsule would stop at.
## Hard landings shake the player's camera a little.
func _on_motor_landed(impact: float) -> void:
	if impact > PlayerController.HARD_LAND and is_player and battle and battle.has_method("shake"):
		battle.shake(clampf((impact - PlayerController.HARD_LAND) * 0.08, 0.15, 0.6))

func _fall(delta: float) -> void:
	# skydive: forward input glides, pitch controls dive angle
	var fwd := _basis_yaw() * Vector3.FORWARD
	var right := _basis_yaw() * Vector3.RIGHT
	var glide := clampf(in_move.y, -0.3, 1.0)
	var down := lerpf(FALL_SPEED * 0.75, FALL_SPEED * 1.15, maxf(0.0, -pitch) / 1.2)
	var target := fwd * glide * 34.0 + right * in_move.x * 14.0 + Vector3.DOWN * down
	velocity = velocity.lerp(target, minf(1.0, delta * 1.5))
	move_and_slide()
	visual.rotation.y = lerp_angle(visual.rotation.y, yaw, delta * 4)
	visual.rotation.x = lerpf(visual.rotation.x, -1.25 - glide * 0.25, delta * 3)
	var agl := global_position.y - World.height(global_position.x, global_position.z)
	var auto: bool = Game.settings.get("para_auto_open", true)
	if (auto and agl < 160.0) or agl < 70.0:
		open_chute()
	if is_on_floor():
		_landed()
	_animate(0.0, delta)

func open_chute() -> void:
	if state != S.FALL:
		return
	state = S.CHUTE
	chute.visible = true
	chute.scale = Vector3(0.1, 0.1, 0.1)
	create_tween().tween_property(chute, "scale", Vector3.ONE, 0.6).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	velocity.y = -12.0
	if battle:
		battle.sound3d("chute", global_position, 0.0)

func _chute(delta: float) -> void:
	var fwd := _basis_yaw() * Vector3.FORWARD
	var right := _basis_yaw() * Vector3.RIGHT
	var target := fwd * (6.0 + in_move.y * 9.0) + right * in_move.x * 6.0 + Vector3.DOWN * (CHUTE_SPEED + maxf(0.0, in_move.y) * 2.0)
	velocity = velocity.lerp(target, minf(1.0, delta * 2.0))
	move_and_slide()
	visual.rotation.y = lerp_angle(visual.rotation.y, yaw, delta * 3)
	visual.rotation.x = lerpf(visual.rotation.x, 0.0, delta * 4)
	visual.rotation.z = lerpf(visual.rotation.z, -in_move.x * 0.25, delta * 3)
	if is_on_floor() or global_position.y < 0.5:
		_landed()
	_animate(0.0, delta)

func _landed() -> void:
	state = S.GROUND
	chute.visible = false
	visual.rotation = Vector3(0, visual.rotation.y, 0)
	velocity = Vector3(velocity.x * 0.3, 0, velocity.z * 0.3)
	_land_t = 0.45
	if battle:
		battle.on_landed(self)

## Cheap movement for bots far from the player: no physics, glued to terrain.
func _far_move(delta: float) -> void:
	if state == S.FALL or state == S.CHUTE:
		var vy := -FALL_SPEED if state == S.FALL else -CHUTE_SPEED
		var fwd := _basis_yaw() * Vector3.FORWARD
		global_position += (fwd * in_move.y * (30.0 if state == S.FALL else 12.0) + Vector3(0, vy, 0)) * delta
		var agl := global_position.y - maxf(World.height(global_position.x, global_position.z), -0.9)
		if state == S.FALL and agl < 150:
			state = S.CHUTE
		if agl < 0.5:
			global_position.y = maxf(World.height(global_position.x, global_position.z), -0.9)
			_landed()
		return
	var mv := _basis_yaw() * Vector3(in_move.x, 0, -in_move.y)
	global_position += mv * (RUN if in_sprint else WALK) * delta
	global_position.y = maxf(World.height(global_position.x, global_position.z), -0.9)
	velocity = mv * WALK

# ---------------------------------------------------------------- animation
## Picks the on-foot state from physics + intent. Priority: airborne > reload >
## shooting > aiming > run > walk > idle.
func _update_move_state(delta: float) -> void:
	var spd := Vector2(velocity.x, velocity.z).length()
	var ns := Move.IDLE
	if _air_t > 0.08 or (not is_on_floor() and velocity.y > 0.5):
		# rising / short hop = Jump; falling for a while = Fall
		ns = Move.FALL if velocity.y < -2.5 and _air_t > 0.25 else Move.JUMP
	elif reloading > 0.0:
		ns = Move.RELOAD
	elif _shot_t < 0.25 and slots[cur] != "":
		ns = Move.SHOOT
	elif in_aim and slots[cur] != "":
		ns = Move.AIM
	elif spd > WALK + 0.5:
		ns = Move.RUN
	elif spd > 0.35:
		ns = Move.WALK
	if ns != move_state:
		var old := move_state
		move_state = ns
		move_time = 0.0
		move_state_changed.emit(old, ns)
	else:
		move_time += delta

func _play(n: String, speed := 1.0) -> void:
	if anim == null:
		return
	if _anim_name != n:
		anim.play(n, 0.2)
		_anim_name = n
	anim.speed_scale = speed

func _animate(spd: float, delta: float) -> void:
	_land_t = maxf(0.0, _land_t - delta)
	if state == S.FALL or state == S.CHUTE:
		_play("Idle", 0.6)
	elif state == S.GROUND and (move_state == Move.JUMP or move_state == Move.FALL):
		_play("Idle", 0.3)          # legs are tucked by the pose layer
	elif spd < 0.35:
		_play("Idle")
	elif spd > WALK + 0.5:
		_play("Run", spd / RUN * 1.05)
	else:
		# legs keep walking while aiming / shooting / reloading
		_play("Walk", clampf(spd / 2.6, 0.5, 1.7))
	if state == S.GROUND and spd > 1.0 and is_on_floor():
		_foot_t -= delta * spd
		if _foot_t <= 0:
			_foot_t = 1.6
			if battle and (is_player or global_position.distance_to(battle.listener_pos()) < 40):
				battle.footstep(self)

func set_far(far: bool) -> void:
	if far == lod_far:
		return
	lod_far = far
	anim.active = not far
	pose.active = not far
	visual.visible = not far or state == S.CHUTE

# =====================================================================
## Procedural layer on top of the clips: rifle hold (two-bone IK to the gun),
## aim pitch through the spine, crouch/prone legs, parachute and skydive arms.
class SoldierPose extends SkeletonModifier3D:
	var soldier: Soldier
	var _b := {}
	var _crouch := 0.0
	var _pitch := 0.0

	func _bone(n: String) -> int:
		if not _b.has(n):
			var i := get_skeleton().find_bone("mixamorig_" + n)
			_b[n] = i if i >= 0 else get_skeleton().find_bone(n)
		return _b[n]

	func _process_modification() -> void:
		var sk := get_skeleton()
		if sk == null or soldier == null or soldier.state == Soldier.S.DEAD:
			return
		var dt := get_process_delta_time()
		var st := soldier.state
		var to_skel := sk.global_transform.affine_inverse()
		var unit := 1.0 / sk.global_transform.basis.get_scale().x
		var target_c := 0.0
		if st == Soldier.S.GROUND:
			target_c = [0.0, 0.42, 0.0][soldier.in_stance]
		_crouch = lerpf(_crouch, target_c, minf(1.0, dt * 10.0))
		_pitch = lerpf(_pitch, soldier.pitch, minf(1.0, dt * 16.0))
		# crouch / prone: lower hips, legs keep feet planted
		if _crouch > 0.01:
			var hips := _bone("Hips")
			var lf := [_bone("LeftUpLeg"), _bone("LeftLeg"), _bone("LeftFoot")]
			var rf := [_bone("RightUpLeg"), _bone("RightLeg"), _bone("RightFoot")]
			var foot_l := sk.get_bone_global_pose(lf[2]).origin
			var foot_r := sk.get_bone_global_pose(rf[2]).origin
			var hp := sk.get_bone_global_pose(hips)
			var fwd_s := to_skel.basis * (soldier.visual.global_basis * Vector3.FORWARD)
			var drop := _crouch * unit * (0.48 if _crouch < 0.6 else 0.62)
			hp.origin += (to_skel.basis * Vector3.DOWN).normalized() * drop
			if _crouch > 0.6:
				hp.basis = Basis((to_skel.basis * soldier.visual.global_basis * Vector3.RIGHT).normalized(), -0.35 * (_crouch - 0.42) / 0.43) * hp.basis
			sk.set_bone_global_pose(hips, hp)
			var knee := fwd_s.normalized() * unit
			_ik(sk, lf[0], lf[1], lf[2], foot_l + fwd_s.normalized() * unit * 0.12 * _crouch, sk.get_bone_global_pose(lf[1]).origin + knee)
			_ik(sk, rf[0], rf[1], rf[2], foot_r - fwd_s.normalized() * unit * 0.05 * _crouch, sk.get_bone_global_pose(rf[1]).origin + knee)
		# jump: knees come up while airborne
		if st == Soldier.S.GROUND and (soldier.move_state == Soldier.Move.JUMP or soldier.move_state == Soldier.Move.FALL):
			var up_j := (to_skel.basis * Vector3.UP).normalized()
			var fwd_j := (to_skel.basis * (soldier.visual.global_basis * Vector3.FORWARD)).normalized()
			var tuck := clampf(soldier.move_time * 6.0, 0.0, 1.0) * 0.32
			for leg in [["LeftUpLeg", "LeftLeg", "LeftFoot", 0.08], ["RightUpLeg", "RightLeg", "RightFoot", -0.06]]:
				var fp := sk.get_bone_global_pose(_bone(leg[2])).origin
				_ik(sk, _bone(leg[0]), _bone(leg[1]), _bone(leg[2]), fp + (up_j * tuck + fwd_j * float(leg[3])) * unit, sk.get_bone_global_pose(_bone(leg[1])).origin + fwd_j * unit)
		var right_s := (to_skel.basis * (soldier.visual.global_basis * Vector3.RIGHT)).normalized()
		var up_s := (to_skel.basis * Vector3.UP).normalized()
		if st == Soldier.S.CHUTE or st == Soldier.S.FALL:
			# arms: up to the risers (chute) or spread (skydive)
			var sh_l := sk.get_bone_global_pose(_bone("LeftArm")).origin
			var sh_r := sk.get_bone_global_pose(_bone("RightArm")).origin
			var lift := 0.55 if st == Soldier.S.CHUTE else 0.05
			var out := 0.25 if st == Soldier.S.CHUTE else 0.55
			_ik(sk, _bone("LeftArm"), _bone("LeftForeArm"), _bone("LeftHand"), sh_l + (up_s * lift - right_s * out) * unit, sh_l - right_s * unit * 0.3 - up_s * unit * 0.2)
			_ik(sk, _bone("RightArm"), _bone("RightForeArm"), _bone("RightHand"), sh_r + (up_s * lift + right_s * out) * unit, sh_r + right_s * unit * 0.3 - up_s * unit * 0.2)
			return
		if soldier.hide_head:
			var hb := _bone("Head")
			var hg := sk.get_bone_global_pose(hb)
			hg.basis = hg.basis * Basis.from_scale(Vector3.ONE * 0.001)
			sk.set_bone_global_pose(hb, hg)
		if soldier.gun == null or st != Soldier.S.GROUND:
			return
		# aim pitch through the spine (up to ~60%) + peek lean (roll around forward)
		var fwd_l := (to_skel.basis * (soldier.visual.global_basis * Vector3.FORWARD)).normalized()
		for n in ["Spine", "Spine1", "Spine2"]:
			var bi := _bone(n)
			var g := sk.get_bone_global_pose(bi)
			g.basis = Basis(fwd_l, -soldier.lean_amt * 0.24) * Basis(right_s, -_pitch * (0.25 if n != "Spine" else 0.0)) * g.basis
			sk.set_bone_global_pose(bi, g)
		# hands to the gun
		var grip := to_skel * (soldier.gun.get_node("Grip") as Node3D).global_position
		var fore := to_skel * (soldier.gun.get_node("Fore") as Node3D).global_position
		if soldier.move_state == Soldier.Move.RELOAD:
			# left hand goes to the magazine, pulls it down and pushes a new one in
			var mag := soldier.gun.global_transform * Vector3(0, -0.07 - 0.07 * absf(sin(soldier.move_time * 2.6)), -0.08)
			fore = to_skel * mag
		var down := -up_s * unit
		_ik(sk, _bone("RightArm"), _bone("RightForeArm"), _bone("RightHand"), grip, sk.get_bone_global_pose(_bone("RightForeArm")).origin + down * 0.5 + right_s * unit * 0.4)
		_ik(sk, _bone("LeftArm"), _bone("LeftForeArm"), _bone("LeftHand"), fore, sk.get_bone_global_pose(_bone("LeftForeArm")).origin + down * 0.6 - right_s * unit * 0.3)

	## Two-bone IK in skeleton space; rotates upper and lower bones only.
	func _ik(sk: Skeleton3D, upper: int, lower: int, end: int, target: Vector3, pole: Vector3) -> void:
		if upper < 0 or lower < 0 or end < 0:
			return
		var u := sk.get_bone_global_pose(upper)
		var l := sk.get_bone_global_pose(lower)
		var e := sk.get_bone_global_pose(end)
		var a := u.origin.distance_to(l.origin)
		var b := l.origin.distance_to(e.origin)
		var to_t := target - u.origin
		var d := clampf(to_t.length(), absf(a - b) + 0.001, a + b - 0.001)
		var dir := to_t.normalized()
		var cos_a := clampf((a * a + d * d - b * b) / (2 * a * d), -1.0, 1.0)
		var pv := pole - u.origin
		pv = (pv - dir * pv.dot(dir))
		if pv.length() < 0.0001:
			pv = dir.cross(Vector3.RIGHT)
		pv = pv.normalized()
		var elbow := u.origin + dir * a * cos_a + pv * a * sqrt(1.0 - cos_a * cos_a)
		var r1 := Quaternion((l.origin - u.origin).normalized(), (elbow - u.origin).normalized())
		u.basis = Basis(r1) * u.basis
		sk.set_bone_global_pose(upper, u)
		l = sk.get_bone_global_pose(lower)
		e = sk.get_bone_global_pose(end)
		var r2 := Quaternion((e.origin - l.origin).normalized(), (u.origin + dir * d - l.origin).normalized())
		l.basis = Basis(r2) * l.basis
		sk.set_bone_global_pose(lower, l)
