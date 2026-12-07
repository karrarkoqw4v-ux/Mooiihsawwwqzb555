extends Control
## Full-screen HUD layout editor: drag the battle buttons, change size and
## opacity of the selected one, then save. Saved as
## Game.settings.hud_layout = {id: [x, y, scale, alpha]} in 1672×941 design space.

var layout_index := 0
var on_saved: Callable

const BTNS := ["joystick", "fire", "fire_l", "aim", "jump", "crouch", "prone", "reload"]
const ICONS := {"joystick": "", "fire": "fire", "fire_l": "fire", "aim": "crosshair", "jump": "arrow_r", "crouch": "crouch", "prone": "run", "reload": "refresh"}
const RADIUS := {"joystick": 110.0, "fire": 72.0, "fire_l": 54.0, "aim": 50.0, "jump": 46.0, "crouch": 44.0, "prone": 44.0, "reload": 40.0}

## Default positions per layout (design space). Missing ids = not shown in that layout.
static func defaults(layout: int) -> Dictionary:
	var d := {
		"joystick": [250.0, 690.0, 1.0, 0.8],
		"fire": [1450.0, 680.0, 1.0, 0.85],
		"aim": [1500.0, 450.0, 1.0, 0.8],
		"jump": [1580.0, 820.0, 1.0, 0.8],
		"crouch": [1340.0, 840.0, 1.0, 0.8],
		"prone": [1460.0, 870.0, 1.0, 0.8],
		"reload": [1240.0, 760.0, 1.0, 0.8],
	}
	if layout != 1:
		d["fire_l"] = [130.0, 420.0, 1.0, 0.8]
	if layout == 2:
		d["aim"] = [1300.0, 560.0, 1.0, 0.8]
		d["jump"] = [1590.0, 560.0, 1.0, 0.8]
	return d

static func merged(layout: int, hud_layout: Dictionary) -> Dictionary:
	var d := defaults(layout)
	for k in hud_layout:
		if d.has(k):
			d[k] = hud_layout[k]
	return d

static func _circle(parent: Control, id: String, c: Vector2, rad: float, alpha: float) -> Panel:
	var p := Panel.new()
	p.add_theme_stylebox_override("panel", UI.sb(Color(0, 0, 0, 0.35), Color(1, 1, 1, 0.75), 2, int(rad)))
	p.position = c - Vector2(rad, rad)
	p.size = Vector2(rad * 2, rad * 2)
	p.modulate.a = alpha
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var ic: String = ICONS[id]
	if ic != "":
		p.add_child(UI.icon("res://assets/icons/%s.svg" % ic, Rect2(rad * 0.45, rad * 0.45, rad * 1.1, rad * 1.1)))
	else:
		var dot := Panel.new()
		dot.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.75), Color.TRANSPARENT, 0, int(rad * 0.4)))
		dot.position = Vector2(rad * 0.6, rad * 0.6)
		dot.size = Vector2(rad * 0.8, rad * 0.8)
		dot.mouse_filter = Control.MOUSE_FILTER_IGNORE
		p.add_child(dot)
	parent.add_child(p)
	return p

## Mini preview of the layout inside any box.
static func draw_preview(box: Control, layout: int, hud_layout: Dictionary) -> void:
	var s := minf(box.size.x / 1672.0, box.size.y / 941.0)
	var off := (box.size - Vector2(1672, 941) * s) / 2
	var d := merged(layout, hud_layout)
	for id in d:
		var v: Array = d[id]
		_circle(box, id, off + Vector2(v[0], v[1]) * s, RADIUS[id] * float(v[2]) * s, float(v[3]))

# ---------------------------------------------------------------------
var data := {}
var nodes := {}
var sel := ""
var drag := ""
var size_sl: HSlider
var alpha_sl: HSlider
var sel_lbl: Label
var sc := 1.0
var off := Vector2.ZERO

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	var vs := get_parent_area_size()
	sc = minf(vs.x / 1672.0, vs.y / 941.0)
	off = (vs - Vector2(1672, 941) * sc) / 2
	var bgc := ColorRect.new()
	bgc.color = Color.BLACK
	bgc.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bgc.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bgc)
	var img := TextureRect.new()
	img.texture = load("res://assets/lobby2/fps.jpg")
	img.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	img.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	img.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	img.modulate = Color(0.75, 0.75, 0.8)
	img.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(img)
	data = merged(layout_index, Game.settings.get("hud_layout", {}))
	for id in data:
		data[id] = (data[id] as Array).duplicate()
	_rebuild()
	# toolbar
	var bar := UI.glass(self, Color(0.05, 0.045, 0.09, 0.92), Color(0.7, 0.5, 1, 0.5), 12)
	bar.position = Vector2(vs.x / 2 - 520, 14)
	bar.size = Vector2(1040, 72)
	sel_lbl = UI.label(Game.L("اختر زراً لتعديله", "Pick a button"), 19, 800)
	sel_lbl.position = Vector2(16, 20)
	sel_lbl.size = Vector2(190, 32)
	sel_lbl.clip_text = true
	bar.add_child(sel_lbl)
	var l1 := UI.label(Game.L("الحجم", "Size"), 16, 700, Color(1, 1, 1, 0.8))
	l1.position = Vector2(214, 24)
	bar.add_child(l1)
	size_sl = UI.slider(bar, 1.0, 0.6, 1.6, 0.05)
	size_sl.position = Vector2(270, 22)
	size_sl.size = Vector2(170, 28)
	size_sl.value_changed.connect(func(v):
		if sel != "":
			data[sel][2] = v
			_rebuild())
	var l2 := UI.label(Game.L("الشفافية", "Opacity"), 16, 700, Color(1, 1, 1, 0.8))
	l2.position = Vector2(456, 24)
	bar.add_child(l2)
	alpha_sl = UI.slider(bar, 0.8, 0.2, 1.0, 0.05)
	alpha_sl.position = Vector2(530, 22)
	alpha_sl.size = Vector2(150, 28)
	alpha_sl.value_changed.connect(func(v):
		if sel != "":
			data[sel][3] = v
			_rebuild())
	var rs := UI.btn(bar, Game.L("افتراضي", "Default"), Vector2(110, 52), "glass", "", 18)
	rs.position = Vector2(696, 10)
	rs.pressed.connect(func():
		data = defaults(layout_index)
		_rebuild())
	var ok := UI.btn(bar, Game.L("حفظ", "Save"), Vector2(110, 52), "primary", "", 19)
	ok.position = Vector2(812, 10)
	ok.set_meta("demo", "hud_save")
	ok.pressed.connect(_save)
	var x := UI.btn(bar, Game.L("إغلاق", "Close"), Vector2(100, 52), "glass", "", 18)
	x.position = Vector2(928, 10)
	x.pressed.connect(queue_free)
	x.set_meta("demo", "hud_close")
	_select("")

func _rebuild() -> void:
	for n in nodes.values():
		n.queue_free()
	nodes = {}
	for id in data:
		var v: Array = data[id]
		var p := _circle(self, id, off + Vector2(v[0], v[1]) * sc, RADIUS[id] * float(v[2]) * sc, float(v[3]))
		if id == sel:
			p.add_theme_stylebox_override("panel", UI.sb(Color(0.4, 0.15, 0.8, 0.45), Color(0.85, 0.7, 1), 3, int(p.size.x / 2)))
		move_child(p, 2)
		nodes[id] = p

func _select(id: String) -> void:
	sel = id
	var on := id != ""
	size_sl.editable = on
	alpha_sl.editable = on
	if on:
		size_sl.set_value_no_signal(float(data[id][2]))
		alpha_sl.set_value_no_signal(float(data[id][3]))
	sel_lbl.text = _name(id) if on else Game.L("اختر زراً لتعديله", "Pick a button")
	_rebuild()

func _name(id: String) -> String:
	var n := {"joystick": Game.L("عصا الحركة", "Joystick"), "fire": Game.L("زر الإطلاق", "Fire"), "fire_l": Game.L("إطلاق يسار", "Left fire"), "aim": Game.L("التصويب", "Aim"), "jump": Game.L("القفز", "Jump"), "crouch": Game.L("الانحناء", "Crouch"), "prone": Game.L("الانبطاح", "Prone"), "reload": Game.L("إعادة التعبئة", "Reload")}
	return n.get(id, id)

func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT:
		if e.pressed:
			var hit := ""
			for id in nodes:
				var p: Panel = nodes[id]
				if (e.position - (p.position + p.size / 2)).length() <= p.size.x / 2 + 8:
					hit = id
			drag = hit
			_select(hit)
		else:
			drag = ""
	elif e is InputEventMouseMotion and drag != "":
		var v: Array = data[drag]
		v[0] = clampf(float(v[0]) + e.relative.x / sc, 40, 1632)
		v[1] = clampf(float(v[1]) + e.relative.y / sc, 100, 900)
		var p: Panel = nodes[drag]
		p.position += e.relative

func _save() -> void:
	Game.set_setting("hud_layout", data.duplicate(true))
	Game.toast(Game.L("تم حفظ ترتيب الأزرار", "Button layout saved"))
	if on_saved.is_valid():
		on_saved.call()
	queue_free()
