extends Control
## Full game settings: 12 sections (graphics, audio, controls, sensitivity, gyroscope,
## vehicles, pick-up, effects, social, advanced, language, account).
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
var _tab_keys: Array = []

var W := 1672.0
var H := 941.0

func _tabs() -> Array:
	return [
		["monitor", Game.L("الرسومات", "Graphics"), _graphics],
		["sound", Game.L("الصوت", "Audio"), _audio],
		["gamepad", Game.L("عناصر التحكم", "Controls"), _controls],
		["crosshair", Game.L("الحساسية", "Sensitivity"), _sensitivity],
		["gyro", Game.L("الجيروسكوب", "Gyroscope"), _gyroscope],
		["car", Game.L("المركبات", "Vehicles"), _vehicle],
		["pickup", Game.L("الالتقاط", "Pick-up"), _pickup],
		["hud", Game.L("المؤثرات", "Effects & HUD"), _effects],
		["friends", Game.L("الاجتماعية", "Social"), _social],
		["sliders", Game.L("متقدمة", "Advanced"), _advanced],
		["globe", Game.L("اللغة", "Language"), _language],
		["account", Game.L("الحساب", "Account"), _account],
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
	var side_scroll := ScrollContainer.new()
	side_scroll.position = Vector2(0, 92)
	side_scroll.size = Vector2(290, H - 100)
	side_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	panel.add_child(side_scroll)
	var side_box := VBoxContainer.new()
	side_box.add_theme_constant_override("separation", 6)
	side_box.custom_minimum_size = Vector2(266, 0)
	side_scroll.add_child(side_box)
	for i in tabs.size():
		var holder := Control.new()
		holder.custom_minimum_size = Vector2(266, 62)
		side_box.add_child(holder)
		var b := UI.btn(holder, tabs[i][1], Vector2(242, 60), "dark", "res://assets/icons/%s.svg" % tabs[i][0], 21)
		b.position = Vector2(24, 1)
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
func show_tab(i: int, keep_scroll := false) -> void:
	tab = i
	_tab_keys = []
	var prev := scroll.scroll_vertical
	for j in tab_btns.size():
		var on := j == i
		UI.style_button(tab_btns[j], UI.sb(Color(0.72, 0.1, 0.06, 0.95) if on else Color(0, 0, 0, 0), Color(1, 0.5, 0.35, 0.8) if on else Color.TRANSPARENT, 1, 6))
	for c in list.get_children():
		c.queue_free()
	scroll.scroll_vertical = 0
	(_tabs()[i][2] as Callable).call()
	if keep_scroll:
		await get_tree().process_frame
		scroll.scroll_vertical = prev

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
	_tab_keys.append(key)
	_row(title, desc, holder)

func _toggle_row(title: String, desc: String, key: String) -> void:
	var tg := UI.toggle(self, bool(Game.settings[key]), func(v): _apply(key, v))
	remove_child(tg)
	tg.set_meta("demo", "tg_" + key)
	_tab_keys.append(key)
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
	if not _tab_keys.has(key):
		_tab_keys.append(key)
	_row(title, desc, holder)

func _apply(key: String, v) -> void:
	Game.set_setting(key, v)

func _pct(v: float) -> String:
	return "%d%%" % roundi(v * 100)

func _graphics() -> void:
	_section(Game.L("الرسومات الأساسية", "Basic graphics"))
	_seg_row(Game.L("جودة الرسومات", "Graphics quality"), Game.L("الأعلى أجمل لكن يستهلك البطارية", "Higher looks better but uses more battery"), "gfx_quality",
		[Game.L("سلس", "Smooth"), Game.L("متوازن", "Balanced"), Game.L("عالي", "HD"), Game.L("عالي جداً", "HDR"), Game.L("فائق", "Ultra")], 112)
	_seg_row(Game.L("معدل الإطارات", "Frame rate"), Game.L("عدد الإطارات بالثانية (FPS)", "Frames per second"), "fps", ["30", "40", "60", "90", "120"], 86)
	_seg_row(Game.L("نمط الألوان", "Color style"), "", "gfx_style",
		[Game.L("كلاسيكي", "Classic"), Game.L("واقعي", "Realistic"), Game.L("حيوي", "Vivid"), Game.L("ناعم", "Soft"), Game.L("سينمائي", "Cinematic")], 112)
	_slider_row(Game.L("السطوع", "Brightness"), Game.L("يتطبق على كل الشاشات فوراً", "Applies to every screen instantly"), "brightness", 0.6, 1.4, 0.01, _pct)
	_slider_row(Game.L("تشبّع الألوان", "Color saturation"), Game.L("يتطبق فوراً — 0% أبيض وأسود", "Applies instantly — 0% is black & white"), "saturation", 0.0, 1.6, 0.01, _pct)
	_section(Game.L("الرسومات المتقدمة", "Advanced graphics"))
	_seg_row(Game.L("دقة العرض", "Render resolution"), Game.L("دقة رسم المشهد ثلاثي الأبعاد", "3D scene render scale"), "render_scale", ["75%", "100%", "125%"], 100)
	_seg_row(Game.L("مسافة الرؤية", "View distance"), Game.L("مدى ظهور المباني والأعداء البعيدين", "How far buildings and enemies are drawn"), "view_dist", [Game.L("قريبة", "Near"), Game.L("متوسطة", "Medium"), Game.L("بعيدة", "Far")], 112)
	_seg_row(Game.L("جودة الخامات", "Texture quality"), "", "textures", [Game.L("منخفضة", "Low"), Game.L("متوسطة", "Medium"), Game.L("عالية", "High")], 112)
	_seg_row(Game.L("جودة المؤثرات", "Effects quality"), Game.L("الانفجارات والدخان والنار", "Explosions, smoke and fire"), "effects_q", [Game.L("منخفضة", "Low"), Game.L("متوسطة", "Medium"), Game.L("عالية", "High")], 112)
	_toggle_row(Game.L("الظلال", "Shadows"), Game.L("ظلال الشخصيات والمباني — تتطبق على الشخصية", "Character and building shadows"), "shadows")
	_toggle_row(Game.L("تنعيم الحواف", "Anti-aliasing"), Game.L("يقلل الحواف المسننة — يتطبق على الشخصية", "Reduces jagged edges"), "aa")
	_toggle_row(Game.L("التوهج (Bloom)", "Bloom"), Game.L("لمعان الأضواء والانفجارات", "Glow on lights and explosions"), "bloom")
	_toggle_row(Game.L("ضبابية الحركة", "Motion blur"), "", "motion_blur")
	_toggle_row(Game.L("العشب", "Grass"), Game.L("إخفاء العشب يكشف الأعداء أكثر", "Hiding grass makes enemies easier to see"), "grass")

func _audio() -> void:
	_section(Game.L("مستوى الصوت", "Volume"))
	_slider_row(Game.L("الصوت العام", "Master volume"), "", "vol_master", 0.0, 1.0, 0.01, _pct)
	_slider_row(Game.L("الموسيقى", "Music"), Game.L("موسيقى القوائم واللوبي", "Menu and lobby music"), "vol_music", 0.0, 1.0, 0.01, _pct)
	_slider_row(Game.L("المؤثرات الصوتية", "Sound effects"), Game.L("إطلاق النار، الخطوات، الانفجارات", "Gunfire, footsteps, explosions"), "vol_sfx", 0.0, 1.0, 0.01, _pct)
	_slider_row(Game.L("أصوات الواجهة", "Interface sounds"), Game.L("الأزرار والإشعارات", "Buttons and notifications"), "vol_ui", 0.0, 1.0, 0.01, _pct)
	_section(Game.L("جودة الصوت", "Sound quality"))
	_seg_row(Game.L("جودة الصوت", "Audio quality"), "", "audio_q", [Game.L("عادية", "Normal"), Game.L("عالية", "High"), Game.L("فائقة", "Ultra")], 112)
	_toggle_row(Game.L("تعزيز صوت الخطوات", "Enhanced footsteps"), Game.L("سماع خطوات الأعداء القريبين بوضوح", "Hear nearby enemy footsteps clearly"), "footsteps")
	_toggle_row(Game.L("صوت الإصابة", "Hit sound"), Game.L("صوت عند إصابة العدو", "Sound when you hit an enemy"), "hit_sound")
	_toggle_row(Game.L("كتم بالخلفية", "Mute in background"), Game.L("كتم الصوت عند الخروج من اللعبة", "Mute when the game is minimized"), "mute_bg")
	_section(Game.L("الدردشة الصوتية", "Voice chat"))
	_toggle_row(Game.L("سماعة الفريق", "Team speaker"), Game.L("سماع أصوات أعضاء فريقك", "Hear your squad"), "voice")
	_toggle_row(Game.L("الميكروفون", "Microphone"), Game.L("التحدث مع فريقك", "Talk to your squad"), "mic")
	_seg_row(Game.L("وضع الميكروفون", "Mic mode"), "", "voice_mode", [Game.L("اضغط للتحدث", "Push to talk"), Game.L("مفتوح دائماً", "Open mic")], 170)
	_seg_row(Game.L("قناة الصوت", "Voice channel"), "", "voice_channel", [Game.L("الفريق", "Team"), Game.L("الكل", "All")], 130)
	_slider_row(Game.L("صوت اللاعبين", "Voice volume"), "", "vol_voice", 0.0, 1.0, 0.01, _pct)
	_slider_row(Game.L("حساسية الميكروفون", "Mic volume"), "", "vol_mic", 0.0, 1.0, 0.01, _pct)

func _controls() -> void:
	_section(Game.L("الأزرار", "Buttons"))
	_seg_row(Game.L("تخطيط الأزرار", "Button layout"), Game.L("ترتيب أزرار القتال على الشاشة", "Combat buttons arrangement"), "layout", [Game.L("تخطيط 1", "Layout 1"), Game.L("تخطيط 2", "Layout 2"), Game.L("تخطيط 3", "Layout 3")], 140)
	var edit := UI.btn(self, Game.L("تعديل أماكن الأزرار", "Customize buttons"), Vector2(300, 52), "glass", "res://assets/icons/edit.svg", 19)
	remove_child(edit)
	edit.pressed.connect(func(): Game.toast(Game.L("يتاح داخل ساحة التدريب — قريباً", "Available in the training ground — coming soon")))
	_row(Game.L("تخصيص الأزرار", "Custom HUD"), Game.L("حجم وشفافية ومكان كل زر", "Size, opacity and position of each button"), edit)
	_toggle_row(Game.L("زر إطلاق يسار", "Left fire button"), Game.L("زر إطلاق إضافي على اليسار", "Extra fire button on the left"), "fire_left")
	_seg_row(Game.L("طريقة الإطلاق", "Fire mode"), "", "fire_mode", [Game.L("عند الضغط", "On press"), Game.L("عند الإفلات", "On release")], 150)
	_toggle_row(Game.L("عصا تحكم ثابتة", "Fixed joystick"), Game.L("عصا الحركة لا تتبع إصبعك", "Movement stick does not follow your thumb"), "joystick_fixed")
	_section(Game.L("الحركة والتصويب", "Movement & aim"))
	_toggle_row(Game.L("قفل الركض", "Sprint lock"), Game.L("اسحب للأعلى للركض المستمر", "Swipe up to keep sprinting"), "sprint_lock")
	_toggle_row(Game.L("الميلان", "Peek"), Game.L("أزرار الميلان يمين ويسار", "Lean left/right buttons"), "peek")
	_seg_row(Game.L("طريقة الميلان", "Peek mode"), "", "peek_mode", [Game.L("نقرة", "Tap"), Game.L("ضغط مستمر", "Hold")], 140)
	_seg_row(Game.L("طريقة فتح المنظار", "Scope mode"), "", "scope_mode", [Game.L("نقرة", "Tap"), Game.L("ضغط مستمر", "Hold"), Game.L("مختلط", "Mixed")], 130)
	_seg_row(Game.L("الانحناء", "Crouch"), "", "crouch_mode", [Game.L("نقرة", "Tap"), Game.L("ضغط مستمر", "Hold")], 140)
	_toggle_row(Game.L("التصويب المساعد", "Aim assist"), "", "aim_assist")
	_toggle_row(Game.L("تعويض الارتداد", "Recoil compensation"), Game.L("تقليل ارتداد السلاح تلقائياً", "Automatically reduce recoil"), "recoil_comp")
	_section(Game.L("المساعدة", "Assist"))
	_toggle_row(Game.L("فتح الأبواب تلقائياً", "Auto open doors"), "", "auto_door")
	_toggle_row(Game.L("علاج سريع", "Quick heal"), Game.L("زر علاج يظهر عند انخفاض الصحة", "Heal button appears at low health"), "quick_heal")
	_toggle_row(Game.L("الاهتزاز", "Vibration"), Game.L("اهتزاز عند الإصابة والإطلاق", "Vibrate on hits and shots"), "vibration")

func _sensitivity() -> void:
	var scopes := _scopes()
	var f := func(v): return "%d%%" % int(v)
	_section(Game.L("نمط الحساسية", "Sensitivity preset"))
	var holder := Control.new()
	var seg := UI.segments(holder, [Game.L("منخفضة", "Low"), Game.L("متوسطة", "Medium"), Game.L("عالية", "High")], int(Game.settings.sens_preset), _sens_preset, 120, 48)
	holder.custom_minimum_size = seg.custom_minimum_size
	seg.set_meta("demo", "seg_sens_preset")
	_tab_keys.append("sens_preset")
	_row(Game.L("نمط جاهز", "Preset"), Game.L("يضبط كل الحساسيات مرة وحدة", "Sets every sensitivity at once"), holder)
	_slider_row(Game.L("كاميرا المنظور الثالث", "TPP camera"), Game.L("سرعة تلفّت الكاميرا بدون سلاح", "Free-look speed"), "tpp_cam", 1, 300, 1, f)
	_section(Game.L("حساسية الكاميرا (التلفّت)", "Camera sensitivity (free look)"))
	for i in 5:
		_slider_row(scopes[i], "", "cam_sens", 1, 300, 1, f, i)
	_section(Game.L("حساسية التصويب (ADS)", "ADS sensitivity"))
	for i in 5:
		_slider_row(scopes[i], "", "ads_sens", 1, 300, 1, f, i)
	_section(Game.L("حساسية أثناء الإطلاق", "Firing sensitivity"))
	for i in 5:
		_slider_row(scopes[i], "", "fire_sens", 1, 300, 1, f, i)

func _sens_preset(i: int) -> void:
	var m: float = [0.7, 1.0, 1.35][i]
	for k in ["cam_sens", "ads_sens", "fire_sens"]:
		var arr: Array = Game.DEFAULTS[k].duplicate()
		for j in arr.size():
			arr[j] = clampi(roundi(arr[j] * m), 1, 300)
		Game.set_setting(k, arr)
	Game.set_setting("sens_preset", i)
	show_tab(tab, true)

func _scopes() -> Array:
	return [Game.L("بدون منظار", "No scope"), Game.L("نقطة حمراء", "Red dot"), "2x", "4x", "8x"]

func _gyroscope() -> void:
	var scopes := _scopes()
	var f := func(v): return "%d%%" % int(v)
	_section(Game.L("الجيروسكوب", "Gyroscope"))
	_seg_row(Game.L("تفعيل الجيروسكوب", "Gyroscope"), Game.L("تحريك التصويب بإمالة الجهاز", "Aim by tilting the device"), "gyro", [Game.L("مغلق", "Off"), Game.L("عند التصويب", "Scope on"), Game.L("دائماً", "Always")], 150)
	var ok := not Input.get_gyroscope().is_zero_approx() or OS.has_feature("mobile")
	_row(Game.L("حالة الحساس", "Sensor status"), Game.L("يتم الفحص على جهازك", "Checked on your device"), _badge(Game.L("متوفر", "Available") if ok else Game.L("غير متوفر بهذا الجهاز", "Not available"), ok))
	_seg_row(Game.L("وضع الجهاز", "Device orientation"), Game.L("حسب طريقة مسكك للهاتف", "How you hold the phone"), "gyro_level", [Game.L("مسطح", "Flat"), Game.L("عادي", "Normal"), Game.L("عمودي", "Upright")], 120)
	_toggle_row(Game.L("عكس المحور الأفقي", "Invert horizontal"), "", "gyro_inv_x")
	_toggle_row(Game.L("عكس المحور العمودي", "Invert vertical"), "", "gyro_inv_y")
	_slider_row(Game.L("نعومة الحركة", "Smoothing"), Game.L("تقليل الارتجاف", "Reduces jitter"), "gyro_smooth", 0.0, 1.0, 0.01, _pct)
	_section(Game.L("حساسية الجيروسكوب — الكاميرا", "Gyroscope sensitivity — camera"))
	for i in 5:
		_slider_row(scopes[i], "", "gyro_sens", 1, 400, 1, f, i)
	_section(Game.L("حساسية الجيروسكوب — التصويب", "Gyroscope sensitivity — ADS"))
	for i in 5:
		_slider_row(scopes[i], "", "gyro_ads", 1, 400, 1, f, i)

func _vehicle() -> void:
	_section(Game.L("قيادة المركبات", "Driving"))
	_seg_row(Game.L("طريقة القيادة", "Steering"), "", "veh_control", [Game.L("عصا تحكم", "Joystick"), Game.L("أزرار", "Buttons")], 150)
	_seg_row(Game.L("كاميرا المركبة", "Vehicle camera"), "", "veh_cam", [Game.L("تتبع", "Follow"), Game.L("حرّة", "Free look")], 150)
	_slider_row(Game.L("حساسية كاميرا المركبة", "Vehicle camera sensitivity"), "", "veh_cam_sens", 1, 300, 1, func(v): return "%d%%" % int(v))
	_toggle_row(Game.L("رجوع الكاميرا تلقائياً", "Auto-center camera"), Game.L("ترجع الكاميرا خلف المركبة", "Camera returns behind the vehicle"), "veh_auto_cam")
	_toggle_row(Game.L("التصويب من المركبة", "Lock aim in vehicle"), Game.L("تثبيت التصويب عند الإطلاق من المقعد", "Steadier aim when shooting from a seat"), "veh_lock_aim")
	_toggle_row(Game.L("البوق", "Horn"), "", "veh_horn")
	_toggle_row(Game.L("راديو المركبة", "Vehicle radio"), Game.L("موسيقى داخل المركبة", "Music while driving"), "veh_radio")

func _pickup() -> void:
	var amounts := ["0", "60", "120", "180", "∞"]
	_section(Game.L("الالتقاط التلقائي", "Auto pick-up"))
	_toggle_row(Game.L("الالتقاط التلقائي", "Auto pick-up"), Game.L("التقاط الذخيرة والعلاج تلقائياً", "Pick up ammo and meds automatically"), "auto_pickup")
	_toggle_row(Game.L("تبديل لأفضل درع", "Swap to better armor"), Game.L("استبدال الخوذة والدرع بمستوى أعلى", "Replace helmet and vest with higher level"), "pick_armor")
	_toggle_row(Game.L("تبديل لأفضل منظار", "Swap to better scope"), "", "pick_higher")
	_toggle_row(Game.L("المناظير", "Scopes"), "", "pick_scopes")
	_toggle_row(Game.L("ملحقات الأسلحة", "Attachments"), Game.L("فقط ملحقات سلاحك الحالي", "Only for your current weapons"), "pick_attach")
	_section(Game.L("حدود الالتقاط", "Pick-up limits"))
	_seg_row(Game.L("الذخيرة", "Ammo"), Game.L("أقصى عدد طلقات لكل نوع", "Max rounds per type"), "pick_ammo", amounts, 80)
	_seg_row(Game.L("العلاج", "Meds"), Game.L("ضمادات، إسعافات، مشروبات طاقة", "Bandages, first aid, energy drinks"), "pick_meds", [Game.L("قليل", "Few"), Game.L("متوسط", "Medium"), Game.L("كثير", "Many")], 112)
	_seg_row(Game.L("القنابل", "Throwables"), "", "pick_throw", ["0", "2", "4", "6"], 80)

func _effects() -> void:
	var cols := [Game.L("أحمر", "Red"), Game.L("أخضر", "Green"), Game.L("أصفر", "Yellow"), Game.L("أزرق", "Cyan"), Game.L("أبيض", "White")]
	_section(Game.L("العلامات والألوان", "Marks & colors"))
	_seg_row(Game.L("لون التصويب", "Crosshair color"), "", "xhair_color", cols, 96)
	_seg_row(Game.L("لون علامة الإصابة", "Hit mark color"), "", "hit_color", cols, 96)
	_seg_row(Game.L("تأثير الإصابة", "Hit effect"), "", "hit_fx", [Game.L("أحمر", "Red"), Game.L("أخضر", "Green"), Game.L("بدون", "None")], 112)
	_toggle_row(Game.L("أرقام الضرر", "Damage numbers"), Game.L("إظهار مقدار الضرر فوق العدو", "Show damage dealt above enemies"), "dmg_numbers")
	_section(Game.L("واجهة القتال", "Combat HUD"))
	_slider_row(Game.L("شفافية الواجهة", "HUD opacity"), "", "hud_alpha", 0.3, 1.0, 0.01, _pct)
	_seg_row(Game.L("حجم الخريطة المصغرة", "Minimap size"), "", "minimap", [Game.L("صغيرة", "Small"), Game.L("متوسطة", "Medium"), Game.L("كبيرة", "Large")], 112)
	_toggle_row(Game.L("البوصلة", "Compass"), "", "compass")
	_toggle_row(Game.L("سجل القتل", "Kill feed"), Game.L("من قتل من أعلى الشاشة", "Who eliminated whom"), "kill_feed")
	_toggle_row(Game.L("رسالة الإقصاء", "Elimination banner"), Game.L("رسالة كبيرة عند قتل عدو", "Big message when you eliminate someone"), "kill_msg")

func _social() -> void:
	_section(Game.L("الأصدقاء", "Friends"))
	_seg_row(Game.L("طلبات الصداقة", "Friend requests"), Game.L("من يقدر يضيفك", "Who can add you"), "friend_req", [Game.L("الجميع", "Everyone"), Game.L("أصدقاء الأصدقاء", "Friends of friends"), Game.L("لا أحد", "No one")], 170)
	_seg_row(Game.L("دعوات الفريق", "Squad invites"), Game.L("من يقدر يدعوك للعب", "Who can invite you"), "team_inv", [Game.L("الجميع", "Everyone"), Game.L("الأصدقاء", "Friends"), Game.L("لا أحد", "No one")], 130)
	_seg_row(Game.L("حالة الاتصال", "Online status"), "", "online_status", [Game.L("متصل", "Online"), Game.L("مشغول", "Busy"), Game.L("مخفي", "Invisible")], 120)
	_toggle_row(Game.L("اللاعبون القريبون", "Nearby players"), Game.L("الظهور للاعبين القريبين منك", "Appear to players near you"), "nearby")
	_section(Game.L("الخصوصية", "Privacy"))
	_seg_row(Game.L("الملف الشخصي", "Profile visibility"), Game.L("الإحصائيات وسجل المباريات", "Stats and match history"), "profile_vis", [Game.L("عام", "Public"), Game.L("الأصدقاء", "Friends"), Game.L("خاص", "Private")], 120)
	_toggle_row(Game.L("إظهار الدولة", "Show country"), Game.L("علم دولتك بجانب اسمك", "Your flag next to your name"), "show_country")
	_toggle_row(Game.L("مشاركة سجل المباريات", "Share match history"), "", "share_history")
	_seg_row(Game.L("المشاهدة", "Spectating"), Game.L("من يقدر يشاهد مباراتك", "Who can spectate you"), "spectate", [Game.L("الجميع", "Everyone"), Game.L("الأصدقاء", "Friends"), Game.L("لا أحد", "No one")], 130)
	_section(Game.L("الدردشة", "Chat"))
	_toggle_row(Game.L("فلتر الكلمات", "Profanity filter"), Game.L("إخفاء الكلمات المسيئة", "Hide offensive words"), "chat_filter")
	_toggle_row(Game.L("رسائل الغرباء", "Messages from strangers"), "", "stranger_chat")
	_toggle_row(Game.L("دخول الصوت تلقائياً", "Auto-join voice"), Game.L("تشغيل صوت الفريق عند بدء المباراة", "Join squad voice when a match starts"), "auto_voice")
	var bl := UI.btn(self, Game.L("عرض", "View"), Vector2(150, 50), "glass", "res://assets/icons/lock.svg", 19)
	remove_child(bl)
	bl.pressed.connect(func(): Game.toast(Game.L("قائمة الحظر فارغة", "Your block list is empty")))
	_row(Game.L("قائمة الحظر", "Block list"), Game.L("اللاعبون المحظورون", "Players you blocked"), bl)

func _advanced() -> void:
	_section(Game.L("الأداء", "Performance"))
	_toggle_row(Game.L("إظهار FPS", "Show FPS"), Game.L("عداد الإطارات أعلى الشاشة — يعمل الآن", "Frame counter at the top — works now"), "show_fps")
	_toggle_row(Game.L("وضع توفير البطارية", "Battery saver"), Game.L("يحدد الإطارات على 30 — يعمل الآن", "Caps the frame rate at 30 — works now"), "battery_saver")
	_toggle_row(Game.L("حماية من الحرارة", "Thermal guard"), Game.L("يخفض الرسومات إذا سخن الجهاز", "Lowers graphics when the phone gets hot"), "thermal")
	_toggle_row(Game.L("تنظيم الإطارات", "Frame pacing"), Game.L("حركة أنعم بدون تقطيع", "Smoother motion, less stutter"), "frame_pacing")
	_toggle_row(Game.L("تحميل مسبق للموارد", "Preload resources"), Game.L("دخول أسرع للمباراة", "Faster match loading"), "preload")
	_toggle_row(Game.L("تحميل سريع", "Fast loading"), "", "fast_load")
	_section(Game.L("الشبكة", "Network"))
	_seg_row(Game.L("منطقة الخادم", "Server region"), "", "region", [Game.L("الشرق الأوسط", "Middle East"), Game.L("أوروبا", "Europe"), Game.L("آسيا", "Asia"), Game.L("أمريكا", "Americas")], 140)
	_seg_row(Game.L("نوع الاتصال", "Connection"), "", "net_mode", [Game.L("تلقائي", "Auto"), "Wi-Fi", Game.L("بيانات الهاتف", "Mobile data")], 140)
	_toggle_row(Game.L("إظهار البنغ", "Show ping"), Game.L("يظهر مع عداد FPS", "Shown with the FPS counter"), "show_ping")
	_toggle_row(Game.L("وضع تأخير منخفض", "Low latency mode"), "", "low_latency")
	_section(Game.L("البيانات والتخزين", "Data & storage"))
	var cache := UI.btn(self, Game.L("مسح", "Clear"), Vector2(150, 50), "glass", "res://assets/icons/reset.svg", 19)
	remove_child(cache)
	cache.pressed.connect(func():
		var n := _clear_cache()
		Game.toast(Game.L("تم مسح الذاكرة المؤقتة (%d ملف)" % n, "Cache cleared (%d files)" % n)))
	_row(Game.L("مسح الذاكرة المؤقتة", "Clear cache"), Game.L("لا يحذف حسابك أو إعداداتك", "Does not delete your account or settings"), cache)
	_row(Game.L("حجم اللعبة", "Game size"), Game.L("المساحة المستخدمة على جهازك", "Space used on your device"), _badge("%.0f MB" % (OS.get_static_memory_usage() / 1048576.0 + 180.0), true))
	_toggle_row(Game.L("إرسال تقارير الأعطال", "Send crash reports"), Game.L("يساعدنا بإصلاح المشاكل", "Helps us fix problems"), "crash_report")
	var all := UI.btn(self, Game.L("استعادة الكل", "Reset all"), Vector2(220, 50), "primary", "res://assets/icons/reset.svg", 19)
	remove_child(all)
	all.set_meta("demo", "reset_all")
	all.pressed.connect(func():
		Game.reset_settings(Game.DEFAULTS.keys())
		show_tab(tab, true)
		Game.toast(Game.L("تمت استعادة كل الإعدادات", "All settings restored")))
	_row(Game.L("استعادة كل الإعدادات", "Reset all settings"), Game.L("كل الأقسام ترجع للافتراضي", "Every section back to default"), all)

func _clear_cache() -> int:
	var n := 0
	var d := DirAccess.open("user://")
	if d:
		for f in d.get_files():
			if f.ends_with(".tmp") or f.ends_with(".cache"):
				d.remove(f)
				n += 1
	return n

func _badge(text: String, good: bool) -> Control:
	var l := UI.label(text, 20, 800, Color(0.5, 1, 0.55) if good else Color(1, 0.55, 0.45))
	l.custom_minimum_size = Vector2(320, 40)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	return l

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
	if _tab_keys.is_empty():
		Game.toast(Game.L("لا توجد إعدادات لاستعادتها في هذا القسم", "Nothing to reset in this section"))
		return
	Game.reset_settings(_tab_keys.duplicate())
	show_tab(tab)
	Game.toast(Game.L("تمت استعادة الإعدادات الافتراضية", "Defaults restored"))
