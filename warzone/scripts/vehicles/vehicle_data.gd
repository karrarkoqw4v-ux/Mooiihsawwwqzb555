class_name VehicleData
extends RefCounted
## Real-world vehicle specification (the Godot counterpart of a UE5
## VehicleDataAsset / DataTable row). Units are SI: 1 Godot unit = 1 metre
## (UE uses 1 unit = 1 cm, so divide UE numbers by 100).
##
## Every vehicle in the game is one of these records. BaseVehicle reads it to
## size the body, place the wheels and run the drivetrain; CarBodyBuilder
## reads it to model the body; a .glb model can replace the built body.
##
## Add a vehicle:
##   * code:  Registry.register_vehicle("my_car", {"base": "muscle", "power_kw": 400})
##   * JSON:  a mod file with a "vehicles" section (see mods/example_mod.json)
## A record only needs the keys it changes: everything else comes from "base".
##
## About real cars: the three road cars below use PUBLISHED dimensions and
## performance figures of real models (listed in "ref") so they drive and
## measure like them. Their in-game NAMES and bodies are original: car makers'
## names, logos and body designs are trademarks, so a game you publish must
## not show them without a licence. Rename freely in your own builds.

## Specification keys and their defaults.
const DEFAULTS := {
	"name_ar": "مركبة", "name_en": "Vehicle", "ref": "",
	"style": "sedan",                # body: sedan | hyper | ev | legacy_<kind>
	# dimensions (m)
	"length": 4.6, "width": 1.85, "height": 1.45, "wheelbase": 2.8, "track": 1.58,
	"clearance": 0.13, "tyre_radius": 0.33, "tyre_width": 0.245,
	"turning_circle": 11.5,           # kerb-to-kerb (m) → steering lock
	# mass
	"mass": 1600.0, "cg_height": 0.52, "weight_front": 0.52,
	# powertrain
	"drive": "RWD",                  # RWD | FWD | AWD
	"front_split": 0.4,              # AWD torque share to the front axle
	"electric": false,
	"power_kw": 200.0, "torque_nm": 400.0,
	"idle_rpm": 800.0, "peak_torque_rpm": 4000.0, "redline_rpm": 6500.0,
	"gears": [3.5, 2.1, 1.4, 1.0, 0.8], "final_drive": 3.5, "reverse_ratio": 3.3,
	"efficiency": 0.85, "shift_time": 0.25,
	"top_speed_kmh": 240.0, "reverse_kmh": 35.0,
	"boost": 1.3, "boost_secs": 6.0,  # nitro (ICE) / overboost (EV)
	# chassis
	"mu": 1.0,                       # tyre grip on dry asphalt (≈ g)
	"rear_grip": 1.0,                # rear tyre grip multiplier (< 1 = tail-happy)
	"brake_g": 1.0,                  # braking deceleration on dry asphalt (g)
	"brake_front": 0.62,
	"susp_travel": 0.16, "susp_hz": 1.6, "susp_damp": 0.35, "roll": 0.18,
	"cd_a": 0.7,                     # drag coefficient × frontal area (m²)
	"cl_a": 0.0,                     # downforce coefficient × area (m²)
	"active_wing": false,
	# look
	"paint": [0.5, 0.05, 0.08], "paint2": [0.04, 0.04, 0.05],
	"metallic": 0.65, "rim": [0.75, 0.76, 0.78], "caliper": [0.85, 0.1, 0.1],
	"seats": 4, "show_occupants": false,
	"hp": 900.0,
	# optional imported model (glb / gltf / tscn) replacing the built body
	"model": "", "model_scale": 1.0, "model_offset": [0.0, 0.0, 0.0], "model_yaw_deg": 0.0,
	"model_wheels": {},              # {"fl": "NodeName", "fr": …, "rl": …, "rr": …}
	"engine_sound": "res://assets/sfx/engine.wav",
}

## Built-in catalogue. Road cars reference real published specs.
static var catalog := {
	"muscle": {
		"name_ar": "ثندر V8", "name_en": "Thunder V8", "style": "sedan",
		"ref": "Dodge Charger R/T Scat Pack (2015–2023): 5040 × 1905 × 1480 mm, wheelbase 3052 mm, 1950 kg, 6.4 L V8 362 kW / 644 Nm, 8-speed auto, RWD, 0–100 ≈ 4.3 s, Vmax ≈ 280 km/h",
		"length": 5.04, "width": 1.905, "height": 1.48, "wheelbase": 3.052, "track": 1.61,
		"clearance": 0.13, "tyre_radius": 0.35, "tyre_width": 0.275, "turning_circle": 11.9,
		"mass": 1950.0, "cg_height": 0.53, "weight_front": 0.54,
		"drive": "RWD", "power_kw": 362.0, "torque_nm": 644.0,
		"idle_rpm": 750.0, "peak_torque_rpm": 4200.0, "redline_rpm": 6400.0,
		"gears": [4.71, 3.14, 2.11, 1.67, 1.29, 1.0, 0.84, 0.67], "final_drive": 3.09, "reverse_ratio": 3.3,
		"efficiency": 0.86, "shift_time": 0.15, "top_speed_kmh": 280.0,
		"mu": 1.1, "rear_grip": 0.98, "brake_g": 1.0, "susp_hz": 1.5, "roll": 0.2,
		"cd_a": 0.81, "paint": [0.42, 0.03, 0.06], "paint2": [0.03, 0.03, 0.035], "caliper": [0.9, 0.35, 0.05],
		"hp": 1100.0,
	},
	"hyper": {
		"name_ar": "فورتكس HX", "name_en": "Vortex HX", "style": "hyper",
		"ref": "Bugatti Chiron (2016–2022): 4544 × 2038 × 1212 mm, wheelbase 2711 mm, 1995 kg, 8.0 L W16 quad-turbo 1103 kW / 1600 Nm, 7-speed DCT, AWD, 0–100 ≈ 2.4 s, Vmax 420 km/h (limited), active rear wing",
		"length": 4.544, "width": 2.038, "height": 1.212, "wheelbase": 2.711, "track": 1.73,
		"clearance": 0.11, "tyre_radius": 0.356, "tyre_width": 0.355, "turning_circle": 12.5,
		"mass": 1995.0, "cg_height": 0.45, "weight_front": 0.43,
		"drive": "AWD", "front_split": 0.42, "power_kw": 1103.0, "torque_nm": 1600.0,
		"idle_rpm": 900.0, "peak_torque_rpm": 2000.0, "redline_rpm": 6700.0,
		"gears": [3.25, 2.24, 1.64, 1.27, 1.0, 0.82, 0.66], "final_drive": 3.24, "reverse_ratio": 3.0,
		"efficiency": 0.88, "shift_time": 0.1, "top_speed_kmh": 420.0,
		"mu": 1.18, "rear_grip": 1.0, "brake_g": 1.3, "susp_hz": 2.0, "roll": 0.12,
		"cd_a": 0.78, "cl_a": 0.55, "active_wing": true, "seats": 2,
		"paint": [0.05, 0.12, 0.42], "paint2": [0.02, 0.02, 0.025], "metallic": 0.75, "rim": [0.2, 0.2, 0.22], "caliper": [0.1, 0.25, 0.9],
		"boost": 1.15, "hp": 1000.0,
	},
	"ev": {
		"name_ar": "أيون S", "name_en": "Ion S", "style": "ev",
		"ref": "Tesla Model 3 Performance (2018–2023): 4694 × 1850 × 1443 mm, wheelbase 2875 mm, 1847 kg, dual motor AWD ≈ 377 kW / ≈ 660 Nm, single-speed 9:1, 0–100 ≈ 3.3 s, Vmax 261 km/h, battery in the floor (very low CG)",
		"length": 4.694, "width": 1.85, "height": 1.443, "wheelbase": 2.875, "track": 1.58,
		"clearance": 0.14, "tyre_radius": 0.345, "tyre_width": 0.235, "turning_circle": 11.7,
		"mass": 1847.0, "cg_height": 0.44, "weight_front": 0.48,
		"drive": "AWD", "front_split": 0.38, "electric": true, "power_kw": 377.0, "torque_nm": 660.0,
		"idle_rpm": 0.0, "peak_torque_rpm": 6000.0, "redline_rpm": 18000.0,
		"gears": [9.0], "final_drive": 1.0, "reverse_ratio": 9.0,
		"efficiency": 0.92, "shift_time": 0.0, "top_speed_kmh": 261.0,
		"mu": 1.08, "rear_grip": 1.0, "brake_g": 1.05, "susp_hz": 1.7, "roll": 0.12,
		"cd_a": 0.51, "paint": [0.9, 0.9, 0.92], "paint2": [0.03, 0.03, 0.035], "metallic": 0.5, "rim": [0.12, 0.12, 0.13],
		"boost": 1.1, "hp": 900.0,
	},
	# ---- original battle vehicles (kept, now on the same physics) ----
	"sport": {"name_ar": "سيارة رياضية", "name_en": "Sports car", "style": "legacy_sport",
		"length": 4.4, "width": 2.0, "height": 0.9, "wheelbase": 3.0, "track": 1.9, "tyre_radius": 0.36, "clearance": 0.15,
		"mass": 1100.0, "power_kw": 240.0, "torque_nm": 420.0, "redline_rpm": 7200.0, "peak_torque_rpm": 5000.0,
		"gears": [3.4, 2.2, 1.6, 1.25, 1.0, 0.82], "final_drive": 3.7, "top_speed_kmh": 230.0, "mu": 1.1,
		"paint": [0.22, 0.08, 0.42], "seats": 2, "show_occupants": true, "hp": 500.0, "cd_a": 0.65},
	"suv": {"name_ar": "دفع رباعي", "name_en": "4x4", "style": "legacy_suv",
		"length": 4.6, "width": 2.2, "height": 1.4, "wheelbase": 3.0, "track": 2.1, "tyre_radius": 0.46, "clearance": 0.25,
		"mass": 1700.0, "drive": "AWD", "front_split": 0.5, "power_kw": 170.0, "torque_nm": 420.0, "redline_rpm": 5800.0,
		"gears": [4.2, 2.5, 1.6, 1.2, 1.0, 0.8], "final_drive": 3.9, "top_speed_kmh": 170.0, "mu": 1.0, "susp_travel": 0.25, "susp_hz": 1.3,
		"paint": [0.3, 0.31, 0.28], "metallic": 0.1, "seats": 4, "show_occupants": true, "hp": 800.0, "cd_a": 1.2},
	"truck": {"name_ar": "شاحنة نقل", "name_en": "Cargo truck", "style": "legacy_truck",
		"length": 6.6, "width": 2.5, "height": 1.8, "wheelbase": 4.6, "track": 2.4, "tyre_radius": 0.55, "clearance": 0.3,
		"mass": 3200.0, "drive": "AWD", "front_split": 0.35, "power_kw": 200.0, "torque_nm": 1000.0, "idle_rpm": 600.0, "peak_torque_rpm": 1600.0, "redline_rpm": 3000.0,
		"gears": [6.0, 3.6, 2.2, 1.5, 1.0, 0.8], "final_drive": 4.6, "top_speed_kmh": 110.0, "mu": 0.95, "susp_travel": 0.25, "susp_hz": 1.2,
		"paint": [0.32, 0.33, 0.25], "metallic": 0.05, "seats": 4, "show_occupants": true, "hp": 1200.0, "cd_a": 3.5},
	"rhino": {"name_ar": "رينو المدرعة", "name_en": "Rhino APC", "style": "legacy_rhino",
		"length": 5.8, "width": 2.7, "height": 1.9, "wheelbase": 3.8, "track": 2.6, "tyre_radius": 0.62, "clearance": 0.35,
		"mass": 4200.0, "drive": "AWD", "front_split": 0.5, "power_kw": 300.0, "torque_nm": 1500.0, "idle_rpm": 600.0, "peak_torque_rpm": 1500.0, "redline_rpm": 3200.0,
		"gears": [6.5, 3.8, 2.4, 1.6, 1.1, 0.85], "final_drive": 4.8, "top_speed_kmh": 100.0, "mu": 1.0, "susp_travel": 0.35, "susp_hz": 1.2,
		"paint": [0.12, 0.12, 0.14], "metallic": 0.1, "seats": 4, "show_occupants": true, "hp": 2200.0, "cd_a": 4.5},
	"moto": {"name_ar": "دراجة نارية", "name_en": "Motorbike", "style": "legacy_moto",
		"length": 2.1, "width": 0.6, "height": 0.8, "wheelbase": 1.45, "track": 0.28, "tyre_radius": 0.36, "clearance": 0.15,
		"mass": 380.0, "power_kw": 110.0, "torque_nm": 115.0, "idle_rpm": 1200.0, "peak_torque_rpm": 9000.0, "redline_rpm": 12500.0,
		"gears": [2.6, 1.9, 1.5, 1.25, 1.08, 0.96], "final_drive": 6.2, "top_speed_kmh": 230.0, "mu": 1.1,
		"paint": [0.5, 0.2, 0.9], "seats": 2, "show_occupants": true, "hp": 250.0, "cd_a": 0.45, "turning_circle": 6.0},
}

## Ids in spawn rotation (the battle uses these).
const ROAD_CARS := ["muscle", "hyper", "ev"]

# ------------------------------------------------------------------ fields
var id := ""
var d := {}

static func has_id(vid: String) -> bool:
	return catalog.has(vid)

## Full record for `vid` (defaults ← base ← entry).
static func get_spec(vid: String) -> VehicleData:
	var v := VehicleData.new()
	v.id = vid
	v.d = DEFAULTS.duplicate(true)
	var e: Dictionary = catalog.get(vid, {})
	var base := str(e.get("base", ""))
	if base != "" and base != vid and catalog.has(base):
		for k in catalog[base]:
			v.d[k] = catalog[base][k]
	for k in e:
		v.d[k] = e[k]
	return v

## Adds or replaces a vehicle. Returns "" on success or an error message.
static func register(vid: String, src: Dictionary) -> String:
	if vid == "":
		return "empty vehicle id"
	var e := {}
	for k in src:
		var key := str(k)
		if key != "base" and not DEFAULTS.has(key):
			return "unknown key '%s'" % key
		e[key] = src[k]
	var base := str(e.get("base", ""))
	if base != "" and not catalog.has(base):
		return "unknown base '%s'" % base
	var t := get_spec(vid) if catalog.has(vid) else (get_spec(base) if base != "" else get_spec(""))
	for k in e:
		if k != "base":
			t.d[k] = e[k]
	var err := t.validate()
	if err != "":
		return err
	catalog[vid] = e if base != "" or not catalog.has(vid) else _merge(catalog[vid], e)
	return ""

static func _merge(a: Dictionary, b: Dictionary) -> Dictionary:
	var o := a.duplicate(true)
	for k in b:
		o[k] = b[k]
	return o

## Sanity limits so a typo in a mod can't explode the physics.
func validate() -> String:
	var rules := {"length": [1.5, 20.0], "width": [0.4, 4.0], "height": [0.6, 5.0], "wheelbase": [0.8, 12.0],
		"mass": [80.0, 60000.0], "tyre_radius": [0.15, 1.2], "power_kw": [1.0, 3000.0], "torque_nm": [1.0, 20000.0],
		"top_speed_kmh": [10.0, 520.0], "mu": [0.2, 2.5], "brake_g": [0.2, 2.5], "redline_rpm": [100.0, 25000.0]}
	for k in rules:
		var x := float(d[k])
		if x < rules[k][0] or x > rules[k][1]:
			return "%s = %s is outside %s–%s" % [k, x, rules[k][0], rules[k][1]]
	if float(d.wheelbase) >= float(d.length):
		return "wheelbase must be shorter than length"
	if (d.gears as Array).is_empty():
		return "gears must list at least one ratio"
	if not str(d.drive) in ["RWD", "FWD", "AWD"]:
		return "drive must be RWD, FWD or AWD"
	return ""

func f(key: String) -> float:
	return float(d[key])

func color(key: String) -> Color:
	var a: Array = d[key]
	return Color(float(a[0]), float(a[1]), float(a[2]))

func display_name() -> String:
	return Game.L(str(d.name_ar), str(d.name_en))

func is_legacy() -> bool:
	return str(d["style"]).begins_with("legacy_")

## Steering lock (rad) from the turning circle: sin(lock) = wheelbase / R.
func steer_lock() -> float:
	var r := maxf(f("turning_circle") * 0.5 - f("track") * 0.5, f("wheelbase") + 0.1)
	return asin(clampf(f("wheelbase") / r, 0.05, 0.95))

## Engine / motor torque (Nm) at `rpm`, full throttle, limited by max power.
func torque_at(rpm: float) -> float:
	var t := f("torque_nm")
	var w := maxf(rpm, 1.0) * TAU / 60.0
	if bool(d.electric):
		return minf(t, f("power_kw") * 1000.0 / w)
	var idle := f("idle_rpm")
	var peak := f("peak_torque_rpm")
	var k := 1.0
	if rpm < peak:
		k = lerpf(0.62, 1.0, smoothstep(idle, peak, rpm))
	return minf(t * k, f("power_kw") * 1000.0 / w)

func total_ratio(gear: int) -> float:
	var g: Array = d.gears
	if gear < 0:
		return f("reverse_ratio") * f("final_drive")
	return float(g[clampi(gear - 1, 0, g.size() - 1)]) * f("final_drive")

## Spring stiffness per unit mass for Godot's VehicleWheel3D (k / m per wheel)
## from the ride frequency: k_wheel = m_wheel · (2π f)², and Godot multiplies
## the stiffness by the body mass and the 4 wheels share it.
func spring_rate() -> float:
	var w := TAU * f("susp_hz")
	return w * w / 4.0

func to_dict() -> Dictionary:
	return d.duplicate(true)
