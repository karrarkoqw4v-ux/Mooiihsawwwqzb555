class_name WorldBuilder
extends RefCounted
## Places houses in the battle world: picks blueprints from the Registry,
## seats each house on the terrain, runs HouseBuilder (shell) and
## InteriorBuilder (rooms + furniture), then spawns the gameplay nodes a merged
## mesh can't hold: InteractableDoor leaves and interior OmniLights.
##
## World (scripts/battle/world.gd) owns the terrain and calls:
##   place_house(b, id, pos2d, yaw) -> info
##   village(b, centre, count, r_min, r_max)
## and keeps `houses` / `doors` for gameplay and tests.

var world: Node3D
var house := HouseBuilder.new()
var interior := InteriorBuilder.new()
var doors_root: Node3D

func _init(w: Node3D) -> void:
	world = w

## A ring of houses around `c` with their fronts facing the centre. Every
## blueprint in the registry (built-in + mods) takes its turn.
func village(b: MeshBuilder, c: Vector2, count: int, r_min: float, r_max: float, rng: RandomNumberGenerator) -> void:
	var ids: Array = Registry.houses.keys()
	ids.sort()
	for i in count:
		var a := TAU * i / float(count) + rng.randf_range(-0.12, 0.12)
		var r := rng.randf_range(r_min, r_max)
		var p := c + Vector2(cos(a), sin(a)) * r
		var yaw := atan2(c.x - p.x, c.y - p.y)
		place_house(b, str(ids[i % ids.size()]), p, yaw)

## Seats a registry house with its floor just above the highest ground under
## the footprint (the deep plinth hides the slope) and records it for gameplay.
func place_house(b: MeshBuilder, id: String, p: Vector2, yaw: float) -> Dictionary:
	var bp: Dictionary = Registry.houses.get(id, Registry.houses.cottage)
	var w: float = float(bp.size[0])
	var d: float = float(bp.size[1])
	var bas := Basis(Vector3.UP, yaw)
	var top := -INF
	for k in [Vector3(-w, 0, -d), Vector3(w, 0, -d), Vector3(-w, 0, d), Vector3(w, 0, d), Vector3.ZERO, Vector3(0, 0, d + 2.0)]:
		var q: Vector3 = Vector3(p.x, 0, p.y) + bas * (k / 2)
		top = maxf(top, World.height(q.x, q.z))
	var xf := Transform3D(bas, Vector3(p.x, top + 0.2, p.y))
	var info := house.build(b, xf, bp)
	interior.build(b, xf, bp, info)
	info["id"] = id
	info["door_nodes"] = _spawn_doors(info)
	world.houses.append(info)
	for lp in info.loot:
		world.loot_points.append(lp)
	world.building_rects.append([p, Vector2(w, d), yaw])
	_lights(info)
	return info

func _spawn_doors(info: Dictionary) -> Array:
	if doors_root == null:
		doors_root = Node3D.new()
		doors_root.name = "Doors"
		world.add_child(doors_root)
	var out := []
	for ds in info.door_specs:
		var door := InteractableDoor.new().setup(float(ds.w), float(ds.h), bool(ds.exterior), bool(ds.open))
		door.transform = ds.xf
		doors_root.add_child(door)
		world.doors.append(door)
		out.append(door)
	return out

## Warm interior lights: one per house on medium quality, all of them on high.
## No shadows (cheap on phones), fading out with distance.
func _lights(info: Dictionary) -> void:
	var q: int = world.quality
	var n := 0
	for lp in info.lamps:
		if q < 2 or (q < 3 and n >= 1):
			break
		var l := OmniLight3D.new()
		l.light_color = Color(1, 0.82, 0.6)
		l.light_energy = 1.3
		l.omni_range = 6.5
		l.shadow_enabled = false
		l.distance_fade_enabled = true
		l.distance_fade_begin = 50.0
		l.distance_fade_length = 15.0
		world.add_child(l)
		l.position = lp
		n += 1
