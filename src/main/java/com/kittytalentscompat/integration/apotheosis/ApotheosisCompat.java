package com.kittytalentscompat.integration.apotheosis;

import com.kittytalents.entity.TalentedCat;
import dev.shadowsoffire.apotheosis.adventure.loot.LootCategory;
import dev.shadowsoffire.apotheosis.adventure.loot.LootController;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Apotheosis: use a rarity material on your cat to roll that rarity's affixes onto its gear (the weapon first, then the
 * armor pieces in order). 5.1: only gear that can take affixes counts, so the material is no longer used up on gear that
 * can't (it used to be, with nothing changing), and creative mode keeps it.
 */
public final class ApotheosisCompat {
    private ApotheosisCompat() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.register(ApotheosisCompat.class);
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof TalentedCat cat)) return;
        Player player = event.getEntity();
        if (!cat.isOwnedBy(player)) return;
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || !RarityRegistry.isMaterial(held.getItem())) return;
        var rarity = RarityRegistry.getMaterialRarity(held.getItem());
        if (rarity == null || !rarity.isBound()) return;
        int slot = firstAffixable(cat);
        if (slot < 0) return; // nothing on the cat takes affixes: keep the material, let the click do its usual thing
        if (!cat.level().isClientSide) {
            ItemStack gear = (slot == 0 ? cat.getEquippedWeapon() : cat.getArmorSlotItem(slot)).copy();
            ItemStack rolled = LootController.createLootItem(gear, rarity.get(), cat.getRandom());
            if (slot == 0) cat.setEquippedWeapon(rolled);
            else cat.setArmorSlotItem(slot, rolled);
            if (!player.getAbilities().instabuild) held.shrink(1);
            cat.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F, 1.2F);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(cat.level().isClientSide));
        event.setCanceled(true);
    }

    /** 0 = the weapon, 1..4 = an armor slot, -1 = nothing that can take affixes. */
    private static int firstAffixable(TalentedCat cat) {
        if (affixable(cat.getEquippedWeapon())) return 0;
        for (int i = 1; i <= 4; i++) {
            if (affixable(cat.getArmorSlotItem(i))) return i;
        }
        return -1;
    }

    private static boolean affixable(ItemStack stack) {
        return !stack.isEmpty() && !LootCategory.forItem(stack).isNone();
    }
}
