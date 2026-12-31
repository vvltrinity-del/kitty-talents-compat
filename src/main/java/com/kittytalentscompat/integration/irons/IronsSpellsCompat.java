package com.kittytalentscompat.integration.irons;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import com.kittytalentscompat.KittyTalentsCompat;
import com.kittytalentscompat.config.CompatConfig;
import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.events.SpellHealEvent;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Iron's Spells 'n Spellbooks:
 * 1) Friendly Spell Shield: cancels owner/trusted-handler spell damage against owned Talented Cats.
 * 2) Shared Healing Aura: owner healing spells also splash 50% healing onto nearby injured cats.
 * 3) Arcane Familiar Synergy: nearby Alchemy Kitty / Purr Medic / Lucky Purr cats reduce spell mana cost
 *    by 10%-15%, and cat kills siphon mana back to their mage owner!
 */
public final class IronsSpellsCompat {
    private IronsSpellsCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(IronsSpellsCompat.class);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onSpellDamage(SpellDamageEvent event) {
        if (!CompatConfig.COMMON.enableIronsSpellbooks.get()) return;
        if (!(event.getEntity() instanceof TalentedCat cat) || !cat.isTame()) return;

        Entity caster = event.getSpellDamageSource() != null ? event.getSpellDamageSource().getEntity() : null;
        if (caster == null) return;

        if (isFriendlyCaster(cat, caster)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSpellHeal(SpellHealEvent event) {
        if (!CompatConfig.COMMON.enableIronsSpellbooks.get()) return;
        if (!(event.getEntity() instanceof ServerPlayer caster)) return;
        float healAmount = event.getHealAmount();
        if (healAmount <= 0.1F) return;

        float catHeal = Math.min(12.0F, healAmount * 0.5F);
        List<TalentedCat> cats = caster.level().getEntitiesOfClass(
                TalentedCat.class, caster.getBoundingBox().inflate(10.0D),
                c -> c.isTame() && c.isAlive() && caster.getUUID().equals(c.getOwnerUUID()) && c.getHealth() < c.getMaxHealth());

        for (TalentedCat cat : cats) {
            cat.heal(catHeal);
            if (caster.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART,
                        cat.getX(), cat.getY() + 0.7, cat.getZ(), 2, 0.2, 0.2, 0.2, 0.02);
            }
        }
    }

    @SubscribeEvent
    public static void onSpellCast(SpellOnCastEvent event) {
        if (!CompatConfig.COMMON.enableIronsSpellbooks.get()) return;
        Player caster = event.getEntity();
        if (caster == null || caster.level().isClientSide) return;

        int cost = event.getManaCost();
        if (cost <= 2) return;

        List<TalentedCat> familiars = caster.level().getEntitiesOfClass(
                TalentedCat.class, caster.getBoundingBox().inflate(12.0D),
                c -> c.isTame() && c.isAlive() && caster.getUUID().equals(c.getOwnerUUID()));
        if (familiars.isEmpty()) return;

        int arcaneScore = 0;
        for (TalentedCat cat : familiars) {
            arcaneScore += cat.getTalentLevel(Talents.ALCHEMY_KITTY);
            arcaneScore += cat.getTalentLevel(Talents.PURR_MEDIC);
            arcaneScore += cat.getTalentLevel(Talents.LUCKY_PURR);
        }
        if (arcaneScore <= 0) return;

        // 10% base discount with an arcane-talented cat nearby, scaling cleanly up to 15%.
        double discount = Math.min(0.15D, 0.10D + (arcaneScore * 0.01D));
        int discounted = Math.max(1, (int) Math.round(cost * (1.0D - discount)));
        if (discounted < cost) {
            event.setManaCost(discounted);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onCatKill(LivingDeathEvent event) {
        if (!CompatConfig.COMMON.enableIronsSpellbooks.get()) return;
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (!(victim instanceof Enemy) && victim.getMaxHealth() < 15.0F) return;

        TalentedCat killer = resolveKillerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (killer == null || !killer.isTame()) return;
        if (!(killer.getOwner() instanceof ServerPlayer owner) || !owner.isAlive()) return;
        if (owner.level() != victim.level() || owner.distanceToSqr(victim) > 36.0D * 36.0D) return;

        MagicData magicData = MagicData.getPlayerMagicData(owner);
        if (magicData == null) return;

        float manaGain = Math.min(40.0F, 15.0F + (victim.getMaxHealth() * 0.25F));
        magicData.addMana(manaGain);
        sendMana(owner, magicData);
    }

    /**
     * Shows the new mana on the owner's screen. Iron's Spells 3.15 threw out UpdateClient, the class that did this up to
     * 3.4, and naming it here crashed the server on a cat's first kill. So: look up whichever one this version has, by
     * name, like an animal. If a later version moves it again, the mana bar is late until the next regen, nothing worse.
     */
    private static void sendMana(ServerPlayer owner, MagicData magicData) {
        if (!manaLookedUp) {
            manaLookedUp = true;
            try {
                try {
                    manaSend = Class.forName("io.redspace.ironsspellbooks.api.util.UpdateClient")
                            .getMethod("SendManaUpdate", ServerPlayer.class, MagicData.class);
                } catch (ClassNotFoundException newer) {
                    manaPacket = Class.forName("io.redspace.ironsspellbooks.network.SyncManaPacket").getConstructor(MagicData.class);
                    manaSend = Class.forName("io.redspace.ironsspellbooks.setup.PacketDistributor")
                            .getMethod("sendToPlayer", ServerPlayer.class, Object.class);
                }
            } catch (ReflectiveOperationException | LinkageError e) {
                KittyTalentsCompat.LOGGER.warn("[KittyTalentsCompat] This Iron's Spells version syncs mana in a way we don't know: {}", e.toString());
            }
        }
        if (manaSend == null) return;
        try {
            manaSend.invoke(null, owner, manaPacket == null ? magicData : manaPacket.newInstance(magicData));
        } catch (ReflectiveOperationException e) {
            manaSend = null;
            KittyTalentsCompat.LOGGER.warn("[KittyTalentsCompat] Could not sync mana to Iron's Spells, not trying again", e);
        }
    }

    private static boolean manaLookedUp;
    private static Method manaSend;
    /** Set on 3.15 and later only, where the mana goes out as a packet object. */
    private static Constructor<?> manaPacket;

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
