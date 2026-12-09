class_name InteractableDoor
extends Node3D
## A hinged door leaf that opens and closes smoothly, with collision that moves
## WITH the leaf (AnimatableBody3D, synced to physics), so a closed door blocks
## soldiers and bullets and an open one lies flat against the wall.
##
## Local frame (set by WorldBuilder from HouseBuilder's door_specs): origin at
## the bottom-centre of the opening, in the middle of the wall; +X runs along
## the wall, +Z is side A (outside for exterior doors).
##
##   * the player toggles it with the interact button (battle.gd);
##   * bots open it automatically when they walk up to it (Area3D);
##   * exterior doors always swing inward, interior doors swing away from
##     whoever opens them.

signal toggled(is_open: bool)

const OPEN_ANGLE := 1.62      # ≈ 93°
const SPEED := 3.4            # rad / s  (≈ 0.5 s to open)
const LEAF_T := 0.05

var width := 1.1
var height := 2.2
var exterior := true
var angle := 0.0
var target := 0.0
var leaf: AnimatableBody3D
var sensor: Area3D

static var _mesh_cache := {}

## Call before adding to the tree.
func setup(w: float, h: float, ext: bool, start_open: bool) -> InteractableDoor:
	width = w
	height = h
	exterior = ext
	if start_open:
		target = OPEN_ANGLE
		angle = OPEN_ANGLE
	return self

func _ready() -> void:
	var fw := HouseBuilder.FRAME
	var lw := width - 2 * fw - 0.01
	var lh := height - fw - 0.01
	leaf = AnimatableBody3D.new()
	leaf.name = "Leaf"
	leaf.sync_to_physics = true
	leaf.collision_layer = 1
	leaf.collision_mask = 0
	var mi := MeshInstance3D.new()
	mi.mesh = _leaf_mesh(lw, lh)
	mi.position = Vector3(lw / 2, lh / 2, 0)
	mi.visibility_range_end = 160.0
	leaf.add_child(mi)
	var cs := CollisionShape3D.new()
	var bs := BoxShape3D.new()
	bs.size = Vector3(lw, lh, LEAF_T + 0.01)
	cs.shape = bs
	cs.position = mi.position
	leaf.add_child(cs)
	add_child(leaf)
	_apply()
	# bots open doors they walk up to
	sensor = Area3D.new()
	sensor.name = "Sensor"
	sensor.collision_layer = 0
	sensor.collision_mask = 2
	sensor.monitorable = false
	var ss := CollisionShape3D.new()
	var sb := BoxShape3D.new()
	sb.size = Vector3(width + 0.6, 2.0, 2.6)
	ss.shape = sb
	ss.position = Vector3(0, 1.0, 0)
	sensor.add_child(ss)
	add_child(sensor)
	sensor.body_entered.connect(_on_body_entered)
	set_physics_process(false)

## The leaf hangs on the left jamb; positive angles swing it to side B (-Z).
func _apply() -> void:
	leaf.transform = Transform3D(Basis(Vector3.UP, angle), Vector3(-width / 2 + HouseBuilder.FRAME, 0, 0))

func _physics_process(delta: float) -> void:
	angle = move_toward(angle, target, SPEED * delta)
	_apply()
	if is_equal_approx(angle, target):
		set_physics_process(false)

func is_open() -> bool:
	return target != 0.0

## World point in the middle of the opening at chest height (for prompts / AI).
func center() -> Vector3:
	return global_transform * Vector3(0, 1.1, 0)

## Opens away from `from` (a world position); exterior doors always open inward.
func open_from(from: Vector3) -> void:
	if exterior:
		target = OPEN_ANGLE
	else:
		var side := (global_transform.affine_inverse() * from).z
		target = OPEN_ANGLE if side >= 0.0 else -OPEN_ANGLE
	set_physics_process(true)
	toggled.emit(true)

func close() -> void:
	target = 0.0
	set_physics_process(true)
	toggled.emit(false)

func toggle(from: Vector3) -> void:
	if is_open():
		close()
	else:
		open_from(from)

func _on_body_entered(body: Node3D) -> void:
	if is_open():
		return
	if body is Soldier and not (body as Soldier).is_player:
		open_from(body.global_position)

## One shared mesh per leaf size: a wooden slab with raised panels on both
## faces and a handle on both sides near the free edge.
static func _leaf_mesh(lw: float, lh: float) -> Mesh:
	var key := "%.2f_%.2f" % [lw, lh]
	if _mesh_cache.has(key):
		return _mesh_cache[key]
	var b := MeshBuilder.new()
	b.box(Transform3D(), Vector3(lw, lh, LEAF_T), "wood", HouseBuilder.mat("wood"), false, 1.0)
	for sz in [-1.0, 1.0]:
		for py in [0.26, -0.22]:
			b.box(Transform3D(Basis(), Vector3(0, lh * py, sz * (LEAF_T / 2 + 0.006))), Vector3(lw - 0.24, lh * 0.36, 0.012), "wood_dark", HouseBuilder.mat("wood_dark"), false, 1.0)
		b.box(Transform3D(Basis(), Vector3(lw / 2 - 0.09, 1.0 - lh / 2, sz * (LEAF_T / 2 + 0.035))), Vector3(0.14, 0.025, 0.025), "metal", HouseBuilder.mat("metal"), false)
		b.box(Transform3D(Basis(), Vector3(lw / 2 - 0.09, 1.0 - lh / 2, sz * (LEAF_T / 2 + 0.015))), Vector3(0.05, 0.1, 0.03), "metal", HouseBuilder.mat("metal"), false)
	var out := ArrayMesh.new()
	for k in b.tools:
		var st: SurfaceTool = b.tools[k]
		st.generate_tangents()
		st.commit(out)
		out.surface_set_material(out.get_surface_count() - 1, b.mats[k])
	_mesh_cache[key] = out
	return out
