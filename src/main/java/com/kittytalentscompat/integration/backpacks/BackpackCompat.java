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
