extends ScreenBase
## Guest registration — player name, country, birth year. Step 1 of 2.

const NAME_MIN := 3
const NAME_MAX := 14

var name_edit: LineEdit
var name_hint: Label
var country_btn: Button
var year_lbl: Label
var card_name: Label
var card_country: Label
var card_year: Label
var country := "IQ"
var year := 2004
var panel: Panel
var picker: Control

func _ready() -> void:
	setup(load("res://assets/ui/login_bg.png"))
	bg.modulate = Color(0.32, 0.32, 0.36)
	ken_burns(1.04, 30.0)
	UI.embers(stage, Rect2(0, 700, 1672, 240), 40)
	country = str(Game.profile.get("country", "IQ"))
	year = int(Game.profile.get("birth_year", 2004))
	_build()
	version_label()
	Game.start_music()
	panel.modulate.a = 0
	panel.scale = Vector2(0.96, 0.96)
	var tw := create_tween()
	tw.tween_property(panel, "modulate:a", 1.0, 0.4).set_delay(0.3)
	tw.parallel().tween_property(panel, "scale", Vector2.ONE, 0.5).set_delay(0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)

func _build() -> void:
	var W := 1060.0
	var H := 640.0
	panel = UI.glass(hud, Color(0.04, 0.05, 0.07, 0.9), Color(1, 1, 1, 0.12), 10)
	UI.at(panel, 0.5, 0.5, -W / 2, -H / 2 + 10, W, H)
	panel.pivot_offset = Vector2(W, H) / 2
	UI.accent(panel, Rect2(0, 0, W, 3))
	panel.add_child(UI.fill_label(UI.label(Game.L("إنشاء هويتك القتالية", "CREATE YOUR PROFILE"), 34, 900), Rect2(0, 18, W, 50)))
	panel.add_child(UI.fill_label(UI.label(Game.L("الخطوة 1 من 2 — معلومات اللاعب", "Step 1 of 2 — player info"), 19, 600, Color(1, 1, 1, 0.6)), Rect2(0, 64, W, 30)))
	# step dots
	for i in 2:
		var d := Panel.new()
		d.add_theme_stylebox_override("panel", UI.sb(UI.RED if i == 0 else Color(1, 1, 1, 0.2), Color.TRANSPARENT, 0, 3))
		d.position = Vector2(W / 2 - 46 + i * 50, 100)
		d.size = Vector2(42, 5)
		panel.add_child(d)

	# ---- soldier ID card (live preview) ----
	var card := UI.glass(panel, Color(0.09, 0.1, 0.12, 1), Color(1, 0.5, 0.35, 0.35), 8)
	card.position = Vector2(40, 140)
	card.size = Vector2(380, 440)
	card.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.grad_rect(card, Rect2(0, 0, 380, 70), [Color(0.6, 0.06, 0.04, 0.9), Color(0.25, 0.03, 0.02, 0.9)], [0.0, 1.0])
	card.add_child(UI.fill_label(UI.label(Game.L("بطاقة الجندي", "SOLDIER ID"), 24, 900), Rect2(0, 10, 380, 50)))
	var av := UI.glass(card, Color(0.03, 0.03, 0.04, 1), Color(1, 1, 1, 0.2), 70)
	av.mouse_filter = Control.MOUSE_FILTER_IGNORE
	av.position = Vector2(120, 92)
	av.size = Vector2(140, 140)
	av.add_child(UI.icon("res://assets/icons/user.svg", Rect2(30, 26, 80, 80), Color(1, 1, 1, 0.5)))
	card_name = UI.fill_label(UI.label("—", 30, 900), Rect2(10, 244, 360, 46))
	card.add_child(card_name)
	card_country = UI.fill_label(UI.label("", 20, 700, Color(1, 0.75, 0.6)), Rect2(10, 290, 360, 30))
	card.add_child(card_country)
	card_year = UI.fill_label(UI.label("", 18, 600, Color(1, 1, 1, 0.6)), Rect2(10, 322, 360, 28))
	card.add_child(card_year)
	card.add_child(UI.fill_label(UI.label("ID  " + str(Game.profile.get("id", "Guest")), 18, 700, Color(1, 1, 1, 0.45)), Rect2(10, 380, 360, 30)))

	# ---- form ----
	var fx := 470.0
	var fw := W - fx - 50
	panel.add_child(_field_title(Game.L("اسم اللاعب", "Player name"), Vector2(fx, 140)))
	name_edit = LineEdit.new()
	name_edit.position = Vector2(fx, 178)
	name_edit.size = Vector2(fw - 74, 62)
	name_edit.max_length = NAME_MAX
	name_edit.placeholder_text = Game.L("اكتب اسمك (3 إلى 14 حرف)", "Type your name (3–14 chars)")
	name_edit.text = str(Game.profile.get("name", ""))
	name_edit.add_theme_font_override("font", Game.font(800))
	name_edit.add_theme_font_size_override("font_size", 26)
	name_edit.add_theme_color_override("font_placeholder_color", Color(1, 1, 1, 0.35))
	name_edit.add_theme_color_override("caret_color", UI.RED_HI)
	var es := UI.sb(Color(0, 0, 0, 0.45), Color(1, 1, 1, 0.22), 1, 6)
	es.content_margin_left = 18
	es.content_margin_right = 18
	var ef := es.duplicate() as StyleBoxFlat
	ef.border_color = UI.RED_HI
	name_edit.add_theme_stylebox_override("normal", es)
	name_edit.add_theme_stylebox_override("focus", ef)
	name_edit.text_changed.connect(func(_t): _refresh())
	name_edit.set_meta("demo", "name")
	panel.add_child(name_edit)
	var dice := UI.btn(panel, "", Vector2(62, 62), "glass", "res://assets/icons/dice.svg")
	dice.position = Vector2(fx + fw - 62, 178)
	(dice.get_node("Icon") as TextureRect).position = Vector2(14, 14)
	(dice.get_node("Icon") as TextureRect).size = Vector2(34, 34)
	dice.pressed.connect(_random_name)
	dice.set_meta("demo", "dice")
	name_hint = UI.label("", 17, 600, Color(1, 1, 1, 0.55), false)
	name_hint.position = Vector2(fx + 4, 244)
	name_hint.size = Vector2(fw, 26)
	panel.add_child(name_hint)

	panel.add_child(_field_title(Game.L("الدولة", "Country"), Vector2(fx, 290)))
	country_btn = UI.btn(panel, "", Vector2(fw, 62), "glass", "res://assets/icons/flag.svg", 24)
	country_btn.position = Vector2(fx, 328)
	country_btn.pressed.connect(_open_picker)
	country_btn.set_meta("demo", "country")
	var chev := UI.icon("res://assets/icons/arrow_r.svg", Rect2(fw - 44, 19, 24, 24), Color(1, 1, 1, 0.6))
	chev.rotation_degrees = 90
	chev.pivot_offset = Vector2(12, 12)
	country_btn.add_child(chev)

	panel.add_child(_field_title(Game.L("سنة الميلاد", "Birth year"), Vector2(fx, 410)))
	var minus := UI.btn(panel, "-", Vector2(62, 62), "glass", "", 30)
	minus.position = Vector2(fx, 448)
	minus.pressed.connect(func(): _set_year(year - 1))
	var yb := UI.glass(panel, Color(0, 0, 0, 0.45), Color(1, 1, 1, 0.22), 6)
	yb.position = Vector2(fx + 72, 448)
	yb.size = Vector2(fw - 144, 62)
	year_lbl = UI.fill_label(UI.label("", 28, 900), Rect2(0, -2, fw - 144, 62))
	yb.add_child(year_lbl)
	var plus := UI.btn(panel, "+", Vector2(62, 62), "glass", "", 30)
	plus.position = Vector2(fx + fw - 62, 448)
	plus.pressed.connect(func(): _set_year(year + 1))
	minus.set_meta("demo", "year_minus")

	var next := UI.btn(panel, Game.L("التالي: تصميم الشخصية", "Next: create character"), Vector2(fw, 64), "primary", "res://assets/icons/arrow_r.svg", 24)
	next.position = Vector2(fx, 545)
	next.pressed.connect(_on_next)
	next.set_meta("demo", "next")
	_refresh()

func _field_title(text: String, pos: Vector2) -> Label:
	var l := UI.label(text, 20, 800, Color(1, 1, 1, 0.8), false)
	l.position = pos
	l.size = Vector2(500, 32)
	return l

func _validate() -> String:
	var n := name_edit.text.strip_edges()
	if n.length() < NAME_MIN:
		return Game.L("الاسم قصير — 3 أحرف على الأقل", "Name too short — at least 3 characters")
	var re := RegEx.create_from_string("^[\\p{L}\\p{N}_\\.\\-]+$")
	if re.search(n) == null:
		return Game.L("مسموح: حروف عربية أو إنجليزية، أرقام، _ . -", "Allowed: letters, digits, _ . -")
	return ""

func _refresh() -> void:
	var n := name_edit.text.strip_edges()
	card_name.text = n if n != "" else "—"
	card_country.text = Game.country_name(country)
	UI.btn_text(country_btn, Game.country_name(country))
	year_lbl.text = str(year)
	card_year.text = Game.L("مواليد ", "Born ") + str(year)
	var err := _validate()
	if n == "":
		name_hint.text = "%d/%d" % [0, NAME_MAX]
		name_hint.add_theme_color_override("font_color", Color(1, 1, 1, 0.5))
	elif err != "":
		name_hint.text = err
		name_hint.add_theme_color_override("font_color", Color(1, 0.45, 0.35))
	else:
		name_hint.text = Game.L("الاسم متاح", "Name available") + "   %d/%d" % [n.length(), NAME_MAX]
		name_hint.add_theme_color_override("font_color", Color(0.45, 0.95, 0.5))

func _set_year(y: int) -> void:
	var now := int(Time.get_datetime_dict_from_system().year)
	year = clampi(y, now - 80, now - 7)
	_refresh()

func _random_name() -> void:
	var ar := ["صقر", "ذيب", "نمر", "برق", "رعد", "شبح", "قناص", "سهم"]
	var en := ["Falcon", "Wolf", "Tiger", "Storm", "Thunder", "Ghost", "Sniper", "Arrow"]
	var base: Array = ar if Game.lang == "ar" else en
	name_edit.text = "%s_%d" % [base[randi() % base.size()], randi_range(10, 999)]
	_refresh()

func set_name_text(t: String) -> void:
	name_edit.text = t
	name_edit.caret_column = t.length()
	_refresh()

func _open_picker() -> void:
	picker = Control.new()
	picker.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(picker)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.65)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	dim.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			_close_picker())
	picker.add_child(dim)
	var W := 1000.0
	var H := 700.0
	var p := UI.glass(picker, Color(0.05, 0.06, 0.08, 0.98), Color(1, 1, 1, 0.14), 10)
	UI.at(p, 0.5, 0.5, -W / 2, -H / 2, W, H)
	UI.accent(p, Rect2(0, 0, W, 3))
	p.add_child(UI.fill_label(UI.label(Game.L("اختر دولتك", "Choose your country"), 28, 900), Rect2(0, 14, W, 50)))
	var sc := ScrollContainer.new()
	sc.position = Vector2(30, 80)
	sc.size = Vector2(W - 60, H - 110)
	sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	p.add_child(sc)
	var grid := GridContainer.new()
	grid.columns = 4
	grid.add_theme_constant_override("h_separation", 10)
	grid.add_theme_constant_override("v_separation", 10)
	sc.add_child(grid)
	for c in Game.COUNTRIES:
		var code: String = c[0]
		var b := UI.btn(grid, Game.country_name(code), Vector2(225, 64), "primary" if code == country else "glass", "", 21)
		b.set_meta("demo", "country_" + code)
		b.pressed.connect(func():
			country = code
			_refresh()
			_close_picker())

func _close_picker() -> void:
	if picker:
		picker.queue_free()
		picker = null

func _on_next() -> void:
	var err := _validate()
	if err != "":
		Game.toast(err, true)
		var tw := name_edit.create_tween()
		var x := name_edit.position.x
		for i in 3:
			tw.tween_property(name_edit, "position:x", x + 10, 0.04)
			tw.tween_property(name_edit, "position:x", x - 10, 0.04)
		tw.tween_property(name_edit, "position:x", x, 0.04)
		return
	Game.profile["name"] = name_edit.text.strip_edges()
	Game.profile["country"] = country
	Game.profile["birth_year"] = year
	Game.save()
	Game.goto("res://scenes/Creator.tscn")
