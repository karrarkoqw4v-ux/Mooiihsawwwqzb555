## Death crate ("coffin"): everything a fallen soldier was carrying, left on the
## ground where they fell. Built procedurally. The contents live in the
## "items" meta as a plain Array of entry dictionaries that the battle controller
## reads and mutates while the player loots:
##   {"t": "weapon", "wid": String}
##   {"t": "ammo",   "kind": String, "n": int}     (kind: ar / smg / sg / dmr)
##   {"t": "heal",   "n": int}                     (medical kits)
##   {"t": "nade",   "n": int}                     (grenades)
##   {"t": "gear",   "kind": "helmet" / "vest" / "bag", "lv": int}
class_name DeathCrate
extends Node3D

const WOOD := Color(0.36, 0.24, 0.14)
const WOOD_LID := Color(0.42, 0.29, 0.17)
const BAND := Color(0.16, 0.17, 0.18)
const RING := Color(0.45, 1.0, 0.5)
const SMOKE := Color(0.3, 0.95, 0.4, 0.22)

## Builds the crate with its contents. Add it to the scene and place it on the ground yourself.
static func build(items: Array) -> DeathCrate:
	var c := DeathCrate.new()
	c.set_meta("kind", "coffin")
	c.set_meta("wid", "")
	c.set_meta("lv", 1)
	c.set_meta("items", items)
	c._make_body()
	c._make_smoke()
	c._make_ring()
	return c

## One line for the loot list.
static func entry_label(e: Dictionary) -> String:
	match e.get("t", ""):
		"weapon":
			return Weapons.name_of(e.wid)
		"ammo":
			return Game.L("ذخيرة %s  ×%d", "Ammo %s  ×%d") % [str(e.kind).to_upper(), int(e.n)]
		"heal":
			return Game.L("حقيبة علاج  ×%d", "Med kit  ×%d") % int(e.n)
		"nade":
			return Game.L("قنبلة يدوية  ×%d", "Frag grenade  ×%d") % int(e.n)
		"gear":
			var lv := int(e.lv)
			match e.kind:
				"helmet":
					return Game.L("خوذة مستوى %d", "Helmet Lv.%d") % lv
				"vest":
					return Game.L("درع مستوى %d", "Vest Lv.%d") % lv
				_:
					return Game.L("حقيبة ظهر مستوى %d", "Backpack Lv.%d") % lv
	return "?"

func _mat(col: Color, rough: float, metal: float) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = col
	m.roughness = rough
	m.metallic = metal
	return m

func _add_box(size: Vector3, pos: Vector3, mat: Material, rot := Vector3.ZERO) -> void:
	var mi := MeshInstance3D.new()
	var bm := BoxMesh.new()
	bm.size = size
	mi.mesh = bm
	mi.material_override = mat
	mi.position = pos
	mi.rotation = rot
	add_child(mi)

## Coffin-shaped wooden body with a lid, metal bands and handles.
func _make_body() -> void:
	var wood := _mat(WOOD, 0.9, 0.0)
	var lid := _mat(WOOD_LID, 0.85, 0.0)
	var band := _mat(BAND, 0.35, 0.8)
	# lower body (tapered look: a narrow foot end and a wide shoulder end)
	_add_box(Vector3(0.6, 0.34, 1.5), Vector3(0, 0.2, 0), wood)
	_add_box(Vector3(0.46, 0.3, 0.42), Vector3(0, 0.2, -0.54), wood)
	# lid
	_add_box(Vector3(0.56, 0.1, 1.46), Vector3(0, 0.42, 0), lid)
	_add_box(Vector3(0.4, 0.08, 0.36), Vector3(0, 0.5, -0.5), lid)
	# metal bands
	for z in [-0.5, 0.0, 0.5]:
		_add_box(Vector3(0.66, 0.36, 0.05), Vector3(0, 0.22, z), band)
	# side handles
	for x in [-0.34, 0.34]:
		_add_box(Vector3(0.05, 0.05, 0.22), Vector3(x, 0.14, -0.2), band)

## Green smoke rising from the crate, so it can be spotted from a distance.
func _make_smoke() -> void:
	var smoke := CPUParticles3D.new()
	smoke.amount = 26
	smoke.emission_shape = CPUParticles3D.EMISSION_SHAPE_SPHERE
	smoke.emission_sphere_radius = 0.35
	smoke.lifetime = 5.0
	smoke.direction = Vector3.UP
	smoke.spread = 10
	smoke.gravity = Vector3(0.2, 0.9, 0)
	smoke.initial_velocity_min = 1.2
	smoke.initial_velocity_max = 2.4
	smoke.scale_amount_min = 1.0
	smoke.scale_amount_max = 2.6
	var q := QuadMesh.new()
	q.size = Vector2(1.4, 1.4)
	var qm := StandardMaterial3D.new()
	qm.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	qm.billboard_mode = BaseMaterial3D.BILLBOARD_ENABLED
	qm.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	qm.albedo_color = SMOKE
	qm.albedo_texture = UI.soft_dot()
	q.material = qm
	smoke.mesh = q
	var gr := Gradient.new()
	gr.set_color(0, Color(0.4, 1.0, 0.5, 0.7))
	gr.set_color(1, Color(0.3, 0.8, 0.35, 0.0))
	smoke.color_ramp = gr
	smoke.position.y = 0.7
	smoke.emitting = true
	add_child(smoke)

## Pulsing ring on the ground, same language as the other pickups but green.
func _make_ring() -> void:
	var ring := MeshInstance3D.new()
	var tm := TorusMesh.new()
	tm.inner_radius = 0.9
	tm.outer_radius = 1.0
	ring.mesh = tm
	var gm := StandardMaterial3D.new()
	gm.albedo_color = RING
	gm.emission_enabled = true
	gm.emission = RING
	gm.emission_energy_multiplier = 2
	ring.material_override = gm
	ring.position.y = 0.03
	add_child(ring)
