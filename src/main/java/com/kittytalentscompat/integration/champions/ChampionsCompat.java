package com.kittytalentscompat.integration.champions;

import com.kittytalents.core.progression.CatProgression;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import com.kittytalentscompat.config.CompatConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.champions.api.ChampionsApi;
import top.theillusivec4.champions.common.capability.ChampionCapability;
import top.theillusivec4.champions.common.rank.Rank;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Champions integration:
 * <ul>
 *   <li>Slaying a Champion mob grants bonus XP (scaled by Champion tier) and bond to participating cats.</li>
 *   <li>Captains and Whisker Radar cats spot nearby Tier 2+ Champions, highlight them briefly, and warn their owner.</li>
 * </ul>
 */
public final class ChampionsCompat {
    private ChampionsCompat() {}

    private static final Set<UUID> ALERTED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static java.util.function.ToIntFunction<LivingEntity> tiers;

    /**
     * Champions was rewritten between 2.1 and 20.1 and shares nothing with its old self but the name. Each side lives in
     * a class of its own, because Java dies on the one that isn't installed as soon as it looks at it.
     */
    public static void init() {
        tiers = has("top.theillusivec4.champions.api.ChampionsApi") ? Rewritten::tier : Old::tier;
        tiers.applyAsInt(null); // breaks now, where it only switches this off, and not on the first dead mob
        MinecraftForge.EVENT_BUS.register(ChampionsCompat.class);
    }

    private static boolean has(String name) {
        try {
            Class.forName(name, false, ChampionsCompat.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** 20.1 and later. */
    private static final class Rewritten {
        static int tier(LivingEntity entity) {
            ChampionsApi api = ChampionsApi.get();
            return entity == null || api == null ? 0 : api.getChampion(entity).map(c -> c.tier().level()).orElse(0);
        }
    }

    /** Up to 2.1. */
    private static final class Old {
        static int tier(LivingEntity entity) {
            if (entity == null) { ChampionCapability.class.getName(); return 0; }
            return ChampionCapability.getCapability(entity).resolve().flatMap(c -> c.getServer().getRank()).map(Rank::getTier).orElse(0);
        }
    }

    private static int championTier(LivingEntity entity) {
        return tiers.applyAsInt(entity);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity victim = event.getEntity();
        ALERTED.remove(victim.getUUID());
        int tier = championTier(victim);
        if (tier <= 0) return;

        int xp = Math.max(10, tier * CompatConfig.COMMON.championXpPerTier.get());
        int bond = Math.min(8, tier * 2);
        Map<UUID, Integer> byOwner = new HashMap<>();

        for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, victim.getBoundingBox().inflate(24.0D),
                c -> c.isAlive() && c.isTame() && c.getOwnerUUID() != null)) {
            boolean directKiller = event.getSource().getEntity() == cat;
            boolean fightingWithOwner = cat.getOwner() != null && cat.getOwner().level() == level
                    && cat.getOwner().distanceToSqr(victim) <= 32.0D * 32.0D && !cat.isOrderedToSit();
            if (!directKiller && !fightingWithOwner) continue;
            CatProgression.addXp(cat, xp);
            cat.gainBond("champion", bond);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cat.getX(), cat.getY() + 0.6D, cat.getZ(), 6, 0.3D, 0.3D, 0.3D, 0.0D);
            byOwner.merge(cat.getOwnerUUID(), 1, Integer::sum);
        }

        byOwner.forEach((ownerId, count) -> {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                owner.sendSystemMessage(Component.translatable("message.kittytalentscompat.champion_slain", tier, count, xp)
                        .withStyle(ChatFormatting.GOLD));
            }
        });
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 40 != 0) return;
        if (ALERTED.size() > 512) ALERTED.clear();
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                if (!player.isAlive() || player.isSpectator()) continue;
                TalentedCat scout = null;
                for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, player.getBoundingBox().inflate(16.0D),
                        c -> c.isAlive() && player.getUUID().equals(c.getOwnerUUID()) && !c.isIncapacitated())) {
                    if (cat.isCaptain() || cat.getTalentLevel(Talents.WHISKER_RADAR) > 0) {
                        scout = cat;
                        break;
                    }
                }
                if (scout == null) continue;
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(22.0D), Mob::isAlive)) {
                    int tier = championTier(mob);
                    if (tier >= 2 && ALERTED.add(mob.getUUID())) {
                        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false));
                        player.displayClientMessage(Component.translatable("message.kittytalentscompat.champion_spotted",
                                scout.getName(), tier, mob.getDisplayName()).withStyle(ChatFormatting.YELLOW), true);
                        break;
                    }
                }
            }
        }
    }
}
