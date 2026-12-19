extends Node
## Development only (`-- --demo`): plays the whole entry flow by itself with a
## visible finger, sending real touch/mouse input to the UI. Used to record the
## walkthrough video with Godot's movie writer. Not active in normal play.

var finger: Control
var ring: Panel
var _n := 0

func _ready() -> void:
	# start from a clean guest so the full first-time flow is shown
	Game.profile = {}
	Game.settings = Game.DEFAULTS.duplicate(true)
	Game.apply_settings()
	var layer := CanvasLayer.new()
	layer.layer = 101
	add_child(layer)
	finger = Control.new()
	finger.mouse_filter = Control.MOUSE_FILTER_IGNORE
	layer.add_child(finger)
	var dot := TextureRect.new()
	dot.texture = UI.soft_dot()
	dot.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	dot.size = Vector2(70, 70)
	dot.position = Vector2(-35, -35)
	dot.modulate = Color(1, 1, 1, 0.55)
	dot.mouse_filter = Control.MOUSE_FILTER_IGNORE
	finger.add_child(dot)
	ring = Panel.new()
	ring.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.25), Color(1, 1, 1, 0.95), 3, 24))
	ring.size = Vector2(48, 48)
	ring.position = Vector2(-24, -24)
	ring.pivot_offset = Vector2(24, 24)
	ring.mouse_filter = Control.MOUSE_FILTER_IGNORE
	finger.add_child(ring)
	finger.position = Vector2(900, 1200)
	_run.call_deferred()

func wait(t: float) -> void:
	await get_tree().create_timer(t).timeout

func find(id: String, root: Node = null) -> Control:
	if root == null:
		root = get_tree().root
	for c in root.get_children():
		if c is Control and c.has_meta("demo") and c.get_meta("demo") == id and c.is_visible_in_tree():
			return c
		var r := find(id, c)
		if r:
			return r
	return null

func point_of(c: Control) -> Vector2:
	return c.get_global_transform_with_canvas() * (c.size / 2)

func move_to(p: Vector2, t := 0.45) -> void:
	finger.visible = true
	var tw := create_tween()
	tw.tween_property(finger, "position", p, t).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_IN_OUT)
	await tw.finished

func click_at(cp: Vector2) -> void:
	var p := get_tree().root.get_final_transform() * cp
	var tw := create_tween()
	tw.tween_property(ring, "scale", Vector2(0.7, 0.7), 0.08)
	tw.tween_property(ring, "scale", Vector2.ONE, 0.18)
	var mv := InputEventMouseMotion.new()
	mv.position = p
	Input.parse_input_event(mv)
	var down := InputEventMouseButton.new()
	down.button_index = MOUSE_BUTTON_LEFT
	down.pressed = true
	down.position = p
	Input.parse_input_event(down)
	await wait(0.09)
	var up := InputEventMouseButton.new()
	up.button_index = MOUSE_BUTTON_LEFT
	up.pressed = false
	up.position = p
	Input.parse_input_event(up)

func tap(id: String, after := 1.0) -> void:
	var c := find(id)
	if c == null:
		push_warning("demo: target not found: " + id)
		await wait(after)
		return
	var p := point_of(c)
	await move_to(p)
	await click_at(p)
	await wait(after)
	if OS.get_environment("DEMO_SHOTS") != "":
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_jpg(OS.get_environment("DEMO_SHOTS").path_join("%03d_%s.jpg" % [_n, id]))
		_n += 1

func slide(id: String, values: Array) -> void:
	var s := find(id) as HSlider
	if s == null:
		push_warning("demo: slider not found: " + id)
		return
	var r := Rect2(s.get_global_transform_with_canvas() * Vector2.ZERO, s.size)
	var xof := func(v: float) -> Vector2: return Vector2(r.position.x + 15 + (r.size.x - 30) * inverse_lerp(s.min_value, s.max_value, v), r.position.y + r.size.y / 2)
	await move_to(xof.call(s.value))
	for v in values:
		var tw := create_tween()
		tw.tween_property(s, "value", v, 0.7).set_trans(Tween.TRANS_SINE)
		tw.parallel().tween_property(finger, "position", xof.call(v), 0.7).set_trans(Tween.TRANS_SINE)
		await tw.finished
		await wait(0.3)

func scene() -> Node:
	return get_tree().current_scene

## DEMO_SCREEN=lobby | settings:<tab> | settings:<tab>:<sub> — jump straight to one screen and save a shot.
func _screen(spec: String) -> void:
	Game.profile = {"type": "guest", "id": "5419827630", "name": "صقر_العراق", "country": "IQ", "level": 72, "coins": 6320, "gems": 12450, "tickets": 0, "rank_pts": 5320, "tutorial_done": true, "look": {"gender": "m", "face": 0, "outfit3d": "blackops", "visor": "purple"}}
	Game.goto("res://scenes/Lobby.tscn")
	await wait(2.5)
	var parts := spec.split(":")
	if parts[0] == "settings":
		scene().open_settings(int(parts[1]), false)
		await wait(0.8)
		if parts.size() > 2:
			await tap("sub_" + parts[2], 0.8)
		if parts.size() > 3:
			for t in parts[3].split(","):
				await _step(t)
	elif parts[0] == "tap":
		await tap(parts[1], 1.5)
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_jpg(OS.get_environment("DEMO_OUT"))
	get_tree().quit()

## Demo step: "id" taps, "field=text" types into a LineEdit, "code_field=CODE" types the live code.
func _step(t: String) -> void:
	if t.contains("="):
		var kv := t.split("=")
		var f := find(kv[0]) as LineEdit
		if f:
			var v: String = kv[1]
			if v == "CODE":
				var sp := find_settings()
				v = sp.current_code() if sp else ""
			f.text = v
		await wait(0.4)
	else:
		await tap(t, 1.0)

func find_settings() -> Node:
	for n in get_tree().root.find_children("*", "Control", true, false):
		if n.has_method("current_code"):
			return n
	return null

func _run() -> void:
	if OS.get_environment("DEMO_SCREEN") != "":
		await _screen(OS.get_environment("DEMO_SCREEN"))
		return
	# 1 — splash
	await wait(4.8)
	await move_to(Vector2(get_viewport().get_visible_rect().size.x / 2, 760))
	await click_at(finger.position)
	await wait(3.0)
	# 2 — login: guest without agreeing → error, then the social buttons, then agree + guest
	await tap("guest", 2.0)
	await tap("agree", 0.8)
	await tap("login_facebook", 2.2)
	await tap("guest", 4.2)
	# 3 — registration
	await tap("name", 0.4)
	var txt := "صقر_العراق"
	for i in txt.length():
		scene().set_name_text(txt.substr(0, i + 1))
		Game.play("click", -16.0, 1.6)
		await wait(0.16)
	await wait(0.8)
	await tap("country", 1.2)
	await tap("country_IQ", 1.0)
	await tap("next", 2.4)
	# 4 — character creator
	await tap("tab_1", 1.0)
	await tap("face_1", 0.9)
	await tap("face_2", 0.9)
	await tap("face_4", 0.9)
	await tap("face_7", 1.0)
	await tap("tab_0", 0.8)
	await tap("gender_f", 1.2)
	await tap("tab_1", 0.8)
	await tap("face_1", 0.9)
	await tap("face_4", 0.9)
	await tap("face_0", 1.0)
	await tap("tab_0", 0.8)
	await tap("gender_m", 1.0)
	await tap("tab_1", 0.8)
	await tap("face_0", 1.0)
	await tap("tab_2", 1.0)
	await tap("outfit_woodland", 2.2)
	await tap("outfit_arctic", 2.2)
	await tap("outfit_blackops", 2.0)
	await tap("tab_3", 1.0)
	await tap("visor_blue", 1.6)
	await tap("visor_green", 1.6)
	await tap("create", 1.6)
	await tap("confirm_yes", 4.0)
	if OS.get_environment("DEMO_SHORT") != "":
		await wait(3.0)
		await tap("bar_inv", 2.0)
		get_tree().quit()
		return
	# 5 — lobby tutorial
	for i in 10:
		await wait(1.9)
		await tap("tut_next", 0.2)
	await wait(2.2)
	# 6 — map & mode
	await tap("map", 1.2)
	var seg := find("mode_seg")
	if seg:
		var b: Control = seg.get_child(1)
		await move_to(point_of(b))
		await click_at(point_of(b))
		await wait(1.3)
	await tap("modal_close", 1.2)
	# 7 — weapons & vehicles
	await tap("bar_more", 1.2)
	await tap("more_1", 1.6)
	await tap("item_2", 1.5)
	await tap("item_5", 1.5)
	await tap("item_3", 1.3)
	await tap("gallery_close", 1.0)
	await tap("bar_more", 1.2)
	await tap("more_2", 1.6)
	await tap("item_2", 1.5)
	await tap("gallery_close", 1.0)
	# 8 — inventory: free outfits, items, crate
	await tap("bar_inv", 2.0)
	await tap("card_woodland", 1.4)
	await tap("locker_action", 2.2)
	await tap("ltab_2", 1.2)
	await tap("card_crate", 1.0)
	await tap("locker_action", 4.0)
	await tap("crate_ok", 1.2)
	await tap("locker_close", 1.2)
	await tap("bar_more", 1.2)
	await tap("more_3", 2.0)
	await tap("card_gold", 1.6)
	await tap("locker_close", 1.2)
	# 9 — settings, every tab
	await tap("settings", 1.6)
	await tap("stab_2", 1.4)
	await tap("seg_gfx_quality_4", 0.8)
	await tap("style_1", 1.0)
	await tap("compare", 1.4)
	await tap("style_0", 0.6)
	await tap("stab_3", 1.4)
	await slide("sl_cam50", [160, 130])
	await tap("seg_gyro_mode_2", 1.0)
	await tap("stab_1", 1.4)
	await tap("layout_1", 1.0)
	await tap("layout_0", 0.8)
	await tap("hud_edit", 1.6)
	await tap("hud_close", 0.8)
	await tap("stab_9", 1.4)
	await tap("link_add", 1.2)
	await tap("link_email", 1.2)
	await _step("verify_field=player@mail.com")
	await tap("verify_send", 1.4)
	await _step("code_field=CODE")
	await tap("code_ok", 1.4)
	await tap("success_ok", 1.4)
	for i in [0, 4, 5, 6, 7, 8, 10, 11]:
		await tap("stab_%d" % i, 1.2)
	await tap("apply", 1.0)
	await tap("settings_close", 1.0)
	# 10 — start a match
	await tap("start", 6.5)
	await wait(1.0)
	get_tree().quit()
