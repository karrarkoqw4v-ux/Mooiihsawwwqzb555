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
	if only == "moves":
		await _moves_test()
		get_tree().quit()
		return
	if only == "house":
		await _house_test()
		get_tree().quit()
		return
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

# ------------------------------------------------------------------ houses
var _results := []

func _house(id: String) -> Dictionary:
	for h in b.world.houses:
		if h.id == id:
			return h
	return {}

func _yaw_of(v: Vector3) -> float:
	return atan2(-v.x, -v.z)

## Walk the player from `start` in direction `dir` for `secs` seconds.
func _walk(start: Vector3, dir: Vector3, secs: float, sprint := false) -> void:
	_place(start, _yaw_of(dir))
	b.cam_pitch = -0.15
	await wait(0.4)
	b.controls.move_vector_override = Vector2(0, 1.0 if sprint else 0.7)
	var t0 := Time.get_ticks_msec()
	# physics may run slower than real time on the software renderer: count physics time
	var steps := int(secs * Engine.physics_ticks_per_second)
	for i in steps:
		await get_tree().physics_frame
		b.cam_yaw = _yaw_of(dir)
	b.controls.move_vector_override = Vector2.ZERO
	await wait(0.3)

func _check(name: String, ok: bool, detail: String) -> void:
	_results.append([name, ok, detail])
	print("[bt] %s %s  %s" % ["PASS" if ok else "FAIL", name, detail])

func _local(h: Dictionary, p: Vector3) -> Vector3:
	return (h.xf as Transform3D).affine_inverse() * p

func _house_test() -> void:
	var villa := _house("villa")
	var cot := _house("cottage")
	var town := _house("townhouse")
	print("[bt] houses in world: ", b.world.houses.size(), " ids ", b.world.houses.map(func(h): return h.id), " doors ", b.world.doors.size())
	# keep the other soldiers far away
	for s in b.soldiers:
		if s != b.player:
			s.global_position = Vector3(900, 400, 900)
	var xf: Transform3D = villa.xf
	var vs: Vector2 = villa.size
	var cx: Transform3D = cot.xf
	var cs: Vector2 = cot.size
	var tx: Transform3D = town.xf
	var ts: Vector2 = town.size
	var STORY := HouseBuilder.STORY
	# 1) overview shots ---------------------------------------------------
	b.cam_lock = true
	b.controls.visible = false
	_place(xf * Vector3(0, 0.2, vs.y / 2 + 6), _yaw_of(xf.basis * Vector3.FORWARD))
	await wait(1.5)
	b.camera.global_position = xf * Vector3(-11, 6, 16)
	b.camera.look_at(xf * Vector3(0, 2.6, 0), Vector3.UP)
	await shot("h01_villa_ext")
	b.camera.global_position = cx * Vector3(9, 4.5, 12)
	b.camera.look_at(cx * Vector3(0, 2.0, 0), Vector3.UP)
	await shot("h02_cottage_ext")
	b.camera.global_position = tx * Vector3(-8, 5.5, 14)
	b.camera.look_at(tx * Vector3(0, 3.0, 0), Vector3.UP)
	await shot("h03_townhouse_ext")
	b.camera.global_position = cx * Vector3(1.2, 1.7, 3.3)
	b.camera.look_at(cx * Vector3(-3.0, 0.8, -2.5), Vector3.UP)
	await shot("h04_cottage_living")
	b.camera.global_position = cx * Vector3(1.9, 1.7, -0.5)
	b.camera.look_at(cx * Vector3(4.0, 0.6, -3.0), Vector3.UP)
	await shot("h05_cottage_bedroom")
	b.camera.global_position = xf * Vector3(-2.0, 1.7, 3.6)
	b.camera.look_at(xf * Vector3(-5.0, 1.6, 0.5), Vector3.UP)
	await shot("h06_villa_stairs")
	b.camera.global_position = xf * Vector3(-4.0, STORY + 1.7, -3.4)
	b.camera.look_at(xf * Vector3(0.5, STORY + 0.8, 2.0), Vector3.UP)
	await shot("h07_villa_upstairs")
	b.camera.global_position = tx * Vector3(2.1, 1.7, 3.3)
	b.camera.look_at(tx * Vector3(3.6, 1.0, -3.2), Vector3.UP)
	await shot("h08_townhouse_kitchen")
	b.camera.global_position = tx * Vector3(0.4, STORY + 1.7, -3.2)
	b.camera.look_at(tx * Vector3(-3.5, STORY + 0.7, 2.5), Vector3.UP)
	await shot("h09_townhouse_bedroom")
	b.cam_lock = false
	b.controls.visible = true

	# 2) collision + interaction tests -------------------------------------
	# T1: a solid wall stops you (villa east wall, between windows)
	await _walk(xf * Vector3(vs.x / 2 + 1.2, 0.3, 3.4), xf.basis * Vector3.LEFT, 2.5, true)
	var lp := _local(villa, b.player.global_position)
	_check("wall_blocks", lp.x > vs.x / 2 + 0.25, "local x=%.2f (wall face %.2f)" % [lp.x, vs.x / 2])
	# T2: the cottage front door starts closed and blocks you
	var door: Vector3 = cot.doors[0]
	var front: InteractableDoor = null
	for dn in cot.door_nodes:
		if dn.exterior and (dn as InteractableDoor).center().distance_to(door) < 2.0:
			front = dn
	var inward: Vector3 = cx.basis * Vector3.FORWARD
	await _walk(door + Vector3(0, 0.3, 0), inward, 1.6)
	lp = _local(cot, b.player.global_position)
	_check("closed_door_blocks", front != null and not front.is_open() and lp.z > cs.y / 2 - 0.05, "open=%s local z=%.2f (wall face %.2f)" % [front != null and front.is_open(), lp.z, cs.y / 2])
	# T3: standing at the door the HUD offers "open door"; pressing it opens the leaf
	await wait(0.4)
	var offered: bool = b._interact_target == front and b.controls.interact_btn.visible
	b.on_button("interact", true)
	b.on_button("interact", false)
	await _phys(0.8)
	_check("door_opens", offered and front.is_open() and absf(front.angle) > 1.5, "offered=%s angle=%.2f" % [offered, front.angle])
	await shot("h10_door_open")
	# T4: walk in through the open door
	await _walk(door + Vector3(0, 0.3, 0), inward, 2.0)
	lp = _local(cot, b.player.global_position)
	_check("door_enter", absf(lp.x) < cs.x / 2 - 0.2 and absf(lp.z) < cs.y / 2 - 0.2 and lp.y > -0.2, "local=(%.2f, %.2f, %.2f)" % [lp.x, lp.y, lp.z])
	await shot("h11_tpp_inside")
	# T5: walk through the (open) interior door into the bedroom
	await _walk(cx * Vector3(0.7, 0.3, 2.3), cx.basis * Vector3.RIGHT, 1.6)
	lp = _local(cot, b.player.global_position)
	_check("interior_door", lp.x > 1.9 and absf(lp.z) < cs.y / 2, "local=(%.2f, %.2f, %.2f)" % [lp.x, lp.y, lp.z])
	# T6: the glass stops you (cottage east window, from outside)
	await _walk(cx * Vector3(cs.x / 2 + 1.2, 0.3, 0.0), cx.basis * Vector3.LEFT, 2.0, true)
	lp = _local(cot, b.player.global_position)
	_check("window_blocks", lp.x > cs.x / 2 + 0.2, "local x=%.2f" % lp.x)
	# T7: climb the villa stairs to the first floor
	var st: Dictionary = villa.stairs[0]
	await _walk(st.bottom + Vector3(0, 0.3, 0), st.up, 3.0)
	lp = _local(villa, b.player.global_position)
	_check("stairs_up", lp.y > STORY - 0.25, "local y=%.2f (upper floor %.2f)" % [lp.y, STORY])
	await shot("h12_tpp_upstairs")
	# T8: standing on the upper floor, the player does not sink or fall
	await wait(1.5)
	var lp2 := _local(villa, b.player.global_position)
	_check("upper_floor_holds", absf(lp2.y - lp.y) < 0.15 and lp2.y > STORY - 0.25, "y %.2f -> %.2f" % [lp.y, lp2.y])
	# T9: walk back down the stairs
	await _walk(st.top + Vector3(0, 0.3, 0), -st.up, 3.2)
	lp = _local(villa, b.player.global_position)
	_check("stairs_down", lp.y < 0.4 and lp.y > -0.3, "local y=%.2f" % lp.y)
	# T10: the railing around the stair hole stops you falling through
	await _walk(xf * Vector3(-2.5, STORY + 0.3, 1.5), xf.basis * Vector3.LEFT, 2.0, true)
	lp = _local(villa, b.player.global_position)
	_check("railing_blocks", lp.y > STORY - 0.25, "local=(%.2f, %.2f, %.2f)" % [lp.x, lp.y, lp.z])
	# T11: townhouse stairs, then out through the balcony door; the balcony
	# holds you and its railing keeps you from falling off
	var tst: Dictionary = town.stairs[0]
	await _walk(tst.bottom + Vector3(0, 0.3, 0), tst.up, 3.0)
	lp = _local(town, b.player.global_position)
	_check("town_stairs_up", lp.y > STORY - 0.25, "local y=%.2f" % lp.y)
	await _walk(tx * Vector3(-2.0, STORY + 0.3, 2.4), tx.basis * Vector3.BACK, 2.5, true)
	lp = _local(town, b.player.global_position)
	_check("balcony_holds", lp.y > STORY - 0.2 and lp.z > ts.y / 2 and lp.z < ts.y / 2 + 1.35, "local=(%.2f, %.2f, %.2f)" % [lp.x, lp.y, lp.z])
	b.cam_lock = true
	b.camera.global_position = tx * Vector3(-6.5, STORY + 2.5, ts.y / 2 + 6.0)
	b.camera.look_at(tx * Vector3(-2.0, STORY + 0.8, ts.y / 2), Vector3.UP)
	await shot("h13_balcony")
	b.cam_lock = false
	# T12: a bot walking up to a closed door opens it by itself
	var vdoor: InteractableDoor = null
	for dn in villa.door_nodes:
		if dn.exterior and not dn.is_open():
			vdoor = dn
			break
	var bot: Soldier = null
	for s in b.soldiers:
		if s != b.player:
			bot = s
			break
	if vdoor and bot:
		# a landed bot (collision on) walking towards the door
		bot.state = Soldier.S.GROUND
		bot.visual.visible = true
		bot.col.disabled = false
		bot.global_position = vdoor.global_transform * Vector3(0, 0.3, 2.2)
		bot.yaw = _yaw_of(vdoor.global_transform.basis * Vector3.FORWARD)
		await _phys(0.2)
		bot.global_position = vdoor.global_transform * Vector3(0, 0.3, 1.0)
		await _phys(0.8)
	_check("bot_opens_door", vdoor != null and vdoor.is_open(), "door=%s" % (vdoor != null))
	if bot:
		bot.global_position = Vector3(900, 400, 900)
		bot.state = Soldier.S.PLANE
	# T13: the player closes the cottage door again
	front.close()
	await _phys(0.8)
	_check("door_closes", not front.is_open() and absf(front.angle) < 0.01, "angle=%.2f" % front.angle)
	# T14: the roof of the cottage holds when you land on it
	_place(cx * Vector3(0, 7.5, 0), 0)
	await wait(1.5)
	lp = _local(cot, b.player.global_position)
	_check("roof_holds", lp.y > STORY + 0.3, "local y=%.2f" % lp.y)
	var passed := _results.filter(func(r): return r[1]).size()
	print("[bt] HOUSE TESTS %d/%d passed" % [passed, _results.size()])

# ------------------------------------------------------------------ move states
func _phys(secs: float) -> void:
	for i in int(secs * Engine.physics_ticks_per_second):
		await get_tree().physics_frame

func _moves_test() -> void:
	for s in b.soldiers:
		if s != b.player:
			s.global_position = Vector3(900, 400, 900)
	var seen := []
	b.player.move_state_changed.connect(func(_o, n): seen.append(Soldier.MOVE_NAMES[n]))
	var c := World.ground_point(-200, 250) + Vector3(0, 0.3, 0)
	_place(c, 0)
	b.player.give_weapon("volt")
	await _phys(0.5)
	var p := b.player
	# acceleration: time to reach 90% of walk speed
	# half stick = walking (with "sprint lock" on, past 0.6 the game sprints)
	b.controls.move_vector_override = Vector2(0, 0.5)
	var t := 0.0
	while Vector2(p.velocity.x, p.velocity.z).length() < Soldier.WALK * 0.5 * 0.9 and t < 2.0:
		await get_tree().physics_frame
		t += 1.0 / Engine.physics_ticks_per_second
	_check("accelerates", t > 0.08 and t < 0.6, "0→90%% walk in %.2f s" % t)
	await _phys(0.6)
	print("[bt] state while walking: ", Soldier.MOVE_NAMES[p.move_state])
	_check("walk_state", p.move_state == Soldier.Move.WALK, Soldier.MOVE_NAMES[p.move_state])
	# run (sprint)
	b.controls.move_vector_override = Vector2(0, 1.0)
	p.in_sprint = true
	await _phys(0.8)
	_check("run_state", p.move_state == Soldier.Move.RUN, "%s at %.1f m/s" % [Soldier.MOVE_NAMES[p.move_state], Vector2(p.velocity.x, p.velocity.z).length()])
	await shot("m01_run")
	# stop: braking distance from a sprint
	var p0 := p.global_position
	b.controls.move_vector_override = Vector2.ZERO
	var tt := 0.0
	while Vector2(p.velocity.x, p.velocity.z).length() > 0.05 and tt < 2.0:
		await get_tree().physics_frame
		tt += 1.0 / Engine.physics_ticks_per_second
	var dist := Vector2(p.global_position.x - p0.x, p.global_position.z - p0.z).length()
	_check("brakes", dist > 0.2 and dist < 1.6, "stopped in %.2f m / %.2f s" % [dist, tt])
	await _phys(0.3)
	_check("idle_state", p.move_state == Soldier.Move.IDLE, Soldier.MOVE_NAMES[p.move_state])
	# jump
	b.on_button("jump", true)
	await _phys(0.25)
	var jy := p.global_position.y
	_check("jump_state", p.move_state == Soldier.Move.JUMP and jy > c.y + 0.4, "%s, height %.2f m" % [Soldier.MOVE_NAMES[p.move_state], jy - c.y])
	await shot("m02_jump")
	await _phys(1.0)
	_check("lands", p.is_on_floor() and p.move_state == Soldier.Move.IDLE, Soldier.MOVE_NAMES[p.move_state])
	# jump buffer: press jump just before landing
	b.on_button("jump", true)
	await _phys(0.55)
	b.on_button("jump", true)
	await _phys(0.05)
	var buffered := false
	var was_falling := false
	for i in 30:
		await get_tree().physics_frame
		if p.velocity.y < -1.0:
			was_falling = true
		elif was_falling and p.velocity.y > 3.0:
			buffered = true
	_check("jump_buffer", buffered, "second jump fired from the buffer")
	await _phys(1.0)
	# aim
	b.on_button("aim", true)
	await _phys(0.4)
	_check("aim_state", p.move_state == Soldier.Move.AIM, Soldier.MOVE_NAMES[p.move_state])
	# shoot
	b.on_button("fire", true)
	await _phys(0.2)
	_check("shoot_state", p.move_state == Soldier.Move.SHOOT, Soldier.MOVE_NAMES[p.move_state])
	b.on_button("fire", false)
	b.on_button("aim", true)
	await _phys(0.5)
	# reload
	b.on_button("reload", true)
	await _phys(0.5)
	_check("reload_state", p.move_state == Soldier.Move.RELOAD, Soldier.MOVE_NAMES[p.move_state])
	b.cam_lock = true
	b.camera.global_position = p.global_position + p.visual.global_basis * Vector3(1.6, 1.5, -1.4)
	b.camera.look_at(p.global_position + Vector3(0, 1.1, 0), Vector3.UP)
	await shot("m03_reload")
	b.cam_lock = false
	await _phys(2.2)
	_check("reload_done", p.move_state != Soldier.Move.RELOAD and p.ammo[p.cur] == Weapons.DEFS.volt.mag, "ammo %d" % p.ammo[p.cur])
	# perspective toggle button
	b.on_button("view", true)
	await wait(0.5)
	await shot("m04_fpp")
	_check("view_toggle", b.fpp, "fpp=%s" % b.fpp)
	b.on_button("view", true)
	# no firing while sprinting: the weapon is lowered, firing slows you down first
	b.controls.move_vector_override = Vector2(0, 1.0)
	p.in_sprint = true
	await _phys(1.0)
	var ammo0: int = p.ammo[p.cur]
	b.on_button("fire", true)
	await _phys(0.5)
	b.on_button("fire", false)
	b.controls.move_vector_override = Vector2.ZERO
	_check("sprint_then_fire", p.ammo[p.cur] < ammo0, "fired %d rounds after leaving the sprint" % (ammo0 - p.ammo[p.cur]))
	print("[bt] states seen: ", seen)
	var passed := _results.filter(func(r): return r[1]).size()
	print("[bt] MOVE TESTS %d/%d passed" % [passed, _results.size()])
