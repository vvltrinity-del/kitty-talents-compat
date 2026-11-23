package com.kittytalentscompat.test;

import com.kittytalents.core.perm.TrustRole;
import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.registry.ModEntities;
import com.kittytalents.util.CatFoodHelper;
import com.kittytalentscompat.KittyTalentsCompat;
import com.kittytalentscompat.integration.corpse.CorpseGuard;
import com.kittytalentscompat.integration.ftbteams.TeamTrust;
import com.kittytalentscompat.integration.teleport.TeleportFollow;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Set;
import java.util.UUID;

/** Kitty Talents Compat 5.1: the integrations that need no other mod, plus the FTB team trust bookkeeping. */
@GameTestHolder(KittyTalentsCompat.MODID)
@PrefixGameTestTemplate(false)
public class CompatGameTests {

    private static FakePlayer joinOwner(GameTestHelper h, BlockPos rel) {
        FakePlayer fp = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "ktc_owner_" + System.nanoTime() % 100000));
        BlockPos at = h.absolutePos(rel);
        fp.moveTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        h.getLevel().addNewPlayer(fp);
        return fp;
    }

    private static void leave(GameTestHelper h, ServerPlayer fp) {
        h.getLevel().removePlayerImmediately(fp, Entity.RemovalReason.DISCARDED);
    }

    private static TalentedCat cat(GameTestHelper h, BlockPos rel, FakePlayer owner, CatMode mode, boolean sitting) {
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

    /** A long jump brings the following cat along; a guard-mode cat and a sitting cat stay where they are. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void testTeleportBringsFollowingCats(GameTestHelper h) {
        FakePlayer owner = joinOwner(h, new BlockPos(3, 2, 3));
        TeleportFollow.jumpDistance = 10;
        TalentedCat follower = cat(h, new BlockPos(4, 2, 4), owner, CatMode.FOLLOW, false);
        TalentedCat guard = cat(h, new BlockPos(5, 2, 3), owner, CatMode.GUARD, false);
        TalentedCat sitter = cat(h, new BlockPos(3, 2, 5), owner, CatMode.FOLLOW, true);
        // No AI, like cats in an area that stopped ticking after the owner left: Kitty Talents' own follow goal can't
        // teleport them then, so only TeleportFollow can bring them.
        for (TalentedCat c : new TalentedCat[] {follower, guard, sitter}) c.setNoAi(true);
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

    /** A guarding cat holds the death spot while the owner is far away (no teleport to them), and stops once they're back. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void testCorpseGuardHoldsTheSpotUntilTheOwnerReturns(GameTestHelper h) {
        FakePlayer owner = joinOwner(h, new BlockPos(3, 2, 3));
        TalentedCat c = cat(h, new BlockPos(4, 2, 4), owner, CatMode.FOLLOW, false);
        BlockPos spotRel = new BlockPos(4, 2, 4);
        CorpseGuard.startGuard(c, h.absolutePos(spotRel), h.getLevel().getGameTime() + 4000);
        moveTo(h, owner, new BlockPos(29, 2, 29)); // ~35 blocks: far enough for the follow goal and teleport-follow
        Vec3 spot = Vec3.atBottomCenterOf(h.absolutePos(spotRel));
        h.runAfterDelay(80, () -> {
            h.assertTrue(CorpseGuard.isGuarding(c), "still guarding while the owner is away");
            h.assertTrue(c.position().distanceTo(spot) < 4.5D, "the cat should hold the spot, is " + c.position().distanceTo(spot) + " away");
            moveTo(h, owner, new BlockPos(5, 2, 5)); // back at the spot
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

    /** Team trust: teammates become Handlers; hand-made entries are never touched; a removed teammate is dropped. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testTeamTrustSyncKeepsHandMadeEntries(GameTestHelper h) {
        TalentedCat c = h.spawn(ModEntities.TALENTED_CAT.get(), new BlockPos(1, 2, 1));
        c.setTame(true);
        c.setOwnerUUID(UUID.randomUUID());
        UUID manual = UUID.randomUUID(), mateA = UUID.randomUUID(), mateB = UUID.randomUUID();
        c.addTrustedPlayer(manual, "Manual");
        c.setTrustRole(manual, TrustRole.FULL);

        TeamTrust.sync(c, Set.of(mateA, mateB, manual), id -> "Mate");
        h.assertTrue(c.getTrustRole(mateA) == TrustRole.HANDLER && c.getTrustRole(mateB) == TrustRole.HANDLER, "teammates are Handlers");
        h.assertTrue(c.getTrustRole(manual) == TrustRole.FULL, "a hand-made entry keeps its role");
        h.assertTrue(TeamTrust.added(c).equals(Set.of(mateA, mateB)), "only the new teammates are recorded");

        c.removeTrustedPlayer(mateB); // the owner removes a teammate by hand
        TeamTrust.sync(c, Set.of(mateA, mateB, manual), id -> "Mate");
        h.assertFalse(c.getTrustedPlayers().containsKey(mateB), "a teammate the owner removed stays removed");

        TeamTrust.sync(c, Set.of(mateB), id -> "Mate"); // mateA and the manual player left the team
        h.assertFalse(c.getTrustedPlayers().containsKey(mateA), "a teammate who left is removed");
        h.assertTrue(c.getTrustRole(manual) == TrustRole.FULL, "the hand-made entry survives leaving the team");

        TeamTrust.sync(c, Set.of(), id -> "Mate");
        h.assertTrue(TeamTrust.added(c).isEmpty() && c.getTrustedPlayers().containsKey(manual), "only the hand-made entry is left");
        h.succeed();
    }

    /** The add-on's food tags merge into Kitty Talents' (optional entries for missing mods don't break the tags). */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void testFoodTagsStillLoad(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.COD).is(CatFoodHelper.CAT_FISH), "cod is still cat fish");
        h.assertTrue(new ItemStack(Items.CHICKEN).is(CatFoodHelper.CAT_MEAT), "chicken is still cat meat");
        h.assertTrue(new ItemStack(Items.GOLDEN_CARROT).is(CatFoodHelper.CAT_FOOD), "cat food still loads");
        h.succeed();
    }
}
