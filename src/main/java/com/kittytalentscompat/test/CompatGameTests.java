package com.kittytalentscompat.test;

import com.kittytalents.core.perm.TrustRole;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.CatVariant;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.test.TestPlayer;
import com.kittytalents.util.CatFoodHelper;
import com.kittytalentscompat.KittyTalentsCompat;
import com.kittytalentscompat.integration.apotheosis.ApothecatData;
import com.kittytalentscompat.integration.apotheosis.ApothecatEngine;
import com.kittytalentscompat.integration.bosses.BossSlayerCompat;
import com.kittytalentscompat.integration.corpse.CorpseGuard;
import com.kittytalentscompat.integration.ftbteams.TeamTrust;
import com.kittytalentscompat.integration.teleport.TeleportFollow;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Set;
import java.util.UUID;

/** Kitty Talents Compat 5.3 GameTests: core bridges, Apothecats ascension & breeding, Boss Slayer, and food tags. */
@GameTestHolder(KittyTalentsCompat.MODID)
@PrefixGameTestTemplate(false)
public class CompatGameTests {

    static TestPlayer joinOwner(GameTestHelper h, BlockPos rel) {
        TestPlayer fp = TestPlayer.create(h.getLevel(), new GameProfile(UUID.randomUUID(), "ktc_owner_" + System.nanoTime() % 100000));
        BlockPos at = h.absolutePos(rel);
        fp.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        h.getLevel().addNewPlayer(fp);
        return fp;
    }

    static void leave(GameTestHelper h, ServerPlayer fp) {
        h.getLevel().removePlayerImmediately(fp, Entity.RemovalReason.DISCARDED);
    }

    static TalentedCat cat(GameTestHelper h, BlockPos rel, TestPlayer owner, CatMode mode, boolean sitting) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), rel);
        c.tame(owner);
        c.setCatMode(mode);
        c.setOrderedToSit(sitting);
        return c;
    }

    private static void moveTo(GameTestHelper h, ServerPlayer p, BlockPos rel) {
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(rel));
        p.setPos(at.x, at.y, at.z);
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void testTeleportBringsFollowingCats(GameTestHelper h) {
        TestPlayer owner = joinOwner(h, new BlockPos(3, 2, 3));
        TeleportFollow.jumpDistance = 10;
        TalentedCat follower = cat(h, new BlockPos(4, 2, 4), owner, CatMode.FOLLOW, false);
        TalentedCat guard = cat(h, new BlockPos(5, 2, 3), owner, CatMode.GUARD, false);
        TalentedCat sitter = cat(h, new BlockPos(3, 2, 5), owner, CatMode.FOLLOW, true);
        for (TalentedCat c : new TalentedCat[]{follower, guard, sitter}) c.setNoAi(true);
        BlockPos dest = new BlockPos(26, 2, 26);
        h.runAfterDelay(5, () -> moveTo(h, owner, dest));
        h.runAfterDelay(15, () -> {
            try {
                Vec3 to = Vec3.atBottomCenterOf(h.absolutePos(dest));
                h.assertTrue(follower.position().distanceTo(to) < 4.5D, "the following cat should be next to the owner, is "
                        + follower.position().distanceTo(to) + " blocks away");
                h.assertTrue(guard.position().distanceTo(to) > 15.0D, "the guard-mode cat should have stayed");
                h.assertTrue(sitter.position().distanceTo(to) > 15.0D, "the sitting cat should have stayed");
                h.succeed();
            } finally {
                TeleportFollow.jumpDistance = 32;
                leave(h, owner);
            }
        });
    }

    @GameTest(template = "arena", timeoutTicks = 200)
    public static void testCorpseGuardHoldsTheSpotUntilTheOwnerReturns(GameTestHelper h) {
        TestPlayer owner = joinOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = cat(h, new BlockPos(4, 2, 4), owner, CatMode.FOLLOW, false);
        BlockPos spotRel = new BlockPos(4, 2, 4);
        CorpseGuard.startGuard(c, h.absolutePos(spotRel), h.getLevel().getGameTime() + 4000);
        moveTo(h, owner, new BlockPos(29, 2, 29));
        Vec3 spot = Vec3.atBottomCenterOf(h.absolutePos(spotRel));
        h.runAfterDelay(80, () -> {
            h.assertTrue(CorpseGuard.isGuarding(c), "still guarding while the owner is away");
            h.assertTrue(c.position().distanceTo(spot) < 4.5D, "the cat should hold the spot, is " + c.position().distanceTo(spot) + " away");
            moveTo(h, owner, new BlockPos(5, 2, 5));
        });
        h.runAfterDelay(140, () -> {
            try {
                h.assertFalse(CorpseGuard.isGuarding(c), "the guard ends once the owner is back");
                h.succeed();
            } finally {
                leave(h, owner);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTeamTrustSyncKeepsHandMadeEntries(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
        c.setTame(true, true);
        c.setOwnerUUID(UUID.randomUUID());
        UUID manual = UUID.randomUUID(), mateA = UUID.randomUUID(), mateB = UUID.randomUUID();
        c.addTrustedPlayer(manual, "Manual");
        c.setTrustRole(manual, TrustRole.FULL);

        TeamTrust.sync(c, Set.of(mateA, mateB, manual), id -> "Mate");
        h.assertTrue(c.getTrustRole(mateA) == TrustRole.HANDLER && c.getTrustRole(mateB) == TrustRole.HANDLER, "teammates are Handlers");
        h.assertTrue(c.getTrustRole(manual) == TrustRole.FULL, "a hand-made entry keeps its role");
        h.assertTrue(TeamTrust.added(c).equals(Set.of(mateA, mateB)), "only the new teammates are recorded");

        c.removeTrustedPlayer(mateB);
        TeamTrust.sync(c, Set.of(mateA, mateB, manual), id -> "Mate");
        h.assertFalse(c.getTrustedPlayers().containsKey(mateB), "a teammate the owner removed stays removed");

        TeamTrust.sync(c, Set.of(mateB), id -> "Mate");
        h.assertFalse(c.getTrustedPlayers().containsKey(mateA), "a teammate who left is removed");
        h.assertTrue(c.getTrustRole(manual) == TrustRole.FULL, "the hand-made entry survives leaving the team");

        TeamTrust.sync(c, Set.of(), id -> "Mate");
        h.assertTrue(TeamTrust.added(c).isEmpty() && c.getTrustedPlayers().containsKey(manual), "only the hand-made entry is left");
        h.succeed();
    }

    private static ItemStack modded(String id) {
        return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)));
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testFoodTagsStillLoad(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.COD).is(CatFoodHelper.CAT_FISH), "cod is still cat fish");
        h.assertTrue(new ItemStack(Items.CHICKEN).is(CatFoodHelper.CAT_MEAT), "chicken is still cat meat");
        h.assertTrue(new ItemStack(Items.GOLDEN_CARROT).is(CatFoodHelper.CAT_FOOD), "cat food still loads");
        if (net.neoforged.fml.ModList.get().isLoaded("farmersdelight")) { // -PwithMods; these come in through the c:foods tags
            h.assertTrue(modded("farmersdelight:salmon_slice").is(CatFoodHelper.CAT_FISH), "salmon slices are cat fish");
            h.assertTrue(modded("farmersdelight:chicken_cuts").is(CatFoodHelper.CAT_MEAT), "chicken cuts are cat meat");
            h.assertTrue(modded("farmersdelight:bacon").is(CatFoodHelper.CAT_MEAT), "bacon is cat meat");
        }
        h.succeed();
    }

    /** Apothecats: Mythic Nekomata Maneki Neko persists in NBT, applies attributes, styles nameplate, and does not set glowing. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testApothecatAscensionAndPersistence(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
        c.setCatVariant(CatVariant.GOLDEN_MANEKI);
        double baseHp = c.getAttributeValue(Attributes.MAX_HEALTH);

        ApothecatData.Profile rolled = ApothecatData.roll(
                c, ApothecatData.Tier.MYTHIC, ApothecatData.Tier.MYTHIC.rgb, "Mythic",
                ApothecatData.Archetype.NEKOMATA, false, c.getRandom());
        ApothecatEngine.applyProfile(c, rolled, false);

        ApothecatData.Profile loaded = ApothecatData.get(c);
        h.assertTrue(loaded != null && loaded.isMythic(), "Mythic profile persisted");
        h.assertTrue(loaded.archetype() == ApothecatData.Archetype.NEKOMATA, "Nekomata archetype persisted");
        h.assertTrue(loaded.affixes().size() == ApothecatData.Tier.MYTHIC.affixCount, "Mythic cat rolled 4 affixes");
        h.assertTrue(c.hasCustomName() && c.getCustomName().getString().contains("Mythic"), "Mythic nameplate applied");
        h.assertFalse(c.isCurrentlyGlowing(), "Apothecat must not override 5.3 Captain glowing");
        if (loaded.get(ApothecatData.Affix.MAX_HEALTH) > 0.0F) {
            h.assertTrue(c.getAttributeValue(Attributes.MAX_HEALTH) > baseHp, "Vitality affix boosted max health");
        }
        h.succeed();
    }

    /** Apothecats breeding: two Apothic parents always produce an Apothic kitten of at least the best parent's tier. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testApothecatBreedingInheritance(GameTestHelper h) {
        TalentedCat a = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
        TalentedCat b = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(2, 2, 1));
        TalentedCat child = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 2));
        ApothecatData.save(a, ApothecatData.roll(a, ApothecatData.Tier.RARE, ApothecatData.Tier.RARE.rgb, "Rare", ApothecatData.Archetype.GILDED, false, a.getRandom()));
        ApothecatData.save(b, ApothecatData.roll(b, ApothecatData.Tier.EPIC, ApothecatData.Tier.EPIC.rgb, "Epic", ApothecatData.Archetype.NEKOMATA, false, b.getRandom()));

        ApothecatData.Profile inherited = ApothecatData.rollOffspring(a, b, child, 0.0D, false, child.getRandom());
        h.assertTrue(inherited != null, "Two Apothic parents must produce an Apothic kitten");
        h.assertTrue(inherited.tier().ordinal() >= ApothecatData.Tier.EPIC.ordinal(), "Offspring tier is at least Epic");
        h.succeed();
    }

    /** Boss Slayer: detects major bosses and awards Boss Slayer XP & bond on boss death. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testBossSlayerDetectionAndReward(GameTestHelper h) {
        TestPlayer owner = joinOwner(h, new BlockPos(2, 2, 2));
        TalentedCat c = cat(h, new BlockPos(2, 2, 3), owner, CatMode.FOLLOW, false);
        WitherBoss wither = h.spawn(EntityType.WITHER, new BlockPos(4, 2, 4));
        wither.setNoAi(true);
        try {
            h.assertTrue(BossSlayerCompat.isMajorBoss(wither), "Wither should be recognized as a major boss");
            int xpBefore = c.getCatXp();
            int lvlBefore = c.getCatLevel();
            wither.hurt(h.getLevel().damageSources().mobAttack(c), 1000.0F);
            wither.kill();
            h.assertTrue(c.getCatXp() > xpBefore || c.getCatLevel() > lvlBefore, "Participating cat should gain Boss Slayer XP");
            h.succeed();
        } finally {
            leave(h, owner);
        }
    }

    /** 6.0 fix: renaming an auto-named Apothecat permanently locks the player's custom name across rerolls & ascensions. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testApothecatPreservesCustomNameAfterRename(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
        c.setCatVariant(CatVariant.GOLDEN_MANEKI);

        ApothecatData.Profile rare = ApothecatData.roll(
                c, ApothecatData.Tier.RARE, ApothecatData.Tier.RARE.rgb, "Rare",
                ApothecatData.Archetype.GILDED, false, c.getRandom());
        ApothecatEngine.applyProfile(c, rare, false);
        h.assertTrue(c.hasCustomName() && c.getCustomName().getString().startsWith("[Rare] "),
                "Nameless cat should receive auto nameplate initially");

        // Player renames the cat (via Name Tag or Companion Rename GUI)
        c.setCustomName(net.minecraft.network.chat.Component.literal("Bella"));

        // Subsequent ascension/reroll must keep "Bella" and only tint its color
        ApothecatData.Profile mythic = ApothecatData.roll(
                c, ApothecatData.Tier.MYTHIC, ApothecatData.Tier.MYTHIC.rgb, "Mythic",
                ApothecatData.Archetype.NEKOMATA, false, c.getRandom());
        ApothecatEngine.applyProfile(c, mythic, false);

        h.assertTrue(c.hasCustomName() && "Bella".equals(c.getCustomName().getString()),
                "Player custom name must survive ascension/reroll, got: " + (c.getCustomName() != null ? c.getCustomName().getString() : "null"));
        h.assertFalse(com.kittytalentscompat.util.CatUtil.peek(c).getBoolean("autoApothicName"),
                "autoApothicName flag should be cleared once player renames the cat");
        h.succeed();
    }

    /** Needs Iron's Spells in the mods folder: every hook of the bridge runs against the real mod (see IronsSpellsChecks). */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void testIronsSpellsBridge(GameTestHelper h) {
        if (net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks")) IronsSpellsChecks.run(h);
        h.succeed();
    }
}
