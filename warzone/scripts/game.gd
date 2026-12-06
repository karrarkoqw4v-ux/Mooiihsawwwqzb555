extends Node
## Global game services: fonts, sounds, language, profile, screen transitions.

const BASE := Vector2(1672, 941)          # design resolution of the entry art
const VERSION := "v0.1.0 (100000001)"

signal language_changed

var lang := "ar"
var profile := {}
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
		"social_soon": "تسجيل الدخول عبر %s يتفعّل بعد ربط حساب المطوّر",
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
		"social_soon": "%s sign-in will be enabled once the developer account is linked",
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
	},
}

const TERMS_AR := "1. باستخدامك للعبة فإنك توافق على هذه الشروط.\n\n2. الحساب: أنت مسؤول عن حسابك. حساب الضيف محفوظ على جهازك فقط وقد يُفقد عند حذف اللعبة.\n\n3. السلوك: يُمنع الغش واستخدام البرامج الخارجية والإساءة للاعبين الآخرين.\n\n4. المحتوى: جميع الرسوم والأصوات والأسماء داخل اللعبة محمية ولا يجوز نسخها.\n\n5. الخصوصية: نجمع أقل قدر من البيانات اللازمة لتشغيل اللعبة (معرّف الجهاز، الإعدادات، التقدّم). لا نبيع بياناتك لأي طرف.\n\n6. التحديثات: قد تتغير هذه الشروط مع تحديثات اللعبة، وسنعلمك بذلك داخل اللعبة.\n\n(نص مبدئي — يجب استبداله بنص قانوني نهائي قبل النشر)"
const TERMS_EN := "1. By using the game you agree to these terms.\n\n2. Account: you are responsible for your account. Guest accounts are stored on this device only.\n\n3. Conduct: cheating, third-party tools and abuse of other players are forbidden.\n\n4. Content: all art, audio and names in the game are protected.\n\n5. Privacy: we collect the minimum data needed to run the game (device ID, settings, progress). We never sell your data.\n\n6. Updates: these terms may change with game updates; you will be notified in game.\n\n(Draft text — replace with final legal text before release)"

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	_load_settings()
	for n in ["click", "whoosh", "start"]:
		_sfx[n] = load("res://assets/sfx/%s.wav" % n)
	music = AudioStreamPlayer.new()
	var amb: AudioStreamWAV = load("res://assets/sfx/ambient.wav")
	amb.loop_mode = AudioStreamWAV.LOOP_FORWARD
	amb.loop_begin = 0
	amb.loop_end = amb.data.size() / 4
	music.stream = amb
	music.volume_db = -6.0
	add_child(music)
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

# ---------- text ----------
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
	var c := ConfigFile.new()
	if c.load("user://settings.cfg") == OK:
		lang = c.get_value("ui", "lang", "ar")
		profile = c.get_value("account", "profile", {})

func _save_settings() -> void:
	var c := ConfigFile.new()
	c.set_value("ui", "lang", lang)
	c.set_value("account", "profile", profile)
	c.save("user://settings.cfg")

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
