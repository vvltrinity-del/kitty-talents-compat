package com.kittytalentscompat.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Common configuration for Kitty Talents Compat 5.3 (config/kittytalentscompat-common.toml).
 * Every integration can be toggled individually and core numbers tuned cleanly.
 */
public final class CompatConfig {
    public static final ForgeConfigSpec SPEC;
    public static final Common COMMON;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        COMMON = new Common(b);
        SPEC = b.build();
    }

    private CompatConfig() {}

    public static final class Common {
        // Feature toggles
        public final ForgeConfigSpec.BooleanValue enableTeleportFollow;
        public final ForgeConfigSpec.BooleanValue enableCorpseGuard;
        public final ForgeConfigSpec.BooleanValue enableApothecats;
        public final ForgeConfigSpec.BooleanValue enableWildApothecats;
        public final ForgeConfigSpec.BooleanValue enableApothecatBreeding;
        public final ForgeConfigSpec.BooleanValue enableSophisticatedBackpacks;
        public final ForgeConfigSpec.BooleanValue enableLootr;
        public final ForgeConfigSpec.BooleanValue enableFtbTeams;
        public final ForgeConfigSpec.BooleanValue enableFtbChunks;
        public final ForgeConfigSpec.BooleanValue enableFtbQuests;
        public final ForgeConfigSpec.BooleanValue enableCreateSeats;
        public final ForgeConfigSpec.BooleanValue enableImmersiveAircraft;
        public final ForgeConfigSpec.BooleanValue enableGateways;
        public final ForgeConfigSpec.BooleanValue enableChampions;
        public final ForgeConfigSpec.BooleanValue enableBossSlayer;
        public final ForgeConfigSpec.BooleanValue enableArtifactsSlippers;
        public final ForgeConfigSpec.BooleanValue enableTargetDummy;
        public final ForgeConfigSpec.BooleanValue enablePuffishSkills;
        public final ForgeConfigSpec.BooleanValue puffishCombatCategoriesOnly;
        public final ForgeConfigSpec.BooleanValue enableRelics;
        public final ForgeConfigSpec.BooleanValue enableAmmoBoxResupply;
        public final ForgeConfigSpec.BooleanValue enableSophisticatedStorage;
        public final ForgeConfigSpec.BooleanValue enableStorageSnacking;
        public final ForgeConfigSpec.BooleanValue enableIronsSpellbooks;
        public final ForgeConfigSpec.BooleanValue enableArsNouveau;

        // Tunables
        public final ForgeConfigSpec.IntValue teleportJumpDistance;
        public final ForgeConfigSpec.DoubleValue wildApothecatChance;
        public final ForgeConfigSpec.DoubleValue breedingApothecatChance;
        public final ForgeConfigSpec.IntValue bossSlayerXp;
        public final ForgeConfigSpec.IntValue championXpPerTier;
        public final ForgeConfigSpec.IntValue puffishCatKillXp;
        public final ForgeConfigSpec.IntValue relicCatKillXp;
        public final ForgeConfigSpec.IntValue ammoBoxResupplyRange;

        Common(ForgeConfigSpec.Builder b) {
            b.push("integrations");
            enableTeleportFollow = b.comment("Following cats teleport along with their owner on long same-dimension jumps.").define("teleportFollow", true);
            enableCorpseGuard = b.comment("Following cats stay and guard the spot where their owner died.").define("corpseGuard", true);
            enableApothecats = b.comment("Apotheosis: cat-native Apothic ascension, archetypes, affixes, and the Apothecat Forge menu.").define("apothecats", true);
            enableWildApothecats = b.comment("Apothecats: rare chance for newly spawned wild Talented Cats to spawn already Apothic.").define("wildApothecats", true);
            enableApothecatBreeding = b.comment("Apothecats: kittens can inherit or awaken Apothic rarities and parent archetypes.").define("apothecatBreeding", true);
            enableSophisticatedBackpacks = b.comment("Sophisticated Backpacks: Mouser morning gifts go into the owner's worn backpack.").define("sophisticatedBackpacks", true);
            enableSophisticatedStorage = b.comment("Sophisticated Storage: Mouser gifts fall back to nearby Sophisticated Barrels/Chests, and hungry cats can snack from unlocked storages.").define("sophisticatedStorage", true);
            enableStorageSnacking = b.comment("Sophisticated Storage: hungry non-sitting base cats eat cat food from nearby unlocked barrels/chests (never Golden Carrots).").define("sophisticatedStorageSnacking", true);
            enableLootr = b.comment("Lootr: following cats loot unopened Lootr chests matching items in the owner's backpack.").define("lootr", true);
            enableFtbTeams = b.comment("FTB Teams: teammates gain Handler trust and cats defend teammates.").define("ftbTeams", true);
            enableFtbChunks = b.comment("FTB Chunks: prevent cat explosions/AoE griefing in non-allied claimed chunks.").define("ftbChunks", true);
            enableFtbQuests = b.comment("FTB Quests: cat kills count toward the owner's kill tasks.").define("ftbQuests", true);
            enableCreateSeats = b.comment("Create: following cats take free seats on trains, contraptions, and seat blocks.").define("createSeats", true);
            enableImmersiveAircraft = b.comment("Immersive Aircraft: following cats board free passenger seats on aircraft and dismount with you.").define("immersiveAircraft", true);
            enableGateways = b.comment("Gateways to Eternity: cats target wave mobs and earn XP & bond on gate clear.").define("gateways", true);
            enableChampions = b.comment("Champions: bonus XP, bond, and Captain alerts against Champion mobs.").define("champions", true);
            enableBossSlayer = b.comment("Modded & vanilla bosses (#forge:bosses, Cataclysm, BOMD, Mowzie's): bonus XP, bond, and slam resilience.").define("bossSlayer", true);
            enableArtifactsSlippers = b.comment("Artifacts: wearing Kitty Slippers grants nearby owned cats speed, regen comfort, and bonus bond.").define("artifactsSlippers", true);
            enableTargetDummy = b.comment("Target Dummy (MmmMmmMmmMmm): cats spar on hit dummies safely for DPS testing.").define("targetDummy", true);
            enablePuffishSkills = b.comment("Puffish's Skills: kills by owned cats award scaled skill XP to the owner's unlocked categories.").define("puffishSkills", true);
            puffishCombatCategoriesOnly = b.comment("Puffish's Skills: prefer combat/general skill categories when awarding cat-kill XP (falls back to all unlocked XP categories if none match).").define("puffishCombatCategoriesOnly", true);
            enableRelics = b.comment("Relics: cat kills share leveling XP with the owner's equipped Relics.").define("relics", true);
            enableAmmoBoxResupply = b.comment("TaCZ + Applied Ammo Box + Curios Ammo Box: nearby gun-armed cats resupply their ammo pouch from the owner's Curios/inventory/AE2 Wireless Ammo Box.").define("ammoBoxResupply", true);
            enableIronsSpellbooks = b.comment("Iron's Spells 'n Spellbooks: friendly spell immunity, shared spell healing, familiar mana discount, and mana siphon on cat kills.").define("ironsSpellbooks", true);
            enableArsNouveau = b.comment("Ars Nouveau: friendly spell immunity, feline familiar mana regen boost, and Source Jar + mana harvesting on cat kills.").define("arsNouveau", true);
            b.pop();

            b.push("tuning");
            teleportJumpDistance = b.comment("Blocks moved in one tick to count as a teleport.").defineInRange("teleportJumpDistance", 32, 12, 256);
            wildApothecatChance = b.comment("Base chance (0..1) for a wild Talented Cat to spawn as an Apothic stray.").defineInRange("wildApothecatChance", 0.04D, 0.0D, 1.0D);
            breedingApothecatChance = b.comment("Base chance (0..1) for a kitten from two non-Apothic parents to awaken as Apothic.").defineInRange("breedingApothecatChance", 0.08D, 0.0D, 1.0D);
            bossSlayerXp = b.comment("XP awarded to each participating cat when a major boss falls.").defineInRange("bossSlayerXp", 300, 10, 5000);
            championXpPerTier = b.comment("Bonus XP per Champion tier awarded to participating cats.").defineInRange("championXpPerTier", 50, 5, 1000);
            puffishCatKillXp = b.comment("Base Puffish's Skills XP awarded to the owner when an owned cat kills a hostile mob.").defineInRange("puffishCatKillXp", 12, 1, 500);
            relicCatKillXp = b.comment("Base Relics leveling XP shared with an equipped Relic when an owned cat kills a hostile mob.").defineInRange("relicCatKillXp", 5, 1, 200);
            ammoBoxResupplyRange = b.comment("Maximum block distance from the owner for gun-armed cats to resupply from Ammo Boxes.").defineInRange("ammoBoxResupplyRange", 28, 6, 96);
            b.pop();
        }
    }
}
