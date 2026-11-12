# Kitty Talents Compat

An add-on for [Kitty Talents](https://github.com/vvltrinity-del/kitty-talents) that teaches your cats to work with other
popular mods. Minecraft 1.20.1, Forge 47. Each feature turns on by itself when its mod is installed.

| With | Your cats |
|---|---|
| [PlayerRevive](https://www.curseforge.com/minecraft/mc-mods/playerrevive) | Run to you when you're downed and revive you after 5 seconds |
| [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) | Get affixes on their weapon or armor when you right-click them with a rarity material |
| [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks) | Put their Mouser morning gifts straight into your backpack |
| [Lootr](https://www.curseforge.com/minecraft/mc-mods/lootr) + Sophisticated Backpacks + [Curios](https://www.curseforge.com/minecraft/mc-mods/curios) | Loot your share of nearby Lootr chests, taking only items you already keep in your backpack |

The full player-facing description is in [CURSEFORGE_DESCRIPTION.md](CURSEFORGE_DESCRIPTION.md).

## Install
Requires Kitty Talents 4.0.1 or newer. Put the jar in `mods` on the server and on every client.

## Build
1. Put the compile-time jars listed in [libs/README.md](libs/README.md) into `libs/`.
2. With Java 17: `./gradlew build` (Windows: `gradlew.bat build`).
3. The mod jar is `build/libs/kittytalentscompat-<version>.jar`.

## How it works
The add-on hooks into cats through the public Kitty Talents API events, so it's also an example of extending Kitty Talents
from your own mod:
- `RegisterCatGoalsEvent` adds the revive and Lootr AI goals to each cat.
- `CatRewardEvent` sends Mouser gifts into the backpack.
- Apotheosis affixes use Forge's `PlayerInteractEvent.EntityInteract` (right-clicking a cat).

| Package | Feature |
|---|---|
| `integration/playerrevive` | `CatReviveOwnerGoal` |
| `integration/apotheosis` | Affix rolling on cat gear |
| `integration/backpacks` | Gift delivery into a worn backpack |
| `integration/lootr` | `CatLootrGoal` |

Each integration loads only when its mod is present (`ModList.isLoaded`), so none of those mods are required at runtime.

## License
[MIT](LICENSE). *This mod was created with AI.*
