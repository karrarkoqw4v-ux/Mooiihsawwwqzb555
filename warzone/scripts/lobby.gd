extends ScreenBase
## Main lobby — operator on the hangar platform, menus, squad, map/mode, START,
## first-time tutorial and full settings.

const SettingsPanel := preload("res://scripts/settings_panel.gd")
const Tutorial := preload("res://scripts/tutorial.gd")
const Gallery := preload("res://scripts/gallery.gd")
const CharView := preload("res://scripts/char_view.gd")
const Locker := preload("res://scripts/locker.gd")

var char3d: SubViewportContainer
var cur_lbls := {}

var targets := {}          # name -> Control (used by the tutorial & demo)
var mode := 2              # 0 solo, 1 duo, 2 squad
var mode_lbl: Label
var start_btn: Button
var overlay: Control

static var reopen_settings := -1
const CHAR_RECT := Rect2(575, 35, 500, 760)

## Called by the locker / shop / creator after the look changes.
func refresh_look() -> void:
	char3d.apply_look(Game.look())
	refresh_currency()

func refresh_currency() -> void:
	if cur_lbls.has("coin"):
		cur_lbls["coin"].text = _fmt(Game.balance("coins"))
		cur_lbls["gem"].text = _fmt(Game.balance("gems"))

func _ready() -> void:
	focus_y = 0.6
	setup(load("res://assets/lobby/hangar.png"))
	ken_burns(1.025, 30.0)
	UI.fog(stage, Rect2(0, 560, 1672, 381), 0.18)
	UI.embers(stage, Rect2(0, 700, 1672, 240), 35)
	var look: Dictionary = Game.profile.get("look", {"gender": "m"})
	char3d = CharView.new()
	char3d.position = CHAR_RECT.position
	char3d.size = CHAR_RECT.size
	stage.add_child(char3d)
	char3d.apply_look.call_deferred(Game.look())
	Game.inv()
	mode = int(Game.profile.get("mode", 2))
	_build_profile()
	_build_currency()
	_build_left_menu()
	_build_squad()
	_build_map()
	_build_start()
	_build_bottom()
	Game.start_music()
	Game.language_changed.connect(func():
		reopen_settings = 10
		get_tree().reload_current_scene())
	_intro()
	if reopen_settings >= 0:
		var t := reopen_settings
		reopen_settings = -1
		open_settings(t, false)
	elif not Game.profile.get("tutorial_done", false):
		await get_tree().create_timer(1.2).timeout
		start_tutorial()

func _reg(key: String, c: Control) -> Control:
	targets[key] = c
	c.set_meta("demo", key)
	return c

# ---------------- top-left: profile ----------------
func _build_profile() -> void:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0.03, 0.04, 0.05, 0.78), Color(1, 1, 1, 0.12), 1, 6))
	UI.at(b, 0, 0, 18, 14, 410, 92)
	hud.add_child(b)
	var frame := UI.glass(b, Color(0, 0, 0, 1), UI.RED_HI, 4)
	frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
	frame.position = Vector2(8, 8)
	frame.size = Vector2(76, 76)
	UI.picture(frame, Game.my_face(), Rect2(2, 2, 72, 72))
	var nm := UI.label(str(Game.profile.get("name", "Player")), 26, 900)
	nm.position = Vector2(100, 4)
	nm.size = Vector2(290, 40)
	b.add_child(nm)
	var lvl: int = Game.profile.get("level", 1)
	var info := UI.label(Game.L("المستوى ", "Lv. ") + str(lvl) + "  ·  " + Game.country_name(str(Game.profile.get("country", ""))), 17, 700, Color(1, 1, 1, 0.65))
	info.position = Vector2(100, 40)
	info.size = Vector2(290, 26)
	b.add_child(info)
	var bar_bg := UI.glass(b, Color(1, 1, 1, 0.14), Color.TRANSPARENT, 2)
	bar_bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bar_bg.position = Vector2(100, 72)
	bar_bg.size = Vector2(280, 6)
	var xp: float = float(Game.profile.get("xp", 0)) / 1000.0
	var fill := UI.grad_rect(b, Rect2(100, 72, maxf(280 * xp, 14), 6), [UI.RED, UI.RED_HI], [0.0, 1.0])
	fill.name = "xp"
	b.pressed.connect(_open_profile)
	UI.press_fx(b)
	_reg("profile", b)

# ---------------- top-right: currency + settings + mail ----------------
func _build_currency() -> void:
	var box := Control.new()
	UI.at(box, 1, 0, -640, 18, 622, 60)
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.add_child(box)
	var items := [["coin", Game.profile.get("coins", 0)], ["gem", Game.profile.get("gems", 0)]]
	for i in 2:
		var p := UI.glass(box, Color(0.03, 0.04, 0.05, 0.78), Color(1, 1, 1, 0.12), 6)
		p.position = Vector2(i * 212, 2)
		p.size = Vector2(200, 56)
		p.add_child(UI.icon("res://assets/icons/%s.svg" % items[i][0], Rect2(10, 10, 36, 36)))
		var l := UI.label(_fmt(int(items[i][1])), 23, 800)
		cur_lbls[items[i][0]] = l
		l.position = Vector2(54, 7)
		l.size = Vector2(100, 40)
		p.add_child(l)
		var plus := UI.btn(p, "", Vector2(40, 40), "dark", "res://assets/icons/plus.svg")
		plus.position = Vector2(152, 8)
		(plus.get_node("Icon") as TextureRect).position = Vector2(9, 9)
		(plus.get_node("Icon") as TextureRect).size = Vector2(22, 22)
		plus.pressed.connect(func(): Game.toast(Game.L("الشحن من المتجر — قريباً", "Top-up in the shop — coming soon")))
	_reg("currency", box)
	var gear := UI.btn(box, "", Vector2(60, 60), "glass", "res://assets/icons/gear.svg")
	gear.position = Vector2(430, 0)
	_center_icon(gear, 32)
	gear.pressed.connect(func(): open_settings(0))
	_reg("settings", gear)
	var mail := UI.btn(box, "", Vector2(60, 60), "glass", "res://assets/icons/mail.svg")
	mail.position = Vector2(498, 0)
	_center_icon(mail, 32)
	var dot := Panel.new()
	dot.add_theme_stylebox_override("panel", UI.sb(UI.RED, Color.WHITE, 1, 7))
	dot.position = Vector2(42, 6)
	dot.size = Vector2(14, 14)
	dot.mouse_filter = Control.MOUSE_FILTER_IGNORE
	mail.add_child(dot)
	mail.pressed.connect(func():
		dot.visible = false
		_message(Game.L("البريد", "Mail"), Game.L("مرحباً بك في WARZONE X!\n\nهديتك الترحيبية: 1500 ذهب و 60 جوهرة أُضيفت إلى حسابك.\n\nبالتوفيق في المعركة يا %s." % Game.profile.get("name", ""), "Welcome to WARZONE X!\n\nYour welcome gift: 1500 gold and 60 gems were added to your account.\n\nGood luck in battle, %s." % Game.profile.get("name", ""))))
	var help := UI.btn(box, "", Vector2(60, 60), "glass", "res://assets/icons/help.svg")
	help.position = Vector2(566, 0)
	_center_icon(help, 32)
	help.pressed.connect(start_tutorial)
	_reg("help", help)

func _center_icon(b: Button, s: float) -> void:
	var ic := b.get_node("Icon") as TextureRect
	ic.size = Vector2(s, s)
	ic.position = (b.size - ic.size) / 2

func _fmt(n: int) -> String:
	var s := str(n)
	var out := ""
	while s.length() > 3:
		out = "," + s.substr(s.length() - 3) + out
		s = s.substr(0, s.length() - 3)
	return s + out

# ---------------- left menu ----------------
func _build_left_menu() -> void:
	var box := VBoxContainer.new()
	box.add_theme_constant_override("separation", 10)
	UI.at(box, 0, 0, 18, 128, 250, 470)
	hud.add_child(box)
	var items := [
		["missions", Game.L("المهمات", "Missions")],
		["pass", Game.L("الموسم", "Season pass")],
		["friends", Game.L("الأصدقاء", "Friends")],
		["trophy", Game.L("المتصدرون", "Leaderboard")],
		["account", Game.L("ملفي", "My profile")],
	]
	for it in items:
		var b := UI.btn(box, it[1], Vector2(250, 66), "glass", "res://assets/icons/%s.svg" % it[0], 22)
		(b.get_node("Text") as Label).horizontal_alignment = HORIZONTAL_ALIGNMENT_LEFT if Game.lang == "en" else HORIZONTAL_ALIGNMENT_CENTER
		UI.grad_rect(b, Rect2(0, 4, 3, 58), [UI.RED, UI.RED_HI], [0.0, 1.0], true)
		var key: String = it[0]
		b.pressed.connect(func():
			if key == "account":
				_open_profile()
			else:
				Game.toast(Game.L("%s — قريباً" % it[1], "%s — coming soon" % it[1])))
	_reg("left_menu", box)

# ---------------- right: squad ----------------
func _build_squad() -> void:
	var p := UI.glass(hud, Color(0.03, 0.04, 0.05, 0.78), Color(1, 1, 1, 0.12), 6)
	UI.at(p, 1, 0, -330, 100, 312, 300)
	UI.text_at(p, Game.L("الفريق", "SQUAD"), 21, Vector2(14, 8), 900)
	var cnt := UI.label("1/%d" % [1, 2, 4][mode], 19, 700, Color(1, 1, 1, 0.6))
	cnt.position = Vector2(250, 10)
	cnt.name = "count"
	p.add_child(cnt)
	for i in 4:
		var row := Button.new()
		UI.style_button(row, UI.sb(Color(1, 1, 1, 0.05), Color(1, 1, 1, 0.06), 1, 4))
		row.position = Vector2(10, 48 + i * 61)
		row.size = Vector2(292, 54)
		p.add_child(row)
		if i == 0:
			UI.grad_rect(row, Rect2(0, 0, 3, 54), [UI.RED, UI.RED_HI], [0.0, 1.0], true)
			UI.picture(row, Game.my_face(), Rect2(8, 5, 44, 44))
			var n := UI.label(str(Game.profile.get("name", "")), 20, 800)
			n.position = Vector2(62, 9)
			n.size = Vector2(180, 34)
			row.add_child(n)
			row.add_child(UI.icon("res://assets/icons/crown.svg", Rect2(254, 15, 26, 24)))
		else:
			row.add_child(UI.icon("res://assets/icons/plus.svg", Rect2(16, 13, 28, 28), Color(1, 1, 1, 0.6)))
			var inv := UI.label(Game.L("دعوة", "Invite"), 19, 700, Color(1, 1, 1, 0.55))
			inv.position = Vector2(62, 10)
			row.add_child(inv)
			row.pressed.connect(func(): Game.toast(Game.L("دعوة الأصدقاء تحتاج اللعب أونلاين — قريباً", "Inviting friends needs online play — coming soon")))
			row.visible = i < [1, 2, 4][mode]
			row.name = "slot%d" % i
		UI.press_fx(row)
	p.name = "squad"
	_reg("squad", p)

# ---------------- right: map / mode ----------------
func _build_map() -> void:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0.03, 0.04, 0.05, 0.85), Color(1, 1, 1, 0.16), 1, 6))
	UI.at(b, 1, 1, -390, -330, 372, 196)
	hud.add_child(b)
	UI.picture(b, load("res://assets/lobby/map_ash.jpg"), Rect2(4, 48, 364, 144))
	b.add_child(UI.icon("res://assets/icons/map.svg", Rect2(12, 10, 28, 28)))
	var n := UI.label(Game.L("وادي الرماد", "Ash Valley"), 20, 800)
	n.position = Vector2(48, 6)
	n.size = Vector2(150, 36)
	b.add_child(n)
	mode_lbl = UI.label("", 19, 800, Color(1, 0.75, 0.6))
	mode_lbl.position = Vector2(180, 7)
	mode_lbl.size = Vector2(180, 34)
	mode_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	b.add_child(mode_lbl)
	_set_mode(mode)
	b.pressed.connect(_open_mode)
	UI.press_fx(b)
	_reg("map", b)

func _mode_names() -> Array:
	return [Game.L("فردي", "Solo"), Game.L("ثنائي", "Duo"), Game.L("فريق", "Squad")]

func _set_mode(m: int) -> void:
	mode = m
	Game.profile["mode"] = m
	mode_lbl.text = Game.L("كلاسيكي · ", "Classic · ") + _mode_names()[m]
	var sq: Control = targets.get("squad")
	if sq:
		(sq.get_node("count") as Label).text = "1/%d" % [1, 2, 4][m]
		for i in range(1, 4):
			sq.get_node("slot%d" % i).visible = i < [1, 2, 4][m]

func _open_mode() -> void:
	var p := _modal(Game.L("اختيار الطور والخريطة", "Mode & map"), Vector2(900, 560))
	p.add_child(_small(Game.L("طور اللعب", "Mode"), Vector2(40, 84)))
	var seg := UI.segments(p, _mode_names(), mode, func(i): _set_mode(i), 200, 60)
	seg.position = Vector2(40, 120)
	seg.set_meta("demo", "mode_seg")
	p.add_child(_small(Game.L("الخريطة", "Map"), Vector2(40, 210)))
	var maps := [[Game.L("وادي الرماد", "Ash Valley"), "res://assets/lobby/map_ash.jpg", Game.L("8×8 كم · صحراء", "8×8 km · desert"), false],
		[Game.L("جزيرة الصقر", "Falcon Island"), "res://assets/lobby/hangar.png", Game.L("قريباً", "Coming soon"), true]]
	for i in 2:
		var m: Array = maps[i]
		var c := Button.new()
		UI.style_button(c, UI.sb(Color(0.08, 0.09, 0.11, 1), UI.RED_HI if i == 0 else Color(1, 1, 1, 0.12), 3 if i == 0 else 1, 6))
		c.position = Vector2(40 + i * 420, 250)
		c.size = Vector2(400, 260)
		p.add_child(c)
		var pic := UI.picture(c, load(m[1]), Rect2(4, 4, 392, 190))
		if m[3]:
			pic.modulate = Color(0.35, 0.35, 0.4)
			c.add_child(UI.icon("res://assets/icons/lock.svg", Rect2(176, 70, 48, 48)))
		UI.text_at(c, m[0], 22, Vector2(16, 198), 900)
		UI.text_at(c, m[2], 17, Vector2(16, 228), 600, Color(1, 1, 1, 0.6))
		c.pressed.connect(func():
			if m[3]:
				Game.toast(Game.L("هذه الخريطة قريباً", "This map is coming soon")))

func _small(t: String, pos: Vector2) -> Label:
	var l := UI.label(t, 20, 800, Color(1, 1, 1, 0.75), false)
	l.position = pos
	return l

# ---------------- START ----------------
func _build_start() -> void:
	start_btn = Button.new()
	var st := UI.sb(Color(0.78, 0.09, 0.05), Color(1, 0.6, 0.45), 2, 6, Color(1, 0.2, 0.05, 0.7), 18)
	UI.style_button(start_btn, st)
	UI.at(start_btn, 1, 1, -390, -122, 372, 104)
	hud.add_child(start_btn)
	UI.grad_rect(start_btn, Rect2(2, 2, 368, 50), [Color(1, 0.75, 0.6, 0.35), Color(1, 1, 1, 0)], [0.0, 1.0], true)
	start_btn.add_child(UI.fill_label(UI.label(Game.L("ابدأ", "START"), 50, 900), Rect2(0, -4, 372, 104)))
	var tw := create_tween().set_loops()
	tw.tween_property(st, "shadow_size", 30, 0.9).set_trans(Tween.TRANS_SINE)
	tw.tween_property(st, "shadow_size", 12, 0.9).set_trans(Tween.TRANS_SINE)
	start_btn.pressed.connect(_matchmake)
	UI.press_fx(start_btn)
	_reg("start", start_btn)

func _matchmake() -> void:
	Game.play("start", -10.0, 1.3)
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(root)
	overlay = root
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.7)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var box := Control.new()
	UI.at(box, 0.5, 0.5, -350, -150, 700, 300)
	root.add_child(box)
	UI.spinner(box, Vector2(350, 60), 80)
	var title := UI.fill_label(UI.label(Game.L("جاري البحث عن لاعبين…", "Searching for players…"), 32, 900), Rect2(0, 110, 700, 50))
	box.add_child(title)
	var sub := UI.fill_label(UI.label("", 22, 700, Color(1, 0.75, 0.6)), Rect2(0, 158, 700, 40))
	box.add_child(sub)
	var cancel := UI.btn(box, Game.L("إلغاء", "Cancel"), Vector2(220, 58), "glass", "", 22)
	cancel.position = Vector2(240, 220)
	var alive := [true]
	cancel.pressed.connect(func():
		alive[0] = false
		root.queue_free())
	var t0 := Time.get_ticks_msec()
	for i in 40:
		if not alive[0]:
			return
		var secs := (Time.get_ticks_msec() - t0) / 1000
		var found := mini(int(i * 2.6), 100)
		sub.text = "%s · %s   0:%02d   (%d/100)" % [Game.L("وادي الرماد", "Ash Valley"), _mode_names()[mode], secs, found]
		await get_tree().create_timer(0.1).timeout
	if not alive[0]:
		return
	title.text = Game.L("تم تجهيز المباراة", "Match ready")
	sub.text = Game.L("ساحة المعركة قيد البناء — المرحلة القادمة من التطوير", "The battleground is under construction — next development stage")
	await get_tree().create_timer(2.2).timeout
	if alive[0]:
		root.queue_free()

# ---------------- bottom bar ----------------
func _build_bottom() -> void:
	var bar := HBoxContainer.new()
	bar.add_theme_constant_override("separation", 8)
	bar.anchor_top = 1.0
	bar.anchor_bottom = 1.0
	bar.anchor_right = 1.0
	bar.offset_left = 18
	bar.offset_right = -420
	bar.offset_top = -86
	bar.offset_bottom = -18
	hud.add_child(bar)
	var items := [
		["edit", Game.L("الشخصية", "Character"), "char"],
		["bag", Game.L("المخزن", "Inventory"), "inv"],
		["rifle", Game.L("الأسلحة", "Weapons"), "weapons"],
		["car", Game.L("السيارات", "Vehicles"), "vehicles"],
		["cart", Game.L("المتجر", "Shop"), "shop"],
		["events", Game.L("الأحداث", "Events"), "events"],
		["clan", Game.L("العشيرة", "Clan"), "clan"],
	]
	for it in items:
		var b := UI.btn(bar, it[1], Vector2(10, 68), "glass", "res://assets/icons/%s.svg" % it[0], 19)
		b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		b.custom_minimum_size = Vector2(150, 68)
		var key: String = it[2]
		b.set_meta("demo", "bar_" + key)
		b.resized.connect(func():
			var l := b.get_node("Text") as Label
			l.size.x = b.size.x - l.position.x - 6
			b.pivot_offset = b.size / 2)
		b.pressed.connect(func():
			if key == "char":
				Game.goto("res://scenes/Creator.tscn")
			elif key == "weapons" or key == "vehicles":
				_open_gallery(key)
			elif key == "inv" or key == "shop":
				open_locker(key)
			else:
				Game.toast(Game.L("%s — قريباً" % it[1], "%s — coming soon" % it[1])))
	_reg("bottom", bar)

func open_locker(mode: String, tab := 0) -> void:
	var l := Locker.new()
	l.mode = mode
	l.start_tab = tab
	l.lobby = self
	hud.add_child(l)

func _open_gallery(kind: String) -> void:
	var g := Gallery.new()
	g.kind = kind
	hud.add_child(g)

# ---------------- popups ----------------
func _modal(title: String, sz: Vector2) -> Panel:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.65)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	dim.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			root.queue_free())
	root.add_child(dim)
	var p := UI.glass(root, Color(0.05, 0.06, 0.08, 0.98), Color(1, 1, 1, 0.14), 10)
	UI.at(p, 0.5, 0.5, -sz.x / 2, -sz.y / 2, sz.x, sz.y)
	UI.accent(p, Rect2(0, 0, sz.x, 3))
	p.add_child(UI.fill_label(UI.label(title, 28, 900), Rect2(70, 14, sz.x - 140, 50)))
	var x := UI.btn(p, "", Vector2(50, 50), "dark", "res://assets/icons/close.svg")
	x.position = Vector2(sz.x - 64, 14)
	_center_icon(x, 22)
	x.pressed.connect(root.queue_free)
	x.set_meta("demo", "modal_close")
	p.pivot_offset = sz / 2
	p.scale = Vector2(0.92, 0.92)
	p.create_tween().tween_property(p, "scale", Vector2.ONE, 0.22).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	return p

func _message(title: String, body: String) -> void:
	var p := _modal(title, Vector2(720, 420))
	var l := UI.label(body, 22, 600, Color(1, 1, 1, 0.9))
	l.position = Vector2(50, 90)
	l.size = Vector2(620, 300)
	l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	p.add_child(l)

func _open_profile() -> void:
	var p := _modal(Game.L("ملف اللاعب", "Player profile"), Vector2(860, 520))
	var look: Dictionary = Game.profile.get("look", {"gender": "m", "face": 0})
	var fr := UI.glass(p, Color.BLACK, UI.RED_HI, 6)
	fr.position = Vector2(50, 90)
	fr.size = Vector2(260, 260)
	UI.picture(fr, Game.my_face(), Rect2(3, 3, 254, 254))
	var faces: Array = Game.FACES[look.gender]
	var rows := [
		[Game.L("الاسم", "Name"), str(Game.profile.get("name", ""))],
		[Game.L("المعرّف", "ID"), str(Game.profile.get("id", ""))],
		[Game.L("الدولة", "Country"), Game.country_name(str(Game.profile.get("country", "")))],
		[Game.L("الجنس", "Gender"), Game.L("ذكر", "Male") if look.gender == "m" else Game.L("أنثى", "Female")],
		[Game.L("الوجه", "Face"), faces[look.face][0] if Game.lang == "ar" else faces[look.face][1]],
		[Game.L("المستوى", "Level"), str(Game.profile.get("level", 1))],
	]
	for i in rows.size():
		UI.text_at(p, rows[i][0], 20, Vector2(350, 90 + i * 44), 700, Color(1, 1, 1, 0.55))
		UI.text_at(p, rows[i][1], 22, Vector2(500, 88 + i * 44))
	var edit := UI.btn(p, Game.L("تعديل الشخصية", "Edit character"), Vector2(360, 62), "primary", "res://assets/icons/edit.svg", 22)
	edit.position = Vector2(250, 420)
	edit.pressed.connect(func(): Game.goto("res://scenes/Creator.tscn"))

func open_settings(tab := 0, animate := true) -> void:
	var s := SettingsPanel.new()
	s.lobby = self
	s.start_tab = tab
	s.animate = animate
	hud.add_child(s)

func start_tutorial() -> void:
	var t := Tutorial.new()
	t.lobby = self
	hud.add_child(t)

func _intro() -> void:
	var i := 0
	for key in ["profile", "left_menu", "currency", "squad", "map", "start", "bottom"]:
		var c: Control = targets[key]
		c.modulate.a = 0.0
		var tw := c.create_tween()
		tw.tween_property(c, "modulate:a", 1.0, 0.4).set_delay(0.25 + i * 0.07)
		i += 1
