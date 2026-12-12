"""Blender headless scene generator for Fighter Bot Go.

Builds a procedural robot fighter, renders a portrait for each rival plus the
player, and a cinematic menu background. Run:
  blender -b -P make_renders.py -- --out <dir>
"""
import bpy, sys, math, os, random

argv = sys.argv[sys.argv.index("--") + 1:]
OUT = argv[argv.index("--out") + 1]
os.makedirs(OUT, exist_ok=True)

random.seed(11)

CLEANUP = list(bpy.data.objects)


def wipe():
    for coll in (bpy.data.meshes, bpy.data.materials, bpy.data.lights, bpy.data.cameras):
        for block in list(coll):
            if block.users == 0:
                coll.remove(block)


def reset_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)


# ---------------------------------------------------------------- materials

def metal(name, rgb, rough=0.32, metal=0.9):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    bsdf = m.node_tree.nodes["Principled BSDF"]
    bsdf.inputs["Base Color"].default_value = (*rgb, 1)
    bsdf.inputs["Roughness"].default_value = rough
    bsdf.inputs["Metallic"].default_value = metal
    return m


def emit(name, rgb, strength):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    for n in list(nt.nodes):
        nt.nodes.remove(n)
    out = nt.nodes.new("ShaderNodeOutputMaterial")
    em = nt.nodes.new("ShaderNodeEmission")
    em.inputs["Color"].default_value = (*rgb, 1)
    em.inputs["Strength"].default_value = strength
    nt.links.new(em.outputs[0], out.inputs[0])
    return m


def dark_metal():
    return metal("dark", (0.035, 0.04, 0.055), rough=0.5, metal=0.6)


def hex_rgb(h):
    return ((h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255)


# ---------------------------------------------------------------- geometry

def bevel(obj, w=0.02, seg=3):
    mod = obj.modifiers.new("bev", "BEVEL")
    mod.width = w
    mod.segments = seg
    return obj


def box(loc, size, mat, rot=(0, 0, 0)):
    bpy.ops.mesh.primitive_cube_add(location=loc, rotation=rot)
    o = bpy.context.active_object
    o.scale = (size[0] / 2, size[1] / 2, size[2] / 2)
    bpy.ops.object.transform_apply(scale=True)
    o.data.materials.append(mat)
    return bevel(o)


def cyl(loc, r, depth, mat, rot=(0, 0, 0), verts=24):
    bpy.ops.mesh.primitive_cylinder_add(vertices=verts, radius=r, depth=depth, location=loc, rotation=rot)
    o = bpy.context.active_object
    o.data.materials.append(mat)
    return bevel(o, 0.008, 2)


def sphere(loc, r, mat):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=loc, segments=32, ring_count=20)
    o = bpy.context.active_object
    bpy.ops.object.shade_smooth()
    o.data.materials.append(mat)
    return o


def build_robot(primary_hex, secondary_hex, accent_hex, eye_hex, seed=0):
    rng = random.Random(seed)
    P = metal("P", hex_rgb(primary_hex))
    S = metal("S", hex_rgb(secondary_hex), rough=0.4)
    A = emit("A", hex_rgb(accent_hex), 6.0)
    E = emit("E", hex_rgb(eye_hex), 10.0)
    D = dark_metal()

    root = []

    # pelvis + torso
    root.append(box((0, 0, 0.95), (0.34, 0.24, 0.16), D))
    torso = box((0, 0, 1.24), (0.42, 0.30, 0.44), P)
    torso.rotation_euler = (0.06, 0, 0)
    root.append(torso)
    root.append(box((0, 0.16, 1.34), (0.28, 0.05, 0.22), S))       # chest plate
    for i in range(3):                                             # abdomen slats
        root.append(box((0, 0, 1.06 - i * 0.06), (0.3, 0.26, 0.02), D))
    root.append(sphere((0, 0.17, 1.33), 0.055, A))                 # core
    root.append(sphere((0, 0.17, 1.33), 0.09, emit("A2", hex_rgb(accent_hex), 2.0)))

    # head
    head = box((0, 0.05, 1.62), (0.26, 0.26, 0.24), P)
    root.append(head)
    root.append(box((0, 0.16, 1.64), (0.20, 0.04, 0.09), D))       # visor slot
    root.append(box((0, 0.185, 1.64), (0.16, 0.02, 0.05), E))      # visor glow
    root.append(box((0, 0.05, 1.78), (0.03, 0.09, 0.1), S))        # crest
    root.append(cyl((0, 0.05, 1.86), 0.008, 0.12, D))
    root.append(sphere((0, 0.05, 1.93), 0.022, E))                 # antenna tip

    # arms in guard pose
    for side in (-1, 1):
        sx = side * 0.27
        root.append(sphere((sx, 0.02, 1.42), 0.10, P))             # pauldron
        up = cyl((sx + side * 0.06, 0.10, 1.36), 0.055, 0.26, S, rot=(math.radians(55), 0, 0))
        root.append(up)
        elbow = sphere((sx + side * 0.09, 0.20, 1.27), 0.055, D)
        root.append(elbow)
        fo = cyl((sx + side * 0.07, 0.30, 1.24), 0.05, 0.26, S, rot=(math.radians(75), 0, 0))
        root.append(fo)
        root.append(box((sx + side * 0.06, 0.41, 1.28), (0.10, 0.13, 0.10), P))  # fist

    # legs
    for side in (-1, 1):
        sx = side * 0.14
        root.append(cyl((sx, 0, 0.72), 0.065, 0.5, S))
        root.append(sphere((sx, 0.02, 0.47), 0.06, D))
        root.append(cyl((sx, 0.01, 0.24), 0.055, 0.46, S))
        foot = box((sx, 0.06, 0.03), (0.13, 0.30, 0.07), D)
        root.append(foot)

    # battle wear: random small dents as tiny dark cubes
    for i in range(10):
        o = box((rng.uniform(-0.2, 0.2), rng.uniform(-0.14, 0.19), rng.uniform(1.0, 1.55)),
                (rng.uniform(0.02, 0.05), 0.01, rng.uniform(0.02, 0.05)), D)
        root.append(o)

    return root


# ---------------------------------------------------------------- scene setup

def setup_scene(bg=(0.012, 0.014, 0.02)):
    world = bpy.data.worlds.new("w")
    bpy.context.scene.world = world
    world.use_nodes = True
    bg_node = world.node_tree.nodes["Background"]
    bg_node.inputs[0].default_value = (*bg, 1)
    bg_node.inputs[1].default_value = 1.0
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 48
    scene.cycles.use_denoising = True
    scene.cycles.device = "CPU"
    scene.render.film_transparent = False
    return scene


def key_lights():
    key = bpy.data.lights.new("key", "AREA")
    key.energy = 900
    key.size = 2.2
    ko = bpy.data.objects.new("key", key)
    ko.location = (2.2, 2.6, 3.0)
    ko.rotation_euler = (math.radians(52), 0, math.radians(38))
    bpy.context.collection.objects.link(ko)

    rim = bpy.data.lights.new("rim", "AREA")
    rim.energy = 1400
    rim.size = 1.4
    rim.color = (0.45, 0.8, 1.0)
    ro = bpy.data.objects.new("rim", rim)
    ro.location = (-2.6, -1.6, 2.2)
    ro.rotation_euler = (math.radians(65), 0, math.radians(-125))
    bpy.context.collection.objects.link(ro)

    fill = bpy.data.lights.new("fill", "AREA")
    fill.energy = 250
    fill.size = 3.0
    fo = bpy.data.objects.new("fill", fill)
    fo.location = (0, -3.2, 1.6)
    fo.rotation_euler = (math.radians(70), 0, 0)
    bpy.context.collection.objects.link(fo)


def camera(loc, rot, lens=70):
    cam = bpy.data.cameras.new("cam")
    cam.lens = lens
    co = bpy.data.objects.new("cam", cam)
    co.location = loc
    co.rotation_euler = rot
    bpy.context.collection.objects.link(co)
    bpy.context.scene.camera = co
    return co


def look_at(obj, target):
    d = [target[i] - obj.location[i] for i in range(3)]
    import mathutils
    obj.rotation_euler = mathutils.Vector(d).to_track_quat("-Z", "Y").to_euler()


# ---------------------------------------------------------------- renders

RIVALS = [
    ("rival0", 0xB45A2B, 0x7A3A18, 0xFFC46B, 0xFFD54A),
    ("rival1", 0x2E6FD8, 0x1A3F8A, 0x7FD0FF, 0x9BE8FF),
    ("rival2", 0x9ACD32, 0x4E7014, 0xE8FF6B, 0xD6FF3B),
    ("rival3", 0x7B4FD8, 0x3D2470, 0xC09BFF, 0xB08CFF),
    ("rival4", 0xD8264A, 0x701225, 0xFF6B9B, 0xFF3355),
    ("rival5", 0xE8E4D8, 0x9A8F5A, 0xFFD24A, 0xFFE97A),
    ("player", 0x1FA8A0, 0x0E5E5A, 0x6BFFF2, 0x5CFFE9),
]

# ---- portraits ----
for name, p, s, a, e in RIVALS:
    reset_scene()
    scene = setup_scene()
    scene.render.resolution_x = 512
    scene.render.resolution_y = 640
    key_lights()
    build_robot(p, s, a, e, seed=abs(hash(name)) % 100)
    cam = camera((1.7, -2.2, 1.55), (0, 0, 0), lens=62)
    look_at(cam, (0, 0, 1.28))
    bpy.context.scene.camera = cam
    scene.render.filepath = os.path.join(OUT, f"{name}.png")
    bpy.ops.render.render(write_still=True)
    print("rendered", name)

# ---- menu background: two fighters face off ----
reset_scene()
scene = setup_scene()
key_lights()
build_robot(0x1FA8A0, 0x0E5E5A, 0x6BFFF2, 0x5CFFE9, seed=3)
# opponent on the far side, mirrored position
op = build_robot(0xD8264A, 0x701225, 0xFF6B9B, 0xFF3355, seed=4)
for o in op:
    o.location = (o.location.x * -1.4, o.location.y - 0.6, o.location.z)
    o.rotation_euler = (0, 0, math.radians(180))

floor = bpy.data.objects.new("floor", bpy.data.meshes.new("f"))
import bmesh
bm = bmesh.new()
bmesh.ops.create_grid(bm, x_segments=1, y_segments=1, size=14)
bm.to_mesh(floor.data)
bm.free()
floor.location = (0, 0, 0)
fm = metal("floorM", (0.05, 0.06, 0.09), rough=0.25, metal=0.4)
floor.data.materials.append(fm)
bpy.context.collection.objects.link(floor)

cam = camera((0.4, -5.4, 1.7), (0, 0, 0), lens=50)
look_at(cam, (0, 0, 1.25))
bpy.context.scene.camera = cam
scene.render.resolution_x = 1600
scene.render.resolution_y = 900
scene.cycles.samples = 64
scene.render.filepath = os.path.join(OUT, "menu_bg.png")
bpy.ops.render.render(write_still=True)
print("rendered menu_bg")

print("ALL RENDERED")
