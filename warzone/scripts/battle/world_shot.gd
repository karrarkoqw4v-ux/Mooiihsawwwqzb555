extends SceneTree
## Dev tool: godot -s res://scripts/battle/world_shot.gd -- out_dir
## Builds the map and saves screenshots from fixed camera spots.

func _initialize() -> void:
	_run.call_deferred()

func _run() -> void:
	var t0 := Time.get_ticks_msec()
	var root3 := Node3D.new()
	get_root().add_child(root3)
	var w := World.new()
	w.quality = 2
	root3.add_child(w)
	w.build()
	print("world built in ", Time.get_ticks_msec() - t0, " ms")
	Battle.make_environment(root3, 2, 0)
	var cam := Camera3D.new()
	cam.far = 3000
	root3.add_child(cam)
	cam.make_current()
	var out: String = OS.get_cmdline_user_args()[0]
	var spots := [
		["overview", Vector3(0, 700, 900), Vector3(0, 0, 0)],
		["airport", Vector3(-300, 60, 640), Vector3(-480, 6, 400)],
		["city", Vector3(500, 40, 120), Vector3(380, 10, -40)],
		["street", Vector3(300, 12, -40), Vector3(420, 12, -40)],
		["bridge", Vector3(40, 20, 160), Vector3(-40, 12, 90)],
		["village", Vector3(-520, 30, -60), Vector3(-600, 12, -150)],
		["mountains", Vector3(0, 150, -300), Vector3(200, 60, -650)],
		["port", Vector3(500, 40, 650), Vector3(600, 3, 820)],
		["interior", Vector3(0, 0, 0), Vector3(0, 0, 0)],
	]
	for s in spots:
		if s[0] == "interior":
			# inside the first city building near centre
			var br: Array = w.building_rects[40]
			var c: Vector2 = br[0]
			var y := World.height(c.x, c.y) + 1.8
			cam.position = Vector3(c.x + 3, y, c.y + 2)
			cam.look_at(Vector3(c.x - 5, y - 0.3, c.y - 4))
		else:
			cam.position = s[1]
			cam.look_at(s[2])
		for i in 8:
			await process_frame
		await RenderingServer.frame_post_draw
		get_root().get_texture().get_image().save_jpg(out.path_join(s[0] + ".jpg"), 0.85)
		print("shot ", s[0])
	quit()
