# libs

The build compiles against these mod jars. They aren't in the repository (they belong to their authors), so put them here
yourself, with exactly these file names:

| File | Mod (Minecraft 1.20.1, Forge) | Tested with |
|---|---|---|
| `kittytalents-5.1.0.jar` | [Kitty Talents](https://www.curseforge.com/minecraft/mc-mods/kitty-talents) 5.1.0, or build it from [kitty-talents](https://github.com/vvltrinity-del/kitty-talents) | 5.1.0 |
| `apotheosis-1.20.1.jar` | [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) | 7.4.8 |
| `placebo-1.20.1.jar` | [Placebo](https://www.curseforge.com/minecraft/mc-mods/placebo) (Apotheosis and Gateways need it) | 8.6.3 |
| `curios-1.20.1.jar` | [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios) | 5.14.1 |
| `lootr-1.20.1.jar` | [Lootr](https://www.curseforge.com/minecraft/mc-mods/lootr) | 0.7.35.94 |
| `sophisticatedcore-1.20.1.jar` | [Sophisticated Core](https://www.curseforge.com/minecraft/mc-mods/sophisticated-core) | 1.5.2 |
| `sophisticatedbackpacks-1.20.1.jar` | [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks) | 3.26.6 |
| `architectury-1.20.1.jar` | [Architectury API](https://www.curseforge.com/minecraft/mc-mods/architectury-api) (FTB mods use its events) | 9.2.14 |
| `ftblibrary-1.20.1.jar` | [FTB Library](https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge) | 2001.2.13 |
| `ftbteams-1.20.1.jar` | [FTB Teams](https://www.curseforge.com/minecraft/mc-mods/ftb-teams-forge) | 2001.3.2 |
| `ftbquests-1.20.1.jar` | [FTB Quests](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge) | 2001.4.22 |
| `create-1.20.1.jar` | [Create](https://www.curseforge.com/minecraft/mc-mods/create) | 6.0.8 |
| `gateways-1.20.1.jar` | [Gateways to Eternity](https://www.curseforge.com/minecraft/mc-mods/gateways-to-eternity) | 4.2.6 |
| `corpse-1.20.1.jar` | [Corpse](https://www.curseforge.com/minecraft/mc-mods/corpse) | 1.0.23 |

These are only needed to compile (everything but Kitty Talents is `compileOnly`). Players don't need any of them except
Kitty Talents. The food tags for Farmer's Delight and Crabber's Delight are plain data and need no jar.
