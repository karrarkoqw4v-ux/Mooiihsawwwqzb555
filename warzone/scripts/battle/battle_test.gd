extends Node
## Development only (`-- --battletest`): drives a real match by itself and saves
## screenshots of each stage to $BT_OUT. $BT_MODE = br | tdm | training.
## Not active in normal play.

var out := ""
var b: Battle

func _ready() -> void:
	out = OS.get_environment("BT_OUT")
	Game.profile = {"type": "guest", "id": "5419827630", "name": "صقر_العراق", "level": 72, "coins": 6320, "rank_pts": 5320, "tutorial_done": true, "persp": 0, "look": {"gender": "m", "face": 0, "outfit3d": "blackops", "visor": "purple"}}
	var q := OS.get_environment("BT_Q")
	if q != "":
		Game.settings["gfx_quality"] = int(q)
	var mode := OS.get_environment("BT_MODE")
	Game.match_cfg = {"mode": mode if mode != "" else "br", "team_size": 2, "bots": 39 if mode in ["", "br"] else (9 if mode == "tdm" else 12), "difficulty": 1}
	_run.call_deferred()

func wait(t: float) -> void:
	await get_tree().create_timer(t, true, false, true).timeout

func shot(name: String) -> void:
	await RenderingServer.frame_post_draw
	if out != "":
		get_viewport().get_texture().get_image().save_jpg(out.path_join(name + ".jpg"), 0.85)
	print("[bt] shot ", name, "  fps=", Engine.get_frames_per_second(), "  t=", Time.get_ticks_msec())

func _run() -> void:
	get_tree().change_scene_to_file("res://scenes/Battle.tscn")
	await wait(1.0)
	b = get_tree().current_scene as Battle
	while b.player == null or b.controls == null:
		await wait(0.2)
	await wait(1.5)
	var only := OS.get_environment("BT_ONLY")
	if only == "veh":
		await _veh_test()
		get_tree().quit()
		return
	if only == "combat":
		await _combat_test()
		get_tree().quit()
		return
	if only == "pose":
		await _pose_test()
		get_tree().quit()
		return
	match b.cfg.mode:
		"br":
			if only == "":
				await _drop()
			await _ground_tests()
		_:
			await wait(2)
			await shot("mode_start")
			b.player.give_weapon("volt")
			b.player.equip(0)
			b.cam_yaw = b.player.yaw
			await wait(1)
			await shot("mode_armed")
			b.player.in_fire = true
			await wait(0.6)
			await shot("mode_fire")
			b.player.in_fire = false
	get_tree().quit()

func _drop() -> void:
	await shot("01_plane")
	b.cam_yaw += 1.2
	await wait(0.5)
	await shot("02_plane_side")
	while not b.can_jump():
		await wait(0.2)
	await wait(2.0)
	b.on_button("plane", true)
	b.cam_pitch = -0.5
	await wait(1.5)
	await shot("03_freefall")
	b.controls.move_vector_override = Vector2(0, 1)
	Engine.time_scale = 3.0
	while b.player.state == Soldier.S.FALL:
		await wait(0.1)
	Engine.time_scale = 1.0
	await wait(1.2)
	await shot("04_chute")
	Engine.time_scale = 4.0
	while b.player.state == Soldier.S.CHUTE:
		await wait(0.1)
	Engine.time_scale = 1.0
	b.controls.move_vector_override = Vector2.ZERO
	await wait(1.5)
	await shot("05_landed")

func _place(p: Vector3, yaw: float) -> void:
	b.player.global_position = p
	b.player.velocity = Vector3.ZERO
	b.player.state = Soldier.S.GROUND
	b.player.visual.visible = true
	b.player.col.disabled = false
	b.cam_yaw = yaw
	b.cam_pitch = -0.1
	b.player.yaw = yaw

func _ground_tests() -> void:
	# city street, armed
	_place(World.ground_point(330, -40) + Vector3(0, 1, 0), -PI / 2)
	b.player.give_weapon("volt")
	b.player.give_weapon("lancer")
	b.player.equip(0)
	await wait(1.5)
	await shot("06_tpp_city")
	b.controls.move_vector_override = Vector2(0, 1)
	await wait(0.7)
	await shot("07_running")
	b.controls.move_vector_override = Vector2.ZERO
	b.on_button("crouch", true)
	await wait(0.8)
	await shot("08_crouch")
	b.on_button("prone", true)
	await wait(0.8)
	await shot("09_prone")
	b.on_button("prone", true)
	await wait(0.5)
	b.on_button("aim", true)
	await wait(0.5)
	await shot("10_ads")
	b.on_button("fire", true)
	await wait(0.35)
	await shot("11_firing")
	b.on_button("fire", false)
	b.on_button("aim", true)
	b.on_button("slot1", true)
	await wait(1.0)
	b.on_button("aim", true)
	await wait(0.6)
	await shot("12_scope")
	b.on_button("aim", true)
	b.on_button("slot0", true)
	# vehicle
	var v: Vehicle = b.vehicles[0]
	var best := 1e9
	for vv in b.vehicles:
		if (vv as Vehicle).kind == "sport":
			v = vv
			break
	_place(v.global_position + v.global_basis * Vector3(-2.5, 0.5, 0), v.rotation.y)
	await wait(0.5)
	b._interact_target = null
	b._pickup_scan = 0
	await wait(0.3)
	await shot("13_near_car")
	b.on_button("interact", true)
	await wait(0.5)
	b.controls.move_vector_override = Vector2(0.15, 1)
	await wait(3.0)
	await shot("14_driving")
	b.controls.move_vector_override = Vector2.ZERO
	print("[bt] car speed ", v.linear_velocity.length(), " pos ", v.global_position)
	b.on_button("interact", true)
	await wait(0.6)
	# bots: find the nearest bot and look at it
	var near: Soldier = null
	var nd := 1e9
	for s in b.soldiers:
		if s != b.player and s.state == Soldier.S.GROUND and s.team != 0:
			var d := (s as Soldier).global_position.distance_to(b.player.global_position)
			if d < nd:
				nd = d
				near = s
	if near:
		var p := near.global_position + near.global_basis * Vector3(0, 0, -6)
		_place(p + Vector3(0, 1, 0), near.yaw + PI)
		var to := near.global_position - b.player.global_position
		b.cam_yaw = atan2(-to.x, -to.z)
		await wait(1.0)
		await shot("15_bot")
	print("[bt] alive ", b.alive_count(), " zone ", b.zone_text())
	var states := {}
	for s in b.soldiers:
		var k := str((s as Soldier).state)
		states[k] = states.get(k, 0) + 1
	print("[bt] bot states ", states, " near ", nd)
	# airport & interior views
	_place(Vector3(-470, 8, 360), PI * 0.8)
	await wait(1.2)
	await shot("16_airport")
	b.on_button("map", true)
	await wait(0.6)
	await shot("17_bigmap")
	b.on_button("map", true)
	b.player.take_damage(999, null, "zone")
	var t0 := Time.get_ticks_msec()
	while not b.finished and Time.get_ticks_msec() - t0 < 25000:
		await wait(0.5)
	await wait(1.0)
	print("[bt] finished=", b.finished, " after ", Time.get_ticks_msec() - t0, " ms, player state ", b.player.state)
	await shot("18_results")

func _pose_test() -> void:
	b.cam_lock = true
	b.controls.visible = false
	_place(World.ground_point(330, -40) + Vector3(0, 0.2, 0), 0.0)
	b.player.give_weapon("volt")
	var cam := b.camera
	var views := [["front", Vector3(0, 1.2, -3.2)], ["side", Vector3(3.2, 1.2, 0)], ["back", Vector3(1.2, 1.6, 3.0)]]
	for stance in 3:
		b.player.in_stance = stance
		await wait(1.2)
		for v in views:
			var p: Vector3 = b.player.global_position
			cam.global_position = p + v[1]
			cam.look_at(p + Vector3(0, 0.9 - stance * 0.3, 0), Vector3.UP)
			await wait(0.3)
			await shot("pose_%d_%s" % [stance, v[0]])
	b.player.in_stance = 0
	b.controls.move_vector_override = Vector2(0, 1)
	await wait(0.6)
	var p2: Vector3 = b.player.global_position
	cam.global_position = p2 + Vector3(3.2, 1.2, 0)
	cam.look_at(p2 + Vector3(0, 0.9, 0), Vector3.UP)
	await shot("pose_run_side")
	b.controls.move_vector_override = Vector2.ZERO
	b.cam_lock = false
	b.controls.visible = true
	b.cam_yaw = b.player.yaw
	b.cam_pitch = -0.05
	await wait(0.6)
	await shot("view_tpp")
	b.on_button("aim", true)
	await wait(0.8)
	await shot("view_ads")
	b.on_button("aim", true)
	b.fpp = true
	await wait(0.6)
	await shot("view_fpp")
	b.fpp = false
	b.on_button("prone", true)
	await wait(1.2)
	await shot("view_prone")

func _veh_test() -> void:
	b.cam_lock = true
	b.controls.visible = false
	var base := World.ground_point(-480, 330)
	var kinds := ["sport", "suv", "truck", "rhino", "moto"]
	for i in kinds.size():
		var v := Vehicle.new()
		v.battle = b
		b.add_child(v)
		v.setup(kinds[i])
		v.global_position = base + Vector3(-16 + i * 8, 0.8, 0)
		v.rotation.y = 0.6
	_place(base + Vector3(0, 1, 20), 0)
	await wait(2.5)
	var cam := b.camera
	cam.global_position = base + Vector3(-4, 5, 17)
	cam.look_at(base + Vector3(0, 0.5, 0), Vector3.UP)
	await shot("veh_all")
	cam.global_position = base + Vector3(-19, 2.2, -6)
	cam.look_at(base + Vector3(-16, 0.8, 0), Vector3.UP)
	await shot("veh_sport")
	cam.global_position = base + Vector3(3, 2.6, 8)
	cam.look_at(base + Vector3(0, 1.2, 0), Vector3.UP)
	await shot("veh_truck")

func _combat_test() -> void:
	# player vs. one hard bot on open ground: does damage, death and the kill feed work?
	b.cfg.mode = "br"
	var c := World.ground_point(-200, 250)
	_place(c + Vector3(0, 1, 0), 0)
	b.player.give_weapon("volt")
	var enemy: Soldier = null
	for s in b.soldiers:
		if s != b.player and s.team != 0:
			enemy = s
			break
	for s in b.soldiers:
		if s != b.player and s != enemy:
			s.global_position = Vector3(800, 300, 800)
			s.state = Soldier.S.PLANE
	enemy.state = Soldier.S.GROUND
	enemy.visual.visible = true
	enemy.col.disabled = false
	enemy.global_position = c + Vector3(0, 1, -22)
	enemy.give_weapon("wasp")
	enemy.yaw = PI
	var ai: BotAI = enemy.get_meta("ai")
	ai.difficulty = 2
	b.cam_yaw = 0
	b.cam_pitch = -0.02
	await wait(1.5)
	await shot("cb_0_start")
	print("[bt] enemy hp ", enemy.hp, " player hp ", b.player.hp)
	if OS.get_environment("BT_PASSIVE") != "":
		for i in 12:
			await wait(0.5)
			print("[bt] t=", i * 0.5, " player hp ", b.player.hp, " bot target ", ai.target != null, " fire ", enemy.in_fire, " ammo ", enemy.ammo, " react ", ai._react)
		return
	b.on_button("fire", true)
	for i in 30:
		var to := enemy.global_position + Vector3(0, 1.3, 0) - b.camera.global_position
		b.cam_yaw = atan2(-to.x, -to.z)
		b.cam_pitch = atan2(to.y, Vector2(to.x, to.z).length())
		await wait(0.1)
		if i == 4:
			await shot("cb_1_firing")
		if enemy.state == Soldier.S.DEAD:
			break
	b.on_button("fire", false)
	print("[bt] enemy hp ", enemy.hp, " state ", enemy.state, " player hp ", b.player.hp, " kills ", b.player.kills, " dmg ", b.player.damage_done)
	await wait(1.0)
	await shot("cb_2_after")
