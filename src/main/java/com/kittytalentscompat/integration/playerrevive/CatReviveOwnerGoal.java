package com.kittytalentscompat.integration.playerrevive;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import team.creative.playerrevive.PlayerRevive;
import team.creative.playerrevive.api.IBleeding;

import java.util.EnumSet;

public class CatReviveOwnerGoal extends Goal {
    private final TalentedCat cat;
    private Player owner;
    private IBleeding bleedingCap;
    private int reviveTicks;

    public CatReviveOwnerGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!cat.isTame() || cat.isOrderedToSit() || cat.isVehicle()) {
            return false;
        }
        if (!(cat.getOwner() instanceof Player)) {
            return false;
        }
        owner = (Player) cat.getOwner();
        if (!owner.isAlive()) {
            return false;
        }
        bleedingCap = owner.getCapability(PlayerRevive.BLEEDING).orElse(null);
        if (bleedingCap != null && bleedingCap.isBleeding()) {
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        this.reviveTicks = 0;
        cat.getNavigation().moveTo(owner, 1.3D);
    }

    @Override
    public void stop() {
        this.owner = null;
        this.bleedingCap = null;
        this.reviveTicks = 0;
        this.cat.getNavigation().stop();
    }

    @Override
    public boolean canContinueToUse() {
        return owner != null && owner.isAlive() && bleedingCap != null && bleedingCap.isBleeding() && !cat.isOrderedToSit();
    }

    @Override
    public void tick() {
        if (owner == null || bleedingCap == null) return;
        cat.getLookControl().setLookAt(owner, 10.0F, (float)cat.getMaxHeadXRot());
        double dist = cat.distanceToSqr(owner);
        if (dist < 5.0D) {
            cat.getNavigation().stop();
            reviveTicks++;
            if (reviveTicks % 10 == 0) {
                cat.playSound(SoundEvents.CAT_PURREOW, 1.0F, 1.0F);
                if (cat.level().isClientSide) {
                    cat.level().addParticle(ParticleTypes.HEART, owner.getX(), owner.getY() + 0.5, owner.getZ(), 0, 0.1, 0);
                }
            }
            if (reviveTicks >= 100) { // 5 seconds to revive
                if (!cat.level().isClientSide) {
                    bleedingCap.revive();
                    cat.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.0F);
                }
            }
        } else {
            cat.getNavigation().moveTo(owner, 1.3D);
        }
    }
}
