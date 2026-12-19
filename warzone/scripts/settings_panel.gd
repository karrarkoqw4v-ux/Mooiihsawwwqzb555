extends Control
## Settings — full-screen page in the WARZONE X design: left sidebar (12 sections),
## page title + sub-tabs, glass panels laid out like the reference screens.
## Every change is saved instantly (Game.set_setting); "Apply" re-applies and confirms.
## Design space is 1672×941; on wider phones panels stretch horizontally (fx).

const HudEditor := preload("res://scripts/hud_editor.gd")

var lobby: Node
var start_tab := 0
var start_sub := 0
var animate := true
var tab := 0
var sub := 0
var W := 1672.0
var H := 941.0
var fx := 1.0
var side_btns: Array[Button] = []
var page: Control
var _keys: Array = []
var _repaint: Array[Callable] = []

const P := Color(0.96, 0.76, 0.2)
const P_HI := Color(1.0, 0.8, 0.24)
const PANEL_BG := Color(0.2, 0.23, 0.27, 1.0)     # solid: nothing of the lobby shows through
const EDGE := Color(1.0, 0.8, 0.24, 0.24)
const DIM := Color(0.14, 0.16, 0.19, 1.0)
const BACK := Color(0.15, 0.17, 0.2, 1.0)
const SENS_KEYS := ["cam5", "ads5", "scope6", "gyro5", "veh3", "move3"]

func L(ar: String, en: String) -> String:
	return Game.L(ar, en)

func _sections() -> Array:
	return [
		["basic", L("أساسي", "Basic"), [L("عام", "General"), L("الواجهة", "HUD"), L("المساعدة", "Assist")], _basic],
		["joystick", L("عناصر التحكم", "Controls"), [L("تخصيص التحكم", "Custom controls"), L("إعدادات القتال", "Combat"), L("القيادة والمركبات", "Vehicles"), L("الطيران والمظلة", "Parachute"), L("الإيماءات والاختصارات", "Shortcuts")], _controls],
		["monitor", L("الرسومات", "Graphics"), [L("الرسومات", "Graphics"), L("معدل الإطارات", "Frame rate"), L("النمط البصري", "Visual style"), L("التأثيرات", "Effects"), L("الظل والإضاءة", "Shadows & light"), L("إعدادات متقدمة", "Advanced")], _graphics],
		["crosshair", L("الحساسية", "Sensitivity"), [L("الحساسية العامة", "General"), L("حساسية المنظار", "Scopes"), L("حساسية التصويب", "ADS"), L("الجيروسكوب", "Gyroscope"), L("حساسية المركبات", "Vehicles"), L("حساسية الحركة", "Movement")], _sensitivity],
		["speaker", L("الصوت", "Audio"), [L("مستوى الصوت", "Volume"), L("الدردشة الصوتية", "Voice chat"), L("جودة الصوت", "Quality")], _audio],
		["vibrate", L("الاهتزاز", "Vibration"), [], _vibration],
		["bell", L("إشعارات اللعبة", "Notifications"), [], _notifications],
		["shield", L("الخصوصية والأمان", "Privacy & security"), [L("الخصوصية", "Privacy"), L("الأصدقاء", "Friends"), L("الدردشة", "Chat")], _privacy],
		["globe2", L("اللغة والمنطقة", "Language & region"), [], _language],
		["link", L("الحساب وربط", "Account & linking"), [L("إعدادات الحساب", "Account settings"), L("إعدادات اللعبة", "Game settings")], _account],
		["download", L("التنزيلات", "Downloads"), [], _downloads],
		["layers", L("الموارد", "Resources"), [], _resources],
	]

# =====================================================================
# frame
# =====================================================================
func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	W = get_parent_area_size().x
	H = get_parent_area_size().y
	fx = maxf(1.0, (W - 274.0) / 1400.0)
	mouse_filter = Control.MOUSE_FILTER_STOP
	# solid backdrop in the settings colour (no see-through to the lobby)
	var back_art := ColorRect.new()
	back_art.color = BACK
	back_art.set_anchors_preset(Control.PRESET_FULL_RECT)
	back_art.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(back_art)
	UI.grad_rect(self, Rect2(0, 0, W, 64), [Color(0.1, 0.11, 0.13, 1.0), Color(0.13, 0.15, 0.18, 1.0)], [0.0, 1.0], true)
	var side := UI.glass(self, Color(0.11, 0.13, 0.15, 1.0), Color.TRANSPARENT, 0)
	side.position = Vector2(0, 64)
	side.size = Vector2(245, H - 64)
	UI.grad_rect(self, Rect2(244, 64, 2, H - 64), [Color(1.0, 0.8, 0.24, 0.0), Color(1.0, 0.8, 0.24, 0.45), Color(1.0, 0.8, 0.24, 0.0)], [0.0, 0.5, 1.0], true)
	_decor_slashes(Vector2(170, H - 120))
	var back := Button.new()
	UI.style_button(back, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 6))
	back.position = Vector2(12, 6)
	back.size = Vector2(60, 52)
	back.add_child(UI.icon("res://assets/icons/arrow_l.svg", Rect2(12, 8, 36, 36)))
	back.pressed.connect(close)
	back.set_meta("demo", "settings_close")
	add_child(back)
	var logo := UI.label("WARZONE", 32, 900)
	logo.position = Vector2(86, 6)
	add_child(logo)
	var lx := UI.label("X", 44, 900, Color(1.0, 0.8, 0.24))
	lx.position = Vector2(86 + _w("WARZONE", 32, 900) + 2, -2)
	add_child(lx)
	add_child(UI.fill_label(UI.label(L("الإعدادات", "Settings"), 30, 900), Rect2(0, 72, 245, 54)))
	var secs := _sections()
	for i in secs.size():
		var b := Button.new()
		b.position = Vector2(0, 132 + i * 62)
		b.size = Vector2(245, 58)
		b.add_child(UI.icon("res://assets/icons/%s.svg" % secs[i][0], Rect2(34, 14, 30, 30), Color(0.82, 0.71, 0.42)))
		var fs := 22
		while fs > 16 and _w(secs[i][1], fs, 800) > 158:
			fs -= 1
		var t := UI.label(secs[i][1], fs, 800)
		t.position = Vector2(80, 0)
		t.size = Vector2(160, 58)
		t.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		t.clip_text = true
		b.add_child(t)
		b.pressed.connect(func(): show_tab(i))
		b.set_meta("demo", "stab_%d" % i)
		add_child(b)
		side_btns.append(b)
	var sync := _hbtn(Rect2(W - 418, 10, 196, 48), "cloud", L("مزامنة الإعدادات", "Sync settings"))
	sync.pressed.connect(_sync)
	var gp := _hbtn(Rect2(W - 210, 10, 62, 48), "gamepad", "")
	gp.pressed.connect(func(): Game.toast(L("يد التحكم تُكتشف تلقائياً عند توصيلها", "Controllers are detected automatically when connected")))
	var sh := _hbtn(Rect2(W - 142, 10, 62, 48), "share", "")
	sh.pressed.connect(_export_all)
	var rs := _hbtn(Rect2(W - 74, 10, 62, 48), "refresh", "")
	rs.pressed.connect(_reset_page)
	rs.set_meta("demo", "settings_reset")
	page = Control.new()
	page.mouse_filter = Control.MOUSE_FILTER_IGNORE
	page.size = Vector2(W, H)
	add_child(page)
	show_tab(start_tab, start_sub)
	if animate:
		Game.play("whoosh", -8.0, 1.2)
		modulate.a = 0
		page.position.x = 80
		var tw := create_tween()
		tw.tween_property(self, "modulate:a", 1.0, 0.2)
		tw.parallel().tween_property(page, "position:x", 0.0, 0.35).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)

func _decor_slashes(at: Vector2) -> void:
	for k in 3:
		var l := Line2D.new()
		l.points = PackedVector2Array([at + Vector2(k * 16, 90), at + Vector2(60 + k * 16, -30)])
		l.width = 5 - k
		l.default_color = Color(1.0, 0.78, 0.2, 0.4 - k * 0.12)
		add_child(l)

func _hbtn(rr: Rect2, icon: String, text: String) -> Button:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0.05, 0.09, 0.09, 0.85), Color(1, 1, 1, 0.22), 1, 10))
	b.position = rr.position
	b.size = rr.size
	add_child(b)
	if text == "":
		b.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2((rr.size.x - 30) / 2, (rr.size.y - 30) / 2, 30, 30)))
	else:
		b.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2(14, 10, 30, 28)))
		b.add_child(UI.fill_label(UI.label(text, 19, 800), Rect2(48, 0, rr.size.x - 56, rr.size.y)))
	UI.press_fx(b)
	return b

func close() -> void:
	var tw := create_tween()
	tw.tween_property(self, "modulate:a", 0.0, 0.15)
	tw.tween_callback(queue_free)

func show_tab(i: int, s := 0) -> void:
	tab = i
	sub = s
	_keys = []
	_repaint = []
	for j in side_btns.size():
		var on := j == i
		var st := UI.sb(Color(0.82, 0.64, 0.16, 0.95) if on else Color(0, 0, 0, 0), Color(1.0, 0.8, 0.24, 0.9) if on else Color.TRANSPARENT, 1 if on else 0, 12, Color(1.0, 0.79, 0.2, 0.55) if on else Color.TRANSPARENT, 12 if on else 0)
		st.corner_radius_top_left = 0
		st.corner_radius_bottom_left = 0
		UI.style_button(side_btns[j], st)
	for c in page.get_children():
		c.queue_free()
	var sec: Array = _sections()[i]
	var subs: Array = sec[2]
	if subs.size() > 0:
		var gap := 8.0
		var tw := (1394.0 - gap * (subs.size() - 1)) / subs.size()
		for k in subs.size():
			var b := Button.new()
			var on := k == s
			UI.style_button(b, UI.sb(P if on else Color(0.05, 0.09, 0.09, 0.85), P_HI if on else Color(1, 1, 1, 0.14), 1, 8, Color(1.0, 0.79, 0.2, 0.5) if on else Color.TRANSPARENT, 10 if on else 0))
			UI.ink(b, on)
			var rr := R(262 + k * (tw + gap), 108, tw, 50)
			b.position = rr.position
			b.size = rr.size
			b.add_child(UI.fill_label(UI.label(subs[k], 21 if subs.size() < 6 else 20, 800), Rect2(4, 0, rr.size.x - 8, 50)))
			b.pressed.connect(func(): show_tab(i, k))
			b.set_meta("demo", "sub_%d" % k)
			page.add_child(b)
	(sec[3] as Callable).call()

func _title(t: String, info := "") -> void:
	var rr := R(278, 58, 800, 48)
	_lbl(page, t, 32, rr.position, 900)
	if info != "":
		_info(page, rr.position + Vector2(_w(t, 32, 900) + 12, 10), info)

## Page-space rect (design x 260..1660 stretches with the screen).
func R(x: float, y: float, w: float, h: float) -> Rect2:
	return Rect2(260 + (x - 260) * fx, y, w * fx, h)

## Panel-space rect (x stretched).
func r(x: float, y: float, w: float, h: float) -> Rect2:
	return Rect2(x * fx, y, w * fx, h)

func _w(t: String, size: int, weight := 800) -> float:
	return Game.font(weight).get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, size).x

func _lbl(parent: Control, t: String, size: int, pos: Vector2, weight := 800, col := Color.WHITE, w := -1.0) -> Label:
	var l := UI.label(t, size, weight, col)
	l.position = pos
	if w > 0:
		l.size = Vector2(w, size + 14)
		l.clip_text = true
		l.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	parent.add_child(l)
	return l

func _info(parent: Control, pos: Vector2, text: String) -> Button:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 12))
	b.position = pos
	b.size = Vector2(26, 26)
	b.add_child(UI.icon("res://assets/icons/info.svg", Rect2(2, 2, 22, 22), Color(1, 1, 1, 0.75)))
	b.pressed.connect(func(): Game.toast(text))
	parent.add_child(b)
	return b

func _panel(rect: Rect2, title := "", info := "", parent: Control = null, icon := "") -> Panel:
	var p := Panel.new()
	p.add_theme_stylebox_override("panel", UI.sb(PANEL_BG, EDGE, 1, 12))
	p.position = rect.position
	p.size = rect.size
	(parent if parent else page).add_child(p)
	if title != "":
		var x := 18.0
		if icon != "":
			p.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2(16, 12, 26, 26), Color(0.83, 0.72, 0.41)))
			x = 50.0
		_lbl(p, title, 22, Vector2(x, 8), 900)
		if info != "":
			_info(p, Vector2(x + _w(title, 22, 900) + 10, 12), info)
	return p

# =====================================================================
# values
# =====================================================================
func _gv(key: String, idx := -1) -> Variant:
	var v: Variant = Game.settings.get(key, Game.DEFAULTS.get(key))
	if idx >= 0:
		return (v as Array)[idx]
	return v

func _sv(key: String, v: Variant, idx := -1) -> void:
	if idx >= 0:
		var arr: Array = (Game.settings[key] as Array).duplicate()
		arr[idx] = v
		v = arr
	Game.set_setting(key, v)
	if key in SENS_KEYS and int(Game.settings.get("sens_profile", 3)) != 3:
		Game.set_setting("sens_profile", 3)
		_refresh()

func _track(key: String) -> void:
	if not _keys.has(key):
		_keys.append(key)

func _refresh() -> void:
	for c in _repaint:
		c.call()

# =====================================================================
# widgets
# =====================================================================
## Segmented choice. Bool keys map index 0 → false, 1 → true.
func _seg(parent: Control, rect: Rect2, key: String, opts: Array, checks := true, cb := Callable(), font := 19) -> Control:
	_track(key)
	var box := Control.new()
	box.position = rect.position
	box.size = rect.size
	parent.add_child(box)
	var n := opts.size()
	var gap := 6.0
	var bw := (rect.size.x - gap * (n - 1)) / n
	var btns: Array[Button] = []
	var is_bool: bool = Game.DEFAULTS.get(key) is bool
	var paint := func(sel: int) -> void:
		for j in btns.size():
			var on := j == sel
			UI.style_button(btns[j], UI.sb(P if on else DIM, P_HI if on else Color(1, 1, 1, 0.1), 2 if on else 1, 7, Color(1.0, 0.79, 0.2, 0.55) if on else Color.TRANSPARENT, 9 if on else 0))
			UI.ink(btns[j], on)
			var chk := btns[j].get_node_or_null("Chk")
			if chk:
				chk.visible = on
	for j in n:
		var b := Button.new()
		b.position = Vector2(j * (bw + gap), 0)
		b.size = Vector2(bw, rect.size.y)
		var t := UI.fill_label(UI.label(str(opts[j]), font, 800), Rect2(2, 0, bw - 4, rect.size.y))
		t.clip_text = true
		b.add_child(t)
		if checks:
			var c := UI.icon("res://assets/icons/check.svg", Rect2(bw - 22, 3, 18, 18))
			c.name = "Chk"
			b.add_child(c)
		b.pressed.connect(func():
			paint.call(j)
			_sv(key, j == 1 if is_bool else j)
			if cb.is_valid():
				cb.call(j))
		box.add_child(b)
		btns.append(b)
		b.set_meta("demo", "seg_%s_%d" % [key, j])
	var cur := func() -> int:
		var v: Variant = _gv(key)
		return (1 if v else 0) if is_bool else int(v)
	paint.call(cur.call())
	_repaint.append(func(): paint.call(cur.call()))
	box.set_meta("demo", "seg_" + key)
	return box

func _onoff(parent: Control, rect: Rect2, key: String) -> Control:
	return _seg(parent, rect, key, [L("إيقاف", "Off"), L("تشغيل", "On")], false, Callable(), 17)

func _switch(parent: Control, pos: Vector2, key: String) -> Button:
	_track(key)
	var b := Button.new()
	b.position = pos
	b.size = Vector2(54, 28)
	b.focus_mode = Control.FOCUS_NONE
	var knob := Panel.new()
	knob.add_theme_stylebox_override("panel", UI.sb(Color.WHITE, Color.TRANSPARENT, 0, 12, Color(0, 0, 0, 0.4), 3))
	knob.size = Vector2(22, 22)
	knob.mouse_filter = Control.MOUSE_FILTER_IGNORE
	b.add_child(knob)
	var paint := func(on: bool) -> void:
		UI.style_button(b, UI.sb(P if on else Color(0.24, 0.23, 0.3), P_HI if on else Color(1, 1, 1, 0.15), 1, 14, Color(1.0, 0.79, 0.2, 0.5) if on else Color.TRANSPARENT, 6 if on else 0))
		UI.ink(b, on)
		knob.position = Vector2(29 if on else 3, 3)
	paint.call(bool(_gv(key)))
	b.pressed.connect(func():
		var v := not bool(_gv(key))
		_sv(key, v)
		paint.call(v))
	_repaint.append(func(): paint.call(bool(_gv(key))))
	b.set_meta("demo", "tg_" + key)
	parent.add_child(b)
	return b

static var _knob: ImageTexture
func _knob_tex() -> ImageTexture:
	if _knob:
		return _knob
	var img := Image.create(28, 28, false, Image.FORMAT_RGBA8)
	for y in 28:
		for x in 28:
			var d := Vector2(x - 13.5, y - 13.5).length()
			var a := clampf(12.5 - d, 0.0, 1.0)
			var glow := clampf(1.0 - (d - 9.0) / 5.0, 0.0, 1.0) * 0.5
			img.set_pixel(x, y, Color(1, 1, 1, a) if d < 9.5 else Color(0.7, 0.45, 1.0, maxf(a * 0.6, glow * a)))
	_knob = ImageTexture.create_from_image(img)
	return _knob

## Label + [-] slider value% [+]. scale: displayed value = v * scale.
func _sl(parent: Control, rect: Rect2, label: String, key: String, idx := -1, min_v := 1.0, max_v := 300.0, step := 1.0, scale := 1.0, lw := 0.42, font := 18) -> HSlider:
	_track(key)
	var cy := rect.position.y + rect.size.y / 2
	if label != "":
		_lbl(parent, label, font, Vector2(rect.position.x, cy - (font + 12) / 2.0), 700, Color(1, 1, 1, 0.92), rect.size.x * lw - 8)
	var x0 := rect.position.x + rect.size.x * lw
	var span := rect.size.x * (1.0 - lw)
	var minus := _pm(parent, Vector2(x0, cy - 13), "minus")
	var s := HSlider.new()
	s.min_value = min_v
	s.max_value = max_v
	s.step = step
	s.focus_mode = Control.FOCUS_NONE
	var track := UI.sb(Color(1, 1, 1, 0.16), Color.TRANSPARENT, 0, 3)
	track.content_margin_top = 3
	track.content_margin_bottom = 3
	var fill := UI.sb(P, Color.TRANSPARENT, 0, 3, Color(1.0, 0.8, 0.24, 0.5), 4)
	fill.content_margin_top = 3
	fill.content_margin_bottom = 3
	s.add_theme_stylebox_override("slider", track)
	s.add_theme_stylebox_override("grabber_area", fill)
	s.add_theme_stylebox_override("grabber_area_highlight", fill)
	var kt := _knob_tex()
	s.add_theme_icon_override("grabber", kt)
	s.add_theme_icon_override("grabber_highlight", kt)
	s.position = Vector2(x0 + 34, cy - 14)
	s.size = Vector2(span - 34 - 32 - 74, 28)
	parent.add_child(s)
	var val := UI.label("", font, 800)
	val.position = Vector2(x0 + span - 32 - 72, cy - (font + 12) / 2.0)
	val.size = Vector2(66, font + 12)
	val.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	parent.add_child(val)
	var plus := _pm(parent, Vector2(x0 + span - 26, cy - 13), "plus")
	var fmt := func(v: float) -> String: return "%d%%" % roundi(v * scale)
	var cur: float = float(_gv(key, idx))
	s.value = cur
	val.text = fmt.call(cur)
	var busy := [false]
	s.value_changed.connect(func(v):
		val.text = fmt.call(v)
		if not busy[0]:
			_sv(key, (v if step < 1.0 else int(v)), idx))
	var delta := 0.01 if step < 1.0 else 1.0
	minus.pressed.connect(func(): s.value -= delta)
	plus.pressed.connect(func(): s.value += delta)
	_repaint.append(func():
		busy[0] = true
		s.value = float(_gv(key, idx))
		busy[0] = false)
	s.set_meta("demo", "sl_%s%s" % [key, "" if idx < 0 else str(idx)])
	return s

func _pm(parent: Control, pos: Vector2, icon: String) -> Button:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0, 0, 0, 0.3), Color(1, 1, 1, 0.35), 1, 4))
	b.position = pos
	b.size = Vector2(26, 26)
	b.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2(5, 5, 16, 16)))
	parent.add_child(b)
	return b

func _dd(parent: Control, rect: Rect2, key: String, opts: Array) -> Button:
	_track(key)
	var b := Button.new()
	UI.style_button(b, UI.sb(DIM, Color(1, 1, 1, 0.16), 1, 6))
	b.position = rect.position
	b.size = rect.size
	parent.add_child(b)
	var t := UI.fill_label(UI.label("", 17, 800), Rect2(6, 0, rect.size.x - 36, rect.size.y))
	b.add_child(t)
	b.add_child(UI.icon("res://assets/icons/chevron_d.svg", Rect2(rect.size.x - 30, (rect.size.y - 20) / 2, 20, 20)))
	var paint := func(): t.text = str(opts[clampi(int(_gv(key)), 0, opts.size() - 1)])
	paint.call()
	_repaint.append(paint)
	b.pressed.connect(func(): _dd_open(b, key, opts, paint))
	b.set_meta("demo", "dd_" + key)
	return b

func _dd_open(b: Button, key: String, opts: Array, paint: Callable) -> void:
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(root)
	var catcher := ColorRect.new()
	catcher.color = Color(0, 0, 0, 0.01)
	catcher.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	catcher.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			root.queue_free())
	root.add_child(catcher)
	var gp := b.global_position - global_position
	var list := UI.glass(root, Color(0.07, 0.09, 0.11, 0.98), P_HI, 6)
	var hh := 40.0 * opts.size() + 8
	list.position = Vector2(gp.x, gp.y + b.size.y + 4 if gp.y + b.size.y + hh < H else gp.y - hh - 4)
	list.size = Vector2(b.size.x, hh)
	for k in opts.size():
		var o := Button.new()
		var on := k == int(_gv(key))
		UI.style_button(o, UI.sb(P if on else Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 4))
		UI.ink(o, on)
		o.position = Vector2(4, 4 + k * 40)
		o.size = Vector2(b.size.x - 8, 38)
		o.add_child(UI.fill_label(UI.label(str(opts[k]), 17, 800), Rect2(0, 0, b.size.x - 8, 38)))
		o.pressed.connect(func():
			_sv(key, k)
			paint.call()
			root.queue_free())
		o.set_meta("demo", "ddo_%d" % k)
		list.add_child(o)

func _action_btn(parent: Control, rect: Rect2, text: String, icon: String, primary := false, font := 21) -> Button:
	var b := Button.new()
	if primary:
		UI.style_button(b, UI.sb(P, P_HI, 2, 10, Color(1.0, 0.79, 0.2, 0.6), 12))
	else:
		UI.style_button(b, UI.sb(Color(0.05, 0.09, 0.09, 0.88), Color(1, 1, 1, 0.24), 1, 10))
	b.position = rect.position
	b.size = rect.size
	var iw := 26.0 if icon != "" else 0.0
	var tw := minf(_w(text, font, 800), rect.size.x - iw - 24)
	var x0 := (rect.size.x - (iw + (10 if icon != "" else 0) + tw)) / 2
	if icon != "":
		b.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2(x0, (rect.size.y - iw) / 2, iw, iw)))
		x0 += iw + 10
	var l := UI.label(text, font, 800)
	l.position = Vector2(x0, 0)
	l.size = Vector2(tw + 6, rect.size.y)
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	l.clip_text = true
	b.add_child(l)
	parent.add_child(b)
	UI.press_fx(b)
	b.pivot_offset = rect.size / 2
	return b

## Reset + Apply buttons (bottom-right).
func _actions(y := 866.0, x_reset := 1090.0) -> void:
	var rs := _action_btn(page, R(x_reset, y, 1374 - x_reset, 54), L("استعادة الافتراضي", "Restore defaults"), "refresh")
	rs.pressed.connect(_reset_page)
	var ap := _action_btn(page, R(1392, y, 264, 54), L("تطبيق", "Apply"), "check", true, 24)
	ap.pressed.connect(func():
		Game.apply_settings()
		Game.play("click")
		Game.toast(L("تم تطبيق الإعدادات وحفظها", "Settings applied and saved")))
	ap.set_meta("demo", "apply")

# =====================================================================
# generic two-column layout
# =====================================================================
## panels: [{t, i?, rows: [...], full?}]. Row specs:
## ["seg", label, key, opts] ["onoff", label, key] ["sw", label, key, info?]
## ["sl", label, key, idx, min, max] ["vol", label, key, min?, max?] ["dd", label, key, opts]
## ["btn", label, text, callable, primary?] ["txt", label, value, color?]
func _auto(panels: Array, top := 172.0, bottom := 850.0) -> void:
	var sc := ScrollContainer.new()
	var rr := R(262, top, 1394, bottom - top)
	sc.position = rr.position
	sc.size = rr.size
	sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	page.add_child(sc)
	var holder := Control.new()
	sc.add_child(holder)
	var colw := (rr.size.x - 14) / 2
	var ys := [0.0, 0.0]
	for p in panels:
		var rows: Array = p.rows
		var h := 56.0 + rows.size() * 52.0 + 6
		var full: bool = p.get("full", false)
		var c := 0 if ys[0] <= ys[1] else 1
		var x := c * (colw + 14)
		var y: float = ys[c]
		var w := colw
		if full:
			x = 0
			y = maxf(ys[0], ys[1])
			w = rr.size.x
		var pn := _panel(Rect2(x, y, w, h), p.t, p.get("i", ""), holder, p.get("icon", ""))
		for k in rows.size():
			_row(pn, Rect2(18, 52 + k * 52, w - 36, 46), rows[k])
		if full:
			ys[0] = y + h + 12
			ys[1] = y + h + 12
		else:
			ys[c] = y + h + 12
	holder.custom_minimum_size = Vector2(rr.size.x, maxf(ys[0], ys[1]))

func _row(p: Control, rect: Rect2, spec: Array) -> void:
	var kind: String = spec[0]
	var label: String = spec[1]
	if kind != "sl" and kind != "vol":
		var lw := rect.size.x * (0.42 if kind == "seg" else 0.6)
		_lbl(p, label, 19, Vector2(rect.position.x, rect.position.y + 8), 700, Color(1, 1, 1, 0.92), lw)
	var right := rect.position.x + rect.size.x
	var cy := rect.position.y + rect.size.y / 2
	match kind:
		"seg":
			var opts: Array = spec[3]
			var w := minf(rect.size.x * 0.56, opts.size() * 128.0)
			_seg(p, Rect2(right - w, cy - 19, w, 38), spec[2], opts, false, Callable(), 17)
		"onoff":
			_onoff(p, Rect2(right - 220, cy - 17, 220, 34), spec[2])
		"sw":
			_switch(p, Vector2(right - 56, cy - 14), spec[2])
			if spec.size() > 3:
				_info(p, Vector2(rect.position.x + minf(_w(label, 19, 700), rect.size.x * 0.6) + 8, cy - 13), spec[3])
		"sl":
			_sl(p, rect, label, spec[2], spec[3], spec[4], spec[5])
		"vol":
			_sl(p, rect, label, spec[2], -1, spec[3] if spec.size() > 3 else 0.0, spec[4] if spec.size() > 4 else 1.0, 0.01, 100.0)
		"dd":
			_dd(p, Rect2(right - 210, cy - 18, 210, 36), spec[2], spec[3])
		"btn":
			var tw := _w(spec[2], 18, 800) + 48
			var b := _action_btn(p, Rect2(right - tw, cy - 20, tw, 40), spec[2], "", spec.size() > 4 and spec[4], 18)
			b.pressed.connect(spec[3])
		"txt":
			var v := UI.label(str(spec[2]), 18, 800, spec[3] if spec.size() > 3 else Color(1.0, 0.8, 0.24))
			v.position = Vector2(right - 420, cy - 15)
			v.size = Vector2(420, 30)
			v.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
			v.clip_text = true
			p.add_child(v)

# =====================================================================
# 0 — Basic
# =====================================================================
func _basic() -> void:
	_title(L("الإعدادات الأساسية", "Basic settings"))
	match sub:
		0:
			_auto([
				{"t": L("اللعب", "Gameplay"), "rows": [
					["sw", L("الالتقاط التلقائي", "Auto pick-up"), "auto_pickup"],
					["sw", L("فتح الأبواب تلقائياً", "Auto open doors"), "auto_door"],
					["sw", L("علاج سريع", "Quick heal"), "quick_heal"],
					["sw", L("قفل الركض", "Sprint lock"), "sprint_lock"],
					["sw", L("عصا تحكم ثابتة", "Fixed joystick"), "joystick_fixed"]]},
				{"t": L("المنظور", "Perspective"), "rows": [
					["seg", L("المنظور الافتراضي", "Default view"), "ctl_persp", [L("الشخص الأول", "FPP"), L("الشخص الثالث", "TPP")]],
					["sw", L("الميلان", "Peek"), "peek"],
					["seg", L("فتح المنظار", "Scope mode"), "scope_mode", [L("نقرة", "Tap"), L("ضغط", "Hold"), L("مختلط", "Mixed")]]]},
				{"t": L("اللغة والحساب", "Language & account"), "rows": [
					["btn", L("لغة اللعبة", "Language"), "العربية" if Game.lang == "ar" else "English", func(): show_tab(8)],
					["btn", L("الحساب وربط", "Account"), L("فتح", "Open"), func(): show_tab(9)]]},
			])
		1:
			var cols := [L("أحمر", "Red"), L("أخضر", "Green"), L("أصفر", "Yellow"), L("أزرق", "Cyan"), L("أبيض", "White")]
			_auto([
				{"t": L("العلامات والألوان", "Marks & colours"), "rows": [
					["seg", L("لون التصويب", "Crosshair"), "xhair_color", cols],
					["seg", L("علامة الإصابة", "Hit mark"), "hit_color", cols],
					["seg", L("تأثير الإصابة", "Hit effect"), "hit_fx", [L("أحمر", "Red"), L("أخضر", "Green"), L("بدون", "None")]],
					["sw", L("أرقام الضرر", "Damage numbers"), "dmg_numbers"]]},
				{"t": L("واجهة القتال", "Combat HUD"), "rows": [
					["vol", L("شفافية الواجهة", "HUD opacity"), "hud_alpha", 0.3, 1.0],
					["seg", L("الخريطة المصغرة", "Minimap"), "minimap", [L("صغيرة", "S"), L("متوسطة", "M"), L("كبيرة", "L")]],
					["sw", L("البوصلة", "Compass"), "compass"],
					["sw", L("سجل القتل", "Kill feed"), "kill_feed"],
					["sw", L("رسالة الإقصاء", "Elimination banner"), "kill_msg"]]},
			])
		2:
			_auto([
				{"t": L("مساعدة التصويب", "Aim assist"), "rows": [
					["sw", L("التصويب المساعد", "Aim assist"), "aim_assist"],
					["sw", L("تعويض الارتداد", "Recoil compensation"), "recoil_comp"],
					["sw", L("الاهتزاز", "Vibration"), "vibration"]]},
				{"t": L("المساعدة", "Help"), "rows": [
					["btn", L("شرح اللوبي", "Lobby tutorial"), L("ابدأ الشرح", "Start"), _tutorial],
					["txt", L("رقم الإصدار", "Version"), Game.VERSION]]},
			])
	_actions()

func _tutorial() -> void:
	close()
	if lobby:
		lobby.start_tutorial()

# =====================================================================
# 1 — Controls (design: تخصيص التحكم)
# =====================================================================
func _controls() -> void:
	_title(L("عناصر التحكم", "Controls"))
	if sub != 0:
		_controls_sub()
		return
	# --- layout cards ---
	var lp := _panel(R(278, 172, 800, 246), L("تخطيط التحكم", "Control layout"))
	var names := [[L("التخطيط الكلاسيكي", "Classic"), L("تحرك - صوب - أطلق", "Move - aim - fire")], [L("التخطيط المتقدم", "Advanced"), L("تحرك - زر إطلاق منفصل", "Move - separate fire")], [L("تخطيط المحترفين", "Pro"), L("تحكم كامل ومرن", "Full flexible control")]]
	var cards: Array[Button] = []
	var paint := func() -> void:
		for k in cards.size():
			var on := k == int(_gv("ctl_layout"))
			UI.style_button(cards[k], UI.sb(Color(0.08, 0.07, 0.13, 0.95), P_HI if on else Color(1, 1, 1, 0.14), 2 if on else 1, 10, Color(1.0, 0.79, 0.2, 0.6) if on else Color.TRANSPARENT, 12 if on else 0))
			cards[k].get_node("Chk").visible = on
	_track("ctl_layout")
	for k in 3:
		var c := Button.new()
		var cr := r(16 + k * 260, 46, 248, 186)
		c.position = cr.position
		c.size = cr.size
		lp.add_child(c)
		c.add_child(UI.fill_label(UI.label(names[k][0], 19, 900), Rect2(0, 4, cr.size.x, 32)))
		_layout_diagram(c, Rect2(14, 42, cr.size.x - 28, 96), k)
		c.add_child(UI.fill_label(UI.label(names[k][1], 16, 700, Color(1, 1, 1, 0.8)), Rect2(0, 146, cr.size.x, 30)))
		var chk := Panel.new()
		chk.name = "Chk"
		chk.add_theme_stylebox_override("panel", UI.sb(P, P_HI, 1, 4))
		chk.position = Vector2(cr.size.x - 28, 4)
		chk.size = Vector2(24, 24)
		chk.mouse_filter = Control.MOUSE_FILTER_IGNORE
		chk.add_child(UI.icon("res://assets/icons/check.svg", Rect2(3, 3, 18, 18)))
		c.add_child(chk)
		c.pressed.connect(func():
			_sv("ctl_layout", k)
			_sv("hud_layout", {})
			_refresh())
		c.set_meta("demo", "layout_%d" % k)
		cards.append(c)
	paint.call()
	_repaint.append(paint)
	# --- live HUD preview ---
	var pv := _panel(R(1090, 180, 566, 238))
	pv.clip_contents = true
	var img := UI.picture(pv, load("res://assets/lobby2/fps.jpg"), Rect2(3, 3, pv.size.x - 6, pv.size.y - 6))
	img.modulate = Color(0.9, 0.9, 0.95)
	var hud_box := Control.new()
	hud_box.position = Vector2(3, 3)
	hud_box.size = Vector2(pv.size.x - 6, pv.size.y - 6)
	hud_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	pv.add_child(hud_box)
	var draw_hud := func():
		for ch in hud_box.get_children():
			ch.queue_free()
		HudEditor.draw_preview(hud_box, int(_gv("ctl_layout")), _gv("hud_layout"))
	draw_hud.call()
	_repaint.append(draw_hud)
	var cust := _action_btn(pv, Rect2(pv.size.x - 196, pv.size.y - 50, 186, 40), L("تخصيص الأزرار", "Customize"), "edit", false, 17)
	cust.pressed.connect(_open_hud_editor)
	# --- HUD buttons row ---
	_lbl(page, L("تخصيص الأزرار (HUD)", "Button layout (HUD)"), 21, R(290, 424, 400, 30).position, 900)
	var e := _action_btn(page, R(290, 456, 288, 48), L("تحرير واجهة التحكم", "Edit HUD"), "edit", true, 19)
	e.pressed.connect(_open_hud_editor)
	e.set_meta("demo", "hud_edit")
	var imp := _action_btn(page, R(592, 456, 258, 48), L("استيراد الترتيب", "Import layout"), "download", false, 19)
	imp.pressed.connect(func(): _import_code("WZX-HUD:", func(d):
		_sv("hud_layout", d)
		_refresh()))
	var exp := _action_btn(page, R(864, 456, 250, 48), L("تصدير الترتيب", "Export layout"), "upload", false, 19)
	exp.pressed.connect(func(): _export_code("WZX-HUD:", _gv("hud_layout")))
	var rst := _action_btn(page, R(1128, 456, 250, 48), L("إعادة التعيين", "Reset"), "refresh", false, 19)
	rst.pressed.connect(func():
		_sv("hud_layout", {})
		_refresh()
		Game.toast(L("رجعت الأزرار لأماكنها الافتراضية", "Buttons restored to default positions")))
	# --- firing ---
	var fp := _panel(R(278, 514, 830, 252), L("إعدادات الإطلاق", "Firing"))
	var frows := [
		[L("وضع إطلاق النار", "Fire mode"), "fire_mode2", [L("إطلاق ثم ثابت", "Burst"), L("بضغطة", "Tap"), L("دائماً", "Always")]],
		[L("تجميع الرصاص تلقائياً", "Auto spray control"), "auto_spray", []],
		[L("التصويب السريع (ADS)", "Quick ADS"), "quick_ads", []],
		[L("فتح المنظار تلقائياً", "Auto scope"), "auto_scope", []],
		[L("وضع إطلاق القنابل", "Grenade throw"), "nade_mode", [L("رمي كلاسيكي", "Classic"), L("رمي سريع", "Quick")]],
		[L("تغيير السلاح تلقائياً عند نفاد الذخيرة", "Auto switch when empty"), "auto_switch", []],
	]
	for k in frows.size():
		var fr: Array = frows[k]
		var y := 48.0 + k * 33.0
		_lbl(fp, fr[0], 18, Vector2(18 * fx, y), 700, Color(1, 1, 1, 0.92), 440 * fx)
		var opts: Array = fr[2]
		if opts.size() == 3:
			_seg(fp, r(470, y - 2, 344, 30), fr[1], opts, false, Callable(), 16)
		elif opts.size() == 2:
			_seg(fp, r(584, y - 2, 230, 30), fr[1], opts, false, Callable(), 16)
		else:
			_onoff(fp, r(614, y - 2, 200, 30), fr[1])
	# --- sensitivity mini panel ---
	var sp := _panel(R(1122, 514, 534, 300), L("الحساسية", "Sensitivity"))
	_seg(sp, r(250, 10, 272, 32), "ctl_persp", [L("منظور الشخص الأول", "FPP"), L("منظور الشخص الثالث", "TPP")], false, func(_i): show_tab(tab, sub), 14)
	var key := "ctl_tpp" if int(_gv("ctl_persp")) == 1 else "ctl_fpp"
	var sl_names := [L("عام", "General"), L("تصويب الحديد / المنظار", "Iron sight / scope"), L("منظار 2x", "2x scope"), L("منظار 4x", "4x scope"), L("منظار 6x", "6x scope"), L("منظار 8x", "8x scope")]
	for k in 6:
		_sl(sp, r(14, 52 + k * 40, 506, 36), sl_names[k], key, k, 1, 300, 1, 1.0, 0.4, 17)
	var ms := _action_btn(page, R(1406, 824, 250, 48), L("إدارة الحساسية", "Manage sensitivity"), "sliders2", false, 19)
	ms.pressed.connect(func(): show_tab(3))
	# --- movement ---
	var mp := _panel(R(278, 776, 830, 120), L("إعدادات الحركة", "Movement"))
	var mrows := [[L("الجري التلقائي", "Auto run"), "auto_run", 0, 0], [L("القفز المتكرر", "Repeat jump"), "repeat_jump", 1, 0], [L("التسلق التلقائي", "Auto climb"), "auto_climb", 0, 1], [L("الانحناء السريع", "Quick crouch"), "quick_crouch", 1, 1]]
	for m in mrows:
		var x := 18.0 + float(m[2]) * 410.0
		var y := 50.0 + float(m[3]) * 34.0
		_lbl(mp, m[0], 18, Vector2(x * fx, y), 700, Color(1, 1, 1, 0.92), 200 * fx)
		_onoff(mp, r(x + 196, y - 2, 170, 30), m[1])

func _controls_sub() -> void:
	match sub:
		1:
			_auto([
				{"t": L("القتال", "Combat"), "rows": [
					["sw", L("الميلان", "Peek"), "peek"],
					["seg", L("طريقة الميلان", "Peek mode"), "peek_mode", [L("نقرة", "Tap"), L("ضغط", "Hold")]],
					["seg", L("فتح المنظار", "Scope mode"), "scope_mode", [L("نقرة", "Tap"), L("ضغط", "Hold"), L("مختلط", "Mixed")]],
					["seg", L("الانحناء", "Crouch"), "crouch_mode", [L("نقرة", "Tap"), L("ضغط", "Hold")]],
					["sw", L("زر إطلاق يسار", "Left fire button"), "fire_left"]]},
				{"t": L("المساعدة", "Assist"), "rows": [
					["sw", L("التصويب المساعد", "Aim assist"), "aim_assist"],
					["sw", L("تعويض الارتداد", "Recoil compensation"), "recoil_comp"],
					["sw", L("علاج سريع", "Quick heal"), "quick_heal"],
					["sw", L("فتح الأبواب تلقائياً", "Auto doors"), "auto_door"]]},
			])
		2:
			_auto([
				{"t": L("القيادة", "Driving"), "rows": [
					["seg", L("طريقة القيادة", "Steering"), "veh_control", [L("عصا تحكم", "Joystick"), L("أزرار", "Buttons")]],
					["seg", L("كاميرا المركبة", "Camera"), "veh_cam", [L("تتبع", "Follow"), L("حرّة", "Free")]],
					["sw", L("رجوع الكاميرا تلقائياً", "Auto-center camera"), "veh_auto_cam"],
					["sw", L("تثبيت التصويب من المركبة", "Steady aim in vehicle"), "veh_lock_aim"]]},
				{"t": L("داخل المركبة", "In vehicle"), "rows": [
					["sw", L("البوق", "Horn"), "veh_horn"],
					["sw", L("راديو المركبة", "Radio"), "veh_radio"],
					["sl", L("حساسية الكاميرا", "Camera sensitivity"), "veh_cam_sens", -1, 1, 300]]},
			])
		3:
			_auto([
				{"t": L("القفز بالمظلة", "Parachute"), "full": true, "rows": [
					["sw", L("اتباع قائد الفريق", "Follow squad leader"), "para_follow"],
					["seg", L("كاميرا الطيران", "Flight camera"), "para_cam", [L("حرّة", "Free"), L("ثابتة", "Locked")]],
					["sw", L("فتح المظلة تلقائياً", "Auto-open parachute"), "para_auto_open"],
					["sl", L("حساسية الطيران", "Flight sensitivity"), "para_sens", -1, 1, 300]]},
			])
		4:
			_auto([
				{"t": L("الاختصارات", "Shortcuts"), "full": true, "rows": [
					["sw", L("الدردشة السريعة", "Quick chat"), "quick_chat"],
					["sw", L("العلامات السريعة", "Quick marks"), "quick_mark"],
					["seg", L("شكل القائمة", "Menu style"), "wheel_mode", [L("عجلة", "Wheel"), L("قائمة", "List")]],
					["sw", L("اختصار المايك", "Mic shortcut"), "voice_shortcut"],
					["sw", L("عجلة الإيماءات", "Emote wheel"), "emote_wheel"]]},
			])
	_actions()

func _layout_diagram(parent: Control, rect: Rect2, k: int) -> void:
	var d := Panel.new()
	d.add_theme_stylebox_override("panel", UI.sb(Color(0.03, 0.03, 0.05, 1), Color(1, 1, 1, 0.2), 1, 8))
	d.position = rect.position
	d.size = rect.size
	d.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(d)
	if k != 1:
		var line := ColorRect.new()
		line.color = Color(1, 1, 1, 0.2)
		line.position = Vector2(rect.size.x / 2, 6)
		line.size = Vector2(1, rect.size.y - 12)
		line.mouse_filter = Control.MOUSE_FILTER_IGNORE
		d.add_child(line)
	var w := rect.size.x
	var h := rect.size.y
	var spots := []
	if k == 0:
		spots = [[Vector2(w * 0.17, h * 0.6), 18.0, ""], [Vector2(w * 0.85, h * 0.27), 12.0, "crosshair"], [Vector2(w * 0.84, h * 0.68), 18.0, "fire"]]
	elif k == 1:
		spots = [[Vector2(w * 0.5, h * 0.3), 14.0, "crosshair"], [Vector2(w * 0.85, h * 0.65), 18.0, "fire"]]
	else:
		spots = [[Vector2(w * 0.17, h * 0.55), 18.0, ""], [Vector2(w * 0.86, h * 0.22), 10.0, "run"], [Vector2(w * 0.72, h * 0.75), 10.0, "crouch"], [Vector2(w * 0.88, h * 0.68), 16.0, "fire"]]
	for s in spots:
		var c: Vector2 = s[0]
		var rad: float = s[1]
		var p := Panel.new()
		p.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.08), Color(1, 1, 1, 0.55), 2, int(rad)))
		p.position = c - Vector2(rad, rad)
		p.size = Vector2(rad * 2, rad * 2)
		p.mouse_filter = Control.MOUSE_FILTER_IGNORE
		d.add_child(p)
		if s[2] != "":
			p.add_child(UI.icon("res://assets/icons/%s.svg" % s[2], Rect2(rad * 0.3, rad * 0.3, rad * 1.4, rad * 1.4)))
		else:
			var dot := Panel.new()
			dot.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.8), Color.TRANSPARENT, 0, 8))
			dot.position = Vector2(rad - 8, rad - 8)
			dot.size = Vector2(16, 16)
			dot.mouse_filter = Control.MOUSE_FILTER_IGNORE
			p.add_child(dot)

func _open_hud_editor() -> void:
	var ed := HudEditor.new()
	ed.layout_index = int(_gv("ctl_layout"))
	ed.on_saved = _refresh
	add_child(ed)

# =====================================================================
# 2 — Graphics (design: إعدادات الرسومات)
# =====================================================================
const QUALITY := ["منخفضة", "متوسطة", "عالية", "عالية جداً", "قصوى"]
const QUALITY_EN := ["Low", "Medium", "High", "Very high", "Ultra"]
var _preview_mat: ShaderMaterial

const PREVIEW_SHADER := """
shader_type canvas_item;
uniform float pix = 0.0;
uniform float sat = 1.0;
uniform float con = 1.0;
uniform vec3 tint = vec3(1.0);
uniform float bright = 1.0;
uniform float split = 0.0;
vec3 grade(vec3 c, float s, float k, vec3 t, float b) {
	c = c * t * b;
	c = (c - 0.5) * k + 0.5;
	float l = dot(c, vec3(0.3, 0.59, 0.11));
	return clamp(mix(vec3(l), c, s), 0.0, 1.0);
}
void fragment() {
	vec2 uv = UV;
	float p = pix;
	bool left = split > 0.5 && UV.x < 0.5;
	if (left) { p = 140.0; }
	if (p > 0.0) { uv = (floor(uv * vec2(p * 1.77, p)) + 0.5) / vec2(p * 1.77, p); }
	vec3 c = texture(TEXTURE, uv).rgb;
	c = left ? grade(c, 0.8, 0.95, vec3(1.0), 0.95) : grade(c, sat, con, tint, bright);
	if (split > 0.5 && abs(UV.x - 0.5) < 0.002) { c = vec3(1.0); }
	COLOR = vec4(c, 1.0);
}
"""
static var _preview_shader: Shader

func _grade_mat(style: int, quality := -1) -> ShaderMaterial:
	if _preview_shader == null:
		_preview_shader = Shader.new()
		_preview_shader.code = PREVIEW_SHADER
	var m := ShaderMaterial.new()
	m.shader = _preview_shader
	m.set_shader_parameter("split", 0.0)
	_apply_grade(m, style, quality)
	return m

func _apply_grade(m: ShaderMaterial, style: int, quality := -1) -> void:
	var g: Array = Game.STYLE_GRADES[clampi(style, 0, 5)]
	m.set_shader_parameter("sat", g[0])
	m.set_shader_parameter("con", g[1])
	m.set_shader_parameter("tint", g[2])
	m.set_shader_parameter("bright", g[3])
	if quality >= 0:
		m.set_shader_parameter("pix", [150.0, 260.0, 420.0, 0.0, 0.0][quality])

func _hint(p: Control, text: String) -> void:
	var h := UI.label(text, 14, 600, Color(1, 1, 1, 0.6))
	h.position = Vector2(p.size.x - 440 * fx - 14, 14)
	h.size = Vector2(440 * fx, 22)
	h.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	h.clip_text = true
	p.add_child(h)

func _graphics() -> void:
	_title(L("إعدادات الرسومات", "Graphics settings"))
	if sub != 0:
		_graphics_sub()
		return
	var qn := QUALITY if Game.lang == "ar" else QUALITY_EN
	var q := _panel(R(278, 182, 822, 110), L("جودة الرسومات", "Graphics quality"), L("كلما زادت الجودة زاد استهلاك البطارية والحرارة", "Higher quality uses more battery and heat"))
	_hint(q, L("اختر جودة الرسومات المناسبة لجهازك (كلما زادت الجودة زاد استهلاك البطارية والحرارة)", "Pick the quality that suits your device (higher = more battery and heat)"))
	_seg(q, r(16, 50, 790, 46), "gfx_quality", qn, true, func(_i): _update_preview(), 20)
	var f := _panel(R(278, 302, 822, 110), L("معدل الإطارات (FPS)", "Frame rate (FPS)"), L("الإطارات الأعلى = حركة أنعم", "Higher FPS = smoother motion"))
	_hint(f, L("حدد معدل الإطارات للحصول على سلاسة لعب أفضل", "Set the frame rate for smoother play"))
	_seg(f, r(16, 50, 790, 46), "fps", ["30 FPS", "40 FPS", "60 FPS", "90 FPS", "120 FPS"], true, Callable(), 20)
	# preview
	var pv := Panel.new()
	pv.add_theme_stylebox_override("panel", UI.sb(Color(0, 0, 0, 1), P_HI, 2, 12, Color(1.0, 0.79, 0.2, 0.5), 10))
	var pr := R(1114, 188, 540, 232)
	pv.position = pr.position
	pv.size = pr.size
	pv.clip_contents = true
	page.add_child(pv)
	var img := UI.picture(pv, load("res://assets/lobby2/gfx.jpg"), Rect2(3, 3, pr.size.x - 6, pr.size.y - 6))
	_preview_mat = _grade_mat(int(_gv("gfx_style")), int(_gv("gfx_quality")))
	img.material = _preview_mat
	var ex := Button.new()
	UI.style_button(ex, UI.sb(Color(0, 0, 0, 0.45), Color(1, 1, 1, 0.3), 1, 6))
	ex.position = Vector2(pr.size.x - 48, 10)
	ex.size = Vector2(38, 38)
	ex.add_child(UI.icon("res://assets/icons/expand.svg", Rect2(8, 8, 22, 22)))
	ex.pressed.connect(_fullscreen_preview)
	pv.add_child(ex)
	var play := _action_btn(pv, Rect2(10, pr.size.y - 48, 176, 38), L("معاينة الجودة", "Preview"), "play", false, 16)
	play.pressed.connect(_fullscreen_preview)
	var cmp := _action_btn(pv, Rect2(pr.size.x - 128, pr.size.y - 48, 118, 38), L("مقارنة", "Compare"), "compare", false, 16)
	cmp.pressed.connect(func():
		var on: bool = float(_preview_mat.get_shader_parameter("split")) < 0.5
		_preview_mat.set_shader_parameter("split", 1.0 if on else 0.0)
		Game.toast(L("يسار: منخفضة · يمين: إعداداتك الحالية", "Left: low · Right: your settings") if on else L("تم إيقاف المقارنة", "Compare off")))
	cmp.set_meta("demo", "compare")
	# styles
	var sp := _panel(R(278, 434, 924, 168), L("نمط الرسومات (الفلتر اللوني)", "Graphics style (colour filter)"), L("يتطبق على كل شاشات اللعبة فوراً", "Applies to every screen instantly"))
	_style_thumbs(sp, r(14, 46, 896, 110))
	# shadows & lighting
	var shp := _panel(R(278, 614, 562, 188), L("الظل والإضاءة", "Shadows & lighting"), L("الظلال الأعلى أجمل وتستهلك أكثر", "Higher shadows look better but cost more"))
	var levels := [L("إيقاف", "Off"), L("منخفضة", "Low"), L("متوسطة", "Med"), L("عالية", "High"), L("قصوى", "Ultra")]
	var srows := [[L("جودة الظلال", "Shadows"), "shadow_q"], [L("جودة الإضاءة", "Lighting"), "light_q"], [L("انعكاسات الماء", "Water"), "water_q"]]
	for k in 3:
		_lbl(shp, srows[k][0], 18, Vector2(16 * fx, 54 + k * 44), 700, Color(1, 1, 1, 0.92), 130 * fx)
		_seg(shp, r(146, 50 + k * 44, 402, 36), srows[k][1], levels, false, Callable(), 15)
	# visual effects
	var ep := _panel(R(852, 614, 352, 188), L("التأثيرات المرئية", "Visual effects"), L("تأثيرات المعركة", "Battle effects"))
	var erows := [[L("تأثيرات الانفجار والدخان", "Explosions & smoke"), "fx_explosion"], [L("تأثيرات الرصاص والشرر", "Bullets & sparks"), "fx_bullets"], [L("تفاصيل الغبار والأتربة", "Dust & debris"), "fx_dust"], [L("تأثيرات الطقس الديناميكية", "Dynamic weather"), "fx_weather"]]
	for k in 4:
		_lbl(ep, erows[k][0], 17, Vector2(16 * fx, 50 + k * 34), 700, Color(1, 1, 1, 0.92), 260 * fx)
		_switch(ep, Vector2(ep.size.x - 70, 52 + k * 34), erows[k][1])
	# advanced
	var ap := _panel(R(1218, 434, 436, 368), L("إعدادات متقدمة", "Advanced"))
	var arows := [
		["sw", "(Anti-Aliasing) " + L("مضاد التعرج", "Anti-aliasing"), "aa", L("يقلل الحواف المسننة — يتطبق على الشخصية", "Smooths jagged edges")],
		["sw", "(AO) " + L("الانسداد المحيط", "Ambient occlusion"), "ao", L("ظلال ناعمة بالزوايا", "Soft contact shadows")],
		["sw", "(SSR) " + L("انعكاسات الشاشة", "Screen reflections"), "ssr", L("انعكاسات على الأسطح اللامعة", "Reflections on glossy surfaces")],
		["sw", "(Motion Blur) " + L("تشتت الحركة", "Motion blur"), "motion_blur", L("ضبابية عند الحركة السريعة", "Blur on fast motion")],
		["sw", "(DOF) " + L("عمق المجال", "Depth of field"), "dof", L("تمويه الخلفية عند التصويب", "Background blur when aiming")],
		["sw", "(Volumetric Fog) " + L("الضباب الحجمي", "Volumetric fog"), "vol_fog", L("ضباب واقعي مع الإضاءة", "Realistic lit fog")],
		["dd", L("جودة الظلال الديناميكية", "Dynamic shadows"), "dyn_shadow", [L("منخفضة", "Low"), L("متوسطة", "Medium"), L("عالية", "High"), L("قصوى", "Ultra")]],
		["dd", "(Textures) " + L("جودة الخامات", "Textures"), "textures", [L("منخفضة", "Low"), L("متوسطة", "Medium"), L("عالية", "High"), L("فائقة", "Ultra")]],
		["dd", "(Anisotropic) " + L("تصفية الخامات", "Texture filtering"), "aniso", ["2x", "4x", "8x", "16x"]],
	]
	for k in arows.size():
		var a: Array = arows[k]
		var y := 48.0 + k * 35.0
		_info(ap, Vector2(10 * fx, y), a[3] if a[0] == "sw" else L("يؤثر على وضوح الخامات والأداء", "Affects texture clarity and performance"))
		_lbl(ap, a[1], 16, Vector2(40 * fx, y - 1), 700, Color(1, 1, 1, 0.92), (230 if a[0] == "dd" else 300) * fx)
		if a[0] == "sw":
			_switch(ap, Vector2(ap.size.x - 70, y), a[2])
		else:
			_dd(ap, Rect2(ap.size.x - 150 * fx - 12, y - 3, 150 * fx, 32), a[2], a[3])
	# VRAM + device
	var vp := _panel(R(278, 816, 824, 100), L("استهلاك الذاكرة الرسومية (VRAM)", "Video memory (VRAM)"), L("القيمة الحقيقية المستخدمة الآن مقابل الحد المقترح لجودتك", "Real usage now vs the suggested budget for your quality"))
	var used := Performance.get_monitor(Performance.RENDER_VIDEO_MEM_USED) / 1073741824.0
	var budget: float = [1.0, 1.5, 2.0, 3.0, 4.0][int(_gv("gfx_quality"))]
	var br := r(18, 58, 360, 14)
	var bar_bg := UI.glass(vp, Color(1, 1, 1, 0.12), Color.TRANSPARENT, 6)
	bar_bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bar_bg.position = br.position
	bar_bg.size = br.size
	UI.grad_rect(vp, Rect2(br.position, Vector2(maxf(br.size.x * clampf(used / budget, 0.04, 1.0), 10), br.size.y)), [Color(0.95, 0.75, 0.2), Color(1.0, 0.8, 0.24)], [0.0, 1.0])
	_lbl(vp, "%.2f GB / %.1f GB" % [used, budget], 19, Vector2(390 * fx, 48), 800)
	var dv := 560.0 * fx
	_lbl(vp, L("معلومات الجهاز", "Device info"), 16, Vector2(dv, 6), 800)
	var ram := float(OS.get_memory_info().get("physical", 0)) / 1073741824.0
	var api := "Vulkan" if RenderingServer.get_video_adapter_api_version().begins_with("1.") else "OpenGL ES"
	var lines := ["GPU: " + RenderingServer.get_video_adapter_name().substr(0, 26), ("RAM: %d GB" % roundi(ram)) if ram > 0 else "RAM: —", "API: " + api]
	for k in 3:
		_lbl(vp, lines[k], 14, Vector2(dv, 30 + k * 20), 600, Color(1, 1, 1, 0.75), 220 * fx)
	vp.add_child(UI.icon("res://assets/icons/phone.svg", Rect2(vp.size.x - 44, 12, 28, 28), Color(1, 1, 1, 0.6)))
	_actions(838, 1118)

func _style_thumbs(parent: Control, rect: Rect2) -> void:
	_track("gfx_style")
	var names := [L("واقعي", "Realistic"), L("سينمائي", "Cinematic"), L("مشرق", "Bright"), L("كلاسيكي", "Classic"), L("بارد", "Cold"), L("دافئ", "Warm")]
	var tw := (rect.size.x - 5 * 8) / 6
	var tiles: Array[Button] = []
	var paint := func():
		for k in tiles.size():
			var on := k == int(_gv("gfx_style"))
			UI.style_button(tiles[k], UI.sb(Color(0, 0, 0, 1), P_HI if on else Color(1, 1, 1, 0.16), 3 if on else 1, 8, Color(1.0, 0.79, 0.2, 0.6) if on else Color.TRANSPARENT, 10 if on else 0))
			tiles[k].get_node("Chk").visible = on
	for k in 6:
		var b := Button.new()
		b.position = rect.position + Vector2(k * (tw + 8), 0)
		b.size = Vector2(tw, rect.size.y)
		b.clip_contents = true
		parent.add_child(b)
		var pic := UI.picture(b, load("res://assets/lobby2/gfx.jpg"), Rect2(3, 3, tw - 6, rect.size.y - 36))
		pic.material = _grade_mat(k, 3)
		b.add_child(UI.fill_label(UI.label(names[k], 17, 800), Rect2(0, rect.size.y - 34, tw, 32)))
		var chk := UI.icon("res://assets/icons/check.svg", Rect2(tw - 24, 5, 18, 18))
		chk.name = "Chk"
		b.add_child(chk)
		b.pressed.connect(func():
			_sv("gfx_style", k)
			paint.call()
			_update_preview())
		b.set_meta("demo", "style_%d" % k)
		tiles.append(b)
	paint.call()
	_repaint.append(paint)

func _update_preview() -> void:
	if _preview_mat:
		_apply_grade(_preview_mat, int(_gv("gfx_style")), int(_gv("gfx_quality")))

func _fullscreen_preview() -> void:
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.mouse_filter = Control.MOUSE_FILTER_STOP
	add_child(root)
	var bgc := ColorRect.new()
	bgc.color = Color.BLACK
	bgc.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bgc.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(bgc)
	var img := TextureRect.new()
	img.texture = load("res://assets/lobby2/gfx.jpg")
	img.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	img.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	img.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	img.material = _preview_mat.duplicate() if _preview_mat else _grade_mat(int(_gv("gfx_style")), int(_gv("gfx_quality")))
	img.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(img)
	var qn := QUALITY if Game.lang == "ar" else QUALITY_EN
	var tag := UI.label(L("معاينة: ", "Preview: ") + qn[int(_gv("gfx_quality"))] + "  ·  " + L("اضغط للرجوع", "tap to go back"), 22, 800)
	tag.position = Vector2(30, 24)
	root.add_child(tag)
	root.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			root.queue_free())

func _graphics_sub() -> void:
	var lv := [L("منخفضة", "Low"), L("متوسطة", "Medium"), L("عالية", "High")]
	match sub:
		1:
			_auto([
				{"t": L("معدل الإطارات", "Frame rate"), "rows": [
					["seg", "FPS", "fps", ["30", "40", "60", "90", "120"]],
					["sw", L("تنظيم الإطارات", "Frame pacing"), "frame_pacing", L("حركة أنعم بدون تقطيع", "Smoother, less stutter")],
					["sw", L("توفير البطارية (30 FPS)", "Battery saver (30 FPS)"), "battery_saver", L("يعمل الآن", "Works now")]]},
				{"t": L("عرض الأداء", "Performance overlay"), "rows": [
					["sw", L("إظهار FPS", "Show FPS"), "show_fps", L("عداد حقيقي أعلى الشاشة", "Real counter at the top")],
					["sw", L("إظهار البنغ", "Show ping"), "show_ping"],
					["sw", L("حماية من الحرارة", "Thermal guard"), "thermal"]]},
			])
		2:
			var sp := _panel(R(262, 172, 1394, 176), L("نمط الرسومات (الفلتر اللوني)", "Graphics style"))
			_style_thumbs(sp, Rect2(16, 48, sp.size.x - 32, 116))
			_auto([
				{"t": L("الألوان", "Colour"), "full": true, "rows": [
					["vol", L("السطوع", "Brightness"), "brightness", 0.6, 1.4],
					["vol", L("تشبّع الألوان", "Saturation"), "saturation", 0.0, 1.6]]},
			], 362)
		3:
			_auto([
				{"t": L("التأثيرات المرئية", "Visual effects"), "rows": [
					["sw", L("تأثيرات الانفجار والدخان", "Explosions & smoke"), "fx_explosion"],
					["sw", L("تأثيرات الرصاص والشرر", "Bullets & sparks"), "fx_bullets"],
					["sw", L("تفاصيل الغبار والأتربة", "Dust & debris"), "fx_dust"],
					["sw", L("تأثيرات الطقس الديناميكية", "Dynamic weather"), "fx_weather"]]},
				{"t": L("ما بعد المعالجة", "Post processing"), "rows": [
					["seg", L("جودة المؤثرات", "Effects quality"), "effects_q", lv],
					["sw", L("التوهج (Bloom)", "Bloom"), "bloom"],
					["sw", L("تشتت الحركة", "Motion blur"), "motion_blur"],
					["sw", L("العشب", "Grass"), "grass", L("إخفاء العشب يكشف الأعداء أكثر", "Hiding grass reveals enemies")]]},
			])
		4:
			var levels := [L("إيقاف", "Off"), L("منخفضة", "Low"), L("متوسطة", "Med"), L("عالية", "High"), L("قصوى", "Ultra")]
			_auto([
				{"t": L("الظل والإضاءة", "Shadows & lighting"), "full": true, "rows": [
					["seg", L("جودة الظلال", "Shadow quality"), "shadow_q", levels],
					["seg", L("جودة الإضاءة", "Lighting quality"), "light_q", levels],
					["seg", L("انعكاسات الماء", "Water reflections"), "water_q", levels],
					["dd", L("الظلال الديناميكية", "Dynamic shadows"), "dyn_shadow", [L("منخفضة", "Low"), L("متوسطة", "Medium"), L("عالية", "High"), L("قصوى", "Ultra")]],
					["sw", "(AO) " + L("الانسداد المحيط", "Ambient occlusion"), "ao"]]},
			])
		5:
			_auto([
				{"t": L("الدقة", "Resolution"), "rows": [
					["seg", L("دقة العرض", "Render scale"), "render_scale", ["75%", "100%", "125%"]],
					["seg", L("مسافة الرؤية", "View distance"), "view_dist", [L("قريبة", "Near"), L("متوسطة", "Mid"), L("بعيدة", "Far")]],
					["dd", L("جودة الخامات", "Textures"), "textures", [L("منخفضة", "Low"), L("متوسطة", "Medium"), L("عالية", "High"), L("فائقة", "Ultra")]],
					["dd", L("تصفية الخامات", "Anisotropic"), "aniso", ["2x", "4x", "8x", "16x"]]]},
				{"t": L("متقدم", "Advanced"), "rows": [
					["sw", L("مضاد التعرج", "Anti-aliasing"), "aa"],
					["sw", L("انعكاسات الشاشة (SSR)", "SSR"), "ssr"],
					["sw", L("عمق المجال (DOF)", "Depth of field"), "dof"],
					["sw", L("الضباب الحجمي", "Volumetric fog"), "vol_fog"]]},
			])
	_actions()

# =====================================================================
# 3 — Sensitivity (design: إعدادات الحساسية)
# =====================================================================
func _sensitivity() -> void:
	_title(L("إعدادات الحساسية", "Sensitivity settings"), L("نسبة مئوية — 100% هي الافتراضي", "Percent — 100% is default"))
	if sub != 0:
		_sens_sub()
		return
	var pp := _panel(R(262, 172, 1050, 80))
	pp.add_child(UI.icon("res://assets/icons/folder.svg", Rect2(16 * fx, 10, 26, 26), Color(0.83, 0.72, 0.41)))
	_lbl(pp, L("ملف الحساسية", "Sensitivity profile"), 20, Vector2(50 * fx, 6), 900)
	_seg(pp, r(56, 38, 480, 34), "sens_profile", [L("نوب", "Rookie"), L("متوازن", "Balanced"), L("محترف", "Pro"), L("مخصص", "Custom")], false, _apply_profile, 18)
	var ed := Button.new()
	UI.style_button(ed, UI.sb(DIM, Color(1, 1, 1, 0.2), 1, 6))
	var er := r(548, 36, 38, 38)
	ed.position = er.position
	ed.size = Vector2(38, 38)
	ed.add_child(UI.icon("res://assets/icons/edit.svg", Rect2(8, 8, 22, 22)))
	ed.pressed.connect(_manage_files)
	pp.add_child(ed)
	var imp := _action_btn(pp, r(640, 36, 112, 38), L("استيراد", "Import"), "download", false, 17)
	imp.pressed.connect(func(): _import_code("WZX-SENS:", func(d):
		for k in SENS_KEYS:
			if d.has(k):
				Game.set_setting(k, d[k])
		Game.set_setting("sens_profile", 3)
		_refresh()))
	var exp := _action_btn(pp, r(764, 36, 112, 38), L("تصدير", "Export"), "upload", false, 17)
	exp.pressed.connect(func(): _export_code("WZX-SENS:", _sens_dict()))
	var rs := _action_btn(pp, r(896, 12, 142, 40), L("إعادة التعيين", "Reset"), "refresh", false, 17)
	rs.pressed.connect(func():
		Game.reset_settings(SENS_KEYS + ["sens_profile"])
		_refresh()
		Game.toast(L("رجعت الحساسية للافتراضي", "Sensitivity reset")))
	var pv := Panel.new()
	pv.add_theme_stylebox_override("panel", UI.sb(Color.BLACK, P_HI, 2, 12, Color(1.0, 0.79, 0.2, 0.5), 10))
	var pr := R(1326, 172, 330, 212)
	pv.position = pr.position
	pv.size = pr.size
	pv.clip_contents = true
	page.add_child(pv)
	UI.picture(pv, load("res://assets/lobby2/scope.jpg"), Rect2(3, 3, pr.size.x - 6, pr.size.y - 6))
	_brackets(pv)
	var tp := _action_btn(pv, Rect2(pr.size.x - 190, pr.size.y - 46, 180, 36), L("معاينة الحساسية", "Test"), "play", false, 16)
	tp.pressed.connect(_sens_test)
	tp.set_meta("demo", "sens_test")
	var cam := _panel(R(262, 262, 520, 222), L("حساسية الكاميرا (نظرة حرة)", "Camera (free look)"), L("سرعة تلفّت الكاميرا", "How fast the camera turns"))
	var cn := [L("حساسية الكاميرا العامة", "General"), L("كاميرا منظور الشخص الأول", "FPP camera"), L("كاميرا منظور الشخص الثالث", "TPP camera"), L("كاميرا أثناء القفز/الانزلاق", "Jump / slide"), L("كاميرا أثناء التركيز", "While focusing")]
	for k in 5:
		_sl(cam, r(14, 46 + k * 34, 494, 32), cn[k], "cam5", k, 1, 300, 1, 1.0, 0.42, 16)
	var ads := _panel(R(796, 262, 516, 222), L("حساسية التصويب (ADS)", "ADS sensitivity"), L("أثناء فتح المنظار", "While aiming down sights"))
	var an := [L("الحساسية العامة للتصويب", "General"), L("تصويب (FPP)", "FPP"), L("تصويب (TPP)", "TPP"), L("تصويب الانحناء", "Crouched"), L("تصويب أثناء الحركة", "Moving")]
	for k in 5:
		_sl(ads, r(14, 46 + k * 34, 490, 32), an[k], "ads5", k, 1, 300, 1, 1.0, 0.42, 16)
	var sc := _panel(R(262, 492, 1050, 128), L("حساسية المنظار", "Scope sensitivity"), L("لكل نوع منظار", "Per scope"))
	var sn := [L("منظار حديدي / نقطة حمراء", "Iron / red dot"), L("منظار 2x", "2x"), L("منظار 3x", "3x"), L("منظار 4x", "4x"), L("منظار 6x", "6x"), L("منظار 8x", "8x")]
	for k in 6:
		_sl(sc, r(14 + (k / 3) * 520, 42 + (k % 3) * 28, 500, 28), sn[k], "scope6", k, 1, 300, 1, 1.0, 0.42, 16)
	var adv := _panel(R(1332, 398, 324, 222), L("إعدادات متقدمة", "Advanced"), L("خيارات للمحترفين", "Pro options"))
	var advr := [[L("تثبيت الحساسية عند تغير الإطار", "Lock on FOV change"), "sens_lock_zoom"], [L("تجميع الحساسية (Smoothing)", "Smoothing"), "sens_smooth"], [L("تصحيح انحراف التصويب", "Aim correction"), "aim_correct"], [L("تسارع الحساسية", "Acceleration"), "sens_accel"], [L("ربط حساسية الكاميرا والتصويب", "Link camera & ADS"), "link_cam_ads"]]
	for k in 5:
		_lbl(adv, advr[k][0], 15, Vector2(14 * fx, 48 + k * 34), 700, Color(1, 1, 1, 0.92), adv.size.x - 96)
		_switch(adv, Vector2(adv.size.x - 68, 50 + k * 34), advr[k][1])
	var gy := _panel(R(262, 628, 522, 218), L("حساسية الجيروسكوب", "Gyroscope"), L("تحريك التصويب بإمالة الجهاز", "Aim by tilting the phone"))
	_seg(gy, r(170, 36, 338, 30), "gyro_mode", [L("إيقاف", "Off"), L("أثناء التصويب فقط", "ADS only"), L("دائماً", "Always")], false, Callable(), 14)
	var gn := [L("حساسية الجيروسكوب العامة", "General"), L("جيرو (منظار حديدي)", "Iron sight"), L("جيرو (2x - 3x)", "2x - 3x"), L("جيرو (4x - 6x)", "4x - 6x"), L("جيرو (8x)", "8x")]
	for k in 5:
		_sl(gy, r(14, 74 + k * 28, 494, 28), gn[k], "gyro5", k, 1, 400, 1, 1.0, 0.42, 15)
	var vh := _panel(R(798, 628, 414, 160), L("حساسية المركبات", "Vehicles"), L("أثناء القيادة", "While driving"), null, "car")
	var vn := [L("حساسية قيادة المركبات", "Driving"), L("حساسية توجيه المركبة", "Steering"), L("حساسية إطلاق النار من المركبة", "Firing from vehicle")]
	for k in 3:
		_sl(vh, r(14, 48 + k * 36, 388, 32), vn[k], "veh3", k, 1, 300, 1, 1.0, 0.46, 15)
	var mv := _panel(R(1226, 628, 430, 160), L("حساسية الحركة", "Movement"), L("الجري والقفز والانزلاق", "Run, jump, slide"), null, "run")
	var mn := [L("حساسية الجري", "Running"), L("حساسية الانزلاق", "Sliding"), L("حساسية القفز", "Jumping")]
	for k in 3:
		_sl(mv, r(14, 48 + k * 36, 404, 32), mn[k], "move3", k, 1, 300, 1, 1.0, 0.36, 15)
	var mf := _action_btn(page, R(268, 864, 246, 52), L("إدارة الملفات", "Manage files"), "folder", false, 20)
	mf.pressed.connect(_manage_files)
	_actions(864)

func _brackets(p: Control) -> void:
	var s := p.size
	for c in [Vector2(12, 12), Vector2(s.x - 12, 12), Vector2(12, s.y - 12), Vector2(s.x - 12, s.y - 12)]:
		var dx := 1.0 if c.x < s.x / 2 else -1.0
		var dy := 1.0 if c.y < s.y / 2 else -1.0
		var l := Line2D.new()
		l.points = PackedVector2Array([c + Vector2(0, 20 * dy), c, c + Vector2(20 * dx, 0)])
		l.width = 3
		l.default_color = P_HI
		p.add_child(l)

func _sens_dict() -> Dictionary:
	var d := {}
	for k in SENS_KEYS:
		d[k] = Game.settings[k]
	return d

func _apply_profile(i: int) -> void:
	if i == 3:
		return
	var m: float = [0.8, 1.0, 1.25][i]
	for k in SENS_KEYS:
		var arr: Array = (Game.DEFAULTS[k] as Array).duplicate()
		for j in arr.size():
			arr[j] = clampi(roundi(arr[j] * m), 1, 400)
		Game.set_setting(k, arr)
	Game.set_setting("sens_profile", i)
	_refresh()
	Game.toast(L("تم تطبيق ملف الحساسية", "Profile applied"))

func _sens_sub() -> void:
	var sn := [L("منظار حديدي / نقطة حمراء", "Iron / red dot"), L("منظار 2x", "2x"), L("منظار 3x", "3x"), L("منظار 4x", "4x"), L("منظار 6x", "6x"), L("منظار 8x", "8x")]
	var old := [L("بدون منظار", "No scope"), L("نقطة حمراء", "Red dot"), "2x", "4x", "8x"]
	match sub:
		1:
			var rows := []
			for k in 6:
				rows.append(["sl", sn[k], "scope6", k, 1, 300])
			var rows2 := []
			for k in 5:
				rows2.append(["sl", old[k], "fire_sens", k, 1, 300])
			_auto([{"t": L("حساسية المنظار", "Scope sensitivity"), "rows": rows}, {"t": L("حساسية أثناء الإطلاق", "Firing sensitivity"), "rows": rows2}])
		2:
			var an := [L("الحساسية العامة للتصويب", "General"), L("تصويب (FPP)", "FPP"), L("تصويب (TPP)", "TPP"), L("تصويب الانحناء", "Crouched"), L("تصويب أثناء الحركة", "Moving")]
			var rows := []
			for k in 5:
				rows.append(["sl", an[k], "ads5", k, 1, 300])
			_auto([{"t": L("حساسية التصويب (ADS)", "ADS"), "full": true, "rows": rows}])
		3:
			var gn := [L("حساسية الجيروسكوب العامة", "General"), L("جيرو (منظار حديدي)", "Iron sight"), L("جيرو (2x - 3x)", "2x - 3x"), L("جيرو (4x - 6x)", "4x - 6x"), L("جيرو (8x)", "8x")]
			var rows := []
			for k in 5:
				rows.append(["sl", gn[k], "gyro5", k, 1, 400])
			var ok := not Input.get_gyroscope().is_zero_approx() or OS.has_feature("mobile")
			_auto([
				{"t": L("الجيروسكوب", "Gyroscope"), "rows": [
					["seg", L("تفعيل", "Mode"), "gyro_mode", [L("إيقاف", "Off"), L("أثناء التصويب", "ADS only"), L("دائماً", "Always")]],
					["txt", L("حالة الحساس", "Sensor"), L("متوفر", "Available") if ok else L("غير متوفر بهذا الجهاز", "Not available"), Color(0.5, 1, 0.55) if ok else Color(1, 0.55, 0.45)],
					["seg", L("وضع الجهاز", "Orientation"), "gyro_level", [L("مسطح", "Flat"), L("عادي", "Normal"), L("عمودي", "Upright")]],
					["sw", L("عكس المحور الأفقي", "Invert X"), "gyro_inv_x"],
					["sw", L("عكس المحور العمودي", "Invert Y"), "gyro_inv_y"],
					["vol", L("نعومة الحركة", "Smoothing"), "gyro_smooth"]]},
				{"t": L("حساسية الجيروسكوب", "Gyro sensitivity"), "rows": rows},
			])
		4:
			_auto([{"t": L("حساسية المركبات", "Vehicles"), "full": true, "rows": [
				["sl", L("حساسية قيادة المركبات", "Driving"), "veh3", 0, 1, 300],
				["sl", L("حساسية توجيه المركبة", "Steering"), "veh3", 1, 1, 300],
				["sl", L("حساسية إطلاق النار من المركبة", "Firing"), "veh3", 2, 1, 300],
				["sl", L("حساسية كاميرا المركبة", "Vehicle camera"), "veh_cam_sens", -1, 1, 300],
				["sl", L("حساسية الطيران بالمظلة", "Parachute"), "para_sens", -1, 1, 300]]}])
		5:
			_auto([{"t": L("حساسية الحركة", "Movement"), "full": true, "rows": [
				["sl", L("حساسية الجري", "Running"), "move3", 0, 1, 300],
				["sl", L("حساسية الانزلاق", "Sliding"), "move3", 1, 1, 300],
				["sl", L("حساسية القفز", "Jumping"), "move3", 2, 1, 300],
				["sl", L("كاميرا المنظور الثالث", "TPP camera"), "tpp_cam", -1, 1, 300]]}])
	_actions()

## Drag on a full-screen scope view: the image moves by your real camera sensitivity.
func _sens_test() -> void:
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.mouse_filter = Control.MOUSE_FILTER_STOP
	root.clip_contents = true
	add_child(root)
	var bgc := ColorRect.new()
	bgc.color = Color.BLACK
	bgc.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	bgc.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(bgc)
	var img := TextureRect.new()
	img.texture = load("res://assets/lobby2/scope.jpg")
	img.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	img.size = Vector2(W, H) * 1.6
	img.position = -(img.size - Vector2(W, H)) / 2
	img.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(img)
	var tag := UI.label(L("اسحب لتجربة حساسيتك (%d%%)", "Drag to feel your sensitivity (%d%%)") % int(_gv("cam5", 0)), 22, 800)
	tag.position = Vector2(30, 24)
	root.add_child(tag)
	var back := _action_btn(root, Rect2(W - 200, 20, 170, 50), L("رجوع", "Back"), "arrow_l")
	back.pressed.connect(root.queue_free)
	var dragging := [false]
	root.gui_input.connect(func(e):
		if e is InputEventMouseButton:
			dragging[0] = e.pressed
		elif e is InputEventMouseMotion and dragging[0]:
			var m := float(_gv("cam5", 0)) / 100.0
			img.position = (img.position + e.relative * m).clamp(Vector2(W, H) - img.size, Vector2.ZERO))

func _manage_files() -> void:
	var p := _popup(L("إدارة ملفات الحساسية", "Sensitivity files"), Vector2(760, 470))
	var slots: Dictionary = Game.profile.get("sens_slots", {})
	for i in 3:
		var row := UI.glass(p, Color(1, 1, 1, 0.05), EDGE, 8)
		row.position = Vector2(30, 90.0 + i * 110)
		row.size = Vector2(700, 96)
		var has := slots.has(str(i))
		_lbl(row, L("ملف %d", "File %d") % (i + 1), 22, Vector2(20, 12), 900)
		_lbl(row, (L("محفوظ", "Saved") + " · " + str(slots[str(i)].get("date", ""))) if has else L("فارغ", "Empty"), 16, Vector2(20, 52), 600, Color(1, 1, 1, 0.6))
		var sv := _action_btn(row, Rect2(370, 24, 150, 48), L("حفظ", "Save"), "upload", true, 18)
		var ld := _action_btn(row, Rect2(532, 24, 150, 48), L("تحميل", "Load"), "download", false, 18)
		sv.pressed.connect(func():
			var d := _sens_dict()
			d["date"] = Time.get_date_string_from_system()
			slots[str(i)] = d
			Game.profile["sens_slots"] = slots
			Game.save()
			Game.toast(L("تم حفظ الملف %d", "Saved to file %d") % (i + 1))
			p.get_parent().queue_free())
		ld.pressed.connect(func():
			if not slots.has(str(i)):
				Game.toast(L("هذا الملف فارغ", "This file is empty"), true)
				return
			for k in SENS_KEYS:
				if slots[str(i)].has(k):
					Game.set_setting(k, slots[str(i)][k])
			Game.set_setting("sens_profile", 3)
			_refresh()
			Game.toast(L("تم تحميل الملف %d", "Loaded file %d") % (i + 1))
			p.get_parent().queue_free())

func _export_code(prefix: String, data: Variant) -> void:
	DisplayServer.clipboard_set(prefix + Marshalls.utf8_to_base64(JSON.stringify(data)))
	Game.toast(L("تم نسخ الكود — شاركه مع أصدقائك", "Code copied — share it with friends"))

func _import_code(prefix: String, apply: Callable) -> void:
	var t := DisplayServer.clipboard_get().strip_edges()
	if not t.begins_with(prefix):
		Game.toast(L("انسخ كود صحيح أولاً ثم اضغط استيراد", "Copy a valid code first, then tap import"), true)
		return
	var d: Variant = JSON.parse_string(Marshalls.base64_to_utf8(t.substr(prefix.length())))
	if not (d is Dictionary):
		Game.toast(L("الكود غير صالح", "Invalid code"), true)
		return
	apply.call(d)
	Game.toast(L("تم الاستيراد", "Imported"))

# =====================================================================
# generic pages
# =====================================================================
func _audio() -> void:
	_title(L("إعدادات الصوت", "Audio settings"))
	match sub:
		0:
			_auto([{"t": L("مستوى الصوت", "Volume"), "full": true, "rows": [
				["vol", L("الصوت العام", "Master"), "vol_master"],
				["vol", L("الموسيقى", "Music"), "vol_music"],
				["vol", L("المؤثرات الصوتية", "Effects"), "vol_sfx"],
				["vol", L("أصوات الواجهة", "Interface"), "vol_ui"]]}])
		1:
			_auto([
				{"t": L("الدردشة الصوتية", "Voice chat"), "rows": [
					["sw", L("سماعة الفريق", "Team speaker"), "voice"],
					["sw", L("الميكروفون", "Microphone"), "mic"],
					["seg", L("وضع الميكروفون", "Mic mode"), "voice_mode", [L("اضغط للتحدث", "Push"), L("مفتوح", "Open")]],
					["seg", L("القناة", "Channel"), "voice_channel", [L("الفريق", "Team"), L("الكل", "All")]],
					["sw", L("دخول الصوت تلقائياً", "Auto-join voice"), "auto_voice"]]},
				{"t": L("المستوى", "Levels"), "rows": [
					["vol", L("صوت اللاعبين", "Voices"), "vol_voice"],
					["vol", L("حساسية الميكروفون", "Mic"), "vol_mic"]]},
			])
		2:
			_auto([{"t": L("جودة الصوت", "Quality"), "full": true, "rows": [
				["seg", L("جودة الصوت", "Audio quality"), "audio_q", [L("عادية", "Normal"), L("عالية", "High"), L("فائقة", "Ultra")]],
				["sw", L("تعزيز صوت الخطوات", "Enhanced footsteps"), "footsteps"],
				["sw", L("صوت الإصابة", "Hit sound"), "hit_sound"],
				["sw", L("كتم بالخلفية", "Mute in background"), "mute_bg"]]}])
	_actions()

func _vibration() -> void:
	_title(L("إعدادات الاهتزاز", "Vibration"))
	_auto([
		{"t": L("الاهتزاز", "Vibration"), "rows": [
			["sw", L("تفعيل الاهتزاز", "Enable vibration"), "vibration"],
			["vol", L("قوة الاهتزاز", "Strength"), "vib_strength"],
			["btn", L("تجربة الاهتزاز", "Test vibration"), L("جرّب", "Test"), _vib_test]]},
		{"t": L("متى يهتز", "When"), "rows": [
			["sw", L("عند إطلاق النار", "Firing"), "vib_fire"],
			["sw", L("عند الإصابة", "Getting hit"), "vib_hit"],
			["sw", L("الانفجارات القريبة", "Nearby explosions"), "vib_explosion"],
			["sw", L("داخل المركبات", "In vehicles"), "vib_vehicle"],
			["sw", L("أزرار القوائم", "Menu buttons"), "vib_ui"]]},
	], 120)
	_actions()

func _vib_test() -> void:
	Input.vibrate_handheld(int(120 + 380 * float(_gv("vib_strength"))))
	Game.toast(L("إذا جهازك يدعم الاهتزاز راح تحسه الآن", "If your phone supports it, you feel it now"))

func _notifications() -> void:
	_title(L("إشعارات اللعبة", "Notifications"))
	_auto([
		{"t": L("الإشعارات", "Notifications"), "rows": [
			["sw", L("كل الإشعارات", "All notifications"), "notif_all"],
			["sw", L("طلبات الصداقة", "Friend requests"), "notif_friends"],
			["sw", L("دعوات الفريق", "Squad invites"), "notif_team"],
			["sw", L("الفعاليات والمكافآت", "Events & rewards"), "notif_events"]]},
		{"t": L("أخرى", "Other"), "rows": [
			["sw", L("عروض المتجر", "Shop offers"), "notif_shop"],
			["sw", L("البريد", "Mail"), "notif_mail"],
			["sw", L("صوت الإشعار", "Notification sound"), "notif_sound"],
			["sw", L("عدم الإزعاج ليلاً", "Quiet hours at night"), "quiet_hours"]]},
	], 120)
	_actions()

func _privacy() -> void:
	_title(L("الخصوصية والأمان", "Privacy & security"))
	var three := [L("الجميع", "Everyone"), L("الأصدقاء", "Friends"), L("لا أحد", "No one")]
	match sub:
		0:
			_auto([{"t": L("الخصوصية", "Privacy"), "full": true, "rows": [
				["seg", L("الملف الشخصي", "Profile"), "profile_vis", [L("عام", "Public"), L("الأصدقاء", "Friends"), L("خاص", "Private")]],
				["sw", L("إظهار الدولة", "Show country"), "show_country"],
				["sw", L("مشاركة سجل المباريات", "Share match history"), "share_history"],
				["seg", L("المشاهدة", "Spectating"), "spectate", three],
				["sw", L("الظهور للاعبين القريبين", "Nearby players"), "nearby"]]}])
		1:
			_auto([{"t": L("الأصدقاء", "Friends"), "full": true, "rows": [
				["seg", L("طلبات الصداقة", "Friend requests"), "friend_req", [L("الجميع", "Everyone"), L("أصدقاء الأصدقاء", "FoF"), L("لا أحد", "No one")]],
				["seg", L("دعوات الفريق", "Squad invites"), "team_inv", three],
				["seg", L("حالة الاتصال", "Status"), "online_status", [L("متصل", "Online"), L("مشغول", "Busy"), L("مخفي", "Invisible")]]]}])
		2:
			_auto([{"t": L("الدردشة", "Chat"), "full": true, "rows": [
				["sw", L("فلتر الكلمات المسيئة", "Profanity filter"), "chat_filter"],
				["sw", L("رسائل الغرباء", "Messages from strangers"), "stranger_chat"],
				["btn", L("قائمة الحظر", "Block list"), L("عرض", "View"), func(): Game.toast(L("قائمة الحظر فارغة", "Your block list is empty"))]]}])
	_actions()

func _language() -> void:
	_title(L("اللغة والمنطقة", "Language & region"))
	var lp := _panel(R(262, 120, 1394, 200), L("لغة اللعبة", "Game language"))
	var langs := [["ar", "العربية"], ["en", "English"]]
	for i in 2:
		var code: String = langs[i][0]
		var on := Game.lang == code
		var bw := (lp.size.x - 36) / 2 - 12
		var b := _action_btn(lp, Rect2(18 + i * (bw + 24), 60, bw, 110), langs[i][1], "check" if on else "globe2", on, 30)
		b.set_meta("demo", "lang_" + code)
		b.pressed.connect(func(): Game.set_language(code))
	_auto([{"t": L("المنطقة والشبكة", "Region & network"), "full": true, "rows": [
		["seg", L("منطقة الخادم", "Server region"), "region", [L("الشرق الأوسط", "Middle East"), L("أوروبا", "Europe"), L("آسيا", "Asia"), L("أمريكا", "Americas")]],
		["seg", L("لغة الأصوات", "Voice language"), "voice_lang", [L("العربية", "Arabic"), "English"]],
		["seg", L("نوع الاتصال", "Connection"), "net_mode", [L("تلقائي", "Auto"), "Wi-Fi", L("بيانات", "Data")]],
		["sw", L("وضع تأخير منخفض", "Low latency"), "low_latency"]]}], 336)
	_actions()

func _downloads() -> void:
	_title(L("التنزيلات", "Downloads"))
	var ok := Color(0.5, 1, 0.55)
	_auto([
		{"t": L("حزم الموارد", "Resource packs"), "full": true, "rows": [
			["txt", L("الحزمة الأساسية", "Core pack"), L("مثبتة · ضمن اللعبة", "Installed · built in"), ok],
			["txt", L("خريطة وادي الرماد", "Ash Valley map"), L("مثبتة", "Installed"), ok],
			["txt", L("أصوات عالية الجودة", "HD audio"), L("قريباً", "Coming soon"), Color(1, 0.8, 0.4)],
			["txt", L("خامات فائقة الدقة", "Ultra textures"), L("قريباً", "Coming soon"), Color(1, 0.8, 0.4)]]},
		{"t": L("إعدادات التنزيل", "Download settings"), "full": true, "rows": [
			["sw", L("التنزيل عبر Wi-Fi فقط", "Wi-Fi only"), "dl_wifi_only"],
			["sw", L("تنزيل التحديثات تلقائياً", "Auto-download updates"), "dl_auto"],
			["sw", L("التنزيل بالخلفية", "Download in background"), "dl_bg"]]},
	], 120)
	_actions()

func _resources() -> void:
	_title(L("الموارد والأداء", "Resources & performance"))
	_auto([
		{"t": L("التخزين", "Storage"), "rows": [
			["txt", L("حجم اللعبة", "Game size"), "%.0f MB" % (OS.get_static_memory_usage() / 1048576.0 + 60.0)],
			["btn", L("مسح الذاكرة المؤقتة", "Clear cache"), L("مسح", "Clear"), func(): Game.toast(L("تم مسح الذاكرة المؤقتة (%d ملف)", "Cache cleared (%d files)") % _clear_cache())],
			["btn", L("إصلاح الموارد", "Repair resources"), L("فحص", "Check"), _repair],
			["sw", L("إرسال تقارير الأعطال", "Crash reports"), "crash_report"]]},
		{"t": L("الأداء", "Performance"), "rows": [
			["sw", L("تحميل مسبق للموارد", "Preload resources"), "preload"],
			["sw", L("تحميل سريع", "Fast loading"), "fast_load"],
			["sw", L("إظهار FPS", "Show FPS"), "show_fps"],
			["sw", L("وضع توفير البطارية", "Battery saver"), "battery_saver"]]},
		{"t": L("استعادة", "Restore"), "full": true, "rows": [
			["btn", L("استعادة كل الإعدادات للافتراضي", "Reset every setting"), L("استعادة الكل", "Reset all"), _reset_all, true]]},
	], 120)
	_actions()

func _reset_all() -> void:
	Game.reset_settings(Game.DEFAULTS.keys())
	show_tab(tab, sub)
	Game.toast(L("تمت استعادة كل الإعدادات", "All settings restored"))

func _clear_cache() -> int:
	var n := 0
	var d := DirAccess.open("user://")
	if d:
		for f in d.get_files():
			if f.ends_with(".tmp") or f.ends_with(".cache"):
				d.remove(f)
				n += 1
	return n

func _repair() -> void:
	var files := ["res://assets/lobby2/bg.jpg", "res://assets/lobby2/operator.png", "res://assets/models/Soldier.glb", "res://scenes/Lobby.tscn", "res://assets/ui/icon.png"]
	var bad := 0
	for f in files:
		if not ResourceLoader.exists(f):
			bad += 1
	if bad == 0:
		Game.toast(L("تم فحص الموارد — كل الملفات سليمة", "Resources checked — all files OK"))
	else:
		Game.toast(L("يوجد %d ملف تالف — أعد تثبيت اللعبة", "%d damaged files — reinstall the game") % bad, true)

# =====================================================================
# 9 — Account & linking (PUBG-style flow)
# =====================================================================
func _links() -> Dictionary:
	return Game.profile.get("links", {})

func _security_level() -> int:
	var n := _links().size() + (1 if Game.profile.get("two_fa", false) else 0)
	return clampi(n, 0, 2)

func _right_label(parent: Control, text: String, size: int, right: float, y: float, w: float, col := Color.WHITE) -> Label:
	var l := UI.label(text, size, 800, col)
	l.position = Vector2(right - w, y)
	l.size = Vector2(w, size + 16)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	l.clip_text = true
	parent.add_child(l)
	return l

func _account() -> void:
	if sub == 1:
		show_tab(0)
		return
	_title(L("الحساب وربط", "Account & linking"))
	var p := Game.profile
	var ap := _panel(R(262, 172, 1394, 470), L("الحساب", "Account"))
	var rows := [L("الحالة", "Status"), L("ربط الحسابات", "Linked accounts"), L("التحقق الأمني", "Security verification"), L("أمان الحساب", "Account security"), L("الجهاز الحالي", "Current device"), L("مدة استخدام الحساب على هذا الجهاز", "Time on this device"), L("معرّف اللاعب", "Player ID")]
	for i in rows.size():
		var y := 56.0 + i * 58
		if i > 0:
			var sep := ColorRect.new()
			sep.color = Color(1, 1, 1, 0.07)
			sep.position = Vector2(18, y - 4)
			sep.size = Vector2(ap.size.x - 36, 1)
			ap.add_child(sep)
		_lbl(ap, rows[i], 21, Vector2(24 * fx, y + 6), 700, Color(1, 1, 1, 0.92), 520)
	var rx := ap.size.x - 24
	var lvl := _security_level()
	var safe := lvl >= 1
	var scol := Color(0.45, 0.95, 0.5) if safe else Color(1, 0.75, 0.35)
	_right_label(ap, L("الحساب آمن", "Account secure") if safe else L("الحساب غير مربوط", "Account not linked"), 21, rx - 40, 60, 360, scol)
	ap.add_child(UI.icon("res://assets/icons/shield.svg", Rect2(rx - 32, 64, 30, 30), scol))
	var plats := [["mail2", "email"], ["facebook", "facebook"], ["google", "google"]]
	for k in plats.size():
		var pid: String = plats[k][1]
		var linked := _links().has(pid)
		var pb := Button.new()
		UI.style_button(pb, UI.sb(Color(1, 1, 1, 0.1) if linked else Color(1, 1, 1, 0.04), Color(1, 1, 1, 0.3) if linked else Color(1, 1, 1, 0.1), 1, 8))
		pb.position = Vector2(rx - 62 - k * 70, 108)
		pb.size = Vector2(62, 50)
		var ic := UI.icon("res://assets/icons/%s.svg" % plats[k][0], Rect2(15, 9, 32, 32))
		ic.modulate = Color.WHITE if linked else Color(1, 1, 1, 0.35)
		pb.add_child(ic)
		if linked:
			var bd := Panel.new()
			bd.add_theme_stylebox_override("panel", UI.sb(Color(0.15, 0.7, 0.35), Color.WHITE, 1, 9))
			bd.position = Vector2(44, 32)
			bd.size = Vector2(18, 18)
			bd.mouse_filter = Control.MOUSE_FILTER_IGNORE
			bd.add_child(UI.icon("res://assets/icons/check.svg", Rect2(3, 3, 12, 12)))
			pb.add_child(bd)
		pb.pressed.connect(func():
			if _links().has(pid):
				_confirm_unlink(pid)
			else:
				_link_start(pid))
		pb.set_meta("demo", "plat_" + pid)
		ap.add_child(pb)
	var plus := Button.new()
	UI.style_button(plus, UI.sb(Color(0.6, 0.47, 0.12, 0.5), P_HI, 2, 8, Color(1.0, 0.79, 0.2, 0.5), 8))
	plus.position = Vector2(rx - 62 - 3 * 70 - 4, 108)
	plus.size = Vector2(62, 50)
	plus.add_child(UI.icon("res://assets/icons/plus.svg", Rect2(16, 10, 30, 30)))
	plus.pressed.connect(_link_menu)
	plus.set_meta("demo", "link_add")
	ap.add_child(plus)
	var on2: bool = p.get("two_fa", false)
	var en := _action_btn(ap, Rect2(rx - 120, 168, 120, 46), L("إيقاف", "Disable") if on2 else L("تفعيل", "Enable"), "", false, 19)
	en.pressed.connect(func():
		if on2:
			Game.profile["two_fa"] = false
			Game.save()
			show_tab(tab, sub)
		else:
			_verify(L("تفعيل التحقق الأمني", "Enable security verification"), "phone", func(_v):
				Game.profile["two_fa"] = true
				Game.save()
				_success(L("تم تفعيل التحقق الأمني", "Security verification enabled"), str(_v))))
	en.set_meta("demo", "twofa")
	_right_label(ap, L("مفعل", "Enabled") if on2 else L("غير مفعل", "Not enabled"), 19, rx - 134, 176, 200, Color(0.45, 0.95, 0.5) if on2 else Color(1, 1, 1, 0.7))
	var names := [[L("ضعيف", "Weak"), Color(1, 0.45, 0.35)], [L("متوسط", "Medium"), Color(1, 0.8, 0.3)], [L("عالي", "High"), Color(0.45, 0.95, 0.5)]]
	_right_label(ap, L("مستوى الأمان: ", "Security level: ") + names[lvl][0], 20, rx - 40, 234, 400, names[lvl][1])
	ap.add_child(UI.icon("res://assets/icons/shield.svg", Rect2(rx - 30, 236, 28, 28), names[lvl][1]))
	var dev := OS.get_name() + "  •  " + OS.get_model_name()
	var days := maxi(1, int((Time.get_unix_time_from_system() - float(p.get("created", Time.get_unix_time_from_system()))) / 86400.0) + 1)
	_right_label(ap, dev, 21, rx, 290, 560)
	_right_label(ap, L("%d يوم", "%d days") % days, 21, rx - 40, 348, 300)
	ap.add_child(UI.icon("res://assets/icons/clock.svg", Rect2(rx - 30, 352, 28, 28)))
	_right_label(ap, str(p.get("id", "")), 21, rx - 60, 406, 400)
	var cp := Button.new()
	UI.style_button(cp, UI.sb(DIM, Color(1, 1, 1, 0.2), 1, 6))
	cp.position = Vector2(rx - 48, 400)
	cp.size = Vector2(46, 40)
	cp.add_child(UI.icon("res://assets/icons/copy.svg", Rect2(12, 9, 22, 22)))
	cp.pressed.connect(func():
		DisplayServer.clipboard_set(str(p.get("id", "")))
		Game.toast(L("تم نسخ المعرّف", "ID copied")))
	ap.add_child(cp)
	var ip := _panel(R(262, 654, 1394, 110), L("الهوية", "Identity"))
	UI.picture(ip, Game.my_face(), Rect2(20 * fx, 46, 52, 52))
	_lbl(ip, str(p.get("name", "")) + "   ·   " + Game.country_name(str(p.get("country", ""))), 22, Vector2(84 * fx, 56), 800)
	var edc := _action_btn(ip, Rect2(ip.size.x - 420, 50, 196, 46), L("تعديل الشخصية", "Edit character"), "edit", false, 18)
	edc.pressed.connect(func(): Game.goto("res://scenes/Creator.tscn"))
	var tut := _action_btn(ip, Rect2(ip.size.x - 212, 50, 196, 46), L("شرح اللوبي", "Lobby tutorial"), "help", false, 18)
	tut.pressed.connect(_tutorial)
	var out := _action_btn(page, R(268, 800, 222, 54), L("تسجيل الخروج", "Log out"), "logout", false, 20)
	out.pressed.connect(_confirm_logout)
	var cs := _action_btn(page, R(504, 800, 226, 54), L("خدمة العملاء", "Customer service"), "headset", false, 20)
	cs.pressed.connect(func(): Game.toast(L("خدمة العملاء تحتاج اتصال بالسيرفر — قريباً", "Customer service needs the online server — coming soon")))
	for k in 2:
		var lk := Button.new()
		UI.style_button(lk, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 2))
		var t: String = [L("سياسة الخصوصية", "Privacy policy"), L("اتفاقية المستخدم", "User agreement")][k]
		var rr := R(1240 + k * 210, 808, 196, 40)
		lk.position = rr.position
		lk.size = rr.size
		lk.add_child(UI.fill_label(UI.label(t, 18, 700, Color(0.85, 0.85, 0.92)), Rect2(0, 0, rr.size.x, 36)))
		var ul := ColorRect.new()
		ul.color = Color(0.85, 0.85, 0.92, 0.6)
		ul.position = Vector2(20, 36)
		ul.size = Vector2(rr.size.x - 40, 1)
		lk.add_child(ul)
		lk.pressed.connect(func(): _doc(k))
		page.add_child(lk)

func _doc(k: int) -> void:
	var p := _popup([L("سياسة الخصوصية", "Privacy policy"), L("اتفاقية المستخدم", "User agreement")][k], Vector2(900, 560))
	var body: String = [
		L("• حساب الضيف وإعداداتك محفوظة على جهازك فقط.\n• لا نرسل اسمك أو بريدك لأي جهة.\n• البريد المربوط يُستخدم فقط لاسترجاع حسابك عند تشغيل السيرفر.\n• تقدر تحذف بياناتك بأي وقت من «تسجيل الخروج».", "• Your guest account and settings are stored on your device only.\n• Your name or email is never sent to anyone.\n• A linked email is only used to recover your account once the server is live.\n• Delete your data any time with «Log out»."),
		L("• اللعب النظيف واحترام اللاعبين.\n• ممنوع الغش أو استخدام برامج خارجية.\n• العملات داخل اللعبة لا تُسترجع نقداً.\n• نحتفظ بحق إيقاف الحسابات المخالفة.", "• Play fair and respect other players.\n• No cheating or third-party tools.\n• In-game currency is not refundable for cash.\n• Accounts that break the rules may be suspended."),
	][k]
	var l := UI.label(body, 21, 600, Color(1, 1, 1, 0.9))
	l.position = Vector2(50, 90)
	l.size = Vector2(800, 420)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	p.add_child(l)

## Generic popup in the design style (dim + panel + close X). Returns the panel.
func _popup(title: String, sz: Vector2) -> Panel:
	var root := Control.new()
	root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.6)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var p := Panel.new()
	p.add_theme_stylebox_override("panel", UI.sb(Color(0.07, 0.09, 0.11, 0.98), Color(1.0, 0.8, 0.24, 0.7), 2, 14, Color(1.0, 0.79, 0.2, 0.45), 18))
	p.position = (Vector2(W, H) - sz) / 2
	p.size = sz
	root.add_child(p)
	p.add_child(UI.fill_label(UI.label(title, 27, 900), Rect2(60, 10, sz.x - 120, 52)))
	var sep := ColorRect.new()
	sep.color = Color(1, 1, 1, 0.12)
	sep.position = Vector2(20, 66)
	sep.size = Vector2(sz.x - 40, 1)
	p.add_child(sep)
	var x := Button.new()
	UI.style_button(x, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 6))
	x.position = Vector2(sz.x - 60, 12)
	x.size = Vector2(46, 46)
	x.add_child(UI.icon("res://assets/icons/close.svg", Rect2(10, 10, 26, 26)))
	x.pressed.connect(root.queue_free)
	x.set_meta("demo", "popup_close")
	p.add_child(x)
	p.pivot_offset = sz / 2
	p.scale = Vector2(0.92, 0.92)
	p.create_tween().tween_property(p, "scale", Vector2.ONE, 0.2).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	return p

## Step 1: choose the platform (Google / Facebook / Email).
func _link_menu() -> void:
	var p := _popup(L("ربط حساب", "Link account"), Vector2(560, 330))
	_lbl(p, L("اختر طريقة الربط", "Choose a method"), 19, Vector2(0, 74), 700, Color(1, 1, 1, 0.75), 560).horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var opts := [["google", "google", L("ربط بحساب Google", "Link Google")], ["facebook", "facebook", L("ربط بحساب Facebook", "Link Facebook")], ["mail2", "email", L("ربط بالبريد الإلكتروني", "Link email")]]
	for k in 3:
		var o: Array = opts[k]
		var b := Button.new()
		UI.style_button(b, UI.sb(Color(1, 1, 1, 0.06), Color(1, 1, 1, 0.18), 1, 8))
		b.position = Vector2(70, 112 + k * 64)
		b.size = Vector2(420, 54)
		b.add_child(UI.icon("res://assets/icons/%s.svg" % o[0], Rect2(20, 11, 32, 32)))
		b.add_child(UI.fill_label(UI.label(o[2], 20, 800), Rect2(60, 0, 300, 54)))
		b.add_child(UI.icon("res://assets/icons/arrow_r.svg", Rect2(380, 16, 22, 22), Color(1, 1, 1, 0.7)))
		if _links().has(o[1]):
			b.add_child(UI.icon("res://assets/icons/check.svg", Rect2(350, 16, 22, 22), Color(0.45, 0.95, 0.5)))
		var pid: String = o[1]
		b.pressed.connect(func():
			p.get_parent().queue_free()
			_link_start(pid))
		b.set_meta("demo", "link_" + pid)
		p.add_child(b)

## Step 2: security verification before binding (account not linked on this device before).
func _link_start(pid: String) -> void:
	if _links().has(pid):
		Game.toast(L("هذا الحساب مربوط مسبقاً", "Already linked"))
		return
	if pid != "email":
		var nm := "Google" if pid == "google" else "Facebook"
		Game.toast(L("ربط %s يحتاج تسجيل الدخول الرسمي في النسخة الأونلاين — قريباً. اربط بالبريد الآن", "%s linking needs official sign-in in the online version — coming soon. Use email for now") % nm)
		return
	_verify(L("التحقق الأمني", "Security verification"), "email", func(addr):
		var l := _links()
		l["email"] = addr
		Game.profile["links"] = l
		Game.save()
		_success(L("تم ربط البريد الإلكتروني", "Email linked"), str(addr)))

## Verification popup → code popup. method: "email" | "phone". done(value) on success.
func _verify(title: String, method: String, done: Callable) -> void:
	var p := _popup(title, Vector2(640, 560))
	p.add_child(UI.icon("res://assets/icons/shield.svg", Rect2(298, 76, 44, 44)))
	var box := UI.glass(p, Color(1, 1, 1, 0.05), Color(1, 1, 1, 0.14), 8)
	box.position = Vector2(30, 160)
	box.size = Vector2(580, 76)
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	box.add_child(UI.icon("res://assets/icons/phone.svg", Rect2(526, 18, 40, 40)))
	var b1 := UI.label(L("هذا الحساب لم يتم ربطه مسبقاً على هذا الجهاز", "This account was never linked on this device"), 18, 800)
	b1.position = Vector2(14, 8)
	b1.size = Vector2(500, 30)
	b1.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	box.add_child(b1)
	var b2 := UI.label(L("سيُرسل رمز لمرة واحدة للتأكد أنك صاحب الحساب.", "A one-time code confirms you own the account."), 14, 600, Color(1, 0.8, 0.45))
	b2.position = Vector2(14, 40)
	b2.size = Vector2(500, 26)
	b2.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	box.add_child(b2)
	var msg := UI.label(L("لضمان أمان حسابك، يلزم التحقق من الجهاز قبل ربط الحساب الجديد.", "To keep your account safe, verify this device before linking."), 17, 700, Color(1, 1, 1, 0.85))
	msg.position = Vector2(30, 124)
	msg.size = Vector2(580, 30)
	msg.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(msg)
	_lbl(p, L("طريقة التحقق", "Verification method"), 19, Vector2(0, 250), 800, Color.WHITE, 640).horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	var ms := [["mail2", L("رمز التحقق عبر البريد", "Email code"), "email"], ["phone", L("رمز التحقق عبر الهاتف", "Phone code"), "phone"], ["shield", L("التحقق من الهوية", "Identity check"), "id"]]
	var sel := [method]
	var btns: Array[Button] = []
	var field := LineEdit.new()
	var paint := func():
		for k in btns.size():
			var on: bool = ms[k][2] == sel[0]
			UI.style_button(btns[k], UI.sb(Color(0.6, 0.47, 0.12, 0.5) if on else Color(1, 1, 1, 0.05), P_HI if on else Color(1, 1, 1, 0.15), 2 if on else 1, 8))
		field.placeholder_text = L("اكتب بريدك الإلكتروني", "Your email address") if sel[0] == "email" else L("رقم هاتفك مع رمز الدولة", "Phone number with country code")
		field.virtual_keyboard_type = LineEdit.KEYBOARD_TYPE_EMAIL_ADDRESS if sel[0] == "email" else LineEdit.KEYBOARD_TYPE_PHONE
	for k in 3:
		var b := Button.new()
		b.position = Vector2(30 + k * 196, 290)
		b.size = Vector2(184, 84)
		b.add_child(UI.icon("res://assets/icons/%s.svg" % ms[k][0], Rect2(74, 8, 36, 36)))
		b.add_child(UI.fill_label(UI.label(ms[k][1], 15, 800), Rect2(0, 48, 184, 30)))
		var mid: String = ms[k][2]
		b.pressed.connect(func():
			if mid == "id":
				Game.toast(L("التحقق من الهوية يحتاج السيرفر — قريباً", "Identity check needs the server — coming soon"))
				return
			sel[0] = mid
			paint.call())
		b.set_meta("demo", "vm_" + mid)
		p.add_child(b)
		btns.append(b)
	field.position = Vector2(60, 390)
	field.size = Vector2(520, 54)
	field.add_theme_font_override("font", Game.font(800))
	field.add_theme_font_size_override("font_size", 21)
	field.add_theme_color_override("font_placeholder_color", Color(1, 1, 1, 0.35))
	var es := UI.sb(Color(0, 0, 0, 0.45), Color(1, 1, 1, 0.22), 1, 8)
	es.content_margin_left = 16
	es.content_margin_right = 16
	field.add_theme_stylebox_override("normal", es)
	var ef := es.duplicate() as StyleBoxFlat
	ef.border_color = P_HI
	field.add_theme_stylebox_override("focus", ef)
	field.set_meta("demo", "verify_field")
	p.add_child(field)
	paint.call()
	var send := _action_btn(p, Rect2(120, 466, 400, 58), L("إرسال رمز التحقق", "Send code"), "", true, 22)
	send.set_meta("demo", "verify_send")
	send.pressed.connect(func():
		var v := field.text.strip_edges()
		if sel[0] == "email" and RegEx.create_from_string("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").search(v) == null:
			Game.toast(L("اكتب بريد إلكتروني صحيح", "Enter a valid email"), true)
			return
		if sel[0] == "phone" and RegEx.create_from_string("^\\+?[0-9]{8,15}$").search(v.replace(" ", "")) == null:
			Game.toast(L("اكتب رقم هاتف صحيح", "Enter a valid phone number"), true)
			return
		p.get_parent().queue_free()
		_code_step(v, done))

## 6-digit code with resend timer. Without a live server the code is shown in-game (test mode).
func _code_step(target: String, done: Callable) -> void:
	var code := ["%06d" % randi_range(0, 999999)]
	var p := _popup(L("أدخل رمز التحقق", "Enter the code"), Vector2(600, 420))
	var m := UI.label(L("أرسلنا رمزاً من 6 أرقام إلى", "We sent a 6-digit code to") + "\n" + target, 18, 700, Color(1, 1, 1, 0.85))
	m.position = Vector2(30, 76)
	m.size = Vector2(540, 56)
	m.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(m)
	var f := LineEdit.new()
	f.max_length = 6
	f.alignment = HORIZONTAL_ALIGNMENT_CENTER
	f.virtual_keyboard_type = LineEdit.KEYBOARD_TYPE_NUMBER
	f.position = Vector2(150, 146)
	f.size = Vector2(300, 66)
	f.add_theme_font_override("font", Game.font(900))
	f.add_theme_font_size_override("font_size", 36)
	var es := UI.sb(Color(0, 0, 0, 0.45), P_HI, 2, 10)
	f.add_theme_stylebox_override("normal", es)
	f.add_theme_stylebox_override("focus", es)
	f.placeholder_text = "••••••"
	f.set_meta("demo", "code_field")
	p.add_child(f)
	var note := UI.label(L("وضع تجريبي بدون سيرفر — الرمز يظهر بالإشعار بالأعلى", "Test mode without a server — the code appears in the notice above"), 14, 600, Color(1, 0.8, 0.45))
	note.position = Vector2(20, 222)
	note.size = Vector2(560, 24)
	note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(note)
	var timer := UI.label("", 17, 700, Color(1, 1, 1, 0.6))
	timer.position = Vector2(40, 290)
	timer.size = Vector2(220, 30)
	timer.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(timer)
	var resend := _action_btn(p, Rect2(40, 330, 220, 54), L("إعادة الإرسال", "Resend"), "refresh", false, 18)
	var ok := _action_btn(p, Rect2(280, 330, 280, 54), L("تأكيد", "Confirm"), "check", true, 22)
	ok.set_meta("demo", "code_ok")
	var left := [60]
	var tick := func():
		left[0] = maxi(0, left[0] - 1)
		timer.text = (L("إعادة الإرسال بعد %d ث", "Resend in %ds") % left[0]) if left[0] > 0 else ""
		resend.disabled = left[0] > 0
		resend.modulate.a = 0.45 if left[0] > 0 else 1.0
	var t := Timer.new()
	t.wait_time = 1.0
	t.autostart = true
	t.timeout.connect(tick)
	p.add_child(t)
	tick.call()
	p.set_meta("code", code[0])
	Game.toast(L("رمز التحقق: %s", "Verification code: %s") % code[0])
	resend.pressed.connect(func():
		if left[0] > 0:
			return
		code[0] = "%06d" % randi_range(0, 999999)
		p.set_meta("code", code[0])
		left[0] = 61
		tick.call()
		Game.toast(L("رمز التحقق: %s", "Verification code: %s") % code[0]))
	ok.pressed.connect(func():
		if f.text.strip_edges() != code[0]:
			Game.toast(L("الرمز غير صحيح", "Wrong code"), true)
			return
		p.get_parent().queue_free()
		done.call(target))

## Demo helper: the code in the open code popup.
func current_code() -> String:
	for c in get_children():
		for p in c.get_children():
			if p is Panel and p.has_meta("code"):
				return str(p.get_meta("code"))
	return ""

func _success(title: String, detail: String) -> void:
	var p := _popup(title, Vector2(560, 320))
	p.add_child(UI.icon("res://assets/icons/shield.svg", Rect2(250, 84, 60, 60), Color(0.45, 0.95, 0.5)))
	var l := UI.label(detail + "\n" + L("مستوى أمان حسابك ارتفع", "Your account security went up"), 19, 700, Color(1, 1, 1, 0.85))
	l.position = Vector2(20, 156)
	l.size = Vector2(520, 60)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(l)
	var ok := _action_btn(p, Rect2(160, 236, 240, 56), L("تم", "Done"), "check", true, 22)
	ok.set_meta("demo", "success_ok")
	ok.pressed.connect(func():
		p.get_parent().queue_free()
		show_tab(tab, sub))

func _confirm_unlink(pid: String) -> void:
	var p := _popup(L("إلغاء الربط؟", "Unlink?"), Vector2(560, 300))
	var l := UI.label(L("سيتم إلغاء ربط %s من حسابك.", "%s will be unlinked from your account.") % str(_links()[pid]), 19, 700, Color(1, 1, 1, 0.85))
	l.position = Vector2(20, 90)
	l.size = Vector2(520, 60)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	p.add_child(l)
	var no := _action_btn(p, Rect2(40, 200, 220, 56), L("إلغاء", "Cancel"), "", false, 20)
	no.pressed.connect(func(): p.get_parent().queue_free())
	var yes := _action_btn(p, Rect2(300, 200, 220, 56), L("إلغاء الربط", "Unlink"), "", true, 20)
	yes.pressed.connect(func():
		var lk := _links()
		lk.erase(pid)
		Game.profile["links"] = lk
		Game.save()
		p.get_parent().queue_free()
		show_tab(tab, sub))

func _confirm_logout() -> void:
	var p := _popup(L("تسجيل الخروج؟", "Log out?"), Vector2(640, 320))
	var warn := L("حسابك غير مربوط — حساب الضيف وتقدّمك سيُحذفان نهائياً.", "Your account is not linked — your guest account and progress will be deleted.") if _links().is_empty() else L("ستحتاج بريدك المربوط للدخول مرة ثانية عند تشغيل السيرفر.", "You will need your linked email to sign in again once the server is live.")
	var l := UI.label(warn, 19, 700, Color(1, 0.8, 0.6))
	l.position = Vector2(30, 90)
	l.size = Vector2(580, 80)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	p.add_child(l)
	var no := _action_btn(p, Rect2(60, 220, 240, 58), L("إلغاء", "Cancel"), "", false, 21)
	no.pressed.connect(func(): p.get_parent().queue_free())
	var yes := _action_btn(p, Rect2(340, 220, 240, 58), L("خروج", "Log out"), "logout", true, 21)
	yes.pressed.connect(Game.logout)

# =====================================================================
# header actions
# =====================================================================
func _sync() -> void:
	if _links().is_empty():
		Game.toast(L("اربط حسابك أولاً لحفظ نسخة من إعداداتك", "Link your account first to back up your settings"))
		show_tab(9)
		return
	var c := ConfigFile.new()
	c.set_value("game", "settings", Game.settings)
	c.save("user://settings_backup.cfg")
	Game.toast(L("تم حفظ نسخة من إعداداتك على الجهاز — المزامنة السحابية قريباً", "Settings backed up on this device — cloud sync coming soon"))

func _export_all() -> void:
	var d := {}
	for k in Game.settings:
		if k != "hud_layout":
			d[k] = Game.settings[k]
	_export_code("WZX-SET:", d)

func _reset_page() -> void:
	if _keys.is_empty():
		Game.toast(L("لا توجد إعدادات لاستعادتها في هذا القسم", "Nothing to reset here"))
		return
	Game.reset_settings(_keys.duplicate())
	show_tab(tab, sub)
	Game.toast(L("تمت استعادة الإعدادات الافتراضية", "Defaults restored"))
