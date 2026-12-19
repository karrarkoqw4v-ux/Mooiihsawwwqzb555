extends ScreenBase
## Main lobby — realistic operator (or live 3D), mode cards, START, news, settings.
## first-time tutorial and full settings.

const SettingsPanel := preload("res://scripts/settings_panel.gd")
const Tutorial := preload("res://scripts/tutorial.gd")
const Gallery := preload("res://scripts/gallery.gd")
const CharView := preload("res://scripts/char_view.gd")
const Locker := preload("res://scripts/locker.gd")
const Social := preload("res://scripts/social.gd")

var char3d: SubViewportContainer
var cur_lbls := {}

var targets := {}          # name -> Control (used by the tutorial & demo)
var mode := 2              # 0 solo, 1 duo, 2 squad
var mode_lbl: Label
var start_btn: Button
var overlay: Control
var social

static var reopen_settings := -1

func _ready() -> void:
	focus_y = 0.55
	setup(load("res://assets/lobby2/bg_day.jpg"))
	ken_burns(1.02, 40.0)
	# soft bottom shade so the menu text reads on the bright daylight backdrop
	UI.grad_rect(stage, Rect2(0, 640, 1672, 301), [Color(0.01, 0.04, 0.07, 0), Color(0.01, 0.04, 0.07, 0.75)], [0.0, 1.0], true)
	UI.grad_rect(stage, Rect2(0, 0, 1672, 140), [Color(0.01, 0.04, 0.07, 0.6), Color(0.01, 0.04, 0.07, 0)], [0.0, 1.0], true)
	Game.inv()
	mode = int(Game.profile.get("mode", 2))
	social = Social.new(self, hud)
	_build_hero()
	_build_profile()
	_build_top_icons()
	_build_currency()
	_build_left_cards()
	_build_right_cards()
	_build_start()
	_build_bottom()
	social.build_squad(hud)
	social.build_chat_button(hud)
	Game.start_music()
	Game.language_changed.connect(func():
		reopen_settings = 8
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

# PUBG-style palette: signal yellow on smoked glass
const PURPLE := Color(0.98, 0.75, 0.12)
const PURPLE_HI := Color(1.0, 0.8, 0.24)
const CARD_BG := Color(0.12, 0.14, 0.17, 0.86)
const CARD_EDGE := Color(1, 1, 1, 0.14)
const SKEW := Vector2(0.16, 0)   # angled "tactical" panels: the new look

func _card(ax: float, ay: float, r: Rect2, glow := false) -> Button:
	var b := Button.new()
	var st := UI.sb(CARD_BG, PURPLE_HI if glow else CARD_EDGE, 2 if glow else 1, 2, Color(0, 0, 0, 0.3), 4)
	# a solid accent stripe on the reading side of every card
	if not glow:
		st.border_color = Color(PURPLE.r, PURPLE.g, PURPLE.b, 0.7)
		st.border_width_top = 0
		st.border_width_bottom = 0
		st.border_width_right = 4 if Game.lang == "ar" else 0
		st.border_width_left = 0 if Game.lang == "ar" else 4
	UI.style_button(b, st)
	UI.at(b, ax, ay, r.position.x, r.position.y, r.size.x, r.size.y)
	hud.add_child(b)
	UI.press_fx(b)
	b.pivot_offset = r.size / 2
	return b

## Text aligned toward the right edge (Arabic reading) or left in English.
func _txt(parent: Control, t: String, sz: int, r: Rect2, weight := 800, col := Color.WHITE, align := -1) -> Label:
	var l := UI.label(t, sz, weight, col)
	l.position = r.position
	l.size = r.size
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	if align < 0:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT if Game.lang == "ar" else HORIZONTAL_ALIGNMENT_LEFT
	else:
		l.horizontal_alignment = align
	l.clip_text = true
	parent.add_child(l)
	return l

func _icon_btn(ax: float, ay: float, pos: Vector2, icon: String, sz := 58.0, isz := 34.0) -> Button:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 8))
	UI.at(b, ax, ay, pos.x - sz / 2, pos.y - sz / 2, sz, sz)
	b.add_child(UI.icon("res://assets/icons/%s.svg" % icon, Rect2((sz - isz) / 2, (sz - isz) / 2, isz, isz)))
	b.pivot_offset = Vector2(sz, sz) / 2
	hud.add_child(b)
	UI.press_fx(b)
	return b

func _dot(parent: Control, pos: Vector2) -> Panel:
	var d := Panel.new()
	d.add_theme_stylebox_override("panel", UI.sb(Color(0.95, 0.15, 0.2), Color(1, 1, 1, 0.8), 1, 7))
	d.position = pos
	d.size = Vector2(13, 13)
	d.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(d)
	return d

# ---------------- light rain over the base ----------------
func _rain() -> void:
	var p := CPUParticles2D.new()
	p.position = Vector2(836, -20)
	p.amount = 220
	p.lifetime = 1.1
	p.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	p.emission_rect_extents = Vector2(900, 10)
	p.direction = Vector2(-0.12, 1)
	p.spread = 2
	p.gravity = Vector2(0, 0)
	p.initial_velocity_min = 900
	p.initial_velocity_max = 1150
	p.scale_amount_min = 1
	p.scale_amount_max = 1
	var img := Image.create(2, 26, false, Image.FORMAT_RGBA8)
	for y in 26:
		img.set_pixel(0, y, Color(0.8, 0.78, 1, y / 26.0 * 0.35))
		img.set_pixel(1, y, Color(0.8, 0.78, 1, y / 26.0 * 0.2))
	p.texture = ImageTexture.create_from_image(img)
	stage.add_child(p)

# ---------------- the operator (realistic render or live 3D) ----------------
var hero: Control
var hero_img: TextureRect
var hero_refl: TextureRect
const HERO_H := 830.0

func _build_hero() -> void:
	hero = Control.new()
	hero.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.at(hero, 0.5, 1, -400, -941, 800, 941)
	hud.add_child(hero)
	# contact shadow on the wet ground
	var sh := TextureRect.new()
	sh.texture = UI.soft_dot()
	sh.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	sh.modulate = Color(0, 0, 0, 0.75)
	sh.position = Vector2(400 - 210, 880)
	sh.size = Vector2(420, 60)
	sh.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hero.add_child(sh)
	_set_hero_mode(bool(Game.profile.get("lobby_3d", true)))
	var sw := Button.new()
	UI.style_button(sw, UI.sb(Color(0.05, 0.07, 0.08, 0.75), CARD_EDGE, 1, 22))
	UI.at(sw, 1, 0, -350, 440, 104, 44)
	sw.add_child(UI.icon("res://assets/icons/refresh.svg", Rect2(10, 10, 24, 24)))
	var swl := UI.label("3D", 18, 900, PURPLE_HI)
	swl.position = Vector2(40, 6)
	swl.size = Vector2(50, 30)
	sw.add_child(swl)
	sw.pressed.connect(func():
		var on := not bool(Game.profile.get("lobby_3d", true))
		Game.profile["lobby_3d"] = on
		Game.save()
		swl.text = Game.L("واقعي", "Real") if on else "3D"
		_set_hero_mode(on))
	swl.text = Game.L("واقعي", "Real") if Game.profile.get("lobby_3d", true) else "3D"
	hud.add_child(sw)
	_reg("hero_mode", sw)
	var chb := Button.new()
	UI.style_button(chb, UI.sb(Color(0.05, 0.07, 0.08, 0.75), CARD_EDGE, 1, 22))
	UI.at(chb, 1, 0, -236, 440, 150, 44)
	chb.add_child(UI.icon("res://assets/icons/user.svg", Rect2(10, 9, 26, 26)))
	var chl := UI.label(Game.L("الشخصية", "Character"), 17, 900, PURPLE_HI)
	chl.position = Vector2(40, 7)
	chl.size = Vector2(104, 30)
	chb.add_child(chl)
	chb.pressed.connect(func(): social.open_characters())
	hud.add_child(chb)
	_reg("characters", chb)
	# name plate under the operator: rarity tag + character name
	var plate := Control.new()
	plate.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.at(plate, 0.5, 1, -150, -232, 400, 46)
	hud.add_child(plate)
	var tag_st := UI.sb(Color(0.75, 0.12, 0.1), Color.TRANSPARENT, 0, 2)
	tag_st.skew = Vector2(0.3, 0)
	var tag := Panel.new()
	tag.add_theme_stylebox_override("panel", tag_st)
	tag.position = Vector2(40, 0)
	tag.size = Vector2(110, 22)
	tag.mouse_filter = Control.MOUSE_FILTER_IGNORE
	tag.add_child(UI.fill_label(UI.label(Game.L("أسطوري", "MYTHIC"), 14, 900), Rect2(0, -2, 110, 24)))
	plate.add_child(tag)
	var bar_st := UI.sb(Color(0.6, 0.08, 0.08, 0.92), Color(1, 0.8, 0.3, 0.8), 1, 2)
	bar_st.skew = Vector2(0.3, 0)
	var bar := Panel.new()
	bar.add_theme_stylebox_override("panel", bar_st)
	bar.position = Vector2(20, 22)
	bar.size = Vector2(360, 34)
	bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
	plate.add_child(bar)
	hero_name = UI.fill_label(UI.label("", 19, 900), Rect2(0, 0, 360, 34))
	bar.add_child(hero_name)
	_refresh_hero_name()

func _set_hero_mode(three_d: bool) -> void:
	for n in [hero_img, hero_refl, char3d]:
		if n and is_instance_valid(n):
			n.queue_free()
	hero_img = null
	hero_refl = null
	char3d = null
	if three_d:
		char3d = CharView.new()
		char3d.cam_dist = 6.8
		char3d.position = Vector2(-400, -175)
		char3d.size = Vector2(1600, 1300)
		hero.add_child(char3d)
		char3d.apply_look.call_deferred(Game.look())
		if social:
			social.refresh_mates.call_deferred()
		return
	var tex: Texture2D = load("res://assets/lobby2/operator.png")
	var w := HERO_H * tex.get_width() / tex.get_height()
	# reflection on the wet asphalt
	hero_refl = TextureRect.new()
	hero_refl.texture = tex
	hero_refl.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	hero_refl.flip_v = true
	hero_refl.position = Vector2(400 - w / 2, 905)
	hero_refl.size = Vector2(w, HERO_H)
	var rm := ShaderMaterial.new()
	rm.shader = Shader.new()
	rm.shader.code = "shader_type canvas_item;\nvoid fragment(){ vec4 c = texture(TEXTURE, UV + vec2(sin(UV.y * 90.0 + TIME * 2.0) * 0.003, 0.0)); COLOR = vec4(c.rgb * vec3(0.8, 0.75, 1.0), c.a * 0.22 * smoothstep(0.75, 1.0, UV.y)); }"
	hero_refl.material = rm
	hero_refl.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hero.add_child(hero_refl)
	hero_img = TextureRect.new()
	hero_img.texture = tex
	hero_img.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	hero_img.position = Vector2(400 - w / 2, 905 - HERO_H)
	hero_img.size = Vector2(w, HERO_H)
	hero_img.pivot_offset = Vector2(w / 2, HERO_H)
	hero_img.mouse_filter = Control.MOUSE_FILTER_STOP
	hero.add_child(hero_img)
	# idle: breathing + a slow weight shift
	var tw := hero_img.create_tween().set_loops()
	tw.tween_property(hero_img, "scale", Vector2(1.004, 1.009), 1.9).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	tw.tween_property(hero_img, "scale", Vector2.ONE, 1.9).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	var sway := hero_img.create_tween().set_loops()
	sway.tween_property(hero_img, "rotation_degrees", 0.35, 3.4).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	sway.tween_property(hero_img, "rotation_degrees", -0.25, 3.4).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	hero_img.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			open_locker("inv"))

## Called by the locker / shop / creator after the look changes.
func refresh_look() -> void:
	if char3d and is_instance_valid(char3d):
		char3d.apply_look(Game.look())
	_refresh_hero_name()
	refresh_currency()

var hero_name: Label

func _refresh_hero_name() -> void:
	if hero_name == null:
		return
	var id := Registry.character_for(Game.look())
	var c: Dictionary = Registry.characters.get(id, {})
	hero_name.text = (str(c.get("name_ar", id)) if Game.lang == "ar" else str(c.get("name_en", id))) + "  •  " + Game.L("قائد العمليات", "OPERATIONS LEAD")

func refresh_currency() -> void:
	for k in cur_lbls:
		cur_lbls[k].text = _fmt(Game.balance(k))

# ---------------- top-left: profile ----------------
func _build_profile() -> void:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 6))
	UI.at(b, 0, 0, 16, 8, 320, 108)
	hud.add_child(b)
	var frame := UI.glass(b, Color(0, 0, 0, 1), PURPLE_HI, 8)
	frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
	frame.position = Vector2(4, 6)
	frame.size = Vector2(90, 90)
	UI.picture(frame, Game.my_face(), Rect2(3, 3, 84, 84))
	var nm := UI.label(str(Game.profile.get("name", "Player")), 28, 900)
	nm.position = Vector2(108, 2)
	nm.size = Vector2(170, 40)
	nm.clip_text = true
	b.add_child(nm)
	# country chip next to the name
	var cc := UI.glass(b, Color(1, 1, 1, 0.12), Color(1, 1, 1, 0.3), 3)
	cc.mouse_filter = Control.MOUSE_FILTER_IGNORE
	cc.position = Vector2(282, 10)
	cc.size = Vector2(40, 26)
	cc.add_child(UI.fill_label(UI.label(str(Game.profile.get("country", "IQ")), 14, 900), Rect2(0, 0, 40, 26)))
	var lv := UI.glass(b, Color(0.85, 0.67, 0.18, 1), Color(1.0, 0.8, 0.24, 0.8), 6)
	lv.mouse_filter = Control.MOUSE_FILTER_IGNORE
	lv.position = Vector2(108, 44)
	lv.size = Vector2(70, 28)
	lv.add_child(UI.fill_label(UI.label("Lv.%d" % int(Game.profile.get("level", 1)), 17, 900), Rect2(0, -1, 70, 28)))
	var idl := UI.label("ID: " + str(Game.profile.get("id", "")), 18, 700, Color(1, 1, 1, 0.85))
	idl.position = Vector2(108, 76)
	idl.size = Vector2(190, 28)
	idl.clip_text = true
	b.add_child(idl)
	var cp := UI.icon("res://assets/icons/copy.svg", Rect2(290, 80, 22, 22), Color(1, 1, 1, 0.6))
	b.add_child(cp)
	b.pressed.connect(_open_profile)
	_reg("profile", b)
	# strip under the profile: clan tag | team | ping (tap = server)
	var strip := UI.glass(hud, Color(0.12, 0.14, 0.17, 0.82), Color(1, 1, 1, 0.08), 2)
	UI.at(strip, 0, 0, 16, 122, 420, 40)
	strip.add_child(UI.icon("res://assets/icons/flag.svg", Rect2(10, 8, 24, 24)))
	strip.add_child(_small("[" + str(Game.profile.get("clan", "صقور")) + "]", Vector2(40, 6)))
	var s1 := ColorRect.new()
	s1.color = Color(1, 1, 1, 0.2)
	s1.position = Vector2(132, 9)
	s1.size = Vector2(1, 22)
	strip.add_child(s1)
	strip.add_child(UI.icon("res://assets/icons/friends.svg", Rect2(144, 8, 26, 24)))
	strip.add_child(_small(Game.L("فريق", "Team"), Vector2(176, 6)))
	var s2 := s1.duplicate() as ColorRect
	s2.position = Vector2(236, 9)
	strip.add_child(s2)
	social.build_footer(strip)
	var hs := Button.new()
	UI.style_button(hs, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 22))
	UI.at(hs, 1, 0, -60, 12, 50, 50)
	hs.add_child(UI.icon("res://assets/icons/headset.svg", Rect2(14, 9, 26, 26)))
	hs.pressed.connect(_open_support)
	hud.add_child(hs)
	UI.press_fx(hs)
	_reg("help", hs)

func _open_support() -> void:
	var p := _modal(Game.L("الدعم والمساعدة", "Help & support"), Vector2(720, 430))
	var rows := [
		["help", Game.L("شرح اللوبي خطوة بخطوة", "Lobby tutorial"), func(): start_tutorial()],
		["headset", Game.L("خدمة العملاء", "Customer service"), func(): Game.toast(Game.L("خدمة العملاء تحتاج اتصال بالسيرفر — قريباً", "Customer service needs the online server — coming soon"))],
		["doc", Game.L("الأسئلة الشائعة", "FAQ"), func(): Game.toast(Game.L("قريباً", "Coming soon"))],
	]
	for i in rows.size():
		var r: Array = rows[i]
		var b := UI.btn(p, r[1], Vector2(620, 74), "glass", "res://assets/icons/%s.svg" % r[0], 22)
		b.position = Vector2(50, 100 + i * 90)
		var cb: Callable = r[2]
		b.pressed.connect(func():
			p.get_parent().queue_free()
			cb.call())

# ---------------- top centre: gift / mail / friends / clan ----------------
func _build_top_icons() -> void:
	var gift := _icon_btn(1, 0, Vector2(-266, 36), "gift", 54, 32)
	var gd := _dot(gift, Vector2(40, 6))
	gd.visible = not Game.profile.get("gift_claimed", false)
	gift.pressed.connect(func():
		if Game.profile.get("gift_claimed", false):
			_message(Game.L("الهدايا", "Gifts"), Game.L("استلمت هدية اليوم. ارجع باچر لهدية جديدة!", "You already claimed today's gift. Come back tomorrow!"))
			return
		Game.profile["gift_claimed"] = true
		Game.profile["coins"] = Game.balance("coins") + 300
		Game.save()
		gd.visible = false
		refresh_currency()
		Game.play("coin" if FileAccess.file_exists("res://assets/audio/coin.ogg") else "click")
		_message(Game.L("هدية يومية", "Daily gift"), Game.L("حصلت على 300 CP كهدية دخول يومية!", "You got 300 CP as a daily login gift!")))
	_reg("gift", gift)
	var mail := _icon_btn(1, 0, Vector2(-200, 36), "mail2", 54, 34)
	var md := _dot(mail, Vector2(40, 6))
	mail.pressed.connect(func():
		md.visible = false
		_message(Game.L("البريد", "Mail"), Game.L("مرحباً بك في WARZONE X!\n\nهديتك الترحيبية: 1500 CP و 60 جوهرة أُضيفت إلى حسابك.\n\nبالتوفيق في المعركة يا %s." % Game.profile.get("name", ""), "Welcome to WARZONE X!\n\nYour welcome gift: 1500 CP and 60 gems were added to your account.\n\nGood luck in battle, %s." % Game.profile.get("name", ""))))
	_reg("mail", mail)


func _soon(what: String) -> void:
	Game.toast(Game.L("%s — يحتاج اللعب أونلاين، قريباً" % what, "%s — needs online play, coming soon" % what))

# ---------------- top-right: currency + crown / stats / settings ----------------
func _build_currency() -> void:
	var box := Control.new()
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.at(box, 1, 0, -810, 8, 500, 56)
	hud.add_child(box)
	var items := [["coins", "coin", 0.0], ["gems", "gem", 170.0], ["tickets", "ticket", 340.0]]
	for it in items:
		var x: float = it[2]
		box.add_child(UI.icon("res://assets/icons/%s.svg" % it[1], Rect2(x, 12, 34, 34)))
		var l := UI.label(_fmt(Game.balance(it[0])), 24, 800)
		l.position = Vector2(x + 40, 9)
		l.size = Vector2(90, 40)
		box.add_child(l)
		cur_lbls[it[0]] = l
		var plus := Button.new()
		UI.style_button(plus, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 4))
		plus.position = Vector2(x + 124, 12)
		plus.size = Vector2(34, 34)
		plus.add_child(UI.icon("res://assets/icons/plus.svg", Rect2(6, 6, 22, 22)))
		plus.pressed.connect(func(): open_locker("shop"))
		box.add_child(plus)
	_reg("currency", box)
	var gear := _icon_btn(1, 0, Vector2(-128, 36), "gear", 56, 36)
	gear.pressed.connect(func(): open_settings(0))
	_reg("settings", gear)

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

# ---------------- left column cards ----------------
func _build_left_cards() -> void:
	var box := Control.new()
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.at(box, 1, 0, -350, 112, 330, 330)
	hud.add_child(box)
	# royal line: new legendary weapon
	var royal := _card(1, 0, Rect2(-350, 112, 328, 98), true)
	UI.picture(royal, load("res://assets/lobby2/royal.jpg"), Rect2(3, 3, 322, 92)).modulate = Color(1, 1, 1, 0.95)
	UI.grad_rect(royal, Rect2(110, 3, 215, 92), [Color(0.04, 0.06, 0.08, 0), Color(0.04, 0.06, 0.08, 0.85)], [0.0, 1.0])
	_txt(royal, Game.L("حدث الموسم", "Season event"), 28, Rect2(120, 10, 196, 42), 900)
	_txt(royal, Game.L("سلاح أسطوري جديد", "New legendary weapon"), 17, Rect2(120, 52, 196, 30), 700, Color(1, 1, 1, 0.85))
	royal.pressed.connect(func(): open_locker("shop"))
	_reg("royal", royal)
	# battle road (season)
	var road := _card(1, 0, Rect2(-350, 220, 328, 98))
	_txt(road, Game.L("طريق المعركة", "Battle Road"), 27, Rect2(20, 14, 210, 40), 900)
	_txt(road, Game.L("الموسم 12", "Season 12"), 17, Rect2(20, 54, 210, 28), 700, Color(1, 1, 1, 0.7))
	var shield := UI.icon("res://assets/icons/pass.svg", Rect2(240, 14, 66, 70), PURPLE_HI)
	road.add_child(shield)
	road.add_child(UI.fill_label(UI.label("12", 24, 900), Rect2(240, 24, 66, 48)))
	road.pressed.connect(func(): _soon(Game.L("طريق المعركة", "Battle Road")))
	var rows := [["", Game.L("صناديق الحظ", "Lucky spin"), 328.0, true]]
	for r in rows:
		var c := _card(1, 0, Rect2(-350, r[2], 328, 98))
		_txt(c, r[1], 27, Rect2(20, 0, 200, 98), 900, Color.WHITE, HORIZONTAL_ALIGNMENT_LEFT)
		if r[0] != "":
			c.add_child(UI.icon("res://assets/icons/%s.svg" % r[0], Rect2(254, 13, 36, 36), Color(1.0, 0.8, 0.24)))
		else:
			UI.picture(c, load("res://assets/lobby2/crate.png"), Rect2(212, 4, 110, 90)).stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		if r[3]:
			_dot(c, Vector2(306, 6))
		var key: String = r[1]
		c.pressed.connect(func():
			if r[0] == "cart":
				open_locker("shop")
			elif r[0] == "":
				open_locker("inv", 2)
			else:
				_soon(key))
	_reg("left_menu", box)

# ---------------- right column: modes ----------------
func _build_right_cards() -> void:
	var box := Control.new()
	box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.at(box, 0, 1, 20, -356, 300, 300)
	hud.add_child(box)
	var cl := _card(0, 1, Rect2(20, -300, 300, 124))
	var pic := UI.picture(cl, load("res://assets/lobby2/classic.jpg"), Rect2(2, 2, 296, 120))
	pic.modulate = Color(0.9, 0.9, 0.92)
	UI.grad_rect(cl, Rect2(2, 50, 296, 72), [Color(0, 0, 0, 0), Color(0, 0, 0, 0.8)], [0.0, 1.0], true)
	_txt(cl, Game.L("كلاسيكي - الجزيرة", "CLASSIC - ISLAND"), 25, Rect2(14, 56, 270, 36), 900)
	mode_lbl = _txt(cl, "", 17, Rect2(14, 88, 270, 28), 700, Color(1, 1, 1, 0.85))
	cl.add_child(UI.icon("res://assets/icons/refresh.svg", Rect2(262, 10, 28, 28)))
	_set_mode(mode)
	cl.pressed.connect(_open_mode)
	_reg("map", cl)
	var rk := _card(0, 0, Rect2(-2000, -2000, 256, 120))
	rk.visible = false
	_txt(rk, Game.L("الطور المصنف", "Ranked"), 21, Rect2(10, 8, 158, 34), 900)
	_txt(rk, Game.L("الكونكر", "Conqueror"), 17, Rect2(10, 44, 158, 28), 700, Color(1, 1, 1, 0.75))
	_txt(rk, str(int(Game.profile.get("rank_pts", 1200))), 26, Rect2(10, 72, 158, 38), 900)
	UI.picture(rk, load("res://assets/lobby2/rank.png"), Rect2(168, 14, 84, 92)).stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	rk.pressed.connect(_open_ranks)
	_reg("ranked", rk)
	var om := _card(0, 1, Rect2(20, -356, 300, 48))
	var p2 := UI.picture(om, load("res://assets/lobby2/modes.jpg"), Rect2(150, 2, 148, 44))
	p2.modulate = Color(0.8, 0.8, 0.85)
	UI.grad_rect(om, Rect2(150, 2, 148, 44), [Color(0.12, 0.14, 0.17, 1), Color(0.12, 0.14, 0.17, 0)], [0.0, 1.0])
	_txt(om, Game.L("الأطوار الأخرى", "Other modes"), 20, Rect2(12, 0, 170, 48), 900)
	om.pressed.connect(_open_other_modes)
	_reg("other_modes", om)

func _open_ranks() -> void:
	var p := _modal(Game.L("الرتب", "Ranks"), Vector2(860, 520))
	var tiers := [["برونز", "Bronze"], ["فضي", "Silver"], ["ذهبي", "Gold"], ["بلاتيني", "Platinum"], ["ماسي", "Diamond"], ["الكونكر", "Conqueror"]]
	var pts := int(Game.profile.get("rank_pts", 1200))
	UI.picture(p, load("res://assets/lobby2/rank.png"), Rect2(40, 90, 260, 260)).stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	UI.text_at(p, Game.L("نقاط الرتبة: ", "Rank points: ") + str(pts), 24, Vector2(60, 370))
	for i in tiers.size():
		var on := i == clampi(pts / 1000, 0, 5)
		var r := UI.glass(p, Color(0.9, 0.71, 0.2, 0.5) if on else Color(1, 1, 1, 0.05), Color(1.0, 0.8, 0.24, 0.7) if on else Color(1, 1, 1, 0.08), 6)
		r.position = Vector2(340, 86 + i * 64)
		r.size = Vector2(470, 56)
		UI.text_at(r, Game.L(tiers[i][0], tiers[i][1]), 22, Vector2(18, 10), 900)
		UI.text_at(r, "%d+" % (i * 1000), 20, Vector2(380, 12), 700, Color(1, 1, 1, 0.6))

func _mode_names() -> Array:
	return [Game.L("فردي", "Solo"), Game.L("ثنائي", "Duo"), Game.L("فريق", "Squad")]

func _set_mode(m: int) -> void:
	mode = m
	Game.profile["mode"] = m
	if mode_lbl:
		mode_lbl.text = Game.L("باتل رويال", "Battle Royale") + " · " + _mode_names()[m]

func _open_mode() -> void:
	var p := _modal(Game.L("اختيار الطور والخريطة", "Mode & map"), Vector2(900, 560))
	p.add_child(_small(Game.L("طور اللعب", "Mode"), Vector2(40, 84)))
	var seg := UI.segments(p, _mode_names(), mode, func(i): _set_mode(i), 200, 60)
	seg.position = Vector2(40, 120)
	seg.set_meta("demo", "mode_seg")
	p.add_child(_small(Game.L("الخريطة", "Map"), Vector2(40, 210)))
	var maps := [[Game.L("جزيرة الرماد", "Ash Island"), "res://assets/lobby2/classic.jpg", Game.L("2×2 كم · مطار، مدينة، ميناء، جبال", "2×2 km · airport, city, port, mountains"), false],
		[Game.L("القلعة الثلجية", "Frost Fortress"), "res://assets/lobby2/gfx.jpg", Game.L("قريباً", "Coming soon"), true]]
	for i in 2:
		var m: Array = maps[i]
		var c := Button.new()
		UI.style_button(c, UI.sb(Color(0.08, 0.07, 0.12, 1), UI.RED_HI if i == 0 else Color(1, 1, 1, 0.12), 3 if i == 0 else 1, 6))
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

# ---------------- START + perspective + ping ----------------
func _build_start() -> void:
	var persp := Button.new()
	UI.style_button(persp, UI.sb(CARD_BG, CARD_EDGE, 1, 2))
	UI.at(persp, 0, 1, 336, -214, 250, 44)
	persp.visible = false
	hud.add_child(persp)
	persp.add_child(UI.icon("res://assets/icons/user1.svg", Rect2(16, 12, 30, 30)))
	var sep := ColorRect.new()
	sep.color = Color(1, 1, 1, 0.25)
	sep.position = Vector2(62, 10)
	sep.size = Vector2(1, 34)
	persp.add_child(sep)
	var pl := UI.fill_label(UI.label("", 19, 800), Rect2(64, 0, 236, 54))
	persp.add_child(pl)
	var sep2 := sep.duplicate() as ColorRect
	sep2.position = Vector2(300, 10)
	persp.add_child(sep2)
	persp.add_child(UI.icon("res://assets/icons/chevron_d.svg", Rect2(314, 15, 26, 26)))
	var names := [Game.L("منظور الشخص الثالث", "Third-person (TPP)"), Game.L("منظور الشخص الأول", "First-person (FPP)")]
	pl.text = names[int(Game.profile.get("persp", 0))]
	persp.pressed.connect(func():
		var v := 1 - int(Game.profile.get("persp", 0))
		Game.profile["persp"] = v
		pl.text = names[v]
		Game.toast(names[v]))
	UI.press_fx(persp)
	_reg("persp", persp)
	start_btn = Button.new()
	var st := UI.sb(Color(0.98, 0.76, 0.12), Color(1.0, 0.9, 0.5), 2, 2, Color(0, 0, 0, 0.4), 8)
	UI.style_button(start_btn, st)
	UI.at(start_btn, 0, 1, 20, -168, 300, 92)
	hud.add_child(start_btn)
	start_btn.add_child(UI.fill_label(UI.label(Game.L("بدء", "START"), 54, 900, Color(0.08, 0.07, 0.04), false), Rect2(0, -4, 300, 96)))
	var tw := create_tween().set_loops()
	tw.tween_property(st, "bg_color", Color(1.0, 0.84, 0.3), 0.9).set_trans(Tween.TRANS_SINE)
	tw.tween_property(st, "bg_color", Color(0.98, 0.76, 0.12), 0.9).set_trans(Tween.TRANS_SINE)
	start_btn.pressed.connect(_matchmake)
	UI.press_fx(start_btn)
	_reg("start", start_btn)

# ---------------- news ticker ----------------
func _build_ticker() -> void:
	var t := UI.glass(hud, Color(0.04, 0.07, 0.07, 0.8), Color(1, 1, 1, 0.12), 8)
	UI.at(t, 1, 1, -692, -164, 540, 50)
	t.clip_contents = true
	t.add_child(UI.icon("res://assets/icons/speaker.svg", Rect2(494, 12, 28, 26), Color(0.85, 0.85, 0.95)))
	var bar := ColorRect.new()
	bar.color = Color(1, 1, 1, 0.3)
	bar.position = Vector2(480, 12)
	bar.size = Vector2(2, 26)
	t.add_child(bar)
	var msgs := [
		Game.L("مباراة جديدة: انضم إلى فريقي في الطور المصنف..", "New match: join my squad in Ranked.."),
		Game.L("موسم 12 بدأ — مكافآت جديدة بطريق المعركة!", "Season 12 is live — new Battle Road rewards!"),
		Game.L("أزياء مجانية بانتظارك في المخزون", "Free outfits are waiting in your inventory"),
		Game.L("سلاح الخط الملكي الأسطوري متوفر الآن بالمتجر", "The legendary Royal Line rifle is now in the shop"),
	]
	var l := UI.label(msgs[0], 18, 700, Color(0.92, 0.92, 0.96))
	l.position = Vector2(14, 10)
	l.size = Vector2(460, 30)
	l.clip_text = true
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT if Game.lang == "ar" else HORIZONTAL_ALIGNMENT_LEFT
	t.add_child(l)
	var chat := _icon_btn(1, 1, Vector2(-120, -139), "chat", 50, 30)
	chat.pressed.connect(func(): social.open_chat())
	var idx := [0]
	var tw := create_tween().set_loops()
	tw.tween_interval(4.0)
	tw.tween_property(l, "modulate:a", 0.0, 0.25)
	tw.tween_callback(func():
		idx[0] = (idx[0] + 1) % msgs.size()
		l.text = msgs[idx[0]])
	tw.tween_property(l, "modulate:a", 1.0, 0.25)
	_reg("ticker", t)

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
		sub.text = "%s · %s   0:%02d   (%d/100)" % [Game.L("جزيرة الرماد", "Ash Island"), _mode_names()[mode], secs, found]
		await get_tree().create_timer(0.1).timeout
	if not alive[0]:
		return
	title.text = Game.L("تم تجهيز المباراة", "Match ready")
	sub.text = Game.L("جزيرة الرماد · ", "Ash Island · ") + _mode_names()[mode]
	await get_tree().create_timer(0.8).timeout
	if alive[0]:
		_launch({"mode": "br", "team_size": [1, 2, 4][mode], "bots": 39, "difficulty": int(Game.profile.get("bot_diff", 1))})

func _launch_other(id: String, diff: int, bots: int) -> void:
	match id:
		"tdm":
			_launch({"mode": "tdm", "team_size": 5, "bots": 9, "difficulty": diff})
		"training":
			_launch({"mode": "training", "team_size": 1, "bots": 12, "difficulty": 0})
		_:
			_launch({"mode": "br", "team_size": [1, 2, 4][mode], "bots": bots, "difficulty": diff})

func _launch(cfg: Dictionary) -> void:
	Game.match_cfg = cfg
	Game.goto("res://scenes/Battle.tscn")

func _open_other_modes() -> void:
	var p := _modal(Game.L("الأطوار الأخرى", "Other modes"), Vector2(980, 560))
	var modes := [
		["tdm", Game.L("مواجهة الفرق", "Team Deathmatch"), Game.L("5 ضد 5 في المدينة · أول فريق يصل 30 قتلة", "5v5 in the city · first to 30 kills"), "res://assets/lobby2/modes.jpg"],
		["training", Game.L("ساحة التدريب", "Training ground"), Game.L("كل الأسلحة والمركبات · أهداف ثابتة", "All weapons & vehicles · static targets"), "res://assets/lobby2/classic.jpg"],
		["custom", Game.L("مباراة مخصصة", "Custom match"), Game.L("باتل رويال بعدد وصعوبة البوتات التي تختارها", "Battle royale with your own bot count & difficulty"), "res://assets/lobby2/gfx.jpg"],
	]
	var diff := [int(Game.profile.get("bot_diff", 1))]
	var bots := [39]
	for i in modes.size():
		var m: Array = modes[i]
		var c := Button.new()
		UI.style_button(c, UI.sb(Color(0.08, 0.07, 0.12, 1), Color(1.0, 0.8, 0.24, 0.5), 1, 8))
		c.position = Vector2(30 + i * 312, 90)
		c.size = Vector2(296, 300)
		c.set_meta("demo", "om_" + m[0])
		p.add_child(c)
		UI.picture(c, load(m[3]), Rect2(4, 4, 288, 160))
		UI.text_at(c, m[1], 24, Vector2(16, 172), 900)
		var d := UI.label(m[2], 17, 600, Color(1, 1, 1, 0.65), false)
		d.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		d.position = Vector2(16, 212)
		d.size = Vector2(266, 80)
		c.add_child(d)
		var id: String = m[0]
		c.pressed.connect(func(): _launch_other(id, diff[0], bots[0]))
	p.add_child(_small(Game.L("صعوبة البوتات", "Bot difficulty"), Vector2(30, 408)))
	var seg := UI.segments(p, [Game.L("سهل", "Easy"), Game.L("عادي", "Normal"), Game.L("صعب", "Hard"), Game.L("نخبة", "Elite")], diff[0], func(i):
		diff[0] = i
		Game.profile["bot_diff"] = i, 130, 54)
	seg.position = Vector2(30, 440)
	p.add_child(_small(Game.L("عدد اللاعبين (مخصصة)", "Players (custom)"), Vector2(580, 408)))
	var seg2 := UI.segments(p, ["10", "20", "40", "60"], 2, func(i): bots[0] = [9, 19, 39, 59][i], 90, 54)
	seg2.position = Vector2(580, 440)

# ---------------- bottom bar ----------------
func _build_bottom() -> void:
	var bar := Control.new()
	UI.at(bar, 1, 1, -1150, -80, 1140, 70)
	hud.add_child(bar)
	UI.grad_rect(bar, Rect2(0, 0, 1140, 1), [Color(1, 1, 1, 0), Color(1, 1, 1, 0.25), Color(1, 1, 1, 0.25)], [0.0, 0.2, 1.0])
	var items := [
		["cart", Game.L("المتجر", "Shop"), "shop"],
		["bag", Game.L("المخزون", "Inventory"), "inv"],
		["edit", Game.L("الورشة", "Workshop"), "workshop"],
		["missions", Game.L("المهام", "Missions"), "missions"],
		["clan", Game.L("العشيرة", "Clan"), "clan"],
		["stats", Game.L("الموسم", "Season"), "ranks"],
		["events", Game.L("الفعاليات", "Events"), "events"],
		["grid", Game.L("المزيد", "More"), "more"],
	]
	var w := 1140.0 / items.size()
	for i in items.size():
		var it: Array = items[i]
		var b := Button.new()
		UI.style_button(b, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 6))
		b.position = Vector2(i * w, 6)
		b.size = Vector2(w, 60)
		b.pivot_offset = b.size / 2
		bar.add_child(b)
		b.add_child(UI.icon("res://assets/icons/%s.svg" % it[0], Rect2(8, 16, 28, 28), Color(0.92, 0.92, 0.94)))
		b.add_child(UI.fill_label(UI.label(it[1], 19, 800), Rect2(36, 0, w - 40, 60)))
		if it[2] == "missions" or it[2] == "events":
			_dot(b, Vector2(30, 8))
		if it[2] == "ranks":
			_reg("ranked", b)
		if i > 0:
			var sep := ColorRect.new()
			sep.color = Color(1, 1, 1, 0.18)
			sep.position = Vector2(i * w, 22)
			sep.size = Vector2(1, 30)
			bar.add_child(sep)
		var key: String = it[2]
		b.set_meta("demo", "bar_" + key)
		UI.press_fx(b)
		b.pressed.connect(func():
			if key == "inv":
				open_locker("inv")
			elif key == "ranks":
				_open_ranks()
			elif key == "more":
				_open_more()
			elif key == "missions":
				_open_missions()
			elif key == "shop":
				open_locker("shop")
			elif key == "workshop":
				_open_gallery("weapons")
			else:
				_soon(it[1]))
	_reg("bottom", bar)

func _open_more() -> void:
	var p := _modal(Game.L("المزيد", "More"), Vector2(860, 440))
	var items := [
		["edit", Game.L("الشخصية", "Character"), func(): Game.goto("res://scenes/Creator.tscn")],
		["rifle", Game.L("الأسلحة", "Weapons"), func(): _open_gallery("weapons")],
		["car", Game.L("المركبات", "Vehicles"), func(): _open_gallery("vehicles")],
		["cart", Game.L("المتجر", "Shop"), func(): open_locker("shop")],
		["account", Game.L("ملفي", "My profile"), func(): _open_profile()],
		["trophy", Game.L("المتصدرون", "Leaderboard"), func(): _soon(Game.L("المتصدرون", "Leaderboard"))],
	]
	for i in items.size():
		var it: Array = items[i]
		var b := UI.btn(p, it[1], Vector2(250, 120), "glass", "", 22)
		b.position = Vector2(40 + (i % 3) * 266, 90 + (i / 3) * 140)
		var tl := b.get_node("Text") as Label
		tl.position = Vector2(0, 70)
		tl.size = Vector2(250, 40)
		b.add_child(UI.icon("res://assets/icons/%s.svg" % it[0], Rect2(103, 18, 44, 44), PURPLE_HI))
		b.set_meta("demo", "more_%d" % i)
		var cb: Callable = it[2]
		b.pressed.connect(func():
			p.get_parent().queue_free()
			cb.call())

func _open_missions() -> void:
	var p := _modal(Game.L("المهام اليومية", "Daily missions"), Vector2(860, 500))
	var ms := [
		[Game.L("سجّل دخولك اليوم", "Log in today"), 1, 1, 100],
		[Game.L("العب مباراة واحدة", "Play one match"), 0, 1, 200],
		[Game.L("جهّز زي جديد من المخزون", "Equip a new outfit"), 1 if Game.look().outfit3d != "blackops" else 0, 1, 150],
		[Game.L("افتح صندوق إمدادات", "Open a supply crate"), 1 if Game.profile.get("crates_opened", 0) > 0 else 0, 1, 150],
	]
	for i in ms.size():
		var m: Array = ms[i]
		var done: bool = m[1] >= m[2]
		var r := UI.glass(p, Color(1, 1, 1, 0.05), Color(1.0, 0.8, 0.24, 0.5) if done else Color(1, 1, 1, 0.08), 6)
		r.position = Vector2(40, 88 + i * 92)
		r.size = Vector2(780, 78)
		UI.text_at(r, m[0], 22, Vector2(20, 8), 800)
		UI.text_at(r, "%d/%d" % [m[1], m[2]], 18, Vector2(20, 42), 700, Color(1, 1, 1, 0.6))
		r.add_child(UI.icon("res://assets/icons/coin.svg", Rect2(520, 22, 30, 30)))
		UI.text_at(r, "+%d" % m[3], 20, Vector2(556, 22), 800)
		var b := UI.btn(r, Game.L("تم", "Done") if done else Game.L("قيد التقدم", "In progress"), Vector2(150, 50), "primary" if done else "dark", "", 18)
		b.position = Vector2(614, 14)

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
	for key in ["profile", "left_menu", "currency", "map", "start", "bottom"]:
		if not targets.has(key):
			continue
		var c: Control = targets[key]
		c.modulate.a = 0.0
		var tw := c.create_tween()
		tw.tween_property(c, "modulate:a", 1.0, 0.4).set_delay(0.25 + i * 0.07)
		i += 1
