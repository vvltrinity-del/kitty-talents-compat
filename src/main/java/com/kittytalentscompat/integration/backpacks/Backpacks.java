package com.kittytalentscompat.integration.backpacks;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

/** Finds the Sophisticated Backpack a player wears: Curios "back" slot first, then the chest armor slot. */
public final class Backpacks {
    private Backpacks() {}

    public static boolean isBackpack(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().getClass().getName().contains("sophisticatedbackpacks");
    }

    public static ItemStack worn(Player player) {
        if (!ModList.get().isLoaded("sophisticatedbackpacks")) return ItemStack.EMPTY;
        if (ModList.get().isLoaded("curios")) {
            ItemStack back = Curios.backSlot(player);
            if (!back.isEmpty()) return back;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return isBackpack(chest) ? chest : ItemStack.EMPTY;
    }

    @Nullable
    public static IItemHandler wornInventory(Player player) {
        ItemStack pack = worn(player);
        return pack.isEmpty() ? null : pack.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
    }

    /** Curios calls in their own class, only loaded when Curios is installed. */
    private static final class Curios {
        static ItemStack backSlot(Player player) {
            try {
                var inv = CuriosApi.getCuriosInventory(player).resolve();
                if (inv.isPresent()) {
                    var back = inv.get().getStacksHandler("back");
                    if (back.isPresent()) {
                        var stacks = back.get().getStacks();
                        for (int i = 0; i < stacks.getSlots(); i++) {
                            if (isBackpack(stacks.getStackInSlot(i))) return stacks.getStackInSlot(i);
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                // a Curios API change must not break gifts
            }
            return ItemStack.EMPTY;
        }
    }
}
