class_name PlayerController
extends RefCounted
## Ground movement motor for every soldier (the player AND the bots use it, so
## everyone behaves the same on edges, stairs and slopes). Soldier._ground()
## computes the wanted velocity; this class moves the CharacterBody3D and keeps
## it stable:
##
##   * floor settings tuned for the 1.8 m / r 0.34 capsule:
##       floor_max_angle 46° (house stair ramps are 33°, rough terrain ≤ 40°)
##       floor_snap_length 0.45 on the ground, 0 while going up (jumps aren't
##       pulled back down), constant speed on slopes, no sliding when standing
##       wall_min_slide_angle 15° so you glide along walls / corners
##   * STEP-UP: kerbs, door steps and boxes up to 0.36 m are climbed smoothly
##     (test_move up → forward → down onto a walkable surface);
##   * LEDGE PROBE: a ray ahead of the feet measures the drop; crouched or
##     aiming soldiers stop at drops over 1.2 m instead of walking off;
##   * VISUAL SMOOTHING: when the body pops up a step or snaps down a ledge the
##     model (and the camera, via CameraRig) eases into place instead of
##     teleporting, so nothing jitters;
##   * LANDING: tracks the fall speed; `landed(speed)` fires on touchdown and a
##     hard landing slows you for a moment.

signal landed(impact_speed: float)

const FLOOR_MAX_DEG := 46.0
const SNAP := 0.45
const WALL_SLIDE_DEG := 15.0
const STEP_H := 0.36            # highest step climbed without jumping
const STEP_MIN := 0.04
const STEP_PROBE := 0.18        # how far ahead a step is looked for
const LEDGE_AHEAD := 0.22       # probe distance past the capsule radius
const LEDGE_GUARD := 1.2        # crouch/aim won't walk off drops higher than this
const HARD_LAND := 9.0          # m/s downward = hard landing
const POP := 0.12               # vertical jumps larger than this are smoothed

var body: CharacterBody3D
var radius := 0.34
var grounded := true
var floor_normal := Vector3.UP
var at_ledge := false
var ledge_drop := 0.0
var visual_dy := 0.0            # model offset easing back to 0 after steps / snaps
var last_step := 0.0
var fall_speed := 0.0           # fastest downward speed in the current air time
var hard_land_t := 0.0          # > 0 right after a hard landing (slower movement)
var _was_floor := true

func _init(b: CharacterBody3D, capsule_radius := 0.34) -> void:
	body = b
	radius = capsule_radius
	configure()

func configure() -> void:
	body.floor_max_angle = deg_to_rad(FLOOR_MAX_DEG)
	body.floor_snap_length = SNAP
	body.wall_min_slide_angle = deg_to_rad(WALL_SLIDE_DEG)
	body.floor_stop_on_slope = true
	body.floor_constant_speed = true
	body.floor_block_on_wall = true
	body.max_slides = 6
	body.safe_margin = 0.01

## Speed multiplier the soldier applies to its target speed (hard landings).
func speed_factor() -> float:
	return 0.55 if hard_land_t > 0.0 else 1.0

## Moves the body for one physics step. `wish` is the horizontal input
## direction (length 0..1); `guard_edges` stops at big drops (crouch / ADS).
## `cheap` skips the probes (far-away bots).
func move(delta: float, wish: Vector3, guard_edges := false, cheap := false) -> void:
	hard_land_t = maxf(0.0, hard_land_t - delta)
	var going_up := body.velocity.y > 0.5
	body.floor_snap_length = 0.0 if going_up else SNAP
	var dir := Vector3(wish.x, 0, wish.z)
	if not cheap and dir.length() > 0.1 and _was_floor:
		_probe_ledge(dir.normalized())
		if guard_edges and at_ledge and ledge_drop > LEDGE_GUARD:
			# edge protection: cancel the part of the motion that goes over the edge
			var d := dir.normalized()
			var hv := Vector3(body.velocity.x, 0, body.velocity.z)
			var into := hv.dot(d)
			if into > 0.0:
				hv -= d * into
				body.velocity.x = hv.x
				body.velocity.z = hv.z
	else:
		at_ledge = false
		ledge_drop = 0.0
	if not body.is_on_floor():
		fall_speed = maxf(fall_speed, -body.velocity.y)
	var y0 := body.global_position.y
	var pre := body.velocity
	body.move_and_slide()
	var on_floor := body.is_on_floor()
	# climb a low step the slide stopped us at
	if not cheap and on_floor and dir.length() > 0.1 and body.is_on_wall():
		_try_step(dir.normalized(), pre)
	on_floor = body.is_on_floor() or last_step > 0.0
	# smooth vertical pops while walking on the ground (step up, snap down)
	var dy := body.global_position.y - y0
	if on_floor and _was_floor and absf(dy) > POP and absf(dy) > absf(pre.y) * delta + 0.05:
		visual_dy = clampf(visual_dy - dy, -0.6, 0.6)
	visual_dy = move_toward(visual_dy, 0.0, delta * 2.4)
	# landing
	if on_floor and not _was_floor:
		var impact := fall_speed
		fall_speed = 0.0
		if impact > HARD_LAND:
			hard_land_t = 0.35
		landed.emit(impact)
	if on_floor:
		floor_normal = body.get_floor_normal() if body.is_on_floor() else floor_normal
	grounded = on_floor
	_was_floor = on_floor
	last_step = 0.0

## Up → forward → down: if all three test moves work and we land on a walkable
## surface no higher than STEP_H, move there.
func _try_step(dir: Vector3, pre_v: Vector3) -> void:
	var xf := body.global_transform
	var up := Vector3.UP * STEP_H
	if body.test_move(xf, up):
		return
	var dist := maxf(Vector2(pre_v.x, pre_v.z).length() * body.get_physics_process_delta_time(), 0.04) + STEP_PROBE * 0.5
	var fwd := dir * dist
	var xf_up := xf.translated(up)
	if body.test_move(xf_up, fwd):
		return                                  # too high: it's a wall, not a step
	var xf_f := xf_up.translated(fwd)
	var col := KinematicCollision3D.new()
	if not body.test_move(xf_f, Vector3.DOWN * (STEP_H + 0.05), col):
		return                                  # nothing to stand on (it's a ledge)
	if col.get_normal().angle_to(Vector3.UP) > body.floor_max_angle:
		return
	var p := xf_f.origin + col.get_travel()
	var rise := p.y - xf.origin.y
	if rise < STEP_MIN or rise > STEP_H + 0.01:
		return
	body.global_position = p
	body.velocity.y = 0.0
	last_step = rise

## Ray straight down just ahead of the capsule: how far would we drop?
func _probe_ledge(dir: Vector3) -> void:
	var space := body.get_world_3d().direct_space_state
	var from := body.global_position + dir * (radius + LEDGE_AHEAD) + Vector3.UP * 0.4
	var q := PhysicsRayQueryParameters3D.create(from, from + Vector3.DOWN * 4.4, 1)
	q.exclude = [body.get_rid()]
	var hit := space.intersect_ray(q)
	ledge_drop = (body.global_position.y - hit.position.y) if hit else 4.0
	at_ledge = ledge_drop > SNAP + 0.05
