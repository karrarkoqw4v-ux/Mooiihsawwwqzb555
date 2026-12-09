extends Control
## Full-screen HUD layout editor (Settings → Controls → Edit HUD, or the
## in-match menu). Shows every battle button and HUD panel exactly where the
## match will draw it on THIS screen (MobileUIMetrics: phone dp / sp sizes,
## safe area). Touch an element to select it, drag to move it, then adjust:
##   size 0.65–1.65× · opacity 25–100 % · text size 0.8–1.6× · show / hide
##   reset this element · reset everything · HUD size and text size for all
## Overlapping buttons are outlined in red with a warning. "Save" stores the
## layout in Game.settings (user://), so it survives restarts and new APKs.

const M := preload("res://scripts/core/mobile_ui_metrics.gd")

var layout_index := 0
var on_saved: Callable

# kept for old callers: radius table of the round buttons
const RADIUS := M.RADIUS

## Defaults / merge kept as wrappers so older code keeps working.
static func defaults(layout: int) -> Dictionary:
	return M.defaults(layout)

static func merged(layout: int, hud_layout: Dictionary) -> Dictionary:
	return M.merged(layout, hud_layout)

## Mini preview of a layout inside any box (settings page).
static func draw_preview(box: Control, layout: int, hud_layout: Dictionary) -> void:
	var s := minf(box.size.x / M.DESIGN.x, box.size.y / M.DESIGN.y)
	var off := (box.size - M.DESIGN * s) / 2
	var d := M.merged(layout, hud_layout)
	for id in d:
		var rec: Dictionary = d[id]
		if not rec.v or not M.in_mode(id, "foot"):
			continue
		var c: Vector2 = off + Vector2(rec.x, rec.y) * s
		var p := Panel.new()
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		p.modulate.a = float(rec.a)
		if M.ELEMENTS[id].kind == "button":
			var r: float = float(M.RADIUS[id]) * float(rec.s) * s
			p.add_theme_stylebox_override("panel", UI.sb(Color(0, 0, 0, 0.35), Color(1, 1, 1, 0.75), 1, int(r)))
			p.position = c - Vector2(r, r)
			p.size = Vector2(r, r) * 2
		else:
			var sz: Vector2 = M.SIZE[id] * float(rec.s) * s
			p.add_theme_stylebox_override("panel", UI.sb(Color(0, 0, 0, 0.3), Color(1, 1, 1, 0.4), 1, 3))
			p.position = c - sz / 2
			p.size = sz
		box.add_child(p)

# ---------------------------------------------------------------------
var data := {}
var nodes := {}          # id -> Panel
var sel := ""
var drag := ""
var hud_scale := 1.0
var hud_text := 1.0
var bar: Panel
var bar_top := true
var name_lbl: Label
var warn_lbl: Label
var sliders := {}        # key -> [HSlider, Label]
var vis_btn: Button
var vs := Vector2.ZERO
var _orig := {}          # global sizes before editing (restored on Close)
var mode := "foot"       # which HUD is being edited: foot | drive | ride
var mode_btn: Button
var steer_btn: Button
const EDIT_MODES := ["foot", "drive", "ride"]

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	mouse_filter = Control.MOUSE_FILTER_STOP
	vs = get_viewport().get_visible_rect().size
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
	img.modulate = Color(0.7, 0.7, 0.76)
	img.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(img)
	# safe area outline (where the HUD may go)
	var safe := M.safe_rect(get_viewport())
	var sa := Panel.new()
	sa.add_theme_stylebox_override("panel", UI.sb(Color.TRANSPARENT, Color(1, 1, 1, 0.18), 1, 4))
	sa.position = safe.position
	sa.size = safe.size
	sa.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(sa)
	data = M.merged(layout_index, Game.settings.get("hud_layout", {}))
	hud_scale = M.hud_scale()
	hud_text = M.text_scale()
	_orig = {"hud_scale": hud_scale, "hud_text": hud_text, "drive_steer": M.steer_mode()}
	_build_bar()
	_mode_labels()
	_rebuild()
	_select("")

# ------------------------------------------------------------------ toolbar
func _f(role: String, base: float) -> int:
	return M.font(role, base, get_viewport())

## Toolbar in three rows whose heights follow the (phone-sized) font:
##   1  element name · size · opacity · text size
##   2  hide/show · reset item · all-HUD size · all-HUD text · reset all · move bar
##   3  overlap warning · save · close
func _build_bar() -> void:
	bar = UI.glass(self, Color(0.05, 0.09, 0.09, 0.94), Color(0.5, 1.0, 0.95, 0.5), 12)
	var w := minf(vs.x - 40.0, 1500.0)
	var fs := _f("small", 15)
	var row := fs * 1.35 + 34.0           # caption line + slider
	var bh := maxf(44.0, fs * 2.0)        # button height
	var pad := 12.0
	bar.size = Vector2(w, pad * 2 + row * 2 + bh + 16)
	var col := (w - pad * 2) / 4.0
	_place_bar()
	# row 1
	name_lbl = UI.label("", _f("body", 20), 900)
	name_lbl.position = Vector2(pad, pad)
	name_lbl.size = Vector2(col - 12, row)
	name_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	name_lbl.clip_text = true
	bar.add_child(name_lbl)
	_slider("s", Game.L("الحجم", "Size"), Vector2(pad + col, pad), col - 16, M.SCALE_RANGE, 0.05, fs, func(v): _set_rec("s", v))
	_slider("a", Game.L("الشفافية", "Opacity"), Vector2(pad + col * 2, pad), col - 16, M.ALPHA_RANGE, 0.05, fs, func(v): _set_rec("a", v))
	_slider("t", Game.L("حجم النص", "Text"), Vector2(pad + col * 3, pad), col - 16, M.TEXT_RANGE, 0.05, fs, func(v): _set_rec("t", v))
	# row 2
	var y2 := pad + row + 4
	vis_btn = UI.btn(bar, Game.L("إخفاء", "Hide"), Vector2(col / 2 - 6, bh), "glass", "", fs)
	vis_btn.position = Vector2(pad, y2 + (row - bh) / 2)
	vis_btn.pressed.connect(func():
		if sel != "":
			data[sel].v = not data[sel].v
			_select(sel))
	var re := UI.btn(bar, Game.L("افتراضي", "Reset"), Vector2(col / 2 - 10, bh), "glass", "", fs)
	re.position = Vector2(pad + col / 2, y2 + (row - bh) / 2)
	re.pressed.connect(func():
		if sel != "":
			var d := M.defaults(layout_index)
			if d.has(sel):
				data[sel] = d[sel]
			_select(sel))
	_slider("hud", Game.L("حجم الواجهة كلها", "All HUD size"), Vector2(pad + col, y2), col - 16, Vector2(0.7, 1.4), 0.05, fs, func(v):
		hud_scale = v
		Game.settings["hud_scale"] = v
		_rebuild())
	_slider("txt", Game.L("نص الواجهة كلها", "All HUD text"), Vector2(pad + col * 2, y2), col - 16, M.TEXT_RANGE, 0.05, fs, func(v):
		hud_text = v
		Game.settings["hud_text"] = v
		_rebuild())
	(sliders.hud[0] as HSlider).set_value_no_signal(hud_scale)
	(sliders.txt[0] as HSlider).set_value_no_signal(hud_text)
	_val("hud", hud_scale)
	_val("txt", hud_text)
	var all := UI.btn(bar, Game.L("افتراضي للكل", "Reset all"), Vector2(col * 0.66 - 8, bh), "glass", "", fs)
	all.position = Vector2(pad + col * 3, y2 + (row - bh) / 2)
	all.pressed.connect(func():
		data = M.defaults(layout_index)
		hud_scale = 1.0
		hud_text = 1.0
		Game.settings["hud_scale"] = 1.0
		Game.settings["hud_text"] = 1.0
		(sliders.hud[0] as HSlider).set_value_no_signal(1.0)
		(sliders.txt[0] as HSlider).set_value_no_signal(1.0)
		_val("hud", 1.0)
		_val("txt", 1.0)
		_select(""))
	var mv := UI.btn(bar, "⇅", Vector2(col * 0.34 - 8, bh), "glass", "", fs)
	mv.position = Vector2(pad + col * 3.66, y2 + (row - bh) / 2)
	mv.pressed.connect(func():
		bar_top = not bar_top
		_place_bar())
	# row 3
	var y3 := pad + row * 2 + 10
	# which HUD: on foot / driving / passenger (driving controls switch in automatically in a match)
	mode_btn = UI.btn(bar, "", Vector2(col * 0.75, bh), "glass", "", fs)
	mode_btn.position = Vector2(pad, y3)
	mode_btn.set_meta("demo", "hud_mode")
	mode_btn.pressed.connect(func(): set_mode(EDIT_MODES[(EDIT_MODES.find(mode) + 1) % EDIT_MODES.size()]))
	steer_btn = UI.btn(bar, "", Vector2(col * 0.75, bh), "glass", "", fs)
	steer_btn.position = Vector2(pad + col * 0.8, y3)
	steer_btn.pressed.connect(func():
		Game.settings["drive_steer"] = 1 - M.steer_mode()
		_mode_labels()
		_rebuild())
	warn_lbl = UI.label("", fs, 800, Color(1, 0.55, 0.5))
	warn_lbl.position = Vector2(pad + col * 1.6, y3)
	warn_lbl.size = Vector2(w - pad * 2 - col * 2.7, bh)
	warn_lbl.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	warn_lbl.clip_text = true
	bar.add_child(warn_lbl)
	var ok := UI.btn(bar, Game.L("حفظ", "Save"), Vector2(col * 0.52, bh), "primary", "", _f("body", 18))
	ok.position = Vector2(w - pad - col * 1.08, y3)
	ok.set_meta("demo", "hud_save")
	ok.pressed.connect(_save)
	var x := UI.btn(bar, Game.L("إغلاق", "Close"), Vector2(col * 0.52, bh), "glass", "", _f("body", 18))
	x.position = Vector2(w - pad - col * 0.52, y3)
	x.set_meta("demo", "hud_close")
	x.pressed.connect(_close)

## Switch the edited HUD (foot / drive / ride).
func set_mode(m: String) -> void:
	mode = m
	_mode_labels()
	_select("")

func _mode_labels() -> void:
	UI.btn_text(mode_btn, {"foot": Game.L("الواجهة: مشي", "HUD: on foot"), "drive": Game.L("الواجهة: سياقة", "HUD: driving"), "ride": Game.L("الواجهة: راكب", "HUD: passenger")}[mode])
	steer_btn.visible = mode == "drive"
	UI.btn_text(steer_btn, Game.L("التوجيه: أسهم", "Steer: arrows") if M.steer_mode() == 0 else Game.L("التوجيه: عصا", "Steer: stick"))

func _place_bar() -> void:
	bar.position = Vector2((vs.x - bar.size.x) / 2, 12.0 if bar_top else vs.y * 0.5 - bar.size.y / 2)

## Caption (left) + value (right) on one line, slider under it.
func _slider(key: String, title: String, pos: Vector2, w: float, rng: Vector2, step: float, fs: int, cb: Callable) -> void:
	var lh := fs * 1.35
	var l := UI.label(title, fs, 700, Color(1, 1, 1, 0.8))
	l.position = pos
	l.size = Vector2(w * 0.68, lh)
	l.clip_text = true
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT
	bar.add_child(l)
	var v := UI.label("", fs, 900, Color(0.75, 1.0, 0.98))
	v.position = pos + Vector2(w * 0.68, 0)
	v.size = Vector2(w * 0.32, lh)
	v.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	bar.add_child(v)
	var s := UI.slider(bar, 1.0, rng.x, rng.y, step)
	s.position = pos + Vector2(0, lh + 2)
	s.size = Vector2(w, 28)
	s.value_changed.connect(func(val):
		_val(key, val)
		cb.call(val))
	sliders[key] = [s, v]

func _val(key: String, v: float) -> void:
	var lbl: Label = sliders[key][1]
	lbl.text = ("%d%%" % roundi(v * 100)) if key == "a" else ("%.2f×" % v)

func _set_rec(k: String, v: float) -> void:
	if sel == "":
		return
	data[sel][k] = v
	_rebuild()

# ------------------------------------------------------------------ preview
func _rebuild() -> void:
	for n in nodes.values():
		n.queue_free()
	nodes = {}
	var vp := get_viewport()
	var bad := {}
	var pairs := M.overlaps(data, vp, mode)
	for pr in pairs:
		bad[pr[0]] = true
		bad[pr[1]] = true
	for id in data:
		if not M.in_mode(id, mode):
			continue
		var rec: Dictionary = data[id]
		var r := M.element_rect(id, rec, vp)
		var p := Panel.new()
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var is_btn: bool = M.ELEMENTS[id].kind == "button"
		var border := Color(1, 0.35, 0.3) if bad.has(id) else (Color(0.7, 1.0, 0.97) if id == sel else Color(1, 1, 1, 0.7))
		var bg := Color(0.15, 0.8, 0.74, 0.45) if id == sel else Color(0, 0, 0, 0.38)
		p.add_theme_stylebox_override("panel", UI.sb(bg, border, 3 if (id == sel or bad.has(id)) else 2, int(r.size.x / 2) if is_btn else 6))
		p.position = r.position
		p.size = r.size
		p.modulate.a = float(rec.a) if rec.v else 0.3
		var l := UI.fill_label(UI.label(M.name_of(id) + ("" if rec.v else Game.L(" (مخفي)", " (hidden)")), M.font("small", 13, vp, float(rec.t)), 800), Rect2(Vector2.ZERO, r.size))
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.clip_text = true
		p.add_child(l)
		add_child(p)
		move_child(p, 3)
		nodes[id] = p
	var names := []
	for pr in pairs:
		names.append("%s ↔ %s" % [M.name_of(pr[0]), M.name_of(pr[1])])
	warn_lbl.text = (Game.L("⚠ أزرار متداخلة: ", "⚠ Overlapping: ") + ", ".join(names)) if names.size() > 0 else ""

func _select(id: String) -> void:
	sel = id
	var on := id != ""
	for k in ["s", "a", "t"]:
		(sliders[k][0] as HSlider).editable = on
		if on:
			(sliders[k][0] as HSlider).set_value_no_signal(float(data[id][k]))
			_val(k, float(data[id][k]))
		else:
			(sliders[k][1] as Label).text = ""
	vis_btn.disabled = not on
	if on:
		UI.btn_text(vis_btn, Game.L("إخفاء", "Hide") if data[id].v else Game.L("إظهار", "Show"))
	name_lbl.text = M.name_of(id) if on else Game.L("اختر عنصراً لتعديله", "Pick an element")
	_rebuild()

# ------------------------------------------------------------------ input
func _hit(p: Vector2) -> String:
	var best := ""
	var bd := INF
	for id in nodes:
		var n: Panel = nodes[id]
		var r := Rect2(n.position, n.size).grow(10)
		if r.has_point(p):
			var d := p.distance_to(r.get_center())
			if d < bd:
				bd = d
				best = id
	return best

func _gui_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT:
		if e.pressed:
			if Rect2(bar.position, bar.size).has_point(e.position):
				return
			var hit := _hit(e.position)
			drag = hit
			_select(hit)
		else:
			if drag != "":
				_rebuild()
			drag = ""
	elif e is InputEventMouseMotion and drag != "":
		var rec: Dictionary = data[drag]
		var c: Vector2 = M.to_screen(Vector2(rec.x, rec.y), vs) + e.relative
		c = c.clamp(Vector2.ZERO, vs)
		var d := M.to_design(c, vs)
		rec.x = d.x
		rec.y = d.y
		var n: Panel = nodes[drag]
		n.position = M.element_rect(drag, rec, get_viewport()).position

func _save() -> void:
	M.save(data)
	Game.set_setting("drive_steer", M.steer_mode())
	Game.set_setting("hud_scale", hud_scale)
	Game.set_setting("hud_text", hud_text)
	Game.toast(Game.L("تم حفظ ترتيب الواجهة", "HUD layout saved"))
	if on_saved.is_valid():
		on_saved.call()
	queue_free()

func _close() -> void:
	# discard unsaved changes to the global sizes
	Game.settings["hud_scale"] = _orig.hud_scale
	Game.settings["hud_text"] = _orig.hud_text
	Game.settings["drive_steer"] = _orig.drive_steer
	queue_free()
