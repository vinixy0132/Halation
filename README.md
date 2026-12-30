<p align="center"><img src="pictures/logo.png" width="160" alt="Halation's logo, a glowing purple cat with a halo"></p>

# Halation

**A purely visual Minecraft client.** Halation changes how your whole game looks: the sky, the land, the menus, your outfit
and your weapons. Nothing plays for you, and it never shows players through walls or anyone's hidden health. Only you see the
cosmetics, effects, knives and skins, unless you choose to share your cosmetics with friends.

For Minecraft 1.21.4 to 1.21.11 and 26.1.2 to 26.4.1 with Fabric. Press **Right Shift** in the game to open the menu.

| | |
| --- | --- |
| ![Butterfly knife](pictures/01-butterfly-knife.jpg) | ![Lyrics on the floor](pictures/02-lyrics-on-the-floor.jpg) |
| ![Dragon wings](pictures/03-cinder-dragon-wings.jpg) | ![The menu](pictures/05-menu-themes.jpg) |
| ![Drop-down menu](pictures/13-menu-drop-down.jpg) | ![Window menu](pictures/14-menu-window.jpg) |
| ![Butterfly wings](pictures/07-blossom-butterfly-wings.jpg) | ![A kill effect](pictures/09-kill-effect-frost.jpg) |

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for your version of Minecraft.
2. Take the jar for your version: the number after `mc` in its name is the version of Minecraft, so `halation-mc26.3-0.17.0.jar` is for 26.3. Download it from the [releases](https://github.com/vinixy0132/Halation/releases). Put it and [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder. Remove
   an older Halation jar if you have one; your settings stay.
3. For more FPS, add [Sodium](https://modrinth.com/mod/sodium). Halation leaves the world's renderer to it. Tested together
   with Sodium 0.9.4 on 26.1.2 and newer, 0.8.15 on 1.21.11, 0.7.3 on 1.21.6 to 1.21.10 and 0.6.13 on 1.21.4 and 1.21.5. On
   1.21.11 it also works with VulkanMod 0.6.8.

## Keys

| Key | What it does |
| --- | --- |
| Right Shift | Open the menu |
| Z (hold) | Quick wheel: move to a favourite and let go |
| V | Inspect your weapon (hold to keep looking) |
| Left Alt (hold) | Free look |
| B | Fullbright on or off |
| C (hold) | Zoom |
| H | Show or hide the HUD |
| Not set | Next PvP style |

Change them in the menu under Tools, Keys (World, Keys in the other three menus), or in Options, Controls.

## Features

- **Menus:** four to choose from under Themes, Menu: the showcase with your player on a stage, drop-down panels you can drag
  around, a window with cards, and a side drawer that leaves the world in view. The last three have a search. The quick wheel
  works next to all of them, with the favourites you pick. They are black, or take the colours of your theme ("Menu colour").
- **Looks:** five for the client itself: Halation, Emberfox, Moonmoth, Glowtide and Duskwing.
- **Presets:** nine for the whole client (Halation, Cozy, Inferno, Frost, Show-off, Clean PvP, Max FPS, Cinematic and Plain),
  five slots for your own, and an undo, under Themes, Presets. Slots are files in `config/vista-presets`, which you can copy.
- **World themes:** eight that change sky, land colours, light, mood, menus, font and outfit with one click. Every part can be
  turned off. There are eight skies, and one with your own colours.
- **Knives:** your sword becomes a butterfly knife, karambit, bayonet, flip knife, hunting knife, kunai or a pair of push
  daggers, each modelled down to its screws, with its own way of being drawn, inspected and used. Two
  arms in gloves hold it, in the colour of your theme and of your skin, and the fingers and the wrist move with it. Under Weapons, Knives you choose two hands, one or
  none, and arms or gloves only. Or keep the normal sword.
- **Weapon skins:** 25 for swords, axes, maces, tridents, spears, bows, crossbows and tools, with pattern, wear, shine,
  and a kill counter on the weapon.
- **Cosmetics:** 36 for the head, from moving headbands to a crown and a samurai helmet, 21 pairs of wings, katanas, a scythe and a soul lantern, 57 capes, tails, suits, companions, auras, a gold chain and burning steps, each modelled down to single feathers, scales and stitches. They move with you, in their own colours or in yours. The capes have sharp, detailed pictures that move: the aurora sways, the galaxy turns, lightning strikes and gold gleams. "Wavy" lets capes bend and wave; without it they stay straight like the game's own. Elytra show the picture of your cape. A picture of your own can be a cape too: a PNG, a JPG, a moving GIF or a cape file, dropped onto the menu (Wear, Cape, "My picture"). A suit is shown instead of your armour, which stays on.
- **Friends:** players who have Halation see each other's cosmetics on every Minecraft server, and in a world you open to
  friends. Off until you switch it on under Wear, Friends. It goes over Halation's own small server, so the Minecraft server
  needs nothing for it and hears nothing of it. A cape with your own picture is never sent. Armour of other players always stays
  visible.
- **Halation Plus:** eleven more pieces: an eclipse behind the head, an oni mask, headbands with a living dragon and of liquid
  metal, wings of twelve blades and of star crystal, capes with a black hole and a red spider lily, a suit mended with gold, a
  pair of koi and steps of soul fire. Everybody can try them on in the menu and sees them on others. To wear them you need
  the role Halation Plus on [our Discord](https://discord.gg/vzXRBbhazs). Under Wear, Plus, "Link" gives you a code, and `/link`
  on Discord takes it.
- **High quality mode:** glassy ground, reflections in water, glass, metal and polished stone, knives, crowns, blades and
  helmets that mirror the world around you, shadows from the sun, shine and a soft glow, each with its own setting under View. Off until you switch it on,
  because it needs a good graphics card. It rests while an Iris shader pack is on.
- **Effects:** 18 for hits, 33 for kills, and jump marks, trails and things in the air.
- **Feel:** ten ways to swing, a flash and a push of the camera when you smash with a mace or a totem saves you, glass hands, a
  gliding hotbar, sliding chat, motion blur, and dropped items that tumble and lie on the ground. Each is off until you pick it.
- **Time and weather:** your own time of day, clear sky, rain, snow or a storm, only for you (Sky, Weather). The sky changes, the
  land never gets brighter.
- **PvP styles:** sword, crystal, mace, cart, axe and shield, spear, pot, and UHC and bow. One click sets the view, the
  particles and the HUD for that fight, such as smash damage while you fall with a mace, seconds above a lit TNT cart, or
  crystals that stand still. "My own" brings your own settings back.
- **Particles:** remove explosions, totem sparks, smoke, flames, death puffs, wind bursts or everything with one tap (PvP,
  Particles), or set how many you want (Tools, Particles).
- **PvP view:** low fire, low shield, less shaking, small totems and totem pops, crystal size, hit colour, hit sounds, hitboxes,
  TNT timer, particle amounts, sword block, steady hand.
- **HUD:** FPS, ping, coordinates, WASD with LMB and RMB and their clicks per second, a compass with the real time, signal, wifi and a make-believe battery beside it, clock, armour, potions and the music that is playing (Spotify,
  YouTube, YouTube Music, Amazon Music, SoundCloud, Apple Music, Deezer, TIDAL and more). Drag it with "Move HUD".
- **Updates:** Halation looks for a newer version once when the game starts and asks before it gets one. It checks the file,
  puts it into your mods folder after you close the game and keeps the version before in `config/vista/updates`. Under Themes,
  Updates you can let it happen by itself or switch it off. Nothing about you is sent.
- **Discord:** your Discord profile says that you play with Halation, with your Minecraft version and the name and picture of the
  server you are on. Pointing at the logo shows your theme and your knife. Realms, home servers and addresses made of numbers are
  never named. It goes before a launcher that shows itself there too. Under Wear, Friends, "Show the server" hides the server and
  "Show on my profile" switches all of it off.
- **Lyrics:** one line below the compass whose words fill with the theme's colour as they are sung, and if you like the same
  words in the sky, on the floor or in the air of your world. Under HUD, Lyrics. Off until you switch them on.
- **Texture packs:** popular packs for ten ways of playing, under PvP, Packs. "Get" fetches one from Modrinth.
- **View and speed:** zoom, stretch, crosshair, block outline, hand position, and a lower FPS limit in the background.

Settings are saved as you change them, in `config/vista.properties`, where colours can be any `#AARRGGBB` value.

## Good to know

- Free look switches itself off on Hypixel, The Hive and MCC Island, whose rules forbid it. Other servers have rules about free
  look, fullbright and hitboxes too, so check them before you join.
- Lyrics come from [LRCLIB](https://lrclib.net). While they are on, the title and artist of your song are sent there.
- What your Discord profile shows goes to the Discord app on your own computer. Halation keeps nothing of what that answers. Discord
  itself fetches the picture of the server from [mcsrvstat.us](https://mcsrvstat.us).
- Texture packs belong to their authors and are not part of this mod. Halation downloads them from their Modrinth pages and
  only accepts exactly the file that was tried with this version.
- The music display asks your own computer what is playing. It uses PowerShell on Windows and `playerctl` on Linux.
- Some other mods also do motion blur, lying items, time, weather or swing styles. Use only one of the two for each.
- While "Others see mine" is on, Halation's server keeps the id of your account and what you wear, and anyone can look that up
  there. It never gets your login, your name or where you play. Switching it off deletes it. The server is in the folder
  `wardrobe`. It runs on a free plan, so on a very busy day outfits can stop until midnight UTC.
- If you link Discord, the server also keeps the id of your Discord account and whether you have the role Halation Plus. Nobody can
  look that up. "Unlink" deletes it. The mod asks about it every ten minutes, and never before you press "Link".
- Sharing needs an account that the game can sign in with, and does not work next to mods that take away the key for secure
  chat, such as No Chat Reports. You can still see others then.
- With push daggers, the second one is only drawn while your other hand is empty.

The menu font is [Sora](https://github.com/sora-xor/sora-font), under the SIL Open Font License (included in the jar).
All other artwork is generated by the code.

## Building

Needs Java 25. Run `gradlew build`. The jar for Minecraft 26.3 ends up in `fabric/build/libs`, the one for 1.21.11 in
`old/build/libs` and the others in `versions`, each in a folder of its own. All come from the same source: every other folder
only holds the files that have to be different there, and its `renames.txt` says what that version calls the rest.
`gradlew build -Pgames=` leaves the ones in `versions` out, and `-Pgames=26.4.1` builds only that one of them.

- `core` has everything that does not need the game, with unit tests.
- `wardrobe` is the small server that knows who wears what and who has Halation Plus, made for Cloudflare Workers. It is not part of the jars.
- `fabric` connects it to Minecraft. `gradlew :fabric:runClientGameTest` starts the real game and enters a world, and
  saves screenshots in `fabric/build/run/clientGameTest/screenshots`. The other tests
  in `fabric/src/gametest` run when you name them in its `fabric.mod.json`.

## Licence

The code is open source under the [MIT License](LICENSE). The menu font keeps its own licence, the SIL Open Font License.

**Co-made with Claude.**

*Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.*
