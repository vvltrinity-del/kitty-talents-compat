package com.kittytalentscompat.integration.lootr;

import com.kittytalents.entity.TalentedCat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import noobanidus.mods.lootr.api.LootrAPI;
import noobanidus.mods.lootr.api.blockentity.ILootBlockEntity;
import noobanidus.mods.lootr.api.inventory.ILootrInventory;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.EnumSet;

public class CatLootrGoal extends Goal {
    private final TalentedCat cat;
    private Player owner;
    private BlockPos targetChest;
    private int cooldown = 0;

    public CatLootrGoal(TalentedCat cat) {
        this.cat = cat;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!cat.isTame() || cat.isOrderedToSit() || cat.isVehicle() || cooldown-- > 0) return false;
        owner = (Player) cat.getOwner();
        if (!(owner instanceof ServerPlayer serverOwner) || cat.distanceToSqr(owner) > 256.0D) return false;

        IItemHandler backpack = getPlayerBackpack(owner);
        if (backpack == null) return false; // Needs a backpack to filter

        BlockPos current = cat.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(current.offset(-5, -2, -5), current.offset(5, 2, 5))) {
            BlockEntity be = cat.level().getBlockEntity(pos);
            if (be instanceof ILootBlockEntity lootBE && be instanceof RandomizableContainerBlockEntity container) {
                // Check if unopened or has items we want
                if (!lootBE.getOpeners().contains(owner.getUUID())) {
                    this.targetChest = pos.immutable();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void start() {
        cat.getNavigation().moveTo(targetChest.getX(), targetChest.getY(), targetChest.getZ(), 1.2D);
    }

    @Override
    public void stop() {
        this.targetChest = null;
        this.cat.getNavigation().stop();
        this.cooldown = 100;
    }

    @Override
    public boolean canContinueToUse() {
        return targetChest != null && cat.distanceToSqr(targetChest.getX(), targetChest.getY(), targetChest.getZ()) > 4.0D && cat.getNavigation().isInProgress();
    }

    @Override
    public void tick() {
        if (targetChest == null || owner == null) return;
        cat.getLookControl().setLookAt(targetChest.getX() + 0.5, targetChest.getY() + 0.5, targetChest.getZ() + 0.5);
        if (cat.distanceToSqr(targetChest.getX(), targetChest.getY(), targetChest.getZ()) <= 4.0D) {
            lootChest();
            stop();
        }
    }

    private void lootChest() {
        if (!(owner instanceof ServerPlayer serverOwner)) return;
        BlockEntity be = cat.level().getBlockEntity(targetChest);
        if (!(be instanceof ILootBlockEntity lootBE) || !(be instanceof RandomizableContainerBlockEntity container)) return;

        IItemHandler backpack = getPlayerBackpack(owner);
        if (backpack == null) return;

        ILootrInventory inv = LootrAPI.getInventory(cat.level(), lootBE.getTileId(), targetChest, serverOwner, container, lootBE::unpackLootTable, lootBE::getTable, lootBE::getSeed);
        if (inv != null) {
            boolean tookAny = false;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack chestItem = inv.getItem(i);
                if (!chestItem.isEmpty() && hasItemInHandler(backpack, chestItem)) {
                    ItemStack leftover = ItemHandlerHelper.insertItem(backpack, chestItem, false);
                    inv.setItem(i, leftover);
                    tookAny = true;
                }
            }
            if (tookAny) {
                cat.playSound(SoundEvents.CHEST_OPEN, 0.5f, 1.5f);
            }
            lootBE.getOpeners().add(owner.getUUID()); // Mark as opened
        }
    }

    private boolean hasItemInHandler(IItemHandler handler, ItemStack stack) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack inSlot = handler.getStackInSlot(i);
            if (!inSlot.isEmpty() && ItemStack.isSameItemSameTags(inSlot, stack)) {
                return true;
            }
        }
        return false;
    }

    private IItemHandler getPlayerBackpack(Player owner) {
        if (!net.minecraftforge.fml.ModList.get().isLoaded("sophisticatedbackpacks") || !net.minecraftforge.fml.ModList.get().isLoaded("curios")) return null;
        try {
            var curios = CuriosApi.getCuriosInventory(owner).resolve();
            if (curios.isPresent()) {
                var back = curios.get().getStacksHandler("back");
                if (back.isPresent()) {
                    for (int i = 0; i < back.get().getStacks().getSlots(); i++) {
                        ItemStack stack = back.get().getStacks().getStackInSlot(i);
                        if (stack.getItem().getClass().getName().contains("sophisticatedbackpacks")) {
                            return stack.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
                        }
                    }
                }
            }
        } catch (Exception e) {}
        return null;
    }
}
