class_name BotAI
extends Node
## Bot brain: drop → loot → roam toward safe zone → fight.
## Difficulty (0 easy .. 3 elite) changes reaction time, aim error, burst length
## and how often they strafe/crouch. Each bot gets its own random personality.

var me: Soldier
var battle: Node
var difficulty := 1
var target: Soldier = null
var goal := Vector3.ZERO
var jump_at := 0.0           # plane progress (0..1) when this bot jumps
var drop_goal := Vector2.ZERO
var _think := 0.0
var _loot_t := 0.0
var _strafe := 1.0
var _strafe_t := 0.0
var _burst := 0.0
var _react := 0.0
var _stuck_t := 0.0
var _last_pos := Vector3.ZERO
var aggression := 0.5
var follow: Soldier = null    # teammate bots follow the player
var _seen_t := 0.0

func init_bot(s: Soldier, b: Node, diff: int) -> void:
	me = s
	battle = b
	difficulty = diff
	aggression = randf_range(0.25, 0.95)
	_loot_t = randf_range(6.0, 16.0)
	me.damaged.connect(_on_hurt)

func _on_hurt(_a: float, from: Soldier) -> void:
	if from and from != me and from.team != me.team and from.state != Soldier.S.DEAD:
		if target == null or randf() < 0.6:
			target = from
			_react = 0.15

func _physics_process(delta: float) -> void:
	if me == null or me.state == Soldier.S.DEAD:
		return
	match me.state:
		Soldier.S.FALL, Soldier.S.CHUTE:
			_steer_to(Vector3(drop_goal.x, 0, drop_goal.y), delta)
			me.in_move = Vector2(0, 1.0 if Vector2(me.global_position.x, me.global_position.z).distance_to(drop_goal) > 20 else 0.0)
			me.pitch = -0.9
			return
		Soldier.S.GROUND:
			_ground(delta)

func _ground(delta: float) -> void:
	_think -= delta
	if _think <= 0:
		_think = randf_range(0.25, 0.45)
		_scan()
	# looting on landing
	if me.slots[0] == "":
		_loot_t -= delta
		me.in_move = Vector2(sin(Time.get_ticks_msec() * 0.001 + get_instance_id()) * 0.5, 0.6)
		if _loot_t <= 0:
			me.give_weapon(Weapons.ORDER[randi() % Weapons.ORDER.size()])
			var lv := randi() % 3
			if lv > 0:
				me.equip_gear("vest", lv)
			if randf() < 0.6:
				me.equip_gear("helmet", 1 + randi() % 2)
			me.heals = randi() % 3
		_avoid(delta)
		return
	if target and (target.state == Soldier.S.DEAD or not is_instance_valid(target)):
		target = null
	if target:
		_fight(delta)
	else:
		me.in_fire = false
		me.in_aim = false
		me.in_stance = 0
		_roam(delta)
	_avoid(delta)
	if me.hp < 45 and me.heals > 0 and target == null:
		me.heal()

func _scan() -> void:
	if target and target.state != Soldier.S.DEAD:
		if not battle.can_see(me, target):
			_seen_t += 0.35
			if _seen_t > 4.0:
				target = null
		else:
			_seen_t = 0
		return
	var view: float = [70.0, 110.0, 150.0, 190.0][difficulty]
	var best: Soldier = null
	var bd := view
	for o in battle.soldiers:
		var s: Soldier = o
		if s == me or s.team == me.team or s.state == Soldier.S.DEAD or s.state == Soldier.S.PLANE:
			continue
		var d := me.global_position.distance_to(s.global_position)
		if d < bd and battle.can_see(me, s):
			bd = d
			best = s
	if best:
		target = best
		_react = [0.9, 0.55, 0.35, 0.2][difficulty] * randf_range(0.8, 1.3)

func _fight(delta: float) -> void:
	var to := target.global_position + Vector3(0, 1.3 - 0.4 * target.in_stance, 0) - (me.global_position + Vector3(0, 1.5, 0))
	var dist := to.length()
	var want_yaw := atan2(-to.x, -to.z)
	var want_pitch := atan2(to.y, Vector2(to.x, to.z).length())
	# aim error shrinks with difficulty and while tracking
	var err: float = [0.09, 0.055, 0.03, 0.016][difficulty] * (1.0 + dist / 120.0)
	var turn: float = [3.0, 5.0, 8.0, 12.0][difficulty]
	me.yaw = lerp_angle(me.yaw, want_yaw + randf_range(-err, err), minf(1.0, delta * turn))
	me.pitch = lerpf(me.pitch, want_pitch + randf_range(-err, err) * 0.7, minf(1.0, delta * turn))
	_react -= delta
	var d := me.wdef()
	var in_range: bool = dist < d.get("range", 100.0) * 0.8
	me.in_aim = dist > 25
	# strafe / crouch to be a harder target
	_strafe_t -= delta
	if _strafe_t <= 0:
		_strafe_t = randf_range(0.6, 1.8)
		_strafe = [-1.0, 1.0, 0.0][randi() % 3]
		me.in_stance = 1 if randf() < 0.15 * difficulty and dist > 30 else 0
	var approach := 0.0
	if dist > d.get("range", 100.0) * 0.6 or (aggression > 0.7 and dist > 12):
		approach = 0.8
	elif dist < 8:
		approach = -0.5
	me.in_move = Vector2(_strafe * 0.8, approach)
	me.in_sprint = approach > 0 and dist > 60
	# burst fire
	if _react <= 0 and in_range and absf(angle_difference(me.yaw, want_yaw)) < 0.25:
		_burst -= delta
		if _burst <= 0:
			# stop: short pause (shorter for better bots) / start: a burst of several rounds
			_burst = randf_range(0.3, 0.9) / (1.0 + difficulty * 0.35) if me.in_fire else randf_range(0.35, 0.9)
			me.in_fire = not me.in_fire
	else:
		me.in_fire = false
	if me.ammo[me.cur] <= 0:
		me.reload()

func _roam(delta: float) -> void:
	if follow and follow.state != Soldier.S.DEAD:
		goal = follow.global_position + Vector3(randf_range(-6, 6), 0, randf_range(-6, 6)) if me.global_position.distance_to(goal) < 3 or goal == Vector3.ZERO else goal
		if me.global_position.distance_to(follow.global_position) < 7:
			me.in_move = Vector2.ZERO
			return
	elif goal == Vector3.ZERO or me.global_position.distance_to(goal) < 6 or not battle.in_zone(goal, 0.85):
		goal = battle.random_point_in_zone(0.8)
	_steer_to(goal, delta)
	me.in_move = Vector2(0, 1)
	me.in_sprint = me.global_position.distance_to(goal) > 30
	me.pitch = lerpf(me.pitch, 0.0, delta * 3)

func _steer_to(p: Vector3, delta: float) -> void:
	var to := p - me.global_position
	if Vector2(to.x, to.z).length() < 0.5:
		return
	me.yaw = lerp_angle(me.yaw, atan2(-to.x, -to.z), minf(1.0, delta * 3.5))

## Simple obstacle avoidance + unstick (jump, then turn).
func _avoid(delta: float) -> void:
	if me.lod_far:
		return
	_stuck_t += delta
	if _stuck_t > 1.2:
		_stuck_t = 0
		if me.global_position.distance_to(_last_pos) < 0.6 and me.in_move.length() > 0.3:
			me.in_jump = true
			me.yaw += randf_range(1.0, 2.2) * (1 if randf() < 0.5 else -1)
			goal = me.global_position + Basis(Vector3.UP, me.yaw) * Vector3(0, 0, -25)
		_last_pos = me.global_position
