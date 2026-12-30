package com.kittytalentscompat.integration.backpacks;

import com.kittytalents.api.event.CatRewardEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/** Sophisticated Backpacks: a Mouser's morning gift goes into the owner's worn backpack; what doesn't fit drops as usual. */
public final class BackpackCompat {
    private BackpackCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(BackpackCompat.class);
        try {
            LootFirst.register();
        } catch (LinkageError e) { // Kitty Talents before 6.1.4: its cats don't sort loot yet
            com.kittytalentscompat.KittyTalentsCompat.LOGGER.info("[KittyTalentsCompat] Loot into backpacks needs Kitty Talents 6.1.4");
        }
    }

    /** Loot a cat picks up goes into the worn backpack if there is some of it in there already. */
    private static final class LootFirst {
        static void register() {
            com.kittytalents.core.LootPaws.OWNER_STORAGES.add((owner, stack) -> {
                IItemHandler pack = Backpacks.wornInventory(owner);
                if (pack == null) return stack;
                for (int i = 0; i < pack.getSlots(); i++) {
                    if (ItemStack.isSameItemSameTags(pack.getStackInSlot(i), stack)) return ItemHandlerHelper.insertItemStacked(pack, stack, false);
                }
                return stack;
            });
        }
    }

    @SubscribeEvent
    public static void onCatReward(CatRewardEvent event) {
        if (!(event.getCat().getOwner() instanceof Player owner)) return;
        ItemStack reward = event.getReward();
        if (reward.isEmpty()) return;
        IItemHandler pack = Backpacks.wornInventory(owner);
        if (pack == null) return;
        ItemStack leftover = ItemHandlerHelper.insertItem(pack, reward, false);
        if (leftover.isEmpty()) event.setCanceled(true); // delivered
        else event.setReward(leftover);
    }
}
