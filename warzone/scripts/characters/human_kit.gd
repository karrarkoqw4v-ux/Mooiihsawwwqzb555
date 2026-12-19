class_name HumanKit
extends RefCounted
## Realistic human operators built from rigged human bodies.
##
## A base is any humanoid glTF with Mixamo-style bone names ("mixamorig_Hips"
## or just "Hips"). At load time the kit:
##   1. retargets the soldier clips (Idle / Walk / Run from Soldier.glb) onto
##      the body: world-space rotation deltas on a T-pose aligned reference,
##      so A-pose and T-pose rigs both work and the hips travel is rescaled;
##   2. turns the clothing into the chosen camo (cloth shader keyed on the
##      bind-pose position, so the pattern runs across UV seams) and tucks
##      long hair under the helmet;
##   3. straps procedural tactical kit to the bones: high-cut helmet with
##      headset, NVG mount and tinted goggles, plate carrier with mag pouches,
##      radio and a WZ patch, belt, thigh holster, knee and elbow pads.
## The result looks like Soldier.glb to the rest of the game: a Node3D that
## faces -Z, carries an AnimationPlayer with Idle / Walk / Run and a skeleton
## whose bone names SoldierPose understands.

const ANIM_SRC := "res://assets/models/Soldier.glb"
const CLIPS := ["Idle", "Walk", "Run"]
const FPS := 30.0

## Base bodies. Positions are in the body's own bind space (metres, +Z front).
const BASES := {
	"m": {
		"model": "res://assets/characters/human_m.glb",
		"hide": ["Wolf3D_Headwear"],
		"cloth": {"Wolf3D_Outfit_Top": 0, "Wolf3D_Outfit_Bottom": 0, "Wolf3D_Outfit_Footwear": 2},
		"top_cut": 0.86,
		"head_c": Vector3(0, 1.705, 0.03), "head_r": Vector3(0.095, 0.12, 0.115),
		"eye_y": 1.726, "chest_y": 1.29, "chest_w": 0.205, "chest_d": 0.125, "chest_z": 0.0,
		"hip_y": 0.99, "hip_w": 0.175, "hip_d": 0.13,
		"knee_y": 0.53, "knee_x": 0.125, "knee_z": 0.04,
		"scale": 1.0,
	},
	"f": {
		"model": "res://assets/characters/human_f.glb",
		"hide": [],
		"cloth": {"Ch03": 1},
		"top_cut": -1.0,
		"head_c": Vector3(0, 1.47, -0.01), "head_r": Vector3(0.125, 0.15, 0.135),
		"eye_y": 1.47, "chest_y": 1.17, "chest_w": 0.15, "chest_d": 0.105, "chest_z": 0.0,
		"hip_y": 0.97, "hip_w": 0.14, "hip_d": 0.11,
		"knee_y": 0.5, "knee_x": 0.1, "knee_z": 0.03,
		"scale": 1.06,
	},
}

## Colours for outfits that are pure texture on the robot (amount 0).
const DESERT := {"c_dark": Color(0.16, 0.13, 0.09), "c_mid": Color(0.4, 0.34, 0.23), "c_light": Color(0.62, 0.55, 0.4), "camo": 1.0, "camo_a": Color(0.28, 0.24, 0.15), "camo_b": Color(0.5, 0.42, 0.28), "c_accent": Color(0.85, 0.65, 0.1)}

static var _src: Node3D
static var _src_skel: Skeleton3D
static var _src_anim: AnimationPlayer
static var _libs := {}
static var _cloth_shader: Shader

# ======================================================================= build
static func is_human(id: String) -> bool:
	return BASES.has(id)

## Builds a complete operator for base "m" or "f".
static func build(base_id: String, tactical := false) -> Node3D:
	var b: Dictionary = BASES.get(base_id, BASES.m)
	var root := Node3D.new()
	root.name = "Operator"
	root.set_meta("human", base_id)
	var body: Node3D = (load(b.model) as PackedScene).instantiate()
	body.name = "Body"
	# bodies face +Z, the game wants -Z
	body.rotation.y = PI
	body.scale = Vector3.ONE * float(b.scale)
	root.add_child(body)
	for ap in body.find_children("*", "AnimationPlayer", true, false):
		ap.get_parent().remove_child(ap)
		ap.free()
	var skel: Skeleton3D = body.find_children("*", "Skeleton3D", true, false)[0]
	for n in (b.hide if tactical else []):
		var h := body.find_child(n, true, false)
		if h:
			h.queue_free()
	# animations
	var anim := AnimationPlayer.new()
	anim.name = "AnimationPlayer"
	root.add_child(anim)
	var lib := _library(base_id, body, skel, root)
	anim.add_animation_library("", lib)
	# clothing
	var mats := []
	for mi in body.find_children("*", "MeshInstance3D", true, false):
		var m: MeshInstance3D = mi
		m.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		if tactical and b.cloth.has(String(m.name)):
			mats.append(_dress(m, int(b.cloth[String(m.name)]), b))
	root.set_meta("cloth_mats", mats)
	# kit
	if tactical:
		root.set_meta("gear_mats", _build_kit(b, body, skel))
		apply_palette(root, MULTICAM, Color(0.95, 0.62, 0.2), 0.15)
	return root

## Battle uniform: olive / khaki multicam, tan gear, amber shooting glasses.
const MULTICAM := {"c_dark": Color(0.2, 0.2, 0.14), "c_mid": Color(0.42, 0.4, 0.29), "c_light": Color(0.66, 0.6, 0.46), "camo": 1.0, "camo_a": Color(0.3, 0.32, 0.2), "camo_b": Color(0.55, 0.46, 0.32), "c_accent": Color(0.85, 0.65, 0.1), "rough": 0.9}

## Recolours an operator for a look {outfit3d, visor}.
static func apply_look(root: Node3D, look: Dictionary) -> void:
	var o: Dictionary = Game.outfit3d(str(look.get("outfit3d", "blackops")))
	if float(o.get("amount", 0.0)) <= 0.0:
		o = DESERT
	var v: Dictionary = Game.visor(str(look.get("visor", "purple")))
	apply_palette(root, o, v.col, float(v.get("glow", 0.6)))

static func apply_palette(root: Node3D, o: Dictionary, vcol: Color, glow: float) -> void:
	for m in root.get_meta("cloth_mats", []):
		var sm: ShaderMaterial = m
		for k in ["c_dark", "c_mid", "c_light", "camo_a", "camo_b"]:
			if o.has(k):
				sm.set_shader_parameter(k, o[k])
		sm.set_shader_parameter("camo", float(o.get("camo", 0.0)))
		sm.set_shader_parameter("rough", float(o.get("rough", 0.8)))
		sm.set_shader_parameter("metal", minf(0.3, float(o.get("metal", 0.0))))
	var g: Dictionary = root.get_meta("gear_mats", {})
	if g.is_empty():
		return
	var cm: Color = o.get("c_mid", Color(0.1, 0.1, 0.1))
	var cd: Color = o.get("c_dark", Color(0.03, 0.03, 0.03))
	var cl: Color = o.get("c_light", Color(0.3, 0.3, 0.3))
	(g.shell as StandardMaterial3D).albedo_color = cm.lerp(cl, 0.25)
	(g.shell as StandardMaterial3D).metallic = minf(0.6, float(o.get("metal", 0.05)))
	(g.shell as StandardMaterial3D).roughness = float(o.get("rough", 0.7))
	(g.plate as StandardMaterial3D).albedo_color = cm
	(g.web as StandardMaterial3D).albedo_color = cd.lerp(cm, 0.35)
	(g.pad as StandardMaterial3D).albedo_color = cd.lerp(cm, 0.2)
	var ac: Color = o.get("c_accent", Color(0.95, 0.74, 0.15))
	(g.patch as StandardMaterial3D).albedo_color = ac
	(g.patch as StandardMaterial3D).emission = ac
	var vm: StandardMaterial3D = g.visor
	vm.albedo_color = Color(vcol.r, vcol.g, vcol.b, 0.7).darkened(0.35)
	vm.emission = vcol
	vm.emission_energy_multiplier = glow * 0.9

# ================================================================ retargeting
static func _norm(n: String) -> String:
	for p in ["mixamorig_", "mixamorig:", "mixamorig"]:
		if n.begins_with(p):
			return n.substr(p.length())
	return n

## Transform of `node` in the space of ancestor `root`.
static func _rel(root: Node, node: Node3D) -> Transform3D:
	var t := Transform3D.IDENTITY
	var n: Node = node
	while n != null and n != root:
		if n is Node3D:
			t = (n as Node3D).transform * t
		n = n.get_parent()
	return t

static func _order(sk: Skeleton3D) -> Array:
	var out := []
	var stack: Array = Array(sk.get_parentless_bones())
	stack.reverse()
	while not stack.is_empty():
		var i: int = stack.pop_back()
		out.append(i)
		var ch: Array = Array(sk.get_bone_children(i))
		ch.reverse()
		stack.append_array(ch)
	return out

## World (frame) transforms of every bone for the given local transforms.
static func _globals(sk: Skeleton3D, frame: Transform3D, order: Array, locals: Array) -> Array:
	var g := []
	g.resize(sk.get_bone_count())
	for i in order:
		var p := sk.get_bone_parent(i)
		g[i] = (frame if p < 0 else g[p] as Transform3D) * (locals[i] as Transform3D)
	return g

static func _q(t: Transform3D) -> Quaternion:
	return t.basis.orthonormalized().get_rotation_quaternion()

const PRIMARY := {"Arm": "ForeArm", "ForeArm": "Hand", "Hand": "HandMiddle1", "UpLeg": "Leg", "Leg": "Foot", "Shoulder": "Arm"}

static func _primary_child(n: String) -> String:
	for side in ["Left", "Right"]:
		if n.begins_with(side):
			var rest := n.substr(side.length())
			if PRIMARY.has(rest):
				return side + str(PRIMARY[rest])
			# fingers: HandIndex1 -> HandIndex2 ...
			if rest.begins_with("Hand") and rest.length() > 5 and rest.right(1).is_valid_int():
				var k := int(rest.right(1))
				if k < 3:
					return side + rest.left(rest.length() - 1) + str(k + 1)
	return ""

static func _ensure_src() -> void:
	if _src:
		return
	_src = (load(ANIM_SRC) as PackedScene).instantiate()
	_src_skel = _src.find_children("*", "Skeleton3D", true, false)[0]
	_src_anim = _src.find_child("AnimationPlayer", true, false)

static func _library(base_id: String, body: Node3D, dk: Skeleton3D, root: Node3D) -> AnimationLibrary:
	if _libs.has(base_id):
		return _libs[base_id]
	_ensure_src()
	var sk := _src_skel
	var s_frame := _rel(_src, sk)
	var s_order := _order(sk)
	var s_rest := []
	for i in sk.get_bone_count():
		s_rest.append(sk.get_bone_rest(i))
	var s_g0 := _globals(sk, s_frame, s_order, s_rest)
	var s_by := {}
	for i in sk.get_bone_count():
		s_by[_norm(sk.get_bone_name(i))] = i
	# destination, in the operator root frame (faces -Z like the source)
	var d_frame := _rel(root, dk)
	var d_order := _order(dk)
	var map := {}
	for j in dk.get_bone_count():
		var nn := _norm(dk.get_bone_name(j))
		if s_by.has(nn):
			map[j] = s_by[nn]
	var d_rest := []
	for j in dk.get_bone_count():
		d_rest.append(dk.get_bone_rest(j))
	# reference pose: destination rest with limbs swung onto the source's
	# rest directions (turns an A-pose into the source T-pose)
	var ref_q := []
	ref_q.resize(dk.get_bone_count())
	var ref_pos := []
	ref_pos.resize(dk.get_bone_count())
	for j in d_order:
		var p := dk.get_bone_parent(j)
		var pq: Quaternion = _q(d_frame) if p < 0 else ref_q[p]
		var c: Quaternion = pq * (d_rest[j] as Transform3D).basis.orthonormalized().get_rotation_quaternion()
		var nn := _norm(dk.get_bone_name(j))
		var child := _primary_child(nn)
		if map.has(j) and child != "" and s_by.has(child):
			var cj := dk.find_bone(dk.get_bone_name(j).replace(nn, child))
			if cj >= 0 and dk.get_bone_parent(cj) == j:
				var dd: Vector3 = (c * (d_rest[cj] as Transform3D).origin).normalized()
				var sd: Vector3 = ((s_g0[s_by[child]] as Transform3D).origin - (s_g0[map[j]] as Transform3D).origin).normalized()
				if dd.length() > 0.5 and sd.length() > 0.5:
					c = Quaternion(dd, sd) * c
		ref_q[j] = c
	var d_g0 := _globals(dk, d_frame, d_order, d_rest)
	var hips_d := -1
	var hips_s: int = s_by.get("Hips", -1)
	for j in map:
		if map[j] == hips_s:
			hips_d = j
	var ratio := 1.0
	if hips_d >= 0 and hips_s >= 0:
		ratio = (d_g0[hips_d] as Transform3D).origin.y / maxf(0.01, (s_g0[hips_s] as Transform3D).origin.y)
	var skel_path := String(root.get_path_to(dk))
	var lib := AnimationLibrary.new()
	for clip in CLIPS:
		if not _src_anim.has_animation(clip):
			continue
		var src: Animation = _src_anim.get_animation(clip)
		# which source bone each track drives
		var rtracks := {}
		var ptracks := {}
		for t in src.get_track_count():
			var bn := String(src.track_get_path(t).get_concatenated_subnames())
			var bi := sk.find_bone(bn)
			if bi < 0:
				continue
			if src.track_get_type(t) == Animation.TYPE_ROTATION_3D:
				rtracks[bi] = t
			elif src.track_get_type(t) == Animation.TYPE_POSITION_3D:
				ptracks[bi] = t
		var out := Animation.new()
		out.length = src.length
		out.loop_mode = Animation.LOOP_LINEAR
		var otr := {}
		for j in map:
			var tr := out.add_track(Animation.TYPE_ROTATION_3D)
			out.track_set_path(tr, NodePath(skel_path + ":" + dk.get_bone_name(j)))
			otr[j] = tr
		var hip_tr := -1
		if hips_d >= 0:
			hip_tr = out.add_track(Animation.TYPE_POSITION_3D)
			out.track_set_path(hip_tr, NodePath(skel_path + ":" + dk.get_bone_name(hips_d)))
		var frames := maxi(2, int(ceil(src.length * FPS)) + 1)
		for f in frames:
			var t := minf(src.length, f / FPS)
			var loc := s_rest.duplicate()
			for bi in rtracks:
				var tf: Transform3D = loc[bi]
				loc[bi] = Transform3D(Basis(src.rotation_track_interpolate(rtracks[bi], t)), tf.origin)
			for bi in ptracks:
				var tf2: Transform3D = loc[bi]
				loc[bi] = Transform3D(tf2.basis, src.position_track_interpolate(ptracks[bi], t))
			var g := _globals(sk, s_frame, s_order, loc)
			var dq := []
			dq.resize(dk.get_bone_count())
			for j in d_order:
				var p := dk.get_bone_parent(j)
				var pw: Quaternion = _q(d_frame) if p < 0 else dq[p]
				var pr: Quaternion = _q(d_frame) if p < 0 else ref_q[p]
				var w: Quaternion
				if map.has(j):
					var si: int = map[j]
					w = _q(g[si]) * _q(s_g0[si]).inverse() * (ref_q[j] as Quaternion)
				else:
					w = pw * (pr.inverse() * (ref_q[j] as Quaternion))
				dq[j] = w
				if otr.has(j):
					out.rotation_track_insert_key(otr[j], t, (pw.inverse() * w).normalized())
			if hip_tr >= 0:
				var delta: Vector3 = ((g[hips_s] as Transform3D).origin - (s_g0[hips_s] as Transform3D).origin) * ratio
				var wp: Vector3 = (d_g0[hips_d] as Transform3D).origin + delta
				var p2 := dk.get_bone_parent(hips_d)
				var par: Transform3D = d_frame if p2 < 0 else d_g0[p2]
				out.position_track_insert_key(hip_tr, t, par.affine_inverse() * wp)
		lib.add_animation(clip, out)
	_libs[base_id] = lib
	return lib

# =================================================================== clothing
const CLOTH_SHADER := """
shader_type spatial;
// mode 0: garment, 1: single-texture body (classify by colour), 2: boots
uniform int mode = 0;
uniform sampler2D albedo_tex : source_color, filter_linear_mipmap;
uniform sampler2D normal_tex : hint_normal, filter_linear_mipmap;
uniform bool has_normal = false;
uniform vec3 c_dark : source_color = vec3(0.02);
uniform vec3 c_mid : source_color = vec3(0.06);
uniform vec3 c_light : source_color = vec3(0.15);
uniform float camo = 0.0;
uniform vec3 camo_a : source_color = vec3(0.1);
uniform vec3 camo_b : source_color = vec3(0.2);
uniform vec3 boot : source_color = vec3(0.36, 0.27, 0.17);
uniform float rough = 0.8;
uniform float metal = 0.0;
uniform float top_cut = -1.0;
// hair is pulled in to this skull ellipsoid (tucked under the helmet)
uniform bool tuck = false;
uniform vec3 head_c = vec3(0.0, -10.0, 0.0);
uniform vec3 head_r = vec3(0.1);
uniform float shirt_y0 = 0.0;
uniform float shirt_y1 = 0.0;
uniform float shirt_x = 0.0;
varying vec3 bind;

float hash(vec3 p) { return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float noise(vec3 p) {
	vec3 i = floor(p); vec3 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	float a = mix(mix(hash(i), hash(i + vec3(1,0,0)), f.x), mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y);
	float b = mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x), mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y);
	return mix(a, b, f.z);
}
float fbm(vec3 p) { return noise(p) * 0.6 + noise(p * 2.3) * 0.3 + noise(p * 5.1) * 0.1; }
vec3 hsv(vec3 c) {
	vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
	vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
	vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
	float d = q.x - min(q.w, q.y);
	return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + 1e-10)), d / (q.x + 1e-10), q.x);
}

void vertex() {
	bind = CUSTOM0.xyz;
	vec3 d = (bind - head_c) / head_r;
	float k = length(d);
	if (tuck && bind.y > head_c.y - head_r.y * 0.35 && k > 1.0) {
		// skin and clothes are left alone; this only catches hair volume
		vec3 inside = head_c + d / k * head_r;
		VERTEX += inside - bind;
	}
}

vec3 camo_col(float l) {
	vec3 pal = l < 0.35 ? mix(c_dark, c_mid, l / 0.35) : mix(c_mid, c_light, clamp((l - 0.35) / 0.55, 0.0, 1.0));
	if (camo > 0.0) {
		vec3 q = bind * 7.0;
		float n1 = fbm(q);
		float n2 = fbm(q * 1.6 + 4.3);
		vec3 cc = n2 > 0.5 ? camo_b : camo_a;
		pal = mix(pal, cc * (0.75 + l * 0.6), camo * step(0.5, n1));
	}
	return pal;
}

void fragment() {
	if (top_cut > 0.0 && bind.y < top_cut) {
		discard;
	}
	vec3 o = texture(albedo_tex, UV).rgb;
	float l = dot(o, vec3(0.3, 0.59, 0.11));
	vec3 c = o;
	float r = rough;
	if (mode == 0) {
		c = camo_col(clamp(l * 1.4, 0.0, 1.0));
	} else if (mode == 2) {
		c = boot * (0.45 + l * 1.3);
		r = 0.7;
	} else {
		vec3 h = hsv(o);
		bool skin = h.x < 0.11 && h.y > 0.22 && h.y < 0.8 && h.z > 0.1 && h.z < 0.85;
		bool hair = h.z < 0.22 && bind.y > head_c.y - head_r.y * 0.2;
		if (bind.y < 0.16) {
			c = boot * (0.4 + l * 0.9);
			r = 0.7;
		} else if (skin && bind.y > shirt_y0 && bind.y < shirt_y1 && abs(bind.x) < shirt_x) {
			c = camo_col(0.3 + l * 0.4);
		} else if (skin || hair) {
			c = o;
			r = skin ? 0.55 : 0.6;
		} else if (h.y > 0.45 && h.x > 0.1 && h.x < 0.22) {
			c = camo_col(clamp(l * 1.0, 0.0, 1.0));
		} else if (bind.y > head_c.y - head_r.y) {
			c = mix(vec3(0.03), o, 0.25);
		} else {
			c = camo_col(clamp(l * 0.8, 0.0, 1.0)) * 0.8;
		}
	}
	ALBEDO = c;
	ROUGHNESS = r;
	METALLIC = metal;
	if (has_normal) {
		NORMAL_MAP = texture(normal_tex, UV).rgb;
	}
}
"""

static func _dress(m: MeshInstance3D, mode: int, b: Dictionary) -> ShaderMaterial:
	var mesh := m.mesh
	var out := ArrayMesh.new()
	var mat := ShaderMaterial.new()
	if _cloth_shader == null:
		_cloth_shader = Shader.new()
		_cloth_shader.code = CLOTH_SHADER
	mat.shader = _cloth_shader
	for s in mesh.get_surface_count():
		var arr := mesh.surface_get_arrays(s)
		var v: PackedVector3Array = arr[Mesh.ARRAY_VERTEX]
		var cus := PackedFloat32Array()
		cus.resize(v.size() * 3)
		for i in v.size():
			cus[i * 3] = v[i].x
			cus[i * 3 + 1] = v[i].y
			cus[i * 3 + 2] = v[i].z
		arr[Mesh.ARRAY_CUSTOM0] = cus
		var fmt: int = mesh.surface_get_format(s)
		var flags: int = Mesh.ARRAY_CUSTOM_RGB_FLOAT << Mesh.ARRAY_FORMAT_CUSTOM0_SHIFT
		if fmt & Mesh.ARRAY_FLAG_USE_8_BONE_WEIGHTS:
			flags |= Mesh.ARRAY_FLAG_USE_8_BONE_WEIGHTS
		out.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr, [], {}, flags)
		var src := mesh.surface_get_material(s) as BaseMaterial3D
		if s == 0 and src:
			mat.set_shader_parameter("albedo_tex", src.albedo_texture)
			if src.normal_enabled and src.normal_texture:
				mat.set_shader_parameter("normal_tex", src.normal_texture)
				mat.set_shader_parameter("has_normal", true)
		out.surface_set_material(s, mat)
	m.mesh = out
	mat.set_shader_parameter("mode", mode)
	if String(m.name) == "Wolf3D_Outfit_Top":
		mat.set_shader_parameter("top_cut", float(b.top_cut))
	if mode == 1:
		mat.set_shader_parameter("tuck", true)
		mat.set_shader_parameter("head_c", b.head_c)
		mat.set_shader_parameter("head_r", b.head_r)
		mat.set_shader_parameter("shirt_y0", float(b.hip_y) - 0.08)
		mat.set_shader_parameter("shirt_y1", float(b.chest_y) + 0.05)
		mat.set_shader_parameter("shirt_x", float(b.chest_w) + 0.03)
	return mat

# ======================================================================== kit
static func _mat(c: Color, rough := 0.8, metal := 0.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = rough
	m.metallic = metal
	return m

## A node that follows `bone` and whose local frame is the body's bind space
## (so kit is placed with bind-space coordinates).
static func _mount(skel: Skeleton3D, body: Node3D, bone: String) -> Node3D:
	var bi := skel.find_bone(bone)
	if bi < 0:
		bi = skel.find_bone("mixamorig_" + bone)
	var at := BoneAttachment3D.new()
	at.name = "Kit_" + bone
	at.bone_name = skel.get_bone_name(bi)
	skel.add_child(at)
	var holder := Node3D.new()
	# the skin's bind pose maps mesh (bind) space into the bone's space
	holder.transform = skel.get_bone_global_rest(bi).affine_inverse()
	for mi in body.find_children("*", "MeshInstance3D", true, false):
		var sk: Skin = (mi as MeshInstance3D).skin
		if sk == null:
			continue
		var found := false
		for k in sk.get_bind_count():
			if sk.get_bind_name(k) == at.bone_name or (sk.get_bind_name(k) == &"" and sk.get_bind_bone(k) == bi):
				holder.transform = sk.get_bind_pose(k)
				found = true
				break
		if found:
			break
	at.add_child(holder)
	return holder

static func _part(parent: Node3D, mesh: Mesh, pos: Vector3, mat: Material, rot := Vector3.ZERO, scl := Vector3.ONE) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	mi.mesh = mesh
	mi.material_override = mat
	mi.position = pos
	mi.rotation_degrees = rot
	mi.scale = scl
	parent.add_child(mi)
	return mi

static func _box(s: Vector3) -> BoxMesh:
	var b := BoxMesh.new()
	b.size = s
	return b

static func _caps(r: float, h: float) -> CapsuleMesh:
	var c := CapsuleMesh.new()
	c.radius = r
	c.height = h
	c.radial_segments = 12
	c.rings = 4
	return c

static func _cyl(r: float, h: float, seg := 16) -> CylinderMesh:
	var c := CylinderMesh.new()
	c.top_radius = r
	c.bottom_radius = r
	c.height = h
	c.radial_segments = seg
	c.rings = 1
	return c

## Curved goggle lens around the eye line.
static func _lens(radius: float, height: float, span_deg: float, thick := 0.0) -> ArrayMesh:
	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)
	var n := 14
	for i in n:
		var a0 := deg_to_rad(-span_deg + 2.0 * span_deg * i / n)
		var a1 := deg_to_rad(-span_deg + 2.0 * span_deg * (i + 1) / n)
		var r0 := radius + thick
		var p0 := Vector3(sin(a0) * r0, -height / 2, cos(a0) * r0)
		var p1 := Vector3(sin(a1) * r0, -height / 2, cos(a1) * r0)
		# lens bulges slightly in the middle
		var h0 := height / 2 * (1.0 - 0.25 * absf(sin(a0)))
		var h1 := height / 2 * (1.0 - 0.25 * absf(sin(a1)))
		p0.y = -h0
		p1.y = -h1
		var q0 := Vector3(p0.x, h0, p0.z)
		var q1 := Vector3(p1.x, h1, p1.z)
		for v in [p0, q1, q0, p0, p1, q1]:
			var vv: Vector3 = v
			st.set_normal(Vector3(vv.x, 0, vv.z).normalized())
			st.add_vertex(vv)
	return st.commit()

static func _build_kit(b: Dictionary, body: Node3D, skel: Skeleton3D) -> Dictionary:
	var g := {
		"shell": _mat(Color(0.08, 0.08, 0.09), 0.65, 0.05),
		"plate": _mat(Color(0.06, 0.06, 0.065), 0.85),
		"web": _mat(Color(0.03, 0.03, 0.035), 0.9),
		"pad": _mat(Color(0.04, 0.04, 0.045), 0.7),
		"metal": _mat(Color(0.12, 0.12, 0.13), 0.35, 0.8),
		"patch": _mat(Color(0.95, 0.74, 0.15), 0.6),
		"visor": _mat(Color(0.5, 0.39, 0.1), 0.08, 0.6),
	}
	(g.patch as StandardMaterial3D).emission_enabled = true
	(g.patch as StandardMaterial3D).emission_energy_multiplier = 0.6
	var vm: StandardMaterial3D = g.visor
	vm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	vm.emission_enabled = true
	vm.cull_mode = BaseMaterial3D.CULL_DISABLED
	vm.rim_enabled = true
	vm.rim = 0.6
	var hc: Vector3 = b.head_c
	var hr: Vector3 = b.head_r
	# ---------------------------------------------------------------- helmet
	var head := _mount(skel, body, "Head")
	var shell := SphereMesh.new()
	shell.radius = 1.0
	shell.height = 1.0
	shell.is_hemisphere = true
	shell.radial_segments = 24
	shell.rings = 8
	var base_y := hc.y + hr.y * 0.12
	_part(head, shell, Vector3(hc.x, base_y, hc.z - hr.z * 0.06), g.shell, Vector3.ZERO, Vector3(hr.x * 1.3, hr.y * 0.95, hr.z * 1.24))
	# rim + side rails (ARC style)
	_part(head, _cyl(1.0, 0.014, 24), Vector3(hc.x, base_y + 0.006, hc.z - hr.z * 0.06), g.web, Vector3.ZERO, Vector3(hr.x * 1.32, 1, hr.z * 1.26))
	for sx in [-1.0, 1.0]:
		_part(head, _box(Vector3(0.012, 0.024, hr.z * 1.5)), Vector3(sx * hr.x * 1.3, base_y + 0.02, hc.z - hr.z * 0.1), g.metal, Vector3(0, 0, -sx * 12))
		# headset ear cup + boom mic on the left
		_part(head, _cyl(hr.x * 0.42, 0.035), Vector3(sx * hr.x * 1.08, hc.y - hr.y * 0.22, hc.z - hr.z * 0.05), g.pad, Vector3(0, 0, 90))
		_part(head, _cyl(hr.x * 0.28, 0.01), Vector3(sx * (hr.x * 1.08 + 0.02), hc.y - hr.y * 0.22, hc.z - hr.z * 0.05), g.metal, Vector3(0, 0, 90))
	var mic := _part(head, _caps(0.006, 0.12), Vector3(-hr.x * 0.95, hc.y - hr.y * 0.48, hc.z + hr.z * 0.45), g.web, Vector3(70, 25, 0))
	mic.name = "Mic"
	_part(head, _caps(0.011, 0.03), Vector3(-hr.x * 0.55, hc.y - hr.y * 0.62, hc.z + hr.z * 0.92), g.web, Vector3(0, 0, 90))
	# NVG shroud + strap
	_part(head, _box(Vector3(0.05, 0.045, 0.022)), Vector3(hc.x, base_y + hr.y * 0.28, hc.z + hr.z * 1.2), g.metal, Vector3(-18, 0, 0))
	_part(head, _box(Vector3(hr.x * 2.7, 0.018, 0.012)), Vector3(hc.x, base_y + hr.y * 0.55, hc.z - hr.z * 1.12), g.web)
	# velcro patch with the purple WZ mark on the back
	_part(head, _box(Vector3(0.05, 0.03, 0.006)), Vector3(hc.x, base_y + hr.y * 0.45, hc.z - hr.z * 1.18), g.patch, Vector3(18, 0, 0))
	# goggles: frame + tinted lens over the eyes
	var ey: float = b.eye_y
	var lr := hr.z * 1.0
	var lz := hc.z - hr.z * 0.05
	_part(head, _lens(lr + 0.004, 0.058, 62.0), Vector3(hc.x, ey + 0.004, lz), g.web)
	var lens := _part(head, _lens(lr + 0.012, 0.046, 56.0), Vector3(hc.x, ey + 0.004, lz), g.visor)
	lens.name = "visor"
	lens.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	var strap := _part(head, _cyl(1.0, 0.016, 20), Vector3(hc.x, ey + 0.01, hc.z - hr.z * 0.05), g.web, Vector3.ZERO, Vector3(hr.x * 1.12, 1, hr.z * 1.12))
	strap.name = "GoggleStrap"
	# ----------------------------------------------------------- plate carrier
	var chest := _mount(skel, body, "Spine2")
	var cy: float = b.chest_y
	var cw: float = b.chest_w
	var cd: float = b.chest_d
	var cz: float = b.chest_z
	var ph := cw * 1.45
	_part(chest, _box(Vector3(cw * 1.75, ph, 0.05)), Vector3(0, cy - ph * 0.2, cz + cd), g.plate, Vector3(-4, 0, 0))
	_part(chest, _box(Vector3(cw * 1.75, ph * 1.05, 0.05)), Vector3(0, cy - ph * 0.15, cz - cd), g.plate, Vector3(4, 0, 0))
	# shoulder straps
	for sx in [-1.0, 1.0]:
		_part(chest, _box(Vector3(0.055, 0.03, cd * 2.0)), Vector3(sx * cw * 0.55, cy + ph * 0.32, cz), g.web)
	# cummerbund
	_part(chest, _cyl(1.0, ph * 0.5, 20), Vector3(0, cy - ph * 0.48, cz), g.web, Vector3.ZERO, Vector3(cw * 0.98, 1, cd * 1.05))
	# triple mag pouch + admin pouch + radio
	for i in 3:
		var x := (i - 1) * cw * 0.5
		_part(chest, _box(Vector3(cw * 0.42, ph * 0.42, 0.06)), Vector3(x, cy - ph * 0.42, cz + cd + 0.05), g.web)
		_part(chest, _box(Vector3(cw * 0.4, 0.02, 0.065)), Vector3(x, cy - ph * 0.2, cz + cd + 0.052), g.pad)
	_part(chest, _box(Vector3(cw * 0.9, ph * 0.22, 0.035)), Vector3(0, cy + ph * 0.05, cz + cd + 0.035), g.web)
	var patch := _part(chest, _box(Vector3(0.07, 0.04, 0.006)), Vector3(cw * 0.42, cy + ph * 0.22, cz + cd + 0.03), g.patch)
	patch.name = "WZPatch"
	_part(chest, _box(Vector3(0.05, 0.12, 0.035)), Vector3(-cw * 0.55, cy + ph * 0.05, cz - cd - 0.04), g.web)
	_part(chest, _cyl(0.005, 0.22, 6), Vector3(-cw * 0.55, cy + ph * 0.28, cz - cd - 0.04), g.metal)
	# hydration / back panel
	_part(chest, _box(Vector3(cw * 1.2, ph * 0.75, 0.05)), Vector3(0, cy - ph * 0.1, cz - cd - 0.05), g.web)
	# --------------------------------------------------------------- belt kit
	var hips := _mount(skel, body, "Hips")
	var hy: float = b.hip_y
	_part(hips, _cyl(1.0, 0.055, 20), Vector3(0, hy, 0), g.web, Vector3.ZERO, Vector3(b.hip_w * 1.02, 1, b.hip_d * 1.05))
	_part(hips, _box(Vector3(0.06, 0.04, 0.012)), Vector3(0, hy, b.hip_d * 1.05), g.metal)
	for sx in [-1.0, 1.0]:
		_part(hips, _box(Vector3(0.045, 0.085, 0.05)), Vector3(sx * b.hip_w * 0.85, hy - 0.02, b.hip_d * 0.45), g.web, Vector3(0, sx * 35, 0))
	_part(hips, _box(Vector3(0.12, 0.08, 0.05)), Vector3(0, hy - 0.01, -b.hip_d * 1.02), g.web)
	# thigh holster on the right leg
	var thigh := _mount(skel, body, "RightUpLeg")
	_part(thigh, _box(Vector3(0.045, 0.16, 0.11)), Vector3(-b.hip_w * 1.0, hy - 0.2, 0.0), g.web)
	_part(thigh, _box(Vector3(0.03, 0.1, 0.035)), Vector3(-b.hip_w * 1.0 - 0.02, hy - 0.13, 0.03), g.pad)
	# -------------------------------------------------------- knee / elbow pads
	for side in ["Left", "Right"]:
		var sx := 1.0 if side == "Left" else -1.0
		var knee := _mount(skel, body, side + "Leg")
		_part(knee, _caps(0.055, 0.14), Vector3(sx * b.knee_x, b.knee_y, b.knee_z + 0.035), g.pad, Vector3(0, 0, 0), Vector3(1.0, 1.0, 0.55))
		_part(knee, _box(Vector3(0.12, 0.022, 0.1)), Vector3(sx * b.knee_x, b.knee_y + 0.06, b.knee_z), g.web)
		_part(knee, _box(Vector3(0.12, 0.022, 0.1)), Vector3(sx * b.knee_x, b.knee_y - 0.06, b.knee_z), g.web)
		# elbow pads sit on the forearm root
		var fa := skel.find_bone(side + "ForeArm")
		if fa < 0:
			fa = skel.find_bone("mixamorig_" + side + "ForeArm")
		if fa >= 0:
			var el := _mount(skel, body, side + "ForeArm")
			var ep := skel.get_bone_global_rest(fa).origin
			var ub := skel.get_bone_global_rest(skel.get_bone_parent(fa)).origin
			var dirv := (ep - ub).normalized()
			var pad := _part(el, _caps(0.045, 0.1), ep + dirv * 0.01 + Vector3(0, 0, -0.035), g.pad, Vector3.ZERO, Vector3(1.0, 1.0, 0.6))
			pad.basis = Basis(Quaternion(Vector3.UP, dirv)).scaled(Vector3(1.0, 1.0, 0.6))
	for p in body.find_children("Kit_*", "BoneAttachment3D", true, false):
		for mi in p.find_children("*", "MeshInstance3D", true, false):
			if mi.name != "visor":
				(mi as MeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
	return g
