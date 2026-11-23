package com.kittytalentscompat.integration.corpse;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Keeps a guarding cat at its owner's death spot (see {@link CorpseGuard}). It steps aside while the cat has a target, so
 * the normal combat goals fight, and it picks hostile mobs that come near the spot as targets.
 */
public class CatGuardSpotGoal extends Goal {
    private static final double STAY = 3.0D, WATCH = 10.0D, PULLED_AWAY = 24.0D;
    private final TalentedCat cat;
    private BlockPos spot;
    private int recheck;

    public CatGuardSpotGoal(TalentedCat cat) {
        this.cat = cat;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean fighting() {
        LivingEntity t = cat.getTarget();
        return t != null && t.isAlive();
    }

    @Override
    public boolean canUse() {
        if (cat.level().isClientSide || !CorpseGuard.isGuarding(cat) || fighting()) return false;
        if (cat.isOrderedToSit() || cat.isTwined() || cat.isIncapacitated() || cat.isPassenger()) return false;
        spot = CorpseGuard.activeSpot(cat);
        return spot != null;
    }

    @Override
    public void start() {
        recheck = 20;
    }

    @Override
    public boolean canContinueToUse() {
        if (fighting() || cat.isOrderedToSit() || cat.isIncapacitated()) return false;
        if (--recheck <= 0) {
            recheck = 20;
            spot = CorpseGuard.activeSpot(cat);
        }
        return spot != null;
    }

    @Override
    public void stop() {
        cat.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (spot == null) return;
        Vec3 at = Vec3.atBottomCenterOf(spot);
        double d2 = cat.position().distanceToSqr(at);
        if (d2 > PULLED_AWAY * PULLED_AWAY) {
            CatUtil.teleportNear(cat, spot);
        } else if (d2 > STAY * STAY) {
            if (cat.getNavigation().isDone()) cat.getNavigation().moveTo(at.x, at.y, at.z, 1.1D);
        } else {
            cat.getNavigation().stop();
        }
        if (cat.tickCount % 10 == 0 && CatUtil.canFightFor(cat)) {
            cat.level().getEntitiesOfClass(Mob.class, new AABB(spot).inflate(WATCH), m -> m instanceof Enemy && m.isAlive())
                    .stream().min(Comparator.comparingDouble(cat::distanceToSqr))
                    .ifPresent(cat::setTarget);
        }
    }
}
