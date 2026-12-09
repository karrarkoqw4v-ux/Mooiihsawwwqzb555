extends Control
## Weapons / vehicles catalogue with picture and stat bars.

var kind := "weapons"
var items: Array = []
var sel := 0
var pic: TextureRect
var title: Label
var sub: Label
var stats_box: VBoxContainer
var list_btns: Array[Button] = []

func _data() -> Array:
	if kind == "weapons":
		# name ar, name en, image, type ar, type en, ammo, [damage, range, rate, stability]
		return [
			["بندقية هجومية AR-7", "AR-7 Assault Rifle", "wpn_1_assault_rifle", "بندقية هجومية", "Assault rifle", "5.56mm", [44, 62, 70, 58]],
			["رشاش صغير VX-9", "VX-9 SMG", "wpn_2_smg", "رشاش صغير", "SMG", "9mm", [33, 32, 90, 74]],
			["قناصة HAWK-300", "HAWK-300 Sniper", "wpn_3_sniper", "قناصة", "Sniper rifle", ".300", [96, 95, 12, 40]],
			["شوزن BREACH-12", "BREACH-12 Shotgun", "wpn_4_shotgun", "بندقية خرطوش", "Shotgun", "12 Gauge", [92, 14, 20, 35]],
			["مسدس P-19", "P-19 Pistol", "wpn_5_pistol", "مسدس", "Pistol", "9mm", [30, 22, 55, 68]],
			["رشاش ثقيل M-240X", "M-240X LMG", "wpn_6_lmg", "رشاش خفيف", "Light machine gun", "7.62mm", [52, 70, 80, 30]],
			["قاذف وقنابل", "Launcher & grenades", "wpn_7_launcher_grenades", "متفجرات", "Explosives", "Rocket / Frag / Smoke", [100, 50, 5, 45]],
		]
	return [
		["باجي صحراوي", "Desert Buggy", "veh_1_buggy", "مقعدين", "2 seats", "", [88, 20, 2, 85]],
		["جيب عسكري", "Military Jeep", "veh_2_jeep", "4 مقاعد", "4 seats", "", [70, 50, 4, 62]],
		["مدرّعة 8×8", "8×8 APC", "veh_3_apc", "4 مقاعد + رشاش", "4 seats + turret", "", [45, 95, 4, 40]],
		["دراجة نارية", "Dirt Bike", "veh_4_motorbike", "مقعدين", "2 seats", "", [96, 8, 2, 90]],
	]

func _stat_names() -> Array:
	if kind == "weapons":
		return [Game.L("الضرر", "Damage"), Game.L("المدى", "Range"), Game.L("سرعة الإطلاق", "Fire rate"), Game.L("الثبات", "Stability")]
	return [Game.L("السرعة", "Speed"), Game.L("التدريع", "Armor"), Game.L("المقاعد", "Seats"), Game.L("التحكم", "Handling")]

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	items = _data()
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.75)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(dim)
	var W := 1460.0
	var H := 820.0
	var p := UI.glass(self, Color(0.04, 0.05, 0.065, 0.98), Color(1, 1, 1, 0.12), 10)
	UI.at(p, 0.5, 0.5, -W / 2, -H / 2, W, H)
	UI.accent(p, Rect2(0, 0, W, 3))
	p.add_child(UI.icon("res://assets/icons/%s.svg" % ("rifle" if kind == "weapons" else "car"), Rect2(26, 22, 40, 40), UI.RED_HI))
	UI.text_at(p, Game.L("الأسلحة", "WEAPONS") if kind == "weapons" else Game.L("السيارات", "VEHICLES"), 30, Vector2(80, 14), 900)
	var x := UI.btn(p, "", Vector2(54, 54), "dark", "res://assets/icons/close.svg")
	x.position = Vector2(W - 70, 14)
	(x.get_node("Icon") as TextureRect).size = Vector2(24, 24)
	(x.get_node("Icon") as TextureRect).position = Vector2(15, 15)
	x.pressed.connect(queue_free)
	x.set_meta("demo", "gallery_close")
	for i in items.size():
		var b := UI.btn(p, items[i][0] if Game.lang == "ar" else items[i][1], Vector2(330, 80), "dark", "", 20)
		b.position = Vector2(20, 92 + i * 90)
		b.pressed.connect(select.bind(i))
		b.set_meta("demo", "item_%d" % i)
		list_btns.append(b)
	var frame := UI.glass(p, Color(0, 0, 0, 1), Color(1, 1, 1, 0.1), 6)
	frame.position = Vector2(370, 92)
	frame.size = Vector2(700, 470)
	pic = UI.picture(frame, null, Rect2(2, 2, 696, 466))
	title = UI.label("", 32, 900)
	title.position = Vector2(370, 576)
	title.size = Vector2(700, 50)
	p.add_child(title)
	sub = UI.label("", 20, 700, Color(1, 0.75, 0.6))
	sub.position = Vector2(370, 624)
	sub.size = Vector2(700, 34)
	p.add_child(sub)
	stats_box = VBoxContainer.new()
	stats_box.position = Vector2(1100, 100)
	stats_box.size = Vector2(330, 460)
	stats_box.add_theme_constant_override("separation", 18)
	p.add_child(stats_box)
	select(0)

func select(i: int) -> void:
	sel = i
	var it: Array = items[i]
	for j in list_btns.size():
		var on := j == i
		UI.style_button(list_btns[j], UI.sb(Color(0.11, 0.72, 0.66, 0.95) if on else Color(1, 1, 1, 0.04), Color(0.4, 1.0, 0.94, 0.8) if on else Color(1, 1, 1, 0.06), 1, 6))
	pic.texture = load("res://assets/gallery/%s.jpg" % it[2])
	pic.modulate.a = 0
	pic.create_tween().tween_property(pic, "modulate:a", 1.0, 0.25)
	title.text = it[0] if Game.lang == "ar" else it[1]
	sub.text = (it[3] if Game.lang == "ar" else it[4]) + ("   ·   " + Game.L("الذخيرة: ", "Ammo: ") + it[5] if it[5] != "" else "")
	for c in stats_box.get_children():
		c.queue_free()
	var names := _stat_names()
	for k in 4:
		var v: int = it[6][k]
		var row := Control.new()
		row.custom_minimum_size = Vector2(330, 64)
		stats_box.add_child(row)
		UI.text_at(row, names[k], 20, Vector2(0, 0), 700, Color(1, 1, 1, 0.75))
		var shown := str(v) if not (kind == "vehicles" and k == 2) else str(v)
		var val := UI.label(shown, 20, 900)
		val.position = Vector2(250, 0)
		val.size = Vector2(80, 30)
		val.horizontal_alignment = HORIZONTAL_ALIGNMENT_RIGHT
		row.add_child(val)
		UI.glass(row, Color(1, 1, 1, 0.1), Color.TRANSPARENT, 3).position = Vector2(0, 38)
		var bgb: Panel = row.get_child(row.get_child_count() - 1)
		bgb.size = Vector2(330, 10)
		bgb.mouse_filter = Control.MOUSE_FILTER_IGNORE
		var frac := float(v) / (4.0 if kind == "vehicles" and k == 2 else 100.0)
		var fill := UI.grad_rect(row, Rect2(0, 38, 0, 10), [UI.RED, UI.RED_HI], [0.0, 1.0])
		fill.create_tween().tween_property(fill, "size:x", 330.0 * frac, 0.5).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
