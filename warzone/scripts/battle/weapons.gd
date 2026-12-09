class_name Weapons
extends RefCounted
## Original WARZONE X weapons (fictional energy-assisted arms) and their 3D models.
## DEFS / ORDER are filled with the built-in arms below; mods add more through
## Registry (scripts/mods/registry.gd) — nothing else needs to change.

const AMMO_KINDS := ["ar", "smg", "sg", "dmr"]

static var DEFS := {
	"volt": {"ar": "فولت AR-7", "en": "Volt AR-7", "kind": "ar", "dmg": 21.0, "rpm": 620.0, "mag": 30, "spread": 1.1, "range": 320.0, "recoil": 0.9, "reload": 2.2, "pellets": 1, "zoom": 1.6, "color": Color(0.6, 0.3, 1.0), "sound": "shot_ar"},
	"wasp": {"ar": "واسب SMG", "en": "Wasp SMG", "kind": "smg", "dmg": 15.0, "rpm": 900.0, "mag": 35, "spread": 2.0, "range": 140.0, "recoil": 0.6, "reload": 1.8, "pellets": 1, "zoom": 1.4, "color": Color(0.2, 0.8, 1.0), "sound": "shot_smg"},
	"thunder": {"ar": "ثندر S12", "en": "Thunder S12", "kind": "sg", "dmg": 11.0, "rpm": 90.0, "mag": 6, "spread": 5.5, "range": 45.0, "recoil": 3.0, "reload": 2.8, "pellets": 8, "zoom": 1.3, "color": Color(1.0, 0.55, 0.15), "sound": "shot_sg"},
	"lancer": {"ar": "لانسر DMR", "en": "Lancer DMR", "kind": "dmr", "dmg": 52.0, "rpm": 160.0, "mag": 10, "spread": 0.35, "range": 650.0, "recoil": 2.4, "reload": 2.6, "pellets": 1, "zoom": 4.0, "color": Color(1.0, 0.25, 0.45), "sound": "shot_dmr"},
}
static var ORDER: Array = ["volt", "wasp", "thunder", "lancer"]

static func name_of(id: String) -> String:
	var d: Dictionary = DEFS.get(id, {})
	return Game.L(d.get("ar", id), d.get("en", id)) if d else id

static var _mats := {}
static func _m(key: String) -> StandardMaterial3D:
	if _mats.has(key):
		return _mats[key]
	var m := StandardMaterial3D.new()
	match key:
		"body":
			m.albedo_color = Color(0.09, 0.09, 0.1)
			m.metallic = 0.6
			m.roughness = 0.35
		"grip":
			m.albedo_color = Color(0.05, 0.05, 0.055)
			m.roughness = 0.8
		"plate":
			m.albedo_color = Color(0.28, 0.29, 0.31)
			m.metallic = 0.8
			m.roughness = 0.3
	_mats[key] = m
	return m

static func _glow(c: Color) -> StandardMaterial3D:
	var k := "g_" + c.to_html()
	if _mats.has(k):
		return _mats[k]
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.emission_enabled = true
	m.emission = c
	m.emission_energy_multiplier = 3.0
	_mats[k] = m
	return m

## Gun model; forward is -Z. Markers: Grip (right hand), Fore (left hand), Muzzle.
static func build(id: String) -> Node3D:
	var d: Dictionary = DEFS[id]
	var root := Node3D.new()
	root.name = "Gun_" + id
	var b := MeshBuilder.new()
	var glow := _glow(d.color)
	var length: float = {"ar": 0.82, "smg": 0.6, "sg": 0.95, "dmr": 1.05}[d.kind]
	var L: float = length
	b.tile = 0.5
	# receiver + barrel shroud + stock
	b.box_at(Vector3(0, 0, -0.05), Vector3(0.07, 0.11, L * 0.45), "body", _m("body"), false)
	b.box_at(Vector3(0, 0.005, -L * 0.42), Vector3(0.06, 0.08, L * 0.35), "plate", _m("plate"), false)
	b.box_at(Vector3(0, 0.01, -L * 0.62), Vector3(0.03, 0.03, L * 0.25), "body", _m("body"), false)
	b.box_at(Vector3(0, -0.01, 0.26), Vector3(0.055, 0.09, 0.26), "grip", _m("grip"), false)
	b.box_at(Vector3(0, -0.06, 0.37), Vector3(0.055, 0.1, 0.05), "grip", _m("grip"), false)
	# pistol grip + magazine
	b.box(Transform3D(Basis(Vector3.RIGHT, 0.3), Vector3(0, -0.11, 0.08)), Vector3(0.045, 0.13, 0.05), "grip", _m("grip"), false)
	if d.kind != "sg":
		b.box(Transform3D(Basis(Vector3.RIGHT, -0.15 if d.kind != "dmr" else 0.0), Vector3(0, -0.13, -0.06)), Vector3(0.04, 0.16 if d.kind != "smg" else 0.22, 0.07), "body", _m("body"), false)
	else:
		b.box_at(Vector3(0, -0.06, -L * 0.42), Vector3(0.05, 0.05, L * 0.3), "grip", _m("grip"), false)
	# rail + optic
	b.box_at(Vector3(0, 0.065, -0.08), Vector3(0.03, 0.02, L * 0.35), "body", _m("body"), false)
	if d.kind == "dmr":
		var cyl := CylinderMesh.new()
		cyl.top_radius = 0.025
		cyl.bottom_radius = 0.03
		cyl.height = 0.3
		cyl.radial_segments = 10
		b.mesh(Transform3D(Basis(Vector3.RIGHT, PI / 2), Vector3(0, 0.11, -0.08)), cyl, "body", _m("body"))
	else:
		# open reflex sight: base, two posts, top bar and a glowing dot
		b.box_at(Vector3(0, 0.08, -0.07), Vector3(0.05, 0.012, 0.06), "body", _m("body"), false)
		for sx in [-0.023, 0.023]:
			b.box_at(Vector3(sx, 0.106, -0.09), Vector3(0.006, 0.044, 0.014), "body", _m("body"), false)
		b.box_at(Vector3(0, 0.131, -0.09), Vector3(0.052, 0.007, 0.014), "body", _m("body"), false)
		b.box_at(Vector3(0, 0.106, -0.09), Vector3(0.0035, 0.0035, 0.002), "dot", _glow(Color(1, 0.2, 0.35)), false)
	# energy strips (identity glow)
	b.box_at(Vector3(0.037, 0.01, -L * 0.3), Vector3(0.006, 0.018, L * 0.42), "glow", glow, false)
	b.box_at(Vector3(-0.037, 0.01, -L * 0.3), Vector3(0.006, 0.018, L * 0.42), "glow", glow, false)
	b.box_at(Vector3(0, 0.01, -L * 0.75), Vector3(0.04, 0.04, 0.02), "glow", glow, false)
	b.commit(root, "gun", 0.0, true)
	for m in [["Grip", Vector3(0, -0.1, 0.07)], ["Fore", Vector3(0, -0.04, -L * 0.42)], ["Muzzle", Vector3(0, 0.01, -L * 0.76)], ["Eye", Vector3(0, 0.106 if d.kind != "dmr" else 0.11, 0.3)]]:
		var mk := Marker3D.new()
		mk.name = m[0]
		mk.position = m[1]
		root.add_child(mk)
	return root
