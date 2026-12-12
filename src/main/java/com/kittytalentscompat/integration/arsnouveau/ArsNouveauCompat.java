package com.kittytalentscompat.integration.arsnouveau;

import com.hollingsworth.arsnouveau.api.event.EffectResolveEvent;
import com.hollingsworth.arsnouveau.api.event.ManaRegenCalcEvent;
import com.hollingsworth.arsnouveau.api.event.SpellDamageEvent;
import com.hollingsworth.arsnouveau.api.spell.IDamageEffect;
import com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import com.kittytalentscompat.config.CompatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

/**
 * Ars Nouveau:
 * 1) Friendly Spell Shield: cancels owner/trusted-handler offensive Ars Nouveau spell damage &
 *    IDamageEffect glyph resolves against owned Talented Cats (while allowing friendly buffs/heals!).
 * 2) Feline Familiar Mana Flow: nearby bonded cats boost owner Ars Nouveau mana regeneration (+15% to +30%).
 * 3) Purring Source Harvest: cat kills siphon Source (100-250) into the nearest Source Jar within 12 blocks
 *    and restore mana directly to the owner!
 */
public final class ArsNouveauCompat {
    private ArsNouveauCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(ArsNouveauCompat.class);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onSpellDamage(SpellDamageEvent.Pre event) {
        if (!CompatConfig.COMMON.enableArsNouveau.get()) return;
        if (!(event.target instanceof TalentedCat cat) || !cat.isTame()) return;
        if (event.caster != null && isFriendlyCaster(cat, event.caster)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEffectResolve(EffectResolveEvent.Pre event) {
        if (!CompatConfig.COMMON.enableArsNouveau.get()) return;
        if (!(event.resolveEffect instanceof IDamageEffect)) return;
        if (!(event.rayTraceResult instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof TalentedCat cat) || !cat.isTame()) return;
        if (event.shooter != null && isFriendlyCaster(cat, event.shooter)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onManaRegen(ManaRegenCalcEvent event) {
        if (!CompatConfig.COMMON.enableArsNouveau.get()) return;
        if (!(event.getEntity() instanceof Player owner) || owner.level().isClientSide) return;

        List<TalentedCat> nearby = owner.level().getEntitiesOfClass(
                TalentedCat.class, owner.getBoundingBox().inflate(12.0D),
                c -> c.isTame() && c.isAlive() && owner.getUUID().equals(c.getOwnerUUID()));
        if (nearby.isEmpty()) return;

        int talentBonus = 0;
        for (TalentedCat cat : nearby) {
            talentBonus += cat.getTalentLevel(Talents.ALCHEMY_KITTY);
            talentBonus += cat.getTalentLevel(Talents.PURR_MEDIC);
            talentBonus += cat.getTalentLevel(Talents.LUCKY_PURR);
            talentBonus += cat.getTalentLevel(Talents.PILLOW_CAT);
        }

        // +15% base regen for having a cat familiar nearby, up to +30% with supportive/arcane talents.
        double mult = Math.min(1.30D, 1.15D + (talentBonus * 0.025D));
        event.setRegen(event.getRegen() * mult);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onCatKill(LivingDeathEvent event) {
        if (!CompatConfig.COMMON.enableArsNouveau.get()) return;
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (!(victim instanceof Enemy) && victim.getMaxHealth() < 15.0F) return;

        TalentedCat killer = resolveKillerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (killer == null || !killer.isTame()) return;

        // 1) Restore owner mana if nearby
        if (killer.getOwner() instanceof ServerPlayer owner
                && owner.isAlive()
                && owner.level() == victim.level()
                && owner.distanceToSqr(victim) <= 36.0D * 36.0D) {
            double manaGain = Math.min(35.0D, 15.0D + victim.getMaxHealth() * 0.25D);
            CapabilityRegistry.getMana(owner).ifPresent(mana -> mana.addMana(manaGain));
        }

        // 2) Feed Source into nearest non-full Source Jar within 12 blocks
        int sourceAmount = Math.min(250, Math.max(100, (int) (80 + victim.getMaxHealth() * 3.0F)));
        SourceJarTile nearestJar = findNearestSourceJar(victim.level(), victim.blockPosition(), 12);
        if (nearestJar != null) {
            nearestJar.addSource(sourceAmount);
            if (victim.level() instanceof ServerLevel sl) {
                BlockPos pos = nearestJar.getBlockPos();
                sl.sendParticles(ParticleTypes.WITCH,
                        pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5,
                        6, 0.2, 0.25, 0.2, 0.03);
            }
        }
    }

    private static SourceJarTile findNearestSourceJar(Level level, BlockPos center, int radius) {
        SourceJarTile best = null;
        double bestDistSq = (double) radius * (double) radius;
        ChunkPos centerChunk = new ChunkPos(center);
        int chunkRadius = (radius >> 4) + 1;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerChunk.x + dx;
                int cz = centerChunk.z + dz;
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof SourceJarTile jar && !jar.isRemoved() && jar.canAcceptSource()) {
                        double d = jar.getBlockPos().distSqr(center);
                        if (d <= bestDistSq) {
                            bestDistSq = d;
                            best = jar;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean isFriendlyCaster(TalentedCat cat, Entity caster) {
        if (caster instanceof Player player) {
            if (player.getUUID().equals(cat.getOwnerUUID())) return true;
            if (cat.isTrusted(player)) return true;
        }
        LivingEntity owner = cat.getOwner();
        return owner != null && (caster == owner || caster.isAlliedTo(owner));
    }

    private static TalentedCat resolveKillerCat(Entity attacker, Entity direct) {
        if (attacker instanceof TalentedCat cat) return cat;
        if (direct instanceof TalentedCat cat) return cat;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof TalentedCat cat) return cat;
        return null;
    }
}
