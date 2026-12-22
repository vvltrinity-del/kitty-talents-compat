package com.kittytalentscompat.integration.storage;

import com.kittytalents.api.CatGoalBand;
import com.kittytalents.api.event.CatRewardEvent;
import com.kittytalents.api.event.RegisterCatGoalsEvent;
import com.kittytalents.entity.TalentedCat;
import com.kittytalents.util.CatFoodHelper;
import com.kittytalentscompat.config.CompatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Sophisticated Storage:
 * 1) Mouser morning gifts that don't go into a worn Sophisticated Backpack fall back to the nearest
 *    Sophisticated Storage chest/barrel within 16 blocks (preferring storages that already hold that item).
 * 2) Hungry non-sitting base cats can walk to a nearby unlocked Sophisticated Barrel/Chest and snack on
 *    edible cat food (skipping Golden Carrots and locked display barrels to keep valuables safe).
 */
public final class SophisticatedStorageCompat {
    private static final int GIFT_RANGE = 16;
    private static final int SNACK_RANGE = 12;

    private SophisticatedStorageCompat() {}

    public static void init() {
        NeoForge.EVENT_BUS.register(SophisticatedStorageCompat.class);
    }

    // Runs AFTER BackpackCompat (NORMAL) so worn backpacks get first priority.
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onCatReward(CatRewardEvent event) {
        if (!CompatConfig.COMMON.enableSophisticatedStorage.get()) return;
        TalentedCat cat = event.getCat();
        if (cat.level().isClientSide) return;

        ItemStack reward = event.getReward();
        if (reward.isEmpty()) return;

        List<StorageBlockEntity> storages = findNearbyStorages(cat.level(), cat.blockPosition(), GIFT_RANGE);
        if (storages.isEmpty()) return;

        // Sort: storages already holding the same item first, then nearest.
        storages.sort(Comparator
                .comparing((StorageBlockEntity s) -> !containsMatchingItem(s, reward))
                .thenComparingDouble(s -> s.getBlockPos().distSqr(cat.blockPosition())));

        ItemStack remaining = reward.copy();
        for (StorageBlockEntity storage : storages) {
            if (remaining.isEmpty()) break;
            IItemHandler handler = items(storage);
            if (handler == null) continue;
            remaining = ItemHandlerHelper.insertItemStacked(handler, remaining, false);
        }

        if (remaining.getCount() != reward.getCount()) {
            if (cat.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        cat.getX(), cat.getY() + 0.6, cat.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
            }
            cat.playSound(SoundEvents.BARREL_CLOSE, 0.45F, 1.35F);
        }

        if (remaining.isEmpty()) {
            event.setCanceled(true);
        } else {
            event.setReward(remaining);
        }
    }

    @SubscribeEvent
    public static void onRegisterCatGoals(RegisterCatGoalsEvent event) {
        event.addGoal(CatGoalBand.NEEDS, new CatStorageSnackGoal(event.getCat()));
    }

    private static IItemHandler items(StorageBlockEntity storage) {
        Level level = storage.getLevel();
        return level == null ? null : level.getCapability(Capabilities.ItemHandler.BLOCK, storage.getBlockPos(), storage.getBlockState(), storage, null);
    }

    private static boolean containsMatchingItem(StorageBlockEntity storage, ItemStack sample) {
        IItemHandler handler = items(storage);
        if (handler == null) return false;
        int slots = Math.min(handler.getSlots(), 120);
        for (int i = 0; i < slots; i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, sample)) {
                return true;
            }
        }
        return false;
    }

    static List<StorageBlockEntity> findNearbyStorages(Level level, BlockPos center, int radius) {
        List<StorageBlockEntity> found = new ArrayList<>();
        double maxDistSq = (double) radius * (double) radius;
        ChunkPos centerChunk = new ChunkPos(center);
        int chunkRadius = (radius >> 4) + 1;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerChunk.x + dx;
                int cz = centerChunk.z + dz;
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof StorageBlockEntity storage
                            && !storage.isRemoved()
                            && storage.getBlockPos().distSqr(center) <= maxDistSq) {
                        found.add(storage);
                    }
                }
            }
        }
        return found;
    }

    /**
     * Lets hungry, idle, non-sitting base cats snack on edible cat food stored in nearby unlocked
     * Sophisticated Storage barrels/chests.
     */
    private static final class CatStorageSnackGoal extends Goal {
        private final TalentedCat cat;
        private BlockPos targetPos;
        private int scanCooldown;
        private int moveTicks;

        CatStorageSnackGoal(TalentedCat cat) {
            this.cat = cat;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!CompatConfig.COMMON.enableSophisticatedStorage.get()) return false;
            if (!CompatConfig.COMMON.enableStorageSnacking.get()) return false;
            if (!cat.isTame() || cat.isOrderedToSit() || cat.isSleeping() || cat.getTarget() != null) return false;
            if (cat.getHunger() >= 60) return false;

            if (scanCooldown > 0) {
                scanCooldown--;
                return false;
            }
            scanCooldown = 80;

            List<StorageBlockEntity> storages = findNearbyStorages(cat.level(), cat.blockPosition(), SNACK_RANGE);
            storages.sort(Comparator.comparingDouble(s -> s.getBlockPos().distSqr(cat.blockPosition())));
            for (StorageBlockEntity storage : storages) {
                if (storage.isLocked()) continue;
                if (findEdibleSlot(storage, cat) >= 0) {
                    this.targetPos = storage.getBlockPos();
                    this.moveTicks = 0;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            if (targetPos == null || cat.isOrderedToSit() || cat.getTarget() != null || cat.getHunger() >= 85) {
                return false;
            }
            return moveTicks < 160 && cat.blockPosition().distSqr(targetPos) <= (SNACK_RANGE + 4) * (SNACK_RANGE + 4);
        }

        @Override
        public void start() {
            if (targetPos != null) {
                cat.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5, 1.05D);
            }
        }

        @Override
        public void stop() {
            targetPos = null;
            cat.getNavigation().stop();
        }

        @Override
        public void tick() {
            moveTicks++;
            if (targetPos == null) return;

            cat.getLookControl().setLookAt(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5);
            double distSq = cat.distanceToSqr(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5);
            if (distSq > 5.0D) {
                if (moveTicks % 20 == 0) {
                    cat.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5, 1.05D);
                }
                return;
            }

            BlockEntity be = cat.level().getBlockEntity(targetPos);
            if (be instanceof StorageBlockEntity storage && !storage.isLocked()) {
                IItemHandler handler = items(storage);
                if (handler != null) {
                    int slot = findEdibleSlot(storage, cat);
                    if (slot >= 0) {
                        ItemStack extracted = handler.extractItem(slot, 1, false);
                        if (!extracted.isEmpty()) {
                            CatFoodHelper.CatFoodValue fv = CatFoodHelper.getFoodValues(extracted, cat);
                            cat.applyFood(fv.hunger, fv.saturation, fv.heal);
                            cat.playSound(SoundEvents.CAT_EAT, 0.85F, 1.0F + (cat.getRandom().nextFloat() - 0.5F) * 0.2F);
                            if (cat.level() instanceof ServerLevel sl) {
                                sl.sendParticles(ParticleTypes.HEART,
                                        cat.getX(), cat.getY() + 0.65, cat.getZ(), 3, 0.25, 0.2, 0.25, 0.02);
                            }
                        }
                    }
                }
            }
            targetPos = null;
        }

        private static int findEdibleSlot(StorageBlockEntity storage, TalentedCat cat) {
            IItemHandler handler = items(storage);
            if (handler == null) return -1;
            int slots = Math.min(handler.getSlots(), 120);
            for (int i = 0; i < slots; i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (stack.isEmpty() || stack.is(Items.GOLDEN_CARROT)) continue;
                if (CatFoodHelper.isEdibleByCat(stack, cat)) {
                    ItemStack sim = handler.extractItem(i, 1, true);
                    if (!sim.isEmpty()) return i;
                }
            }
            return -1;
        }
    }
}
