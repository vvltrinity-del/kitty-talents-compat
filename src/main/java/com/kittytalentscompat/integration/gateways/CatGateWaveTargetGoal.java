package com.kittytalentscompat.integration.gateways;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.util.CatUtil;
import dev.shadowsoffire.gateways.entity.GatewayEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Picks the nearest Gateway wave mob within 16 blocks as the cat's target, while the owner is within 32 blocks and the
 * cat's mode may fight. One-shot like Kitty Talents' own target goal: the target then stays on the cat.
 */
public class CatGateWaveTargetGoal extends TargetGoal {
    private static final double SCAN = 16.0D, OWNER_NEAR = 32.0D;
    private final TalentedCat cat;
    private LivingEntity found;
    private int cooldown;

    public CatGateWaveTargetGoal(TalentedCat cat) {
        super(cat, false);
        this.cat = cat;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (cat.level().isClientSide || --cooldown > 0) return false;
        cooldown = 10;
        if ((cat.getTarget() != null && cat.getTarget().isAlive()) || !CatUtil.canFightFor(cat) || cat.getOwnerUUID() == null) return false;
        Player owner = cat.level().getPlayerByUUID(cat.getOwnerUUID());
        if (owner == null || owner.distanceToSqr(cat) > OWNER_NEAR * OWNER_NEAR) return false;
        found = cat.level().getEntitiesOfClass(Mob.class, cat.getBoundingBox().inflate(SCAN),
                        m -> m.isAlive() && GatewayEntity.getOwner(m) != null)
                .stream().min(Comparator.comparingDouble(cat::distanceToSqr)).orElse(null);
        return found != null;
    }

    @Override
    public void start() {
        cat.setTarget(found);
        found = null;
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}
