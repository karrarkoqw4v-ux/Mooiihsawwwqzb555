extends ScreenBase
## Placeholder lobby — the real lobby is the next design stage.

func _ready() -> void:
	setup(load("res://assets/ui/login_bg.png"))
	bg.modulate = Color(0.22, 0.22, 0.26)
	ken_burns(1.04, 30.0)
	UI.embers(stage, Rect2(0, 700, 1672, 240), 50)
	var box := VBoxContainer.new()
	box.set_anchors_preset(Control.PRESET_CENTER)
	box.offset_left = -400
	box.offset_right = 400
	box.offset_top = -120
	box.offset_bottom = 120
	box.add_theme_constant_override("separation", 14)
	hud.add_child(box)
	for row in [[Game.t("welcome"), 30, Color(0.85, 0.85, 0.9)], [str(Game.profile.get("id", "Guest")), 52, Color.WHITE], [Game.t("lobby_wip"), 22, Color(1, 0.75, 0.6)]]:
		var l := UI.label(row[0], row[1], 800, row[2])
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		box.add_child(l)
	var b := Button.new()
	b.custom_minimum_size = Vector2(260, 60)
	b.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	UI.style_button(b, UI.sb(Color(0.09, 0.12, 0.16, 0.8), Color(1, 1, 1, 0.4), 2, 8))
	box.add_child(b)
	b.add_child(UI.fill_label(UI.label(Game.t("back"), 22, 800), Rect2(0, -2, 260, 60)))
	b.pressed.connect(func(): Game.goto("res://scenes/Login.tscn"))
	b.resized.connect(func(): UI.press_fx(b), CONNECT_ONE_SHOT)
	version_label()
