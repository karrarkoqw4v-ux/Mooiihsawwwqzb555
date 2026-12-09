# Vehicles — real-world specs, physics and driving HUD (v0.9.0)

The project is **Godot 4.4 (Mobile renderer)**, not Unreal. Everything below is the
Godot equivalent of the UE5 plan (DataAsset → `VehicleData`, Chaos vehicle → `BaseVehicle`,
UMG mobile HUD → `controls.gd` + `MobileUIMetrics`). Units: **1 Godot unit = 1 metre**
(UE: 1 unit = 1 cm, so divide UE numbers by 100).

## Folders

| Folder | What |
|---|---|
| `scripts/vehicles/` | `vehicle_data.gd` (specs registry), `base_vehicle.gd` (physics, seats, lights, FX), `car_body_builder.gd` (lofted car bodies + wheels) |
| `scripts/character/` | `player_controller.gd`, `camera_rig.gd` (on-foot motor and camera) |
| `scripts/battle/weapons.gd` | weapons (detailed weapons come in a later phase) |
| `scripts/world/` | houses, interiors, world builder, doors |
| `scripts/core/` + `scripts/battle/controls.gd` + `scripts/hud_editor.gd` | mobile UI metrics, battle HUD, HUD editor |
| `mods/*.json` | data mods (weapons, props, houses, characters, **vehicles**) |

## Built-in road cars (published specs of the real models)

| id | In-game name | Reference (real car) | L × W × H (m) | Wheelbase | Mass | Drive | Power / torque | Gearbox |
|---|---|---|---|---|---|---|---|---|
| `muscle` | Thunder V8 | Dodge Charger R/T Scat Pack 2015–23 | 5.04 × 1.905 × 1.48 | 3.052 | 1950 kg | RWD | 362 kW / 644 Nm V8 | 8-speed auto |
| `hyper` | Vortex HX | Bugatti Chiron | 4.544 × 2.038 × 1.212 | 2.711 | 1995 kg | AWD | 1103 kW / 1600 Nm W16 | 7-speed DCT, active wing |
| `ev` | Ion S | Tesla Model 3 Performance | 4.694 × 1.85 × 1.443 | 2.875 | 1847 kg | AWD (dual motor) | ≈377 kW / ≈660 Nm | single speed 9:1 |

The names and bodies are **original**: the makers' names, logos and body designs are
trademarks, and a published game needs a licence to show them. The `ref` field keeps
the source of each number. Rename freely in a private build.

Measured by the automated test (`BT_ONLY=cars`) against the real cars:

| | 0–100 km/h | 0–200 km/h | 100–0 km/h |
|---|---|---|---|
| hyper | ≈ 2.4 s (real 2.4) | ≈ 6.0 s (real 6.1) | 200–0 ≈ 125 m (real ≈ 120) |
| ev | ≈ 3.5 s (real 3.3) | — | ≈ 38 m (real ≈ 35) |
| muscle | ≈ 4.9 s (real 4.3) | — | ≈ 42 m (real ≈ 36) |

## Physics (`BaseVehicle`, per physics tick)

* **Drivetrain**: torque curve capped by max power, automatic gearbox (up- and down-shifts with shift time), final drive, efficiency, rotating-inertia factor, rev / top-speed limiters, reverse, nitro.
* **Traction**: RWD / FWD / AWD split, weight transfer, traction control, ABS, hand-brake (rear lock + 55 % rear grip → drift).
* **Tyres per surface**: asphalt 1.0, concrete 0.95, dirt 0.72, grass 0.62, sand 0.55, snow 0.4 (× 0.85 in rain).
* **Aero**: drag ½ρ·CdA·v², downforce ½ρ·ClA·v², rolling resistance; the hypercar wing rises above 120 km/h and becomes an air-brake when braking.
* **Suspension**: ride frequency (Hz) and damping ratio from the spec → spring and damper per wheel; the static sag puts the body at its real ride height.
* **Steering**: lock from the real turning circle, Ackermann geometry, speed-sensitive.
* **Visuals**: headlights (+ one spot light on the player's car), brake lights, reverse lights, blinking indicators / hazards, tyre smoke and skid marks, engine smoke → fire → explosion, doors that open when you get in or out.
* **Seats**: driver + passengers; **Switch seat** button; passengers can shoot from the window (the ray ignores your own car).

## Add a car

JSON mod (`mods/my_cars.json`, or on a phone `Android/data/com.warzonex.game/files/mods/`):

```json
{ "id": "my_cars", "vehicles": {
    "gt": { "base": "muscle", "name_en": "GT", "name_ar": "جي تي",
            "length": 4.79, "width": 1.92, "height": 1.38, "wheelbase": 2.72,
            "mass": 1700, "power_kw": 450, "torque_nm": 650,
            "paint": [0.9, 0.9, 0.95],
            "model": "res://mods/gt.glb", "model_scale": 1.0,
            "model_wheels": {"fl": "Wheel_FL", "fr": "Wheel_FR", "rl": "Wheel_RL", "rr": "Wheel_RR"} } } }
```

or from code: `Registry.register_vehicle("gt", {...})`. Every key is listed in
`VehicleData.DEFAULTS`; bad values are rejected (see the log).

## Linking a model (FBX / GLB)

1. Export the car as **GLB** (Godot imports FBX too, but GLB is safer). Scale it in metres. Its front must face **−Z** (or set `model_yaw_deg`: 180). Its origin goes on the ground, under the middle of the wheelbase (adjust with `model_offset`).
2. Put it under `res://` (e.g. `res://assets/vehicles/gt.glb`) and let the editor import it.
3. Set `"model"` in the vehicle record. The lofted body is hidden and the physics stays the same (it reads the spec, not the mesh).
4. Separate wheel nodes in the GLB? List them in `model_wheels`. They are moved under the physics wheels, so they spin, steer and follow the suspension.
5. Lights: name the materials with `brake` / `tail`, `head` and `reverse`. They then light up when braking, driving or reversing.

## Driving HUD (automatic, editable)

When you get into the **driver's seat**, the foot buttons hide and these appear:
◀ ▶ steering (or the joystick: *Steer: stick* in the editor), **Gas**, **Brake / reverse**
(hold at a stand-still), **Drift** (hand-brake), **NOS**, **Horn**, **Seat**, **Get out**, and a
speedometer (km/h, gear, revs, nitro, car health). As a **passenger** you get fire / aim / reload,
Seat and Get out. Back on foot, the normal HUD returns.

The HUD editor (Settings → Controls → Edit HUD, or the in-match menu) has a
**HUD: on foot / driving / passenger** button. Each layout's buttons can be dragged,
resized (0.65–1.65×), faded (25–100 %), text-scaled, hidden and reset. The layout is saved to
`user://` and checked for overlapping buttons per situation.

Keyboard / pad: W/S gas and brake, A/D steer, Space hand-brake, Shift nitro, triggers gas / brake.

## Tests

```
BT_ONLY=cars … -- --battletest
```

21 checks:
* real specs; mod loading and validation;
* steering lock; body dimensions within 3–4 % of the real car; ride height;
* 0–100 / 0–200 times; gear shifts; braking distance; brake lights; air-brake wing; reverse gear;
* grass vs asphalt grip; drift skid marks; crash damage;
* entering the car with the door opening; HUD drive / ride / foot switching; passenger shooting.
