extends Node
## Global game services: fonts, sounds, language, profile, screen transitions.

const BASE := Vector2(1672, 941)          # design resolution of the entry art
const VERSION := "v0.2.0 (100000002)"

signal language_changed

var lang := "ar"
var profile := {}
var settings := {}
var _bright: ColorRect
var _toast_layer: CanvasLayer

const DEFAULTS := {
	# graphics
	"gfx_quality": 1, "fps": 2, "shadows": true, "aa": false, "gfx_style": 1, "brightness": 1.0,
	# audio
	"vol_master": 0.9, "vol_music": 0.7, "vol_sfx": 0.9, "voice": false, "mic": false,
	# controls
	"layout": 0, "fire_left": true, "sprint_lock": true, "gyro": 0, "vibration": true, "aim_assist": true, "auto_pickup": true, "peek": true,
	# sensitivity (percent) — no scope, red dot, 2x, 4x, 8x
	"cam_sens": [100, 60, 40, 25, 15], "ads_sens": [100, 55, 35, 22, 12],
}
const FPS_VALUES := [30, 40, 60, 90, 120]

const FACES := {
	"m": [["الرافدين", "Rafidain"], ["الذئب الأشقر", "Blond Wolf"], ["الإعصار", "Cyclone"], ["التنين", "Dragon"], ["الصقر", "Falcon"], ["الندبة", "Scar"], ["الثعلب", "Fox"], ["المخضرم", "Veteran"]],
	"f": [["الغزالة", "Gazelle"], ["الشمال", "North"], ["الملكة", "Queen"], ["الساكورا", "Sakura"], ["الجمرة", "Ember"], ["الموجة", "Wave"], ["البلاتين", "Platinum"], ["اللوتس", "Lotus"]],
}
const OUTFITS := [
	["العمليات الخاصة", "Special Ops", ""],
	["القائد", "Commander", "res://assets/lobby/skin_commander.jpg"],
	["فايبر", "Viper", "res://assets/lobby/skin_viper.jpg"],
	["الجمجمة", "Skull", "res://assets/lobby/skin_skull.jpg"],
	["رابتور", "Raptor", "res://assets/lobby/skin_raptor.jpg"],
]
const COUNTRIES := [
	["IQ", "العراق", "Iraq"], ["SA", "السعودية", "Saudi Arabia"], ["KW", "الكويت", "Kuwait"], ["AE", "الإمارات", "UAE"],
	["QA", "قطر", "Qatar"], ["BH", "البحرين", "Bahrain"], ["OM", "عُمان", "Oman"], ["JO", "الأردن", "Jordan"],
	["SY", "سوريا", "Syria"], ["LB", "لبنان", "Lebanon"], ["PS", "فلسطين", "Palestine"], ["EG", "مصر", "Egypt"],
	["YE", "اليمن", "Yemen"], ["LY", "ليبيا", "Libya"], ["TN", "تونس", "Tunisia"], ["DZ", "الجزائر", "Algeria"],
	["MA", "المغرب", "Morocco"], ["SD", "السودان", "Sudan"], ["TR", "تركيا", "Turkey"], ["IR", "إيران", "Iran"],
	["US", "أمريكا", "USA"], ["GB", "بريطانيا", "UK"], ["DE", "ألمانيا", "Germany"], ["FR", "فرنسا", "France"],
	["SE", "السويد", "Sweden"], ["IN", "الهند", "India"], ["PK", "باكستان", "Pakistan"], ["OT", "أخرى", "Other"],
]
var _fonts := {}
var _sfx := {}
var music: AudioStreamPlayer
var _fade_layer: CanvasLayer
var _fade: ColorRect
var _busy := false

const T := {
	"ar": {
		"press_start": "اضغط للبدء",
		"loading": "جاري تحميل الموارد",
		"login_apple": "تسجيل عبر Apple",
		"login_facebook": "تسجيل عبر Facebook",
		"login_google": "تسجيل عبر Google",
		"or": "أو",
		"guest": "دخول كضيف",
		"agree": "أوافق على [url=terms][b]شروط[/b][/url] الاستخدام وسياسة الخصوصية",
		"support": "الدعم", "language": "اللغة", "repair": "إصلاح", "terms": "الشروط",
		"must_agree": "يجب الموافقة على شروط الاستخدام أولاً",
		"apple_na": "تسجيل Apple غير متوفر على أجهزة أندرويد",
		"social_soon": "تسجيل الدخول عبر %s — قريباً",
		"signing_in": "جاري تسجيل الدخول…",
		"support_title": "مركز الدعم",
		"support_body": "واجهت مشكلة؟ فريق الدعم جاهز لمساعدتك.\n\n• البريد: [بريد الدعم]\n• أوقات الرد: خلال 24 ساعة\n\nاذكر رقم الإصدار ومعرّف حسابك عند التواصل.",
		"lang_title": "اختر اللغة",
		"repair_title": "إصلاح ملفات اللعبة",
		"repair_body": "يفحص ملفات اللعبة ويحذف الملفات المؤقتة التالفة.",
		"repair_start": "ابدأ الإصلاح",
		"repair_check": "فحص الملفات… %d/%d",
		"repair_done": "تم الفحص: جميع الملفات سليمة (%d ملف) · حُذفت الملفات المؤقتة",
		"repair_bad": "ملفات مفقودة: %d — أعد تثبيت اللعبة",
		"terms_title": "شروط الاستخدام وسياسة الخصوصية",
		"close": "إغلاق",
		"welcome": "أهلاً بك",
		"lobby_wip": "اللوبي قيد التطوير — المرحلة القادمة",
		"back": "رجوع",
		"soon": "قريباً",
	},
	"en": {
		"press_start": "TAP TO START",
		"loading": "Loading resources",
		"login_apple": "Sign in with Apple",
		"login_facebook": "Sign in with Facebook",
		"login_google": "Sign in with Google",
		"or": "OR",
		"guest": "Play as Guest",
		"agree": "I agree to the [url=terms][b]Terms of Use[/b][/url] and Privacy Policy",
		"support": "Support", "language": "Language", "repair": "Repair", "terms": "Terms",
		"must_agree": "You must accept the Terms of Use first",
		"apple_na": "Apple sign-in is not available on Android",
		"social_soon": "%s sign-in — coming soon",
		"signing_in": "Signing in…",
		"support_title": "Support Center",
		"support_body": "Having trouble? Our support team is ready to help.\n\n• Email: [support email]\n• Response time: within 24 hours\n\nInclude the game version and your account ID.",
		"lang_title": "Choose language",
		"repair_title": "Repair game files",
		"repair_body": "Checks the game files and removes damaged temporary files.",
		"repair_start": "Start repair",
		"repair_check": "Checking files… %d/%d",
		"repair_done": "All files OK (%d files) · temporary files cleared",
		"repair_bad": "Missing files: %d — please reinstall",
		"terms_title": "Terms of Use & Privacy Policy",
		"close": "Close",
		"welcome": "Welcome",
		"lobby_wip": "Lobby under construction — next stage",
		"back": "Back",
		"soon": "SOON",
	},
}

const TERMS_AR := "1. باستخدامك للعبة فإنك توافق على هذه الشروط.\n\n2. الحساب: أنت مسؤول عن حسابك. حساب الضيف محفوظ على جهازك فقط وقد يُفقد عند حذف اللعبة.\n\n3. السلوك: يُمنع الغش واستخدام البرامج الخارجية والإساءة للاعبين الآخرين.\n\n4. المحتوى: جميع الرسوم والأصوات والأسماء داخل اللعبة محمية ولا يجوز نسخها.\n\n5. الخصوصية: نجمع أقل قدر من البيانات اللازمة لتشغيل اللعبة (معرّف الجهاز، الإعدادات، التقدّم). لا نبيع بياناتك لأي طرف.\n\n6. التحديثات: قد تتغير هذه الشروط مع تحديثات اللعبة، وسنعلمك بذلك داخل اللعبة.\n\n(نص مبدئي — يجب استبداله بنص قانوني نهائي قبل النشر)"
const TERMS_EN := "1. By using the game you agree to these terms.\n\n2. Account: you are responsible for your account. Guest accounts are stored on this device only.\n\n3. Conduct: cheating, third-party tools and abuse of other players are forbidden.\n\n4. Content: all art, audio and names in the game are protected.\n\n5. Privacy: we collect the minimum data needed to run the game (device ID, settings, progress). We never sell your data.\n\n6. Updates: these terms may change with game updates; you will be notified in game.\n\n(Draft text — replace with final legal text before release)"

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	_load_settings()
	_setup_buses()
	for n in ["click", "whoosh", "start"]:
		_sfx[n] = load("res://assets/sfx/%s.wav" % n)
	music = AudioStreamPlayer.new()
	var amb: AudioStreamWAV = load("res://assets/sfx/ambient.wav")
	amb.loop_mode = AudioStreamWAV.LOOP_FORWARD
	amb.loop_begin = 0
	amb.loop_end = amb.data.size() / 4
	music.stream = amb
	music.volume_db = -6.0
	music.bus = "Music"
	add_child(music)
	var bl := CanvasLayer.new()
	bl.layer = 99
	add_child(bl)
	_bright = ColorRect.new()
	_bright.set_anchors_preset(Control.PRESET_FULL_RECT)
	_bright.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var bm := ShaderMaterial.new()
	bm.shader = Shader.new()
	bm.shader.code = "shader_type canvas_item;\nuniform sampler2D s : hint_screen_texture, filter_nearest;\nuniform float b = 1.0;\nvoid fragment(){ COLOR = vec4(texture(s, SCREEN_UV).rgb * b, 1.0); }"
	_bright.material = bm
	bl.add_child(_bright)
	_toast_layer = CanvasLayer.new()
	_toast_layer.layer = 98
	add_child(_toast_layer)
	apply_settings()
	_fade_layer = CanvasLayer.new()
	_fade_layer.layer = 100
	add_child(_fade_layer)
	_fade = ColorRect.new()
	_fade.color = Color.BLACK
	_fade.set_anchors_preset(Control.PRESET_FULL_RECT)
	_fade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_fade_layer.add_child(_fade)
	var tw := create_tween()
	tw.tween_property(_fade, "color:a", 0.0, 1.2).set_delay(0.2)
	if OS.get_cmdline_user_args().has("--shots"):
		_run_shots.call_deferred()
	if OS.get_cmdline_user_args().has("--demo"):
		var d: Node = load("res://scripts/demo.gd").new()
		add_child(d)

# ---------- text ----------
## Inline bilingual text for the newer screens.
func L(ar: String, en: String) -> String:
	return ar if lang == "ar" else en

func t(key: String) -> String:
	return T[lang].get(key, key)

func terms_text() -> String:
	return TERMS_AR if lang == "ar" else TERMS_EN

func set_language(l: String) -> void:
	if l == lang:
		return
	lang = l
	_save_settings()
	language_changed.emit()

# ---------- fonts ----------
func font(weight: int = 700) -> Font:
	if not _fonts.has(weight):
		var f := FontVariation.new()
		f.base_font = load("res://assets/fonts/Cairo.ttf")
		var ts := TextServerManager.get_primary_interface()
		f.variation_opentype = {ts.name_to_tag("wght"): weight}
		_fonts[weight] = f
	return _fonts[weight]

# ---------- audio ----------
func play(name: String, volume_db := 0.0, pitch := 1.0) -> void:
	if not _sfx.has(name):
		return
	var p := AudioStreamPlayer.new()
	p.stream = _sfx[name]
	p.volume_db = volume_db
	p.pitch_scale = pitch
	p.bus = "SFX"
	add_child(p)
	p.finished.connect(p.queue_free)
	p.play()

func start_music() -> void:
	if not music.playing:
		music.play()

# ---------- transitions ----------
func goto(path: String, dur := 0.6) -> void:
	if _busy:
		return
	_busy = true
	play("whoosh", -4.0)
	_fade.mouse_filter = Control.MOUSE_FILTER_STOP
	var tw := create_tween()
	tw.tween_property(_fade, "color:a", 1.0, dur)
	await tw.finished
	get_tree().change_scene_to_file(path)
	await get_tree().process_frame
	var tw2 := create_tween()
	tw2.tween_property(_fade, "color:a", 0.0, dur)
	await tw2.finished
	_fade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_busy = false

# ---------- persistence ----------
func _load_settings() -> void:
	settings = DEFAULTS.duplicate(true)
	var c := ConfigFile.new()
	if c.load("user://settings.cfg") == OK:
		lang = c.get_value("ui", "lang", "ar")
		profile = c.get_value("account", "profile", {})
		var saved: Dictionary = c.get_value("game", "settings", {})
		for k in saved:
			if settings.has(k):
				settings[k] = saved[k]

func _save_settings() -> void:
	var c := ConfigFile.new()
	c.set_value("ui", "lang", lang)
	c.set_value("account", "profile", profile)
	c.set_value("game", "settings", settings)
	c.save("user://settings.cfg")

func save() -> void:
	_save_settings()

# ---------- settings ----------
func _setup_buses() -> void:
	for n in ["Music", "SFX"]:
		if AudioServer.get_bus_index(n) == -1:
			AudioServer.add_bus()
			var i := AudioServer.bus_count - 1
			AudioServer.set_bus_name(i, n)
			AudioServer.set_bus_send(i, "Master")

func set_setting(key: String, value) -> void:
	settings[key] = value
	apply_settings()
	_save_settings()

func reset_settings(keys: Array) -> void:
	for k in keys:
		settings[k] = DEFAULTS[k].duplicate() if DEFAULTS[k] is Array else DEFAULTS[k]
	apply_settings()
	_save_settings()

func apply_settings() -> void:
	Engine.max_fps = FPS_VALUES[int(settings.fps)]
	var lin := func(v: float) -> float: return linear_to_db(maxf(v, 0.0001))
	AudioServer.set_bus_volume_db(0, lin.call(settings.vol_master))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("Music"), lin.call(settings.vol_music))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("SFX"), lin.call(settings.vol_sfx))
	if _bright:
		var b: float = settings.brightness
		_bright.visible = absf(b - 1.0) > 0.01
		(_bright.material as ShaderMaterial).set_shader_parameter("b", b)

# ---------- notifications ----------
func toast(msg: String, error := false) -> void:
	for c in _toast_layer.get_children():
		c.queue_free()
	var p := PanelContainer.new()
	var st := UI.sb(Color(0.45, 0.04, 0.03, 0.94) if error else Color(0.05, 0.06, 0.08, 0.94), Color(1, 0.4, 0.3, 0.8) if error else Color(1, 1, 1, 0.2), 1, 8, Color(0, 0, 0, 0.5), 10)
	st.content_margin_left = 26
	st.content_margin_right = 26
	st.content_margin_top = 10
	st.content_margin_bottom = 12
	p.add_theme_stylebox_override("panel", st)
	p.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var l := UI.label(msg, 22, 700)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(l)
	var holder := Control.new()
	holder.set_anchors_preset(Control.PRESET_FULL_RECT)
	holder.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_toast_layer.add_child(holder)
	holder.add_child(p)
	p.anchor_left = 0.5
	p.anchor_right = 0.5
	p.grow_horizontal = Control.GROW_DIRECTION_BOTH
	p.offset_top = -80
	p.modulate.a = 0
	var tw := p.create_tween()
	tw.tween_property(p, "offset_top", 24.0, 0.3).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	tw.parallel().tween_property(p, "modulate:a", 1.0, 0.2)
	tw.tween_interval(2.4)
	tw.tween_property(p, "modulate:a", 0.0, 0.4)
	tw.tween_callback(holder.queue_free)
	if error:
		play("click", -4.0, 0.6)

# ---------- profile ----------
func face_tex(gender: String, idx: int) -> Texture2D:
	return load("res://assets/faces/%s%d.png" % [gender, idx + 1])

func my_face() -> Texture2D:
	var look: Dictionary = profile.get("look", {"gender": "m", "face": 0})
	return face_tex(look.gender, look.face)

func country_name(code: String) -> String:
	for c in COUNTRIES:
		if c[0] == code:
			return c[1] if lang == "ar" else c[2]
	return code

## Where a signed-in player should go next.
func next_after_login() -> String:
	if str(profile.get("name", "")) == "":
		return "res://scenes/Register.tscn"
	if not profile.has("look"):
		return "res://scenes/Creator.tscn"
	return "res://scenes/Lobby.tscn"

func logout() -> void:
	profile = {}
	_save_settings()
	goto("res://scenes/Login.tscn")

func login_guest() -> Dictionary:
	if profile.get("type", "") != "guest":
		profile = {"type": "guest", "id": "Guest_%05d" % (randi() % 100000), "created": Time.get_unix_time_from_system()}
	_save_settings()
	return profile

# ---------- automated screenshots (development only: run with `-- --shots <dir>`) ----------
func _shot(dir: String, name: String) -> void:
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(dir.path_join(name + ".png"))
	print("shot ", name)

func _run_shots() -> void:
	var args := OS.get_cmdline_user_args()
	var dir: String = args[args.find("--shots") + 1]
	await get_tree().create_timer(1.2).timeout
	await _shot(dir, "1_splash_loading")
	await get_tree().create_timer(3.2).timeout
	await _shot(dir, "2_splash_ready")
	get_tree().current_scene.start()
	await get_tree().create_timer(3.0).timeout
	await _shot(dir, "3_login")
	var login := get_tree().current_scene
	login._on_guest()
	await get_tree().create_timer(0.6).timeout
	await _shot(dir, "4_login_must_agree")
	login.open_popup("repair")
	await get_tree().create_timer(0.8).timeout
	login._popup_action()
	await get_tree().create_timer(3.4).timeout
	await _shot(dir, "5_repair")
	login.close_popup()
	login.open_popup("language")
	await get_tree().create_timer(0.8).timeout
	await _shot(dir, "6_language")
	set_language("en")
	login.close_popup()
	await get_tree().create_timer(0.8).timeout
	await _shot(dir, "7_login_en")
	set_language("ar")
	login.open_popup("terms")
	await get_tree().create_timer(0.8).timeout
	await _shot(dir, "8_terms")
	login.close_popup()
	await get_tree().create_timer(0.5).timeout
	login.set_agree(true)
	login._on_guest()
	await get_tree().create_timer(0.7).timeout
	await _shot(dir, "9_signing_in")
	await get_tree().create_timer(3.5).timeout
	await _shot(dir, "10_lobby")
	get_tree().quit()
