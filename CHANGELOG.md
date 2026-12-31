# Kitty Talents Compat changelog

## 6.0.1

> Minecraft Forge 1.20.1 · Needs Kitty Talents 6.0.0 or newer. Update the server and every client together.

- **Fixed a crash with Iron's Spells 'n Spellbooks 3.15 and newer:** the first time a cat killed something near its owner, the server crashed.
- **Fixed a crash with Champions 20.1:** the game crashed as soon as any mob died. Old and new Champions both work now.
- A bridge to a mod whose classes have changed is switched off when the game starts, with a line in the log, instead of crashing
  the game later.
- **Loot goes to your backpack first:** with Kitty Talents 6.1.4, loot a cat picks up goes into the Sophisticated Backpack you wear if
  it already holds that item.

## 6.0.0

> Minecraft Forge 1.20.1 · Needs Kitty Talents 6.0.0 or newer. Update the server and every client together.

### 🐛 Fixes & 6.0 Alignment
- **Apothecat Custom-Name Lock:** Renaming an auto-named Apothecat (via Name Tag or the Companion Rename menu) now permanently clears `autoApothicName` and locks your custom name across all future ascensions and gear/stat rerolls — only the rarity nameplate color updates!
- **Kitty Slippers Speed Polish:** Kitty Slippers now keep constant cozy Regeneration while only granting Speed I during combat so cats never stack runaway speeds outside of fights.
- **Kitty Talents 6.0.0 Baseline:** Compiled and verified against Kitty Talents 6.0.0 (which merges Cinematics, Impact Frames, GeckoLib 4 skeletal reloading, Ultimate cutscenes, Captain Focus-Fire combos, 3D accessories, and synced emotes).
- **Expanded GameTests:** Added `testApothecatPreservesCustomNameAfterRename` (`8/8` Compat GameTests).

---

## 5.3.0

> Minecraft Forge 1.20.1 · Needs Kitty Talents 5.3.0 or newer. Update the server and every client together.

### ✨ Headliner — Apothecats & Apothecat Forge Menu (Apotheosis + ApothicAttributes + Jade)
- **Cat-native Apothic ascension:** Right-click your owned cat with any Apotheosis rarity material (Common → Uncommon → Rare → Epic → Mythic / Godforged Pearl) to ascend or reroll **the cat itself** into an **Apothecat** (for example, a **Mythic Nekomata Maneki Neko**).
- **5 Folklore & Combat Archetypes:** **Nekomata** (*Twin Spirit* 4th-hit magic echo + Mythic cheat-death revive), **Bakeneko** (*Phantom Curse* Weakness/Wither + Mythic shadow escape), **Apex** (*Predator's Fang* execute bonus), **Gilded** (*Fortune Bringer* bonus XP, gifts & lucky gold/emerald drops), and **Aegis** (*Bastion Guard* damage reduction + Mythic Absorption shield for nearby owner).
- **Cat-native Affixes:** Rolls balanced vanilla attributes, **ApothicAttributes** (Crit Chance, Crit Damage, Life Steal, Armor Pierce, Evasion), and feline-only affixes (*Ability Haste*, *Lucky Paws*, *Base Warden*). Stored in persistent NBT so Apothic stats survive Cat Carriers, Habitats, and restarts.
- **Dedicated Apothecat Forge Menu:** **Sneak + Right-click** your cat with any Apotheosis rarity material to open a custom Apothic GUI built specifically for Kitty Talents cats — inspect your cat's Apothic profile, ascend/reroll the cat, roll any single slot (Weapon, Tool, Helmet, Chestplate, Leggings, Boots), or click **Reforge All Gear** to roll every affixable piece the cat carries at once using the required stack of rarity materials.
- **Breeding & Wild Apothic Strays:** Kittens can inherit or step up Apothic rarities and parent archetypes when bred, and rare wild strays can spawn already Apothic (both configurable). Uses rarity-colored nameplates and subtle particles so 5.3's glowing Captains stay visually distinct.
- **Jade Inspect Card:** Looking at an Apothecat with Jade displays its rarity header, archetype, rolled cat affixes, and Mythic signature trait.

### ✨ New Integrations
- **Immersive Aircraft:** Following cats automatically hop into free passenger seats when you board a plane or airship, and disembark safely next to you when you land.
- **Champions:** Participating cats earn tier-scaled bonus XP and bond when slaying Champions; Captains and Whisker Radar cats spot nearby Tier 2+ Champions and alert you.
- **Modded & Vanilla Boss Slayer:** Participating cats earn big Boss Slayer XP and bond when defeating major bosses (`#forge:bosses`, *L_Ender's Cataclysm*, *Bosses of Mass Destruction*, *Mowzie's Mobs*, *Alex's Caves*, *Mutant Monsters*, Wither, Ender Dragon), and Guardian Cat / Nine Lives cats gain boss-slam resilience.
- **Artifacts (Kitty Slippers):** Wearing Kitty Slippers delights nearby owned cats with Swiftness I, cozy Regeneration, hearts, and periodic bonus bond.
- **Target Dummy (`MmmMmmMmmMmm`):** Hitting a Target Dummy lets nearby battle-ready cats spar on it for 8 seconds so you can test live DPS cleanly.
- **FTB Chunks:** Prevents cat explosions and AoE hits from breaking blocks or harming non-hostiles inside non-allied claimed chunks.
- **Puffish's Skills:** Kills by your owned cats award scaled skill XP to your unlocked combat/general Puffish's Skills categories.
- **Relics:** Kills by your owned cats share leveling XP with your equipped Relics (prioritizing your lowest-level non-maxed Relic).
- **Applied Ammo Box + Curios for Ammo Box + TaCZ:** Nearby gun-armed cats automatically resupply their ammo pouch from your Curios Ammo Box, inventory Ammo Box, or linked AE2 Wireless Ammo Box (wirelessly pulling each cat's exact caliber from your ME Network!).
- **Sophisticated Storage:** Mouser morning gifts fall back to nearby Sophisticated Barrels/Chests when your backpack isn't worn or is full (preferring storages that already hold that item), and hungry base cats can snack on cat food from nearby unlocked storages (skipping Golden Carrots and locked barrels).
- **Iron's Spells 'n Spellbooks:** Friendly spell immunity for your cats (owner & trusted handlers), 50% shared splash healing from owner healing spells, 10%–15% familiar mana cost discount near Alchemy Kitty / Purr Medic / Lucky Purr cats, and mana siphon back to the owner on cat kills.
- **Ars Nouveau:** Friendly offensive spell & `IDamageEffect` glyph immunity for your cats (while allowing friendly heals/buffs), +15%–30% feline familiar mana regeneration boost, and Source Jar (100–250 Source) + owner mana harvesting on cat kills.
- **Expanded Modded Cat Food:** Added optional food tag entries for *Alex's Mobs*, *Alex's Caves*, *Aquaculture Delight*, and *L_Ender's Cataclysm* seafood and meats.
- **Configuration & Command:** Added `config/kittytalentscompat-common.toml` to toggle or tune every integration, plus `/ktcompat status` to check active bridges live.

### 🔧 Under the hood
- Updated compile/runtime baseline to **Kitty Talents 5.3.0**.
- Expanded GameTest suite to cover Apothecats ascension/persistence, Apothecats breeding inheritance, and Boss Slayer detection/rewards alongside teleport follow, corpse guard, team trust, and food tags.

---

## 5.1.0

> Minecraft Forge 1.20.1 · Needs Kitty Talents 5.1.0 or newer. Update the server and every client together.

### ✨ New
- **Teleports:** following cats come along when you teleport far within a dimension (commands, waystones, ender pearls, Mekanism teleporters, any mod). Before, they stayed behind in the old area.
- **Corpse guard:** when you die, following cats stay at the spot and fight off mobs until you're back. With Corpse they guard your corpse until it's emptied (30 minutes at most); without it, your dropped items for 5 minutes.
- **FTB Teams:** teammates are added to your cats' trust list as Handlers (they can command them) and removed when they leave the team; your hand-made trust entries are never touched. Cats never hurt teammates or their pets, and they defend a teammate who's attacked nearby.
- **FTB Quests:** your cats' kills count toward your kill tasks. (Bountiful bounties already counted them.)
- **Create:** following cats take free seats when you sit on a train, a moving contraption or a seat block, and get off with you.
- **Gateways to Eternity:** cats attack the wave mobs near you, and clearing a gate gives the cats that were there XP (40 per wave, up to 400) and bond.
- **Modded cat food:** fish, seafood, meat and meals from Farmer's Delight and Crabber's Delight, and anything in `forge:raw_fishes`/`forge:cooked_fishes`.

### 🐛 Fixes
- **Apotheosis:** the rarity material is no longer used up when none of the cat's gear can take affixes; armor now gets the roll when the weapon can't; creative mode keeps the material.
- **Lootr:** the chest search runs every 2 seconds over nearby block entities instead of checking 605 blocks every tick; only following cats loot; a backpack worn in the chest slot works too; the chest is saved after it's marked opened.
- **PlayerRevive:** removed. Kitty Talents revives the downed owner itself, and the add-on's slower goal only half-revived (no health back, no update to the client).

### 🔧 Under the hood
- Built against Kitty Talents 5.1.0; every other mod is compile-only, and an integration that fails to start is switched off on its own instead of crashing the game.
- GameTests for teleport follow, corpse guard, team trust and the food tags.

*This mod was created with AI.*
