class_name CameraRig
extends RefCounted
## On-foot camera for the player: over-the-shoulder third person, eye-level
## first person, and aim-down-sights through the weapon's "Eye" marker.
##
##   * SPRING ARM: a sphere (r 0.22 m) is swept from the head to the right
##     shoulder and then back to the camera spot, against world + vehicles
##     (layers 1 | 4). The arm shortens instantly when something is in the way
##     and grows back slowly, so the camera never enters walls, doors or
##     furniture and never "pumps" in corridors;
##   * SMOOTH TOGGLE: switching first / third person blends over 0.22 s;
##     aiming blends into the sight over 0.12 s;
##   * STABLE PIVOT: eye height follows the stance smoothly, and the pivot's
##     height eases over steps / ledge snaps (on top of the body smoothing in
##     PlayerController), so stairs and kerbs don't shake the view;
##   * the helmet / head is hidden whenever the camera is at (or inside) the head.
##
## The battle keeps the look angles (cam_yaw / cam_pitch) and calls
## update_ground() once per frame while the player is on foot.

const TPP_OFFSET := Vector3(0.5, 0.32, 3.7)   # right, up, back from the head
const FPP_OFFSET := Vector3(0.0, 0.03, -0.14)  # just in front of the eyes
const EYE_H := [1.62, 1.20, 0.67]              # stand / crouch / prone
const PROBE_R := 0.22
const MASK := 1 | 4
const BLEND_TIME := 0.22
const ADS_TIME := 0.12
const ARM_GROW := 4.0                           # m/s the arm extends again
const PIVOT_RATE := 16.0
const PIVOT_MAX_LAG := 0.35

var blend := 0.0          # 0 = third person, 1 = first person
var ads := 0.0            # 0 = hip, 1 = through the sight
var arm := TPP_OFFSET.z
var eye := 1.62
var _pivot_y := INF
var _sphere := SphereShape3D.new()

func _init() -> void:
	_sphere.radius = PROBE_R

## Instantly match the current mode (after respawn / teleports).
func snap(fpp: bool) -> void:
	blend = 1.0 if fpp else 0.0
	ads = 0.0
	_pivot_y = INF
	arm = TPP_OFFSET.z

## Places `camera` for a soldier on foot. `rot` is the look basis (yaw +
## pitch), `sight` the weapon's Eye marker while aiming (or null).
func update_ground(camera: Camera3D, player: Soldier, rot: Basis, fpp: bool, sight: Node3D, delta: float) -> void:
	var stance: int = clampi(player.in_stance, 0, 2)
	eye = lerpf(eye, EYE_H[stance], minf(1.0, delta * 10.0))
	var foot := player.global_position
	var target_y := foot.y + eye + (player.motor.visual_dy if player.motor else 0.0)
	if _pivot_y == INF or absf(target_y - _pivot_y) > 3.0:
		_pivot_y = target_y                     # teleport / respawn: no smoothing
	else:
		_pivot_y = lerpf(_pivot_y, target_y, minf(1.0, delta * PIVOT_RATE))
		_pivot_y = clampf(_pivot_y, target_y - PIVOT_MAX_LAG, target_y + PIVOT_MAX_LAG)
	var pivot := Vector3(foot.x, _pivot_y, foot.z)
	# peek: the view slides out to the side the soldier leans to
	pivot += rot * Vector3(player.lean_amt * 0.5, -absf(player.lean_amt) * 0.06, 0)
	blend = move_toward(blend, 1.0 if fpp else 0.0, delta / BLEND_TIME)
	ads = move_toward(ads, 1.0 if sight != null else 0.0, delta / ADS_TIME)
	var fpp_pos := pivot + rot * FPP_OFFSET
	var tpp_pos := _arm_position(camera, pivot, rot, delta)
	var k := smoothstep(0.0, 1.0, blend)
	var pos := tpp_pos.lerp(fpp_pos, k)
	if sight != null or ads > 0.0:
		var sp: Vector3 = sight.global_position if sight != null else fpp_pos
		pos = pos.lerp(sp, smoothstep(0.0, 1.0, ads))
	camera.global_position = pos
	camera.global_basis = rot
	# hide the head when the camera is at / inside it
	player.hide_head = k > 0.5 or ads > 0.5 or pos.distance_to(pivot) < 0.55

## Spring arm: head → shoulder → camera spot, swept with a sphere.
func _arm_position(camera: Camera3D, pivot: Vector3, rot: Basis, delta: float) -> Vector3:
	var space := camera.get_world_3d().direct_space_state
	var shoulder := pivot + rot * Vector3(TPP_OFFSET.x, TPP_OFFSET.y, 0.0)
	shoulder = pivot + (shoulder - pivot) * _sweep(space, pivot, shoulder)
	var back := rot * Vector3(0, 0, TPP_OFFSET.z)
	var want := TPP_OFFSET.z * _sweep(space, shoulder, shoulder + back)
	if want < arm:
		arm = want                               # obstacle: pull in at once
	else:
		arm = minf(want, arm + ARM_GROW * delta)  # free again: ease back out
	return shoulder + back.normalized() * arm

## Fraction (0..1) of the way from `a` to `b` a probe sphere can travel.
func _sweep(space: PhysicsDirectSpaceState3D, a: Vector3, b: Vector3) -> float:
	var q := PhysicsShapeQueryParameters3D.new()
	q.shape = _sphere
	q.transform = Transform3D(Basis(), a)
	q.motion = b - a
	q.collision_mask = MASK
	var r := space.cast_motion(q)
	if r.is_empty():
		return 1.0
	return clampf(r[0], 0.0, 1.0)
