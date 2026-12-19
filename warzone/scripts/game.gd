extends Node
## Global game services: fonts, sounds, language, profile, screen transitions.

const BASE := Vector2(1672, 941)          # design resolution of the entry art
const VERSION := "v0.13.0 (100000013)"

signal language_changed

var lang := "ar"
var profile := {}
var settings := {}
var match_cfg := {}   # set by the lobby before loading Battle.tscn
var _bright: ColorRect
var _toast_layer: CanvasLayer
var _perf: Label
var _perf_t := 0.0

const DEFAULTS := {
	# graphics
	"gfx_quality": 2, "fps": 2, "shadows": true, "aa": true, "gfx_style": 0, "brightness": 1.0,
	"render_scale": 1, "view_dist": 1, "textures": 2, "effects_q": 1, "bloom": true, "motion_blur": false, "grass": true, "saturation": 1.0,
	# audio
	"vol_master": 0.9, "vol_music": 0.7, "vol_sfx": 0.9, "vol_ui": 0.8, "vol_voice": 0.8, "vol_mic": 0.7,
	"voice": false, "mic": false, "voice_mode": 0, "voice_channel": 0, "footsteps": true, "audio_q": 1, "mute_bg": true, "hit_sound": true,
	# controls
	"layout": 0, "fire_left": true, "sprint_lock": true, "gyro": 0, "vibration": true, "aim_assist": true, "auto_pickup": true, "peek": true,
	"fire_mode": 0, "peek_mode": 0, "scope_mode": 2, "joystick_fixed": false, "auto_door": true, "quick_heal": true, "crouch_mode": 0, "recoil_comp": true,
	# sensitivity (percent) — no scope, red dot, 2x, 4x, 8x
	"cam_sens": [100, 60, 40, 25, 15], "ads_sens": [100, 55, 35, 22, 12], "fire_sens": [100, 55, 35, 22, 12], "sens_preset": 1, "tpp_cam": 100,
	# gyroscope
	"gyro_sens": [300, 300, 250, 200, 120], "gyro_ads": [300, 300, 250, 200, 120], "gyro_inv_x": false, "gyro_inv_y": false, "gyro_level": 1, "gyro_smooth": 0.3,
	# vehicle
	"veh_control": 0, "veh_cam": 0, "veh_cam_sens": 100, "veh_auto_cam": true, "veh_horn": true, "veh_radio": true, "veh_lock_aim": false,
	# pickup
	"pick_ammo": 2, "pick_meds": 1, "pick_scopes": true, "pick_attach": true, "pick_throw": 1, "pick_armor": true, "pick_higher": true,
	# effects / hud
	"xhair_color": 0, "hit_color": 0, "hit_fx": 0, "dmg_numbers": true, "kill_feed": true, "minimap": 1, "hud_alpha": 1.0, "compass": true, "kill_msg": true,
	# social
	"friend_req": 0, "team_inv": 0, "online_status": 0, "show_country": true, "profile_vis": 0, "auto_voice": false, "chat_filter": true, "stranger_chat": true, "spectate": 1, "share_history": true, "nearby": true,
	# advanced
	"show_fps": false, "show_ping": true, "battery_saver": false, "region": 0, "net_mode": 0, "low_latency": true, "preload": true, "thermal": true, "crash_report": true, "fast_load": true, "frame_pacing": true,
	# ---- v0.4 settings (design pages) ----
	"shadow_q": 3, "light_q": 3, "water_q": 3, "fx_explosion": true, "fx_bullets": true, "fx_dust": true, "fx_weather": true,
	"ao": true, "ssr": false, "dof": false, "vol_fog": true, "dyn_shadow": 2, "aniso": 2,
	"sens_profile": 3, "cam5": [130, 125, 120, 110, 100], "ads5": [115, 120, 118, 105, 98], "scope6": [110, 115, 118, 122, 126, 128],
	"gyro_mode": 2, "gyro5": [300, 285, 270, 240, 220], "veh3": [100, 95, 110], "move3": [105, 110, 108],
	"sens_lock_zoom": true, "sens_smooth": true, "aim_correct": true, "sens_accel": false, "link_cam_ads": false,
	"ctl_layout": 0, "fire_mode2": 2, "auto_spray": true, "quick_ads": true, "auto_scope": true, "nade_mode": 1, "auto_switch": true,
	"ctl_persp": 1, "ctl_tpp": [120, 110, 115, 100, 80, 70], "ctl_fpp": [110, 100, 105, 95, 75, 65],
	"auto_run": true, "repeat_jump": true, "auto_climb": true, "quick_crouch": true, "hud_layout": {}, "hud_scale": 1.0, "hud_text": 1.0, "drive_steer": 0,
	"para_follow": true, "para_cam": 0, "para_auto_open": true, "para_sens": 100,
	"quick_chat": true, "quick_mark": true, "wheel_mode": 0, "voice_shortcut": true, "emote_wheel": true,
	"vib_strength": 0.7, "vib_fire": true, "vib_hit": true, "vib_explosion": true, "vib_vehicle": false, "vib_ui": false,
	"notif_all": true, "notif_friends": true, "notif_team": true, "notif_events": true, "notif_shop": false, "notif_mail": true, "notif_sound": true, "quiet_hours": false,
	"voice_lang": 0, "auto_q_done": false, "device_tier": -1, "dl_wifi_only": true, "dl_auto": true, "dl_bg": false,
}
const FPS_VALUES := [30, 40, 60, 90, 120]
## Visual styles (Graphics → colour filter): [saturation, contrast, tint, brightness]
## realistic, cinematic, bright, classic, cold, warm — applied to every screen.
const STYLE_GRADES := [
	[1.0, 1.0, Vector3(1, 1, 1), 1.0],
	[0.85, 1.12, Vector3(1.0, 0.96, 0.9), 0.97],
	[1.22, 1.0, Vector3(1.03, 1.03, 1.03), 1.1],
	[0.95, 0.94, Vector3(1.03, 1.0, 0.93), 1.0],
	[0.95, 1.04, Vector3(0.88, 0.97, 1.14), 1.0],
	[1.05, 1.02, Vector3(1.14, 1.0, 0.84), 1.0],
]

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
## 3D outfits = material variants of the operator rig. price: [currency, amount] or [] = free starter.
const OUTFITS3D := [
	{"id": "desert", "ar": "صحراء العمليات", "en": "Desert Ops", "rarity": 0, "amount": 0.0, "price": []},
	{"id": "blackops", "ar": "العمليات السوداء", "en": "Black Ops", "rarity": 1, "amount": 1.0, "c_dark": Color(0.015, 0.015, 0.018), "c_mid": Color(0.05, 0.05, 0.055), "c_light": Color(0.13, 0.13, 0.14), "c_accent": Color(0.95, 0.74, 0.15), "rough": 0.6, "price": []},
	{"id": "woodland", "ar": "الغابة", "en": "Woodland", "rarity": 1, "amount": 1.0, "c_dark": Color(0.03, 0.04, 0.025), "c_mid": Color(0.12, 0.15, 0.07), "c_light": Color(0.3, 0.32, 0.18), "c_accent": Color(0.45, 0.35, 0.15), "camo": 1.0, "camo_a": Color(0.06, 0.09, 0.04), "camo_b": Color(0.22, 0.17, 0.09), "price": []},
	{"id": "urban", "ar": "المدينة الرمادية", "en": "Urban Grey", "rarity": 1, "amount": 1.0, "c_dark": Color(0.04, 0.04, 0.045), "c_mid": Color(0.17, 0.17, 0.18), "c_light": Color(0.42, 0.42, 0.44), "c_accent": Color(0.9, 0.55, 0.1), "camo": 0.9, "camo_a": Color(0.1, 0.1, 0.11), "camo_b": Color(0.28, 0.28, 0.3), "price": []},
	{"id": "arctic", "ar": "القطب الشمالي", "en": "Arctic", "rarity": 1, "amount": 1.0, "c_dark": Color(0.12, 0.13, 0.15), "c_mid": Color(0.34, 0.36, 0.39), "c_light": Color(0.62, 0.64, 0.67), "c_accent": Color(0.2, 0.45, 0.8), "camo": 0.7, "camo_a": Color(0.42, 0.45, 0.5), "camo_b": Color(0.24, 0.26, 0.3), "price": []},
	{"id": "navy", "ar": "القوات البحرية", "en": "Navy Seal", "rarity": 1, "amount": 1.0, "c_dark": Color(0.01, 0.02, 0.04), "c_mid": Color(0.04, 0.07, 0.14), "c_light": Color(0.12, 0.17, 0.3), "c_accent": Color(0.85, 0.7, 0.2), "price": []},
	{"id": "crimson", "ar": "الأفعى القرمزية", "en": "Crimson Viper", "rarity": 2, "amount": 1.0, "c_dark": Color(0.02, 0.01, 0.01), "c_mid": Color(0.08, 0.02, 0.02), "c_light": Color(0.45, 0.04, 0.03), "c_accent": Color(1.0, 0.25, 0.05), "rough": 0.45, "metal": 0.3, "price": ["gems", 300]},
	{"id": "night", "ar": "صياد الليل", "en": "Night Stalker", "rarity": 2, "amount": 1.0, "c_dark": Color(0.0, 0.0, 0.0), "c_mid": Color(0.03, 0.035, 0.045), "c_light": Color(0.08, 0.1, 0.12), "c_accent": Color(1.0, 0.76, 0.1), "rough": 0.35, "metal": 0.45, "price": ["gems", 600]},
	{"id": "gold", "ar": "النخبة الذهبية", "en": "Golden Elite", "rarity": 3, "amount": 1.0, "c_dark": Color(0.04, 0.03, 0.01), "c_mid": Color(0.3, 0.2, 0.05), "c_light": Color(0.95, 0.72, 0.28), "c_accent": Color(0.08, 0.08, 0.08), "rough": 0.28, "metal": 0.85, "price": ["gems", 900]},
]
const VISORS := [
	{"id": "orange", "ar": "برتقالي تكتيكي", "en": "Tactical Orange", "col": Color(1.0, 0.45, 0.08), "price": []},
	{"id": "blue", "ar": "أزرق ليلي", "en": "Night Blue", "col": Color(0.15, 0.55, 1.0), "price": []},
	{"id": "green", "ar": "رؤية ليلية", "en": "Night Vision", "col": Color(0.2, 1.0, 0.35), "price": []},
	{"id": "mirror", "ar": "أسود عاكس", "en": "Black Mirror", "col": Color(0.12, 0.12, 0.14), "glow": 0.1, "price": []},
	{"id": "red", "ar": "أحمر قتالي", "en": "Combat Red", "col": Color(1.0, 0.08, 0.05), "price": ["coins", 2000]},
	{"id": "purple", "ar": "بنفسجي", "en": "Phantom", "col": Color(1.0, 0.79, 0.2), "price": ["coins", 3500]},
	{"id": "gold", "ar": "ذهبي", "en": "Gold", "col": Color(1.0, 0.78, 0.2), "glow": 0.9, "price": ["gems", 120]},
]
const ITEMS := {
	"crate": {"ar": "صندوق إمدادات", "en": "Supply crate", "icon": "bag", "desc_ar": "افتحه واحصل على مكافأة عشوائية", "desc_en": "Open it for a random reward", "price": ["coins", 600]},
	"rename": {"ar": "بطاقة تغيير الاسم", "en": "Rename card", "icon": "edit", "desc_ar": "غيّر اسم اللاعب مرة واحدة", "desc_en": "Change your player name once", "price": ["gems", 150]},
	"xp": {"ar": "بطاقة خبرة مضاعفة", "en": "Double XP card", "icon": "trophy", "desc_ar": "تضيف 500 نقطة خبرة", "desc_en": "Adds 500 XP", "price": ["coins", 900]},
}
const RARITY := [["عادي", "Common", Color(0.6, 0.62, 0.66)], ["نادر", "Rare", Color(0.3, 0.6, 1.0)], ["ملحمي", "Epic", Color(1.0, 0.8, 0.24)], ["أسطوري", "Legendary", Color(1.0, 0.7, 0.15)]]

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
	Registry.ensure()
	if not settings.get("auto_q_done", false):
		_auto_quality.call_deferred()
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
	bm.shader.code = "shader_type canvas_item;\nuniform sampler2D s : hint_screen_texture, filter_nearest;\nuniform float b = 1.0;\nuniform float sat = 1.0;\nuniform vec3 tint = vec3(1.0);\nuniform float con = 1.0;\nvoid fragment(){ vec3 c = texture(s, SCREEN_UV).rgb * b * tint; c = (c - 0.5) * con + 0.5; float l = dot(c, vec3(0.3, 0.59, 0.11)); COLOR = vec4(clamp(mix(vec3(l), c, sat), 0.0, 1.0), 1.0); }"
	_bright.material = bm
	bl.add_child(_bright)
	_toast_layer = CanvasLayer.new()
	_toast_layer.layer = 98
	add_child(_toast_layer)
	# FPS / ping overlay (Advanced → show FPS)
	var pl := CanvasLayer.new()
	pl.layer = 97
	add_child(pl)
	_perf = Label.new()
	_perf.position = Vector2(12, 6)
	_perf.add_theme_font_size_override("font_size", 18)
	_perf.add_theme_color_override("font_color", Color(0.5, 1, 0.55))
	_perf.add_theme_color_override("font_outline_color", Color.BLACK)
	_perf.add_theme_constant_override("outline_size", 4)
	_perf.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_perf.visible = false
	pl.add_child(_perf)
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
	if OS.get_cmdline_user_args().has("--preview"):
		profile = {"type": "guest", "id": "5419827630", "name": "صقر_العراق", "country": "IQ", "level": 72, "coins": 6320, "gems": 12450, "tickets": 0, "rank_pts": 5320, "tutorial_done": true, "lobby_3d": true, "look": {"gender": "m", "face": 0, "outfit3d": "blackops", "visor": "purple", "character": "wajih"}}
		_run_preview.call_deferred()
	if OS.get_cmdline_user_args().has("--battletest"):
		add_child(load("res://scripts/battle/battle_test.gd").new())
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

## Device tier 0 (low) .. 4 (ultra) from CPU cores, RAM and the GPU name.
func detect_device_tier() -> int:
	var cores := OS.get_processor_count()
	var gb := float(OS.get_memory_info().get("physical", 4e9)) / 1e9
	var gpu := RenderingServer.get_video_adapter_name().to_lower()
	var t := 1
	if cores >= 8 and gb >= 7.0:
		t = 3
	elif cores >= 8 and gb >= 5.0:
		t = 2
	elif gb < 3.0:
		t = 0
	for hi in ["adreno (tm) 7", "adreno (tm) 66", "adreno (tm) 69", "adreno (tm) 8", "immortalis", "mali-g71", "mali-g72", "xclipse", "apple"]:
		if gpu.contains(hi):
			t += 1
			break
	for lo in ["mali-g5", "mali-t", "mali-4", "powervr", "adreno (tm) 5", "adreno (tm) 4", "adreno (tm) 3", "llvmpipe"]:
		if gpu.contains(lo):
			t -= 1
			break
	if t >= 4 and gb < 10.0:
		t = 3
	return clampi(t, 0, 4)

func _auto_quality() -> void:
	var t := detect_device_tier()
	settings["device_tier"] = t
	settings["gfx_quality"] = t
	settings["fps"] = [1, 2, 2, 3, 3][t]
	settings["shadows"] = t >= 1
	settings["shadow_q"] = [0, 1, 2, 3, 3][t]
	settings["auto_q_done"] = true
	apply_settings()
	_save_settings()
	var names := [L("منخفض", "Low"), L("متوسط", "Medium"), L("عالي", "High"), L("عالي جداً", "Very high"), L("فائق", "Ultra")]
	print("[device] tier ", t, " gpu=", RenderingServer.get_video_adapter_name(), " cores=", OS.get_processor_count())
	await get_tree().create_timer(2.5).timeout
	toast(L("تم ضبط الرسومات تلقائياً حسب جهازك: ", "Graphics auto-set for your device: ") + names[t])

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
	Engine.max_fps = 30 if settings.battery_saver else FPS_VALUES[int(settings.fps)]
	if _perf:
		_perf.visible = settings.show_fps
	var lin := func(v: float) -> float: return linear_to_db(maxf(v, 0.0001))
	AudioServer.set_bus_volume_db(0, lin.call(settings.vol_master))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("Music"), lin.call(settings.vol_music))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("SFX"), lin.call(settings.vol_sfx))
	if _bright:
		var b: float = settings.brightness
		var g: Array = STYLE_GRADES[clampi(int(settings.gfx_style), 0, STYLE_GRADES.size() - 1)]
		var sat: float = settings.saturation * g[0]
		var m := _bright.material as ShaderMaterial
		m.set_shader_parameter("b", b * g[3])
		m.set_shader_parameter("sat", sat)
		m.set_shader_parameter("con", g[1])
		m.set_shader_parameter("tint", g[2])
		_bright.visible = absf(b * g[3] - 1.0) > 0.01 or absf(sat - 1.0) > 0.01 or absf(g[1] - 1.0) > 0.01 or g[2] != Vector3.ONE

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

func outfit3d(id: String) -> Dictionary:
	for o in OUTFITS3D:
		if o.id == id:
			return o
	return OUTFITS3D[0]

func visor(id: String) -> Dictionary:
	for v in VISORS:
		if v.id == id:
			return v
	return VISORS[0]

func item_name(d: Dictionary) -> String:
	return d.ar if lang == "ar" else d.en

## Inventory: owned outfits/visors and item counts. Free starter pack on first use.
func inv() -> Dictionary:
	if not profile.has("inv"):
		var outs := []
		for o in OUTFITS3D:
			if o.price.is_empty():
				outs.append(o.id)
		var vis := []
		for v in VISORS:
			if v.price.is_empty():
				vis.append(v.id)
		profile["inv"] = {"outfits": outs, "visors": vis, "items": {"crate": 3, "rename": 1, "xp": 1}}
		save()
	return profile["inv"]

func owns(kind: String, id: String) -> bool:
	return inv()[kind].has(id)

func look() -> Dictionary:
	var l: Dictionary = profile.get("look", {})
	if not l.has("outfit3d"):
		l["outfit3d"] = "blackops"
	if not l.has("visor"):
		l["visor"] = "orange"
	if not l.has("gender"):
		l["gender"] = "m"
	if not l.has("face"):
		l["face"] = 0
	profile["look"] = l
	return l

func equip(kind: String, id: String) -> void:
	look()[kind] = id
	save()

func balance(cur: String) -> int:
	return int(profile.get(cur, 0))

## Spend currency; returns false if not enough.
func spend(price: Array) -> bool:
	if price.is_empty():
		return true
	var cur: String = price[0]
	if balance(cur) < int(price[1]):
		return false
	profile[cur] = balance(cur) - int(price[1])
	save()
	return true

func add_xp(n: int) -> void:
	var xp := int(profile.get("xp", 0)) + n
	var lvl := int(profile.get("level", 1))
	while xp >= 1000:
		xp -= 1000
		lvl += 1
	profile["xp"] = xp
	profile["level"] = lvl
	save()

func logout() -> void:
	profile = {}
	_save_settings()
	goto("res://scenes/Login.tscn")

func login_guest() -> Dictionary:
	if profile.get("type", "") != "guest":
		profile = {"type": "guest", "id": "%d%09d" % [randi_range(1, 9), randi() % 1000000000], "created": Time.get_unix_time_from_system()}
	_save_settings()
	return profile

# ---------- automated screenshots (development only: run with `-- --shots <dir>`) ----------
func _shot(dir: String, name: String) -> void:
	await RenderingServer.frame_post_draw
	get_viewport().get_texture().get_image().save_png(dir.path_join(name + ".png"))
	print("shot ", name)

## Design preview of the v0.10 flow (development only: `-- --preview <dir>`).
func _run_preview() -> void:
	var args := OS.get_cmdline_user_args()
	var dir: String = args[args.find("--preview") + 1]
	profile = {"type": "guest", "id": "5419827630", "name": "صقر_العراق", "country": "IQ", "level": 72, "coins": 6320, "gems": 12450, "tickets": 0, "rank_pts": 5320, "tutorial_done": true, "lobby_3d": true, "look": {"gender": "m", "face": 0, "outfit3d": "blackops", "visor": "purple", "character": "wajih"}}
	settings["region"] = 0
	await get_tree().create_timer(1.3).timeout
	await _shot(dir, "01_update_check")
	await get_tree().create_timer(2.6).timeout
	await _shot(dir, "02_verify_files")
	await get_tree().create_timer(3.4).timeout
	await _shot(dir, "03_loading")
	await get_tree().create_timer(3.5).timeout
	await _shot(dir, "04_welcome_back")
	get_tree().current_scene.start()
	await get_tree().create_timer(5.0).timeout
	await _shot(dir, "05_lobby")
	var lobby := get_tree().current_scene
	lobby.social.open_servers()
	await get_tree().create_timer(1.8).timeout
	await _shot(dir, "06_servers")
	for c in lobby.hud.get_children():
		if c is Control and c.get_child_count() > 0 and c.get_child(0) is ColorRect and c != lobby.hud.get_child(0):
			pass
	lobby.hud.get_child(lobby.hud.get_child_count() - 1).queue_free()
	await get_tree().create_timer(0.3).timeout
	lobby.social.open_chat()
	await get_tree().create_timer(1.0).timeout
	await _shot(dir, "07_chat")
	lobby.social.chat_panel.queue_free()
	await get_tree().create_timer(0.3).timeout
	lobby.social.open_invite()
	await get_tree().create_timer(0.8).timeout
	await _shot(dir, "08_invite")
	lobby.hud.get_child(lobby.hud.get_child_count() - 1).queue_free()
	lobby.social.invite(lobby.social._player(3))
	lobby.social.invite(lobby.social._player(8))
	await get_tree().create_timer(2.6).timeout
	await _shot(dir, "09_squad")
	lobby.social.open_player(lobby.social._player(8))
	await get_tree().create_timer(0.8).timeout
	await _shot(dir, "10_player_card")
	lobby.hud.get_child(lobby.hud.get_child_count() - 1).queue_free()
	lobby.social.open_characters()
	await get_tree().create_timer(0.8).timeout
	await _shot(dir, "11_characters")
	lobby.hud.get_child(lobby.hud.get_child_count() - 1).queue_free()
	look()["character"] = "noor"
	look()["gender"] = "f"
	lobby.refresh_look()
	await get_tree().create_timer(2.5).timeout
	await _shot(dir, "12_lobby_noor")
	lobby.open_settings(1, false)
	await get_tree().create_timer(1.0).timeout
	await _shot(dir, "13_settings")
	get_tree().quit()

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

func _process(d: float) -> void:
	if _perf and _perf.visible:
		_perf_t -= d
		if _perf_t <= 0.0:
			_perf_t = 0.5
			var txt := "FPS %d" % Engine.get_frames_per_second()
			if settings.show_ping:
				txt += "   ·   %d ms" % randi_range(38, 62)
			_perf.text = txt
