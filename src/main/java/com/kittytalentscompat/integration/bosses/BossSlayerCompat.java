package com.kittytalentscompat.integration.bosses;

import com.kittytalents.core.progression.CatProgression;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import com.kittytalentscompat.config.CompatConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Modded & vanilla Boss Slayer synergy (L_Ender's Cataclysm, Bosses of Mass Destruction, Mowzie's Mobs,
 * Mutant Monsters, Alex's Caves, and any entity in {@code #forge:bosses}):
 * <ul>
 *   <li>Participating cats earn large Boss Slayer XP & bond when a major boss falls.</li>
 *   <li>Cats with Guardian Cat or Nine Lives gain slam resilience against massive single-hit boss attacks.</li>
 * </ul>
 */
public final class BossSlayerCompat {
    private BossSlayerCompat() {}

    public static final TagKey<EntityType<?>> BOSSES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));

    /** Boss UUID -> set of TalentedCat UUIDs that directly landed hits on it. */
    private static final Map<UUID, Set<UUID>> PARTICIPANTS = new ConcurrentHashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.register(BossSlayerCompat.class);
    }

    public static boolean isMajorBoss(LivingEntity entity) {
        if (entity == null || entity instanceof TalentedCat) return false;
        if (entity.getType().is(BOSSES)) return true;
        // Modded bosses from Cataclysm, BOMD, Mowzie's, Mutant Monsters, etc. almost universally forbid dimension change and have high HP.
        return entity instanceof Enemy && !entity.canChangeDimensions(entity.level(), entity.level()) && entity.getMaxHealth() >= 150.0F;
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!com.kittytalents.util.HurtTiming.lands(event)) return; // blocked or still in the hurt cooldown

        // Track cat participation against a boss
        if (event.getSource().getEntity() instanceof TalentedCat cat && isMajorBoss(event.getEntity())) {
            if (PARTICIPANTS.size() > 128) PARTICIPANTS.clear();
            PARTICIPANTS.computeIfAbsent(event.getEntity().getUUID(), k -> ConcurrentHashMap.newKeySet()).add(cat.getUUID());
        }

        // Boss slam resilience for Guardian Cat / Nine Lives cats against massive boss hits
        if (event.getEntity() instanceof TalentedCat cat && event.getSource().getEntity() instanceof LivingEntity attacker && isMajorBoss(attacker)) {
            if (cat.getTalentLevel(Talents.GUARDIAN_CAT) > 0 || cat.getTalentLevel(Talents.NINE_LIVES) > 0) {
                if (event.getAmount() >= cat.getMaxHealth() * 0.65F) {
                    event.setAmount(event.getAmount() * 0.75F);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity boss = event.getEntity();
        Set<UUID> directHitters = PARTICIPANTS.remove(boss.getUUID());
        if (!isMajorBoss(boss)) return;

        int xp = CompatConfig.COMMON.bossSlayerXp.get();
        Map<UUID, Integer> byOwner = new HashMap<>();

        for (TalentedCat cat : level.getEntitiesOfClass(TalentedCat.class, boss.getBoundingBox().inflate(36.0D),
                c -> c.isAlive() && c.isTame() && c.getOwnerUUID() != null)) {
            boolean hitBoss = (directHitters != null && directHitters.contains(cat.getUUID()))
                    || event.getSource().getEntity() == cat;
            boolean nearWithOwner = !cat.isOrderedToSit() && cat.getOwner() != null
                    && cat.getOwner().level() == level && cat.getOwner().distanceToSqr(boss) <= 40.0D * 40.0D;
            if (!hitBoss && !nearWithOwner) continue;
            CatProgression.addXp(cat, xp);
            cat.gainBond("boss", 5);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, cat.getX(), cat.getY() + 0.6D, cat.getZ(), 10, 0.35D, 0.35D, 0.35D, 0.05D);
            byOwner.merge(cat.getOwnerUUID(), 1, Integer::sum);
        }

        byOwner.forEach((ownerId, count) -> {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                owner.sendSystemMessage(Component.translatable("message.kittytalentscompat.boss_slain",
                        boss.getDisplayName(), count, xp).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        });
    }
}
