class_name TouchControls
extends Control
## Multi-touch mobile controls + battle HUD. Button positions, size and opacity
## come from the player's HUD layout (Settings → Controls → Edit HUD).
## Also accepts a real mouse/keyboard (desktop testing) and a gamepad.

const HudEditor := preload("res://scripts/hud_editor.gd")
const P := Color(0.55, 0.22, 1.0)

var battle: Node
var player: Soldier
var W := 1672.0
var H := 941.0

var btns := {}          # id -> Control
var held := {}          # id -> touch index
var stick_touch := -1
var stick_origin := Vector2.ZERO
var stick_vec := Vector2.ZERO
var stick_base: Panel
var stick_knob: Panel
var stick_home := Vector2.ZERO
var stick_r := 110.0
var look_touches := {}  # index -> last pos
var look_delta := Vector2.ZERO
var mouse_look := false

# HUD nodes
var hp_bar: TextureRect
var hp_fill: ColorRect
var armor_fill: ColorRect
var hp_lbl: Label
var ammo_lbl: Label
var alive_lbl: Label
var kills_lbl: Label
var zone_lbl: Label
var center_msg: Label
var feed: VBoxContainer
var compass: Control
var minimap: Control
var slot_cards: Array[Button] = []
var interact_btn: Button
var plane_btn: Button
var chute_btn: Button
var hit_marker: Control
var crosshair: Control
var scope_overlay: Control
var dmg_flash: ColorRect
var heal_lbl: Label
var big_map: Control
var move_vector_override := Vector2.ZERO   # used by the automated test driver

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	W = get_viewport_rect().size.x
	H = get_viewport_rect().size.y
	_build_hud()
	_build_buttons()

func _pos(p: Vector2) -> Vector2:
	return Vector2(p.x if p.x < 836 else p.x + (W - 1672), p.y + (H - 941) if p.y > 470 else p.y)

# ---------------------------------------------------------------- buttons
func _circle(id: String, center: Vector2, r: float, icon: String, alpha := 0.85, text := "") -> Control:
	var c := Panel.new()
	c.add_theme_stylebox_override("panel", UI.sb(Color(0.02, 0.02, 0.05, 0.38), Color(1, 1, 1, 0.55), 2, int(r)))
	c.position = center - Vector2(r, r)
	c.size = Vector2(r * 2, r * 2)
	c.modulate.a = alpha
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	c.pivot_offset = Vector2(r, r)
	if icon != "":
		c.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2(r * 0.5, r * 0.5, r, r)))
	if text != "":
		var l := UI.fill_label(UI.label(text, int(clampf(r * 0.32, 14, 22)), 900), Rect2(0, r * 1.45, r * 2, r * 0.5))
		c.add_child(l)
	c.set_meta("r", r)
	c.set_meta("demo", "b_" + id)
	add_child(c)
	btns[id] = c
	return c

func _build_buttons() -> void:
	var lay := HudEditor.merged(int(Game.settings.get("ctl_layout", 0)), Game.settings.get("hud_layout", {}))
	var icons := {"fire": "shoot", "fire_l": "shoot", "aim": "crosshair", "jump": "chevrons", "crouch": "crouch", "prone": "prone", "reload": "refresh"}
	var hud_a := float(Game.settings.get("hud_alpha", 0.85))
	for id in lay:
		var v: Array = lay[id]
		var r: float = HudEditor.RADIUS[id] * float(v[2])
		var c := _pos(Vector2(v[0], v[1]))
		if id == "joystick":
			stick_home = c
			stick_r = r
			stick_base = Panel.new()
			stick_base.add_theme_stylebox_override("panel", UI.sb(Color(0, 0, 0, 0.25), Color(1, 1, 1, 0.45), 2, int(r)))
			stick_base.size = Vector2(r * 2, r * 2)
			stick_base.position = c - Vector2(r, r)
			stick_base.modulate.a = float(v[3]) * hud_a
			stick_base.mouse_filter = Control.MOUSE_FILTER_IGNORE
			add_child(stick_base)
			stick_knob = Panel.new()
			stick_knob.add_theme_stylebox_override("panel", UI.sb(Color(0.6, 0.35, 1, 0.55), Color(1, 1, 1, 0.8), 2, 40))
			stick_knob.size = Vector2(80, 80)
			stick_knob.position = c - Vector2(40, 40)
			stick_knob.mouse_filter = Control.MOUSE_FILTER_IGNORE
			stick_base.add_sibling(stick_knob)
			continue
		var label := ""
		_circle(id, c, r, icons[id], float(v[3]) * hud_a, label)
	if btns.has("jump"):
		(btns.jump.get_child(0) as TextureRect).rotation_degrees = -90
		(btns.jump.get_child(0) as TextureRect).pivot_offset = btns.jump.get_child(0).size / 2
	# heal + map + pause
	_circle("heal", _pos(Vector2(1110, 860)), 38, "plus", 0.9)
	heal_lbl = UI.fill_label(UI.label("0", 16, 900), Rect2(46, -6, 30, 24))
	btns.heal.add_child(heal_lbl)
	_circle("pause", Vector2(W - 44, 270), 28, "gear", 0.8)
	_circle("view", Vector2(W - 44, 340), 28, "view", 0.8)
	# contextual action (pick up / enter vehicle / exit)
	interact_btn = _pill(Rect2(_pos(Vector2(1180, 560)), Vector2(240, 58)), "")
	interact_btn.set_meta("demo", "b_interact")
	interact_btn.visible = false
	# drop phase
	plane_btn = _pill(Rect2(_pos(Vector2(1300, 520)), Vector2(250, 84)), Game.L("قفز", "JUMP"), true)
	plane_btn.set_meta("demo", "b_jump_plane")
	plane_btn.visible = false
	chute_btn = _pill(Rect2(_pos(Vector2(1300, 520)), Vector2(250, 84)), Game.L("فتح المظلة", "OPEN CHUTE"), true)
	chute_btn.set_meta("demo", "b_chute")
	chute_btn.visible = false
	# weapon slots
	for i in 2:
		var b := Button.new()
		UI.style_button(b, UI.sb(Color(0.03, 0.03, 0.06, 0.55), Color(1, 1, 1, 0.25), 1, 8))
		b.position = Vector2(W / 2 - 250 + i * 256, H - 168)
		b.size = Vector2(244, 54)
		b.focus_mode = Control.FOCUS_NONE
		b.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var l := UI.label("", 18, 800)
		l.name = "L"
		l.position = Vector2(10, 0)
		l.size = Vector2(224, 54)
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		b.add_child(l)
		b.set_meta("demo", "b_slot%d" % i)
		add_child(b)
		slot_cards.append(b)
		btns["slot%d" % i] = b

func _pill(r: Rect2, text: String, primary := false) -> Button:
	var b := Button.new()
	UI.style_button(b, UI.sb(P if primary else Color(0.04, 0.03, 0.08, 0.8), Color(0.85, 0.7, 1), 2, int(r.size.y / 2), Color(0.55, 0.2, 1, 0.5) if primary else Color.TRANSPARENT, 12 if primary else 0))
	b.position = r.position - r.size / 2
	b.size = r.size
	b.focus_mode = Control.FOCUS_NONE
	b.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := UI.fill_label(UI.label(text, 30 if primary else 22, 900), Rect2(0, 0, r.size.x, r.size.y))
	l.name = "L"
	b.add_child(l)
	add_child(b)
	return b

func set_interact(text: String) -> void:
	interact_btn.visible = text != ""
	(interact_btn.get_node("L") as Label).text = text

# ---------------------------------------------------------------- HUD
func _build_hud() -> void:
	dmg_flash = ColorRect.new()
	dmg_flash.color = Color(0.8, 0.05, 0.05, 0)
	dmg_flash.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	dmg_flash.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(dmg_flash)
	scope_overlay = _scope()
	scope_overlay.visible = false
	add_child(scope_overlay)
	crosshair = Control.new()
	crosshair.position = Vector2(W / 2, H / 2)
	crosshair.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for r in [Rect2(-1.5, -16, 3, 9), Rect2(-1.5, 7, 3, 9), Rect2(-16, -1.5, 9, 3), Rect2(7, -1.5, 9, 3), Rect2(-2, -2, 4, 4)]:
		var cr := ColorRect.new()
		cr.color = Color(1, 1, 1, 0.9)
		cr.position = r.position
		cr.size = r.size
		cr.mouse_filter = Control.MOUSE_FILTER_IGNORE
		crosshair.add_child(cr)
	add_child(crosshair)
	hit_marker = Control.new()
	hit_marker.position = Vector2(W / 2, H / 2)
	hit_marker.modulate.a = 0
	hit_marker.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for a in [45, 135, 225, 315]:
		var cr := ColorRect.new()
		cr.color = Color(1, 1, 1)
		cr.size = Vector2(12, 3)
		cr.position = Vector2(8, -1.5)
		cr.rotation_degrees = a
		cr.pivot_offset = Vector2(-8, 1.5)
		cr.mouse_filter = Control.MOUSE_FILTER_IGNORE
		hit_marker.add_child(cr)
	add_child(hit_marker)
	# top-left: alive / kills / zone
	var tl := UI.glass(self, Color(0.02, 0.02, 0.05, 0.55), Color(1, 1, 1, 0.12), 8)
	tl.position = Vector2(18, 14)
	tl.size = Vector2(300, 92)
	tl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	alive_lbl = _lbl(tl, Vector2(14, 6), 22)
	kills_lbl = _lbl(tl, Vector2(170, 6), 22)
	zone_lbl = _lbl(tl, Vector2(14, 48), 18, Color(0.85, 0.75, 1))
	# compass
	compass = Control.new()
	compass.position = Vector2(W / 2 - 260, 14)
	compass.size = Vector2(520, 44)
	compass.clip_contents = true
	compass.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(compass)
	var cbg := UI.glass(compass, Color(0.02, 0.02, 0.05, 0.45), Color(1, 1, 1, 0.1), 6)
	cbg.size = compass.size
	cbg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for k in 24:
		var deg := k * 15
		var names := {0: "N", 45: "NE", 90: "E", 135: "SE", 180: "S", 225: "SW", 270: "W", 315: "NW"}
		var t: String = names.get(deg, str(deg))
		var l := UI.label(t, 18 if names.has(deg) else 13, 900 if names.has(deg) else 600, Color(1, 0.85, 0.4) if deg == 0 else Color.WHITE)
		l.size = Vector2(60, 40)
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		l.set_meta("deg", deg)
		compass.add_child(l)
	var tick := ColorRect.new()
	tick.color = P
	tick.position = Vector2(259, 34)
	tick.size = Vector2(3, 10)
	compass.add_child(tick)
	# minimap
	minimap = MiniMap.new()
	minimap.battle = battle
	minimap.position = Vector2(W - 250, 14)
	minimap.size = Vector2(232, 232)
	add_child(minimap)
	minimap.set_meta("demo", "b_map")
	# kill feed
	feed = VBoxContainer.new()
	feed.position = Vector2(18, 140)
	feed.size = Vector2(460, 200)
	feed.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(feed)
	# HP + armour + ammo
	var hb := UI.glass(self, Color(0.02, 0.02, 0.05, 0.55), Color(1, 1, 1, 0.15), 6)
	hb.position = Vector2(W / 2 - 250, H - 98)
	hb.size = Vector2(500, 26)
	hb.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hp_fill = ColorRect.new()
	hp_fill.color = Color(0.92, 0.92, 0.95)
	hp_fill.position = Vector2(3, 3)
	hp_fill.size = Vector2(494, 20)
	hb.add_child(hp_fill)
	armor_fill = ColorRect.new()
	armor_fill.color = Color(0.45, 0.65, 1.0)
	armor_fill.position = Vector2(3, -8)
	armor_fill.size = Vector2(0, 5)
	hb.add_child(armor_fill)
	hp_lbl = UI.fill_label(UI.label("100", 16, 900, Color(0.1, 0.1, 0.12), false), Rect2(0, 0, 500, 26))
	hb.add_child(hp_lbl)
	ammo_lbl = UI.label("", 26, 900)
	ammo_lbl.position = Vector2(W / 2 - 100, H - 212)
	ammo_lbl.size = Vector2(200, 40)
	ammo_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	add_child(ammo_lbl)
	center_msg = UI.label("", 34, 900)
	center_msg.position = Vector2(0, 190)
	center_msg.size = Vector2(W, 60)
	center_msg.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	center_msg.modulate.a = 0
	add_child(center_msg)

func _lbl(p: Control, pos: Vector2, size: int, col := Color.WHITE) -> Label:
	var l := UI.label("", size, 900, col)
	l.position = pos
	l.size = Vector2(280, size + 16)
	p.add_child(l)
	return l

func _scope() -> Control:
	var c := Control.new()
	c.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var sh := ColorRect.new()
	sh.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	sh.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var mat := ShaderMaterial.new()
	mat.shader = Shader.new()
	mat.shader.code = """
shader_type canvas_item;
uniform vec2 res = vec2(1672.0, 941.0);
void fragment() {
	vec2 p = (UV - 0.5) * res / res.y;
	float d = length(p);
	float ring = smoothstep(0.43, 0.425, d);
	float cross = (step(abs(p.x), 0.0012) + step(abs(p.y), 0.0012)) * step(0.02, max(abs(p.x), abs(p.y)));
	float dot2 = smoothstep(0.006, 0.004, d);
	vec3 col = vec3(0.0);
	float a = 1.0 - ring;
	a = max(a, clamp(cross + dot2, 0.0, 1.0) * ring * 0.9);
	col = mix(col, vec3(0.9, 0.2, 0.3), dot2);
	a = max(a, smoothstep(0.43, 0.38, d) * smoothstep(0.3, 0.43, d) * 0.35);
	COLOR = vec4(col, a);
}
"""
	mat.set_shader_parameter("res", Vector2(W, H))
	sh.material = mat
	c.add_child(sh)
	return c

func flash_hit(kill := false, head := false) -> void:
	hit_marker.modulate = Color(1, 0.3, 0.3) if kill else (Color(1, 0.85, 0.3) if head else Color.WHITE)
	hit_marker.scale = Vector2.ONE * (1.6 if kill else 1.0)
	var tw := hit_marker.create_tween()
	tw.tween_property(hit_marker, "modulate:a", 0.0, 0.3)

func flash_damage() -> void:
	dmg_flash.color.a = 0.28
	dmg_flash.create_tween().tween_property(dmg_flash, "color:a", 0.0, 0.5)

func message(t: String, col := Color.WHITE, secs := 2.5) -> void:
	center_msg.text = t
	center_msg.add_theme_color_override("font_color", col)
	center_msg.modulate.a = 1
	var tw := center_msg.create_tween()
	tw.tween_interval(secs)
	tw.tween_property(center_msg, "modulate:a", 0.0, 0.5)

func add_feed(killer: String, victim: String, weapon: String, mine: bool) -> void:
	var row := UI.glass(feed, Color(0.25, 0.08, 0.5, 0.6) if mine else Color(0.02, 0.02, 0.05, 0.5), Color.TRANSPARENT, 4)
	row.custom_minimum_size = Vector2(440, 34)
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := UI.label("%s  [%s]  %s" % [killer, weapon, victim], 17, 800)
	l.position = Vector2(10, 4)
	l.size = Vector2(420, 26)
	l.clip_text = true
	row.add_child(l)
	if feed.get_child_count() > 4:
		feed.get_child(0).queue_free()
	var tw := row.create_tween()
	tw.tween_interval(6.0)
	tw.tween_property(row, "modulate:a", 0.0, 0.6)
	tw.tween_callback(row.queue_free)

# ---------------------------------------------------------------- update
func refresh(delta: float) -> void:
	if player == null:
		return
	var st := player.state
	var ground := st == Soldier.S.GROUND
	var veh := st == Soldier.S.VEHICLE
	for id in ["fire", "fire_l", "aim", "crouch", "prone", "reload", "heal", "slot0", "slot1"]:
		if btns.has(id):
			btns[id].visible = ground
	if btns.has("jump"):
		btns.jump.visible = ground or veh
	crosshair.visible = ground and not scope_overlay.visible and not battle.aiming
	plane_btn.visible = st == Soldier.S.PLANE and battle.can_jump()
	chute_btn.visible = st == Soldier.S.FALL
	var hp := player.hp / 100.0
	hp_fill.size.x = 494 * hp
	hp_fill.color = Color(0.92, 0.92, 0.95) if hp > 0.5 else (Color(1, 0.75, 0.3) if hp > 0.25 else Color(1, 0.3, 0.3))
	armor_fill.size.x = 494 * player.armor / 100.0
	hp_lbl.text = str(roundi(player.hp))
	heal_lbl.text = str(player.heals)
	var d := player.wdef()
	if d.is_empty():
		ammo_lbl.text = ""
	elif player.reloading > 0:
		ammo_lbl.text = Game.L("إعادة تعبئة…", "Reloading…")
	else:
		ammo_lbl.text = "%d / %d" % [player.ammo[player.cur], player.reserve[d.kind]]
	for i in 2:
		var id: String = player.slots[i]
		var on := i == player.cur
		(slot_cards[i].get_node("L") as Label).text = (Weapons.name_of(id) if id != "" else Game.L("فارغ", "Empty"))
		UI.style_button(slot_cards[i], UI.sb(Color(0.3, 0.1, 0.6, 0.7) if on else Color(0.03, 0.03, 0.06, 0.55), Color(0.85, 0.7, 1) if on else Color(1, 1, 1, 0.25), 2 if on else 1, 8))
	alive_lbl.text = Game.L("الأحياء %d", "Alive %d") % battle.alive_count()
	kills_lbl.text = Game.L("قتلى %d", "Kills %d") % player.kills
	zone_lbl.text = battle.zone_text()
	# compass
	var heading := fposmod(rad_to_deg(-player.yaw), 360.0)
	for l in compass.get_children():
		if l.has_meta("deg"):
			var dd := angle_difference(deg_to_rad(heading), deg_to_rad(float(l.get_meta("deg"))))
			l.position.x = 260 + rad_to_deg(dd) * 3.2 - 30
			l.visible = absf(rad_to_deg(dd)) < 85
	minimap.queue_redraw()
	# jump button doubles as brake in vehicles
	_stick_visual()

func _stick_visual() -> void:
	var c := stick_home if stick_touch < 0 or Game.settings.get("joystick_fixed", false) else stick_origin
	stick_base.position = c - Vector2(stick_r, stick_r)
	stick_knob.position = c + stick_vec * stick_r * 0.6 - Vector2(40, 40)

# ---------------------------------------------------------------- input
func _hit_button(p: Vector2) -> String:
	for id in btns:
		var c: Control = btns[id]
		if not c.visible:
			continue
		if c is Panel:
			var r: float = c.get_meta("r", c.size.x / 2)
			if p.distance_to(c.position + c.size / 2) <= r + 10:
				return id
		elif Rect2(c.position, c.size).grow(6).has_point(p):
			return id
	for b in [interact_btn, plane_btn, chute_btn]:
		if b.visible and Rect2(b.position, b.size).grow(8).has_point(p):
			return {interact_btn: "interact", plane_btn: "plane", chute_btn: "chute"}[b]
	if minimap.visible and Rect2(minimap.position, minimap.size).has_point(p):
		return "map"
	return ""

func _input(e: InputEvent) -> void:
	if not is_visible_in_tree() or battle == null:
		return
	if e is InputEventScreenTouch:
		var p := (make_input_local(e) as InputEventScreenTouch).position
		_touch(e.index, p, e.pressed)
	elif e is InputEventScreenDrag:
		var p := (make_input_local(e) as InputEventScreenDrag).position
		_drag(e.index, p, e.relative)
	elif e is InputEventMouseButton and e.device != InputEvent.DEVICE_ID_EMULATION and e.button_index == MOUSE_BUTTON_LEFT:
		var p := (make_input_local(e) as InputEventMouseButton).position
		_touch(0, p, e.pressed)
	elif e is InputEventMouseMotion and e.device != InputEvent.DEVICE_ID_EMULATION and (e.button_mask & MOUSE_BUTTON_MASK_LEFT):
		var p := (make_input_local(e) as InputEventMouseMotion).position
		_drag(0, p, e.relative)

func _touch(idx: int, p: Vector2, pressed: bool) -> void:
	if pressed:
		var id := _hit_button(p)
		if id != "":
			held[id] = idx
			_press(id, true)
			if id == "fire" or id == "fire_l":
				look_touches[idx] = p    # PUBG-style: drag the fire button to aim
			var c: Control = btns.get(id)
			if c:
				c.scale = Vector2(0.92, 0.92)
			return
		if p.x < W * 0.42 and p.y > 260 and stick_touch < 0:
			stick_touch = idx
			stick_origin = p
			stick_vec = Vector2.ZERO
			return
		look_touches[idx] = p
	else:
		for id in held.keys():
			if held[id] == idx:
				held.erase(id)
				_press(id, false)
				var c: Control = btns.get(id)
				if c:
					c.scale = Vector2.ONE
		if idx == stick_touch:
			stick_touch = -1
			stick_vec = Vector2.ZERO
		look_touches.erase(idx)

func _drag(idx: int, p: Vector2, rel: Vector2) -> void:
	if idx == stick_touch:
		var o := stick_home if Game.settings.get("joystick_fixed", false) else stick_origin
		var v := (p - o) / stick_r
		stick_vec = v.limit_length(1.0)
		return
	if look_touches.has(idx):
		look_delta += rel
		look_touches[idx] = p

func _press(id: String, down: bool) -> void:
	battle.on_button(id, down)

## Movement vector: x right, y forward.
func move_vector() -> Vector2:
	var v := Vector2(stick_vec.x, -stick_vec.y)
	var k := Vector2(Input.get_action_strength("ui_right") - Input.get_action_strength("ui_left"), Input.get_action_strength("ui_up") - Input.get_action_strength("ui_down"))
	for key in [[KEY_D, Vector2(1, 0)], [KEY_A, Vector2(-1, 0)], [KEY_W, Vector2(0, 1)], [KEY_S, Vector2(0, -1)]]:
		if Input.is_physical_key_pressed(key[0]):
			k += key[1]
	var pad := Vector2(Input.get_joy_axis(0, JOY_AXIS_LEFT_X), -Input.get_joy_axis(0, JOY_AXIS_LEFT_Y))
	if pad.length() > 0.2:
		k += pad
	return (v + k + move_vector_override).limit_length(1.0)

func take_look() -> Vector2:
	var d := look_delta
	look_delta = Vector2.ZERO
	var pad := Vector2(Input.get_joy_axis(0, JOY_AXIS_RIGHT_X), Input.get_joy_axis(0, JOY_AXIS_RIGHT_Y))
	if pad.length() > 0.15:
		d += pad * 14.0
	return d

# =====================================================================
class MiniMap extends Control:
	var battle: Node
	var tex: Texture2D
	var zoom := 3.0
	func _ready() -> void:
		clip_contents = true
		mouse_filter = Control.MOUSE_FILTER_IGNORE
	func _draw() -> void:
		if battle == null or battle.map_tex == null:
			return
		var ws := World.SIZE
		var p: Soldier = battle.player
		var center := Vector2(p.global_position.x, p.global_position.z) if p and zoom > 1.0 else Vector2.ZERO
		var view := ws / zoom
		var s := size.x / view
		var to := func(w: Vector2) -> Vector2: return (w - center) * s + size / 2
		draw_rect(Rect2(Vector2.ZERO, size), Color(0, 0, 0, 0.6))
		var tl: Vector2 = to.call(Vector2(-ws / 2, -ws / 2))
		draw_texture_rect(battle.map_tex, Rect2(tl, Vector2(ws, ws) * s), false, Color(1, 1, 1, 0.92))
		if battle.zone_r > 0:
			draw_arc(to.call(battle.zone_c), battle.zone_r * s, 0, TAU, 64, Color(0.75, 0.5, 1), 2.0)
			draw_arc(to.call(battle.zone_next_c), battle.zone_next_r * s, 0, TAU, 64, Color(1, 1, 1, 0.9), 1.5)
		if battle.plane_path.size() == 2 and p and p.state == Soldier.S.PLANE:
			draw_line(to.call(battle.plane_path[0]), to.call(battle.plane_path[1]), Color(1, 0.85, 0.3, 0.8), 2.0)
		for m in battle.teammates():
			var tm: Soldier = m
			if tm != p and tm.state != Soldier.S.DEAD:
				draw_circle(to.call(Vector2(tm.global_position.x, tm.global_position.z)), 5, Color(0.3, 0.9, 1))
		if p:
			var c: Vector2 = to.call(Vector2(p.global_position.x, p.global_position.z))
			var f := Vector2(sin(-p.yaw), -cos(-p.yaw))
			var pts := PackedVector2Array([c + f * 10, c + f.rotated(2.5) * 7, c + f.rotated(-2.5) * 7])
			draw_colored_polygon(pts, Color(1, 0.85, 0.3))
		draw_rect(Rect2(Vector2.ZERO, size), Color(1, 1, 1, 0.35), false, 2.0)
