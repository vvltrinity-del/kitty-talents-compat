package com.kittytalentscompat.integration.dummy;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import net.mehvahdjukaar.dummmmmmy.common.TargetDummyEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Target Dummy (MmmMmmMmmMmm) sparring: when an owner hits a Target Dummy, nearby battle-ready cats
 * spar on it for 8 seconds so you can test your cats' and Apothecats' real DPS live, then cleanly disengage.
 */
public final class TargetDummyCompat {
    private TargetDummyCompat() {}

    private static final long SPAR_TICKS = 160L; // 8 seconds
    private static final Map<UUID, Long> SPAR_UNTIL = new ConcurrentHashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.register(TargetDummyCompat.class);
    }

    @SubscribeEvent
    public static void onDummyHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof TargetDummyEntity dummy)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer owner)) return;
        if (!com.kittytalents.util.HurtTiming.lands(event)) return; // blocked or still in the hurt cooldown
        ServerLevel level = owner.serverLevel();
        long until = level.getGameTime() + SPAR_TICKS;
        for (TalentedCat cat : CatUtil.ownedCatsNear(level, owner.getUUID(), dummy.position(), 12.0D, CatUtil::canFightFor)) {
            if (cat.getTarget() == null || cat.getTarget() == dummy) {
                cat.setTarget(dummy);
                SPAR_UNTIL.put(cat.getUUID(), until);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SPAR_UNTIL.isEmpty() || event.getServer().getTickCount() % 20 != 0) return;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            long now = level.getGameTime();
            SPAR_UNTIL.entrySet().removeIf(entry -> {
                if (now < entry.getValue()) return false;
                if (level.getEntity(entry.getKey()) instanceof TalentedCat cat && cat.getTarget() instanceof TargetDummyEntity) {
                    cat.setTarget(null);
                }
                return true;
            });
        }
    }
}
