extends ScreenBase
## Screen 1 — key art + loading + "اضغط للبدء" (tap to start).

const NEXT := "res://scenes/Login.tscn"
const BAR := Rect2(598, 710, 474, 74)      # measured from the design

var _ready_to_start := false
var _started := false
var bar: Control
var press: Label
var load_box: Control
var load_fill: TextureRect
var load_lbl: Label
var _t0 := 0.0

func _ready() -> void:
	setup(load("res://assets/ui/splash_bg.png"))
	ken_burns(1.06, 22.0)
	UI.fog(stage, Rect2(0, 470, 1672, 471), 0.32)
	UI.embers(stage, Rect2(0, 640, 1672, 300), 90)
	UI.shine(stage, Rect2(520, 440, 690, 175), 4.0)
	_build_loading()
	_build_bar()
	version_label()
	Game.start_music()
	_t0 = Time.get_ticks_msec() / 1000.0
	ResourceLoader.load_threaded_request(NEXT)

func _build_loading() -> void:
	load_box = Control.new()
	load_box.position = Vector2(BAR.position.x, BAR.position.y + 14)
	load_box.size = Vector2(BAR.size.x, 50)
	load_box.mouse_filter = Control.MOUSE_FILTER_IGNORE
	stage.add_child(load_box)
	load_lbl = UI.fill_label(UI.label(Game.t("loading") + " 0%", 20, 600, Color(1, 1, 1, 0.9)), Rect2(0, 0, BAR.size.x, 30))
	load_box.add_child(load_lbl)
	UI.grad_rect(load_box, Rect2(20, 36, BAR.size.x - 40, 3), [Color(1, 1, 1, 0.0), Color(1, 1, 1, 0.18), Color(1, 1, 1, 0.0)], [0.0, 0.5, 1.0])
	load_fill = UI.grad_rect(load_box, Rect2(20, 36, 0, 3), [Color(0.75, 0.08, 0.06, 0.6), Color(1, 0.75, 0.65, 1)], [0.0, 1.0])

func _build_bar() -> void:
	bar = Control.new()
	bar.position = BAR.position
	bar.size = BAR.size
	bar.pivot_offset = BAR.size / 2
	bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bar.modulate.a = 0.0
	stage.add_child(bar)
	var w := BAR.size.x
	var h := BAR.size.y
	# smoked-glass body, fading at the ends
	UI.grad_rect(bar, Rect2(0, 2, w, h - 4), [Color(0.04, 0.04, 0.06, 0.0), Color(0.05, 0.05, 0.08, 0.72), Color(0.05, 0.05, 0.08, 0.72), Color(0.04, 0.04, 0.06, 0.0)], [0.0, 0.18, 0.82, 1.0])
	UI.grad_rect(bar, Rect2(0, 2, w, h - 4), [Color(0.6, 0.05, 0.05, 0.12), Color(0, 0, 0, 0), Color(0.6, 0.05, 0.05, 0.12)], [0.0, 0.5, 1.0], true)
	# glowing red edge lines (top & bottom)
	var line_cols := [Color(0.8, 0.05, 0.05, 0.0), Color(0.85, 0.08, 0.06, 1.0), Color(1.0, 0.85, 0.8, 1.0), Color(0.85, 0.08, 0.06, 1.0), Color(0.8, 0.05, 0.05, 0.0)]
	var line_off := [0.0, 0.25, 0.5, 0.75, 1.0]
	for y in [0.0, h - 2.0]:
		var glow := UI.grad_rect(bar, Rect2(0, y - 4, w, 10), line_cols, line_off)
		glow.modulate.a = 0.28
		UI.grad_rect(bar, Rect2(0, y, w, 2), line_cols, line_off)
	# travelling sparks along the lines
	for i in 2:
		var s := TextureRect.new()
		s.texture = UI.soft_dot()
		s.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		s.size = Vector2(70, 12)
		s.modulate = Color(1, 0.8, 0.7, 0.9)
		s.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var m := CanvasItemMaterial.new()
		m.blend_mode = CanvasItemMaterial.BLEND_MODE_ADD
		s.material = m
		var y := -5.0 if i == 0 else h - 7.0
		var from := Vector2(40, y) if i == 0 else Vector2(w - 110, y)
		var to := Vector2(w - 110, y) if i == 0 else Vector2(40, y)
		s.position = from
		bar.add_child(s)
		var tw := s.create_tween().set_loops()
		tw.tween_property(s, "position", to, 2.6).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
		tw.tween_property(s, "position", from, 2.6).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	press = UI.fill_label(UI.label(Game.t("press_start"), 36, 800), Rect2(0, -3, w, h))
	bar.add_child(press)

func _process(_d: float) -> void:
	if _ready_to_start or load_box == null:
		return
	var prog := []
	var st := ResourceLoader.load_threaded_get_status(NEXT, prog)
	var real: float = 1.0 if st == ResourceLoader.THREAD_LOAD_LOADED else (prog[0] if prog.size() > 0 else 0.0)
	var elapsed := Time.get_ticks_msec() / 1000.0 - _t0
	var shown: float = min(real, elapsed / 2.8)       # never faster than 2.8 s, never ahead of real loading
	load_fill.size.x = (BAR.size.x - 40) * shown
	load_lbl.text = "%s %d%%" % [Game.t("loading"), int(shown * 100)]
	if shown >= 1.0:
		_show_press()

func _show_press() -> void:
	_ready_to_start = true
	var tw := create_tween()
	tw.tween_property(load_box, "modulate:a", 0.0, 0.35)
	bar.scale = Vector2(0.65, 1.0)
	tw.parallel().tween_property(bar, "modulate:a", 1.0, 0.5).set_delay(0.2)
	tw.parallel().tween_property(bar, "scale", Vector2.ONE, 0.6).set_delay(0.2).set_trans(Tween.TRANS_EXPO).set_ease(Tween.EASE_OUT)
	var pulse := press.create_tween().set_loops()
	pulse.tween_property(press, "modulate:a", 0.5, 0.75).set_trans(Tween.TRANS_SINE)
	pulse.tween_property(press, "modulate:a", 1.0, 0.75).set_trans(Tween.TRANS_SINE)

func _input(e: InputEvent) -> void:
	if (e is InputEventMouseButton and e.pressed) or (e is InputEventScreenTouch and e.pressed):
		start()

func start() -> void:
	if not _ready_to_start or _started:
		return
	_started = true
	Game.play("start", -2.0)
	var flash := ColorRect.new()
	flash.color = Color(1, 0.92, 0.85, 0.55)
	flash.set_anchors_preset(Control.PRESET_FULL_RECT)
	flash.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud.add_child(flash)
	var tw := create_tween()
	tw.tween_property(flash, "color:a", 0.0, 0.5)
	tw.parallel().tween_property(bar, "scale", Vector2(1.08, 1.08), 0.12)
	tw.parallel().tween_property(bg, "scale", bg.scale * 1.04, 0.9).set_trans(Tween.TRANS_EXPO).set_ease(Tween.EASE_OUT)
	await get_tree().create_timer(0.35).timeout
	Game.goto(NEXT, 0.7)
