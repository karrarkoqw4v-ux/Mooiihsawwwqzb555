class_name TouchControls
extends Control
## Multi-touch mobile controls + battle HUD. Every button AND panel takes its
## position, size, opacity, text size and visibility from the player's HUD
## layout (Settings → Controls → Edit HUD, or Menu → Edit HUD in a match),
## measured for the real phone screen by MobileUIMetrics (dp / sp, safe area,
## ≥ 48 dp touch targets). Also accepts mouse/keyboard (desktop) and a gamepad.

const M := preload("res://scripts/core/mobile_ui_metrics.gd")
const P := Color(0.98, 0.75, 0.12)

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
var nade_lbl: Label
var gear_lbl: Label
var bag_panel: Panel
var loot_panel: Panel          # coffin loot window (open_loot / close_loot)
var loot_items: Array = []     # live contents of the coffin being looted
var loot_cb: Callable          # called with an entry index, or -1 for "take all"
var loot_pos := Vector3.ZERO   # where the coffin lies, to close the window when walking away
var big_map: Control
var move_vector_override := Vector2.ZERO   # used by the automated test driver
var layout := {}        # id -> {x, y, s, a, t, v} (MobileUIMetrics)
var holders := {}       # panel id -> Control holding that panel
var hud_mode := "foot"  # foot | air | drive | ride (MobileUIMetrics.MODES)
var speedo := {}        # speedometer labels / bars

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	_build_all()
	_apply_mode()

func _build_all() -> void:
	W = get_viewport_rect().size.x
	H = get_viewport_rect().size.y
	layout = M.current()
	_build_hud()
	_build_buttons()

## Rebuilds the whole HUD (after the layout editor saved changes).
func rebuild() -> void:
	for c in get_children():
		remove_child(c)
		c.queue_free()
	btns = {}
	held = {}
	holders = {}
	slot_cards = []
	stick_touch = -1
	stick_vec = Vector2.ZERO
	look_touches = {}
	speedo = {}
	_build_all()
	_apply_mode()

## Text size (design units) for a label of element `id` drawn at `base`.
func _tf(id: String, base: float) -> int:
	if M.ELEMENTS.get(id, {}).get("kind", "") == "panel":
		return M.panel_font(id, base, layout.get(id, {}), get_viewport())
	var t: float = layout[id].t if layout.has(id) else 1.0
	return maxi(8, int(round(base * t * M.text_scale())))

## A panel holder: base-size Control the panel is built in; placed, scaled,
## faded and shown/hidden from the layout.
func _holder(id: String) -> Control:
	var h := Control.new()
	h.name = "hud_" + id
	h.size = M.SIZE[id]
	h.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(h)
	holders[id] = h
	return h

func _place_panels() -> void:
	for id in holders:
		var h: Control = holders[id]
		var rec: Dictionary = layout.get(id, {})
		if rec.is_empty():
			h.visible = false
			continue
		var r := M.element_rect(id, rec, get_viewport())
		h.scale = Vector2.ONE * M.panel_scale(id, rec, get_viewport())
		h.position = r.position
		h.modulate.a = float(rec.a) * float(Game.settings.get("hud_alpha", 1.0))
		h.visible = bool(rec.v)
		h.set_meta("hidden", not bool(rec.v))

func _shown(id: String) -> bool:
	var rec: Dictionary = layout.get(id, {})
	return rec.is_empty() or bool(rec.v)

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
	c.set_meta("touch_r", M.touch_radius(id, layout[id], get_viewport()) if layout.has(id) else r)
	c.set_meta("demo", "b_" + id)
	add_child(c)
	btns[id] = c
	return c

func _build_buttons() -> void:
	var icons := {"fire": "shoot", "fire_l": "shoot", "aim": "crosshair", "jump": "chevrons", "crouch": "crouch", "prone": "prone",
		"reload": "refresh", "heal": "plus", "pause": "gear", "view": "view", "peek_l": "lean_l", "peek_r": "lean_r",
		"grenade": "grenade", "bag": "bag"}
	var hud_a := float(Game.settings.get("hud_alpha", 1.0))
	var vp := get_viewport()
	for id in layout:
		if M.ELEMENTS[id].kind != "button":
			continue
		var rec: Dictionary = layout[id]
		var rect := M.element_rect(id, rec, vp)
		var r := rect.size.x / 2.0
		var c := rect.get_center()
		if id == "joystick":
			stick_home = c
			stick_r = r
			stick_base = Panel.new()
			stick_base.add_theme_stylebox_override("panel", UI.sb(Color(0, 0, 0, 0.25), Color(1, 1, 1, 0.45), 2, int(r)))
			stick_base.size = Vector2(r * 2, r * 2)
			stick_base.position = c - Vector2(r, r)
			stick_base.modulate.a = float(rec.a) * hud_a
			stick_base.mouse_filter = Control.MOUSE_FILTER_IGNORE
			stick_base.visible = bool(rec.v)
			add_child(stick_base)
			var kr := r * 0.36
			stick_knob = Panel.new()
			stick_knob.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.38), Color(1, 1, 1, 0.85), 2, int(kr)))
			stick_knob.size = Vector2(kr * 2, kr * 2)
			stick_knob.position = c - Vector2(kr, kr)
			stick_knob.mouse_filter = Control.MOUSE_FILTER_IGNORE
			stick_knob.visible = bool(rec.v)
			stick_base.add_sibling(stick_knob)
			continue
		var info: Dictionary = M.ELEMENTS[id]
		var b := _circle(id, c, r, icons.get(id, str(info.get("icon", ""))), float(rec.a) * hud_a)
		var cap := str(info.get("label", Game.L(str(info.get("label_ar", "")), str(info.get("label_en", "")))))
		if cap != "" and not info.has("icon"):
			var cl := UI.fill_label(UI.label(cap, maxi(M.font("small", clampf(r * 0.36, 13, 24), vp, float(rec.t)), 12), 900), Rect2(0, 0, r * 2, r * 2))
			cl.add_theme_constant_override("outline_size", 4)
			cl.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.6))
			b.add_child(cl)
		if id == "d_gas":
			b.add_theme_stylebox_override("panel", UI.sb(Color(0.25, 0.65, 0.3, 0.42), Color(0.75, 1, 0.8, 0.7), 2, int(r)))
		elif id == "d_brake":
			b.add_theme_stylebox_override("panel", UI.sb(Color(0.7, 0.15, 0.15, 0.42), Color(1, 0.75, 0.75, 0.7), 2, int(r)))
		elif id == "d_boost":
			b.add_theme_stylebox_override("panel", UI.sb(Color(0.15, 0.45, 0.9, 0.42), Color(0.7, 0.85, 1, 0.7), 2, int(r)))
		b.set_meta("hidden", not bool(rec.v))
		b.visible = bool(rec.v)
	if btns.has("jump"):
		(btns.jump.get_child(0) as TextureRect).rotation_degrees = -90
		(btns.jump.get_child(0) as TextureRect).pivot_offset = btns.jump.get_child(0).size / 2
	nade_lbl = Label.new()
	if btns.has("grenade"):
		var gr: float = btns.grenade.get_meta("r")
		nade_lbl = UI.fill_label(UI.label("0", _tf("heal", 16), 900), Rect2(gr * 1.2, -gr * 0.16, gr * 0.8, gr * 0.64))
		btns.grenade.add_child(nade_lbl)
	if btns.has("heal"):
		var hr: float = btns.heal.get_meta("r")
		heal_lbl = UI.fill_label(UI.label("0", _tf("heal", 16), 900), Rect2(hr * 1.2, -hr * 0.16, hr * 0.8, hr * 0.64))
		btns.heal.add_child(heal_lbl)
	else:
		heal_lbl = Label.new()
	# contextual action (pick up / enter vehicle / exit)
	interact_btn = _pill(Rect2(Vector2(120, 29), Vector2(240, 58)), "", false, _tf("interact", 22))
	var ih := _holder("interact")
	remove_child(interact_btn)
	ih.add_child(interact_btn)
	interact_btn.set_meta("demo", "b_interact")
	interact_btn.visible = false
	# drop phase
	plane_btn = _pill(Rect2(_pos(Vector2(1300, 520)), Vector2(250, 84)) , Game.L("قفز", "JUMP"), true, M.font("title", 30, get_viewport()))
	plane_btn.set_meta("demo", "b_jump_plane")
	plane_btn.visible = false
	chute_btn = _pill(Rect2(_pos(Vector2(1300, 520)), Vector2(250, 84)), Game.L("فتح المظلة", "OPEN CHUTE"), true, M.font("title", 30, get_viewport()))
	chute_btn.set_meta("demo", "b_chute")
	chute_btn.visible = false
	# weapon slots
	var sh := _holder("slots")
	for i in 2:
		var b := Button.new()
		UI.style_button(b, UI.sb(Color(0.03, 0.03, 0.06, 0.55), Color(1, 1, 1, 0.25), 1, 8))
		b.position = Vector2(i * 256, 0)
		b.size = Vector2(244, 54)
		b.focus_mode = Control.FOCUS_NONE
		b.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var l := UI.label("", _tf("slots", 18), 800)
		l.set_meta("fs", _tf("slots", 18))
		l.name = "L"
		l.position = Vector2(10, 0)
		l.size = Vector2(224, 54)
		l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		b.add_child(l)
		b.set_meta("demo", "b_slot%d" % i)
		sh.add_child(b)
		slot_cards.append(b)
		btns["slot%d" % i] = b
	_build_speedo()
	_place_panels()

## Speedometer (driver / passenger): km/h, gear, rev bar, nitro and car health.
func _build_speedo() -> void:
	var sp := _holder("speedo")
	var bg := UI.glass(sp, Color(0.02, 0.02, 0.05, 0.6), Color(1, 1, 1, 0.14), 10)
	bg.size = Vector2(300, 96)
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	speedo.kmh = _lbl(bg, Vector2(12, 2), _tf("speedo", 40), Color.WHITE, 140)
	speedo.unit = _lbl(bg, Vector2(150, 18), _tf("speedo", 15), Color(1, 1, 1, 0.65), 60)
	speedo.unit.text = Game.L("كم/س", "km/h")
	speedo.gear = _lbl(bg, Vector2(214, 4), _tf("speedo", 34), Color(1.0, 0.8, 0.24), 76)
	speedo.gear.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	for row in [["rpm", 62, Color(1, 0.55, 0.2)], ["nos", 74, Color(0.35, 0.65, 1)], ["car", 86, Color(0.5, 1, 0.6)]]:
		var back := ColorRect.new()
		back.color = Color(1, 1, 1, 0.12)
		back.position = Vector2(12, row[1])
		back.size = Vector2(276, 7)
		back.mouse_filter = Control.MOUSE_FILTER_IGNORE
		bg.add_child(back)
		var fill := ColorRect.new()
		fill.color = row[2]
		fill.position = back.position
		fill.size = Vector2(0, 7)
		fill.mouse_filter = Control.MOUSE_FILTER_IGNORE
		bg.add_child(fill)
		speedo[row[0]] = fill
	sp.visible = false

func _pill(r: Rect2, text: String, primary := false, font_size := 0) -> Button:
	var b := Button.new()
	UI.style_button(b, UI.sb(P if primary else Color(0.03, 0.03, 0.03, 0.7), Color(1, 0.92, 0.6) if primary else Color(1, 1, 1, 0.55), 2, int(r.size.y / 2), Color(0, 0, 0, 0.4) if primary else Color.TRANSPARENT, 8 if primary else 0))
	b.position = r.position - r.size / 2
	b.size = r.size
	b.focus_mode = Control.FOCUS_NONE
	b.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var fs := font_size if font_size > 0 else (30 if primary else 22)
	var l := UI.fill_label(UI.label(text, fs, 900), Rect2(0, 0, r.size.x, r.size.y))
	l.name = "L"
	l.set_meta("fs", fs)
	b.add_child(l)
	add_child(b)
	return b

func set_interact(text: String) -> void:
	interact_btn.visible = text != ""
	if holders.has("interact"):
		holders.interact.visible = M.in_mode("interact", hud_mode) and _shown("interact")
	var l := interact_btn.get_node("L") as Label
	M.fit_text(l, text, int(l.get_meta("fs", 22)))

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
	# under the minimap: ALIVE • KILLS, then the zone timer
	var tl := UI.glass(_holder("status"), Color(0.0, 0.0, 0.0, 0.6), Color(1, 1, 1, 0.1), 2)
	tl.position = Vector2.ZERO
	tl.size = Vector2(240, 84)
	tl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	alive_lbl = _lbl(tl, Vector2(8, 0), _tf("status", 22), Color.WHITE, 112)
	kills_lbl = _lbl(tl, Vector2(124, 0), _tf("status", 22), Color.WHITE, 108)
	zone_lbl = _lbl(tl, Vector2(8, 30), _tf("status", 15), Color(1.0, 0.8, 0.24), 224)
	gear_lbl = _lbl(tl, Vector2(8, 56), _tf("status", 14), Color(1, 1, 1, 0.8), 224)
	# compass
	compass = Control.new()
	compass.position = Vector2.ZERO
	compass.size = Vector2(520, 44)
	compass.clip_contents = true
	compass.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_holder("compass").add_child(compass)
	var cbg := UI.glass(compass, Color(0.02, 0.02, 0.05, 0.45), Color(1, 1, 1, 0.1), 6)
	cbg.size = compass.size
	cbg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for k in 24:
		var deg := k * 15
		var names := {0: "N", 45: "NE", 90: "E", 135: "SE", 180: "S", 225: "SW", 270: "W", 315: "NW"}
		var t: String = names.get(deg, str(deg))
		var l := UI.label(t, _tf("compass", 18 if names.has(deg) else 13), 900 if names.has(deg) else 600, Color(1, 0.85, 0.4) if deg == 0 else Color.WHITE)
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
	minimap.position = Vector2.ZERO
	minimap.size = Vector2(240, 200)
	_holder("minimap").add_child(minimap)
	minimap.set_meta("demo", "b_map")
	# kill feed
	feed = VBoxContainer.new()
	feed.position = Vector2.ZERO
	feed.size = Vector2(460, 200)
	feed.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_holder("feed").add_child(feed)
	# HP + armour + ammo
	var hb := UI.glass(_holder("health"), Color(0.02, 0.02, 0.05, 0.55), Color(1, 1, 1, 0.15), 6)
	hb.position = Vector2.ZERO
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
	hp_lbl = UI.fill_label(UI.label("100", _tf("health", 16), 900, Color(0.1, 0.1, 0.12), false), Rect2(0, 0, 500, 26))
	hb.add_child(hp_lbl)
	ammo_lbl = UI.label("", _tf("ammo", 26), 900)
	ammo_lbl.set_meta("fs", _tf("ammo", 26))
	ammo_lbl.position = Vector2.ZERO
	ammo_lbl.size = Vector2(200, 40)
	ammo_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	ammo_lbl.add_theme_constant_override("outline_size", 6)
	ammo_lbl.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.75))
	_holder("ammo").add_child(ammo_lbl)
	center_msg = UI.label("", M.font("title", 34, get_viewport()), 900)
	center_msg.add_theme_constant_override("outline_size", 8)
	center_msg.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.7))
	center_msg.position = Vector2(0, 190)
	center_msg.size = Vector2(W, 60)
	center_msg.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	center_msg.modulate.a = 0
	add_child(center_msg)

func _lbl(p: Control, pos: Vector2, size: int, col := Color.WHITE, width := 280.0) -> Label:
	var l := UI.label("", size, 900, col)
	l.position = pos
	l.size = Vector2(width, size + 16)
	l.set_meta("fs", size)
	l.add_theme_constant_override("outline_size", 5)
	l.add_theme_color_override("font_outline_color", Color(0, 0, 0, 0.6))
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
	var row := UI.glass(feed, Color(0.55, 0.4, 0.02, 0.65) if mine else Color(0.02, 0.02, 0.05, 0.5), Color.TRANSPARENT, 4)
	row.custom_minimum_size = Vector2(440, 34)
	row.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := UI.label("%s  [%s]  %s" % [killer, weapon, victim], _tf("feed", 17), 800)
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
	# automatic HUD switch: on foot / in the air / driving / passenger
	var mode := "foot" if ground else ("air" if st == Soldier.S.PLANE or st == Soldier.S.FALL or st == Soldier.S.CHUTE else ("drive" if veh and player.seat == 0 else ("ride" if veh else "foot")))
	if mode != hud_mode:
		hud_mode = mode
		_apply_mode()
	crosshair.visible = (ground or mode == "ride") and not scope_overlay.visible and not (battle.aiming and ground)
	if veh and holders.has("speedo") and holders.speedo.visible:
		var v = player.vehicle
		M.fit_text(speedo.kmh, str(roundi(v.speed_kmh())), int(speedo.kmh.get_meta("fs")))
		speedo.gear.text = v.gear_label()
		speedo.rpm.size.x = 276.0 * v.rpm_norm()
		speedo.nos.size.x = 276.0 * v.boost_norm()
		speedo.car.size.x = 276.0 * v.hp_norm()
		speedo.car.color = Color(0.5, 1, 0.6) if v.hp_norm() > 0.5 else (Color(1, 0.75, 0.3) if v.hp_norm() > 0.2 else Color(1, 0.3, 0.3))
	plane_btn.visible = st == Soldier.S.PLANE and battle.can_jump()
	chute_btn.visible = st == Soldier.S.FALL
	var hp := player.hp / 100.0
	hp_fill.size.x = 494 * hp
	hp_fill.color = Color(0.92, 0.92, 0.95) if hp > 0.5 else (Color(1, 0.75, 0.3) if hp > 0.25 else Color(1, 0.3, 0.3))
	armor_fill.size.x = 494 * clampf(player.armor / maxf(1.0, Soldier.GEAR_HP[maxi(player.vest_lv, 1)]), 0.0, 1.0)
	hp_lbl.text = str(roundi(player.hp))
	heal_lbl.text = str(player.heals)
	nade_lbl.text = str(player.grenades)
	M.fit_text(gear_lbl, Game.L("خوذة %d · درع %d · حقيبة %d", "H%d · V%d · B%d") % [player.helmet_lv, player.vest_lv, player.bag_lv], int(gear_lbl.get_meta("fs")))
	for k in [["peek_l", -1], ["peek_r", 1]]:
		if btns.has(k[0]):
			(btns[k[0]] as Control).self_modulate = P if player.lean == k[1] else Color.WHITE
	if bag_panel and bag_panel.visible:
		_fill_bag()
	var d := player.wdef()
	var afs: int = ammo_lbl.get_meta("fs", 26)
	if d.is_empty():
		M.fit_text(ammo_lbl, "", afs)
	elif player.reloading > 0:
		M.fit_text(ammo_lbl, Game.L("إعادة تعبئة…", "Reloading…"), afs)
	else:
		M.fit_text(ammo_lbl, "%d / %d" % [player.ammo[player.cur], player.reserve[d.kind]], afs)
	for i in 2:
		var id: String = player.slots[i]
		var on := i == player.cur
		var sl := slot_cards[i].get_node("L") as Label
		var txt := Game.L("فارغ", "Empty")
		if id != "":
			var wd: Dictionary = Weapons.DEFS[id]
			txt = "%s  •  %d/%d" % [Weapons.name_of(id), player.ammo[i], player.reserve[wd.kind]]
		M.fit_text(sl, txt, int(sl.get_meta("fs", 18)))
		UI.style_button(slot_cards[i], UI.sb(Color(0.0, 0.0, 0.0, 0.55) if on else Color(0.0, 0.0, 0.0, 0.3), Color(0.98, 0.75, 0.12) if on else Color(1, 1, 1, 0.3), 2 if on else 1, 4))
	M.fit_text(alive_lbl, Game.L("الأحياء %d", "Alive %d") % battle.alive_count(), int(alive_lbl.get_meta("fs")))
	M.fit_text(kills_lbl, Game.L("قتلى %d", "Kills %d") % player.kills, int(kills_lbl.get_meta("fs")))
	M.fit_text(zone_lbl, battle.zone_text(), int(zone_lbl.get_meta("fs")))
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

## Shows exactly the controls of the current situation (MobileUIMetrics.MODES).
func _apply_mode() -> void:
	for id in btns:
		if String(id).begins_with("slot"):
			continue
		var c: Control = btns[id]
		c.visible = M.in_mode(id, hud_mode) and not c.get_meta("hidden", false)
		if not c.visible and held.has(id):
			held.erase(id)
			_press(id, false)
			c.scale = Vector2.ONE
	for id in holders:
		var h: Control = holders[id]
		if id == "interact":
			continue      # set_interact decides
		h.visible = M.in_mode(id, hud_mode) and _shown(id)
	var stick_on := M.in_mode("joystick", hud_mode) and _shown("joystick")
	stick_base.visible = stick_on
	stick_knob.visible = stick_on
	if not stick_on:
		stick_touch = -1
		stick_vec = Vector2.ZERO

func _stick_visual() -> void:
	var c := stick_home if stick_touch < 0 or Game.settings.get("joystick_fixed", false) else stick_origin
	stick_base.position = c - Vector2(stick_r, stick_r)
	stick_knob.position = c + stick_vec * stick_r * 0.6 - stick_knob.size / 2

# ---------------------------------------------------------------- input
## Which control is under a touch. Round buttons use their touch radius
## (≥ 48 dp) and the NEAREST centre wins, so neighbouring buttons never steal
## each other's presses.
func _hit_button(p: Vector2) -> String:
	var best := ""
	var bd := INF
	for id in btns:
		var c: Control = btns[id]
		if not c.is_visible_in_tree():
			continue
		if c is Panel:
			var r: float = c.get_meta("touch_r", c.get_meta("r", c.size.x / 2))
			var d := p.distance_to(c.get_global_rect().get_center())
			if d <= r + 4 and d < bd:
				bd = d
				best = id
		elif best == "" and c.get_global_rect().grow(6).has_point(p):
			return id
	if best != "":
		return best
	for b in [interact_btn, plane_btn, chute_btn]:
		if b.is_visible_in_tree() and b.get_global_rect().grow(8).has_point(p):
			return {interact_btn: "interact", plane_btn: "plane", chute_btn: "chute"}[b]
	if minimap.is_visible_in_tree() and minimap.get_global_rect().has_point(p):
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
		if p.x < W * 0.42 and p.y > 260 and stick_touch < 0 and stick_base.visible:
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
			draw_arc(to.call(battle.zone_c), battle.zone_r * s, 0, TAU, 64, Color(0.3, 0.55, 1), 2.0)
			draw_arc(to.call(battle.zone_next_c), battle.zone_next_r * s, 0, TAU, 64, Color(1, 1, 1, 0.9), 1.5)
		if battle.plane_path.size() == 2 and p and p.state == Soldier.S.PLANE:
			draw_line(to.call(battle.plane_path[0]), to.call(battle.plane_path[1]), Color(1, 0.85, 0.3, 0.8), 2.0)
		for m in battle.teammates():
			var tm: Soldier = m
			if tm != p and tm.state != Soldier.S.DEAD:
				draw_circle(to.call(Vector2(tm.global_position.x, tm.global_position.z)), 5, Color(1.0, 0.8, 0.24))
		if p:
			var c: Vector2 = to.call(Vector2(p.global_position.x, p.global_position.z))
			var f := Vector2(sin(-p.yaw), -cos(-p.yaw))
			var pts := PackedVector2Array([c + f * 10, c + f.rotated(2.5) * 7, c + f.rotated(-2.5) * 7])
			draw_colored_polygon(pts, Color(1, 0.85, 0.3))
		draw_rect(Rect2(Vector2.ZERO, size), Color(1, 1, 1, 0.35), false, 2.0)


# ---------------------------------------------------------------- backpack
## Backpack sheet: what you wear and carry (tap the bag button again to close).
func toggle_bag() -> void:
	if bag_panel == null:
		bag_panel = Panel.new()
		bag_panel.add_theme_stylebox_override("panel", UI.sb(Color(0.12, 0.14, 0.17, 0.96), Color(1, 1, 1, 0.12), 1, 6))
		bag_panel.size = Vector2(420, 380)
		bag_panel.position = Vector2(40, 150)
		bag_panel.mouse_filter = Control.MOUSE_FILTER_IGNORE
		add_child(bag_panel)
		bag_panel.visible = false
	bag_panel.visible = not bag_panel.visible
	if bag_panel.visible:
		_fill_bag()

func _fill_bag() -> void:
	for c in bag_panel.get_children():
		c.queue_free()
	var t := UI.label(Game.L("الحقيبة", "Backpack") + "  Lv.%d" % player.bag_lv, 24, 900, P)
	t.position = Vector2(20, 12)
	t.size = Vector2(380, 36)
	bag_panel.add_child(t)
	var rows := [
		[Game.L("خوذة", "Helmet"), "Lv.%d  (%d)" % [player.helmet_lv, roundi(player.helmet_hp)]],
		[Game.L("درع", "Vest"), "Lv.%d  (%d)" % [player.vest_lv, roundi(player.armor)]],
		[Game.L("حقيبة علاج", "Med kits"), "%d / %d" % [player.heals, player.max_heals()]],
		[Game.L("قنابل", "Grenades"), "%d / %d" % [player.grenades, player.max_nades()]],
	]
	for kk in player.reserve:
		rows.append([Game.L("ذخيرة ", "Ammo ") + str(kk).to_upper(), str(player.reserve[kk])])
	for i in rows.size():
		var a := UI.label(rows[i][0], 19, 700, Color(1, 1, 1, 0.75))
		a.position = Vector2(20, 60 + i * 38)
		a.size = Vector2(200, 34)
		bag_panel.add_child(a)
		var b := UI.label(rows[i][1], 19, 900)
		b.position = Vector2(220, 60 + i * 38)
		b.size = Vector2(180, 34)
		b.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
		bag_panel.add_child(b)

## Opens the coffin loot window. items is the crate's live array; cb(idx) takes one
## entry (idx -1 takes everything). pos is the crate's position on the ground.
func open_loot(items: Array, cb: Callable, pos: Vector3) -> void:
	loot_items = items
	loot_cb = cb
	loot_pos = pos
	if loot_panel == null:
		loot_panel = Panel.new()
		loot_panel.add_theme_stylebox_override("panel", UI.sb(Color(0.12, 0.14, 0.17, 0.97), Color(0.45, 1.0, 0.5, 0.45), 2, 10))
		loot_panel.set_anchors_and_offsets_preset(Control.PRESET_CENTER)
		loot_panel.offset_left = -250
		loot_panel.offset_right = 250
		loot_panel.offset_top = -330
		loot_panel.offset_bottom = 330
		add_child(loot_panel)
	loot_panel.visible = true
	_fill_loot()

func close_loot() -> void:
	if loot_panel:
		loot_panel.visible = false
	loot_items = []
	loot_cb = Callable()

func is_loot_open() -> bool:
	return loot_panel != null and loot_panel.visible

func loot_source_near(p: Vector3, radius: float) -> bool:
	return loot_pos.distance_to(p) <= radius

## Rebuilds the window after the contents change.
func refresh_loot() -> void:
	if is_loot_open():
		_fill_loot()

func _on_loot_pick(idx: int) -> void:
	if loot_cb.is_valid():
		loot_cb.call(idx)
	if loot_panel and loot_panel.visible and not loot_items.is_empty():
		_fill_loot()

func _fill_loot() -> void:
	for c in loot_panel.get_children():
		c.queue_free()
	var title := UI.label(Game.L("تابوت الغنائم", "Loot coffin"), 26, 900, Color(0.45, 1.0, 0.5))
	title.position = Vector2(24, 14)
	title.size = Vector2(340, 40)
	loot_panel.add_child(title)
	var x := UI.btn(loot_panel, "✕", Vector2(56, 52), "dark", "", 26)
	x.position = Vector2(440, 8)
	x.pressed.connect(close_loot)
	var y := 66.0
	for i in loot_items.size():
		var row := UI.label(DeathCrate.entry_label(loot_items[i]), 20, 800)
		row.position = Vector2(24, y)
		row.size = Vector2(300, 40)
		row.clip_text = true
		loot_panel.add_child(row)
		var take := UI.btn(loot_panel, Game.L("أخذ", "Take"), Vector2(120, 40), "primary", "", 20)
		take.position = Vector2(340, y)
		take.pressed.connect(_on_loot_pick.bind(i))
		y += 46.0
	if loot_items.is_empty():
		var empty := UI.label(Game.L("فارغ", "Empty"), 22, 700, Color(1, 1, 1, 0.6))
		empty.position = Vector2(24, y)
		empty.size = Vector2(440, 40)
		loot_panel.add_child(empty)
	var all := UI.btn(loot_panel, Game.L("أخذ الكل", "Take all"), Vector2(452, 56), "primary", "", 24)
	all.position = Vector2(24, 596)
	all.disabled = loot_items.is_empty()
	all.pressed.connect(_on_loot_pick.bind(-1))
