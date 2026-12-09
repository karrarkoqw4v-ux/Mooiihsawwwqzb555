extends Control
## Inventory ("inv") and Shop ("shop") — full-screen page with a live 3D preview.
## Outfits & visors are previewed on the operator before equipping/buying.
## Items: supply crate (random reward), rename card, double-XP card.

const CharView := preload("res://scripts/char_view.gd")

var mode := "inv"
var start_tab := 0
var lobby: Node
var tab := 0
var sel_id := ""
var W := 1672.0
var H := 941.0
var view: SubViewportContainer
var grid: GridContainer
var tab_btns: Array[Button] = []
var sel_name: Label
var sel_rarity: Label
var sel_desc: Label
var action: Button
var coins_lbl: Label
var gems_lbl: Label

class Swatch extends Control:
	var kind := "outfits"
	var d := {}
	func _draw() -> void:
		var r := Rect2(Vector2.ZERO, size)
		if kind == "outfits":
			var o: Dictionary = d
			var a: Color = o.get("c_light", Color(0.78, 0.68, 0.5))
			var m: Color = o.get("c_mid", Color(0.45, 0.42, 0.3))
			var k: Color = o.get("c_dark", Color(0.12, 0.12, 0.1))
			if o.get("amount", 1.0) == 0.0:
				a = Color(0.82, 0.72, 0.58); m = Color(0.36, 0.38, 0.28); k = Color(0.15, 0.15, 0.13)
			draw_rect(r, k)
			var pts := PackedVector2Array([Vector2(0, size.y * 0.25), Vector2(size.x * 0.75, size.y), Vector2(0, size.y)])
			draw_colored_polygon(pts, m)
			draw_colored_polygon(PackedVector2Array([Vector2(size.x * 0.25, 0), Vector2(size.x, 0), Vector2(size.x, size.y * 0.75)]), a)
			if o.get("camo", 0.0) > 0.0:
				var rng := RandomNumberGenerator.new()
				rng.seed = hash(o.id)
				for i in 14:
					draw_circle(Vector2(rng.randf() * size.x, rng.randf() * size.y), rng.randf_range(6, 16), o.camo_a if i % 2 == 0 else o.camo_b)
			draw_line(Vector2(0, size.y * 0.55), Vector2(size.x, size.y * 0.55), o.get("c_accent", Color(0.11, 0.8, 0.73)), 4.0)
		elif kind == "visors":
			draw_rect(r, Color(0.05, 0.05, 0.06))
			var c: Color = d.col
			for i in 6:
				draw_circle(size / 2, size.x * (0.42 - i * 0.04), Color(c.r, c.g, c.b, 0.12 + i * 0.05))
			draw_circle(size / 2, size.x * 0.18, c.lightened(0.3))

func _ready() -> void:
	set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	W = get_parent_area_size().x
	H = get_parent_area_size().y
	mouse_filter = Control.MOUSE_FILTER_STOP
	var bgart := TextureRect.new()
	bgart.texture = load("res://assets/lobby/hangar.png")
	bgart.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	bgart.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	bgart.set_anchors_preset(Control.PRESET_FULL_RECT)
	bgart.modulate = Color(0.35, 0.35, 0.4)
	bgart.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(bgart)
	_top()
	# live 3D preview
	view = CharView.new()
	view.position = Vector2(20, 70)
	view.size = Vector2(minf(W * 0.34, 560), H - 210)
	add_child(view)
	view.apply_look.call_deferred(Game.look())
	var info := UI.glass(self, Color(0, 0, 0, 0.55), Color(1, 1, 1, 0.08), 6)
	info.position = Vector2(30, H - 140)
	info.size = Vector2(view.size.x - 20, 120)
	sel_name = UI.label("", 26, 900)
	sel_name.position = Vector2(18, 8)
	sel_name.size = Vector2(info.size.x - 36, 40)
	info.add_child(sel_name)
	sel_rarity = UI.label("", 18, 800)
	sel_rarity.position = Vector2(18, 48)
	info.add_child(sel_rarity)
	sel_desc = UI.label("", 17, 600, Color(1, 1, 1, 0.6))
	sel_desc.position = Vector2(18, 76)
	sel_desc.size = Vector2(info.size.x - 36, 30)
	info.add_child(sel_desc)
	var hint := UI.label(Game.L("اسحب لتدوير الشخصية", "Drag to rotate"), 16, 600, Color(1, 1, 1, 0.45))
	hint.position = Vector2(30, 80)
	add_child(hint)
	# right side
	var rx := view.size.x + 50
	var names := [Game.L("الأزياء", "Outfits"), Game.L("الأقنعة", "Visors"), Game.L("العناصر", "Items")]
	for i in 3:
		var b := UI.btn(self, names[i], Vector2(200, 56), "dark", "", 21)
		b.position = Vector2(rx + i * 210, 96)
		b.pressed.connect(show_tab.bind(i))
		b.set_meta("demo", "ltab_%d" % i)
		tab_btns.append(b)
	var sc := ScrollContainer.new()
	sc.position = Vector2(rx, 166)
	sc.size = Vector2(W - rx - 24, H - 280)
	sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	add_child(sc)
	grid = GridContainer.new()
	grid.columns = maxi(3, int((W - rx - 24) / 214))
	grid.add_theme_constant_override("h_separation", 12)
	grid.add_theme_constant_override("v_separation", 12)
	sc.add_child(grid)
	action = UI.btn(self, "", Vector2(380, 72), "primary", "", 24)
	action.position = Vector2(W - 404, H - 96)
	action.pressed.connect(_on_action)
	action.set_meta("demo", "locker_action")
	show_tab(start_tab)
	modulate.a = 0
	create_tween().tween_property(self, "modulate:a", 1.0, 0.25)
	Game.play("whoosh", -8.0, 1.2)

func _top() -> void:
	var top := UI.glass(self, Color(0, 0, 0, 0.6), Color.TRANSPARENT, 0)
	top.position = Vector2.ZERO
	top.size = Vector2(W, 64)
	UI.grad_rect(self, Rect2(0, 62, W, 2), [Color(0.17, 1.0, 0.92, 0), Color(0.17, 1.0, 0.92, 0.8), Color(0.17, 1.0, 0.92, 0)], [0.0, 0.5, 1.0])
	var back := UI.btn(self, Game.t("back"), Vector2(140, 48), "glass", "res://assets/icons/arrow_l.svg", 19)
	back.position = Vector2(16, 8)
	back.pressed.connect(close)
	back.set_meta("demo", "locker_close")
	var t := UI.fill_label(UI.label(Game.L("المخزن", "INVENTORY") if mode == "inv" else Game.L("المتجر", "SHOP"), 32, 900), Rect2(W / 2 - 200, 4, 400, 56))
	add_child(t)
	for i in 2:
		var p := UI.glass(self, Color(0.03, 0.04, 0.05, 0.85), Color(1, 1, 1, 0.12), 6)
		p.position = Vector2(W - 420 + i * 206, 10)
		p.size = Vector2(196, 46)
		p.add_child(UI.icon("res://assets/icons/%s.svg" % ["coin", "gem"][i], Rect2(10, 8, 30, 30)))
		var l := UI.label("", 21, 800)
		l.position = Vector2(48, 4)
		l.size = Vector2(140, 38)
		p.add_child(l)
		if i == 0:
			coins_lbl = l
		else:
			gems_lbl = l
	_money()

func _money() -> void:
	coins_lbl.text = str(Game.balance("coins"))
	gems_lbl.text = str(Game.balance("gems"))

func close() -> void:
	if lobby:
		lobby.refresh_look()
	var tw := create_tween()
	tw.tween_property(self, "modulate:a", 0.0, 0.18)
	tw.tween_callback(queue_free)

# ---------------- list ----------------
func _entries() -> Array:
	var out := []
	var kinds := ["outfits", "visors", "items"]
	var kind: String = kinds[tab]
	if kind == "items":
		for id in Game.ITEMS:
			var cnt := int(Game.inv().items.get(id, 0))
			if mode == "shop" or cnt > 0:
				out.append({"kind": kind, "id": id, "d": Game.ITEMS[id], "count": cnt})
		return out
	var src: Array = Game.OUTFITS3D if kind == "outfits" else Game.VISORS
	for d in src:
		var owned := Game.owns(kind, d.id)
		if mode == "inv" and owned:
			out.append({"kind": kind, "id": d.id, "d": d})
		elif mode == "shop" and not d.price.is_empty():
			out.append({"kind": kind, "id": d.id, "d": d})
	return out

func show_tab(i: int) -> void:
	tab = i
	for j in tab_btns.size():
		var on := j == i
		UI.style_button(tab_btns[j], UI.sb(Color(0.11, 0.72, 0.66, 0.95) if on else Color(0.02, 0.02, 0.03, 0.6), Color(0.4, 1.0, 0.94, 0.8) if on else Color(1, 1, 1, 0.1), 1, 6))
	_fill()
	var e := _entries()
	if e.size() > 0:
		var cur := ""
		if tab == 0: cur = Game.look().outfit3d
		elif tab == 1: cur = Game.look().visor
		var pick: String = e[0].id
		for x in e:
			if x.id == cur:
				pick = cur
		select(pick)
	else:
		select("")

func _fill() -> void:
	for c in grid.get_children():
		c.queue_free()
	var e := _entries()
	if e.is_empty():
		var l := UI.label(Game.L("لا توجد عناصر هنا", "Nothing here yet"), 22, 700, Color(1, 1, 1, 0.5))
		grid.add_child(l)
		return
	for x in e:
		grid.add_child(_card(x))

func _card(x: Dictionary) -> Button:
	var b := Button.new()
	b.custom_minimum_size = Vector2(202, 236)
	var on: bool = x.id == sel_id
	var rar: int = x.d.get("rarity", 0)
	var rc: Color = Game.RARITY[rar][2]
	UI.style_button(b, UI.sb(Color(0.07, 0.08, 0.1, 0.95), UI.RED_HI if on else rc.darkened(0.3), 3 if on else 1, 6))
	b.set_meta("demo", "card_" + x.id)
	if x.kind == "items":
		var ic := UI.icon("res://assets/icons/%s.svg" % x.d.icon, Rect2(56, 30, 90, 90), Color(1, 0.8, 0.55))
		b.add_child(ic)
	else:
		var sw := Swatch.new()
		sw.kind = x.kind
		sw.d = x.d
		sw.position = Vector2(8, 8)
		sw.size = Vector2(186, 136)
		sw.mouse_filter = Control.MOUSE_FILTER_IGNORE
		b.add_child(sw)
	UI.grad_rect(b, Rect2(8, 144, 186, 3), [rc, rc.darkened(0.5)], [0.0, 1.0])
	var nm := UI.fill_label(UI.label(Game.item_name(x.d), 18, 800), Rect2(4, 150, 194, 36))
	nm.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	b.add_child(nm)
	b.add_child(UI.fill_label(UI.label(_status(x), 16, 700, _status_col(x)), Rect2(4, 192, 194, 34)))
	b.pressed.connect(select.bind(x.id))
	UI.press_fx(b)
	return b

func _status(x: Dictionary) -> String:
	if x.kind == "items":
		if mode == "inv":
			return "×%d" % x.count
		return _price_txt(x.d.price)
	var eq: bool = (x.kind == "outfits" and Game.look().outfit3d == x.id) or (x.kind == "visors" and Game.look().visor == x.id)
	if eq:
		return Game.L("مُجهّز", "Equipped")
	if Game.owns(x.kind, x.id):
		return Game.L("تملكه", "Owned")
	return _price_txt(x.d.price)

func _status_col(x: Dictionary) -> Color:
	var s := _status(x)
	if s == Game.L("مُجهّز", "Equipped"):
		return Color(0.45, 0.95, 0.5)
	return Color(1, 0.8, 0.45)

func _price_txt(p: Array) -> String:
	if p.is_empty():
		return Game.L("مجاني", "Free")
	return "%d %s" % [p[1], Game.L("ذهب", "gold") if p[0] == "coins" else Game.L("جوهرة", "gems")]

func _find(id: String) -> Dictionary:
	for x in _entries():
		if x.id == id:
			return x
	return {}

func select(id: String) -> void:
	sel_id = id
	var x := _find(id)
	for c in grid.get_children():
		if c is Button:
			var on: bool = c.get_meta("demo") == "card_" + id
			var cur := c.get_theme_stylebox("normal") as StyleBoxFlat
			cur.border_color = UI.RED_HI if on else Color(1, 1, 1, 0.15)
			cur.set_border_width_all(3 if on else 1)
	if x.is_empty():
		sel_name.text = ""
		sel_rarity.text = ""
		sel_desc.text = ""
		action.visible = false
		return
	action.visible = true
	sel_name.text = Game.item_name(x.d)
	var rar: int = x.d.get("rarity", 0)
	sel_rarity.text = Game.RARITY[rar][0] if Game.lang == "ar" else Game.RARITY[rar][1]
	sel_rarity.add_theme_color_override("font_color", Game.RARITY[rar][2])
	sel_desc.text = (x.d.desc_ar if Game.lang == "ar" else x.d.desc_en) if x.kind == "items" else ""
	# preview on the 3D operator (not equipped until confirmed)
	if x.kind == "outfits":
		view.set_outfit(id)
		view.show_off()
	elif x.kind == "visors":
		view.set_visor(id)
	_update_action(x)

func _update_action(x: Dictionary) -> void:
	var t := ""
	if x.kind == "items":
		t = (Game.L("استخدام", "Use") + "  (×%d)" % x.count) if mode == "inv" else Game.L("شراء", "Buy") + " — " + _price_txt(x.d.price)
	elif Game.owns(x.kind, x.id):
		var eq: bool = (x.kind == "outfits" and Game.look().outfit3d == x.id) or (x.kind == "visors" and Game.look().visor == x.id)
		t = Game.L("مُجهّز", "Equipped") if eq else Game.L("تجهيز", "Equip")
	else:
		t = Game.L("شراء", "Buy") + " — " + _price_txt(x.d.price)
	UI.btn_text(action, t)

func _on_action() -> void:
	var x := _find(sel_id)
	if x.is_empty():
		return
	if x.kind == "items":
		if mode == "inv":
			_use_item(x.id)
		else:
			_buy(x)
		return
	if Game.owns(x.kind, x.id):
		Game.equip("outfit3d" if x.kind == "outfits" else "visor", x.id)
		Game.play("start", -12.0, 1.5)
		Game.toast(Game.L("تم التجهيز: ", "Equipped: ") + Game.item_name(x.d))
		_fill()
		select(x.id)
	else:
		_buy(x)

func _buy(x: Dictionary) -> void:
	if not Game.spend(x.d.price):
		Game.toast(Game.L("رصيدك لا يكفي — افتح صناديق الإمداد أو العب مباريات", "Not enough balance — open supply crates or play matches"), true)
		return
	if x.kind == "items":
		Game.inv().items[x.id] = int(Game.inv().items.get(x.id, 0)) + 1
	else:
		Game.inv()[x.kind].append(x.id)
	Game.save()
	_money()
	Game.play("start", -10.0, 1.4)
	Game.toast(Game.L("تم الشراء: ", "Purchased: ") + Game.item_name(x.d))
	_fill()
	select(x.id)

# ---------------- items ----------------
func _consume(id: String) -> bool:
	var items: Dictionary = Game.inv().items
	if int(items.get(id, 0)) <= 0:
		return false
	items[id] = int(items[id]) - 1
	Game.save()
	return true

func _use_item(id: String) -> void:
	match id:
		"crate":
			if _consume("crate"):
				_open_crate()
		"xp":
			if _consume("xp"):
				Game.add_xp(500)
				Game.toast(Game.L("+500 خبرة — المستوى ", "+500 XP — level ") + str(Game.profile.get("level", 1)))
		"rename":
			_rename()
	_fill()
	select(id)

func _roll() -> Dictionary:
	var r := randf()
	if r < 0.08:
		for o in ["crimson", "night"]:
			if not Game.owns("outfits", o):
				Game.inv().outfits.append(o)
				return {"txt": Game.item_name(Game.outfit3d(o)), "sub": Game.L("زي ملحمي!", "Epic outfit!"), "col": Game.RARITY[2][2]}
	if r < 0.2:
		for v in ["red", "purple"]:
			if not Game.owns("visors", v):
				Game.inv().visors.append(v)
				return {"txt": Game.item_name(Game.visor(v)), "sub": Game.L("قناع جديد", "New visor"), "col": Game.RARITY[1][2]}
	if r < 0.35:
		var g := randi_range(10, 40)
		Game.profile["gems"] = Game.balance("gems") + g
		return {"txt": "%d %s" % [g, Game.L("جوهرة", "gems")], "sub": Game.L("جواهر", "Gems"), "col": Color(0.3, 0.7, 1.0)}
	if r < 0.5:
		Game.inv().items["xp"] = int(Game.inv().items.get("xp", 0)) + 1
		return {"txt": Game.item_name(Game.ITEMS.xp), "sub": Game.L("عنصر", "Item"), "col": Game.RARITY[1][2]}
	var c := randi_range(15, 60) * 10
	Game.profile["coins"] = Game.balance("coins") + c
	return {"txt": "%d %s" % [c, Game.L("ذهب", "gold")], "sub": Game.L("ذهب", "Gold"), "col": Color(1, 0.75, 0.2)}

func _open_crate() -> void:
	var res := _roll()
	Game.profile["crates_opened"] = int(Game.profile.get("crates_opened", 0)) + 1
	Game.save()
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.85)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var crate := UI.icon("res://assets/icons/bag.svg", Rect2(W / 2 - 90, H / 2 - 130, 180, 180), Color(1, 0.75, 0.45))
	crate.pivot_offset = Vector2(90, 90)
	root.add_child(crate)
	Game.play("whoosh", -6.0, 0.7)
	var tw := create_tween()
	for i in 6:
		tw.tween_property(crate, "rotation", 0.12 if i % 2 == 0 else -0.12, 0.07)
	tw.tween_property(crate, "rotation", 0.0, 0.05)
	tw.tween_property(crate, "scale", Vector2(1.3, 1.3), 0.15)
	tw.parallel().tween_property(crate, "modulate:a", 0.0, 0.15)
	await tw.finished
	Game.play("start", -6.0, 1.1)
	var flash := ColorRect.new()
	flash.color = Color(res.col.r, res.col.g, res.col.b, 0.6)
	flash.set_anchors_preset(Control.PRESET_FULL_RECT)
	flash.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(flash)
	flash.create_tween().tween_property(flash, "color:a", 0.0, 0.6)
	var card := UI.glass(root, Color(0.06, 0.07, 0.09, 1), res.col, 10)
	card.position = Vector2(W / 2 - 260, H / 2 - 170)
	card.size = Vector2(520, 340)
	card.pivot_offset = card.size / 2
	card.scale = Vector2(0.5, 0.5)
	card.create_tween().tween_property(card, "scale", Vector2.ONE, 0.35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	card.add_child(UI.fill_label(UI.label(Game.L("حصلت على", "You got"), 22, 700, Color(1, 1, 1, 0.6)), Rect2(0, 30, 520, 40)))
	card.add_child(UI.fill_label(UI.label(res.txt, 38, 900, res.col), Rect2(0, 90, 520, 70)))
	card.add_child(UI.fill_label(UI.label(res.sub, 22, 800), Rect2(0, 160, 520, 40)))
	var ok := UI.btn(card, Game.L("رائع!", "Great!"), Vector2(240, 60), "primary", "", 24)
	ok.position = Vector2(140, 250)
	ok.set_meta("demo", "crate_ok")
	ok.pressed.connect(func():
		root.queue_free()
		_money()
		_fill()
		select("crate" if int(Game.inv().items.get("crate", 0)) > 0 else ""))

func _rename() -> void:
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	add_child(root)
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.75)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.add_child(dim)
	var p := UI.glass(root, Color(0.06, 0.07, 0.09, 1), Color(1, 1, 1, 0.15), 10)
	p.position = Vector2(W / 2 - 330, H / 2 - 160)
	p.size = Vector2(660, 320)
	p.add_child(UI.fill_label(UI.label(Game.L("تغيير الاسم", "Rename"), 28, 900), Rect2(0, 20, 660, 50)))
	var le := LineEdit.new()
	le.position = Vector2(60, 100)
	le.size = Vector2(540, 64)
	le.max_length = 14
	le.text = str(Game.profile.get("name", ""))
	le.add_theme_font_override("font", Game.font(800))
	le.add_theme_font_size_override("font_size", 26)
	var es := UI.sb(Color(0, 0, 0, 0.45), Color(1, 1, 1, 0.25), 1, 6)
	es.content_margin_left = 18
	le.add_theme_stylebox_override("normal", es)
	le.add_theme_stylebox_override("focus", es)
	p.add_child(le)
	var no := UI.btn(p, Game.L("إلغاء", "Cancel"), Vector2(250, 58), "glass", "", 22)
	no.position = Vector2(60, 220)
	no.pressed.connect(root.queue_free)
	var yes := UI.btn(p, Game.L("تأكيد", "Confirm"), Vector2(250, 58), "primary", "", 22)
	yes.position = Vector2(350, 220)
	yes.pressed.connect(func():
		var n := le.text.strip_edges()
		var re := RegEx.create_from_string("^[\\p{L}\\p{N}_\\.\\-]{3,14}$")
		if re.search(n) == null:
			Game.toast(Game.L("الاسم غير صالح (3–14 حرف)", "Invalid name (3–14 chars)"), true)
			return
		if _consume("rename"):
			Game.profile["name"] = n
			Game.save()
			Game.toast(Game.L("تم تغيير الاسم إلى ", "Name changed to ") + n)
		root.queue_free()
		_fill()
		select("rename"))
