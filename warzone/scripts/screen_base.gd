class_name ScreenBase
extends Control
## Full-screen key-art screen.
## `stage` is a 1672x941 layer that always matches the background art, so
## elements placed on it line up with the painting on every screen ratio.
## Wider/taller screens are filled with a blurred copy of the art behind it.
## `hud` is anchored to the real screen edges (version text, side buttons…).

var stage: Control
var bg: TextureRect
var hud: Control
var _fill: TextureRect
var _bg_mat: ShaderMaterial

const BLUR_SHADER := """
shader_type canvas_item;
uniform float radius = 0.03;
void fragment() {
	vec4 c = vec4(0.0);
	for (int x = -2; x <= 2; x++) {
		for (int y = -2; y <= 2; y++) {
			c += texture(TEXTURE, UV + vec2(float(x), float(y)) * radius * 0.5);
		}
	}
	COLOR = vec4(c.rgb / 25.0 * vec3(0.5, 0.52, 0.58), 1.0);
}
"""

const EDGE_SHADER := """
shader_type canvas_item;
uniform vec2 edge = vec2(0.0, 0.0);
void fragment() {
	vec4 c = texture(TEXTURE, UV);
	float a = 1.0;
	if (edge.x > 0.0) { a *= smoothstep(0.0, edge.x, UV.x) * smoothstep(1.0, 1.0 - edge.x, UV.x); }
	if (edge.y > 0.0) { a *= smoothstep(0.0, edge.y, UV.y) * smoothstep(1.0, 1.0 - edge.y, UV.y); }
	COLOR = vec4(c.rgb, c.a * a);
}
"""

func setup(tex: Texture2D) -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	_fill = TextureRect.new()
	_fill.texture = tex
	_fill.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	_fill.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
	_fill.set_anchors_preset(Control.PRESET_FULL_RECT)
	_fill.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var fm := ShaderMaterial.new()
	fm.shader = Shader.new()
	fm.shader.code = BLUR_SHADER
	_fill.material = fm
	add_child(_fill)

	stage = Control.new()
	stage.size = Game.BASE
	stage.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(stage)

	bg = TextureRect.new()
	bg.texture = tex
	bg.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	bg.stretch_mode = TextureRect.STRETCH_SCALE
	bg.size = Game.BASE
	bg.pivot_offset = Game.BASE / 2
	bg.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_bg_mat = ShaderMaterial.new()
	_bg_mat.shader = Shader.new()
	_bg_mat.shader.code = EDGE_SHADER
	bg.material = _bg_mat
	stage.add_child(bg)

	hud = Control.new()
	hud.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(hud)

	resized.connect(_layout)
	_layout.call_deferred()

func _layout() -> void:
	var s: float = min(size.x / Game.BASE.x, size.y / Game.BASE.y)
	stage.scale = Vector2(s, s)
	stage.position = (size - Game.BASE * s) / 2.0
	var wide := size.x / size.y > Game.BASE.x / Game.BASE.y * 1.01
	var tall := size.y / size.x > Game.BASE.y / Game.BASE.x * 1.01
	_bg_mat.set_shader_parameter("edge", Vector2(0.05 if wide else 0.0, 0.06 if tall else 0.0))

## Slow cinematic zoom of the art (like a camera breathing).
func ken_burns(zoom := 1.05, period := 24.0) -> void:
	var tw := create_tween().set_loops()
	tw.tween_property(bg, "scale", Vector2(zoom, zoom), period / 2).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	tw.tween_property(bg, "scale", Vector2.ONE, period / 2).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)

func version_label() -> Label:
	var v := UI.label(Game.VERSION, 18, 500, Color(1, 1, 1, 0.85))
	v.anchor_top = 1.0
	v.anchor_bottom = 1.0
	v.offset_left = 26
	v.offset_right = 400
	v.offset_top = -56
	v.offset_bottom = -26
	hud.add_child(v)
	return v
