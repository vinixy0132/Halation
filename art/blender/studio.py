"""Lights, camera and the pictures. Needs SCENE, SHOTS and OUT."""
import bpy, math, os
from mathutils import Vector
sc = bpy.data.scenes[SCENE]; bpy.context.window.scene = sc
w = bpy.data.worlds.get("Studio") or bpy.data.worlds.new("Studio"); sc.world = w
try: w.use_nodes = True
except Exception: pass
t = w.node_tree; t.nodes.clear()
out = t.nodes.new("ShaderNodeOutputWorld"); mix = t.nodes.new("ShaderNodeMixShader"); lp = t.nodes.new("ShaderNodeLightPath")
env = t.nodes.new("ShaderNodeTexEnvironment"); a = t.nodes.new("ShaderNodeBackground"); b = t.nodes.new("ShaderNodeBackground")
env.image = bpy.data.images.load(os.path.join(bpy.utils.resource_path('LOCAL'), "datafiles", "studiolights", "world", "studio.exr"), check_existing=True)
a.inputs[1].default_value = .55; b.inputs[0].default_value = (.022, .017, .034, 1); b.inputs[1].default_value = 1
t.links.new(env.outputs[0], a.inputs[0]); t.links.new(lp.outputs["Is Camera Ray"], mix.inputs[0])
t.links.new(a.outputs[0], mix.inputs[1]); t.links.new(b.outputs[0], mix.inputs[2]); t.links.new(mix.outputs[0], out.inputs[0])
for o in [o for o in sc.collection.all_objects if o.type in {'LIGHT', 'CAMERA'}]: bpy.data.objects.remove(o)
def light(name, loc, aim, watts, size, col):
    d = bpy.data.lights.new(name, 'AREA'); d.energy = watts; d.size = size; d.color = col
    o = bpy.data.objects.new(name, d); o.location = loc; sc.collection.objects.link(o)
    o.rotation_euler = (Vector(aim) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
C = Vector(CENTRE)
light("key", C + Vector((-22, 30, 26)), C, 17000, 9, (1, .94, .86)); light("rim", C + Vector((30, 14, -8)), C, 13000, 7, (.74, .62, 1))
light("fill", C + Vector((6, 40, -20)), C, 5000, 20, (1, .85, .9))
cam = bpy.data.cameras.new("camera"); cam.type = 'ORTHO'; co = bpy.data.objects.new("camera", cam); sc.collection.objects.link(co); sc.camera = co
sc.render.engine = 'BLENDER_EEVEE'; sc.eevee.taa_render_samples = 48; sc.eevee.use_raytracing = True
sc.view_settings.view_transform = 'AgX'; sc.view_settings.look = 'AgX - Medium High Contrast'
sc.render.image_settings.file_format = 'PNG'
for name, frm, at, scale, roll, size in SHOTS:
    frm, at = Vector(frm), Vector(at)
    q = (at - frm).to_track_quat('-Z', 'Y'); co.rotation_euler = (q.to_matrix().to_4x4() @ __import__('mathutils').Matrix.Rotation(math.radians(roll), 4, 'Z')).to_euler()
    co.location = frm; cam.ortho_scale = scale; cam.clip_end = 500
    sc.render.resolution_x, sc.render.resolution_y = size
    sc.render.filepath = os.path.join(OUT, name + ".png"); bpy.ops.render.render(write_still=True, scene=sc.name)
