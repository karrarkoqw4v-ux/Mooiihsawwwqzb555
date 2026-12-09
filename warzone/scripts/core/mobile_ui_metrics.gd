class_name MobileUIMetrics
extends RefCounted
## Phone-first measurements for the battle HUD, and the saved HUD layout.
##
## WHY: the game's canvas is a 1672 × 941 design space stretched to the
## screen ("canvas_items" + "expand"). On a PC monitor one design unit is
## about one pixel at ~96 dpi, but on a phone (2400 × 1080 at ~400 dpi) one
## unit is only ~0.46 dp, so text and small buttons designed on a PC come out
## physically tiny. Everything here converts real-world sizes (dp / sp, as on
## Android) into design units for the CURRENT screen:
##
##   units = dp × (dpi / 160) / canvas_scale
##
## Rules applied to the HUD:
##   touch targets ≥ 48 dp (the visible circle ≥ 40 dp, the touch area is
##   grown invisibly to 48 dp); safe margin = system safe area (notch /
##   rounded corners) + 10 dp; text roles small 14 sp / body 18 sp / title
##   24 sp (never smaller than the design size), all multiplied by the
##   player's text scale; HUD panels grow with their text so labels never
##   spill out of their boxes.
##
## LAYOUT: every HUD element (buttons AND panels) has a record
##   {x, y, s, a, t, v}  = centre in design space, scale, opacity,
##                         text scale, visible
## saved in Game.settings.hud_layout (user://settings via Game.set_setting).
## Old saves ([x, y, scale, alpha] arrays) are converted automatically.

const DESIGN := Vector2(1672, 941)
const TOUCH_MIN_DP := 48.0
const VISUAL_MIN_DP := 40.0
const EDGE_DP := 10.0
const SP := {"small": 14.0, "body": 18.0, "title": 24.0}
const SCALE_RANGE := Vector2(0.65, 1.65)
const ALPHA_RANGE := Vector2(0.25, 1.0)
const TEXT_RANGE := Vector2(0.8, 1.6)
const PANEL_GROW_MAX := 1.6
## Per-panel growth caps: wide bars grow less (their text is enlarged inside
## the box instead), so the bottom-centre stack never collides on phones.
const GROW_CAP := {"speedo": 1.25, "health": 1.1, "slots": 1.12, "feed": 1.4, "compass": 1.3, "interact": 1.4, "status": 1.15, "ammo": 1.2}

## kind: button (circle, RADIUS) or panel (rect, SIZE); role = text role.
const ELEMENTS := {
	"joystick": {"kind": "button", "ar": "عصا الحركة", "en": "Joystick"},
	"fire": {"kind": "button", "ar": "زر الإطلاق", "en": "Fire"},
	"fire_l": {"kind": "button", "ar": "إطلاق يسار", "en": "Left fire"},
	"aim": {"kind": "button", "ar": "التصويب", "en": "Aim"},
	"jump": {"kind": "button", "ar": "القفز", "en": "Jump"},
	"crouch": {"kind": "button", "ar": "الانحناء", "en": "Crouch"},
	"prone": {"kind": "button", "ar": "الانبطاح", "en": "Prone"},
	"reload": {"kind": "button", "ar": "إعادة التعبئة", "en": "Reload"},
	"heal": {"kind": "button", "ar": "العلاج", "en": "Heal", "role": "small"},
	"view": {"kind": "button", "ar": "تبديل المنظور", "en": "View"},
	"peek_l": {"kind": "button", "ar": "ميلان يسار", "en": "Peek left"},
	"peek_r": {"kind": "button", "ar": "ميلان يمين", "en": "Peek right"},
	"grenade": {"kind": "button", "ar": "قنبلة", "en": "Grenade", "role": "small"},
	"bag": {"kind": "button", "ar": "الحقيبة", "en": "Backpack"},
	"pause": {"kind": "button", "ar": "القائمة", "en": "Menu"},
	"status": {"kind": "panel", "ar": "الأحياء / القتلى", "en": "Alive / kills", "role": "body"},
	"compass": {"kind": "panel", "ar": "البوصلة", "en": "Compass", "role": "small"},
	"minimap": {"kind": "panel", "ar": "الخريطة المصغرة", "en": "Minimap"},
	"feed": {"kind": "panel", "ar": "سجل القتل", "en": "Kill feed", "role": "small"},
	"health": {"kind": "panel", "ar": "الصحة", "en": "Health", "role": "small"},
	"ammo": {"kind": "panel", "ar": "الذخيرة", "en": "Ammo", "role": "body"},
	"slots": {"kind": "panel", "ar": "خانات الأسلحة", "en": "Weapon slots", "role": "body"},
	"interact": {"kind": "panel", "ar": "زر التفاعل", "en": "Interact", "role": "body"},
	# ---- driving (shown automatically when you get in a vehicle)
	"d_left": {"kind": "button", "ar": "توجيه يسار", "en": "Steer left", "label": "◀"},
	"d_right": {"kind": "button", "ar": "توجيه يمين", "en": "Steer right", "label": "▶"},
	"d_gas": {"kind": "button", "ar": "البنزين", "en": "Gas", "label_ar": "بنزين", "label_en": "GAS"},
	"d_brake": {"kind": "button", "ar": "الفرامل / رجوع", "en": "Brake / reverse", "label_ar": "فرامل", "label_en": "BRAKE"},
	"d_hand": {"kind": "button", "ar": "هاند بريك (درفت)", "en": "Handbrake (drift)", "label_ar": "درفت", "label_en": "DRIFT"},
	"d_boost": {"kind": "button", "ar": "نيترو", "en": "Boost", "label_ar": "نيترو", "label_en": "NOS"},
	"d_horn": {"kind": "button", "ar": "الهورن", "en": "Horn", "icon": "speaker"},
	"d_seat": {"kind": "button", "ar": "تبديل المقعد", "en": "Switch seat", "label_ar": "مقعد", "label_en": "SEAT"},
	"d_exit": {"kind": "button", "ar": "النزول", "en": "Get out", "icon": "logout"},
	"speedo": {"kind": "panel", "ar": "عداد السرعة", "en": "Speedometer", "role": "body"},
}

## Which HUD situations an element appears in:
##   foot (on the ground) · air (plane / free-fall / chute) · drive (driver seat)
##   · ride (passenger seat). Driving controls switch in automatically.
const ALL_MODES := ["foot", "air", "drive", "ride"]
const MODES := {
	"joystick": ["foot", "air", "drive"], "fire": ["foot", "ride"], "fire_l": ["foot", "ride"], "aim": ["foot", "ride"],
	"jump": ["foot"], "crouch": ["foot"], "prone": ["foot"], "peek_l": ["foot"], "peek_r": ["foot"], "grenade": ["foot"], "bag": ["foot", "ride", "drive"], "reload": ["foot", "ride"], "heal": ["foot", "ride"],
	"ammo": ["foot", "ride"], "slots": ["foot"], "interact": ["foot"],
	"d_left": ["drive"], "d_right": ["drive"], "d_gas": ["drive"], "d_brake": ["drive"], "d_hand": ["drive"],
	"d_boost": ["drive"], "d_horn": ["drive"], "d_seat": ["drive", "ride"], "d_exit": ["drive", "ride"],
	"speedo": ["drive", "ride"],
}
const RADIUS := {"joystick": 110.0, "fire": 72.0, "fire_l": 54.0, "aim": 50.0, "jump": 46.0, "crouch": 44.0, "prone": 44.0,
	"reload": 40.0, "heal": 38.0, "view": 28.0, "pause": 28.0, "peek_l": 36.0, "peek_r": 36.0, "grenade": 36.0, "bag": 40.0,
	"d_left": 62.0, "d_right": 62.0, "d_gas": 70.0, "d_brake": 58.0, "d_hand": 48.0, "d_boost": 46.0, "d_horn": 38.0,
	"d_seat": 40.0, "d_exit": 44.0}
const SIZE := {"status": Vector2(240, 84), "compass": Vector2(520, 44), "minimap": Vector2(240, 200), "feed": Vector2(460, 200),
	"health": Vector2(500, 26), "ammo": Vector2(200, 40), "slots": Vector2(500, 54), "interact": Vector2(240, 58),
	"speedo": Vector2(300, 96)}
## The design font size the panel was drawn with (used to grow panels on phones).
const DESIGN_FONT := {"status": 22.0, "compass": 15.0, "feed": 17.0, "health": 16.0, "ammo": 26.0, "slots": 18.0, "interact": 22.0, "heal": 16.0, "speedo": 18.0}

static var dpi_override := 0.0          # tests / settings: pretend this dpi
static var safe_override := Rect2()     # tests: pretend this safe area (px)

# ------------------------------------------------------------------ screen
static func dpi() -> float:
	if dpi_override > 0.0:
		return dpi_override
	var env := OS.get_environment("WZ_DPI")
	if env != "":
		return clampf(env.to_float(), 72.0, 800.0)
	return clampf(float(DisplayServer.screen_get_dpi()), 72.0, 800.0)

## Screen pixels per design unit.
static func canvas_scale(vp: Viewport) -> float:
	var s := vp.get_final_transform().get_scale().x
	return s if s > 0.0 else 1.0

## Design units for `v` density-independent pixels.
## The UI is FIXED: every device shows the same proportions as the reference
## phone (2400 × 1080, 400 dpi), so buttons and text never change size from one
## phone or tablet to another; only the screen's safe area (notch) differs.
## Tests can still pretend a real dpi with dpi_override / WZ_DPI.
const REF_DP := 400.0 / 160.0 / (1080.0 / 941.0)
static var fixed := true

static func dp(v: float, vp: Viewport) -> float:
	if fixed and OS.get_environment("WZ_DPI") == "":
		return v * REF_DP
	return v * dpi() / 160.0 / canvas_scale(vp)

static func hud_scale() -> float:
	return clampf(float(Game.settings.get("hud_scale", 1.0)), 0.7, 1.4)

static func text_scale() -> float:
	return clampf(float(Game.settings.get("hud_text", 1.0)), TEXT_RANGE.x, TEXT_RANGE.y)

## Font size (design units) for a text role, never below the design size.
static func font(role: String, design_size: float, vp: Viewport, element_text := 1.0) -> int:
	var phone := dp(float(SP.get(role, 18.0)), vp)
	return int(round(maxf(design_size, phone) * text_scale() * element_text))

## How much a panel grows so its text reaches the phone text size (1 on PC).
static func panel_grow(id: String, vp: Viewport) -> float:
	var info: Dictionary = ELEMENTS.get(id, {})
	if not info.has("role") or not DESIGN_FONT.has(id):
		return 1.0
	return clampf(dp(float(SP[info.role]), vp) / float(DESIGN_FONT[id]), 1.0, float(GROW_CAP.get(id, PANEL_GROW_MAX)))

## Font size (design units, before the panel's own scale) for a label inside
## panel `id`: the design size × text scales, but never below 14 sp on screen.
static func panel_font(id: String, base: float, rec: Dictionary, vp: Viewport) -> int:
	var sc := panel_scale(id, rec, vp) if not rec.is_empty() else 1.0
	var t := (float(rec.t) if not rec.is_empty() else 1.0) * text_scale()
	return int(round(maxf(base * t, dp(SP.small, vp) / sc * t)))

## Safe rectangle in design units (notch / rounded corners + edge margin).
static func safe_rect(vp: Viewport) -> Rect2:
	var vs := vp.get_visible_rect().size
	var r := Rect2(Vector2.ZERO, vs)
	var px := Rect2()
	if safe_override.has_area():
		px = safe_override
	elif OS.has_feature("mobile"):
		var sa := DisplayServer.get_display_safe_area()
		px = Rect2(sa.position, sa.size)
	if px.has_area():
		var k := canvas_scale(vp)
		r = Rect2(px.position / k, px.size / k).intersection(r)
	var m := dp(EDGE_DP, vp)
	return r.grow(-m)

# ------------------------------------------------------------------ layout
static func defaults(layout: int) -> Dictionary:
	var d := {
		"joystick": [262.0, 700.0], "fire": [1410.0, 690.0], "aim": [1598.0, 500.0], "jump": [1600.0, 660.0],
		"crouch": [1412.0, 872.0], "prone": [1576.0, 846.0], "reload": [1276.0, 872.0], "heal": [498.0, 868.0],
		"pause": [1376.0, 52.0], "view": [1300.0, 300.0], "peek_l": [1458.0, 372.0], "peek_r": [1604.0, 372.0],
		"grenade": [1172.0, 868.0], "bag": [112.0, 862.0],
		"status": [1536.0, 272.0], "compass": [836.0, 40.0], "minimap": [1536.0, 128.0], "feed": [248.0, 200.0],
		"health": [836.0, 918.0], "ammo": [836.0, 800.0], "slots": [836.0, 862.0], "interact": [1120.0, 560.0],
		"d_left": [150.0, 760.0], "d_right": [320.0, 760.0], "d_gas": [1540.0, 700.0], "d_brake": [1380.0, 790.0],
		"d_hand": [1260.0, 650.0], "d_boost": [1450.0, 540.0], "d_horn": [1300.0, 470.0], "d_seat": [1150.0, 820.0],
		"d_exit": [1180.0, 560.0], "speedo": [836.0, 130.0],
	}
	if layout != 1:
		d["fire_l"] = [110.0, 478.0]
	if layout == 2:
		d["aim"] = [1300.0, 560.0]
		d["jump"] = [1590.0, 560.0]
	var out := {}
	for id in d:
		var a := 0.85 if id == "fire" else (1.0 if ELEMENTS[id].kind == "panel" else 0.8)
		out[id] = {"x": float(d[id][0]), "y": float(d[id][1]), "s": 1.0, "a": a, "t": 1.0, "v": true}
	return out

## Normalises one saved record (old array or new dict) over a default.
static func record(v, base: Dictionary) -> Dictionary:
	var r := base.duplicate()
	if v is Array:
		var arr: Array = v
		if arr.size() >= 2:
			r.x = float(arr[0])
			r.y = float(arr[1])
		if arr.size() >= 3:
			r.s = float(arr[2])
		if arr.size() >= 4:
			r.a = float(arr[3])
	elif v is Dictionary:
		for k in ["x", "y", "s", "a", "t"]:
			if v.has(k):
				r[k] = float(v[k])
		if v.has("v"):
			r.v = bool(v.v)
	r.s = clampf(r.s, SCALE_RANGE.x, SCALE_RANGE.y)
	r.a = clampf(r.a, ALPHA_RANGE.x, ALPHA_RANGE.y)
	r.t = clampf(r.t, TEXT_RANGE.x, TEXT_RANGE.y)
	return r

## Defaults for the control layout with the player's saved changes on top.
static func merged(layout: int, saved: Dictionary) -> Dictionary:
	var d := defaults(layout)
	for k in saved:
		if d.has(k):
			d[k] = record(saved[k], d[k])
	return d

const LAYOUT_VER := 13   # bump when the default HUD changes: old saved layouts are dropped

static func current() -> Dictionary:
	if int(Game.settings.get("hud_layout_ver", 0)) != LAYOUT_VER:
		Game.settings["hud_layout"] = {}
		Game.settings["hud_layout_ver"] = LAYOUT_VER
	return merged(int(Game.settings.get("ctl_layout", 0)), Game.settings.get("hud_layout", {}))

static func save(layout: Dictionary) -> void:
	Game.set_setting("hud_layout", layout.duplicate(true))

# ------------------------------------------------------------------ geometry
## Design space → screen canvas: elements on the right / bottom half stay
## anchored to the right / bottom edge on wider / taller screens.
static func to_screen(p: Vector2, vs: Vector2) -> Vector2:
	return Vector2(p.x if p.x < DESIGN.x / 2 else p.x + (vs.x - DESIGN.x), p.y if p.y < DESIGN.y / 2 else p.y + (vs.y - DESIGN.y))

static func to_design(p: Vector2, vs: Vector2) -> Vector2:
	return Vector2(p.x if p.x < vs.x / 2 else p.x - (vs.x - DESIGN.x), p.y if p.y < vs.y / 2 else p.y - (vs.y - DESIGN.y))

## Visible radius of a button (scaled, never below 40 dp across).
static func radius(id: String, rec: Dictionary, vp: Viewport) -> float:
	return maxf(float(RADIUS.get(id, 40.0)) * float(rec.s) * hud_scale(), dp(VISUAL_MIN_DP, vp) / 2.0)

## Touch radius of a button: the visible circle, grown to ≥ 48 dp.
static func touch_radius(id: String, rec: Dictionary, vp: Viewport) -> float:
	return maxf(radius(id, rec, vp), dp(TOUCH_MIN_DP, vp) / 2.0)

## Total scale of a panel (player scale × HUD scale × phone growth).
static func panel_scale(id: String, rec: Dictionary, vp: Viewport) -> float:
	return float(rec.s) * hud_scale() * panel_grow(id, vp)

## Screen rect of an element (after anchoring + safe-area clamping).
static func element_rect(id: String, rec: Dictionary, vp: Viewport) -> Rect2:
	var vs := vp.get_visible_rect().size
	var half: Vector2
	if ELEMENTS[id].kind == "button":
		var r := radius(id, rec, vp)
		half = Vector2(r, r)
	else:
		half = SIZE[id] * panel_scale(id, rec, vp) / 2.0
	var c := to_screen(Vector2(rec.x, rec.y), vs)
	var safe := safe_rect(vp)
	c.x = clampf(c.x, safe.position.x + half.x, maxf(safe.position.x + half.x, safe.end.x - half.x))
	c.y = clampf(c.y, safe.position.y + half.y, maxf(safe.position.y + half.y, safe.end.y - half.y))
	return Rect2(c - half, half * 2.0)

static func modes_of(id: String) -> Array:
	return MODES.get(id, ALL_MODES)

## Steering with the arrows (0, PUBG default) or with the joystick (1).
static func steer_mode() -> int:
	return int(Game.settings.get("drive_steer", 0))

## Is element `id` part of the HUD in situation `mode`?
static func in_mode(id: String, mode: String) -> bool:
	if mode == "":
		return true
	if mode == "drive" and steer_mode() == 1 and (id == "d_left" or id == "d_right"):
		return false
	if mode == "drive" and steer_mode() == 0 and id == "joystick":
		return false
	return mode in modes_of(id)

## Pairs of visible BUTTONS whose circles overlap (panels may overlap the
## view, but two buttons on top of each other cause wrong presses). Only
## buttons that are on screen at the same time count: mode "" checks every
## situation (foot, air, drive, ride) one after the other.
static func overlaps(layout: Dictionary, vp: Viewport, mode := "") -> Array:
	if mode == "":
		var all := []
		var seen := {}
		for m in ALL_MODES:
			for pr in overlaps(layout, vp, m):
				var key := "%s|%s" % pr
				if not seen.has(key):
					seen[key] = true
					all.append(pr)
		return all
	var out := []
	var ids := layout.keys().filter(func(i): return ELEMENTS[i].kind == "button" and layout[i].v and in_mode(i, mode))
	for i in ids.size():
		for j in range(i + 1, ids.size()):
			var a: Rect2 = element_rect(ids[i], layout[ids[i]], vp)
			var b: Rect2 = element_rect(ids[j], layout[ids[j]], vp)
			var gap := a.get_center().distance_to(b.get_center()) - a.size.x / 2 - b.size.x / 2
			if gap < -2.0:
				out.append([ids[i], ids[j]])
	return out

static func name_of(id: String) -> String:
	var e: Dictionary = ELEMENTS.get(id, {})
	return Game.L(str(e.get("ar", id)), str(e.get("en", id)))

# ------------------------------------------------------------------ text
## Sets a label's text and shrinks its font (from `max_size`) until the text
## fits the label's width, so bigger text never spills out of its box.
static func fit_text(l: Label, text: String, max_size: int) -> void:
	if l.text == text and l.get_meta("fit_max", -1) == max_size:
		return
	l.text = text
	l.set_meta("fit_max", max_size)
	var f := l.get_theme_font("font")
	var size := max_size
	if f and l.size.x > 4.0:
		while size > 8 and f.get_string_size(text, HORIZONTAL_ALIGNMENT_LEFT, -1, size).x > l.size.x - 4.0:
			size -= 1
	l.add_theme_font_size_override("font_size", size)
