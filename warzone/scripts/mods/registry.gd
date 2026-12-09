class_name Registry
extends RefCounted
## Content registry: everything the game can spawn is looked up here by id.
##
##   characters  id -> {name_ar, name_en, model, scale}
##   weapons     id -> stats (merged into Weapons.DEFS so all game code sees them)
##   props       id -> {boxes: [[x, y, z, sx, sy, sz, material], ...], collide}
##   houses      id -> house blueprint (see HouseBuilder + InteriorBuilder for the format)
##   vehicles    id -> real-world spec (see VehicleData: size, mass, engine, gears, grip, model)
##
## Built-in content is declared below. Mods are JSON files read at start-up from
##   res://mods/*.json   (shipped with the game)
##   user://mods/*.json  (dropped in by players; on Android this is the app's
##                        files folder: /Android/data/com.warzonex.game/files/mods)
## A mod file can contain any of the five sections. An entry with an existing id
## replaces the built-in one; a new id adds content. See mods/example_mod.json.

const MOD_DIRS := ["res://mods", "user://mods"]

static var loaded := false
static var mods: Array = []      # [{id, name, path, counts}]
static var errors: Array = []    # human-readable load problems (shown in logs)

# ------------------------------------------------------------------ characters
static var characters := {
	"soldier": {"name_ar": "جندي النخبة", "name_en": "Elite soldier", "model": "res://assets/models/Soldier.glb", "scale": 1.0},
	# realistic human bodies, animated with the soldier clips (HumanKit)
	"wajih": {"name_ar": "الوجيه", "name_en": "Al-Wajih", "model": "res://assets/characters/human_m.glb", "scale": 1.0, "human": "m"},
	"noor": {"name_ar": "نور", "name_en": "Noor", "model": "res://assets/characters/human_f.glb", "scale": 1.0, "human": "f"},
}

## Character id for a look: an explicit pick, otherwise by gender.
static func character_for(look: Dictionary) -> String:
	ensure()
	var id := str(look.get("character", ""))
	if characters.has(id):
		return id
	return "noor" if str(look.get("gender", "m")) == "f" else "wajih"

# ------------------------------------------------------------------ props
## Box lists in prop space: origin on the floor at the prop's centre, +Z is the
## prop's front (the side you use: sofa seat, wardrobe doors, TV screen).
## Materials: wood, wood_dark, fabric_red, fabric_blue, fabric_grey, white,
## metal, black, glass, stone, mattress, plant, plaster.
static var props := {
	"bed": {"collide": true, "boxes": [
		[0, 0.2, 0, 1.7, 0.3, 2.15, "wood_dark"], [0, 0.45, 0.04, 1.6, 0.22, 2.02, "mattress"],
		[0, 0.575, 0.38, 1.64, 0.06, 1.36, "fabric_blue"], [-0.4, 0.62, -0.72, 0.6, 0.12, 0.36, "white"],
		[0.4, 0.62, -0.72, 0.6, 0.12, 0.36, "white"], [0, 0.62, -1.04, 1.7, 1.04, 0.08, "wood_dark"]]},
	"single_bed": {"collide": true, "boxes": [
		[0, 0.2, 0, 1.0, 0.3, 2.1, "wood_dark"], [0, 0.45, 0.04, 0.92, 0.2, 2.0, "mattress"],
		[0, 0.565, 0.4, 0.95, 0.05, 1.3, "fabric_red"], [0, 0.6, -0.72, 0.6, 0.12, 0.36, "white"],
		[0, 0.55, -1.02, 1.0, 0.9, 0.06, "wood_dark"]]},
	"wardrobe": {"collide": true, "boxes": [
		[0, 1.0, 0, 1.2, 2.0, 0.6, "wood"], [0, 1.0, 0.301, 0.012, 1.9, 0.01, "black"],
		[-0.08, 1.05, 0.31, 0.03, 0.25, 0.03, "metal"], [0.08, 1.05, 0.31, 0.03, 0.25, 0.03, "metal"]]},
	"sofa": {"collide": true, "boxes": [
		[0, 0.22, 0, 2.0, 0.36, 0.9, "fabric_grey"], [0, 0.45, 0.06, 1.7, 0.14, 0.76, "fabric_grey"],
		[0, 0.66, -0.35, 2.0, 0.6, 0.2, "fabric_grey"], [-0.93, 0.47, 0, 0.16, 0.5, 0.9, "fabric_grey"],
		[0.93, 0.47, 0, 0.16, 0.5, 0.9, "fabric_grey"], [-0.55, 0.62, -0.18, 0.5, 0.36, 0.12, "fabric_red"]]},
	"table": {"collide": true, "boxes": [
		[0, 0.745, 0, 1.4, 0.05, 0.8, "wood"], [-0.63, 0.36, -0.33, 0.06, 0.72, 0.06, "wood_dark"],
		[0.63, 0.36, -0.33, 0.06, 0.72, 0.06, "wood_dark"], [-0.63, 0.36, 0.33, 0.06, 0.72, 0.06, "wood_dark"],
		[0.63, 0.36, 0.33, 0.06, 0.72, 0.06, "wood_dark"]]},
	"chair": {"collide": false, "boxes": [
		[0, 0.45, 0, 0.45, 0.05, 0.45, "wood"], [-0.19, 0.22, -0.19, 0.04, 0.44, 0.04, "wood_dark"],
		[0.19, 0.22, -0.19, 0.04, 0.44, 0.04, "wood_dark"], [-0.19, 0.22, 0.19, 0.04, 0.44, 0.04, "wood_dark"],
		[0.19, 0.22, 0.19, 0.04, 0.44, 0.04, "wood_dark"], [0, 0.82, -0.21, 0.45, 0.7, 0.04, "wood"]]},
	"counter": {"collide": true, "boxes": [
		[0, 0.44, 0, 2.4, 0.88, 0.6, "white"], [0, 0.9, 0.01, 2.44, 0.04, 0.64, "stone"],
		[0.45, 0.915, 0.02, 0.55, 0.02, 0.42, "metal"], [-0.6, 0.45, 0.302, 1.0, 0.7, 0.01, "wood"],
		[0.6, 0.45, 0.302, 1.0, 0.7, 0.01, "wood"], [0, 1.75, -0.12, 2.4, 0.7, 0.36, "white"]]},
	"fridge": {"collide": true, "boxes": [
		[0, 0.9, 0, 0.7, 1.8, 0.68, "white"], [0, 1.15, 0.342, 0.68, 0.01, 0.005, "black"],
		[-0.27, 1.45, 0.36, 0.03, 0.4, 0.03, "metal"], [-0.27, 0.65, 0.36, 0.03, 0.3, 0.03, "metal"]]},
	"tv": {"collide": true, "boxes": [
		[0, 0.25, 0, 1.6, 0.5, 0.45, "wood_dark"], [0, 0.86, -0.05, 1.25, 0.72, 0.05, "black"],
		[0, 0.86, -0.02, 1.18, 0.65, 0.01, "glass"], [0, 0.52, -0.05, 0.3, 0.04, 0.2, "black"]]},
	"shelf": {"collide": true, "boxes": [
		[-0.48, 0.9, 0, 0.04, 1.8, 0.35, "wood"], [0.48, 0.9, 0, 0.04, 1.8, 0.35, "wood"],
		[0, 0.9, -0.16, 1.0, 1.8, 0.02, "wood_dark"], [0, 0.05, 0, 1.0, 0.04, 0.35, "wood"],
		[0, 0.5, 0, 1.0, 0.04, 0.35, "wood"], [0, 0.95, 0, 1.0, 0.04, 0.35, "wood"],
		[0, 1.4, 0, 1.0, 0.04, 0.35, "wood"], [0, 1.8, 0, 1.0, 0.04, 0.35, "wood"],
		[-0.25, 0.65, 0, 0.3, 0.26, 0.22, "fabric_red"], [0.2, 1.1, 0, 0.45, 0.26, 0.22, "fabric_blue"]]},
	"rug": {"collide": false, "boxes": [[0, 0.006, 0, 2.4, 0.012, 1.7, "fabric_red"], [0, 0.008, 0, 2.0, 0.012, 1.3, "fabric_grey"]]},
	"bathtub": {"collide": true, "boxes": [
		[0, 0.28, 0, 1.7, 0.56, 0.75, "white"], [0, 0.5, 0, 1.5, 0.1, 0.55, "glass"]]},
	"toilet": {"collide": true, "boxes": [
		[0, 0.2, 0.05, 0.4, 0.4, 0.55, "white"], [0, 0.6, -0.22, 0.42, 0.5, 0.18, "white"]]},
	"desk": {"collide": true, "boxes": [
		[0, 0.74, 0, 1.3, 0.04, 0.65, "wood"], [-0.6, 0.36, 0, 0.04, 0.72, 0.6, "wood_dark"],
		[0.6, 0.36, 0, 0.04, 0.72, 0.6, "wood_dark"], [0.2, 0.98, -0.15, 0.55, 0.38, 0.03, "black"]]},
	"crate": {"collide": true, "boxes": [
		[0, 0.36, 0, 0.8, 0.72, 0.8, "wood"], [0, 0.36, 0.401, 0.8, 0.1, 0.01, "wood_dark"],
		[0, 0.36, -0.401, 0.8, 0.1, 0.01, "wood_dark"]]},
	"plant": {"collide": false, "boxes": [
		[0, 0.18, 0, 0.36, 0.36, 0.36, "stone"], [0, 0.7, 0, 0.5, 0.7, 0.5, "plant"]]},
}

# ------------------------------------------------------------------ houses
## Units are metres; the character is 1.8 m tall. x is width, z depth, the front
## ("s") faces +z. Exterior walls are 0.30 m thick, so the inside spans
## x in [-w/2 + 0.3, w/2 - 0.3] (same for z).
##   openings   [{side n/s/e/w, at (x for n/s, z for e/w), type door/window, floor, width, open}]
##   walls      interior walls [{line [x0, z0, x1, z1] (axis-aligned), doors [at], floor}]
##   stairs     [{x, z (bottom centre), dir n/s/e/w (climbing), floor, width}] (16 × 0.2 m steps, 4.8 m run)
##   balconies  [{side, at, width, depth, floor}] (put a door on that side/floor)
##   details    [{type ac/pipe, side, at, floor}]
##   rooms      [{name, rect [x0, z0, x1, z1], floor, mat}] finished floor per room
##   props      [{id, pos [x, z], rot (deg), floor}]   lamps / loot  [[x, z, floor]]
static var houses := {
	"cottage": {
		"name_ar": "كوخ ريفي", "name_en": "Cottage",
		"size": [10.0, 8.0], "floors": 1, "roof": "gable", "exterior": "plaster_cream", "floor_mat": "parquet",
		"openings": [
			{"side": "s", "at": -2.0, "type": "door"}, {"side": "s", "at": 1.0, "type": "window"},
			{"side": "s", "at": 3.4, "type": "window"}, {"side": "n", "at": -3.2, "type": "window"},
			{"side": "n", "at": 0.0, "type": "window"}, {"side": "n", "at": 3.2, "type": "window"},
			{"side": "e", "at": 0.0, "type": "window"}, {"side": "w", "at": -1.2, "type": "window"},
			{"side": "w", "at": -2.9, "type": "door"},
		],
		"walls": [{"line": [1.6, -3.7, 1.6, 3.7], "doors": [2.3]}],
		"rooms": [
			{"name": "kitchen", "rect": [-4.7, 0.0, -2.6, 3.7], "mat": "tile"},
			{"name": "bedroom", "rect": [1.6, -3.7, 4.7, 3.7], "mat": "carpet_beige"},
		],
		"details": [{"type": "ac", "side": "e", "at": -2.4}],
		"props": [
			{"id": "sofa", "pos": [-2.4, -3.1], "rot": 0}, {"id": "rug", "pos": [-2.4, -1.7], "rot": 0},
			{"id": "tv", "pos": [-2.4, -0.3], "rot": 180}, {"id": "table", "pos": [-0.2, 1.9], "rot": 90},
			{"id": "chair", "pos": [-0.85, 1.9], "rot": 90}, {"id": "chair", "pos": [0.45, 1.9], "rot": -90},
			{"id": "counter", "pos": [-4.35, 1.2], "rot": 90}, {"id": "fridge", "pos": [-4.3, 3.2], "rot": 90},
			{"id": "bed", "pos": [3.4, -2.6], "rot": 0}, {"id": "wardrobe", "pos": [4.4, 1.4], "rot": -90},
			{"id": "shelf", "pos": [3.4, 3.5], "rot": 180}, {"id": "plant", "pos": [1.1, -3.3], "rot": 0},
		],
		"lamps": [[-2.2, 0.0, 0], [3.3, 0.0, 0]],
		"loot": [[-1.0, -1.0, 0], [3.0, 1.0, 0], [-3.3, 2.2, 0]],
	},
	"villa": {
		"name_ar": "فيلا بطابقين", "name_en": "Two-storey villa",
		"size": [12.0, 9.0], "floors": 2, "roof": "flat", "exterior": "plaster_white", "floor_mat": "tile",
		"openings": [
			{"side": "s", "at": 0.0, "type": "door"}, {"side": "s", "at": -3.4, "type": "window"},
			{"side": "s", "at": 3.4, "type": "window"}, {"side": "n", "at": -3.0, "type": "window"},
			{"side": "n", "at": 0.0, "type": "window"}, {"side": "n", "at": 4.0, "type": "door"},
			{"side": "e", "at": -2.0, "type": "window"}, {"side": "e", "at": 2.0, "type": "window"},
			{"side": "s", "at": -4.0, "type": "window", "floor": 1}, {"side": "s", "at": -1.3, "type": "window", "floor": 1},
			{"side": "s", "at": 4.0, "type": "door", "floor": 1},
			{"side": "n", "at": -2.6, "type": "window", "floor": 1}, {"side": "n", "at": 3.4, "type": "window", "floor": 1},
			{"side": "e", "at": 0.0, "type": "window", "floor": 1}, {"side": "w", "at": 2.4, "type": "window", "floor": 1},
		],
		"walls": [
			{"line": [-4.3, -1.2, 5.7, -1.2], "doors": [2.6]},
			{"line": [1.2, -4.2, 1.2, 4.2], "doors": [-2.6, 2.4], "floor": 1},
		],
		"stairs": [{"x": -5.05, "z": 3.4, "dir": "n", "floor": 0, "width": 1.2}],
		"balconies": [{"side": "s", "at": 4.0, "width": 3.0, "depth": 1.4, "floor": 1}],
		"details": [{"type": "ac", "side": "e", "at": 3.6, "floor": 1}, {"type": "ac", "side": "w", "at": -3.0}],
		"rooms": [
			{"name": "living", "rect": [-5.7, -1.2, 5.7, 4.2], "mat": "parquet"},
			{"name": "bedroom", "rect": [1.2, -4.2, 5.7, 4.2], "mat": "carpet_grey", "floor": 1},
			{"name": "hall", "rect": [-5.7, -4.2, 1.2, 4.2], "mat": "parquet", "floor": 1},
		],
		"props": [
			{"id": "sofa", "pos": [-2.4, 3.6], "rot": 180}, {"id": "rug", "pos": [-2.4, 1.9], "rot": 0},
			{"id": "tv", "pos": [-2.4, 0.0], "rot": 0}, {"id": "plant", "pos": [5.3, 3.8], "rot": 0},
			{"id": "counter", "pos": [2.2, -3.8], "rot": 0}, {"id": "fridge", "pos": [5.2, -3.75], "rot": 0},
			{"id": "table", "pos": [-1.4, -2.8], "rot": 0}, {"id": "chair", "pos": [-1.4, -2.15], "rot": 180},
			{"id": "chair", "pos": [-1.4, -3.45], "rot": 0}, {"id": "shelf", "pos": [3.9, 0.2], "rot": 0},
			{"id": "bed", "pos": [3.6, -3.0], "rot": 0, "floor": 1}, {"id": "wardrobe", "pos": [5.3, 1.2], "rot": -90, "floor": 1},
			{"id": "desk", "pos": [2.2, 3.8], "rot": 180, "floor": 1}, {"id": "chair", "pos": [2.2, 3.15], "rot": 0, "floor": 1},
			{"id": "single_bed", "pos": [-1.4, -3.1], "rot": 0, "floor": 1}, {"id": "bathtub", "pos": [-2.0, 3.8], "rot": 180, "floor": 1},
			{"id": "toilet", "pos": [0.5, 3.95], "rot": 180, "floor": 1}, {"id": "crate", "pos": [-3.6, -3.5], "rot": 20, "floor": 1},
		],
		"lamps": [[-1.0, 1.6, 0], [2.0, -3.0, 0], [3.6, 0.0, 1], [-1.6, 0.0, 1]],
		"loot": [[2.0, 2.0, 0], [-2.5, -2.5, 0], [3.5, -1.0, 1], [-2.0, 1.0, 1], [-4.0, -3.0, 1]],
	},
	"farmhouse": {
		"name_ar": "بيت المزرعة", "name_en": "Farmhouse",
		"size": [9.0, 7.0], "floors": 1, "roof": "gable", "exterior": "brick", "floor_mat": "wood",
		"openings": [
			{"side": "s", "at": 0.0, "type": "door"}, {"side": "s", "at": -2.7, "type": "window"},
			{"side": "s", "at": 2.7, "type": "window"}, {"side": "n", "at": -0.4, "type": "window"},
			{"side": "n", "at": 2.6, "type": "window"}, {"side": "w", "at": 0.0, "type": "window"},
			{"side": "e", "at": 1.0, "type": "door"},
		],
		"walls": [{"line": [1.4, -3.2, 1.4, 3.2], "doors": [1.6]}],
		"rooms": [{"name": "kitchen", "rect": [-4.2, -3.2, -1.0, -1.6], "mat": "tile_dark"}],
		"props": [
			{"id": "table", "pos": [-1.6, -0.4], "rot": 0}, {"id": "chair", "pos": [-1.6, 0.25], "rot": 180},
			{"id": "chair", "pos": [-1.6, -1.05], "rot": 0}, {"id": "counter", "pos": [-2.7, -2.8], "rot": 0},
			{"id": "crate", "pos": [-3.6, 2.6], "rot": 15}, {"id": "single_bed", "pos": [3.3, -2.1], "rot": 0},
			{"id": "shelf", "pos": [2.6, 3.0], "rot": 180},
		],
		"lamps": [[-1.6, 0.0, 0], [3.0, 0.0, 0]],
		"loot": [[-1.0, 2.0, 0], [3.0, 1.5, 0]],
	},
	"townhouse": {
		"name_ar": "بيت طابقين بشرفة", "name_en": "Townhouse with balcony",
		"size": [11.0, 8.0], "floors": 2, "roof": "gable", "exterior": "brick", "floor_mat": "parquet",
		"openings": [
			{"side": "s", "at": -2.0, "type": "door"}, {"side": "s", "at": -4.3, "type": "window"},
			{"side": "s", "at": 0.0, "type": "window"}, {"side": "s", "at": 3.0, "type": "window"},
			{"side": "n", "at": -3.0, "type": "window"}, {"side": "n", "at": 0.0, "type": "window"},
			{"side": "w", "at": 0.0, "type": "window"},
			{"side": "s", "at": -2.0, "type": "door", "floor": 1}, {"side": "s", "at": -4.4, "type": "window", "floor": 1},
			{"side": "s", "at": 2.6, "type": "window", "floor": 1}, {"side": "n", "at": -3.2, "type": "window", "floor": 1},
			{"side": "n", "at": 2.5, "type": "window", "floor": 1}, {"side": "w", "at": 0.5, "type": "window", "floor": 1},
			{"side": "e", "at": -3.0, "type": "window", "floor": 1},
		],
		"walls": [
			{"line": [1.5, -3.7, 1.5, 3.7], "doors": [0.0]},
			{"line": [1.0, -3.7, 1.0, 3.7], "doors": [-2.6], "floor": 1},
		],
		"stairs": [{"x": 4.55, "z": 3.0, "dir": "n", "floor": 0, "width": 1.2}],
		"balconies": [{"side": "s", "at": -2.0, "width": 3.2, "depth": 1.3, "floor": 1}],
		"details": [{"type": "ac", "side": "e", "at": -2.5}, {"type": "ac", "side": "w", "at": -2.6, "floor": 1}],
		"rooms": [
			{"name": "kitchen", "rect": [1.5, -3.7, 5.2, 3.7], "mat": "tile"},
			{"name": "bedroom", "rect": [-5.2, -3.7, 1.0, 3.7], "mat": "carpet_blue", "floor": 1},
		],
		"props": [
			{"id": "sofa", "pos": [-3.9, 3.1], "rot": 180}, {"id": "rug", "pos": [-3.9, 1.4], "rot": 0},
			{"id": "tv", "pos": [-3.9, -0.3], "rot": 0}, {"id": "table", "pos": [-0.6, -2.4], "rot": 0},
			{"id": "chair", "pos": [-0.6, -1.75], "rot": 180}, {"id": "chair", "pos": [-0.6, -3.05], "rot": 0},
			{"id": "plant", "pos": [0.9, 3.3], "rot": 0}, {"id": "counter", "pos": [2.9, -3.4], "rot": 0},
			{"id": "fridge", "pos": [4.75, -3.35], "rot": 0},
			{"id": "bed", "pos": [-3.6, -2.5], "rot": 0, "floor": 1}, {"id": "wardrobe", "pos": [0.5, 2.0], "rot": -90, "floor": 1},
			{"id": "desk", "pos": [-4.3, 3.35], "rot": 180, "floor": 1}, {"id": "chair", "pos": [-4.3, 2.7], "rot": 0, "floor": 1},
			{"id": "shelf", "pos": [2.3, -3.5], "rot": 0, "floor": 1}, {"id": "crate", "pos": [2.0, 3.1], "rot": 25, "floor": 1},
		],
		"lamps": [[-2.0, 0.0, 0], [3.0, 0.5, 0], [-2.0, 0.0, 1], [2.5, 0.0, 1]],
		"loot": [[-1.0, 1.0, 0], [3.0, 1.5, 0], [-2.0, 0.5, 1], [2.4, 1.0, 1]],
	},
}

# ------------------------------------------------------------------ code API
## Mods written in GDScript (or game code) can register content directly,
## e.g. from an autoload's _ready():
##   Registry.register_weapon("nova", {"base": "volt", "name_en": "Nova", "mag": 60})
##   Registry.register_prop("stool", {"boxes": [[0, 0.3, 0, 0.4, 0.6, 0.4, "wood"]]})
##   Registry.register_house_preset("hut", {"size": [6, 5], ...})
##   Registry.register_character("ranger", {"model": "res://mods/ranger.glb"})
## Each returns true when the entry was accepted (problems go to Registry.errors).
static func register_weapon(id: String, def: Dictionary) -> bool:
	return _add_weapon(id, def, "code")

static func register_prop(id: String, def: Dictionary) -> bool:
	return _add_prop(id, def, "code")

static func register_house_preset(id: String, bp: Dictionary) -> bool:
	return _add_house(id, bp, "code")

static func register_character(id: String, def: Dictionary) -> bool:
	return _add_character(id, def, "code")

## Vehicles: real-world spec records (see VehicleData.DEFAULTS for every key).
##   Registry.register_vehicle("gt", {"base": "muscle", "name_en": "GT", "power_kw": 450, "model": "res://mods/gt.glb"})
static func register_vehicle(id: String, def: Dictionary) -> bool:
	return _add_vehicle(id, def, "code")

static func _add_vehicle(id: String, src: Dictionary, path: String) -> bool:
	var err := VehicleData.register(id, src)
	if err != "":
		errors.append("%s: vehicle %s: %s" % [path, id, err])
		return false
	return true

# ------------------------------------------------------------------ loading
static func ensure() -> void:
	if loaded:
		return
	loaded = true
	_merge_builtin_weapons()
	for dir in MOD_DIRS:
		if dir.begins_with("user://"):
			DirAccess.make_dir_recursive_absolute(dir)
		var da := DirAccess.open(dir)
		if da == null:
			continue
		var files := Array(da.get_files())
		files.sort()
		for f in files:
			# exported builds list "x.json.remap"/"x.json" depending on the import; accept both
			var fname := String(f).trim_suffix(".remap")
			if fname.get_extension().to_lower() == "json":
				load_mod_file(dir.path_join(fname))
	for e in errors:
		push_warning("[mods] " + str(e))
	print("[mods] ", mods.size(), " mod file(s), ", Weapons.DEFS.size(), " weapons, ", props.size(), " props, ", houses.size(), " houses, ", characters.size(), " characters, ", VehicleData.catalog.size(), " vehicles")

static func _merge_builtin_weapons() -> void:
	for id in Weapons.DEFS:
		var d: Dictionary = Weapons.DEFS[id]
		d["builtin"] = true

## Reads one mod file. Returns true when it parsed.
static func load_mod_file(path: String) -> bool:
	var text := FileAccess.get_file_as_string(path)
	if text == "":
		errors.append("%s: empty or unreadable" % path)
		return false
	var data = JSON.parse_string(text)
	if typeof(data) != TYPE_DICTIONARY:
		errors.append("%s: not a JSON object" % path)
		return false
	var counts := {"weapons": 0, "props": 0, "houses": 0, "characters": 0, "vehicles": 0}
	for id in data.get("vehicles", {}):
		if _add_vehicle(str(id), data.vehicles[id], path):
			counts.vehicles += 1
	for id in data.get("weapons", {}):
		if _add_weapon(str(id), data.weapons[id], path):
			counts.weapons += 1
	for id in data.get("props", {}):
		if _add_prop(str(id), data.props[id], path):
			counts.props += 1
	for id in data.get("houses", {}):
		if _add_house(str(id), data.houses[id], path):
			counts.houses += 1
	for id in data.get("characters", {}):
		if _add_character(str(id), data.characters[id], path):
			counts.characters += 1
	mods.append({"id": str(data.get("id", path.get_file().get_basename())), "name": str(data.get("name", "")), "path": path, "counts": counts})
	return true

static func _add_weapon(id: String, src: Dictionary, path: String) -> bool:
	# start from a base weapon so a mod only has to list what it changes
	var base_id := str(src.get("base", "volt"))
	if not Weapons.DEFS.has(base_id):
		base_id = "volt"
	var d: Dictionary = Weapons.DEFS[id].duplicate() if Weapons.DEFS.has(id) else Weapons.DEFS[base_id].duplicate()
	d.erase("builtin")
	for k in ["ar", "en", "kind", "sound"]:
		if src.has(k):
			d[k] = str(src[k])
	if src.has("name_ar"):
		d["ar"] = str(src.name_ar)
	if src.has("name_en"):
		d["en"] = str(src.name_en)
	for k in ["dmg", "rpm", "spread", "range", "recoil", "reload", "zoom"]:
		if src.has(k):
			d[k] = float(src[k])
	for k in ["mag", "pellets"]:
		if src.has(k):
			d[k] = int(src[k])
	if src.has("color"):
		d["color"] = Color.from_string(str(src.color), d.color)
	# validate: ammo pools and sounds are fixed sets
	if not d.kind in Weapons.AMMO_KINDS:
		errors.append("%s: weapon %s has unknown kind '%s' (use %s)" % [path, id, d.kind, Weapons.AMMO_KINDS])
		d["kind"] = "ar"
	if not ResourceLoader.exists("res://assets/sfx/%s.wav" % d.sound):
		d["sound"] = "shot_ar"
	d["dmg"] = clampf(d.dmg, 1.0, 200.0)
	d["rpm"] = clampf(d.rpm, 20.0, 1500.0)
	d["mag"] = clampi(d.mag, 1, 200)
	d["pellets"] = clampi(d.pellets, 1, 16)
	d["mod"] = path
	Weapons.DEFS[id] = d
	if not id in Weapons.ORDER:
		Weapons.ORDER.append(id)
	return true

static func _add_prop(id: String, src: Dictionary, path: String) -> bool:
	var boxes: Array = src.get("boxes", [])
	var clean: Array = []
	for bx in boxes:
		if bx is Array and bx.size() >= 7:
			clean.append([float(bx[0]), float(bx[1]), float(bx[2]), absf(float(bx[3])), absf(float(bx[4])), absf(float(bx[5])), str(bx[6])])
	if clean.is_empty():
		errors.append("%s: prop %s has no valid boxes" % [path, id])
		return false
	props[id] = {"boxes": clean, "collide": bool(src.get("collide", true)), "mod": path}
	return true

static func _add_house(id: String, src: Dictionary, path: String) -> bool:
	var size: Array = src.get("size", [])
	if size.size() != 2 or float(size[0]) < 4.0 or float(size[1]) < 4.0:
		errors.append("%s: house %s needs size [w, d] of at least 4 m" % [path, id])
		return false
	var bp: Dictionary = src.duplicate(true)
	bp["floors"] = clampi(int(bp.get("floors", 1)), 1, 4)
	bp["mod"] = path
	houses[id] = bp
	return true

static func _add_character(id: String, src: Dictionary, path: String) -> bool:
	var model := str(src.get("model", ""))
	if model == "" or not (model.ends_with(".glb") or model.ends_with(".gltf") or model.ends_with(".tscn")):
		errors.append("%s: character %s needs a .glb/.gltf model path" % [path, id])
		return false
	characters[id] = {"name_ar": str(src.get("name_ar", id)), "name_en": str(src.get("name_en", id)), "model": model, "scale": float(src.get("scale", 1.0)), "mod": path}
	return true

## Instantiates a character model. res:// paths load as imported scenes; other
## paths (user://, absolute) are imported at run time with GLTFDocument, so a
## player can drop a .glb next to a mod file. The rig must use Mixamo bone
## names (mixamorig_*) and carry Idle / Walk / Run clips to animate.
static func instantiate_character(id: String, combat := false) -> Node3D:
	ensure()
	var c: Dictionary = characters.get(id, characters.soldier)
	if c.has("human"):
		# in a match operators wear combat kit; the lobby shows their own clothes
		return HumanKit.build(str(c.human), combat or bool(c.get("tactical", false)))
	var path: String = c.model
	var node: Node3D = null
	if path.begins_with("res://"):
		var ps := load(path) as PackedScene
		if ps:
			node = ps.instantiate()
	else:
		var doc := GLTFDocument.new()
		var state := GLTFState.new()
		var full := path if not path.begins_with("user://") else ProjectSettings.globalize_path(path)
		if doc.append_from_file(full, state) == OK:
			node = doc.generate_scene(state) as Node3D
	if node == null:
		errors.append("character %s: could not load %s" % [id, path])
		node = (load(characters.soldier.model) as PackedScene).instantiate()
	elif float(c.get("scale", 1.0)) != 1.0:
		node.scale = Vector3.ONE * float(c.scale)
	return node

static func summary() -> String:
	ensure()
	var lines := []
	for m in mods:
		lines.append("%s (%s): %s" % [m.id, m.path, m.counts])
	return "\n".join(lines)
