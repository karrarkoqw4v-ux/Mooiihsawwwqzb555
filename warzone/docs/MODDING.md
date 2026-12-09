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
Blueprint keys: `size [w,d]`, `floors`, `roof` (flat / gable), `exterior`, `floor_mat`,
`openings` [{side n/s/e/w, at, type door/window, floor, width}], `walls` [{line [x0,z0,x1,z1], doors [at], floor}],
`stairs` [{x, z, dir, floor, width}], `props` [{id, pos [x,z], rot, floor}], `lamps` [[x,z,floor]], `loot` [[x,z,floor]].
New houses are automatically added to the village rotation.

## Character
```json
"characters": { "ranger": { "path": "user://mods/ranger.glb" } }
```
The GLB must use a Mixamo skeleton (`mixamorig_*` bones) and contain Idle / Walk / Run clips. Falls back to the default soldier.

## Testing
`godot -- --battletest` with `BT_ONLY=house` (9 collision tests) or `BT_ONLY=moves` (14 movement tests).
