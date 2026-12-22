package com.kittytalentscompat.integration.ftbchunks;

import com.kittytalents.entity.TalentedCat;
import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ftb.mods.ftbteams.api.Team;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.UUID;

/**
 * FTB Chunks claim protection:
 * <ul>
 *   <li>Prevents a cat's explosive abilities (e.g. Catnip Catastrophe) from breaking blocks or harming non-hostile
 *       entities inside another player's / non-allied team's claimed chunk.</li>
 *   <li>Prevents cat splash/AoE attacks from hurting passive animals or villagers inside foreign claimed chunks.</li>
 * </ul>
 */
public final class FtbChunksCompat {
    private FtbChunksCompat() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(FtbChunksCompat.class);
    }

    private static boolean ready() {
        return FTBChunksAPI.api().isManagerLoaded();
    }

    /** True if {@code pos} is claimed by a team that does NOT include or ally {@code ownerId}. */
    public static boolean isForeignClaim(Level level, BlockPos pos, UUID ownerId) {
        if (!ready() || level.isClientSide || ownerId == null) return false;
        ClaimedChunk chunk = FTBChunksAPI.api().getManager().getChunk(new ChunkDimPos(level, pos));
        if (chunk == null) return false;
        Team team = chunk.getTeamData().getTeam();
        if (team == null) return false;
        return !team.getRankForPlayer(ownerId).isAllyOrBetter();
    }

    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide || !ready()) return;
        Entity source = event.getExplosion().getIndirectSourceEntity();
        TalentedCat cat = source instanceof TalentedCat c ? c
                : (event.getExplosion().getDirectSourceEntity() instanceof TalentedCat c2 ? c2 : null);
        if (cat == null) return;
        UUID owner = cat.getOwnerUUID();
        if (owner == null) return;
        Level level = event.getLevel();
        event.getAffectedBlocks().removeIf(pos -> isForeignClaim(level, pos, owner));
        event.getAffectedEntities().removeIf(e -> !(e instanceof Enemy) && isForeignClaim(level, e.blockPosition(), owner));
    }

    @SubscribeEvent
    public static void onAttack(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || !ready()) return;
        if (!(event.getSource().getEntity() instanceof TalentedCat cat) || cat.getOwnerUUID() == null) return;
        LivingEntity victim = event.getEntity();
        if (victim instanceof Enemy) return; // fighting monsters in any chunk is always allowed
        if (isForeignClaim(victim.level(), victim.blockPosition(), cat.getOwnerUUID())) {
            event.setCanceled(true);
        }
    }
}
