extends RefCounted
## Lobby social layer: server regions with live ping, chat, squad slots,
## player cards and character pick. Owned by the lobby (lobby.social).
##
## Pings are real: a TCP connect to a public data-centre host in each region
## (one round trip). Chat and squad invites run against simulated players
## until the game server is online; the panels say so honestly.

const PURPLE := Color(0.85, 0.64, 0.05)
const PURPLE_HI := Color(1.0, 0.8, 0.24)

const REGIONS := [
	{"id": "me", "ar": "الشرق الأوسط", "en": "Middle East", "city_ar": "البحرين", "city_en": "Bahrain", "host": "ec2.me-south-1.amazonaws.com", "base": 38},
	{"id": "eu", "ar": "أوروبا", "en": "Europe", "city_ar": "فرانكفورت", "city_en": "Frankfurt", "host": "ec2.eu-central-1.amazonaws.com", "base": 74},
	{"id": "asia", "ar": "آسيا", "en": "Asia", "city_ar": "سنغافورة", "city_en": "Singapore", "host": "ec2.ap-southeast-1.amazonaws.com", "base": 118},
]

const NAMES := ["ذيب_بغداد", "Ghost_IQ", "أسد_الرافدين", "Sniper.Ali", "نمر_البصرة", "ZeroKill", "حيدر_77", "Shadow_KSA", "ملك_الزون", "Falcon_EG", "عباس_TTV", "Noor_Gamer", "سجاد_الكرار", "DesertFox", "ابو_الفضل", "Ranger_JO", "مصطفى_برو", "Viper_UAE"]
const LINES := [
	["أحد يلعب سكواد مصنف؟ 🔥", "anyone up for ranked squad?"],
	["محتاج لاعب رابع للفريق، كونكر بس", "need a 4th, conqueror only"],
	["منو يعرف وين أحسن لوت بالمطار؟", "best loot spot at the airport?"],
	["السيرفر الشرق الأوسط اليوم ممتاز", "ME server is smooth today"],
	["أضيفوني ID 5128840031", "add me ID 5128840031"],
	["فريقنا يبحث عن قناص محترف", "our team needs a sniper"],
	["GG مباراة قوية قبل شوي 💪", "GG that last match was intense"],
	["لا تنزلون بالمدينة أول الجولة 😂", "don't drop in town early lol"],
	["منو عنده كود عشيرة؟", "anyone got a clan code?"],
	["الموسم 12 حلو، طريق المعركة يستاهل", "season 12 pass is worth it"],
]
const TIERS := [["برونزي", "Bronze"], ["فضي", "Silver"], ["ذهبي", "Gold"], ["بلاتيني", "Platinum"], ["ماسي", "Diamond"], ["التاج", "Crown"], ["الآس", "Ace"], ["الكونكر", "Conqueror"]]

var lobby: Control
var hud: Control
var pings := [-1, -1, -1]
var chat_log := {"world": [], "team": [], "clan": []}
var squad := [null, null, null]       # invited players (dict) per slot
var slot_nodes: Array = []
var footer_ping: Label
var footer_region: Label
var chat_panel: Control
var chat_list: VBoxContainer
var chat_tab := "world"
var chat_preview: Label

func _init(l: Control, h: Control) -> void:
	lobby = l
	hud = h
	seed(int(Time.get_unix_time_from_system()) / 60)
	for i in 14:
		chat_log.world.append(_fake_msg())
	chat_log.team.append({"p": _player(3), "txt": Game.L("جاهز؟ نبدأ بعد شوي", "ready? starting soon"), "sys": false})
	chat_log.clan.append({"p": null, "txt": Game.L("انضم إلى عشيرة لفتح دردشة العشيرة", "Join a clan to unlock clan chat"), "sys": true})

# ================================================================ players
func _player(i: int) -> Dictionary:
	var n: String = NAMES[i % NAMES.size()]
	var g := "f" if n.contains("Noor") or n.contains("نور") or i % 7 == 3 else "m"
	var lv := 20 + (i * 37) % 80
	return {"name": n, "gender": g, "face": (i * 3) % 8, "level": lv, "id": "5%09d" % (100000000 + i * 7919123 % 899999999),
		"tier": mini(7, lv / 12), "kd": 1.2 + (i * 0.37 - floorf(i * 0.37)) * 4.0, "wins": 40 + i * 23 % 400, "matches": 600 + i * 131 % 2400,
		"country": ["IQ", "SA", "EG", "JO", "AE", "KW"][i % 6], "character": "noor" if g == "f" else ("wajih" if i % 3 else "soldier")}

func _fake_msg() -> Dictionary:
	var i := randi() % NAMES.size()
	var ln: Array = LINES[randi() % LINES.size()]
	return {"p": _player(i), "txt": ln[0] if Game.lang == "ar" else ln[1], "sys": false}

# ================================================================== ping
## One TCP round trip to a public host in the region (DNS resolved first).
func measure(idx: int) -> void:
	var host: String = REGIONS[idx].host
	# resolve without blocking the UI
	var q := IP.resolve_hostname_queue_item(host, IP.TYPE_IPV4)
	var w0 := Time.get_ticks_msec()
	while IP.get_resolve_item_status(q) == IP.RESOLVER_STATUS_WAITING and Time.get_ticks_msec() - w0 < 3000:
		await lobby.get_tree().process_frame
	var ip := IP.get_resolve_item_address(q) if IP.get_resolve_item_status(q) == IP.RESOLVER_STATUS_DONE else ""
	IP.erase_resolve_item(q)
	if ip == "" or not is_instance_valid(lobby):
		pings[idx] = -1
		return
	var c := StreamPeerTCP.new()
	var t0 := Time.get_ticks_usec()
	if c.connect_to_host(ip, 80) != OK:
		pings[idx] = -1
		return
	while true:
		c.poll()
		var st := c.get_status()
		if st == StreamPeerTCP.STATUS_CONNECTED:
			var ms := int((Time.get_ticks_usec() - t0) / 1000)
			pings[idx] = ms if ms < 1500 else -1
			break
		if st == StreamPeerTCP.STATUS_ERROR or st == StreamPeerTCP.STATUS_NONE or Time.get_ticks_usec() - t0 > 1500000:
			pings[idx] = -1
			break
		if not is_instance_valid(lobby):
			return
		await lobby.get_tree().process_frame
	c.disconnect_from_host()

func measure_all() -> void:
	for i in REGIONS.size():
		measure(i)

func region() -> int:
	return clampi(int(Game.settings.get("region", 0)), 0, REGIONS.size() - 1)

func ping_text(i: int) -> String:
	return "%d ms" % pings[i] if pings[i] >= 0 else Game.L("—", "—")

func ping_col(ms: int) -> Color:
	if ms < 0:
		return Color(0.6, 0.6, 0.65)
	return Color(0.35, 0.95, 0.45) if ms < 80 else (Color(1, 0.8, 0.25) if ms < 140 else Color(1, 0.35, 0.3))

## Bottom-left status (wifi + ping + region), tap to change server.
func build_footer(parent: Control) -> void:
	var foot := Button.new()
	UI.style_button(foot, UI.sb(Color(0, 0, 0, 0), Color.TRANSPARENT, 0, 4))
	UI.at(foot, 0, 0, 244, 2, 172, 36)
	parent.add_child(foot)
	var wifi := UI.icon("res://assets/icons/wifi.svg", Rect2(0, 6, 24, 24), Color(0.35, 0.95, 0.45))
	foot.add_child(wifi)
	footer_ping = UI.label("…", 18, 700, Color(0.8, 0.8, 0.85))
	footer_ping.position = Vector2(32, 2)
	foot.add_child(footer_ping)
	footer_region = UI.label("", 18, 700, Color(0.85, 0.85, 0.9))
	footer_region.position = Vector2(84, 2)
	footer_region.size = Vector2(70, 30)
	footer_region.clip_text = true
	footer_region.add_theme_font_size_override("font_size", 15)
	foot.add_child(footer_region)
	foot.add_child(UI.icon("res://assets/icons/chevron_d.svg", Rect2(152, 9, 18, 18), Color(1, 1, 1, 0.6)))
	foot.pressed.connect(open_servers)
	foot.set_meta("demo", "server")
	_refresh_footer()
	var tw := foot.create_tween().set_loops()
	tw.tween_callback(func():
		measure(region())
		_refresh_footer())
	tw.tween_interval(4.0)
	measure_all()

func _refresh_footer() -> void:
	if footer_ping == null or not is_instance_valid(footer_ping):
		return
	var r := region()
	footer_ping.text = ping_text(r)
	footer_ping.add_theme_color_override("font_color", ping_col(pings[r]))
	footer_region.text = str(REGIONS[r].get("id", "")).to_upper().substr(0, 4)

# =============================================================== servers
func open_servers() -> void:
	var p: Panel = lobby._modal(Game.L("اختيار السيرفر", "Select server"), Vector2(1080, 560))
	var cards := []
	for i in REGIONS.size():
		var r: Dictionary = REGIONS[i]
		var c := Button.new()
		var sel := i == region()
		UI.style_button(c, UI.sb(Color(0.14, 0.19, 0.24, 0.55) if sel else Color(0.03, 0.07, 0.1, 0.9), PURPLE_HI if sel else Color(1, 1, 1, 0.12), 2 if sel else 1, 10))
		c.position = Vector2(40 + i * 340, 96)
		c.size = Vector2(320, 340)
		p.add_child(c)
		c.add_child(UI.icon("res://assets/icons/globe2.svg", Rect2(120, 26, 80, 80), PURPLE_HI if sel else Color(1, 1, 1, 0.7)))
		c.add_child(UI.fill_label(UI.label(Game.L(r.ar, r.en), 30, 900), Rect2(0, 118, 320, 44)))
		c.add_child(UI.fill_label(UI.label(Game.L(r.city_ar, r.city_en), 19, 600, Color(1, 1, 1, 0.55)), Rect2(0, 160, 320, 30)))
		# signal bars
		var bars := Control.new()
		bars.position = Vector2(110, 212)
		bars.mouse_filter = Control.MOUSE_FILTER_IGNORE
		c.add_child(bars)
		var pl := UI.fill_label(UI.label("…", 26, 900), Rect2(0, 262, 320, 40))
		c.add_child(pl)
		var load_l := UI.fill_label(UI.label("", 16, 600, Color(1, 1, 1, 0.5)), Rect2(0, 298, 320, 26))
		c.add_child(load_l)
		load_l.text = Game.L("الحالة: ", "Status: ") + [Game.L("مزدحم", "Busy"), Game.L("جيد", "Good"), Game.L("ممتاز", "Smooth")][(i + 1) % 3]
		cards.append([c, bars, pl])
		c.pressed.connect(func():
			Game.settings["region"] = i
			Game.save()
			_refresh_footer()
			Game.toast(Game.L("تم الاتصال بسيرفر ", "Connected to ") + Game.L(r.ar, r.en))
			p.get_parent().queue_free())
		c.set_meta("demo", "srv_" + r.id)
	var note := UI.label(Game.L("البنك يُقاس مباشرة من جهازك إلى مركز بيانات كل منطقة. اختر الأقل للعب أسلس.", "Ping is measured live from your device to each region's data centre. Pick the lowest for the smoothest play."), 17, 600, Color(1, 1, 1, 0.55))
	note.position = Vector2(40, 456)
	note.size = Vector2(1000, 60)
	note.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	note.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	p.add_child(note)
	var refresh := func():
		for i in cards.size():
			var ms: int = pings[i]
			var col := ping_col(ms)
			(cards[i][2] as Label).text = ping_text(i)
			(cards[i][2] as Label).add_theme_color_override("font_color", col)
			var b: Control = cards[i][1]
			for ch in b.get_children():
				ch.queue_free()
			var lvl := 0 if ms < 0 else (4 if ms < 60 else (3 if ms < 100 else (2 if ms < 150 else 1)))
			for k in 4:
				var bar := ColorRect.new()
				bar.color = col if k < lvl else Color(1, 1, 1, 0.12)
				bar.position = Vector2(k * 26, 36 - k * 10)
				bar.size = Vector2(18, 12 + k * 10)
				bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
				b.add_child(bar)
	refresh.call()
	var tw := p.create_tween().set_loops(12)
	tw.tween_interval(0.5)
	tw.tween_callback(refresh)
	measure_all()

# ================================================================== chat
func build_chat_button(parent: Control) -> void:
	var b := Button.new()
	UI.style_button(b, UI.sb(Color(0.04, 0.07, 0.07, 0.8), Color(1, 1, 1, 0.12), 1, 8))
	UI.at(b, 0, 1, 340, -146, 520, 46)
	parent.add_child(b)
	b.add_child(UI.icon("res://assets/icons/chat.svg", Rect2(10, 9, 26, 26), PURPLE_HI))
	chat_preview = UI.label("", 16, 600, Color(1, 1, 1, 0.85))
	chat_preview.position = Vector2(44, 8)
	chat_preview.size = Vector2(466, 34)
	chat_preview.clip_text = true
	chat_preview.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	b.add_child(chat_preview)
	b.pressed.connect(open_chat)
	b.set_meta("demo", "chat")
	_update_preview()
	var tw := b.create_tween().set_loops()
	tw.tween_interval(6.0)
	tw.tween_callback(func():
		chat_log.world.append(_fake_msg())
		_update_preview()
		if chat_panel and is_instance_valid(chat_panel) and chat_tab == "world":
			_fill_chat())

func _update_preview() -> void:
	if chat_preview == null or not is_instance_valid(chat_preview):
		return
	var m: Dictionary = chat_log.world.back()
	chat_preview.text = "[%s] %s: %s" % [Game.L("العالمية", "World"), m.p.name, m.txt]

func open_chat() -> void:
	if chat_panel and is_instance_valid(chat_panel):
		return
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.add_child(root)
	chat_panel = root
	var dim := ColorRect.new()
	dim.color = Color(0, 0, 0, 0.35)
	dim.set_anchors_preset(Control.PRESET_FULL_RECT)
	dim.gui_input.connect(func(e):
		if e is InputEventMouseButton and e.pressed:
			root.queue_free())
	root.add_child(dim)
	var p := UI.glass(root, Color(0.03, 0.05, 0.06, 0.96), Color(1.0, 0.8, 0.24, 0.3), 0)
	p.anchor_bottom = 1.0
	p.offset_left = 0
	p.offset_right = 640
	p.set_meta("demo", "chat_panel")
	# tabs
	var tabs := [["world", Game.L("العالمية", "World")], ["team", Game.L("الفريق", "Team")], ["clan", Game.L("العشيرة", "Clan")], ["dm", Game.L("خاص", "Private")]]
	for i in tabs.size():
		var t: Array = tabs[i]
		var b := Button.new()
		var on: bool = t[0] == chat_tab
		UI.style_button(b, UI.sb(PURPLE if on else Color(1, 1, 1, 0.05), PURPLE_HI if on else Color(1, 1, 1, 0.1), 1, 6))
		b.position = Vector2(16 + i * 128, 16)
		b.size = Vector2(120, 48)
		b.add_child(UI.fill_label(UI.label(t[1], 19, 800), Rect2(0, 0, 120, 48)))
		p.add_child(b)
		b.pressed.connect(func():
			chat_tab = t[0]
			root.queue_free()
			chat_panel = null
			open_chat())
	var x := UI.btn(p, "", Vector2(48, 48), "dark", "res://assets/icons/close.svg")
	x.position = Vector2(576, 16)
	x.pressed.connect(root.queue_free)
	var status := UI.label(Game.L("● سيرفر الدردشة: وضع تجريبي (يتفعل الاتصال الحقيقي عند تشغيل السيرفر)", "● Chat server: preview mode (goes live when the game server is online)"), 14, 600, Color(1, 0.8, 0.3, 0.8))
	status.position = Vector2(18, 70)
	status.size = Vector2(600, 22)
	p.add_child(status)
	var sc := ScrollContainer.new()
	sc.anchor_bottom = 1.0
	sc.offset_left = 12
	sc.offset_right = 628
	sc.offset_top = 96
	sc.offset_bottom = -170
	sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	p.add_child(sc)
	chat_list = VBoxContainer.new()
	chat_list.custom_minimum_size.x = 600
	chat_list.add_theme_constant_override("separation", 10)
	sc.add_child(chat_list)
	_fill_chat()
	# quick phrases
	var quick := [Game.L("مرحبا 👋", "Hi 👋"), Game.L("أبحث عن فريق", "LFG"), Game.L("GG", "GG"), Game.L("أضيفوني", "Add me")]
	for i in quick.size():
		var q := Button.new()
		UI.style_button(q, UI.sb(Color(1, 1, 1, 0.06), Color(1, 1, 1, 0.12), 1, 16))
		q.anchor_top = 1.0
		q.anchor_bottom = 1.0
		q.offset_top = -158
		q.offset_bottom = -122
		q.offset_left = 16 + i * 150
		q.offset_right = 156 + i * 150
		q.add_child(UI.fill_label(UI.label(quick[i], 16, 700), Rect2(0, 0, 140, 36)))
		p.add_child(q)
		q.pressed.connect(func(): _send(quick[i]))
	var inp := LineEdit.new()
	inp.anchor_top = 1.0
	inp.anchor_bottom = 1.0
	inp.offset_top = -104
	inp.offset_bottom = -44
	inp.offset_left = 16
	inp.offset_right = 486
	inp.placeholder_text = Game.L("اكتب رسالة…", "Type a message…")
	inp.add_theme_font_size_override("font_size", 22)
	inp.add_theme_stylebox_override("normal", UI.sb(Color(1, 1, 1, 0.06), Color(1, 1, 1, 0.18), 1, 8))
	inp.max_length = 120
	p.add_child(inp)
	var send := UI.btn(p, Game.L("إرسال", "Send"), Vector2(124, 60), "primary", "", 20)
	send.anchor_top = 1.0
	send.anchor_bottom = 1.0
	send.position = Vector2(498, 0)
	send.offset_top = -104
	send.offset_bottom = -44
	var do_send := func():
		if inp.text.strip_edges() != "":
			_send(inp.text.strip_edges())
			inp.text = ""
	send.pressed.connect(do_send)
	inp.text_submitted.connect(func(_t): do_send.call())
	p.position.x = -640
	p.create_tween().tween_property(p, "position:x", 0.0, 0.25).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)

func _me() -> Dictionary:
	var look := Game.look()
	return {"name": str(Game.profile.get("name", "Player")), "gender": look.gender, "face": int(look.face), "level": int(Game.profile.get("level", 1)), "id": str(Game.profile.get("id", "")), "me": true,
		"tier": 7, "kd": 3.4, "wins": 212, "matches": 1480, "country": str(Game.profile.get("country", "IQ")), "character": Registry.character_for(look)}

func _send(txt: String) -> void:
	var key := "world" if chat_tab == "dm" else chat_tab
	if key == "clan":
		Game.toast(Game.L("انضم إلى عشيرة أولاً", "Join a clan first"), true)
		return
	chat_log[key].append({"p": _me(), "txt": txt, "sys": false})
	_fill_chat()
	_update_preview()

func _fill_chat() -> void:
	if chat_list == null or not is_instance_valid(chat_list):
		return
	for c in chat_list.get_children():
		c.queue_free()
	var key := "world" if chat_tab == "dm" else chat_tab
	if chat_tab == "dm":
		var l := UI.label(Game.L("لا توجد محادثات خاصة بعد. اضغط على أي لاعب ثم \"مراسلة\".", "No private chats yet. Tap a player, then \"Message\"."), 18, 600, Color(1, 1, 1, 0.5))
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
		l.custom_minimum_size = Vector2(590, 60)
		chat_list.add_child(l)
		return
	var msgs: Array = chat_log[key]
	for i in range(maxi(0, msgs.size() - 30), msgs.size()):
		chat_list.add_child(_msg_row(msgs[i]))
	var sc := chat_list.get_parent() as ScrollContainer
	if sc:
		sc.set_deferred("scroll_vertical", 100000)

func _msg_row(m: Dictionary) -> Control:
	var row := Control.new()
	row.custom_minimum_size = Vector2(596, 74)
	if m.sys:
		var l := UI.label(m.txt, 17, 600, Color(1, 0.8, 0.3, 0.85))
		l.size = Vector2(590, 30)
		row.add_child(l)
		return row
	var pl: Dictionary = m.p
	var mine := bool(pl.get("me", false))
	var av := Button.new()
	UI.style_button(av, UI.sb(Color.BLACK, PURPLE_HI if mine else Color(1, 1, 1, 0.25), 2, 6))
	av.size = Vector2(60, 60)
	av.position = Vector2(4, 4)
	row.add_child(av)
	UI.picture(av, Game.face_tex(pl.gender, pl.face), Rect2(2, 2, 56, 56))
	av.pressed.connect(func(): open_player(pl))
	var nm := UI.label("%s  ·  Lv.%d" % [pl.name, pl.level], 16, 800, PURPLE_HI if mine else Color(0.75, 0.8, 0.95))
	nm.position = Vector2(76, 0)
	nm.size = Vector2(500, 24)
	row.add_child(nm)
	var bub := UI.glass(row, Color(0.5, 0.37, 0.03, 0.8) if mine else Color(1, 1, 1, 0.07), Color(1, 1, 1, 0.08), 10)
	bub.position = Vector2(74, 26)
	bub.size = Vector2(510, 44)
	bub.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var t := UI.label(m.txt, 19, 600)
	t.position = Vector2(14, 6)
	t.size = Vector2(486, 32)
	t.clip_text = true
	bub.add_child(t)
	return row

# ============================================================ player card
func open_player(pl: Dictionary) -> void:
	var p: Panel = lobby._modal(Game.L("بطاقة اللاعب", "Player card"), Vector2(940, 560))
	var fr := UI.glass(p, Color.BLACK, PURPLE_HI, 8)
	fr.position = Vector2(44, 90)
	fr.size = Vector2(230, 230)
	UI.picture(fr, Game.face_tex(pl.gender, pl.face), Rect2(3, 3, 224, 224))
	UI.text_at(p, str(pl.name), 34, Vector2(300, 86), 900)
	var lv := UI.glass(p, PURPLE, PURPLE_HI, 6)
	lv.position = Vector2(300, 138)
	lv.size = Vector2(86, 32)
	lv.add_child(UI.fill_label(UI.label("Lv.%d" % pl.level, 18, 900), Rect2(0, 0, 86, 32)))
	UI.text_at(p, "ID: %s   ·   %s" % [pl.id, Game.country_name(str(pl.country))], 18, Vector2(400, 140), 700, Color(1, 1, 1, 0.6))
	var tier: Array = TIERS[int(pl.tier)]
	var stats := [
		[Game.L("الرتبة", "Tier"), tier[0] if Game.lang == "ar" else tier[1]],
		[Game.L("نسبة القتل", "K/D"), "%.2f" % float(pl.kd)],
		[Game.L("الفوز", "Wins"), str(pl.wins)],
		[Game.L("المباريات", "Matches"), str(pl.matches)],
		[Game.L("الشخصية", "Character"), Game.L(Registry.characters[pl.character].name_ar, Registry.characters[pl.character].name_en)],
	]
	for i in stats.size():
		var c := UI.glass(p, Color(1, 1, 1, 0.05), Color(1, 1, 1, 0.1), 8)
		c.position = Vector2(300 + (i % 3) * 205, 190 + (i / 3) * 96)
		c.size = Vector2(195, 84)
		c.add_child(UI.fill_label(UI.label(stats[i][0], 15, 700, Color(1, 1, 1, 0.5)), Rect2(0, 6, 195, 26)))
		c.add_child(UI.fill_label(UI.label(stats[i][1], 24, 900, PURPLE_HI if i == 0 else Color.WHITE), Rect2(0, 34, 195, 40)))
	if pl.get("me", false):
		return
	var acts := [[Game.L("إضافة صديق", "Add friend"), "res://assets/icons/friends.svg", "add"], [Game.L("دعوة للفريق", "Invite to squad"), "res://assets/icons/plus.svg", "inv"], [Game.L("مراسلة", "Message"), "res://assets/icons/chat.svg", "msg"]]
	for i in acts.size():
		var b := UI.btn(p, acts[i][0], Vector2(270, 64), "primary" if i == 1 else "glass", acts[i][1], 21)
		b.position = Vector2(44 + i * 290, 460)
		var k: String = acts[i][2]
		b.pressed.connect(func(): _player_action(k, pl, p))

func _player_action(k: String, pl: Dictionary, p: Control) -> void:
	if k == "add":
		Game.toast(Game.L("تم إرسال طلب صداقة إلى ", "Friend request sent to ") + str(pl.name))
		return
	p.get_parent().queue_free()
	if k == "inv":
		invite(pl)
	else:
		chat_tab = "team"
		open_chat()

# ================================================================= squad
## Three squad spots beside the operator, in the lobby 3D stage (metres:
## x right, z toward the back). The "+" buttons sit where the mates stand.
const SPOTS := [Vector2(-0.85, -0.8), Vector2(0.85, -0.8), Vector2(-1.45, -1.8)]
const CAM_Z := 6.8
const STAGE_CY := 475.0

func _px(spot: Vector2, height: float) -> Vector2:
	var d: float = CAM_Z - spot.y
	var ppm := 1300.0 / (2.0 * d * tan(deg_to_rad(15.0)))
	return Vector2(836.0 + spot.x * ppm, STAGE_CY + (0.95 - height) * ppm)

func build_squad(parent: Control) -> void:
	for i in 3:
		var s := Control.new()
		var head := _px(SPOTS[i], 1.62)
		s.position = head - Vector2(85, 30)
		s.size = Vector2(170, 260)
		s.mouse_filter = Control.MOUSE_FILTER_IGNORE
		parent.add_child(s)
		slot_nodes.append(s)
		_draw_slot(i)

func refresh_mates() -> void:
	for i in 3:
		_sync_mate(i)

func _sync_mate(i: int) -> void:
	var cv = lobby.char3d
	if cv == null or not is_instance_valid(cv):
		return
	var pl = squad[i]
	var id := ""
	if pl is Dictionary and not (pl as Dictionary).is_empty():
		id = str(pl.get("character", "wajih"))
	cv.set_mate(i, id, Vector3(SPOTS[i].x, 0, SPOTS[i].y))

func _draw_slot(i: int) -> void:
	var s: Control = slot_nodes[i]
	for c in s.get_children():
		c.queue_free()
	var pl = squad[i]
	if pl == null or (pl is Dictionary and (pl as Dictionary).is_empty()):
		var b := Button.new()
		UI.style_button(b, UI.sb(Color(0, 0, 0, 0.35), Color(1, 1, 1, 0.75), 2, 34))
		b.position = Vector2(51, 90)
		b.size = Vector2(68, 68)
		b.add_child(UI.icon("res://assets/icons/plus.svg", Rect2(18, 18, 32, 32), Color.WHITE))
		s.add_child(b)
		s.add_child(UI.fill_label(UI.label(Game.L("دعوة", "Invite"), 17, 800, Color(1, 1, 1, 0.9)), Rect2(0, 162, 170, 28)))
		b.pressed.connect(open_invite)
		b.set_meta("demo", "squad_%d" % i)
		var tw := b.create_tween().set_loops()
		tw.tween_property(b, "modulate:a", 0.6, 1.1).set_trans(Tween.TRANS_SINE)
		tw.tween_property(b, "modulate:a", 1.0, 1.1).set_trans(Tween.TRANS_SINE)
		_sync_mate(i)
		return
	# name plate over the mate's head (PUBG style)
	var plate := Button.new()
	UI.style_button(plate, UI.sb(Color(0, 0, 0, 0.55), Color(1, 1, 1, 0.2), 1, 4))
	plate.position = Vector2(0, 0)
	plate.size = Vector2(170, 52)
	s.add_child(plate)
	plate.add_child(UI.fill_label(UI.label(str(pl.name), 17, 900), Rect2(4, 2, 162, 26)))
	plate.add_child(UI.fill_label(UI.label("Lv.%d  ·  " % pl.level + Game.L("✔ جاهز", "✔ Ready"), 14, 800, Color(0.4, 1, 0.5)), Rect2(4, 26, 162, 22)))
	plate.pressed.connect(func(): open_player(pl))
	_sync_mate(i)

func open_invite() -> void:
	var p: Panel = lobby._modal(Game.L("دعوة لاعبين", "Invite players"), Vector2(900, 600))
	var tabs := [Game.L("الأصدقاء", "Friends"), Game.L("لاعبون قريبون", "Nearby"), Game.L("لعبت معهم مؤخراً", "Recent")]
	for i in tabs.size():
		var t := UI.glass(p, PURPLE if i == 0 else Color(1, 1, 1, 0.05), PURPLE_HI if i == 0 else Color(1, 1, 1, 0.1), 6)
		t.position = Vector2(40 + i * 210, 84)
		t.size = Vector2(200, 44)
		t.add_child(UI.fill_label(UI.label(tabs[i], 18, 800), Rect2(0, 0, 200, 44)))
	var sc := ScrollContainer.new()
	sc.position = Vector2(30, 144)
	sc.size = Vector2(840, 430)
	sc.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	p.add_child(sc)
	var vb := VBoxContainer.new()
	vb.custom_minimum_size.x = 820
	vb.add_theme_constant_override("separation", 8)
	sc.add_child(vb)
	for i in 10:
		var pl := _player(i * 2 + 1)
		var row := UI.glass(vb, Color(1, 1, 1, 0.04), Color(1, 1, 1, 0.08), 8)
		row.custom_minimum_size = Vector2(820, 84)
		var av := Button.new()
		UI.style_button(av, UI.sb(Color.BLACK, Color(1, 1, 1, 0.25), 1, 6))
		av.position = Vector2(10, 8)
		av.size = Vector2(68, 68)
		row.add_child(av)
		UI.picture(av, Game.face_tex(pl.gender, pl.face), Rect2(2, 2, 64, 64))
		av.pressed.connect(func(): open_player(pl))
		UI.text_at(row, str(pl.name), 22, Vector2(96, 8), 900)
		var online := i % 4 != 3
		var st := UI.label((Game.L("● متصل", "● Online") if online else Game.L("● في مباراة", "● In match")) + "   Lv.%d   %s" % [pl.level, (TIERS[pl.tier][0] if Game.lang == "ar" else TIERS[pl.tier][1])], 16, 700, Color(0.35, 0.95, 0.45) if online else Color(1, 0.75, 0.3))
		st.position = Vector2(96, 44)
		st.size = Vector2(460, 26)
		row.add_child(st)
		var b := UI.btn(row, Game.L("دعوة", "Invite"), Vector2(150, 56), "primary" if online else "dark", "", 20)
		b.position = Vector2(650, 14)
		b.disabled = not online
		b.pressed.connect(func():
			UI.btn_text(b, Game.L("تم الإرسال", "Sent"))
			b.disabled = true
			invite(pl))

## Sends an invite; the simulated player accepts after a moment.
func invite(pl: Dictionary) -> void:
	var slot := squad.find(null)
	if slot < 0:
		Game.toast(Game.L("الفريق ممتلئ (4/4)", "Squad is full (4/4)"), true)
		return
	squad[slot] = {}   # reserved while pending
	Game.toast(Game.L("تم إرسال دعوة إلى ", "Invite sent to ") + str(pl.name))
	await lobby.get_tree().create_timer(1.6).timeout
	if not is_instance_valid(lobby):
		return
	squad[slot] = pl
	_draw_slot(slot)
	chat_log.team.append({"p": pl, "txt": Game.L("هلا! جاهز نلعب 💪", "hey! ready to play 💪"), "sys": false})
	Game.toast(str(pl.name) + Game.L(" انضم إلى فريقك", " joined your squad"))

func squad_size() -> int:
	var n := 1
	for s in squad:
		if s is Dictionary and not (s as Dictionary).is_empty():
			n += 1
	return n

# ============================================================= characters
func open_characters() -> void:
	var p: Panel = lobby._modal(Game.L("الشخصيات", "Characters"), Vector2(1100, 600))
	var ids := ["wajih", "noor", "soldier"]
	var cur := Registry.character_for(Game.look())
	for i in ids.size():
		var id: String = ids[i]
		var c: Dictionary = Registry.characters[id]
		var sel := id == cur
		var b := Button.new()
		UI.style_button(b, UI.sb(Color(0.14, 0.19, 0.24, 0.55) if sel else Color(0.03, 0.07, 0.1, 0.9), PURPLE_HI if sel else Color(1, 1, 1, 0.12), 2 if sel else 1, 10))
		b.position = Vector2(40 + i * 345, 90)
		b.size = Vector2(325, 470)
		p.add_child(b)
		var tex_path := "res://assets/characters/card_%s.png" % id
		if ResourceLoader.exists(tex_path):
			UI.picture(b, load(tex_path), Rect2(6, 6, 313, 360))
		b.add_child(UI.fill_label(UI.label(Game.L(c.name_ar, c.name_en), 28, 900), Rect2(0, 372, 325, 44)))
		b.add_child(UI.fill_label(UI.label(Game.L("✔ مُجهّز", "✔ Equipped") if sel else Game.L("اضغط للتجهيز", "Tap to equip"), 18, 700, PURPLE_HI if sel else Color(1, 1, 1, 0.55)), Rect2(0, 416, 325, 32)))
		b.set_meta("demo", "char_" + id)
		b.pressed.connect(func():
			var look := Game.look()
			look["character"] = id
			if c.has("human"):
				look["gender"] = str(c.human)
			Game.save()
			p.get_parent().queue_free()
			lobby.refresh_look()
			Game.toast(Game.L("تم تجهيز ", "Equipped ") + Game.L(c.name_ar, c.name_en)))
