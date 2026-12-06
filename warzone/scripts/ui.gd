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
	p.color_ramp = gradient([Color(1, 0.9, 0.6, 0), Color(1, 0.62, 0.22, 1), Color(1, 0.35, 0.08, 0.9), Color(0.8, 0.12, 0.04, 0)], [0.0, 0.12, 0.6, 1.0])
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
