extends Control
## Full game settings: graphics, audio, controls, sensitivity, language, account.
## Every change is saved immediately (Game.set_setting) and applied where it
## already has an effect (fps cap, brightness, audio buses, language).

var lobby: Node
var start_tab := 0
var animate := true
var tab := 0
var panel: Panel
var list: VBoxContainer
var scroll: ScrollContainer
var tab_btns: Array[Button] = []

var W := 1672.0
var H := 941.0

func _tabs() -> Array:
	return [
		["monitor", Game.L("الرسومات", "Graphics")],
		["sound", Game.L("الصوت", "Audio")],
		["gamepad", Game.L("التحكم", "Controls")],
		["crosshair", Game.L("الحساسية", "Sensitivity")],
		["globe", Game.L("اللغة", "Language")],
		["account", Game.L("الحساب", "Account")],
	]

func _ready() -> void:
	# full separate screen (not a popup)
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	W = get_parent_area_size().x
	H = get_parent_area_size().y
	mouse_filter = Control.MOUSE_FILTER_STOP
	var back_art := TextureRect.new()
	back_art.texture = load("res://assets/lobby/hangar.png")
	back_art.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	back_art.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	back_art.set_anchors_preset(Control.PRESET_FULL_RECT)
	back_art.modulate = Color(0.16, 0.16, 0.19)
	back_art.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(back_art)
	panel = Panel.new()
	panel.add_theme_stylebox_override("panel", StyleBoxEmpty.new())
	panel.position = Vector2.ZERO
	panel.size = Vector2(W, H)
	add_child(panel)
	var top := UI.glass(panel, Color(0, 0, 0, 0.6), Color.TRANSPARENT, 0)
	top.position = Vector2.ZERO
	top.size = Vector2(W, 84)
	UI.grad_rect(panel, Rect2(0, 82, W, 2), [Color(1, 0.2, 0.1, 0), Color(1, 0.25, 0.1, 0.8), Color(1, 0.2, 0.1, 0)], [0.0, 0.5, 1.0])
	var x := UI.btn(panel, Game.t("back"), Vector2(150, 54), "glass", "res://assets/icons/arrow_l.svg", 20)
	x.position = Vector2(20, 15)
	x.pressed.connect(close)
	x.set_meta("demo", "settings_close")
	var title_box := Control.new()
	title_box.position = Vector2(W / 2 - 200, 12)
	title_box.size = Vector2(400, 60)
	panel.add_child(title_box)
	title_box.add_child(UI.icon("res://assets/icons/gear.svg", Rect2(60, 12, 36, 36), UI.RED_HI))
	title_box.add_child(UI.fill_label(UI.label(Game.L("الإعدادات", "SETTINGS"), 34, 900), Rect2(100, 0, 220, 60)))
	# side tabs
	var side := UI.glass(panel, Color(0, 0, 0, 0.35), Color.TRANSPARENT, 0)
	side.position = Vector2(0, 84)
	side.size = Vector2(290, H - 84)
	var tabs := _tabs()
	for i in tabs.size():
		var b := UI.btn(panel, tabs[i][1], Vector2(242, 74), "dark", "res://assets/icons/%s.svg" % tabs[i][0], 22)
		b.position = Vector2(24, 104 + i * 84)
		b.pressed.connect(show_tab.bind(i))
		b.set_meta("demo", "stab_%d" % i)
		tab_btns.append(b)
	scroll = ScrollContainer.new()
	scroll.position = Vector2(320, 96)
	scroll.size = Vector2(W - 350, H - 186)
	scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	panel.add_child(scroll)
	list = VBoxContainer.new()
	list.custom_minimum_size = Vector2(W - 370, 0)
	list.add_theme_constant_override("separation", 6)
	scroll.add_child(list)
	var reset := UI.btn(panel, Game.L("استعادة الافتراضي", "Reset to default"), Vector2(300, 56), "glass", "res://assets/icons/reset.svg", 20)
	reset.position = Vector2(W - 330, H - 78)
	reset.pressed.connect(_reset_tab)
	reset.set_meta("demo", "settings_reset")
	var hint := UI.label(Game.L("تُحفظ التغييرات تلقائياً", "Changes are saved automatically"), 17, 600, Color(1, 1, 1, 0.45))
	hint.position = Vector2(330, H - 64)
	panel.add_child(hint)
	show_tab(start_tab)
	if animate:
		Game.play("whoosh", -8.0, 1.2)
		modulate.a = 0
		panel.position.x = 120
		var tw := create_tween()
		tw.tween_property(self, "modulate:a", 1.0, 0.2)
		tw.parallel().tween_property(panel, "position:x", 0.0, 0.35).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)

func close() -> void:
	var tw := create_tween()
	tw.tween_property(self, "modulate:a", 0.0, 0.15)
	tw.tween_callback(queue_free)

# ---------------- tab content ----------------
func show_tab(i: int) -> void:
	tab = i
	for j in tab_btns.size():
		var on := j == i
		UI.style_button(tab_btns[j], UI.sb(Color(0.72, 0.1, 0.06, 0.95) if on else Color(0, 0, 0, 0), Color(1, 0.5, 0.35, 0.8) if on else Color.TRANSPARENT, 1, 6))
	for c in list.get_children():
		c.queue_free()
	scroll.scroll_vertical = 0
	match i:
		0: _graphics()
		1: _audio()
		2: _controls()
		3: _sensitivity()
		4: _language()
		5: _account()

func _section(t: String) -> void:
	var l := UI.label(t, 22, 900, UI.RED_HI, false)
	l.custom_minimum_size = Vector2(0, 50)
	l.vertical_alignment = VERTICAL_ALIGNMENT_BOTTOM
	list.add_child(l)

## One settings row: title (+ description) on one side, the control on the other.
func _row(title: String, desc: String, ctrl: Control, h := 82.0) -> Control:
	var r := Panel.new()
	r.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.035), Color(1, 1, 1, 0.05), 1, 6))
	r.custom_minimum_size = Vector2(0, h)
	list.add_child(r)
	UI.text_at(r, title, 22, Vector2(22, 10 if desc != "" else h / 2 - 20))
	if desc != "":
		var d := UI.label(desc, 16, 600, Color(1, 1, 1, 0.5), false)
		d.position = Vector2(22, 44)
		d.size = Vector2(440, 30)
		r.add_child(d)
	var sz := ctrl.custom_minimum_size.max(ctrl.size).max(ctrl.get_combined_minimum_size())
	r.add_child(ctrl)
	UI.at(ctrl, 1, 0.5, -sz.x - 20, -sz.y / 2, sz.x, sz.y)
	return r

func _seg_row(title: String, desc: String, key: String, opts: Array, w := 118.0) -> void:
	var holder := Control.new()
	var seg := UI.segments(holder, opts, int(Game.settings[key]), func(i): _apply(key, i), w, 48)
	holder.custom_minimum_size = seg.custom_minimum_size
	seg.set_meta("demo", "seg_" + key)
	_row(title, desc, holder)

func _toggle_row(title: String, desc: String, key: String) -> void:
	var tg := UI.toggle(self, bool(Game.settings[key]), func(v): _apply(key, v))
	remove_child(tg)
	tg.set_meta("demo", "tg_" + key)
	_row(title, desc, tg)

func _slider_row(title: String, desc: String, key: String, min_v: float, max_v: float, step: float, fmt: Callable, idx := -1) -> void:
	var holder := Control.new()
	holder.custom_minimum_size = Vector2(520, 48)
	var cur: float = Game.settings[key][idx] if idx >= 0 else Game.settings[key]
	var s := UI.slider(holder, cur, min_v, max_v, step)
	s.position = Vector2(0, 10)
	s.size = Vector2(420, 30)
	var val := UI.label(fmt.call(cur), 22, 800)
	val.position = Vector2(436, 4)
	val.size = Vector2(84, 40)
	val.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	holder.add_child(val)
	s.value_changed.connect(func(v):
		val.text = fmt.call(v)
		if idx >= 0:
			var arr: Array = Game.settings[key].duplicate()
			arr[idx] = int(v)
			_apply(key, arr)
		else:
			_apply(key, v))
	s.set_meta("demo", "sl_%s%s" % [key, "" if idx < 0 else str(idx)])
	_row(title, desc, holder)

func _apply(key: String, v) -> void:
	Game.set_setting(key, v)

func _pct(v: float) -> String:
	return "%d%%" % roundi(v * 100)

func _graphics() -> void:
	_section(Game.L("الرسومات", "Graphics"))
	_seg_row(Game.L("جودة الرسومات", "Graphics quality"), Game.L("الأعلى أجمل لكن يستهلك البطارية", "Higher looks better but uses more battery"), "gfx_quality",
		[Game.L("سلس", "Smooth"), Game.L("متوازن", "Balanced"), Game.L("عالي", "HD"), Game.L("عالي جداً", "HDR"), Game.L("فائق", "Ultra")], 112)
	_seg_row(Game.L("معدل الإطارات", "Frame rate"), Game.L("عدد الإطارات بالثانية (FPS)", "Frames per second"), "fps", ["30", "40", "60", "90", "120"], 86)
	_seg_row(Game.L("نمط الألوان", "Color style"), "", "gfx_style",
		[Game.L("كلاسيكي", "Classic"), Game.L("واقعي", "Realistic"), Game.L("حيوي", "Vivid"), Game.L("ناعم", "Soft"), Game.L("سينمائي", "Cinematic")], 112)
	_slider_row(Game.L("السطوع", "Brightness"), Game.L("يتطبق على كل الشاشات فوراً", "Applies to every screen instantly"), "brightness", 0.6, 1.4, 0.01, _pct)
	_toggle_row(Game.L("الظلال", "Shadows"), Game.L("ظلال الشخصيات والمباني", "Character and building shadows"), "shadows")
	_toggle_row(Game.L("تنعيم الحواف", "Anti-aliasing"), Game.L("يقلل الحواف المسننة", "Reduces jagged edges"), "aa")

func _audio() -> void:
	_section(Game.L("مستوى الصوت", "Volume"))
	_slider_row(Game.L("الصوت العام", "Master volume"), "", "vol_master", 0.0, 1.0, 0.01, _pct)
	_slider_row(Game.L("الموسيقى", "Music"), Game.L("موسيقى القوائم واللوبي", "Menu and lobby music"), "vol_music", 0.0, 1.0, 0.01, _pct)
	_slider_row(Game.L("المؤثرات الصوتية", "Sound effects"), Game.L("إطلاق النار، الخطوات، الأزرار", "Gunfire, footsteps, buttons"), "vol_sfx", 0.0, 1.0, 0.01, _pct)
	_section(Game.L("الدردشة الصوتية", "Voice chat"))
	_toggle_row(Game.L("سماعة الفريق", "Team speaker"), Game.L("سماع أصوات أعضاء فريقك", "Hear your squad"), "voice")
	_toggle_row(Game.L("الميكروفون", "Microphone"), Game.L("التحدث مع فريقك", "Talk to your squad"), "mic")

func _controls() -> void:
	_section(Game.L("الأزرار", "Buttons"))
	_seg_row(Game.L("تخطيط الأزرار", "Button layout"), Game.L("ترتيب أزرار القتال على الشاشة", "Combat buttons arrangement"), "layout", [Game.L("تخطيط 1", "Layout 1"), Game.L("تخطيط 2", "Layout 2"), Game.L("تخطيط 3", "Layout 3")], 140)
	var edit := UI.btn(self, Game.L("تعديل أماكن الأزرار", "Customize buttons"), Vector2(300, 52), "glass", "res://assets/icons/edit.svg", 19)
	remove_child(edit)
	edit.pressed.connect(func(): Game.toast(Game.L("يتاح داخل ساحة التدريب — قريباً", "Available in the training ground — coming soon")))
	_row(Game.L("تخصيص الأزرار", "Custom HUD"), Game.L("حجم وشفافية ومكان كل زر", "Size, opacity and position of each button"), edit)
	_toggle_row(Game.L("زر إطلاق يسار", "Left fire button"), Game.L("زر إطلاق إضافي على اليسار", "Extra fire button on the left"), "fire_left")
	_toggle_row(Game.L("قفل الركض", "Sprint lock"), Game.L("اسحب للأعلى للركض المستمر", "Swipe up to keep sprinting"), "sprint_lock")
	_toggle_row(Game.L("الميلان", "Peek"), Game.L("أزرار الميلان يمين ويسار", "Lean left/right buttons"), "peek")
	_section(Game.L("المساعدة", "Assist"))
	_seg_row(Game.L("الجيروسكوب", "Gyroscope"), Game.L("تحريك التصويب بإمالة الجهاز", "Aim by tilting the device"), "gyro", [Game.L("مغلق", "Off"), Game.L("دائماً", "Always"), Game.L("عند التصويب", "When aiming")], 140)
	_toggle_row(Game.L("التصويب المساعد", "Aim assist"), "", "aim_assist")
	_toggle_row(Game.L("الالتقاط التلقائي", "Auto pick-up"), Game.L("التقاط الذخيرة والعلاج تلقائياً", "Pick up ammo and meds automatically"), "auto_pickup")
	_toggle_row(Game.L("الاهتزاز", "Vibration"), Game.L("اهتزاز عند الإصابة والإطلاق", "Vibrate on hits and shots"), "vibration")

func _sensitivity() -> void:
	var scopes := [Game.L("بدون منظار", "No scope"), Game.L("نقطة حمراء", "Red dot"), "2x", "4x", "8x"]
	var f := func(v): return "%d%%" % int(v)
	_section(Game.L("حساسية الكاميرا (التلفّت)", "Camera sensitivity (free look)"))
	for i in 5:
		_slider_row(scopes[i], "", "cam_sens", 1, 300, 1, f, i)
	_section(Game.L("حساسية التصويب (ADS)", "ADS sensitivity"))
	for i in 5:
		_slider_row(scopes[i], "", "ads_sens", 1, 300, 1, f, i)

func _language() -> void:
	_section(Game.L("لغة اللعبة", "Game language"))
	var langs := [["ar", "العربية"], ["en", "English"]]
	for l in langs:
		var on: bool = Game.lang == l[0]
		var b := UI.btn(self, l[1], Vector2(320, 60), "primary" if on else "glass", "res://assets/icons/check.svg" if on else "", 24)
		remove_child(b)
		b.set_meta("demo", "lang_" + l[0])
		var code: String = l[0]
		b.pressed.connect(func(): Game.set_language(code))
		_row(l[1], Game.L("اللغة الحالية", "Current language") if on else "", b)

func _account() -> void:
	_section(Game.L("الحساب", "Account"))
	var p := Game.profile
	var copy := UI.btn(self, Game.L("نسخ", "Copy"), Vector2(150, 50), "glass", "res://assets/icons/copy.svg", 19)
	remove_child(copy)
	copy.pressed.connect(func():
		DisplayServer.clipboard_set(str(p.get("id", "")))
		Game.toast(Game.L("تم نسخ المعرّف", "ID copied")))
	_row(Game.L("المعرّف: ", "ID: ") + str(p.get("id", "")), Game.L("حساب ضيف — محفوظ على هذا الجهاز", "Guest account — stored on this device"), copy)
	var edit := UI.btn(self, Game.L("تعديل", "Edit"), Vector2(150, 50), "glass", "res://assets/icons/edit.svg", 19)
	remove_child(edit)
	edit.pressed.connect(func(): Game.goto("res://scenes/Creator.tscn"))
	_row(str(p.get("name", "")) + "  ·  " + Game.country_name(str(p.get("country", ""))), Game.L("الاسم والدولة والشخصية", "Name, country and character"), edit)
	var tut := UI.btn(self, Game.L("ابدأ الشرح", "Start tutorial"), Vector2(220, 50), "glass", "res://assets/icons/help.svg", 19)
	remove_child(tut)
	tut.pressed.connect(func():
		close()
		if lobby:
			lobby.start_tutorial())
	_row(Game.L("شرح اللوبي", "Lobby tutorial"), Game.L("إعادة عرض الشرح خطوة بخطوة", "Replay the step-by-step guide"), tut)
	var out := UI.btn(self, Game.L("تسجيل الخروج", "Log out"), Vector2(220, 50), "primary", "res://assets/icons/logout.svg", 19)
	remove_child(out)
	out.pressed.connect(_confirm_logout)
	_row(Game.L("تسجيل الخروج", "Log out"), Game.L("سيُحذف حساب الضيف من هذا الجهاز", "The guest account will be removed from this device"), out)
	_section(Game.L("حول اللعبة", "About"))
	var v := UI.label(Game.VERSION, 20, 700, Color(1, 1, 1, 0.6))
	v.custom_minimum_size = Vector2(260, 40)
	v.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	_row("WARZONE X", Game.L("رقم الإصدار", "Version"), v)

func _confirm_logout() -> void:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.6)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var p := UI.glass(root, Color(0.06, 0.07, 0.09, 1), Color(1, 0.4, 0.3, 0.5), 10)
	UI.at(p, 0.5, 0.5, -320, -150, 640, 300)
	p.add_child(UI.fill_label(UI.label(Game.L("تسجيل الخروج؟", "Log out?"), 28, 900), Rect2(0, 24, 640, 50)))
	var msg := UI.fill_label(UI.label(Game.L("حساب الضيف وتقدّمك سيُحذفان نهائياً.", "Your guest account and progress will be deleted."), 20, 600, Color(1, 1, 1, 0.7)), Rect2(20, 86, 600, 60))
	p.add_child(msg)
	var no := UI.btn(p, Game.L("إلغاء", "Cancel"), Vector2(240, 58), "glass", "", 22)
	no.position = Vector2(60, 200)
	no.pressed.connect(root.queue_free)
	var yes := UI.btn(p, Game.L("خروج", "Log out"), Vector2(240, 58), "primary", "", 22)
	yes.position = Vector2(340, 200)
	yes.pressed.connect(Game.logout)

func _reset_tab() -> void:
	var keys := {
		0: ["gfx_quality", "fps", "gfx_style", "brightness", "shadows", "aa"],
		1: ["vol_master", "vol_music", "vol_sfx", "voice", "mic"],
		2: ["layout", "fire_left", "sprint_lock", "peek", "gyro", "aim_assist", "auto_pickup", "vibration"],
		3: ["cam_sens", "ads_sens"],
	}
	if keys.has(tab):
		Game.reset_settings(keys[tab])
		show_tab(tab)
		Game.toast(Game.L("تمت استعادة الإعدادات الافتراضية", "Defaults restored"))
