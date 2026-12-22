# Kitty Talents Compat

An add-on for [Kitty Talents](https://github.com/vvltrinity-del/kitty-talents) that teaches your cats to work with other
popular mods. Minecraft 1.21.1, NeoForge 21.1. Every integration turns on automatically when its mod is installed and can be toggled in `config/kittytalentscompat-common.toml` (check active bridges in-game with `/ktcompat status`).

| With | Your cats |
|---|---|
| **Apotheosis + ApothicAttributes + Jade** | **Apothecats:** right-click with rarity materials to ascend the cat itself (`Common` → `Mythic`) across 5 archetypes (*Nekomata*, *Bakeneko*, *Apex*, *Gilded*, *Aegis*), or **Sneak + Right-click** to open the dedicated **Apothecat Forge Menu** with 1-click **Reforge All Gear** |
| **TaCZ + Applied Ammo Box + Curios for Ammo Box** | Nearby gun-armed cats automatically resupply their ammo pouch from your Curios Ammo Box, inventory Ammo Box, or linked AE2 Wireless Ammo Box |
| **Puffish's Skills** | Cat kills award scaled combat XP to your unlocked Puffish's Skills categories |
| **Relics** | Cat kills share leveling XP with your equipped Relics (prioritizing your lowest-level non-maxed Relic) |
| **Sophisticated Backpacks** | Put Mouser morning gifts straight into your worn backpack |
| **Sophisticated Storage** | Mouser gifts fall back to nearby Sophisticated Barrels/Chests; hungry base cats can snack on cat food from unlocked storages |
| **Iron's Spells 'n Spellbooks** | Friendly spell immunity, 50% shared healing from owner heal spells, 10%–15% familiar mana discount, and mana siphon on cat kills |
| **Ars Nouveau** | Friendly offensive spell/glyph immunity, +15%–30% familiar mana regen boost, and Source Jar + mana harvesting on cat kills |
| **Immersive Aircraft** | Following cats hop into free passenger seats on planes and airships and disembark with you |
| **Create** | Following cats take free seats on trains, moving contraptions, and seat blocks |
| **Champions** | Tier-scaled bonus XP & bond on Champion kills; Captains & Whisker Radar cats alert you to nearby Tier 2+ Champions |
| **Modded & Vanilla Bosses** | Bonus Boss Slayer XP & bond (`#c:bosses`, Cataclysm, BOMD, Mowzie's Mobs, Alex's Caves, Mutant Monsters, Wither, Dragon) plus boss-slam resilience |
| **Gateways to Eternity** | Attack wave mobs and earn XP & bond on gate clear |
| **Artifacts (Kitty Slippers)** | Wearing Kitty Slippers grants nearby owned cats constant cozy Regeneration, combat-only Swiftness I, hearts, and bonus bond |
| **Target Dummy (`MmmMmmMmmMmm`)** | Hitting a Target Dummy lets nearby battle-ready cats spar on it for 8 seconds for DPS testing |
| **FTB Teams & FTB Chunks** | Teammates get Handler trust and defense; cat explosions and AoE hits won't grief non-allied claimed chunks |
| **FTB Quests** | Cat kills count toward your kill tasks |
| **Lootr + Sophisticated Backpacks** | Following cats loot your share of nearby Lootr chests matching items in your backpack |
| **Any Teleport / Death (incl. Corpse)** | Following cats come along on long same-dimension teleports and guard your death spot/corpse until you return |
| **Modded Cat Food** | Optional tags for Farmer's Delight, Crabber's Delight, Aquaculture Delight, Alex's Mobs, Alex's Caves, Cataclysm, and `c:foods/raw_fish`/`c:foods/cooked_fish` |

## Install
Requires **Kitty Talents 6.1.1 for Minecraft 1.21.1** or newer. Put the jar in `mods` on the server and on every client.

## Build
1. Build Kitty Talents (branch `mc-1.21.1`) and copy its jar into `libs/`, see [libs/README.md](libs/README.md).
2. With Java 21: `./gradlew build`. The other mods it compiles against download from Modrinth's and FTB's Maven.
3. The mod jar lands in `build/libs/`.
4. GameTests: `./gradlew runGameTestServer`, look for `All N required tests passed :)`. Add `-PwithMods` to load every
   integration mod too, or `-PwithMods=create,lootr` for some of them.

## License
[MIT](LICENSE). *This mod was created with AI.*
