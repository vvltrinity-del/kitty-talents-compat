package com.kittytalentscompat.integration.ammobox;

import appeng.api.config.Actionable;
import com.nanaios.applied_ammo_box.item.WirelessAmmoBoxItem;
import com.nanaios.applied_ammo_box.util.AE2LinkHelper;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Isolated Applied Ammo Box bridge. Only class-loaded when ModList.get().isLoaded("applied_ammo_box").
 * Extracts any cat's needed TaCZ caliber wirelessly straight from the owner's linked AE2 ME network!
 */
final class AppliedAmmoBoxBridge {
    private AppliedAmmoBoxBridge() {}

    static boolean isWirelessAmmoBox(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof WirelessAmmoBoxItem;
    }

    static int extractAmmo(ServerPlayer owner, ItemStack boxStack, ResourceLocation ammoId, int want) {
        if (want <= 0 || !(boxStack.getItem() instanceof WirelessAmmoBoxItem wirelessBox)) return 0;

        if (wirelessBox.isAllTypeCreative(boxStack)
                || (wirelessBox.isCreative(boxStack) && ammoId.equals(wirelessBox.getAmmoId(boxStack)))) {
            return want;
        }

        ItemStack template = AmmoItemBuilder.create().setId(ammoId).setCount(1).build();
        if (template.isEmpty()) return 0;

        AE2LinkHelper.ActionResult result = AE2LinkHelper.extractionAmmo(
                owner.level(), owner.blockPosition(), boxStack, template, want, Actionable.MODULATE);
        if (result != null && result.status() == AE2LinkHelper.ActionResult.Status.SUCCESS && result.count() > 0) {
            return Math.min(want, result.count());
        }
        return 0;
    }

    static void refundAmmo(ServerPlayer owner, ItemStack boxStack, ResourceLocation ammoId, int amount) {
        if (amount <= 0 || !(boxStack.getItem() instanceof WirelessAmmoBoxItem wirelessBox)) return;
        if (wirelessBox.isAllTypeCreative(boxStack) || wirelessBox.isCreative(boxStack)) return;

        ItemStack template = AmmoItemBuilder.create().setId(ammoId).setCount(1).build();
        if (!template.isEmpty()) {
            AE2LinkHelper.insertAmmo(owner.level(), owner.blockPosition(), boxStack, template, amount, Actionable.MODULATE);
        }
    }
}
