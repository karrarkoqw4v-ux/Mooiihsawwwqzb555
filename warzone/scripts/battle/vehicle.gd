class_name Vehicle
extends BaseVehicle
## Battle vehicles. Physics, seats, lights and damage live in BaseVehicle
## (scripts/vehicles/base_vehicle.gd) and read real-world specs from
## VehicleData. The road cars (muscle / hyper / ev) get a lofted body from
## CarBodyBuilder; the original battle kinds (sport, suv, truck, rhino, moto)
## keep their own box-built bodies below.

## Old kind table (still read by older code / tests).
const KINDS := {"sport": 1, "suv": 1, "truck": 1, "rhino": 1, "moto": 1, "muscle": 1, "hyper": 1, "ev": 1}

func _build_body() -> void:
	if not spec.is_legacy():
		super._build_body()
		return
	var k := kind
	var sz := Vector3(spec.f("width"), spec.f("height"), spec.f("length"))
	var wheel := spec.f("tyre_radius")
	center_of_mass = Vector3(0, -0.35, 0)
	var cs := CollisionShape3D.new()
	var box := BoxShape3D.new()
	box.size = Vector3(sz.x, sz.y * 0.75, sz.z)
	cs.shape = box
	cs.position.y = sz.y * 0.45
	add_child(cs)
	var paint := StandardMaterial3D.new()
	paint.albedo_color = spec.color("paint")
	paint.metallic = 0.45 if k == "sport" or k == "moto" else 0.1
	paint.roughness = 0.35 if k == "sport" or k == "moto" else 0.75
	paint.clearcoat_enabled = k == "sport"
	var dark := StandardMaterial3D.new()
	dark.albedo_color = Color(0.05, 0.05, 0.06)
	dark.roughness = 0.6
	var glass := StandardMaterial3D.new()
	glass.albedo_color = Color(0.05, 0.07, 0.1)
	glass.metallic = 0.8
	glass.roughness = 0.05
	var glow := StandardMaterial3D.new()
	glow.albedo_color = Color(0.7, 0.4, 1)
	glow.emission_enabled = true
	glow.emission = Color(0.65, 0.35, 1)
	glow.emission_energy_multiplier = 3
	var lamp := StandardMaterial3D.new()
	lamp.albedo_color = Color(1, 0.95, 0.8)
	lamp.emission_enabled = true
	lamp.emission = Color(1, 0.95, 0.8)
	lamp.emission_energy_multiplier = 0.3
	var tail := StandardMaterial3D.new()
	tail.albedo_color = Color(0.9, 0.1, 0.15)
	tail.emission_enabled = true
	tail.emission = Color(1, 0.1, 0.15)
	tail.emission_energy_multiplier = 0.2
	var canvas := StandardMaterial3D.new()
	canvas.albedo_color = Color(0.27, 0.29, 0.2)
	canvas.roughness = 0.95
	lights = {"head": lamp, "tail": tail}
	var b := MeshBuilder.new()
	b.tile = 2.0
	var y0: float = wheel * 0.9
	match k:
		"moto":
			b.box_at(Vector3(0, y0 + 0.25, 0), Vector3(0.3, 0.35, 1.3), "paint", paint, false)
			b.box_at(Vector3(0, y0 + 0.45, 0.25), Vector3(0.28, 0.12, 0.7), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.55, -0.6), Vector3(0.6, 0.06, 0.06), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.3, -0.78), Vector3(0.12, 0.12, 0.05), "lamp", lamp, false)
			b.box_at(Vector3(0.16, y0 + 0.25, 0), Vector3(0.02, 0.05, 1.1), "glow", glow, false)
		_:
			var cab_h: float = sz.y * (0.42 if k == "sport" else 0.5)
			var belt: float = y0 + sz.y * 0.5
			b.box_at(Vector3(0, y0 + sz.y * 0.22, 0), Vector3(sz.x, sz.y * 0.44, sz.z), "paint", paint, false)
			b.box_at(Vector3(0, belt - 0.03, 0), Vector3(sz.x * 0.97, 0.06, sz.z * 0.985), "paint", paint, false)
			var cz: float = -0.15 if k != "truck" else -sz.z * 0.31
			var cl: float = sz.z * (0.42 if k == "sport" else (0.5 if k != "truck" else 0.28))
			if k == "rhino":
				cl = sz.z * 0.8
				cz = 0.2
			b.box_at(Vector3(0, belt + cab_h / 2, cz), Vector3(sz.x * 0.86, cab_h, cl), "paint", paint, false)
			var rake: float = 0.75 if k == "sport" else (0.45 if k != "truck" and k != "rhino" else 0.12)
			var ws_len: float = cab_h / cos(rake)
			b.box(Transform3D(Basis(Vector3.RIGHT, -rake), Vector3(0, belt + cab_h / 2, cz - cl / 2 - sin(rake) * ws_len / 2 + 0.02)), Vector3(sz.x * 0.84, ws_len, 0.05), "glass", glass, false)
			b.box(Transform3D(Basis(Vector3.RIGHT, -rake), Vector3(0, belt + cab_h / 2, cz - cl / 2 - sin(rake) * ws_len / 2 - 0.01)), Vector3(sz.x * 0.86, ws_len * 1.02, 0.03), "paint", paint, false)
			if k != "truck":
				b.box(Transform3D(Basis(Vector3.RIGHT, rake * 0.8), Vector3(0, belt + cab_h / 2, cz + cl / 2 + sin(rake * 0.8) * ws_len / 2 - 0.02)), Vector3(sz.x * 0.84, ws_len, 0.05), "glass", glass, false)
			for sd in [-1.0, 1.0]:
				b.box_at(Vector3(sd * (sz.x * 0.43 + 0.01), belt + cab_h * 0.52, cz), Vector3(0.03, cab_h * 0.62, cl * 0.86), "glass", glass, false)
				b.box_at(Vector3(sd * (sz.x * 0.5 + 0.08), belt + 0.08, cz - cl / 2 + 0.1), Vector3(0.16, 0.1, 0.06), "dark", dark, false)
				b.box_at(Vector3(sd * sz.x * 0.34, y0 + sz.y * 0.32, -sz.z / 2 - 0.01), Vector3(0.38, 0.12, 0.04), "lamp", lamp, false)
				b.box_at(Vector3(sd * sz.x * 0.36, y0 + sz.y * 0.34, sz.z / 2 + 0.01), Vector3(0.32, 0.1, 0.04), "tail", tail, false)
				b.box_at(Vector3(sd * (sz.x / 2 + 0.01), y0 + sz.y * 0.16, 0), Vector3(0.03, 0.035, sz.z * 0.7), "glow", glow, false)
				for wzz in [-1.0, 1.0]:
					var az: float = wzz * (sz.z / 2 - wheel - 0.15)
					b.box_at(Vector3(sd * (sz.x / 2 + 0.02), y0 + wheel * 0.75, az), Vector3(0.08, 0.1, wheel * 2.5), "dark", dark, false)
			b.box_at(Vector3(0, y0 + sz.y * 0.3, -sz.z / 2 - 0.015), Vector3(sz.x * 0.4, sz.y * 0.16, 0.03), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.12, -sz.z / 2 - 0.06), Vector3(sz.x * 0.98, 0.22, 0.16), "dark", dark, false)
			b.box_at(Vector3(0, y0 + 0.12, sz.z / 2 + 0.06), Vector3(sz.x * 0.98, 0.22, 0.16), "dark", dark, false)
			b.box_at(Vector3(0, y0 - 0.02, 0), Vector3(sz.x * 0.9, 0.1, sz.z * 0.9), "dark", dark, false)
			match k:
				"sport":
					b.box_at(Vector3(0, belt + 0.28, sz.z / 2 - 0.2), Vector3(sz.x * 0.9, 0.04, 0.3), "dark", dark, false)
					for sd in [-1.0, 1.0]:
						b.box_at(Vector3(sd * sz.x * 0.38, belt + 0.13, sz.z / 2 - 0.2), Vector3(0.05, 0.26, 0.08), "dark", dark, false)
				"suv":
					b.box_at(Vector3(0, belt + cab_h + 0.06, cz), Vector3(sz.x * 0.75, 0.05, cl * 0.8), "dark", dark, false)
					b.box_at(Vector3(0, y0 + sz.y * 0.4, sz.z / 2 + 0.2), Vector3(0.6, 0.6, 0.25), "dark", dark, false)
				"truck":
					b.box_at(Vector3(0, belt + sz.y * 0.42, sz.z * 0.17), Vector3(sz.x, sz.y * 0.95, sz.z * 0.6), "canvas", canvas, false)
					for r in 4:
						b.box_at(Vector3(0, belt + sz.y * 0.9, sz.z * 0.17 - sz.z * 0.27 + r * sz.z * 0.18), Vector3(sz.x * 1.02, 0.06, 0.06), "dark", dark, false)
				"rhino":
					b.box_at(Vector3(0, belt + cab_h + 0.22, 0.4), Vector3(1.1, 0.42, 1.3), "paint", paint, false)
					b.box_at(Vector3(0, belt + cab_h + 0.3, -0.7), Vector3(0.13, 0.13, 1.9), "dark", dark, false)
					for sd in [-1.0, 1.0]:
						b.box_at(Vector3(sd * (sz.x / 2 + 0.04), y0 + sz.y * 0.4, 0), Vector3(0.06, sz.y * 0.4, sz.z * 0.85), "paint", paint, false)
	b.commit(self, "Body", 700.0)

## Old wheel placement (the box bodies were modelled around it).
func _wheel_points() -> Array:
	if not spec.is_legacy():
		return super._wheel_points()
	var sz := Vector3(spec.f("width"), spec.f("height"), spec.f("length"))
	var r := spec.f("tyre_radius")
	var y0 := r * 0.9
	var wx := sz.x / 2 - 0.05 if kind != "moto" else 0.14
	var wz: float = sz.z / 2 - r - 0.15
	return [Vector3(-wx, y0, -wz), Vector3(wx, y0, -wz), Vector3(-wx, y0, wz), Vector3(wx, y0, wz)]

func _stiffness() -> float:
	if not spec.is_legacy():
		return super._stiffness()
	return 40.0 if kind != "sport" else 60.0

func _rest_length() -> float:
	return super._rest_length() if not spec.is_legacy() else 0.15

func _attach_y() -> float:
	return super._attach_y() if not spec.is_legacy() else spec.f("tyre_radius") * 0.9

func _legacy_wheel_visual(p: Vector3) -> Node3D:
	var wm := MeshInstance3D.new()
	wm.name = "WheelVisual"
	var cyl := CylinderMesh.new()
	cyl.top_radius = spec.f("tyre_radius")
	cyl.bottom_radius = spec.f("tyre_radius")
	cyl.height = 0.32 if kind != "moto" else 0.14
	cyl.radial_segments = 14
	wm.mesh = cyl
	wm.rotation.z = PI / 2
	var dark := StandardMaterial3D.new()
	dark.albedo_color = Color(0.05, 0.05, 0.06)
	dark.roughness = 0.6
	wm.material_override = dark
	if kind == "moto" and p.x > 0:
		wm.visible = false
	return wm

func _build_seats() -> void:
	if not spec.is_legacy():
		super._build_seats()
		return
	var sz := Vector3(spec.f("width"), spec.f("height"), spec.f("length"))
	var y0 := spec.f("tyre_radius") * 0.9
	var p0 := Vector3(-sz.x * 0.22 if kind != "moto" else 0.0, y0 + 0.2, -0.1 if kind != "truck" else -sz.z * 0.3)
	var pts := [p0, Vector3(-p0.x, p0.y, p0.z) if kind != "moto" else p0 + Vector3(0, 0.05, 0.55),
		p0 + Vector3(0, 0, 1.1), Vector3(-p0.x, p0.y, p0.z + 1.1)]
	for i in int(spec.d.seats):
		var m := Marker3D.new()
		m.name = "Seat%d" % i
		m.position = pts[i]
		add_child(m)
		seats.append(m)
		occupants.append(null)
	seat = seats[0]
