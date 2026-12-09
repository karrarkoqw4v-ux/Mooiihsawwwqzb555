# Mobile HUD, character stability & camera

## Files
| file | role |
|---|---|
| `scripts/core/mobile_ui_metrics.gd` | phone measurements (dp / sp from the real dpi), safe area, HUD layout records, save / load |
| `scripts/hud_editor.gd` | the layout editor (Settings → Controls → Edit HUD, or in-match Menu → Edit HUD) |
| `scripts/battle/controls.gd` | builds the battle HUD from the layout; touch hit-testing (nearest centre, ≥ 48 dp) |
| `scripts/character/player_controller.gd` | ground motor used by the player AND bots: floor settings, step-up, ledge probe, landing |
| `scripts/character/camera_rig.gd` | spring-arm third person, first person, smooth blends, stable pivot |

## Measurements (all computed for the actual screen)
`units = dp × dpi / 160 / canvas_scale` — the canvas is 1672 × 941 design units stretched to the screen.

| rule | value |
|---|---|
| touch area of every round button | ≥ 48 dp (invisible growth if the circle is smaller) |
| visible button | ≥ 40 dp across |
| HUD text | ≥ 14 sp (small) / 18 sp (body) / 24 sp (titles), × player text scale |
| margin | system safe area (notch, rounded corners) + 10 dp |
| per element | position, size 0.65–1.65×, opacity 25–100 %, text 0.8–1.6×, show / hide, reset |
| global | whole-HUD size 0.7–1.4×, whole-HUD text 0.8–1.6×, reset all |

The layout is saved in `Game.settings.hud_layout` (`user://`), so it survives restarts and APK updates.
Overlapping buttons are outlined red in the editor with a warning.

## Character on edges / stairs / slopes
* `floor_max_angle` 46°, `floor_snap_length` 0.45 m (0 while rising), `wall_min_slide_angle` 15°, constant speed on slopes.
* Steps up to 0.36 m are climbed without jumping; higher obstacles need a jump (1.1 m jump height).
* Standing on an edge is stable; walking off a drop enters the **Fall** state and lands cleanly.
* Crouched or aiming, the soldier stops at drops over 1.2 m (edge protection).
* Step pops are smoothed on the model and the camera (max 6 cm per frame in the test).
* House entrances have steps down to the ground on slopes.

## Tests
```
godot -- --battletest   with   BT_ONLY=edges   (11 tests: steps, edge, fall, slopes, camera vs wall, FPP blend)
                                BT_ONLY=hud     (8 tests: simulated 6.5" phone with a notch — 48 dp, 14 sp, safe area, editor)
                                BT_ONLY=house   (15)   BT_ONLY=moves  (14)
```
Simulate a phone on PC: environment variable `WZ_DPI=400` (or any dpi).
