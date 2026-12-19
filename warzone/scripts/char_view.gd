extends SubViewportContainer
## Live 3D operator (skinned + animated) rendered with a transparent background
## so it stands on the painted platform. Drag to rotate, tap to make him turn.
## Outfits and visors are material variants of the same rig (Game.OUTFITS3D).

signal tapped

var vp: SubViewport
var pivot: Node3D
var model: Node3D
var anim: AnimationPlayer
var body_mat: ShaderMaterial
var visor_mat: StandardMaterial3D
var cam: Camera3D
var gender := "m"
var _drag := false
var _moved := 0.0
var _yaw := 0.0
var _yaw_target := 0.0
var _idle_t := 0.0

const BODY_SHADER := """
shader_type spatial;
uniform sampler2D albedo_tex : source_color, filter_linear_mipmap;
uniform sampler2D normal_tex : hint_normal, filter_linear_mipmap;
uniform bool has_normal = false;
uniform float amount = 0.0;
uniform vec3 c_dark : source_color = vec3(0.05);
uniform vec3 c_mid : source_color = vec3(0.12);
uniform vec3 c_light : source_color = vec3(0.25);
uniform vec3 c_accent : source_color = vec3(0.8, 0.1, 0.05);
uniform float camo = 0.0;
uniform vec3 camo_a : source_color = vec3(0.1);
uniform vec3 camo_b : source_color = vec3(0.2);
uniform float camo_scale = 9.0;
uniform float rough = 0.75;
uniform float metal = 0.05;

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
float noise(vec2 p) {
	vec2 i = floor(p); vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return noise(p) * 0.6 + noise(p * 2.3) * 0.3 + noise(p * 5.1) * 0.1; }

void fragment() {
	vec3 o = texture(albedo_tex, UV).rgb;
	float l = dot(o, vec3(0.3, 0.59, 0.11));
	vec3 pal = l < 0.35 ? mix(c_dark, c_mid, l / 0.35) : mix(c_mid, c_light, clamp((l - 0.35) / 0.55, 0.0, 1.0));
	if (camo > 0.0) {
		float n1 = fbm(UV * camo_scale);
		float n2 = fbm(UV * camo_scale * 1.7 + 4.3);
		vec3 cc = n2 > 0.5 ? camo_b : camo_a;
		pal = mix(pal, cc * (0.7 + l * 0.8), camo * step(0.48, n1) * smoothstep(0.18, 0.35, l));
	}
	float red = smoothstep(0.24, 0.42, o.r - max(o.g, o.b)) * step(0.3, o.r);
	vec3 recol = mix(pal, c_accent * (0.6 + l), red);
	ALBEDO = mix(o, recol, amount);
	ROUGHNESS = rough;
	METALLIC = metal;
	if (has_normal) { NORMAL_MAP = texture(normal_tex, UV).rgb; }
}
"""

func _ready() -> void:
	stretch = true
	mouse_filter = Control.MOUSE_FILTER_STOP
	vp = SubViewport.new()
	vp.transparent_bg = true
	vp.msaa_3d = Viewport.MSAA_4X if (Game.settings.get("aa", false) or int(Game.settings.get("gfx_quality", 1)) >= 2) else Viewport.MSAA_2X
	vp.scaling_3d_scale = [0.75, 1.0, 1.25][int(Game.settings.get("render_scale", 1))]
	vp.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	vp.own_world_3d = true
	add_child(vp)
	var env := WorldEnvironment.new()
	var e := Environment.new()
	e.background_mode = Environment.BG_CLEAR_COLOR
	e.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	e.ambient_light_color = Color(0.42, 0.5, 0.62)
	e.ambient_light_energy = 0.9
	e.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	e.tonemap_exposure = 1.05
	env.environment = e
	vp.add_child(env)
	# key light (cool moonlight from the open hangar door)
	var key := DirectionalLight3D.new()
	key_light = key
	key.rotation_degrees = Vector3(-32, -28, 0)
	key.light_color = Color(0.82, 0.88, 1.0)
	key.light_energy = 2.3
	key.shadow_enabled = int(Game.settings.get("shadow_q", 3)) > 0
	key.directional_shadow_max_distance = 12.0
	vp.add_child(key)
	# warm red rim lights from the platform strips
	for side in [-1.0, 1.0]:
		var rim := OmniLight3D.new()
		rim.position = Vector3(1.6 * side, 0.6, -1.2)
		rim.light_color = Color(1.0, 0.72, 0.42)
		rim.light_energy = 1.1
		rim.omni_range = 4.5
		vp.add_child(rim)
	# soft frontal fill so the armour reads in true colours
	var fill := DirectionalLight3D.new()
	fill.rotation_degrees = Vector3(-12, 20, 0)
	fill.light_color = Color(0.55, 0.85, 1.0)
	fill.light_energy = 0.7
	vp.add_child(fill)
	var under := OmniLight3D.new()
	under.position = Vector3(0, 0.15, 1.0)
	under.light_color = Color(1.0, 0.75, 0.45)
	under.light_energy = 0.35
	under.omni_range = 2.5
	vp.add_child(under)
	# shadow catcher on the painted platform
	var ground := MeshInstance3D.new()
	var pm := PlaneMesh.new()
	pm.size = Vector2(6, 6)
	ground.mesh = pm
	var fm := StandardMaterial3D.new()
	fm.shadow_to_opacity = true
	fm.albedo_color = Color(0, 0, 0, 1)
	ground.material_override = fm
	vp.add_child(ground)
	cam = Camera3D.new()
	cam.fov = 30
	cam.position = Vector3(0, 0.95 if cam_dist > 6.0 else 1.0, cam_dist)
	vp.add_child(cam)
	pivot = Node3D.new()
	vp.add_child(pivot)
	_load_model(Registry.character_for(Game.look()))
	gui_input.connect(_on_input)

var char_id := ""
var cam_dist := 5.2
var key_light: DirectionalLight3D

func _load_model(id := "soldier") -> void:
	if model and is_instance_valid(model):
		model.queue_free()
	body_mat = null
	visor_mat = null
	char_id = id
	model = Registry.instantiate_character(id)
	if not model.has_meta("human"):
		model.rotation_degrees.y = 180
	else:
		# HumanKit operators already face -Z; turn them to the camera
		model.rotation_degrees.y = 180
	pivot.add_child(model)
	if model.has_meta("human"):
		# real skin and cloth read far brighter than the dark armour the rig lights were set for
		model.scale = Vector3.ONE * 0.84
	var hum := model.has_meta("human")
	if key_light:
		key_light.light_energy = 0.75 if hum else 2.3
	for l in vp.get_children():
		if l is OmniLight3D:
			(l as OmniLight3D).light_energy = (0.45 if hum else 1.1) if (l as OmniLight3D).omni_range > 4.0 else (0.15 if hum else 0.35)
		elif l is DirectionalLight3D and l != key_light:
			(l as DirectionalLight3D).light_energy = 0.3 if hum else 0.7
	anim = model.find_child("AnimationPlayer", true, false)
	for n in ["Idle", "Walk", "Run"]:
		if anim and anim.has_animation(n):
			anim.get_animation(n).loop_mode = Animation.LOOP_LINEAR
	if anim:
		anim.play("Idle")
	for mi in model.find_children("*", "MeshInstance3D", true, false):
		var m: MeshInstance3D = mi
		m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		if model.has_meta("human"):
			continue
		var src := m.mesh.surface_get_material(0) as BaseMaterial3D
		if m.name.contains("visor"):
			visor_mat = StandardMaterial3D.new()
			visor_mat.albedo_color = Color(0.05, 0.05, 0.06)
			visor_mat.metallic = 0.9
			visor_mat.roughness = 0.15
			visor_mat.emission_enabled = true
			m.material_override = visor_mat
		else:
			body_mat = ShaderMaterial.new()
			body_mat.shader = Shader.new()
			body_mat.shader.code = BODY_SHADER
			if src:
				body_mat.set_shader_parameter("albedo_tex", src.albedo_texture)
				if src.normal_enabled and src.normal_texture:
					body_mat.set_shader_parameter("normal_tex", src.normal_texture)
					body_mat.set_shader_parameter("has_normal", true)
			m.material_override = body_mat

## Squad mates standing beside the operator (PUBG-style lobby).
var mates := {}

func set_mate(slot: int, id: String, pos: Vector3) -> void:
	if mates.has(slot) and is_instance_valid(mates[slot]):
		mates[slot].queue_free()
	mates.erase(slot)
	if id == "":
		return
	var m := Registry.instantiate_character(id)
	m.scale = Vector3.ONE * (0.84 if m.has_meta("human") else 0.92)
	m.position = pos
	# face the camera, turned slightly toward the leader
	m.rotation_degrees.y = 180 - signf(pos.x) * 12.0
	vp.add_child(m)
	for mi in m.find_children("*", "MeshInstance3D", true, false):
		(mi as MeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
	var ap: AnimationPlayer = m.find_child("AnimationPlayer", true, false)
	if ap and ap.has_animation("Idle"):
		ap.get_animation("Idle").loop_mode = Animation.LOOP_LINEAR
		ap.play("Idle")
		ap.seek(randf() * 1.5, true)
	mates[slot] = m

## Apply look: outfit id, visor id, gender.
func apply_look(look: Dictionary) -> void:
	var want := Registry.character_for(look)
	if want != char_id:
		_load_model(want)
	set_gender(str(look.get("gender", "m")))
	set_outfit(str(look.get("outfit3d", "desert")))
	set_visor(str(look.get("visor", "orange")))

func set_gender(g: String) -> void:
	gender = g
	# same armour rig, slimmer & shorter build for the female operator
	if model.has_meta("human"):
		return
	model.scale = Vector3(0.9, 0.95, 0.9) if g == "f" else Vector3.ONE

func set_outfit(id: String) -> void:
	var o: Dictionary = Game.outfit3d(id)
	if body_mat == null:
		return
	body_mat.set_shader_parameter("amount", o.get("amount", 1.0))
	for k in ["c_dark", "c_mid", "c_light", "c_accent", "camo_a", "camo_b"]:
		if o.has(k):
			body_mat.set_shader_parameter(k, o[k])
	body_mat.set_shader_parameter("camo", o.get("camo", 0.0))
	body_mat.set_shader_parameter("rough", o.get("rough", 0.75))
	body_mat.set_shader_parameter("metal", o.get("metal", 0.05))

func set_visor(id: String) -> void:
	var v: Dictionary = Game.visor(id)
	if visor_mat == null:
		return
	visor_mat.albedo_color = v.col.darkened(0.6)
	visor_mat.emission = v.col
	visor_mat.emission_energy_multiplier = v.get("glow", 0.6)

## Short walk-in-place to show off a new outfit, then back to idle.
func show_off() -> void:
	anim.play("Walk", 0.25)
	_yaw_target += TAU
	await get_tree().create_timer(1.6).timeout
	if is_instance_valid(anim):
		anim.play("Idle", 0.35)

func _on_input(e: InputEvent) -> void:
	if e is InputEventMouseButton and e.button_index == MOUSE_BUTTON_LEFT:
		_drag = e.pressed
		if e.pressed:
			_moved = 0.0
		elif _moved < 8.0:
			tapped.emit()
			show_off()
	elif e is InputEventMouseMotion and _drag:
		_moved += absf(e.relative.x)
		_yaw_target += e.relative.x * 0.012

func _process(d: float) -> void:
	_yaw = lerpf(_yaw, _yaw_target, minf(1.0, d * 8.0))
	pivot.rotation.y = _yaw
	# drift back to facing the camera when not touched
	if not _drag:
		_idle_t += d
		if _idle_t > 3.0:
			_yaw_target = lerpf(_yaw_target, roundf(_yaw_target / TAU) * TAU, d * 1.5)
	else:
		_idle_t = 0.0
