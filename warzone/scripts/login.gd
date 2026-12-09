extends ScreenBase
## Screen 2 — sign-in. Layout measured from the design (1672x941 art space).

const R_APPLE := Rect2(352, 637, 303, 63)
const R_FB := Rect2(685, 637, 303, 63)
const R_GOOGLE := Rect2(1018, 637, 303, 63)
const R_GUEST := Rect2(672, 762, 328, 46)
const DIVIDER_Y := 728.0
const R_AGREE := Rect2(600, 830, 470, 42)
const LOGO := Rect2(485, 455, 740, 140)

var agree := false
var texts := {}
var side_labels := {}
var check_box: Button
var check_mark: TextureRect
var agree_lbl: RichTextLabel
var agree_row: Control
var fb_style: StyleBoxFlat
var intro_items: Array[Control] = []
var side_box: Control
var toast: PanelContainer
var toast_lbl: Label
var popup_root: Control
var popup_kind := ""
var _pop_progress: ProgressBar
var _pop_status: Label
var _pop_btn: Button
var _signing := false

class Spinner extends Control:
	func _process(d: float) -> void:
		rotation += d * 7.0
	func _draw() -> void:
		draw_arc(size / 2, size.x / 2 - 3, 0.0, PI * 1.5, 40, Color(1, 1, 1, 0.95), 4.0, true)
		draw_arc(size / 2, size.x / 2 - 3, PI * 1.5, TAU, 20, Color(0.16, 0.9, 0.83, 0.9), 4.0, true)

func _ready() -> void:
	focus_y = 0.78
	setup(load("res://assets/ui/login_bg.png"))
	ken_burns(1.045, 28.0)
	UI.fog(stage, Rect2(0, 560, 1672, 381), 0.28)
	UI.embers(stage, Rect2(0, 700, 1672, 240), 70)
	UI.shine(stage, LOGO, 5.0)
	_build_social()
	_build_divider()
	_build_guest()
	_build_agree()
	_build_side()
	version_label()
	_build_toast()
	Game.language_changed.connect(_relabel)
	Game.start_music()
	_intro()

# ---------------- building ----------------
func _make_btn(r: Rect2, kind: String, icon_path: String, key: String, icon_size := 36.0) -> Button:
	var b := Button.new()
	b.position = r.position
	b.size = r.size
	var txt := Color(0.05, 0.05, 0.06)
	var style: StyleBoxFlat
	match kind:
		"white":
			style = UI.sb(Color(0.93, 0.93, 0.95), Color(1, 1, 1, 0.95), 2, 9, Color(0, 0, 0, 0.5), 8)
		"blue":
			style = UI.sb(Color(0.04, 0.33, 0.93), Color(0.55, 0.78, 1.0, 1.0), 2, 9, Color(0.16, 0.45, 1.0, 0.8), 14)
			txt = Color.WHITE
			fb_style = style
		_:
			style = UI.sb(Color(0.09, 0.12, 0.16, 0.74), Color(1, 1, 1, 0.42), 2, 7, Color(0, 0, 0, 0.45), 6)
			txt = Color.WHITE
	UI.style_button(b, style)
	# glossy top highlight like the design
	var gloss_a := 0.55 if kind == "white" else 0.22
	UI.grad_rect(b, Rect2(3, 3, r.size.x - 6, r.size.y * 0.48), [Color(1, 1, 1, gloss_a), Color(1, 1, 1, 0.0)], [0.0, 1.0], true)
	var has_icon := icon_path != ""
	if has_icon:
		b.add_child(UI.icon(icon_path, Rect2(24, (r.size.y - icon_size) / 2, icon_size, icon_size)))
	var l := UI.fill_label(UI.label(Game.t(key), 22 if r.size.y > 50 else 21, 800, txt, kind != "white"), Rect2(64 if has_icon else 10, -2, r.size.x - 82, r.size.y))
	b.add_child(l)
	texts[key] = l
	stage.add_child(b)
	UI.press_fx(b)
	intro_items.append(b)
	b.set_meta("demo", key)
	return b

func _build_social() -> void:
	_make_btn(R_APPLE, "white", "res://assets/icons/apple.svg", "login_apple").pressed.connect(_on_social.bind("apple"))
	_make_btn(R_FB, "blue", "res://assets/icons/facebook.svg", "login_facebook", 34).pressed.connect(_on_social.bind("facebook"))
	_make_btn(R_GOOGLE, "white", "res://assets/icons/google.svg", "login_google", 34).pressed.connect(_on_social.bind("google"))
	# "coming soon" ribbons on the social buttons
	for r in [R_APPLE, R_FB, R_GOOGLE]:
		var tag := Panel.new()
		tag.add_theme_stylebox_override("panel", UI.sb(Color(0.13, 0.85, 0.78), Color(0.49, 1.0, 0.95), 1, 4, Color(0, 0, 0, 0.5), 4))
		tag.position = Vector2(r.position.x + r.size.x - 70, r.position.y - 12)
		tag.size = Vector2(76, 26)
		tag.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var tl := UI.fill_label(UI.label(Game.t("soon"), 15, 800), Rect2(0, -2, 76, 26))
		tag.add_child(tl)
		texts["soon_%d" % r.position.x] = tl
		stage.add_child(tag)
		intro_items.append(tag)
	# Facebook button breathing glow (as in the design it is the highlighted one)
	var tw := create_tween().set_loops()
	tw.tween_property(fb_style, "shadow_size", 22, 1.1).set_trans(Tween.TRANS_SINE)
	tw.tween_property(fb_style, "shadow_size", 10, 1.1).set_trans(Tween.TRANS_SINE)

func _build_divider() -> void:
	var d := Control.new()
	d.position = Vector2(520, DIVIDER_Y - 16)
	d.size = Vector2(632, 32)
	d.mouse_filter = Control.MOUSE_FILTER_IGNORE
	stage.add_child(d)
	UI.grad_rect(d, Rect2(15, 15, 265, 2), [Color(1, 1, 1, 0), Color(1, 1, 1, 0.85)], [0.0, 1.0])
	UI.grad_rect(d, Rect2(352, 15, 265, 2), [Color(1, 1, 1, 0.85), Color(1, 1, 1, 0)], [0.0, 1.0])
	var l := UI.fill_label(UI.label(Game.t("or"), 21, 700), Rect2(280, -2, 72, 34))
	d.add_child(l)
	texts["or"] = l
	intro_items.append(d)

func _build_guest() -> void:
	_make_btn(R_GUEST, "glass", "res://assets/icons/user.svg", "guest", 28).pressed.connect(_on_guest)

func _build_agree() -> void:
	agree_row = Control.new()
	agree_row.position = R_AGREE.position
	agree_row.size = R_AGREE.size
	stage.add_child(agree_row)
	intro_items.append(agree_row)
	check_box = Button.new()
	check_box.position = Vector2(R_AGREE.size.x - 36, 8)
	check_box.size = Vector2(26, 26)
	UI.style_button(check_box, UI.sb(Color(0.97, 0.97, 0.98), Color(1, 1, 1), 1, 4, Color(0, 0, 0, 0.5), 4))
	check_mark = UI.icon("res://assets/icons/check.svg", Rect2(2, 2, 22, 22))
	check_mark.visible = false
	check_mark.pivot_offset = Vector2(11, 11)
	check_box.add_child(check_mark)
	check_box.pressed.connect(func(): set_agree(not agree))
	check_box.set_meta("demo", "agree")
	UI.press_fx(check_box)
	agree_row.add_child(check_box)
	agree_lbl = RichTextLabel.new()
	agree_lbl.bbcode_enabled = true
	agree_lbl.fit_content = true
	agree_lbl.scroll_active = false
	agree_lbl.autowrap_mode = TextServer.AUTOWRAP_OFF
	agree_lbl.position = Vector2(0, 4)
	agree_lbl.size = Vector2(R_AGREE.size.x - 46, 36)
	agree_lbl.add_theme_font_override("normal_font", Game.font(500))
	agree_lbl.add_theme_font_override("bold_font", Game.font(900))
	agree_lbl.add_theme_font_size_override("normal_font_size", 19)
	agree_lbl.add_theme_font_size_override("bold_font_size", 20)
	agree_lbl.add_theme_color_override("default_color", Color(1, 1, 1, 0.95))
	agree_lbl.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.8))
	agree_lbl.add_theme_constant_override("shadow_outline_size", 5)
	agree_lbl.meta_underlined = false
	agree_lbl.meta_clicked.connect(func(_m): Game.play("click", -6.0); open_popup("terms"))
	agree_row.add_child(agree_lbl)
	UI.grad_rect(agree_row, Rect2(0, 39, R_AGREE.size.x - 46, 1), [Color(1, 1, 1, 0), Color(1, 1, 1, 0.45), Color(1, 1, 1, 0.45), Color(1, 1, 1, 0)], [0.0, 0.2, 0.8, 1.0])
	_set_agree_text()

func _set_agree_text() -> void:
	agree_lbl.text = ("[right]" if Game.lang == "ar" else "[right]") + Game.t("agree") + "[/right]"

func _build_side() -> void:
	side_box = Control.new()
	side_box.anchor_left = 1.0
	side_box.anchor_right = 1.0
	side_box.offset_left = -112
	side_box.offset_right = -8
	side_box.offset_top = 14
	side_box.offset_bottom = 400
	side_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.add_child(side_box)
	var items := [["support", "headset"], ["language", "globe"], ["repair", "repair"], ["terms", "doc"]]
	for i in items.size():
		var key: String = items[i][0]
		var b := Button.new()
		b.position = Vector2(22, i * 90)
		b.size = Vector2(60, 60)
		UI.style_button(b, UI.sb(Color(0.13, 0.15, 0.19, 0.82), Color(1, 1, 1, 0.35), 2, 30, Color(0, 0, 0, 0.5), 6))
		b.add_child(UI.icon("res://assets/icons/%s.svg" % items[i][1], Rect2(14, 14, 32, 32)))
		b.pressed.connect(open_popup.bind(key))
		side_box.add_child(b)
		UI.press_fx(b)
		var l := UI.fill_label(UI.label(Game.t(key), 18, 800), Rect2(0, i * 90 + 52, 104, 30))
		side_box.add_child(l)
		side_labels[key] = l

func _build_toast() -> void:
	toast = PanelContainer.new()
	toast.anchor_left = 0.5
	toast.anchor_right = 0.5
	toast.offset_left = -360
	toast.offset_right = 360
	toast.offset_top = -90
	toast.offset_bottom = -30
	toast.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var s := UI.sb(Color(0.06, 0.07, 0.09, 0.92), Color(1, 1, 1, 0.18), 1, 8, Color(0, 0, 0, 0.5), 10)
	s.content_margin_left = 24
	s.content_margin_right = 24
	s.content_margin_top = 10
	s.content_margin_bottom = 10
	toast.add_theme_stylebox_override("panel", s)
	toast_lbl = UI.label("", 21, 700)
	toast_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	toast_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	toast.add_child(toast_lbl)
	hud.add_child(toast)

# ---------------- animation ----------------
func _intro() -> void:
	var i := 0
	for c in intro_items:
		var p := c.position
		c.modulate.a = 0.0
		c.position = p + Vector2(0, 26)
		var tw := c.create_tween()
		tw.tween_property(c, "modulate:a", 1.0, 0.45).set_delay(0.35 + i * 0.09)
		tw.parallel().tween_property(c, "position", p, 0.55).set_delay(0.35 + i * 0.09).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		i += 1
	side_box.modulate.a = 0.0
	var ts := side_box.create_tween()
	ts.tween_property(side_box, "modulate:a", 1.0, 0.6).set_delay(0.9)

func show_toast(msg: String, error := false) -> void:
	toast_lbl.text = msg
	var s := toast.get_theme_stylebox("panel") as StyleBoxFlat
	s.border_color = Color(0.26, 0.95, 0.88, 0.9) if error else Color(1, 1, 1, 0.18)
	s.set_border_width_all(2 if error else 1)
	var tw := toast.create_tween()
	tw.tween_property(toast, "position:y", 22.0, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.tween_interval(2.4)
	tw.tween_property(toast, "position:y", -110.0, 0.3)

func set_agree(v: bool) -> void:
	agree = v
	check_mark.visible = v
	if v:
		check_mark.scale = Vector2(0.3, 0.3)
		check_mark.create_tween().tween_property(check_mark, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)

func _need_agree() -> void:
	show_toast(Game.t("must_agree"), true)
	var x := agree_row.position.x
	var tw := agree_row.create_tween()
	for k in [12.0, -10.0, 8.0, -6.0, 3.0, 0.0]:
		tw.tween_property(agree_row, "position:x", x + k, 0.05)
	var st := check_box.get_theme_stylebox("normal") as StyleBoxFlat
	st.border_color = Color(0.22, 1.0, 0.92)
	st.set_border_width_all(3)
	await get_tree().create_timer(1.2).timeout
	st.border_color = Color.WHITE
	st.set_border_width_all(1)

func _relabel() -> void:
	for k in texts:
		texts[k].text = Game.t("soon" if k.begins_with("soon_") else k)
	for k in side_labels:
		side_labels[k].text = Game.t(k)
	_set_agree_text()

# ---------------- actions ----------------
func _on_social(kind: String) -> void:
	if not agree:
		_need_agree()
		return
	if kind == "apple":
		show_toast(Game.t("apple_na"))
	else:
		show_toast(Game.t("social_soon") % kind.capitalize())

func _on_guest() -> void:
	if _signing:
		return
	if not agree:
		_need_agree()
		return
	_signing = true
	var ov := ColorRect.new()
	ov.color = Color(0, 0, 0, 0.0)
	ov.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(ov)
	var sp := Spinner.new()
	sp.size = Vector2(64, 64)
	sp.pivot_offset = Vector2(32, 32)
	sp.anchor_left = 0.5
	sp.anchor_top = 0.5
	sp.anchor_right = 0.5
	sp.anchor_bottom = 0.5
	sp.offset_left = -32
	sp.offset_top = -60
	sp.offset_right = 32
	sp.offset_bottom = 4
	ov.add_child(sp)
	var l := UI.label(Game.t("signing_in"), 24, 700)
	l.anchor_left = 0.5
	l.anchor_right = 0.5
	l.anchor_top = 0.5
	l.anchor_bottom = 0.5
	l.offset_left = -300
	l.offset_right = 300
	l.offset_top = 20
	l.offset_bottom = 60
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	ov.add_child(l)
	ov.create_tween().tween_property(ov, "color:a", 0.6, 0.3)
	await get_tree().create_timer(1.8).timeout
	Game.login_guest()
	Game.goto(Game.next_after_login(), 0.6)

# ---------------- popups ----------------
func open_popup(kind: String) -> void:
	if popup_root:
		close_popup()
	popup_kind = kind
	popup_root = Control.new()
	popup_root.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(popup_root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.6)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	dim.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			close_popup())
	popup_root.add_child(dim)
	var sz := Vector2(680, 460) if kind != "language" else Vector2(560, 340)
	var panel := Panel.new()
	panel.anchor_left = 0.5
	panel.anchor_top = 0.5
	panel.anchor_right = 0.5
	panel.anchor_bottom = 0.5
	panel.offset_left = -sz.x / 2
	panel.offset_right = sz.x / 2
	panel.offset_top = -sz.y / 2
	panel.offset_bottom = sz.y / 2
	panel.add_theme_stylebox_override("panel", UI.sb(Color(0.06, 0.07, 0.09, 0.97), Color(1, 1, 1, 0.13), 1, 10, Color(0, 0, 0, 0.6), 24))
	popup_root.add_child(panel)
	UI.grad_rect(panel, Rect2(0, 0, sz.x, 3), [Color(0.1, 0.7, 0.64, 0), Color(0.15, 0.95, 0.87, 1), Color(1, 0.8, 0.75, 1), Color(0.15, 0.95, 0.87, 1), Color(0.1, 0.7, 0.64, 0)], [0.0, 0.25, 0.5, 0.75, 1.0])
	var title_keys := {"support": "support_title", "language": "lang_title", "repair": "repair_title", "terms": "terms_title"}
	var title := UI.fill_label(UI.label(Game.t(title_keys[kind]), 28, 800), Rect2(60, 14, sz.x - 120, 50))
	panel.add_child(title)
	var x := Button.new()
	x.text = "✕"
	x.position = Vector2(14, 16) if Game.lang == "ar" else Vector2(sz.x - 58, 16)
	x.size = Vector2(44, 44)
	x.add_theme_font_size_override("font_size", 22)
	UI.style_button(x, UI.sb(Color(1, 1, 1, 0.06), Color(1, 1, 1, 0.2), 1, 22))
	x.pressed.connect(close_popup)
	panel.add_child(x)
	UI.press_fx(x)
	var body := Rect2(36, 80, sz.x - 72, sz.y - 110)
	var al := HORIZONTAL_ALIGNMENT_RIGHT if Game.lang == "ar" else HORIZONTAL_ALIGNMENT_LEFT
	match kind:
		"support":
			var l := UI.label(Game.t("support_body"), 21, 500, Color(1, 1, 1, 0.92), false)
			l.position = body.position
			l.size = body.size
			l.horizontal_alignment = al
			l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			panel.add_child(l)
		"terms":
			var sc := ScrollContainer.new()
			sc.position = body.position
			sc.size = body.size
			sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
			panel.add_child(sc)
			var l := UI.label(Game.terms_text(), 19, 500, Color(1, 1, 1, 0.9), false)
			l.custom_minimum_size = Vector2(body.size.x - 16, 0)
			l.horizontal_alignment = al
			l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			sc.add_child(l)
		"language":
			var opts := [["ar", "العربية"], ["en", "English"]]
			for i in opts.size():
				var b := Button.new()
				b.position = Vector2(60, 100 + i * 90)
				b.size = Vector2(sz.x - 120, 70)
				var on: bool = Game.lang == opts[i][0]
				UI.style_button(b, UI.sb(Color(0.12, 0.14, 0.18, 0.95) if not on else Color(0.35, 0.06, 0.05, 0.95), Color(0.21, 0.95, 0.88) if on else Color(1, 1, 1, 0.2), 2, 8))
				b.add_child(UI.fill_label(UI.label(opts[i][1] + ("   ✓" if on else ""), 24, 800), Rect2(0, -2, b.size.x, b.size.y)))
				b.pressed.connect(func():
					Game.set_language(opts[i][0])
					open_popup("language"))
				panel.add_child(b)
				UI.press_fx(b)
		"repair":
			var l := UI.label(Game.t("repair_body"), 20, 500, Color(1, 1, 1, 0.9), false)
			l.position = body.position
			l.size = Vector2(body.size.x, 60)
			l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			panel.add_child(l)
			_pop_progress = ProgressBar.new()
			_pop_progress.position = Vector2(60, 190)
			_pop_progress.size = Vector2(sz.x - 120, 16)
			_pop_progress.show_percentage = false
			_pop_progress.add_theme_stylebox_override("background", UI.sb(Color(1, 1, 1, 0.08), Color.TRANSPARENT, 0, 8))
			_pop_progress.add_theme_stylebox_override("fill", UI.sb(Color(0.16, 0.85, 0.78), Color.TRANSPARENT, 0, 8, Color(0.16, 0.9, 0.83, 0.6), 6))
			panel.add_child(_pop_progress)
			_pop_status = UI.fill_label(UI.label("", 19, 600, Color(1, 1, 1, 0.85), false), Rect2(30, 220, sz.x - 60, 70))
			_pop_status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
			panel.add_child(_pop_status)
			_pop_btn = Button.new()
			_pop_btn.position = Vector2(sz.x / 2 - 140, sz.y - 100)
			_pop_btn.size = Vector2(280, 60)
			UI.style_button(_pop_btn, UI.sb(Color(0.12, 0.75, 0.69), Color(0.45, 1.0, 0.95, 0.8), 2, 8, Color(0.16, 0.9, 0.83, 0.5), 10))
			_pop_btn.add_child(UI.fill_label(UI.label(Game.t("repair_start"), 22, 800), Rect2(0, -2, 280, 60)))
			_pop_btn.pressed.connect(_popup_action)
			panel.add_child(_pop_btn)
			UI.press_fx(_pop_btn)
	panel.pivot_offset = sz / 2
	panel.scale = Vector2(0.9, 0.9)
	popup_root.modulate.a = 0.0
	var tw := popup_root.create_tween()
	tw.tween_property(popup_root, "modulate:a", 1.0, 0.2)
	tw.parallel().tween_property(panel, "scale", Vector2.ONE, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)

func close_popup() -> void:
	if popup_root:
		popup_root.queue_free()
		popup_root = null
		popup_kind = ""

## Real file check: verifies every required game resource and clears the temp cache.
func _popup_action() -> void:
	if popup_kind != "repair" or _pop_btn.disabled:
		return
	_pop_btn.disabled = true
	_pop_btn.modulate.a = 0.5
	var files := [
		"res://assets/ui/splash_bg.png", "res://assets/ui/login_bg.png", "res://assets/fonts/Cairo.ttf",
		"res://assets/sfx/click.wav", "res://assets/sfx/whoosh.wav", "res://assets/sfx/start.wav", "res://assets/sfx/ambient.wav",
		"res://assets/icons/apple.svg", "res://assets/icons/facebook.svg", "res://assets/icons/google.svg", "res://assets/icons/user.svg",
		"res://assets/icons/headset.svg", "res://assets/icons/globe.svg", "res://assets/icons/repair.svg", "res://assets/icons/doc.svg",
		"res://scenes/Splash.tscn", "res://scenes/Login.tscn", "res://scenes/Lobby.tscn",
		"res://scenes/Register.tscn", "res://scenes/Creator.tscn",
	]
	var missing := 0
	for i in files.size():
		if not ResourceLoader.exists(files[i]):
			missing += 1
		if not is_instance_valid(_pop_progress):
			return
		_pop_progress.value = (i + 1) * 100.0 / files.size()
		_pop_status.text = Game.t("repair_check") % [i + 1, files.size()]
		await get_tree().create_timer(0.13).timeout
	var d := DirAccess.open("user://")
	if d and d.dir_exists("cache"):
		var c := DirAccess.open("user://cache")
		for f in c.get_files():
			c.remove(f)
	if is_instance_valid(_pop_status):
		_pop_status.text = Game.t("repair_done") % files.size() if missing == 0 else Game.t("repair_bad") % missing
