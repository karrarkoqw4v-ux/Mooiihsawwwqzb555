class_name Weapons
extends RefCounted
## Original WARZONE X weapons (realistic modern small arms with original names) and their 3D models.
## DEFS / ORDER are filled with the built-in arms below; mods add more through
## Registry (scripts/mods/registry.gd) — nothing else needs to change.

const AMMO_KINDS := ["ar", "smg", "sg", "dmr"]

static var DEFS := {
	# realistic service-rifle class stats (5.56 / 9 mm / 12 ga / 7.62), original names
	"volt": {"ar": "بندقية R-556", "en": "R-556 Rifle", "kind": "ar", "dmg": 34.0, "rpm": 750.0, "mag": 30, "spread": 0.9, "range": 400.0, "recoil": 1.0, "reload": 2.3, "pellets": 1, "zoom": 1.6, "color": Color(0.85, 0.75, 0.55), "sound": "shot_ar", "cal": "5.56mm", "vel": 880},
	"wasp": {"ar": "رشاش V-9", "en": "V-9 SMG", "kind": "smg", "dmg": 24.0, "rpm": 900.0, "mag": 35, "spread": 1.6, "range": 150.0, "recoil": 0.55, "reload": 1.9, "pellets": 1, "zoom": 1.4, "color": Color(0.2, 0.2, 0.22), "sound": "shot_smg", "cal": "9mm", "vel": 400},
	"thunder": {"ar": "مضخة S-12", "en": "S-12 Pump", "kind": "sg", "dmg": 22.0, "rpm": 70.0, "mag": 5, "spread": 5.0, "range": 40.0, "recoil": 3.2, "reload": 3.0, "pellets": 9, "zoom": 1.3, "color": Color(0.45, 0.3, 0.18), "sound": "shot_sg", "cal": "12ga", "vel": 360},
	"lancer": {"ar": "قناصة M-762", "en": "M-762 DMR", "kind": "dmr", "dmg": 58.0, "rpm": 150.0, "mag": 10, "spread": 0.3, "range": 700.0, "recoil": 2.6, "reload": 2.8, "pellets": 1, "zoom": 4.0, "color": Color(0.36, 0.33, 0.25), "sound": "shot_dmr", "cal": "7.62mm", "vel": 850},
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

static func _cyl(r: float, h: float, seg := 12) -> CylinderMesh:
	var c := CylinderMesh.new()
	c.top_radius = r
	c.bottom_radius = r
	c.height = h
	c.radial_segments = seg
	c.rings = 1
	return c

static func _mat2(key: String, c: Color, rough: float, metal: float) -> StandardMaterial3D:
	if _mats.has(key):
		return _mats[key]
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = rough
	m.metallic = metal
	_mats[key] = m
	return m

## Gun model; forward is -Z. Markers: Grip (right hand), Fore (left hand), Muzzle.
## Built from real small-arms proportions: receiver, rail, handguard, barrel
## with muzzle device, magazine, pistol grip, stock and optic.
static func build(id: String) -> Node3D:
	var d: Dictionary = DEFS[id]
	var root := Node3D.new()
	root.name = "Gun_" + id
	var b := MeshBuilder.new()
	var k: String = d.kind
	var steel := _m("body")
	var poly := _m("grip")
	var finish := _mat2("fin_" + id, d.color, 0.75, 0.05)   # furniture colour (tan / wood / black)
	var dark := _mat2("parker", Color(0.11, 0.115, 0.12), 0.45, 0.7)
	var X := Vector3.RIGHT
	var L: float = {"ar": 0.86, "smg": 0.62, "sg": 1.0, "dmr": 1.1}[k]
	var bar_len: float = {"ar": 0.13, "smg": 0.04, "sg": 0.2, "dmr": 0.24}[k]
	b.tile = 0.5
	# upper + lower receiver
	b.box_at(Vector3(0, 0.02, -0.06), Vector3(0.058, 0.06, 0.3), "body", dark, false)
	b.box_at(Vector3(0, -0.035, -0.04), Vector3(0.052, 0.05, 0.22), "body", dark, false)
	# ejection port cover + charging handle + forward assist
	b.box_at(Vector3(0.03, 0.02, -0.07), Vector3(0.004, 0.026, 0.08), "body", steel, false)
	b.box_at(Vector3(0, 0.045, 0.1), Vector3(0.05, 0.012, 0.03), "body", steel, false)
	b.box_at(Vector3(0.034, 0.03, 0.02), Vector3(0.012, 0.014, 0.02), "body", steel, false)
	# top picatinny rail with slots
	b.box_at(Vector3(0, 0.058, -0.12), Vector3(0.026, 0.012, 0.42 if k != "smg" else 0.3), "body", dark, false)
	for i in 12:
		b.box_at(Vector3(0, 0.066, 0.06 - i * 0.032), Vector3(0.028, 0.006, 0.012), "body", steel, false)
	# handguard (free-float with M-LOK slots) or pump forend
	var hg_len := L * 0.34
	var hg_z := -0.21 - hg_len / 2
	if k == "sg":
		b.box_at(Vector3(0, -0.005, hg_z - 0.04), Vector3(0.05, 0.05, hg_len * 0.8), "grip", finish, false)
		for i in 6:
			b.box_at(Vector3(0, -0.033, hg_z - 0.12 + i * 0.03), Vector3(0.052, 0.005, 0.01), "grip", poly, false)
		# tube magazine under the barrel
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, -0.012, -0.21 - L * 0.22)), _cyl(0.014, L * 0.44), "body", dark)
	else:
		b.box_at(Vector3(0, 0.01, hg_z), Vector3(0.056, 0.058, hg_len), "grip", finish if k != "smg" else dark, false)
		for i in 5:
			for sx in [-0.0285, 0.0285]:
				b.box_at(Vector3(sx, 0.0, hg_z - hg_len * 0.35 + i * hg_len * 0.17), Vector3(0.002, 0.012, 0.03), "body", poly, false)
	# barrel, gas block, muzzle device
	var bz := -0.21 - hg_len - bar_len / 2 + 0.04
	b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.012, bz)), _cyl(0.0105 if k != "sg" else 0.015, bar_len + 0.08), "body", steel)
	var mz := -0.21 - hg_len - bar_len + 0.02
	if k == "ar" or k == "dmr":
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.012, mz - 0.03)), _cyl(0.017, 0.07, 6), "body", dark)
		b.box_at(Vector3(0, 0.045, -0.21 - hg_len + 0.02), Vector3(0.012, 0.04, 0.012), "body", dark, false)   # front sight post
	elif k == "smg":
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.012, mz - 0.07)), _cyl(0.022, 0.16, 12), "body", dark)    # integral suppressor
	# magazine: curved 30-rounder, stick mag, or box mag
	if k == "ar":
		for i in 4:
			b.box(Transform3D(Basis(X, i * 0.09), Vector3(0, -0.075 - i * 0.04, -0.07 - 0.007 * i * i)), Vector3(0.03, 0.046, 0.066), "body", poly, false)
	elif k == "smg":
		b.box(Transform3D(Basis(X, 0.05), Vector3(0, -0.13, -0.06)), Vector3(0.028, 0.18, 0.04), "body", poly, false)
	elif k == "dmr":
		b.box_at(Vector3(0, -0.09, -0.07), Vector3(0.034, 0.09, 0.075), "body", poly, false)
	# trigger guard + pistol grip
	b.box_at(Vector3(0, -0.07, 0.03), Vector3(0.012, 0.008, 0.07), "body", dark, false)
	b.box(Transform3D(Basis(X, -0.32), Vector3(0, -0.11, 0.085)), Vector3(0.036, 0.12, 0.05), "grip", poly, false)
	# stock: buffer tube + adjustable stock, or fixed wooden / polymer stock
	if k == "sg":
		b.box(Transform3D(Basis(X, -0.12), Vector3(0, -0.04, 0.27)), Vector3(0.045, 0.085, 0.28), "grip", finish, false)
		b.box_at(Vector3(0, -0.06, 0.41), Vector3(0.048, 0.13, 0.02), "grip", poly, false)
	else:
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.005, 0.2)), _cyl(0.014, 0.18), "body", dark)
		b.box_at(Vector3(0, -0.01, 0.3), Vector3(0.045, 0.07, 0.14), "grip", finish if k == "dmr" else poly, false)
		b.box_at(Vector3(0, -0.02, 0.375), Vector3(0.048, 0.11, 0.018), "grip", poly, false)
		b.box_at(Vector3(0, 0.03, 0.29), Vector3(0.03, 0.02, 0.11), "grip", poly, false)   # cheek riser
	# optic: 4x scope for the DMR, red-dot / holo for the rest
	if k == "dmr":
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.11, -0.07)), _cyl(0.02, 0.26), "body", dark)
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.11, -0.22)), _cyl(0.027, 0.06), "body", dark)
		b.mesh(Transform3D(Basis(X, PI / 2), Vector3(0, 0.11, 0.07)), _cyl(0.024, 0.05), "body", dark)
		b.mesh(Transform3D(Basis(Vector3.FORWARD, PI / 2), Vector3(0, 0.11, -0.07)), _cyl(0.012, 0.055), "body", dark)
		for z in [-0.12, 0.0]:
			b.box_at(Vector3(0, 0.08, z), Vector3(0.03, 0.03, 0.02), "body", dark, false)
	elif k != "sg":
		b.box_at(Vector3(0, 0.08, -0.07), Vector3(0.05, 0.012, 0.07), "body", dark, false)
		b.box_at(Vector3(0.02, 0.1, -0.07), Vector3(0.01, 0.03, 0.06), "body", dark, false)
		for sx in [-0.023, 0.023]:
			b.box_at(Vector3(sx, 0.11, -0.095), Vector3(0.006, 0.05, 0.012), "body", dark, false)
		b.box_at(Vector3(0, 0.137, -0.095), Vector3(0.052, 0.007, 0.012), "body", dark, false)
		b.box_at(Vector3(0, 0.11, -0.095), Vector3(0.0035, 0.0035, 0.002), "dot", _glow(Color(1, 0.15, 0.1)), false)
	else:
		b.box_at(Vector3(0, 0.05, -0.21 - L * 0.4), Vector3(0.008, 0.012, 0.008), "body", steel, false)   # bead sight
	# sling swivel
	b.box_at(Vector3(-0.03, -0.02, 0.15), Vector3(0.006, 0.02, 0.02), "body", steel, false)
	b.commit(root, "gun", 0.0, true)
	for m in [["Grip", Vector3(0, -0.1, 0.07)], ["Fore", Vector3(0, -0.03, hg_z + hg_len * 0.15)], ["Muzzle", Vector3(0, 0.012, mz - (0.15 if k == "smg" else 0.06))], ["Eye", Vector3(0, 0.11, 0.3)]]:
		var mk := Marker3D.new()
		mk.name = m[0]
		mk.position = m[1]
		root.add_child(mk)
	return root
