package com.kittytalentscompat.integration.teleport;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.integration.corpse.CorpseGuard;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Cats come along when their owner teleports far within the same dimension: /home, /tpa, /rtp, /back, ender pearls,
 * Mekanism teleporters, waystones, any mod. Kitty Talents already brings followers through dimension changes and its
 * follow goal catches up after short jumps, but after a long jump the old area stops ticking, so the cats stayed behind.
 * A jump is the owner moving more than {@link #jumpDistance} blocks between two server ticks (no vehicle or elytra moves
 * that fast). Only cats that were following the owner near the old spot come along.
 */
public final class TeleportFollow {
    private TeleportFollow() {}

    /** Blocks the owner has to jump in one tick for it to count as a teleport (GameTests lower it). */
    public static int jumpDistance = 32;
    /** How far from the owner's old spot following cats are picked up. */
    public static final double PICKUP_RADIUS = 48.0D;

    private record Last(ResourceKey<Level> dim, Vec3 pos) {}
    private static final Map<UUID, Last> LAST = new HashMap<>();

    public static void init() {
        jumpDistance = com.kittytalentscompat.config.CompatConfig.COMMON.teleportJumpDistance.get();
        MinecraftForge.EVENT_BUS.register(TeleportFollow.class);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                Last before = LAST.put(player.getUUID(), new Last(level.dimension(), player.position()));
                if (before == null || before.dim() != level.dimension() || !player.isAlive() || player.isSpectator()) continue;
                if (before.pos().distanceToSqr(player.position()) > (double) jumpDistance * jumpDistance) {
                    bring(level, player, before.pos());
                }
            }
        }
    }

    /** Moves the owner's following cats from around {@code from} to the owner. */
    static void bring(ServerLevel level, ServerPlayer owner, Vec3 from) {
        BlockPos to = owner.blockPosition();
        for (TalentedCat cat : CatUtil.ownedCatsNear(level, owner.getUUID(), from, PICKUP_RADIUS,
                c -> CatUtil.isFollowing(c) && !CorpseGuard.isGuarding(c))) {
            CatUtil.teleportNear(cat, to);
        }
    }

    // Respawning, changing dimension or logging in also "jumps"; start tracking afresh instead.
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) { LAST.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) { LAST.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) { LAST.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onLogOut(PlayerEvent.PlayerLoggedOutEvent event) { LAST.remove(event.getEntity().getUUID()); }
}
