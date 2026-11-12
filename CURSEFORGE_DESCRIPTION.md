# Kitty Talents Compat

**An add-on for [Kitty Talents](https://www.curseforge.com/minecraft/mc-mods/kitty-talents) that teaches your cats to work with other popular mods.** Minecraft 1.20.1, Forge.

Each feature switches on by itself when its mod is installed. You don't need all of them: install Kitty Talents Compat next to whichever ones you use.

---

## What your cats can do

### 🩹 PlayerRevive: your cat saves you
When you're downed and bleeding out, your cat runs to your side. After **5 seconds** next to you, purring, it revives you.
*Needs [PlayerRevive](https://www.curseforge.com/minecraft/mc-mods/playerrevive).* The cat must be standing, not sitting.

### 💎 Apotheosis: affixes on cat gear
Right-click your cat with an **Apotheosis rarity material** (Common to Ancient) to roll affixes onto its gear. Its mouth weapon gets them first; with no weapon, its first armor piece does. One material is used per roll.
*Needs [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis).*

### 🎒 Sophisticated Backpacks: gifts go straight in your bag
The presents a Mouser cat brings you in the morning go **into your Sophisticated Backpack** instead of onto the floor. It works with the backpack worn in the Curios back slot or the chest slot. If the backpack is full, the rest drops as usual.
*Needs [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks).*

### 🗝️ Lootr: your cat raids the chests for you
When you're nearby, your cat checks the **Lootr chests** you haven't opened yet and moves the loot you want into your backpack.
- **What counts as "loot you want":** items you already carry in your backpack. Keep one iron ingot in it, and the cat collects iron ingots.
- Everything else stays in the chest for you.
- Lootr gives every player their own loot, so the cat only ever takes **your** share.

*Needs [Lootr](https://www.curseforge.com/minecraft/mc-mods/lootr), [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks) and [Curios](https://www.curseforge.com/minecraft/mc-mods/curios), with the backpack worn in the Curios back slot.*

---

## Requirements
- **[Kitty Talents](https://www.curseforge.com/minecraft/mc-mods/kitty-talents)** 4.0.1 or newer (required)
- Minecraft **1.20.1**, Forge **47.x**, Java 17
- Install on the **server and on every client**, the same way as Kitty Talents.

## Optional mods
| Mod | Enables |
|---|---|
| PlayerRevive | Cats revive their downed owner |
| Apotheosis | Affixes on cat weapons and armor |
| Sophisticated Backpacks | Morning gifts go into your backpack |
| Lootr + Sophisticated Backpacks + Curios | Cats loot Lootr chests into your backpack |

---

## For developers
Kitty Talents Compat is built only on the public Kitty Talents API (`RegisterCatGoalsEvent` and `CatRewardEvent`). It's a working example of how to extend Kitty Talents from your own mod. See `docs/EXTENDING.md` in Kitty Talents.

*This mod was created with AI.*
