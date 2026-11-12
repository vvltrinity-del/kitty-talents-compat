package com.kittytalentscompat.integration.backpacks;

import com.kittytalents.api.event.CatRewardEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Optional;

public class BackpackCompat {
    public static void init() {
        MinecraftForge.EVENT_BUS.register(BackpackCompat.class);
    }

    @SubscribeEvent
    public static void onCatReward(CatRewardEvent event) {
        if (event.getCat().getOwner() instanceof Player owner) {
            ItemStack reward = event.getReward();
            if (reward.isEmpty()) return;

            // Check curios for a sophisticated backpack
            ItemStack backpackStack = ItemStack.EMPTY;
            if (ModList.get().isLoaded("curios")) {
                Optional<ICuriosItemHandler> curios = CuriosApi.getCuriosInventory(owner).resolve();
                if (curios.isPresent()) {
                    Optional<ICurioStacksHandler> back = curios.get().getStacksHandler("back");
                    if (back.isPresent()) {
                        for (int i = 0; i < back.get().getStacks().getSlots(); i++) {
                            ItemStack stackInSlot = back.get().getStacks().getStackInSlot(i);
                            if (stackInSlot.getItem().getClass().getName().contains("sophisticatedbackpacks")) {
                                backpackStack = stackInSlot;
                                break;
                            }
                        }
                    }
                }
            }

            if (backpackStack.isEmpty()) {
                ItemStack chest = owner.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
                if (chest.getItem().getClass().getName().contains("sophisticatedbackpacks")) {
                    backpackStack = chest;
                }
            }

            if (!backpackStack.isEmpty()) {
                IItemHandler handler = backpackStack.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
                if (handler != null) {
                    ItemStack leftover = ItemHandlerHelper.insertItem(handler, reward, false);
                    if (leftover.isEmpty()) {
                        event.setCanceled(true); // Consumed!
                    } else {
                        event.setReward(leftover);
                    }
                }
            }
        }
    }
}
