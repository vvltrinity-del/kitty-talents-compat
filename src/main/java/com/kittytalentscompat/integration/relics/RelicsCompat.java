package com.kittytalentscompat.integration.relics;

import com.kittytalents.entity.TalentedCat;
import com.kittytalents.talent.Talents;
import com.kittytalentscompat.config.CompatConfig;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.utils.EntityUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Relics: kills scored by your owned Talented Cats share leveling XP into your
 * equipped Relics (prioritizing the lowest-level non-maxed Relic you're wearing).
 */
public final class RelicsCompat {
    private RelicsCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(RelicsCompat.class);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!CompatConfig.COMMON.enableRelics.get()) return;
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (!(victim instanceof Enemy) && victim.getMaxHealth() < 12.0F) return;

        TalentedCat killer = resolveKillerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (killer == null || !killer.isTame()) return;
        if (!(killer.getOwner() instanceof ServerPlayer owner) || !owner.isAlive()) return;
        if (owner.level() != victim.level() || owner.distanceToSqr(victim) > 48.0D * 48.0D) return;

        List<ItemStack> candidates = collectEligibleRelics(owner);
        if (candidates.isEmpty()) return;

        // Prioritize the lowest-level equipped Relic so newly equipped Relics catch up naturally.
        candidates.sort(Comparator.comparingInt(stack ->
                ((IRelicItem) stack.getItem()).getLevel(stack)));

        int base = CompatConfig.COMMON.relicCatKillXp.get();
        int hpBonus = Math.min(20, Math.max(0, (int) (victim.getMaxHealth() / 15.0F)));
        int luckyBonus = killer.getTalentLevel(Talents.LUCKY_PURR) > 0 ? 2 : 0;
        int xp = Math.max(1, base + hpBonus + luckyBonus);

        ItemStack chosen = candidates.get(0);
        if (chosen.getItem() instanceof IRelicItem relic) {
            relic.addExperience(owner, chosen, xp);
        }
    }

    private static List<ItemStack> collectEligibleRelics(ServerPlayer owner) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : EntityUtils.getEquippedRelics(owner)) {
            if (isLevelableRelic(stack)) {
                result.add(stack);
            }
        }
        // Also check held hands in case a Relic is held directly.
        if (isLevelableRelic(owner.getMainHandItem())) result.add(owner.getMainHandItem());
        if (isLevelableRelic(owner.getOffhandItem())) result.add(owner.getOffhandItem());
        return result;
    }

    private static boolean isLevelableRelic(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IRelicItem relic)) return false;
        return !relic.isMaxLevel(stack);
    }

    private static TalentedCat resolveKillerCat(Entity attacker, Entity direct) {
        if (attacker instanceof TalentedCat cat) return cat;
        if (direct instanceof TalentedCat cat) return cat;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof TalentedCat cat) return cat;
        return null;
    }
}
