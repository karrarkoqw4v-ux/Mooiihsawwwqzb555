class_name MeshBuilder
extends RefCounted
## Merges many boxes into one mesh per material (few draw calls on phones)
## and collects their collision shapes into one StaticBody3D.
## UVs are in world metres / tile so textures keep the same scale everywhere.

var tools := {}        # material key -> SurfaceTool
var mats := {}         # material key -> Material
var shapes: Array = [] # [Transform3D, Shape3D]
var tile := 4.0

func _st(key: String, mat: Material) -> SurfaceTool:
	if not tools.has(key):
		var st := SurfaceTool.new()
		st.begin(Mesh.PRIMITIVE_TRIANGLES)
		tools[key] = st
		mats[key] = mat
	return tools[key]

## Box centred at xf.origin with full size `size`. collide adds a BoxShape3D.
func box(xf: Transform3D, size: Vector3, key: String, mat: Material, collide := true, uv_tile := -1.0) -> void:
	var st := _st(key, mat)
	var t := tile if uv_tile <= 0 else uv_tile
	var h := size / 2
	# faces: normal, u axis, v axis
	var faces := [
		[Vector3.RIGHT, Vector3.FORWARD, Vector3.DOWN],
		[Vector3.LEFT, Vector3.BACK, Vector3.DOWN],
		[Vector3.UP, Vector3.RIGHT, Vector3.BACK],
		[Vector3.DOWN, Vector3.RIGHT, Vector3.FORWARD],
		[Vector3.BACK, Vector3.RIGHT, Vector3.DOWN],
		[Vector3.FORWARD, Vector3.LEFT, Vector3.DOWN],
	]
	for f in faces:
		var n: Vector3 = f[0]
		var u: Vector3 = f[1]
		var v: Vector3 = f[2]
		var c := n * h
		var hu := (u * h).length()
		var hv := (v * h).length()
		var su := (u * size).length()
		var sv := (v * size).length()
		var p := [c - u * hu - v * hv, c + u * hu - v * hv, c + u * hu + v * hv, c - u * hu + v * hv]
		var uv := [Vector2(0, 0), Vector2(su / t, 0), Vector2(su / t, sv / t), Vector2(0, sv / t)]
		var nn := (xf.basis * n).normalized()
		for i in [0, 1, 2, 0, 2, 3]:
			st.set_normal(nn)
			st.set_uv(uv[i])
			st.add_vertex(xf * p[i])
	if collide:
		var s := BoxShape3D.new()
		s.size = size
		shapes.append([xf, s])

## One triangle facing `n` (winding is fixed automatically). UVs are a planar
## projection in metres / tile on the two axes the face is most aligned with.
func tri(a: Vector3, b: Vector3, c: Vector3, n: Vector3, key: String, mat: Material) -> void:
	var st := _st(key, mat)
	n = n.normalized()
	# Godot front faces: (b - a) x (c - a) must point away from n
	if (b - a).cross(c - a).dot(n) > 0.0:
		var tmp := b
		b = c
		c = tmp
	var ax := n.abs()
	var pu := Vector3.RIGHT
	var pv := Vector3.DOWN
	if ax.x >= ax.y and ax.x >= ax.z:
		pu = Vector3.FORWARD
	elif ax.y >= ax.x and ax.y >= ax.z:
		pv = Vector3.BACK
	for p in [a, b, c]:
		st.set_normal(n)
		st.set_uv(Vector2(p.dot(pu), p.dot(pv)) / tile)
		st.add_vertex(p)

## Flat convex polygon (points in order), split into a triangle fan.
func poly(pts: Array, n: Vector3, key: String, mat: Material) -> void:
	for i in range(1, pts.size() - 1):
		tri(pts[0], pts[i], pts[i + 1], n, key, mat)

func box_at(center: Vector3, size: Vector3, key: String, mat: Material, collide := true, yaw := 0.0) -> void:
	box(Transform3D(Basis(Vector3.UP, yaw), center), size, key, mat, collide)

func add_shape(xf: Transform3D, s: Shape3D) -> void:
	shapes.append([xf, s])

## Adds an arbitrary mesh's triangles (e.g. CylinderMesh) to a material bucket.
func mesh(xf: Transform3D, m: Mesh, key: String, mat: Material) -> void:
	var st := _st(key, mat)
	var arrays := m.surface_get_arrays(0)
	var verts: PackedVector3Array = arrays[Mesh.ARRAY_VERTEX]
	var norms: PackedVector3Array = arrays[Mesh.ARRAY_NORMAL]
	var uvs: PackedVector2Array = arrays[Mesh.ARRAY_TEX_UV]
	var idx: PackedInt32Array = arrays[Mesh.ARRAY_INDEX]
	var order: PackedInt32Array = idx if idx.size() > 0 else PackedInt32Array(range(verts.size()))
	for i in order:
		st.set_normal((xf.basis * norms[i]).normalized())
		st.set_uv(uvs[i] if uvs.size() > i else Vector2.ZERO)
		st.add_vertex(xf * verts[i])

func commit(parent: Node3D, name := "Built", vis_range := 0.0, shadows := true) -> StaticBody3D:
	for key in tools:
		var st: SurfaceTool = tools[key]
		st.generate_tangents()
		var mi := MeshInstance3D.new()
		mi.name = name + "_" + key
		mi.mesh = st.commit()
		mi.material_override = mats[key]
		mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if shadows else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		if vis_range > 0:
			mi.visibility_range_end = vis_range
			mi.visibility_range_end_margin = 30
			mi.visibility_range_fade_mode = GeometryInstance3D.VISIBILITY_RANGE_FADE_SELF
		parent.add_child(mi)
	var body: StaticBody3D = null
	if shapes.size() > 0:
		body = StaticBody3D.new()
		body.name = name + "_body"
		for s in shapes:
			var cs := CollisionShape3D.new()
			cs.transform = s[0]
			cs.shape = s[1]
			body.add_child(cs)
		parent.add_child(body)
	tools.clear()
	shapes.clear()
	return body
