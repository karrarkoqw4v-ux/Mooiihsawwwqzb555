# WARZONE X — Modding

A mod is one JSON file placed in either folder:

- `res://mods/` — shipped with the game (see `mods/example_mod.json`)
- `user://mods/` — on Android: `/Android/data/com.warzonex.game/files/mods/`

Loaded by `scripts/mods/registry.gd` at startup. Errors are printed as `[mods] ...` and the bad entry is skipped.

## Weapon
```json
"weapons": { "nova": { "base": "volt", "name_en": "Nova LMG", "name_ar": "نوفا", "kind": "ar",
  "dmg": 19, "rpm": 720, "mag": 60, "spread": 1.6, "recoil": 1.1, "reload": 3.6,
  "color": "#39ff88", "sound": "shot_ar" } }
```
`base` copies an existing weapon (volt / ...), then the given keys override it. `kind` ∈ ar, smg, sg, dmr (ammo type).

## Prop (furniture)
`boxes`: `[x, y, z, sx, sy, sz, material]` — centre and size in metres, +Z = front. `collide`: solid or not.
Materials: plaster, brick, wood, wood_dark, tile, concrete, stone, metal, black, white, glass, mattress, fabric_* , plant ...

## House
Blueprint keys (metres; front "s" faces +z; exterior walls 0.30 m, so the inside spans ±(w/2 − 0.3)):

| key | format |
|---|---|
| `size` | `[w, d]` (≥ 4 m) |
| `floors` | 1–4 (storey = 3.2 m) |
| `roof` | `flat` (walkable, parapet) or `gable` (tiles, gutters, chimney) |
| `exterior`, `floor_mat` | plaster, plaster_cream, plaster_white, plaster_terracotta, plaster_blue, brick / parquet, wood, tile, tile_dark, carpet_beige, carpet_grey, carpet_blue |
| `openings` | `[{side n/s/e/w, at, type door/window, floor, width, open}]` — door 1.1 × 2.2 m, window 1.3 × 1.3 m at 0.95 m |
| `walls` | interior walls `[{line [x0,z0,x1,z1], doors [at], floor}]` — 0.18 m thick, doors 1.0 m |
| `stairs` | `[{x, z, dir, floor, width}]` — 16 steps × 0.20 m, run 4.8 m, the floor above gets a fenced hole |
| `balconies` | `[{side, at, width, depth, floor}]` — add a door on that side/floor |
| `details` | `[{type ac/pipe, side, at, floor}]` |
| `rooms` | `[{name, rect [x0,z0,x1,z1], floor, mat}]` — finished floor per room |
| `props` | `[{id, pos [x,z], rot, floor}]` — pushed back inside the walls automatically |
| `lamps`, `loot` | `[[x, z, floor]]` |

Every door is a real, openable `InteractableDoor` (exterior doors start closed, interior and balcony doors open).
New houses are automatically added to the village rotation.

## Character
```json
"characters": { "ranger": { "path": "user://mods/ranger.glb" } }
```
The GLB must use a Mixamo skeleton (`mixamorig_*` bones) and contain Idle / Walk / Run clips. Falls back to the default soldier.

## From code (GDScript)
```gdscript
Registry.register_weapon("nova", {"base": "volt", "name_en": "Nova", "mag": 60})
Registry.register_prop("stool", {"boxes": [[0, 0.3, 0, 0.4, 0.6, 0.4, "wood"]]})
Registry.register_house_preset("hut", {"size": [6, 5], "openings": [{"side": "s", "at": 0, "type": "door"}]})
Registry.register_character("ranger", {"model": "res://mods/ranger.glb"})
```

## Where the code lives
- `scripts/world/house_builder.gd` — walls, openings, frames, stairs, railings, balconies, roofs
- `scripts/world/interior_builder.gd` — room floors, skirting, furniture, lamps, loot
- `scripts/world/world_builder.gd` — places houses on the terrain, spawns doors + lights
- `scripts/world/interactable_door.gd` — hinged door with moving collision
- `scripts/mods/registry.gd` — all content + mod loading

## Testing
`godot -- --battletest` with `BT_ONLY=house` (15 house / door / balcony tests) or `BT_ONLY=moves` (14 movement tests).
