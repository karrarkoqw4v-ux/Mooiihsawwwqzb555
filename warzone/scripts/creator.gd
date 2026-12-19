extends ScreenBase
## Character creation — gender, face & hair, 3D outfit and visor. Step 2 of 2.
## Also reused from the lobby ("edit appearance") with `editing = true`.

var gender := "m"
var face := 0
var outfit := "blackops"
var visor_id := "orange"
var tab := 0
var op: SubViewportContainer
const CharView := preload("res://scripts/char_view.gd")
const Swatch := preload("res://scripts/locker.gd").Swatch
var portrait: TextureRect
var face_name: Label
var panel: Panel
var content: Control
var tab_btns: Array[Button] = []
var confirm_root: Control

func _ready() -> void:
	focus_y = 0.6
	setup(load("res://assets/lobby/hangar.png"))
	bg.modulate = Color(0.78, 0.78, 0.82)
	ken_burns(1.03, 30.0)
	UI.embers(stage, Rect2(0, 640, 1672, 300), 40)
	var look: Dictionary = Game.profile.get("look", {})
	gender = look.get("gender", "m")
	face = int(look.get("face", 0))
	Game.inv()
	outfit = str(look.get("outfit3d", "blackops"))
	visor_id = str(look.get("visor", "orange"))
	op = CharView.new()
	op.position = Vector2(565, 22)
	op.size = Vector2(500, 760)
	stage.add_child(op)
	op.apply_look.call_deferred({"gender": gender, "outfit3d": outfit, "visor": visor_id})
	_build_top()
	_build_portrait()
	_build_panel()
	_build_bottom()
	_show_tab(0)
	_update_preview(false)
	Game.start_music()

# ---------------- layout ----------------
func _build_top() -> void:
	var top := UI.glass(hud, Color(0, 0, 0, 0.55), Color.TRANSPARENT, 0)
	top.anchor_right = 1.0
	top.offset_bottom = 84
	top.mouse_filter = Control.MOUSE_FILTER_IGNORE
	UI.grad_rect(top, Rect2(0, 82, 2400, 2), [Color(1.0, 0.78, 0.17, 0), Color(1.0, 0.78, 0.17, 0.8), Color(1.0, 0.78, 0.17, 0)], [0.0, 0.5, 1.0])
	var back := UI.btn(hud, Game.t("back"), Vector2(150, 54), "glass", "res://assets/icons/arrow_l.svg", 20)
	UI.at(back, 0, 0, 20, 15, 150, 54)
	back.pressed.connect(func(): Game.goto("res://scenes/Lobby.tscn" if Game.profile.has("look") else "res://scenes/Register.tscn"))
	var title := UI.label(Game.L("تصميم الشخصية", "CREATE CHARACTER"), 34, 900)
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	UI.at(title, 0.5, 0, -400, 12, 800, 56)
	hud.add_child(title)
	if not Game.profile.has("look"):
		var step := UI.label(Game.L("الخطوة 2 من 2", "Step 2 of 2"), 19, 700, Color(1, 1, 1, 0.6))
		step.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
		UI.at(step, 1, 0, -330, 22, 300, 40)
		hud.add_child(step)

func _build_portrait() -> void:
	var card := UI.glass(hud, Color(0.04, 0.05, 0.07, 0.85), Color(1.0, 0.8, 0.24, 0.4), 8)
	UI.at(card, 0, 0, 30, 110, 330, 430)
	card.mouse_filter = Control.MOUSE_FILTER_IGNORE
	portrait = UI.picture(card, null, Rect2(6, 6, 318, 318))
	UI.grad_rect(card, Rect2(6, 250, 318, 74), [Color(0, 0, 0, 0), Color(0, 0, 0, 0.8)], [0.0, 1.0], true)
	face_name = UI.fill_label(UI.label("", 28, 900), Rect2(0, 330, 330, 46))
	card.add_child(face_name)
	var who := UI.fill_label(UI.label(str(Game.profile.get("name", "")) + "  ·  " + Game.country_name(str(Game.profile.get("country", ""))), 19, 700, Color(1, 0.75, 0.6)), Rect2(0, 374, 330, 34))
	card.add_child(who)

func _build_panel() -> void:
	panel = UI.glass(hud, Color(0.04, 0.05, 0.07, 0.86), Color(1, 1, 1, 0.12), 8)
	panel.anchor_left = 1.0
	panel.anchor_right = 1.0
	panel.anchor_bottom = 1.0
	panel.offset_left = -600
	panel.offset_right = -24
	panel.offset_top = 104
	panel.offset_bottom = -116
	UI.accent(panel, Rect2(0, 0, 576, 3))
	var names := [Game.L("الجنس", "Gender"), Game.L("الوجه", "Face"), Game.L("الزي", "Outfit"), Game.L("القناع", "Visor")]
	for i in 4:
		var b := UI.btn(panel, names[i], Vector2(132, 54), "dark", "", 20)
		b.position = Vector2(16 + i * 138, 16)
		b.pressed.connect(_show_tab.bind(i))
		b.set_meta("demo", "tab_%d" % i)
		tab_btns.append(b)
	content = Control.new()
	content.position = Vector2(16, 86)
	content.size = Vector2(544, 600)
	panel.add_child(content)

func _build_bottom() -> void:
	var rnd := UI.btn(hud, Game.L("عشوائي", "Random"), Vector2(170, 66), "glass", "res://assets/icons/dice.svg", 21)
	UI.at(rnd, 1, 1, -600, -96, 170, 66)
	rnd.pressed.connect(_randomize)
	rnd.set_meta("demo", "random")
	var ok := UI.btn(hud, Game.L("تأكيد", "Confirm") if Game.profile.has("look") else Game.L("إنشاء الشخصية", "Create character"), Vector2(396, 66), "primary", "res://assets/icons/check.svg", 24)
	UI.at(ok, 1, 1, -420, -96, 396, 66)
	ok.pressed.connect(_ask_confirm)
	ok.set_meta("demo", "create")

# ---------------- tabs ----------------
func _show_tab(i: int) -> void:
	tab = i
	for j in tab_btns.size():
		var on := j == i
		UI.style_button(tab_btns[j], UI.sb(Color(0.75, 0.58, 0.12, 0.95) if on else Color(0.02, 0.02, 0.03, 0.6), Color(1.0, 0.8, 0.24, 0.9) if on else Color(1, 1, 1, 0.1), 1, 5))
		UI.ink(tab_btns[j], on)
	for c in content.get_children():
		c.queue_free()
	match i:
		0: _tab_gender()
		1: _tab_faces()
		2: _tab_outfits()
		3: _tab_visors()
	content.modulate.a = 0
	content.create_tween().tween_property(content, "modulate:a", 1.0, 0.2)

func _card(parent: Control, rect: Rect2, tex: Texture2D, selected: bool, caption := "", locked := false) -> Button:
	var b := Button.new()
	b.position = rect.position
	b.size = rect.size
	UI.style_button(b, UI.sb(Color(0.08, 0.09, 0.11, 1), UI.RED_HI if selected else Color(1, 1, 1, 0.12), 3 if selected else 1, 6, Color(1.0, 0.78, 0.17, 0.5) if selected else Color.TRANSPARENT, 10 if selected else 0))
	parent.add_child(b)
	var cap_h := 40.0 if caption != "" else 0.0
	var pic := UI.picture(b, tex, Rect2(4, 4, rect.size.x - 8, rect.size.y - 8 - cap_h))
	if locked:
		pic.modulate = Color(0.45, 0.45, 0.5)
		b.add_child(UI.icon("res://assets/icons/lock.svg", Rect2(rect.size.x - 40, 10, 28, 28)))
	if caption != "":
		b.add_child(UI.fill_label(UI.label(caption, 18, 800, Color.WHITE if selected else Color(1, 1, 1, 0.75)), Rect2(0, rect.size.y - cap_h - 4, rect.size.x, cap_h)))
	UI.press_fx(b)
	return b

func _tab_gender() -> void:
	var opts := [["m", Game.L("ذكر", "Male"), "res://assets/icons/male.svg"], ["f", Game.L("أنثى", "Female"), "res://assets/icons/female.svg"]]
	for i in 2:
		var g: String = opts[i][0]
		var b := _card(content, Rect2(i * 280, 0, 264, 470), load("res://assets/lobby/op_%s.png" % ("female" if g == "f" else "male")), gender == g, opts[i][1])
		(b.get_child(0) as TextureRect).stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
		b.add_child(UI.icon(opts[i][2], Rect2(14, 14, 36, 36), UI.RED_HI if gender == g else Color(1, 1, 1, 0.7)))
		b.set_meta("demo", "gender_" + g)
		b.pressed.connect(func():
			if gender != g:
				gender = g
				face = 0
				_update_preview(true)
			_show_tab(0))
	var hint := UI.label(Game.L("تغيير الجنس يعيد اختيار الوجه للافتراضي", "Changing gender resets the face"), 17, 600, Color(1, 1, 1, 0.5))
	hint.position = Vector2(0, 486)
	hint.size = Vector2(544, 30)
	hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	content.add_child(hint)

func _tab_faces() -> void:
	var list: Array = Game.FACES[gender]
	for i in list.size():
		var col := i % 4
		var row := i / 4
		var b := _card(content, Rect2(col * 137, row * 175, 129, 165), Game.face_tex(gender, i), face == i, list[i][0] if Game.lang == "ar" else list[i][1])
		b.set_meta("demo", "face_%d" % i)
		b.pressed.connect(func():
			face = i
			_update_preview(false)
			_show_tab(1))
	var hint := UI.label(Game.L("كل وجه بتسريحة شعر ولون بشرة مختلف", "Each face comes with its own hair style and skin tone"), 17, 600, Color(1, 1, 1, 0.5))
	hint.position = Vector2(0, 362)
	hint.size = Vector2(544, 30)
	hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	content.add_child(hint)

func _swatch_card(rect: Rect2, kind: String, d: Dictionary, selected: bool) -> Button:
	var b := _card(content, rect, null, selected, Game.item_name(d))
	var sw := Swatch.new()
	sw.kind = kind
	sw.d = d
	sw.position = Vector2(6, 6)
	sw.size = Vector2(rect.size.x - 12, rect.size.y - 52)
	sw.mouse_filter = Control.MOUSE_FILTER_IGNORE
	b.add_child(sw)
	b.move_child(sw, 0)
	return b

func _tab_outfits() -> void:
	var i := 0
	for o in Game.OUTFITS3D:
		if not Game.owns("outfits", o.id):
			continue
		var b := _swatch_card(Rect2((i % 3) * 182, (i / 3) * 200, 172, 190), "outfits", o, outfit == o.id)
		b.set_meta("demo", "outfit_" + o.id)
		var id: String = o.id
		b.pressed.connect(func():
			outfit = id
			op.set_outfit(id)
			op.show_off()
			_show_tab(2))
		i += 1
	var hint := UI.label(Game.L("أزياء مجانية — المزيد في المتجر والصناديق", "Free outfits — more in the shop and crates"), 17, 600, Color(1, 1, 1, 0.5))
	hint.position = Vector2(0, 410)
	hint.size = Vector2(544, 30)
	hint.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	content.add_child(hint)

func _tab_visors() -> void:
	var i := 0
	for v in Game.VISORS:
		if not Game.owns("visors", v.id):
			continue
		var b := _swatch_card(Rect2((i % 3) * 182, (i / 3) * 200, 172, 190), "visors", v, visor_id == v.id)
		b.set_meta("demo", "visor_" + v.id)
		var id: String = v.id
		b.pressed.connect(func():
			visor_id = id
			op.set_visor(id)
			_show_tab(3))
		i += 1

# ---------------- preview ----------------
func _update_preview(swap_body: bool) -> void:
	var list: Array = Game.FACES[gender]
	face_name.text = list[face][0] if Game.lang == "ar" else list[face][1]
	portrait.texture = Game.face_tex(gender, face)
	portrait.modulate.a = 0.0
	portrait.create_tween().tween_property(portrait, "modulate:a", 1.0, 0.25)
	if swap_body and op.model:
		op.set_gender(gender)
		op.show_off()
		Game.play("whoosh", -12.0, 1.4)

func _randomize() -> void:
	gender = "m" if randf() < 0.5 else "f"
	face = randi() % 8
	_update_preview(true)
	_show_tab(tab)

# ---------------- confirm ----------------
func _ask_confirm() -> void:
	confirm_root = Control.new()
	confirm_root.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(confirm_root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.65)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	confirm_root.add_child(dim)
	var p := UI.glass(confirm_root, Color(0.05, 0.06, 0.08, 0.98), Color(1, 1, 1, 0.14), 10)
	UI.at(p, 0.5, 0.5, -330, -190, 660, 380)
	UI.accent(p, Rect2(0, 0, 660, 3))
	p.add_child(UI.fill_label(UI.label(Game.L("تأكيد الشخصية", "Confirm character"), 28, 900), Rect2(0, 18, 660, 50)))
	UI.picture(p, Game.face_tex(gender, face), Rect2(40, 90, 150, 150))
	var list: Array = Game.FACES[gender]
	var info := UI.label("%s\n%s: %s\n%s: %s" % [str(Game.profile.get("name", "")), Game.L("الجنس", "Gender"), Game.L("ذكر", "Male") if gender == "m" else Game.L("أنثى", "Female"), Game.L("الوجه", "Face"), list[face][0] if Game.lang == "ar" else list[face][1]], 22, 700)
	info.position = Vector2(220, 90)
	info.size = Vector2(400, 150)
	p.add_child(info)
	var note := UI.label(Game.L("يمكنك تعديل المظهر لاحقاً من اللوبي.", "You can edit your look later from the lobby."), 18, 600, Color(1, 1, 1, 0.6))
	note.position = Vector2(40, 250)
	note.size = Vector2(580, 30)
	p.add_child(note)
	var no := UI.btn(p, Game.L("رجوع", "Back"), Vector2(250, 58), "glass", "", 22)
	no.position = Vector2(60, 296)
	no.pressed.connect(func(): confirm_root.queue_free())
	var yes := UI.btn(p, Game.L("تأكيد", "Confirm"), Vector2(250, 58), "primary", "", 22)
	yes.position = Vector2(350, 296)
	yes.set_meta("demo", "confirm_yes")
	yes.pressed.connect(_save)
	p.scale = Vector2(0.9, 0.9)
	p.pivot_offset = Vector2(330, 190)
	p.create_tween().tween_property(p, "scale", Vector2.ONE, 0.25).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)

func _save() -> void:
	var first := not Game.profile.has("look")
	Game.profile["look"] = {"gender": gender, "face": face, "outfit3d": outfit, "visor": visor_id}
	if first:
		Game.profile["level"] = 1
		Game.profile["xp"] = 0
		Game.profile["coins"] = 1500
		Game.profile["gems"] = 60
		Game.profile["tutorial_done"] = false
	Game.save()
	Game.play("start", -8.0, 1.2)
	Game.goto("res://scenes/Lobby.tscn")
