package com.kittytalentscompat.util;

import com.kittytalents.entity.CatMode;
import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.KittyTalentsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** Checks and moves shared by the integrations. */
public final class CatUtil {
    private CatUtil() {}

    /** A tame cat that is out following its owner: not sitting, leashed, riding, twined or downed. */
    public static boolean isFollowing(TalentedCat cat) {
        return cat.isAlive() && cat.isTame() && !cat.isOrderedToSit() && cat.getCatMode().followsOwner()
                && !cat.isLeashed() && !cat.isPassenger() && !cat.isTwined() && !cat.isIncapacitated();
    }

    /** True if the cat's mode lets it fight for others (not a passive or self-defence-only mode) and it is able to. */
    public static boolean canFightFor(TalentedCat cat) {
        if (!cat.isAlive() || !cat.isTame() || cat.isOrderedToSit() || cat.isTwined() || cat.isIncapacitated()) return false;
        CatMode mode = cat.getCatMode();
        return mode.canAttack() && mode.targetPolicy() != CatMode.TargetPolicy.SELF_DEFENSE;
    }

    /** Cats whose primary owner is {@code owner}, within {@code radius} blocks of {@code center}. */
    public static List<TalentedCat> ownedCatsNear(ServerLevel level, UUID owner, Vec3 center, double radius,
                                                  Predicate<TalentedCat> filter) {
        return level.getEntitiesOfClass(TalentedCat.class, new AABB(center, center).inflate(radius),
                c -> owner.equals(c.getOwnerUUID()) && filter.test(c));
    }

    /** Moves the cat onto a safe free spot next to {@code around} (or onto {@code around} if none is free). */
    public static void teleportNear(TalentedCat cat, BlockPos around) {
        BlockPos spot = findStandSpot(cat, around);
        cat.getNavigation().stop();
        cat.setDeltaMovement(Vec3.ZERO);
        cat.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
        cat.fallDistance = 0.0F;
    }

    private static BlockPos findStandSpot(TalentedCat cat, BlockPos around) {
        for (int r = 1; r <= 3; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue; // one ring at a time, nearest first
                    for (int dy = 1; dy >= -2; dy--) {
                        BlockPos p = around.offset(dx, dy, dz);
                        if (canStand(cat, p)) return p;
                    }
                }
            }
        }
        return around;
    }

    /** Vanilla's pet-teleport rule: a walkable floor that isn't leaves, and room for the cat. */
    private static boolean canStand(TalentedCat cat, BlockPos p) {
        var level = cat.level();
        if (WalkNodeEvaluator.getBlockPathTypeStatic(level, p.mutable()) != BlockPathTypes.WALKABLE) return false;
        if (level.getBlockState(p.below()).getBlock() instanceof LeavesBlock) return false;
        Vec3 shift = Vec3.atBottomCenterOf(p).subtract(cat.position());
        return level.noCollision(cat, cat.getBoundingBox().move(shift));
    }

    /** This add-on's saved data on an entity, read only: an empty compound (not stored) when there is none. */
    public static CompoundTag peek(Entity e) {
        return e.getPersistentData().getCompound(KittyTalentsCompat.MODID);
    }

    /** This add-on's saved data on an entity (a compound inside Forge's persistent data), created when missing. */
    public static CompoundTag data(Entity e) {
        CompoundTag root = e.getPersistentData();
        if (!root.contains(KittyTalentsCompat.MODID, Tag.TAG_COMPOUND)) root.put(KittyTalentsCompat.MODID, new CompoundTag());
        return root.getCompound(KittyTalentsCompat.MODID);
    }
}
