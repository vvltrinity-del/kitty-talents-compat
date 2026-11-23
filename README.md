# Kitty Talents Compat

An add-on for [Kitty Talents](https://github.com/vvltrinity-del/kitty-talents) that teaches your cats to work with other
popular mods. Minecraft 1.20.1, Forge 47. Each feature turns on by itself when its mod is installed.

| With | Your cats |
|---|---|
| Any teleport (commands, waystones, ender pearls, Mekanism teleporters, ...) | Following cats come along on long teleports within a dimension |
| Death (any mod, or none) | Following cats stay and guard the spot where you died until you're back (with [Corpse](https://www.curseforge.com/minecraft/mc-mods/corpse): until your corpse is emptied) |
| [FTB Teams](https://www.curseforge.com/minecraft/mc-mods/ftb-teams-forge) | Teammates may command your cats; cats never hurt teammates and defend them |
| [FTB Quests](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge) | Their kills count toward your kill tasks (Bountiful bounties already count them) |
| [Create](https://www.curseforge.com/minecraft/mc-mods/create) | Take a seat on your train, contraption or seat block when you sit down, and get off with you |
| [Gateways to Eternity](https://www.curseforge.com/minecraft/mc-mods/gateways-to-eternity) | Fight the wave mobs, and earn XP and bond when the gate is cleared |
| [Farmer's Delight](https://www.curseforge.com/minecraft/mc-mods/farmers-delight), [Crabber's Delight](https://www.curseforge.com/minecraft/mc-mods/crabbers-delight), any `forge:raw_fishes`/`forge:cooked_fishes` | Eat the modded fish, seafood, meat and meals |
| [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis) | Get affixes on their weapon or armor when you right-click them with a rarity material |
| [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks) | Put their Mouser morning gifts straight into your backpack |
| [Lootr](https://www.curseforge.com/minecraft/mc-mods/lootr) + Sophisticated Backpacks | Loot your share of nearby Lootr chests, taking only items you already keep in your backpack |

PlayerRevive support moved into Kitty Talents itself in 5.x (cats revive their downed owner there).

The full player-facing description is in [CURSEFORGE_DESCRIPTION.md](CURSEFORGE_DESCRIPTION.md).

## Install
Requires Kitty Talents 5.1.0 or newer. Put the jar in `mods` on the server and on every client.

## Build
1. Put the compile-time jars listed in [libs/README.md](libs/README.md) into `libs/`.
2. With Java 17: `./gradlew build` (Windows: `gradlew.bat build`).
3. The mod jar is `build/libs/kittytalentscompat-<version>.jar`.
4. GameTests (the integrations that need no other mod): `./gradlew runGameTestServer`, look for "All N required tests passed".

## How it works
Every mod except Kitty Talents is compile-only, and each integration starts only when `ModList.isLoaded` finds its
mod (a failed start turns just that integration off). Hooks used:
- Kitty Talents API: `RegisterCatGoalsEvent` (corpse guard, Gateway targeting and Lootr goals), `CatRewardEvent` (gifts).
- Forge events: server tick (teleports, Create seats), death (corpse guard, FTB Quests), attack/hurt (FTB Teams),
  `PlayerInteractEvent.EntityInteract` (Apotheosis), Gateways' `GateEvent.Completed`.
- Data: optional entries in Kitty Talents' `cat_fish`, `cat_meat` and `cat_food` item tags.

| Package | Feature |
|---|---|
| `integration/teleport` | `TeleportFollow` |
| `integration/corpse` | `CorpseGuard`, `CatGuardSpotGoal` |
| `integration/ftbteams` | `FtbTeamsCompat`, `TeamTrust` |
| `integration/ftbquests` | `FtbQuestsCompat` |
| `integration/create` | `CreateSeatsCompat` |
| `integration/gateways` | `GatewaysCompat`, `CatGateWaveTargetGoal` |
| `integration/apotheosis` | Affix rolling on cat gear |
| `integration/backpacks` | Gift delivery into a worn backpack |
| `integration/lootr` | `CatLootrGoal` |

Some features use Kitty Talents methods outside its stable API list (cat gear, trust list, XP and bond), so the add-on
requires a matching Kitty Talents version.

## License
[MIT](LICENSE). *This mod was created with AI.*
