extends Control
## First-time lobby tutorial: dims the screen, cuts a highlighted hole around
## each element, points at it and explains it. "Next" / "Skip".

var lobby: Node
var step := 0
var steps: Array = []
var dims: Array[ColorRect] = []
var ring: Panel
var arrow: TextureRect
var bubble: Panel
var b_title: Label
var b_text: Label
var b_count: Label
var next_btn: Button
var _arrow_tw: Tween

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	var n := str(Game.profile.get("name", ""))
	steps = [
		["", Game.L("أهلاً بك يا %s!" % n, "Welcome, %s!" % n), Game.L("هذا اللوبي — مركز قيادتك. خلّينا نعرّفك على كل شيء خطوة بخطوة.", "This is the lobby — your command center. Let's walk through everything step by step.")],
		["profile", Game.L("ملفك الشخصي", "Your profile"), Game.L("صورتك واسمك ومستواك ورقم حسابك. اضغط عليه لعرض معلوماتك.", "Your picture, name, level and ID. Tap it to see your info.")],
		["currency", Game.L("العملات", "Currency"), Game.L("CP والجواهر والتذاكر — تستخدمها بالمتجر.", "CP, gems and tickets — spend them in the shop.")],
		["settings", Game.L("الإعدادات", "Settings"), Game.L("الرسومات، التحكم، الحساسية، الصوت، الحساب وربطه وغيرها.", "Graphics, controls, sensitivity, audio, account linking and more.")],
		["left_menu", Game.L("الأحداث والمتجر", "Events & shop"), Game.L("الخط الملكي، طريق المعركة، الفعاليات، المتجر، وصناديق الحظ.", "Royal Line, Battle Road, events, the shop and lucky crates.")],
		["map", Game.L("الطور والخريطة", "Mode & map"), Game.L("اضغط لاختيار الخريطة وطور اللعب: فردي، ثنائي، أو فريق.", "Tap to pick the map and mode: Solo, Duo or Squad.")],
		["ranked", Game.L("الطور المصنف", "Ranked"), Game.L("رتبتك ونقاطك — اربح لترتقي للكونكر.", "Your tier and points — win to climb to Conqueror.")],
		["hero_mode", Game.L("شخصيتك", "Your operator"), Game.L("بدّل بين الشكل الواقعي والشخصية ثلاثية الأبعاد التي تلبس أزياءك.", "Switch between the realistic look and the live 3D operator wearing your outfits.")],
		["bottom", Game.L("الأقسام", "Sections"), Game.L("المخزون، التحالف، المهام، الرتب، والمزيد (الشخصية، الأسلحة، المركبات).", "Inventory, alliance, missions, ranks and more (character, weapons, vehicles).")],
		["start", Game.L("ابدأ المعركة!", "Start the battle!"), Game.L("اختر المنظور واضغط «بدء» للبحث عن مباراة.", "Choose the perspective and tap START to find a match.")],
	]
	for i in 4:
		var d := ColorRect.new()
		d.color = Color(0, 0, 0, 0.72)
		d.mouse_filter = Control.MOUSE_FILTER_STOP
		add_child(d)
		dims.append(d)
	ring = Panel.new()
	ring.add_theme_stylebox_override("panel", UI.sb(Color(1, 1, 1, 0.0), UI.RED_HI, 3, 8, Color(0.17, 1.0, 0.92, 0.6), 14))
	ring.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(ring)
	var rt := ring.create_tween().set_loops()
	rt.tween_property(ring, "modulate:a", 0.45, 0.6).set_trans(Tween.TRANS_SINE)
	rt.tween_property(ring, "modulate:a", 1.0, 0.6).set_trans(Tween.TRANS_SINE)
	arrow = UI.icon("res://assets/icons/arrow_r.svg", Rect2(0, 0, 54, 54), UI.RED_HI)
	arrow.pivot_offset = Vector2(27, 27)
	add_child(arrow)
	bubble = UI.glass(self, Color(0.05, 0.06, 0.08, 0.97), Color(0.4, 1.0, 0.94, 0.6), 10)
	bubble.size = Vector2(560, 250)
	UI.accent(bubble, Rect2(0, 0, 560, 3))
	b_title = UI.label("", 27, 900, UI.RED_HI)
	b_title.position = Vector2(26, 16)
	b_title.size = Vector2(420, 44)
	bubble.add_child(b_title)
	b_count = UI.label("", 18, 700, Color(1, 1, 1, 0.5))
	b_count.position = Vector2(440, 22)
	b_count.size = Vector2(96, 30)
	b_count.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
	bubble.add_child(b_count)
	b_text = UI.label("", 21, 600, Color(1, 1, 1, 0.92))
	b_text.position = Vector2(26, 64)
	b_text.size = Vector2(508, 100)
	b_text.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	bubble.add_child(b_text)
	var skip := UI.btn(bubble, Game.L("تخطي", "Skip"), Vector2(150, 54), "dark", "", 20)
	skip.position = Vector2(26, 176)
	skip.pressed.connect(finish)
	skip.set_meta("demo", "tut_skip")
	next_btn = UI.btn(bubble, Game.L("التالي", "Next"), Vector2(220, 54), "primary", "", 22)
	next_btn.position = Vector2(314, 176)
	next_btn.pressed.connect(func(): show_step(step + 1))
	next_btn.set_meta("demo", "tut_next")
	modulate.a = 0
	create_tween().tween_property(self, "modulate:a", 1.0, 0.3)
	resized.connect(func(): show_step(step, false))
	show_step.call_deferred(0)

func show_step(i: int, anim := true) -> void:
	if i >= steps.size():
		finish()
		return
	step = i
	var s: Array = steps[i]
	b_title.text = s[1]
	b_text.text = s[2]
	b_count.text = "%d/%d" % [i + 1, steps.size()]
	UI.btn_text(next_btn, Game.L("فهمت، يلا!", "Got it!") if i == steps.size() - 1 else Game.L("التالي", "Next"))
	var hole := Rect2(size / 2, Vector2.ZERO)
	var target: Control = lobby.targets.get(s[0]) if s[0] != "" else null
	if target:
		hole = target.get_global_rect()
		hole.position -= get_global_rect().position
		hole = hole.grow(10)
	# four dims around the hole
	var W := size.x
	var H := size.y
	var rects := [Rect2(0, 0, W, hole.position.y), Rect2(0, hole.end.y, W, H - hole.end.y),
		Rect2(0, hole.position.y, hole.position.x, hole.size.y), Rect2(hole.end.x, hole.position.y, W - hole.end.x, hole.size.y)]
	for k in 4:
		dims[k].position = rects[k].position
		dims[k].size = rects[k].size.max(Vector2.ZERO)
	ring.visible = target != null
	arrow.visible = target != null
	ring.position = hole.position
	ring.size = hole.size
	# bubble placement
	var bp: Vector2
	var dir := Vector2.ZERO
	if target == null:
		bp = (size - bubble.size) / 2
	elif hole.size.x > W * 0.45:
		bp = Vector2(hole.get_center().x - bubble.size.x / 2, hole.position.y - bubble.size.y - 80)
		dir = Vector2.DOWN
	elif hole.get_center().x < W / 2:
		bp = Vector2(hole.end.x + 80, hole.get_center().y - bubble.size.y / 2)
		dir = Vector2.LEFT
	else:
		bp = Vector2(hole.position.x - bubble.size.x - 80, hole.get_center().y - bubble.size.y / 2)
		dir = Vector2.RIGHT
	bp.x = clampf(bp.x, 20, W - bubble.size.x - 20)
	bp.y = clampf(bp.y, 20, H - bubble.size.y - 20)
	if anim:
		bubble.modulate.a = 0
		bubble.position = bp + Vector2(0, 14)
		var tw := bubble.create_tween()
		tw.tween_property(bubble, "position", bp, 0.3).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
		tw.parallel().tween_property(bubble, "modulate:a", 1.0, 0.25)
		Game.play("click", -10.0, 1.3)
	else:
		bubble.position = bp
	# arrow pointing at the hole, bouncing
	if _arrow_tw:
		_arrow_tw.kill()
	if target:
		var tip := Vector2(hole.position.x - 8, hole.get_center().y)
		if dir == Vector2.DOWN:
			tip = Vector2(hole.get_center().x, hole.position.y - 8)
		elif dir == Vector2.LEFT:
			tip = Vector2(hole.end.x + 8, hole.get_center().y)
		var away := -dir
		var base_pos := tip + away * 34 - arrow.size / 2
		arrow.rotation = (-away).angle()
		arrow.position = base_pos
		_arrow_tw = arrow.create_tween().set_loops()
		_arrow_tw.tween_property(arrow, "position", base_pos + away * 16, 0.45).set_trans(Tween.TRANS_SINE)
		_arrow_tw.tween_property(arrow, "position", base_pos, 0.45).set_trans(Tween.TRANS_SINE)

func finish() -> void:
	Game.profile["tutorial_done"] = true
	Game.save()
	var tw := create_tween()
	tw.tween_property(self, "modulate:a", 0.0, 0.25)
	tw.tween_callback(queue_free)
	if step >= steps.size() - 1:
		Game.toast(Game.L("أنت جاهز يا بطل!", "You're ready, soldier!"))
