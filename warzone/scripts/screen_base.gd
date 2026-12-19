class_name ScreenBase
extends Control
## Full-screen key-art screen.
## `stage` is a 1672x941 layer that always matches the background art, so
## elements placed on it line up with the painting on every screen ratio.
## On other screen ratios the art is scaled to cover the screen and cropped.
## `hud` is anchored to the real screen edges (version text, side buttons…).

var stage: Control
var bg: TextureRect
var hud: Control

## Vertical focus when the art is cropped on wide phones:
## 0 = keep the top, 0.5 = centre, 1 = keep the bottom.
var focus_y := 0.5

func setup(tex: Texture2D) -> void:
	set_anchors_preset(Control.PRESET_FULL_RECT)
	clip_contents = true
	var black := ColorRect.new()
	black.color = Color.BLACK
	black.set_anchors_preset(Control.PRESET_FULL_RECT)
	black.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(black)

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
	stage.add_child(bg)

	hud = Control.new()
	hud.set_anchors_preset(Control.PRESET_FULL_RECT)
	hud.mouse_filter = Control.MOUSE_FILTER_IGNORE
	add_child(hud)

	resized.connect(_layout)
	_layout.call_deferred()

## The art always fills the whole screen (no side bars): it is scaled to cover
## and the overflow is cropped, keeping `focus_y` in view.
func _layout() -> void:
	var s: float = max(size.x / Game.BASE.x, size.y / Game.BASE.y)
	stage.scale = Vector2(s, s)
	var extra := Game.BASE * s - size
	stage.position = Vector2(-extra.x / 2.0, -extra.y * focus_y)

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
