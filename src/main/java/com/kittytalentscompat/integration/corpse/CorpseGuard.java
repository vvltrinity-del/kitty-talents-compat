package com.kittytalentscompat.integration.corpse;

import com.kittytalents.api.CatGoalBand;
import com.kittytalents.api.event.RegisterCatGoalsEvent;
import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * When an owner dies, the cats following them stay at the spot and guard it, fighting mobs that come close, until the
 * owner is back within a few blocks. With the Corpse mod they stop once the owner's corpse there is emptied or gone (or
 * after 30 minutes); without it they guard the dropped items for 5 minutes, about as long as items last on the ground.
 */
public final class CorpseGuard {
    private CorpseGuard() {}

    static final String KEY = "guard";
    public static final int CORPSE_TICKS = 30 * 60 * 20, ITEMS_TICKS = 5 * 60 * 20;
    /** Cats this close to the owner when they die stay to guard. */
    public static final double GUARD_RADIUS = 32.0D;
    /** The guard ends when the owner is back this close to the spot. */
    public static final double OWNER_BACK = 6.0D;
    /** With the Corpse mod: if no corpse has shown up this long after the death, there is nothing to guard. */
    static final int CORPSE_GRACE = 200;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(CorpseGuard.class);
    }

    @SubscribeEvent
    public static void onRegisterGoals(RegisterCatGoalsEvent event) {
        // ORDERS outranks the follow goal (COMMAND), so a guarding cat doesn't run off to the respawned owner.
        event.addGoal(CatGoalBand.ORDERS, new CatGuardSpotGoal(event.getCat()));
    }

    /** LOW so a revive mod (PlayerRevive) that cancels the death first wins: the cats then guard only a real death. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onOwnerDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer owner) || owner instanceof FakePlayer) return;
        ServerLevel level = owner.serverLevel();
        List<TalentedCat> cats = CatUtil.ownedCatsNear(level, owner.getUUID(), owner.position(), GUARD_RADIUS, CatUtil::isFollowing);
        if (cats.isEmpty()) return;
        long until = level.getGameTime() + (ModList.get().isLoaded("corpse") ? CORPSE_TICKS : ITEMS_TICKS);
        for (TalentedCat cat : cats) startGuard(cat, owner.blockPosition(), until);
        owner.sendSystemMessage(Component.translatable("message.kittytalentscompat.guarding", cats.size())
                .withStyle(ChatFormatting.GOLD));
    }

    /** Makes the cat guard {@code spot} until game time {@code until} (or until the owner is back). */
    public static void startGuard(TalentedCat cat, BlockPos spot, long until) {
        CompoundTag t = new CompoundTag();
        t.putLong("pos", spot.asLong());
        t.putString("dim", cat.level().dimension().location().toString());
        t.putLong("until", until);
        t.putLong("since", cat.level().getGameTime());
        CatUtil.data(cat).put(KEY, t);
    }

    public static boolean isGuarding(TalentedCat cat) {
        return CatUtil.peek(cat).contains(KEY);
    }

    public static void stopGuard(TalentedCat cat) {
        CatUtil.peek(cat).remove(KEY);
    }

    /** The spot this cat still has to guard, or null (and the guard ended) when it is over. */
    @Nullable
    static BlockPos activeSpot(TalentedCat cat) {
        CompoundTag t = CatUtil.peek(cat).getCompound(KEY);
        if (t.isEmpty()) return null;
        BlockPos spot = BlockPos.of(t.getLong("pos"));
        Level level = cat.level();
        boolean over = !level.dimension().location().toString().equals(t.getString("dim"))
                || level.getGameTime() > t.getLong("until");
        UUID owner = cat.getOwnerUUID();
        if (!over && owner != null) {
            Player p = level.getPlayerByUUID(owner);
            over = p != null && p.isAlive() && p.distanceToSqr(Vec3.atCenterOf(spot)) < OWNER_BACK * OWNER_BACK;
        }
        if (!over && owner != null && ModList.get().isLoaded("corpse")) {
            if (CorpseModHook.corpseHere(level, spot, owner)) t.putBoolean("seen", true);
            else over = t.getBoolean("seen") || level.getGameTime() - t.getLong("since") > CORPSE_GRACE; // looted, or never there
        }
        if (over) {
            stopGuard(cat);
            return null;
        }
        return spot;
    }
}
