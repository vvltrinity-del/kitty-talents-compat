# Kitty Talents Compat 5.1.0

> **Minecraft Forge 1.20.1** · Needs **Kitty Talents 5.1.0 or newer**. Everything since 4.0.1. Update the server and every client together.

### ✨ New
Each one turns on only when its mod is installed.
- **Teleports:** following cats come along when you teleport far within a dimension (commands, waystones, ender pearls, Mekanism teleporters, any mod). Before, they stayed behind in the old area.
- **Corpse guard:** when you die, following cats stay at the spot and fight off mobs until you're back. With Corpse they guard your corpse until it's emptied (30 minutes at most); without it, your dropped items for 5 minutes.
- **FTB Teams:** teammates are added to your cats' trust list as Handlers (they can command them) and removed when they leave the team; your hand-made trust entries are never touched. Cats never hurt teammates or their pets, and they defend a teammate who's attacked nearby.
- **FTB Quests:** your cats' kills count toward your kill tasks. (Bountiful bounties already counted them.)
- **Create:** following cats take free seats when you sit on a train, a moving contraption or a seat block, and get off with you.
- **Gateways to Eternity:** cats attack the wave mobs near you, and clearing a gate gives the cats that were there XP (40 per wave, up to 400) and bond.
- **Modded cat food:** fish, seafood, meat and meals from Farmer's Delight and Crabber's Delight, and anything in `forge:raw_fishes`/`forge:cooked_fishes`. Every cat eats the fish, seafood, chicken and meals; on Kitty Talents 5.1.1 the other meats (bacon, ham, beef, mutton, frog legs) need Happy Eater, like vanilla beef and pork.

### 🐛 Fixes
- **Apotheosis:** the rarity material is no longer used up when none of the cat's gear can take affixes; armor now gets the roll when the weapon can't; creative mode keeps the material.
- **Lootr:** the chest search runs every 2 seconds over nearby block entities instead of checking 605 blocks every tick; only following cats loot; a backpack worn in the chest slot works too; the chest is saved after it's marked opened.
- **PlayerRevive:** removed. Kitty Talents revives the downed owner itself, and the add-on's slower goal only half-revived (no health back, no update to the client).

### 🔧 Under the hood
- Built against Kitty Talents 5.1.0; every other mod is compile-only, and an integration that fails to start is switched off on its own instead of crashing the game.
- GameTests for teleport follow, corpse guard, team trust and the food tags.

*This mod was created with AI.*
