# Kitty Talents Compat

**An add-on for [Kitty Talents](https://www.curseforge.com/minecraft/mc-mods/kitty-talents) that teaches your cats to work with other popular mods.** Minecraft 1.20.1, Forge.

Each feature switches on by itself when its mod is installed. You don't need all of them: install Kitty Talents Compat next to whichever ones you use.

---

## What your cats can do

### ✨ Teleports: your cats come along
Teleport far away with a command, a waystone, an ender pearl or a Mekanism teleporter, and the cats that were following you arrive right next to you instead of staying behind.
*Works with any teleport, no other mod needed.* Sitting cats and cats in other modes (Guard, Stay...) stay where they are.

### 🪦 Your cats guard your stuff when you die
When you die, the cats that were following you stay at the spot and fight off mobs that come near it, until you're back.
- With **[Corpse](https://www.curseforge.com/minecraft/mc-mods/corpse)**: they guard your corpse until it's emptied (at most 30 minutes).
- Without it: they guard your dropped items for 5 minutes, about as long as items last on the ground.

### 🤝 FTB Teams: your team counts as family
- Your **teammates can command your cats** (modes, sit, whistle), as Handlers. They lose that when they leave the team. People you trusted by hand are never changed.
- Your cats **never hurt your teammates** or their pets, not even with area attacks or guns.
- Your cats **jump in when a teammate is attacked** nearby.

*Needs [FTB Teams](https://www.curseforge.com/minecraft/mc-mods/ftb-teams-forge).*

### 📜 FTB Quests: cat kills count
A kill made by your cat counts toward **your kill tasks**, just as if you'd made it.
*Needs [FTB Quests](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge).* (Bountiful kill bounties count your cats' kills already.)

### 🚂 Create: all aboard
Sit down on a **Create train**, a moving contraption or a seat block, and the cats following you take the free seats around you. Stand up and they hop off with you.
*Needs [Create](https://www.curseforge.com/minecraft/mc-mods/create).*

### 🌀 Gateways to Eternity: wave fighters
Your cats **attack the wave mobs** of a Gateway you're fighting at, and when the gate is cleared, every cat that was there with you gets **XP (40 per wave) and bond**.
*Needs [Gateways to Eternity](https://www.curseforge.com/minecraft/mc-mods/gateways-to-eternity).*

### 🐟 Modded cat food
Your cats eat the fish, seafood, meat and meals from **[Farmer's Delight](https://www.curseforge.com/minecraft/mc-mods/farmers-delight)** and **[Crabber's Delight](https://www.curseforge.com/minecraft/mc-mods/crabbers-delight)** (crab, shrimp, clam, squid tentacles, bacon, ham, crab cakes, seafood gumbo...), and any fish tagged as raw or cooked fish by other mods.

### 💎 Apotheosis: affixes on cat gear
Right-click your cat with an **Apotheosis rarity material** (Common to Ancient) to roll affixes onto its gear. Its mouth weapon gets them first, then its armor pieces in order. One material is used per roll, and only when the gear can take affixes.
*Needs [Apotheosis](https://www.curseforge.com/minecraft/mc-mods/apotheosis).*

### 🎒 Sophisticated Backpacks: gifts go straight in your bag
The presents a Mouser cat brings you in the morning go **into your Sophisticated Backpack** instead of onto the floor. It works with the backpack worn in the Curios back slot or the chest slot. If the backpack is full, the rest drops as usual.
*Needs [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks).*

### 🗝️ Lootr: your cat raids the chests for you
When you're nearby, a following cat checks the **Lootr chests** you haven't opened yet and moves the loot you want into your backpack.
- **What counts as "loot you want":** items you already carry in your backpack. Keep one iron ingot in it, and the cat collects iron ingots.
- Everything else stays in the chest for you.
- Lootr gives every player their own loot, so the cat only ever takes **your** share.

*Needs [Lootr](https://www.curseforge.com/minecraft/mc-mods/lootr) and [Sophisticated Backpacks](https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks), with the backpack worn in the Curios back slot or the chest slot.*

---

## Requirements
- **[Kitty Talents](https://www.curseforge.com/minecraft/mc-mods/kitty-talents)** 5.1.0 or newer (required)
- Minecraft **1.20.1**, Forge **47.x**, Java 17
- Install on the **server and on every client**, the same way as Kitty Talents.

## Optional mods
| Mod | Enables |
|---|---|
| (none) | Cats follow you through teleports; cats guard the spot where you died |
| Corpse | Cats guard your corpse until it's emptied |
| FTB Teams | Teammates command your cats; cats never hurt teammates and defend them |
| FTB Quests | Cat kills count for your kill tasks |
| Create | Cats ride trains and contraptions with you |
| Gateways to Eternity | Cats fight wave mobs and earn XP and bond |
| Farmer's Delight, Crabber's Delight | More cat food |
| Apotheosis | Affixes on cat weapons and armor |
| Sophisticated Backpacks | Morning gifts go into your backpack |
| Lootr + Sophisticated Backpacks | Cats loot Lootr chests into your backpack |

PlayerRevive: cats reviving their downed owner is now built into Kitty Talents itself.

---

## For developers
Kitty Talents Compat extends Kitty Talents through its API events (`RegisterCatGoalsEvent`, `CatRewardEvent`), plain Forge events and item tags. A few features also use Kitty Talents methods outside the stable API (cat gear, trust list, XP and bond), so it needs a matching Kitty Talents version. See `docs/EXTENDING.md` in Kitty Talents.

*This mod was created with AI.*
