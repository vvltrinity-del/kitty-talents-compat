package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.entity.TalentedCat;
import dev.shadowsoffire.apotheosis.adventure.loot.LootController;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ApotheosisCompat {
    public static void init() {
        MinecraftForge.EVENT_BUS.register(ApotheosisCompat.class);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof TalentedCat cat && cat.isOwnedBy(event.getEntity())) {
            ItemStack held = event.getItemStack();
            if (!held.isEmpty() && RarityRegistry.isMaterial(held.getItem())) {
                var rarity = RarityRegistry.getMaterialRarity(held.getItem());
                
                // Roll affix on weapon
                ItemStack weapon = cat.getEquippedWeapon();
                if (!weapon.isEmpty() && !cat.level().isClientSide) {
                    LootController.createLootItem(weapon, rarity.get(), cat.getRandom());
                    held.shrink(1);
                    cat.setEquippedWeapon(weapon);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return;
                }
                
                // If no weapon, roll armor
                for (int i = 1; i <= 4; i++) {
                    ItemStack armor = cat.getArmorSlotItem(i);
                    if (!armor.isEmpty() && !cat.level().isClientSide) {
                        LootController.createLootItem(armor, rarity.get(), cat.getRandom());
                        held.shrink(1);
                        cat.setArmorSlotItem(i, armor);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                        return;
                    }
                }
            }
        }
    }
}
