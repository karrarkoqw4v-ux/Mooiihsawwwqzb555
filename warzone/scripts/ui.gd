class_name UI
extends RefCounted
## Shared UI building blocks for the entry screens (labels, styles, effects).

static func label(text: String, size: int, weight := 700, color := Color.WHITE, shadow := true) -> Label:
	var l := Label.new()
	l.text = text
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	l.add_theme_font_override("font", Game.font(weight))
	l.add_theme_font_size_override("font_size", size)
	l.add_theme_color_override("font_color", color)
	if shadow:
		l.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.75))
		l.add_theme_constant_override("shadow_offset_x", 0)
		l.add_theme_constant_override("shadow_offset_y", 2)
		l.add_theme_constant_override("shadow_outline_size", 6)
	return l

static func fill_label(l: Label, rect: Rect2) -> Label:
	l.position = rect.position
	l.size = rect.size
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	return l

static func sb(bg: Color, border := Color.TRANSPARENT, border_w := 0, radius := 8, shadow := Color.TRANSPARENT, shadow_size := 0) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = bg
	s.border_color = border
	s.set_border_width_all(border_w)
	s.set_corner_radius_all(radius)
	s.shadow_color = shadow
	s.shadow_size = shadow_size
	s.anti_aliasing = true
	return s

static func style_button(b: Button, normal: StyleBoxFlat) -> void:
	var h := normal.duplicate() as StyleBoxFlat
	h.bg_color = normal.bg_color.lightened(0.08)
	var p := normal.duplicate() as StyleBoxFlat
	p.bg_color = normal.bg_color.darkened(0.12)
	b.add_theme_stylebox_override("normal", normal)
	b.add_theme_stylebox_override("hover", h)
	b.add_theme_stylebox_override("pressed", p)
	b.add_theme_stylebox_override("hover_pressed", p)
	b.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
	b.add_theme_stylebox_override("disabled", normal)
	b.focus_mode = Control.FOCUS_NONE

static func gradient(colors: Array, offsets: Array) -> Gradient:
	var g := Gradient.new()
	g.offsets = PackedFloat32Array(offsets)
	g.colors = PackedColorArray(colors)
	return g

static func grad_tex(colors: Array, offsets: Array, vertical := false) -> GradientTexture2D:
	var t := GradientTexture2D.new()
	t.gradient = gradient(colors, offsets)
	t.width = 4 if vertical else 256
	t.height = 256 if vertical else 4
	t.fill_from = Vector2(0, 0)
	t.fill_to = Vector2(0, 1) if vertical else Vector2(1, 0)
	return t

static func grad_rect(parent: Node, rect: Rect2, colors: Array, offsets: Array, vertical := false) -> TextureRect:
	var r := TextureRect.new()
	r.texture = grad_tex(colors, offsets, vertical)
	r.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	r.stretch_mode = TextureRect.STRETCH_SCALE
	r.position = rect.position
	r.size = rect.size
	r.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(r)
	return r

static func soft_dot() -> GradientTexture2D:
	var t := GradientTexture2D.new()
	t.gradient = gradient([Color(1, 1, 1, 1), Color(1, 1, 1, 0)], [0.0, 1.0])
	t.fill = GradientTexture2D.FILL_RADIAL
	t.fill_from = Vector2(0.5, 0.5)
	t.fill_to = Vector2(1.0, 0.5)
	t.width = 32
	t.height = 32
	return t

static func icon(path: String, rect: Rect2, tint := Color.WHITE) -> TextureRect:
	var r := TextureRect.new()
	r.texture = load(path)
	r.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	r.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	r.position = rect.position
	r.size = rect.size
	r.modulate = tint
	r.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return r

static func press_fx(b: Control) -> void:
	b.pivot_offset = b.size / 2
	if b is BaseButton:
		b.button_down.connect(func():
			Game.play("click", -6.0, randf_range(0.95, 1.05))
			b.create_tween().tween_property(b, "scale", Vector2(0.95, 0.95), 0.07))
		b.button_up.connect(func():
			b.create_tween().tween_property(b, "scale", Vector2.ONE, 0.18).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT))

# ---------- atmosphere effects ----------
static func embers(parent: Node, rect: Rect2, amount := 70) -> CPUParticles2D:
	var p := CPUParticles2D.new()
	p.position = rect.get_center()
	p.amount = amount
	p.lifetime = 7.0
	p.preprocess = 7.0
	p.emission_shape = CPUParticles2D.EMISSION_SHAPE_RECTANGLE
	p.emission_rect_extents = rect.size / 2
	p.direction = Vector2(0.15, -1)
	p.spread = 25.0
	p.gravity = Vector2(6, -14)
	p.initial_velocity_min = 25.0
	p.initial_velocity_max = 90.0
	p.tangential_accel_min = -18.0
	p.tangential_accel_max = 18.0
	p.scale_amount_min = 0.08
	p.scale_amount_max = 0.3
	p.texture = soft_dot()
	p.color_ramp = gradient([Color(1, 0.9, 0.6, 0), Color(1, 0.62, 0.22, 1), Color(1.0, 0.77, 0.15, 0.9), Color(0.8, 0.61, 0.1, 0)], [0.0, 0.12, 0.6, 1.0])
	var m := CanvasItemMaterial.new()
	m.blend_mode = CanvasItemMaterial.BLEND_MODE_ADD
	p.material = m
	parent.add_child(p)
	return p

const FOG_SHADER := """
shader_type canvas_item;
uniform sampler2D noise : repeat_enable, filter_linear;
uniform vec2 speed = vec2(0.012, 0.0);
uniform float strength = 0.3;
uniform vec3 tint = vec3(0.72, 0.76, 0.84);
void fragment() {
	vec2 uv = UV * vec2(1.6, 1.0);
	float a = texture(noise, uv + TIME * speed).r;
	float b = texture(noise, uv * 0.55 + vec2(0.37, 0.21) - TIME * speed * 0.6).r;
	float n = smoothstep(0.25, 0.9, a * b * 1.8);
	float mask = smoothstep(0.0, 0.65, UV.y) * smoothstep(1.0, 0.85, UV.y);
	COLOR = vec4(tint, n * mask * strength);
}
"""

static func fog(parent: Node, rect: Rect2, strength := 0.3, speed := Vector2(0.012, 0.0)) -> ColorRect:
	var c := ColorRect.new()
	c.position = rect.position
	c.size = rect.size
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var nt := NoiseTexture2D.new()
	var fn := FastNoiseLite.new()
	fn.noise_type = FastNoiseLite.TYPE_SIMPLEX_SMOOTH
	fn.frequency = 0.006
	fn.fractal_octaves = 4
	nt.noise = fn
	nt.width = 512
	nt.height = 256
	nt.seamless = true
	var mat := ShaderMaterial.new()
	var sh := Shader.new()
	sh.code = FOG_SHADER
	mat.shader = sh
	mat.set_shader_parameter("noise", nt)
	mat.set_shader_parameter("strength", strength)
	mat.set_shader_parameter("speed", speed)
	c.material = mat
	parent.add_child(c)
	return c

const SHINE_SHADER := """
shader_type canvas_item;
render_mode blend_add;
uniform sampler2D screen_tex : hint_screen_texture, filter_linear;
uniform float progress = -0.5;
void fragment() {
	vec3 s = texture(screen_tex, SCREEN_UV).rgb;
	float lum = dot(s, vec3(0.299, 0.587, 0.114));
	float x = UV.x + (1.0 - UV.y) * 0.25;
	float band = smoothstep(0.09, 0.0, abs(x - progress));
	float m = smoothstep(0.5, 0.85, lum);
	COLOR = vec4(vec3(1.0, 0.97, 0.92) * band * m * 0.85, 1.0);
}
"""

## Light sweep over bright (metal) parts of the logo painted in the art.
static func shine(parent: Node, rect: Rect2, every := 4.5) -> ColorRect:
	var c := ColorRect.new()
	c.position = rect.position
	c.size = rect.size
	c.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var mat := ShaderMaterial.new()
	var sh := Shader.new()
	sh.code = SHINE_SHADER
	mat.shader = sh
	c.material = mat
	parent.add_child(c)
	var tw := c.create_tween().set_loops()
	tw.tween_method(func(v): mat.set_shader_parameter("progress", v), -0.4, 1.5, 1.3).set_delay(1.0).set_trans(Tween.TRANS_SINE)
	tw.tween_interval(every)
	return c

# ---------- lobby / menu widgets ----------
const RED := Color(0.92, 0.72, 0.16)
const RED_HI := Color(1.0, 0.8, 0.24)
const GLASS := Color(0.02, 0.06, 0.09, 0.82)

## Place a control relative to an anchor point of its parent (ax, ay in 0..1).
static func at(c: Control, ax: float, ay: float, x: float, y: float, w: float, h: float) -> Control:
	c.anchor_left = ax
	c.anchor_right = ax
	c.anchor_top = ay
	c.anchor_bottom = ay
	c.offset_left = x
	c.offset_top = y
	c.offset_right = x + w
	c.offset_bottom = y + h
	return c

static func glass(parent: Node, bg := GLASS, border := Color(1, 1, 1, 0.1), radius := 6) -> Panel:
	var p := Panel.new()
	p.add_theme_stylebox_override("panel", sb(bg, border, 1, radius))
	p.mouse_filter = Control.MOUSE_FILTER_STOP
	parent.add_child(p)
	return p

## General button: kind = "primary" (red), "glass", "light", "dark".
static func btn(parent: Node, text: String, size: Vector2, kind := "glass", icon_path := "", font_size := 22) -> Button:
	var b := Button.new()
	b.size = size
	b.custom_minimum_size = size
	var st: StyleBoxFlat
	var col := Color.WHITE
	match kind:
		"primary":
			st = sb(Color(0.98, 0.76, 0.12), Color(1.0, 0.9, 0.5, 0.9), 2, 6, Color(0, 0, 0, 0.35), 6)
			col = Color(0.1, 0.08, 0.03)
		"light":
			st = sb(Color(0.92, 0.92, 0.94), Color(1, 1, 1), 1, 6, Color(0, 0, 0, 0.4), 6)
			col = Color(0.06, 0.06, 0.07)
		"dark":
			st = sb(Color(0.02, 0.02, 0.03, 0.6), Color(1, 1, 1, 0.08), 1, 6)
		_:
			st = sb(Color(0.08, 0.1, 0.13, 0.82), Color(1, 1, 1, 0.16), 1, 6, Color(0, 0, 0, 0.35), 4)
	style_button(b, st)
	var lx := 10.0
	if icon_path != "":
		var isz := minf(size.y * 0.52, 34.0)
		var ic := icon(icon_path, Rect2(16, (size.y - isz) / 2, isz, isz), col)
		ic.name = "Icon"
		b.add_child(ic)
		lx = 16 + isz + 6
	var l := fill_label(label(text, font_size, 800, col, kind != "light"), Rect2(lx, -2, size.x - lx - 10, size.y))
	l.name = "Text"
	l.clip_text = true
	l.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
	b.add_child(l)
	parent.add_child(b)
	b.ready.connect(func(): press_fx(b), CONNECT_ONE_SHOT)
	return b

static func btn_text(b: Button, text: String) -> void:
	(b.get_node("Text") as Label).text = text

## Big framed picture (TextureRect cropped to cover).
static func picture(parent: Node, tex: Texture2D, rect: Rect2) -> TextureRect:
	var r := TextureRect.new()
	r.texture = tex
	r.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	r.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	r.position = rect.position
	r.size = rect.size
	r.clip_contents = true
	r.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(r)
	return r

## Styled slider (0..1 or custom range).
static func slider(parent: Node, value: float, min_v := 0.0, max_v := 1.0, step := 0.01) -> HSlider:
	var s := HSlider.new()
	s.min_value = min_v
	s.max_value = max_v
	s.step = step
	s.value = value
	s.focus_mode = Control.FOCUS_NONE
	var track := sb(Color(1, 1, 1, 0.14), Color.TRANSPARENT, 0, 3)
	track.content_margin_top = 4
	track.content_margin_bottom = 4
	var fill := sb(RED, Color.TRANSPARENT, 0, 3)
	fill.content_margin_top = 4
	fill.content_margin_bottom = 4
	s.add_theme_stylebox_override("slider", track)
	s.add_theme_stylebox_override("grabber_area", fill)
	s.add_theme_stylebox_override("grabber_area_highlight", fill)
	var knob := Image.create(30, 30, false, Image.FORMAT_RGBA8)
	for y in 30:
		for x in 30:
			var d := Vector2(x - 14.5, y - 14.5).length()
			knob.set_pixel(x, y, Color(1, 1, 1, clampf(13.0 - d, 0, 1)) if d < 10.5 or d > 12.5 else Color(RED_HI.r, RED_HI.g, RED_HI.b, clampf(13.5 - d, 0, 1)))
	var kt := ImageTexture.create_from_image(knob)
	s.add_theme_icon_override("grabber", kt)
	s.add_theme_icon_override("grabber_highlight", kt)
	parent.add_child(s)
	return s

## Segmented chooser: returns the HBoxContainer; cb(index) on change.
static func segments(parent: Node, options: Array, index: int, cb: Callable, w := 110.0, h := 46.0) -> HBoxContainer:
	var box := HBoxContainer.new()
	box.add_theme_constant_override("separation", 6)
	box.custom_minimum_size = Vector2(w * options.size() + 6 * (options.size() - 1), h)
	box.size = box.custom_minimum_size
	parent.add_child(box)
	var buttons: Array[Button] = []
	for i in options.size():
		var b := btn(box, str(options[i]), Vector2(w, h), "dark", "", 18)
		buttons.append(b)
	var paint := func(sel: int):
		for j in buttons.size():
			var on := j == sel
			var st := sb(Color(0.75, 0.58, 0.12, 0.95) if on else Color(0.02, 0.02, 0.03, 0.6), Color(1.0, 0.8, 0.24, 0.9) if on else Color(1, 1, 1, 0.1), 1, 5)
			style_button(buttons[j], st)
			ink(buttons[j], on)
	paint.call(index)
	for i in buttons.size():
		buttons[i].pressed.connect(func():
			paint.call(i)
			cb.call(i))
	return box

## Text on a selected (yellow) control turns dark so it stays readable.
static func ink(c: Control, on: bool) -> void:
	c.set_meta("ink_on", on)
	if not c.is_inside_tree() and not c.is_connected("ready", _ink_ready.bind(c)):
		c.ready.connect(_ink_ready.bind(c), CONNECT_ONE_SHOT)
	_ink_now(c, on)

static func _ink_ready(c: Control) -> void:
	_ink_now(c, bool(c.get_meta("ink_on", false)))

static func _ink_now(c: Control, on: bool) -> void:
	for l in c.find_children("*", "Label", true, false):
		var lb := l as Label
		if not lb.has_meta("ink_off"):
			lb.set_meta("ink_off", lb.get_theme_color("font_color"))
		lb.add_theme_color_override("font_color", Color(0.1, 0.08, 0.03) if on else lb.get_meta("ink_off"))
		lb.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0) if on else Color(0, 0, 0, 0.75))
	for t in c.find_children("*", "TextureRect", true, false):
		if (t as TextureRect).get_parent() == c:
			(t as TextureRect).self_modulate = Color(0.1, 0.08, 0.03) if on else Color.WHITE

## On/off switch.
static func toggle(parent: Node, on: bool, cb: Callable) -> Button:
	var b := Button.new()
	b.custom_minimum_size = Vector2(84, 40)
	b.toggle_mode = true
	b.button_pressed = on
	b.focus_mode = Control.FOCUS_NONE
	var knob := Panel.new()
	knob.size = Vector2(32, 32)
	knob.position = Vector2(48 if on else 4, 4)
	knob.mouse_filter = Control.MOUSE_FILTER_IGNORE
	knob.add_theme_stylebox_override("panel", sb(Color.WHITE, Color.TRANSPARENT, 0, 16, Color(0, 0, 0, 0.4), 3))
	var paint := func(v: bool):
		var st := sb(Color(0.78, 0.61, 0.13) if v else Color(1, 1, 1, 0.14), Color(1, 1, 1, 0.12), 1, 20)
		for n in ["normal", "hover", "pressed", "hover_pressed"]:
			b.add_theme_stylebox_override(n, st)
		b.add_theme_stylebox_override("focus", StyleBoxEmpty.new())
		if knob.is_inside_tree():
			knob.create_tween().tween_property(knob, "position:x", 48.0 if v else 4.0, 0.15).set_trans(Tween.TRANS_CUBIC)
		else:
			knob.position.x = 48.0 if v else 4.0
	paint.call(on)
	b.add_child(knob)
	b.toggled.connect(func(v):
		Game.play("click", -8.0)
		paint.call(v)
		cb.call(v))
	parent.add_child(b)
	return b

## Spinning loader.
class Spinner extends Control:
	func _process(d: float) -> void:
		rotation += d * 7.0
	func _draw() -> void:
		draw_arc(size / 2, size.x / 2 - 3, 0.0, PI * 1.5, 40, Color(1, 1, 1, 0.95), 4.0, true)
		draw_arc(size / 2, size.x / 2 - 3, PI * 1.5, TAU, 20, Color(0.9, 0.7, 0.16, 0.9), 4.0, true)

static func spinner(parent: Node, center: Vector2, d := 64.0) -> Control:
	var s := Spinner.new()
	s.size = Vector2(d, d)
	s.pivot_offset = s.size / 2
	s.position = center - s.size / 2
	s.mouse_filter = Control.MOUSE_FILTER_IGNORE
	parent.add_child(s)
	return s

## Thin red accent line used on panel headers.
static func accent(parent: Node, rect: Rect2) -> void:
	grad_rect(parent, rect, [Color(0.7, 0.54, 0.1, 0), Color(0.95, 0.74, 0.15, 1), Color(1, 0.8, 0.75, 1), Color(0.95, 0.74, 0.15, 1), Color(0.7, 0.54, 0.1, 0)], [0.0, 0.25, 0.5, 0.75, 1.0])

## Full-body operator standing on the hangar platform (stage coordinates).
static func operator(stage: Control, gender: String, center_x := 836.0, feet_y := 752.0, height := 640.0) -> TextureRect:
	var holder := Control.new()
	holder.mouse_filter = Control.MOUSE_FILTER_IGNORE
	stage.add_child(holder)
	var sh := TextureRect.new()
	sh.texture = soft_dot()
	sh.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	sh.size = Vector2(300, 46)
	sh.position = Vector2(center_x - 150, feet_y - 26)
	sh.modulate = Color(0, 0, 0, 0.75)
	sh.mouse_filter = Control.MOUSE_FILTER_IGNORE
	holder.add_child(sh)
	var op := TextureRect.new()
	op.texture = load("res://assets/lobby/op_%s.png" % ("female" if gender == "f" else "male"))
	op.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	op.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_CENTERED
	op.size = Vector2(height * 0.42, height)
	op.position = Vector2(center_x - op.size.x / 2, feet_y - height)
	op.pivot_offset = Vector2(op.size.x / 2, op.size.y)
	op.mouse_filter = Control.MOUSE_FILTER_IGNORE
	holder.add_child(op)
	# idle breathing
	var tw := op.create_tween().set_loops()
	tw.tween_property(op, "scale", Vector2(1.004, 1.008), 1.8).set_trans(Tween.TRANS_SINE)
	tw.tween_property(op, "scale", Vector2.ONE, 1.8).set_trans(Tween.TRANS_SINE)
	return op

## Label added to parent at a position.
static func text_at(parent: Node, text: String, size: int, pos: Vector2, weight := 800, color := Color.WHITE) -> Label:
	var l := label(text, size, weight, color)
	l.position = pos
	parent.add_child(l)
	return l
