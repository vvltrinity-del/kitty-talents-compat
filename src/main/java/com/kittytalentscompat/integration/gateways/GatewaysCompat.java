package com.kittytalentscompat.integration.gateways;

import com.kittytalents.api.event.RegisterCatGoalsEvent;
import com.kittytalents.core.progression.CatProgression;
import com.kittytalents.entity.TalentedCat;
import dev.shadowsoffire.gateways.entity.GatewayEntity;
import dev.shadowsoffire.gateways.event.GateEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Gateways to Eternity: cats with their owner near an active Gateway attack its wave mobs, and when the gate is cleared,
 * every cat there whose owner was at the gate gets XP (40 per wave, up to 400) and bond.
 */
public final class GatewaysCompat {
    private GatewaysCompat() {}

    static final double MAX_RANGE = 48.0D;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(GatewaysCompat.class);
    }

    @SubscribeEvent
    public static void onRegisterGoals(RegisterCatGoalsEvent event) {
        event.addTargetGoal(new CatGateWaveTargetGoal(event.getCat()));
    }

    @SubscribeEvent
    public static void onGateCleared(GateEvent.Completed event) {
        GatewayEntity gate = event.getEntity();
        if (!(gate.level() instanceof ServerLevel level)) return;
        double range = Math.min(MAX_RANGE, Math.sqrt(gate.getGateway().getLeashRangeSq()));
        int xp = Math.min(400, 40 * Math.max(1, gate.getWave()));
        Map<UUID, Integer> rewarded = new HashMap<>();
        for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, gate.getBoundingBox().inflate(range),
                c -> c.isAlive() && c.isTame() && c.getOwnerUUID() != null)) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(cat.getOwnerUUID());
            if (owner == null || owner.level() != level || owner.distanceToSqr(gate) > range * range) continue;
            CatProgression.addXp(cat, xp);
            cat.gainBond("gate", 3);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cat.getX(), cat.getY() + 0.6D, cat.getZ(), 6, 0.3D, 0.3D, 0.3D, 0.0D);
            rewarded.merge(owner.getUUID(), 1, Integer::sum);
        }
        rewarded.forEach((id, n) -> {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(id);
            if (owner != null) {
                owner.sendSystemMessage(Component.translatable("message.kittytalentscompat.gate_cleared", n, xp)
                        .withStyle(ChatFormatting.GREEN));
            }
        });
    }
}
