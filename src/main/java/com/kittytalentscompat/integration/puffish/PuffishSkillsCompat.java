package com.kittytalentscompat.integration.puffish;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.config.CompatConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.Experience;
import net.puffish.skillsmod.api.SkillsAPI;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Puffish's Skills: kills scored by your owned Talented Cats award scaled skill XP
 * to your unlocked combat/general Puffish's Skills categories.
 */
public final class PuffishSkillsCompat {
    private static final String[] COMBAT_KEYWORDS = {
            "combat", "fight", "battle", "warrior", "slayer", "hunter", "ranger",
            "gun", "tacz", "melee", "magic", "tame", "pet", "cat", "kitty", "general", "skill", "ktacz"
    };

    private PuffishSkillsCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(PuffishSkillsCompat.class);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!CompatConfig.COMMON.enablePuffishSkills.get()) return;
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        if (!(victim instanceof Enemy) && victim.getMaxHealth() < 15.0F) return;

        TalentedCat killer = resolveKillerCat(event.getSource().getEntity(), event.getSource().getDirectEntity());
        if (killer == null || !killer.isTame()) return;
        if (!(killer.getOwner() instanceof ServerPlayer owner) || !owner.isAlive()) return;
        if (owner.level() != victim.level() || owner.distanceToSqr(victim) > 64.0D * 64.0D) return;

        int base = CompatConfig.COMMON.puffishCatKillXp.get();
        int bonus = Math.min(25, Math.max(0, (int) (victim.getMaxHealth() / 10.0F)));
        int totalXp = Math.max(1, base + bonus);

        List<Category> unlockedWithXp = SkillsAPI.streamUnlockedCategories(owner)
                .filter(c -> c.getExperience().isPresent())
                .toList();
        if (unlockedWithXp.isEmpty()) return;

        List<Category> targets = new ArrayList<>();
        if (CompatConfig.COMMON.puffishCombatCategoriesOnly.get()) {
            for (Category cat : unlockedWithXp) {
                if (isCombatOrGeneral(cat.getId())) {
                    targets.add(cat);
                }
            }
        }
        // Fallback so custom modpacks with uniquely named categories still receive XP cleanly.
        if (targets.isEmpty()) {
            targets = unlockedWithXp;
        }

        for (Category category : targets) {
            category.getExperience().ifPresent(exp -> addExperience(exp, owner, totalXp));
        }
    }

    private static void addExperience(Experience exp, ServerPlayer owner, int amount) {
        exp.addTotal(owner, amount);
    }

    private static boolean isCombatOrGeneral(ResourceLocation id) {
        if (id == null) return false;
        String path = id.getPath().toLowerCase(Locale.ROOT);
        for (String kw : COMBAT_KEYWORDS) {
            if (path.contains(kw)) return true;
        }
        return false;
    }

    private static TalentedCat resolveKillerCat(Entity attacker, Entity direct) {
        if (attacker instanceof TalentedCat cat) return cat;
        if (direct instanceof TalentedCat cat) return cat;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof TalentedCat cat) return cat;
        return null;
    }
}
