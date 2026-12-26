"""blender -b --factory-startup -P run.py -- FOLDER model[:piece]... : builds the models and writes them for the mod."""
import bpy, os, sys
here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, here)
sys.dont_write_bytecode = True
import bake
folder, *names = sys.argv[sys.argv.index("--") + 1:]
for item in names:
    name, _, only = item.partition(":")
    g = {"__name__": name}
    with open(os.path.join(here, name + ".py"), encoding="utf8") as f:
        exec(compile(f.read(), name + ".py", "exec"), g)
    bpy.context.window.scene = g["scene"]
    for piece, objects, options in g["PIECES"]:
        if only and piece != only:
            continue
        if callable(objects):
            before = set(g["scene"].collection.all_objects)
            objects()
            objects = [o for o in g["scene"].collection.all_objects if o not in before]
        shape = options.get("shape")
        if callable(shape):
            before = set(g["scene"].collection.all_objects)
            shape()
            options = dict(options, shape=[o for o in g["scene"].collection.all_objects if o not in before])
        bake.bake(piece, objects, folder, **options)
