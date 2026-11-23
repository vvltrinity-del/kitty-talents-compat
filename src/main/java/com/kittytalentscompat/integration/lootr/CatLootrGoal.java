package com.kittytalentscompat.integration.lootr;

import com.kittytalents.entity.TalentedCat;
import com.kittytalentscompat.integration.backpacks.Backpacks;
import com.kittytalentscompat.util.CatUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import noobanidus.mods.lootr.api.LootrAPI;
import noobanidus.mods.lootr.api.blockentity.ILootBlockEntity;
import noobanidus.mods.lootr.api.inventory.ILootrInventory;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Lootr: with its owner close by and wearing a Sophisticated Backpack, a following cat walks to a Lootr chest the owner
 * hasn't opened yet and moves the owner's share of the loot into the backpack, but only items the backpack already
 * holds (that is the filter). Then the chest counts as opened for the owner.
 * 5.1: scans the nearby chunks' block entities every 2 seconds instead of looking up 605 blocks every tick, only for
 * following cats, accepts a backpack worn in the chest slot too, and saves the chest after marking it opened.
 */
public class CatLootrGoal extends Goal {
    private static final int SCAN_H = 6, SCAN_V = 3;
    private final TalentedCat cat;
    private ServerPlayer owner;
    private BlockPos targetChest;
    private int cooldown = 0;

    public CatLootrGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--cooldown > 0) return false;
        cooldown = 40;
        if (!(cat.level() instanceof ServerLevel level) || !CatUtil.isFollowing(cat) || cat.isVehicle()) return false;
        if (!(cat.getOwner() instanceof ServerPlayer p) || cat.distanceToSqr(p) > 256.0D) return false;
        if (Backpacks.wornInventory(p) == null) return false; // the backpack is the filter
        owner = p;
        targetChest = findUnopenedChest(level);
        return targetChest != null;
    }

    @Nullable
    private BlockPos findUnopenedChest(ServerLevel level) {
        BlockPos at = cat.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        int minCx = (at.getX() - SCAN_H) >> 4, maxCx = (at.getX() + SCAN_H) >> 4;
        int minCz = (at.getZ() - SCAN_H) >> 4, maxCz = (at.getZ() + SCAN_H) >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (Math.abs(p.getX() - at.getX()) > SCAN_H || Math.abs(p.getZ() - at.getZ()) > SCAN_H
                            || Math.abs(p.getY() - at.getY()) > SCAN_V) continue;
                    if (be instanceof ILootBlockEntity loot && be instanceof RandomizableContainerBlockEntity
                            && !loot.getOpeners().contains(owner.getUUID())) {
                        double d = p.distSqr(at);
                        if (d < bestD) {
                            bestD = d;
                            best = p.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    @Override
    public void start() {
        cat.getNavigation().moveTo(targetChest.getX() + 0.5D, targetChest.getY(), targetChest.getZ() + 0.5D, 1.2D);
    }

    @Override
    public void stop() {
        this.targetChest = null;
        this.cat.getNavigation().stop();
        this.cooldown = 100;
    }

    @Override
    public boolean canContinueToUse() {
        return targetChest != null && CatUtil.isFollowing(cat)
                && cat.distanceToSqr(targetChest.getX() + 0.5D, targetChest.getY(), targetChest.getZ() + 0.5D) > 4.0D
                && cat.getNavigation().isInProgress();
    }

    @Override
    public void tick() {
        if (targetChest == null || owner == null) return;
        cat.getLookControl().setLookAt(targetChest.getX() + 0.5D, targetChest.getY() + 0.5D, targetChest.getZ() + 0.5D);
        if (cat.distanceToSqr(targetChest.getX() + 0.5D, targetChest.getY(), targetChest.getZ() + 0.5D) <= 4.0D) {
            lootChest();
            targetChest = null;
        }
    }

    private void lootChest() {
        BlockEntity be = cat.level().getBlockEntity(targetChest);
        if (!(be instanceof ILootBlockEntity lootBE) || !(be instanceof RandomizableContainerBlockEntity container)) return;
        IItemHandler backpack = Backpacks.wornInventory(owner);
        if (backpack == null) return;
        ILootrInventory inv = LootrAPI.getInventory(cat.level(), lootBE.getTileId(), targetChest, owner, container,
                lootBE::unpackLootTable, lootBE::getTable, lootBE::getSeed);
        if (inv == null) return;
        boolean tookAny = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack chestItem = inv.getItem(i);
            if (!chestItem.isEmpty() && holds(backpack, chestItem)) {
                inv.setItem(i, ItemHandlerHelper.insertItem(backpack, chestItem, false));
                tookAny = true;
            }
        }
        if (tookAny) cat.playSound(SoundEvents.CHEST_OPEN, 0.5F, 1.5F);
        lootBE.getOpeners().add(owner.getUUID()); // counts as opened by the owner
        be.setChanged();
    }

    private static boolean holds(IItemHandler handler, ItemStack stack) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack inSlot = handler.getStackInSlot(i);
            if (!inSlot.isEmpty() && ItemStack.isSameItemSameTags(inSlot, stack)) return true;
        }
        return false;
    }
}
