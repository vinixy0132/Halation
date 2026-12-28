# Models from Blender

These scripts build all 125 of the mod's models and the seven knives in Blender 5.3 and turn them into the mod's own format.

- `kit.py`: shared tools for shapes, fur, feathers and materials
- `bake.py`: makes a light model and puts the detail into its picture
- `settle.py`: keeps tiny steps on feathers and fur from flashing white in the sun
- `trim.py`: ornaments, woven cloth, stitches and plates
- `katana.py`, `noir.py`, `heads.py`, `rings.py`, `tails.py`, `hats.py`, `crowns.py`, `garden.py`: katanas, masks, hats, flowers and
  other things for the head, tails and bows
- `plain.py`: the plain pieces for PvP
- `plumes.py`, `wings.py`, `dragons.py`, `ice.py`, `butterfly.py`, `mecha.py`: wings, the scythe, the dragon's tail and the small dragon
- `pals.py`: the other companions
- `steel.py`: tools for blades, handles and small metal parts
- `knives.py`: the knives, each part that moves on its own
- `hands.py`: the hands in gloves around the knives, the empty hand beside them, and the arm
- `studio.py`: lights and camera for pictures of a model

Build one piece, for example the rose, into a folder:

    blender -b --factory-startup -P run.py -- FOLDER heads:rose

Look at the result:

    blender -b --factory-startup -P preview.py -- OUT.png FOLDER/rose.gz:180

Then copy the `.gz` file to `core/src/main/resources/vista/sculpts`, or to `vista/knives` for a part of a knife. Knives have no
colours of their own: `FinishKnife` paints them for every weapon skin, and `preview.py` does not show them.

Metal and polished surfaces get a mirror value for every quad on their own, for the reflections of the high quality mode.

The hands have a program of their own. It measures the finished handles, so run it again after changing one:

    blender -b --factory-startup -P hands.py -- FOLDER hunting free arm

It prints where the wrist is. That number belongs in `KnifeHand.java`.

The program in `art/sculpt` made the models before. Running it over the folder would bring back the old versions.
