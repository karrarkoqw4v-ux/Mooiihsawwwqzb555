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
	if only == "edges":
		await _edges_test()
		get_tree().quit()
		return
	if only == "hud":
		await _hud_test()
		get_tree().quit()
		return
	if only == "cars":
		await _cars_test()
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
	# peek (lean) right, then an air drop right in front of the player
	await wait(0.4)
	b.on_button("peek_r", true)
	await wait(0.6)
	await shot("07b_peek")
	b.on_button("peek_r", true)
	var fwd := -b.player.visual.global_basis.z
	var drop_at := World.ground_point(b.player.global_position.x + fwd.x * 9.0, b.player.global_position.z + fwd.z * 9.0)
	b.spawn_airdrop(drop_at, 0.5)
	await wait(2.5)
	await shot("07c_airdrop")
	b.controls.toggle_bag()
	await wait(0.2)
	await shot("07d_backpack")
	b.controls.toggle_bag()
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
	# second press lands inside the buffer window just before touchdown
	await _phys(2.0 * Soldier.JUMP / Soldier.GRAVITY - 0.08)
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

# ------------------------------------------------------------------ edges / slopes / camera
var _course: Node3D

## Adds a solid grey box (StaticBody3D, layer 1) to the test course.
func _box(center: Vector3, size: Vector3, basis := Basis(), col := Color(0.55, 0.56, 0.6)) -> void:
	var body := StaticBody3D.new()
	body.collision_layer = 1
	var cs := CollisionShape3D.new()
	var bs := BoxShape3D.new()
	bs.size = size
	cs.shape = bs
	body.add_child(cs)
	var mi := MeshInstance3D.new()
	var bm := BoxMesh.new()
	bm.size = size
	var m := StandardMaterial3D.new()
	m.albedo_color = col
	m.roughness = 0.9
	bm.material = m
	mi.mesh = bm
	body.add_child(mi)
	body.transform = Transform3D(basis, center)
	_course.add_child(body)

func _edges_test() -> void:
	for s in b.soldiers:
		if s != b.player:
			s.global_position = Vector3(900, 400, 900)
	var p := b.player
	p.give_weapon("volt")
	var g := World.ground_point(-200, 250)
	var y0 := g.y + 1.0
	_course = Node3D.new()
	b.add_child(_course)
	_box(Vector3(-200, y0 - 0.15, 250), Vector3(40, 0.3, 30), Basis(), Color(0.35, 0.36, 0.38))   # flat test floor (top = y0)
	var o := Vector3(-200, y0, 250)
	_box(o + Vector3(-6, 0.1, -6), Vector3(2, 0.2, 8))       # A kerb 0.20 m (z -2 .. -10)
	_box(o + Vector3(-3, 0.17, -6), Vector3(2, 0.34, 8))     # B box 0.34 m
	_box(o + Vector3(0, 0.3, -6), Vector3(2, 0.6, 8))        # C wall 0.60 m (too high to step)
	_box(o + Vector3(3, 1.25, -5), Vector3(4, 2.5, 4))       # D platform 2.5 m, front edge at z = -3
	for lane in [[8.0, 30.0], [12.0, 55.0]]:                  # E / F ramps
		var a := deg_to_rad(float(lane[1]))
		var L := 6.0
		var bas := Basis(Vector3.RIGHT, a)
		_box(o + Vector3(float(lane[0]), sin(a) * L / 2 - 0.15 * cos(a), -1.5 - cos(a) * L / 2 - 0.15 * sin(a)), Vector3(2, 0.3, L), bas)
	_box(o + Vector3(-12, 2.0, 1.15), Vector3(6, 4, 0.3))     # G wall behind the camera
	await _phys(0.3)
	var states := []
	p.move_state_changed.connect(func(_a, n): states.append(Soldier.MOVE_NAMES[n]))
	# 1) step up a kerb, a 0.34 m box; not a 0.6 m wall
	var vis_jump := 0.0
	for lane in [["kerb_step", -6.0, 0.2], ["box_step", -3.0, 0.34], ["wall_no_step", 0.0, 0.0]]:
		_place(o + Vector3(float(lane[1]), 0.05, 0.0), 0.0)
		await _phys(0.3)
		b.controls.move_vector_override = Vector2(0, 0.7)
		var last_vy := p.visual.global_position.y
		for i in int(1.6 * Engine.physics_ticks_per_second):
			await get_tree().physics_frame
			b.cam_yaw = 0.0
			var vy := p.visual.global_position.y
			vis_jump = maxf(vis_jump, absf(vy - last_vy))
			last_vy = vy
		b.controls.move_vector_override = Vector2.ZERO
		await _phys(0.3)
		var lp := p.global_position - o
		var want: float = lane[2]
		if want > 0.0:
			_check(lane[0], absf(lp.y - want) < 0.06 and lp.z < -2.3, "y=%.2f (want %.2f) z=%.2f" % [lp.y, want, lp.z])
		else:
			_check(lane[0], lp.y < 0.08 and lp.z > -2.1, "y=%.2f z=%.2f (blocked before -2.0)" % [lp.y, lp.z])
	_check("step_smooth", vis_jump < 0.12, "largest model jump in one frame %.3f m (body steps 0.20 / 0.34)" % vis_jump)
	# 2) standing right on an edge: no jitter, no slipping off
	_place(o + Vector3(3, 2.55, -3.2), PI)
	await _phys(0.5)
	var ys := []
	var floor_n := 0
	for i in int(1.5 * Engine.physics_ticks_per_second):
		await get_tree().physics_frame
		ys.append(p.global_position.y)
		floor_n += 1 if p.is_on_floor() else 0
	var spread: float = ys.max() - ys.min()
	_check("edge_stable", spread < 0.01 and absf(ys[-1] - o.y - 2.5) < 0.05 and floor_n > ys.size() * 0.95, "y spread %.4f m, on floor %d/%d" % [spread, floor_n, ys.size()])
	b.cam_lock = true
	b.camera.global_position = o + Vector3(7, 4.0, 3.5)
	b.camera.look_at(o + Vector3(3, 2.2, -3.5), Vector3.UP)
	await shot("e01_edge")
	b.cam_lock = false
	# 3) crouched: edge protection keeps you on top
	_place(o + Vector3(3, 2.55, -5.0), PI)
	p.in_stance = 1
	await _phys(0.4)
	b.controls.move_vector_override = Vector2(0, 0.7)
	for i in int(2.0 * Engine.physics_ticks_per_second):
		await get_tree().physics_frame
		b.cam_yaw = PI
	b.controls.move_vector_override = Vector2.ZERO
	await _phys(0.3)
	var lpz := p.global_position - o
	_check("crouch_edge_guard", lpz.y > 2.3, "y=%.2f z=%.2f" % [lpz.y, lpz.z])
	p.in_stance = 0
	await _phys(0.4)
	# 4) standing: walk off the 2.5 m ledge → Fall state → clean landing
	states.clear()
	_place(o + Vector3(3, 2.55, -5.0), PI)
	await _phys(0.4)
	b.controls.move_vector_override = Vector2(0, 0.7)
	for i in int(2.0 * Engine.physics_ticks_per_second):
		await get_tree().physics_frame
		b.cam_yaw = PI
	b.controls.move_vector_override = Vector2.ZERO
	await _phys(0.6)
	var lpf := p.global_position - o
	_check("ledge_fall_land", states.has("Fall") and lpf.y < 0.1 and lpf.y > -0.1 and p.is_on_floor(), "states=%s y=%.2f" % [states, lpf.y])
	# 5) slopes: 30° climbs, 55° does not
	for lane in [["slope_30_climb", 8.0, true], ["slope_55_blocked", 12.0, false]]:
		_place(o + Vector3(float(lane[1]), 0.05, 0.0), 0.0)
		await _phys(0.3)
		b.controls.move_vector_override = Vector2(0, 1.0)
		var ly := 0.0
		for i in int(1.6 * Engine.physics_ticks_per_second):
			await get_tree().physics_frame
			b.cam_yaw = 0.0
			ly = maxf(ly, p.global_position.y - o.y)
		b.controls.move_vector_override = Vector2.ZERO
		await _phys(0.2)
		_check(lane[0], (ly > 1.5) if lane[2] else (ly < 0.6), "height reached %.2f m" % ly)
	# 6) camera never goes through the wall behind the player
	b.fpp = false
	_place(o + Vector3(-12, 0.05, 0.0), 0.0)
	b.cam_pitch = -0.1
	await wait(0.8)
	var cam := b.camera.global_position - o
	var pivot := p.global_position + Vector3(0, 1.62, 0)
	var q := PhysicsRayQueryParameters3D.create(pivot, b.camera.global_position, 1)
	var hit := b.get_world_3d().direct_space_state.intersect_ray(q)
	_check("camera_wall", cam.z < 1.0 - 0.12 and hit.is_empty(), "camera z=%.2f (wall face 1.00) blocked=%s" % [cam.z, not hit.is_empty()])
	await shot("e02_camera_wall")
	# 7) first / third person blend smoothly
	_place(o + Vector3(-6, 0.25, 4.0), 0.0)
	await wait(0.6)
	b.on_button("view", true)
	await get_tree().process_frame
	await get_tree().process_frame
	var piv := p.global_position + Vector3(0, b.rig.eye, 0)
	var d_mid := b.camera.global_position.distance_to(piv)
	await wait(0.5)
	var d_end := b.camera.global_position.distance_to(piv)
	_check("fpp_blend", d_mid > 0.4 and d_end < 0.35, "camera→head %.2f m after 2 frames, %.2f m after 0.5 s" % [d_mid, d_end])
	await shot("e03_fpp")
	b.on_button("view", true)
	await wait(0.5)
	var passed := _results.filter(func(r): return r[1]).size()
	print("[bt] EDGE TESTS %d/%d passed" % [passed, _results.size()])

# ------------------------------------------------------------------ phone HUD
func _hud_test() -> void:
	const MM := preload("res://scripts/core/mobile_ui_metrics.gd")
	var c := b.controls
	var vp := b.get_viewport()
	for s in b.soldiers:
		if s != b.player:
			s.global_position = Vector3(900, 400, 900)
	_place(World.ground_point(-200, 250) + Vector3(0, 0.3, 0), 0.0)
	b.player.give_weapon("volt")
	await wait(0.8)
	await shot("u01_hud_desktop")
	# pretend this window is a 6.5" 20:9 phone (2.7 in tall) with a notch on the left
	var px := Vector2(vp.get_visible_rect().size) * MM.canvas_scale(vp)
	MM.dpi_override = px.y / 2.7
	MM.safe_override = Rect2(80, 0, px.x - 80 - 40, px.y)
	c.rebuild()
	await wait(0.5)
	await shot("u02_hud_phone")
	print("[bt] phone sim: dpi %.0f, canvas scale %.3f, 1 dp = %.2f units" % [MM.dpi(), MM.canvas_scale(vp), MM.dp(1, vp)])
	var min_touch := INF
	var min_vis := INF
	for id in c.btns:
		var n: Control = c.btns[id]
		if n is Panel and n.has_meta("touch_r"):
			min_touch = minf(min_touch, float(n.get_meta("touch_r")) * 2.0)
			min_vis = minf(min_vis, float(n.get_meta("r")) * 2.0)
	_check("touch_targets_48dp", min_touch >= MM.dp(48, vp) - 0.5, "smallest touch area %.1f units = %.1f dp" % [min_touch, min_touch / MM.dp(1, vp)])
	_check("visible_buttons_40dp", min_vis >= MM.dp(40, vp) - 0.5, "smallest visible button %.1f dp" % (min_vis / MM.dp(1, vp)))
	var eff: float = float(c.alive_lbl.get_meta("fs")) * c.holders.status.scale.x
	var eff_ammo: float = float(c.ammo_lbl.get_meta("fs")) * c.holders.ammo.scale.x
	_check("text_min_14sp", eff >= MM.dp(14, vp) - 0.5 and eff_ammo >= MM.dp(14, vp) - 0.5, "status %.1f sp, ammo %.1f sp" % [eff / MM.dp(1, vp), eff_ammo / MM.dp(1, vp)])
	var safe := MM.safe_rect(vp).grow(1.0)
	var outside := []
	for id in c.layout:
		if c.layout[id].v and not safe.encloses(MM.element_rect(id, c.layout[id], vp)):
			outside.append(id)
	_check("inside_safe_area", outside.is_empty(), "outside: %s, safe %s" % [outside, safe])
	var ov := MM.overlaps(c.layout, vp)
	_check("no_button_overlap", ov.is_empty(), "overlaps: %s" % [ov])
	# the layout editor: select, resize, hide, text size, save → HUD rebuilt
	var ed := b.open_hud_editor(c.get_parent())
	await wait(0.4)
	ed._select("ammo")
	ed._set_rec("s", 1.4)
	ed._select("status")
	ed._set_rec("t", 1.4)
	ed._select("compass")
	ed.data.compass.v = false
	ed._select("fire")
	await wait(0.3)
	await shot("u03_hud_editor")
	ed._save()
	await wait(0.5)
	var saved: Dictionary = Game.settings.get("hud_layout", {})
	var ok_saved: bool = saved.has("ammo") and absf(float(saved.ammo.s) - 1.4) < 0.01 and saved.has("compass") and not saved.compass.v
	_check("editor_saves", ok_saved, "saved ammo=%s compass=%s" % [saved.get("ammo"), saved.get("compass")])
	_check("editor_applies", not c.holders.compass.visible and absf(c.holders.ammo.scale.x - 1.4 * MM.panel_grow("ammo", vp)) < 0.01 and float(c.alive_lbl.get_meta("fs")) >= 30.0,
		"compass visible=%s ammo scale=%.2f status font=%s" % [c.holders.compass.visible, c.holders.ammo.scale.x, c.alive_lbl.get_meta("fs")])
	# touch: pressing the fire button through the real input path fires
	var fire: Control = c.btns.fire
	var fc := fire.get_global_rect().get_center()
	var hit_id: String = c._hit_button(fc + Vector2(float(fire.get_meta("touch_r")) - 3.0, 0))
	_check("touch_hits_fire", hit_id == "fire", "hit '%s' at the edge of the touch area" % hit_id)
	await shot("u04_hud_custom")
	# restore the default layout so later runs start clean
	MM.save({})
	Game.set_setting("hud_text", 1.0)
	Game.set_setting("hud_scale", 1.0)
	var passed := _results.filter(func(r): return r[1]).size()
	print("[bt] HUD TESTS %d/%d passed" % [passed, _results.size()])

# ------------------------------------------------------------------ real-spec cars
func _spawn_car(kind: String, pos: Vector3, yaw: float) -> Vehicle:
	var v := Vehicle.new()
	v.battle = b
	b.add_child(v)
	v.setup(kind)
	v.global_transform = Transform3D(Basis(Vector3.UP, yaw), pos)
	b.vehicles.append(v)
	return v

## Physics ticks until cond() or max_s of SIMULATED time; returns seconds or -1.
## Uses Godot's physics-frame counter: on a slow renderer one awaited frame
## can cover several physics steps, so counting awaits would under-measure.
func _ticks_until(cond: Callable, max_s: float) -> float:
	var f0 := Engine.get_physics_frames()
	var lim := int(max_s * Engine.physics_ticks_per_second)
	while Engine.get_physics_frames() - f0 < lim:
		if cond.call():
			return float(Engine.get_physics_frames() - f0) / Engine.physics_ticks_per_second
		await get_tree().physics_frame
	return -1.0

func _keys(k: Dictionary) -> void:
	b.drive_keys = k.duplicate()

## Brakes from the current speed to a stop; returns [distance m, max tail-light energy, min wing angle].
func _brake_stop(v: Vehicle) -> Array:
	# reversing: the gas pedal is the brake
	_keys({"d_gas": true} if v.reversing else {"d_brake": true})
	var p0 := v.global_position
	var tail := 0.0
	var wing := 0.0
	var n := 0
	while v.speed_kmh() > 1.0 and n < 60 * 20 and not (v.reversing and v.forward_speed() > -0.5 and n > 2):
		await get_tree().physics_frame
		n += 1
		tail = maxf(tail, (v.lights.tail as StandardMaterial3D).emission_energy_multiplier)
		wing = minf(wing, v.wing_angle)
	_keys({})
	return [Vector2(v.global_position.x - p0.x, v.global_position.z - p0.z).length(), tail, wing]

func _cars_test() -> void:
	for s in b.soldiers:
		if s != b.player:
			s.global_position = Vector3(900, 400, 900)
	var c := b.controls
	var p := b.player
	p.give_weapon("volt")
	# --- 1) data: real specs and the example mod
	var ch := VehicleData.get_spec("muscle")
	var bu := VehicleData.get_spec("hyper")
	var te := VehicleData.get_spec("ev")
	_check("specs_real_world", is_equal_approx(ch.f("length"), 5.04) and is_equal_approx(bu.f("width"), 2.038) and is_equal_approx(te.f("wheelbase"), 2.875) and str(bu.d.drive) == "AWD" and str(ch.d.drive) == "RWD" and bool(te.d.electric),
		"muscle %.2f m RWD, hyper %.3f m wide AWD, ev wheelbase %.3f m electric" % [ch.f("length"), bu.f("width"), te.f("wheelbase")])
	_check("mod_vehicle_loaded", VehicleData.has_id("rally_ev") and VehicleData.get_spec("rally_ev").f("power_kw") == 420.0, "rally_ev from mods/example_mod.json: %s" % VehicleData.has_id("rally_ev"))
	var bad := VehicleData.register("broken", {"base": "ev", "mass": 5.0})
	_check("mod_validation", bad != "" and not VehicleData.has_id("broken"), "rejected: %s" % bad)
	var locks := []
	for k in ["muscle", "hyper", "ev"]:
		locks.append(roundi(rad_to_deg(VehicleData.get_spec(k).steer_lock())))
	_check("steer_lock_from_turning_circle", locks.all(func(x): return x >= 22 and x <= 42), "lock °: %s" % [locks])
	# --- 2) lineup on real ground (screenshots + body dimensions)
	b.cam_lock = true
	c.visible = false
	var base := World.ground_point(-480, 330)
	var line := []
	var kinds := ["muscle", "hyper", "ev", "sport", "suv"]
	for i in kinds.size():
		line.append(_spawn_car(kinds[i], World.ground_point(-480 - 12 + i * 6.0, 330) + Vector3(0, 0.6, 0), 0.5))
	_place(base + Vector3(0, 1, 25), 0)
	await wait(2.5)
	var dims := []
	var dims_ok := true
	for i in 3:
		var v: Vehicle = line[i]
		var bs := (v.get_node("BodyShell") as MeshInstance3D).get_aabb()
		var sp := v.spec
		var e := [bs.size.z / sp.f("length") - 1.0, bs.size.x / sp.f("width") - 1.0, bs.end.y / sp.f("height") - 1.0]
		dims_ok = dims_ok and absf(e[0]) < 0.03 and absf(e[1]) < 0.03 and absf(e[2]) < 0.04
		dims.append("%s %.2f×%.2f×%.2f" % [v.kind, bs.size.z, bs.size.x, bs.end.y])
	_check("body_real_dimensions", dims_ok, "L×W×H: %s" % ", ".join(dims))
	var cam := b.camera
	cam.global_position = base + Vector3(-2, 3.2, 12)
	cam.look_at(base + Vector3(0, 0.4, 0), Vector3.UP)
	await shot("c01_lineup")
	var m: Vehicle = line[0]
	cam.global_position = m.global_position + m.global_basis * Vector3(-3.4, 1.3, -5.0)
	cam.look_at(m.global_position + Vector3(0, 0.6, 0), Vector3.UP)
	await shot("c02_thunder_v8")
	var h: Vehicle = line[1]
	h.wing_angle = -0.2
	cam.global_position = h.global_position + h.global_basis * Vector3(3.6, 1.6, 4.4)
	cam.look_at(h.global_position + Vector3(0, 0.5, 0), Vector3.UP)
	await shot("c03_vortex_hx")
	var ev: Vehicle = line[2]
	cam.global_position = ev.global_position + ev.global_basis * Vector3(3.8, 1.4, -4.2)
	cam.look_at(ev.global_position + Vector3(0, 0.6, 0), Vector3.UP)
	await shot("c04_ion_s")
	# --- 3) HUD switches automatically: drive → passenger → on foot
	b.cam_lock = false
	c.visible = true
	_place(m.global_position + m.global_basis * Vector3(-2.2, 0.5, 0), 0.5)
	await wait(0.4)
	b._scan_interact(1.0)
	b._interact()
	await wait(0.1)
	var door_open := false
	for dd in m.doors:
		door_open = door_open or (dd[0] as Node3D).visible
	await wait(0.4)
	_check("enter_driver_door", p.state == Soldier.S.VEHICLE and p.seat == 0 and m.driver == p and door_open, "seat %d, door opened %s" % [p.seat, door_open])
	_check("hud_drive_mode", c.hud_mode == "drive" and c.btns.d_gas.visible and c.btns.d_brake.visible and c.btns.d_left.visible and not c.btns.fire.visible and not c.btns.jump.visible and c.holders.speedo.visible,
		"mode %s gas %s fire %s speedo %s" % [c.hud_mode, c.btns.d_gas.visible, c.btns.fire.visible, c.holders.speedo.visible])
	b.cam_yaw = m.rotation.y
	_keys({"d_gas": true})
	await _phys(1.6)
	_keys({})
	await wait(0.2)
	await shot("c05_drive_hud")
	await _brake_stop(m)
	b.on_button("d_seat", true)
	b.on_button("d_seat", false)
	await wait(0.3)
	_check("hud_ride_mode", p.seat == 1 and c.hud_mode == "ride" and c.btns.fire.visible and not c.btns.d_gas.visible and c.btns.d_exit.visible,
		"seat %d mode %s fire %s gas %s" % [p.seat, c.hud_mode, c.btns.fire.visible, c.btns.d_gas.visible])
	var ammo0: int = p.ammo[p.cur]
	var hp0 := m.hp
	b.on_button("fire", true)
	await _phys(0.5)
	b.on_button("fire", false)
	await wait(0.2)
	_check("passenger_shoots", p.ammo[p.cur] < ammo0 and is_equal_approx(m.hp, hp0), "ammo %d → %d, own car hp %.0f → %.0f" % [ammo0, p.ammo[p.cur], hp0, m.hp])
	await shot("c07_ride_hud")
	b.on_button("d_exit", true)
	b.on_button("d_exit", false)
	await wait(0.3)
	_check("hud_foot_mode", p.state == Soldier.S.GROUND and c.hud_mode == "foot" and c.btns.fire.visible and not c.btns.d_exit.visible and c.stick_base.visible,
		"state %d mode %s" % [p.state, c.hud_mode])
	for v in line:
		b.vehicles.erase(v)
		(v as Node).queue_free()
	# --- 4) performance on a flat 1.8 km test strip (sky track, asphalt)
	_course = Node3D.new()
	b.add_child(_course)
	_box(Vector3(0, 499.75, -700), Vector3(60, 0.5, 1800), Basis(), Color(0.2, 0.2, 0.22))
	var res := {}
	for k in ["muscle", "ev", "hyper"]:
		var v := _spawn_car(k, Vector3(0, 500.3, 150), 0.0)
		_place(Vector3(4, 501, 150), 0)
		await _phys(1.0)
		v.enter(p)
		v.set_player_driven(true)
		await _phys(1.0)
		var sag := v.global_position.y - 500.0
		_keys({"d_gas": true})
		var t100 := await _ticks_until(func(): return v.speed_kmh() >= 100.0, 12.0)
		var gear100 := v.gear
		var t200 := -1.0
		if k == "hyper":
			var seg := await _ticks_until(func(): return v.speed_kmh() >= 200.0, 15.0)
			t200 = t100 + seg if seg > 0 else -1.0
		var r := await _brake_stop(v)
		res[k] = {"t100": t100, "t200": t200, "gear": gear100, "brake": r[0], "tail": r[1], "wing": r[2], "rest": sag}
		print("[bt] %s: 0-100 %.2f s (gear %d)  0-200 %.2f s  stop %.1f m  tail %.1f  wing %.2f  rest y %.3f" % [k, t100, gear100, t200, r[0], r[1], r[2], sag])
		if k == "ev":
			# reverse: hold the brake at a stand-still
			_keys({"d_brake": true})
			await _phys(2.0)
			var rev_e: float = (v.lights.rev as StandardMaterial3D).emission_energy_multiplier
			_check("reverse_gear", v.reversing and v.forward_speed() < -1.0 and v.gear_label() == "R" and rev_e > 1.0, "speed %.1f m/s, gear %s, reverse light %.1f" % [v.forward_speed(), v.gear_label(), rev_e])
			_keys({})
			await _brake_stop(v)
			# grip per surface: grass vs asphalt from 80 km/h
			var dist := {}
			for sf in ["asphalt", "grass"]:
				v.surface_override = sf
				v.global_transform = Transform3D(Basis(), Vector3(-15, 500.3, 150))
				v.linear_velocity = Vector3.ZERO
				v.angular_velocity = Vector3.ZERO
				await _phys(0.8)
				_keys({"d_gas": true})
				await _ticks_until(func(): return v.speed_kmh() >= 80.0, 10.0)
				dist[sf] = (await _brake_stop(v))[0]
			v.surface_override = ""
			_check("surface_grip", dist.grass > dist.asphalt * 1.3, "80→0: asphalt %.1f m, grass %.1f m" % [dist.asphalt, dist.grass])
		v.set_player_driven(false)
		v.eject(p)
		b.vehicles.erase(v)
		v.queue_free()
		await _phys(0.2)
	_check("rest_height", [res.muscle.rest, res.ev.rest, res.hyper.rest].all(func(y): return absf(y) < 0.1), "body origin above road: %.3f / %.3f / %.3f m (0 = tyres on the road)" % [res.muscle.rest, res.ev.rest, res.hyper.rest])
	_check("accel_0_100", res.hyper.t100 > 1.8 and res.hyper.t100 < 3.2 and res.ev.t100 > 2.6 and res.ev.t100 < 4.3 and res.muscle.t100 > 3.4 and res.muscle.t100 < 6.0 and res.hyper.t100 < res.ev.t100 and res.ev.t100 < res.muscle.t100,
		"hyper %.2f s (real 2.4), ev %.2f s (real 3.3), muscle %.2f s (real 4.3)" % [res.hyper.t100, res.ev.t100, res.muscle.t100])
	_check("hyper_0_200", res.hyper.t200 > 4.5 and res.hyper.t200 < 8.0, "0-200 %.2f s (real 6.1)" % res.hyper.t200)
	_check("gearbox_shifts", res.muscle.gear >= 3, "muscle in gear %d at 100 km/h (8-speed)" % res.muscle.gear)
	_check("braking_100_0", res.muscle.brake > 26 and res.muscle.brake < 55 and res.ev.brake > 26 and res.ev.brake < 55, "muscle %.1f m, ev %.1f m (real ≈ 35 m)" % [res.muscle.brake, res.ev.brake])
	_check("brake_lights", res.muscle.tail > 4.0 and res.ev.tail > 4.0, "tail-light energy while braking %.1f / %.1f (idle 1.4)" % [res.muscle.tail, res.ev.tail])
	_check("active_wing_airbrake", res.hyper.wing < -0.5, "wing angle while braking from 200: %.2f rad" % res.hyper.wing)
	# --- 5) drift: muscle car, hand-brake + steer at speed leaves skid marks
	var dv := _spawn_car("muscle", Vector3(0, 500.3, 150), 0.0)
	await _phys(0.8)
	dv.enter(p)
	dv.set_player_driven(true)
	_keys({"d_gas": true})
	await _ticks_until(func(): return dv.speed_kmh() >= 75.0, 10.0)
	var marks0: int = BaseVehicle.SkidMarks._inst.count if BaseVehicle.SkidMarks._inst else 0
	_keys({"d_gas": true, "d_right": true, "d_hand": true})
	var yaw_rate := 0.0
	for i in 72:
		await get_tree().physics_frame
		yaw_rate = maxf(yaw_rate, absf(dv.angular_velocity.y))
	var marks1: int = BaseVehicle.SkidMarks._inst.count if BaseVehicle.SkidMarks._inst else 0
	b.cam_yaw = dv.rotation.y + 0.6
	await wait(0.1)
	await shot("c06_drift")
	_keys({})
	_check("drift_skidmarks", marks1 - marks0 > 10 and yaw_rate > 0.6, "%d skid marks, max yaw rate %.2f rad/s" % [marks1 - marks0, yaw_rate])
	await _brake_stop(dv)
	# --- 6) crash damage into a wall
	_box(Vector3(0, 501.5, -40), Vector3(20, 3, 1), Basis(), Color(0.5, 0.5, 0.5))
	dv.global_transform = Transform3D(Basis(), Vector3(0, 500.3, 40))
	dv.linear_velocity = Vector3.ZERO
	dv.angular_velocity = Vector3.ZERO
	await _phys(0.6)
	var hp1 := dv.hp
	_keys({"d_gas": true})
	await _ticks_until(func(): return dv.global_position.z < -36.0 or dv.speed_kmh() < 0.5 and dv.global_position.z < -30.0, 10.0)
	print("[bt] crash run: z %.1f speed %.1f km/h reversing %s" % [dv.global_position.z, dv.speed_kmh(), dv.reversing])
	await _phys(0.4)
	_keys({})
	_check("crash_damage", dv.hp < hp1 and not dv.dead, "car hp %.0f → %.0f (%.0f%%)" % [hp1, dv.hp, dv.hp_norm() * 100.0])
	dv.eject(p)
	var passed := _results.filter(func(r): return r[1]).size()
	print("[bt] CAR TESTS %d/%d passed" % [passed, _results.size()])
