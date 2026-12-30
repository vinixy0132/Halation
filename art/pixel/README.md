# Pixel pieces

Draws the cosmetics that are made of small cubes, and five capes. Needs Python with numpy and Pillow. Run it in this folder:

    python wings.py [angel raven ...]
    python things.py [horns visor ...]
    python pets.py [star wisp ghost drake ...]
    python band_dragon.py (one file for each band on which something moves, and band_plain.py)
    python capes.py [ink_gate chrome ...]

Without names it makes all of them. The files go straight into `core/src/main/resources/vista`, and a sheet with pictures
(`wings.png`, `things.png`, `bands.png`, `capes.png`) is saved here to look at. `blocks.py` turns cubes into the format of `Sculpt.java`.
How the pieces move is in `Blocky.java` and the `Pet` classes, the flowing Rift cape in `Flow.java`.
