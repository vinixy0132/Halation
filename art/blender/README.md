# Models from Blender

These scripts build 64 of the mod's models and the seven knives in Blender 5.3 and turn them into the mod's own format.

- `kit.py`: shared tools for shapes, fur, feathers and materials
- `bake.py`: makes a light model and puts the detail into its picture
- `trim.py`: ornaments, woven cloth and stitches
- `katana.py`, `noir.py`, `heads.py`, `rings.py`, `plumes.py`, `tails.py`, `hats.py`, `wings.py`: the models
- `steel.py`: tools for blades, handles and small metal parts
- `knives.py`: the knives, each part that moves on its own
- `studio.py`: lights and camera for pictures of a model

Build one piece, for example the rose, into a folder:

    blender -b --factory-startup -P run.py -- FOLDER heads:rose

Look at the result:

    blender -b --factory-startup -P preview.py -- OUT.png FOLDER/rose.gz:180

Then copy the `.gz` file to `core/src/main/resources/vista/sculpts`, or to `vista/knives` for a part of a knife. Knives have no
colours of their own: `FinishKnife` paints them for every weapon skin, and `preview.py` does not show them.

The program in `art/sculpt` made all models before and still makes the others. Running it over the whole folder
would bring back the old versions of the 35 that were rebuilt here.
